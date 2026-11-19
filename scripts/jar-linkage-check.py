#!/usr/bin/env python3
"""Ship gate 16: does every Minecraft reference in a built release jar link on every version its node declares?

A node's jar is compiled against ONE Minecraft (the node's own) and ships to every version in that node's
`supported_minecraft_versions` (the 26.1.2 node's jar runs on 26.1 and 26.1.1 too). Gate 1 compiles each node against
its own Minecraft and gate 2 checks every mixin site per node, but neither asks whether a call the jar makes still
exists on the OTHER versions it claims. A call into code no gate 15 scenario reaches would fail only at run time,
with a NoSuchMethodError in a player's world. This gate answers that one question, offline, per jar x version.

It replaces gates 4 / 12 (`extract-mc-surface.py`, `probe-bands.py`; TODO.md §94 M2 ruling, deleted in M3a).

What is checked, for every class in the jar (all loaders' classes: the release jar is merged):
  * every CONSTANT_Class naming a class under `net/minecraft/` or `com/mojang/` (array element types too);
  * every field / method / interface-method ref whose owner is such a class, resolved the JVM's way (JVMS 5.4.3):
    the owner, then its superclasses and superinterfaces, by name AND descriptor;
  * a ref owned by one of the jar's OWN classes when that class's supertypes reach Minecraft (a mixin that extends
    `Entity` and calls an inherited method);
  * the class names inside every descriptor of those refs, of MethodType constants, and of the jar's own
    super / interfaces and declared members.
A member the Minecraft walk does not find, whose supertypes reach the JDK (`ordinal()` on a Minecraft enum), is
looked up in the running JDK with one batched `javap`.

The universe for a version is that version's official client jar (Loom's cached `minecraft-client.jar`, SHA-1
checked against Mojang's version JSON: 26.x is unobfuscated, so the jar's names ARE the names) plus every library the
version JSON names, from the Gradle module cache. A missing jar is exit 2, never a skip.

NOT checked, stated rather than hidden: references to loader APIs (`net/fabricmc`, `net/neoforged`,
`net/minecraftforge`) and to methods a loader puts INTO Minecraft classes (NeoForge / Forge patches, Fabric API's
injected interfaces), made from the loader packages; each loader's own pin is proven by gates 3 / 14 / 15 on that
build, and gate 3's persistence step drives exactly these entity-data calls on every declared version. The
loader-patched refs are counted and named in the output (`LOADER-PATCHED`), so
the scope is a measured list, not an assumption. Reflection and string-named lookups are invisible to any linkage
check.

Usage:
  python scripts/jar-linkage-check.py                    # every node's release jar x every declared version
  python scripts/jar-linkage-check.py --node 26.1.2      # one node
  python scripts/jar-linkage-check.py --jar J --versions 26.1,26.1.1
  python scripts/jar-linkage-check.py --self-test        # synthetic class files; a real run refuses until it passes
  python scripts/jar-linkage-check.py --control          # the 26.3 jar on 26.1 MUST NOT link

Exit: 0 every jar links on every version; 1 an unresolved reference (or a failed control / self-test);
2 environment (no jar, no cached Minecraft, a missing library, javap absent, a vacuous run).
"""

from __future__ import annotations

import argparse
import hashlib
import io
import json
import os
import re
import shutil
import struct
import subprocess
import sys
import tempfile
import zipfile
from dataclasses import dataclass, field
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
LOOM = Path.home() / ".gradle" / "caches" / "fabric-loom"
MODULES = Path.home() / ".gradle" / "caches" / "modules-2" / "files-2.1"
RELEASE_DIR = REPO / "build" / "release"

TARGET_PREFIXES = ("net/minecraft/", "com/mojang/")
JDK_PREFIXES = ("java/", "javax/", "jdk/", "sun/")

# A real run below this many checked refs measured nothing: the mcMMO jar holds tens of thousands.
MIN_REFS = 1000

DESC_CLASS = re.compile(r"L([^;<]+);")

# Windows consoles default to cp1252; an em dash in a class name or message must never crash the verdict.
for _stream in (sys.stdout, sys.stderr):
    if hasattr(_stream, "reconfigure"):
        _stream.reconfigure(encoding="utf-8", errors="replace")


class EnvironmentError2(Exception):
    """Something outside the jar under test is missing: exit 2, nothing proven."""


# --- Class-file parsing ----------------------------------------------------------------------------------------------


@dataclass
class ClassInfo:
    name: str
    super_name: str | None
    interfaces: list[str]
    fields: set[tuple[str, str]]
    methods: set[tuple[str, str]]
    # Only filled for jar classes: what the class refers to.
    class_refs: set[str] = field(default_factory=set)
    member_refs: set[tuple[str, str, str, str]] = field(default_factory=set)  # (kind, owner, name, desc)
    descriptors: set[str] = field(default_factory=set)


def parse_class(data: bytes, want_refs: bool) -> ClassInfo:
    """Parse a class file. Raises ValueError on a malformed one (never guesses)."""
    if data[:4] != b"\xca\xfe\xba\xbe":
        raise ValueError("not a class file (bad magic)")
    pos = 8
    (count,) = struct.unpack_from(">H", data, pos)
    pos += 2
    cp: list[tuple] = [()] * count
    i = 1
    while i < count:
        tag = data[pos]
        pos += 1
        if tag == 1:
            (ln,) = struct.unpack_from(">H", data, pos)
            pos += 2
            cp[i] = (1, data[pos:pos + ln].decode("utf-8", errors="surrogatepass"))
            pos += ln
        elif tag in (3, 4):
            pos += 4
            cp[i] = (tag,)
        elif tag in (5, 6):
            pos += 8
            cp[i] = (tag,)
            i += 1
        elif tag in (7, 8, 16, 19, 20):
            (a,) = struct.unpack_from(">H", data, pos)
            pos += 2
            cp[i] = (tag, a)
        elif tag in (9, 10, 11, 12, 17, 18):
            a, b = struct.unpack_from(">HH", data, pos)
            pos += 4
            cp[i] = (tag, a, b)
        elif tag == 15:
            kind, a = struct.unpack_from(">BH", data, pos)
            pos += 3
            cp[i] = (tag, kind, a)
        else:
            raise ValueError(f"unknown constant-pool tag {tag} at entry {i}")
        i += 1

    def utf(idx: int) -> str:
        e = cp[idx]
        if not e or e[0] != 1:
            raise ValueError(f"constant {idx} is not Utf8")
        return e[1]

    def cls(idx: int) -> str:
        e = cp[idx]
        if not e or e[0] != 7:
            raise ValueError(f"constant {idx} is not a Class")
        return utf(e[1])

    _access, this_idx, super_idx = struct.unpack_from(">HHH", data, pos)
    pos += 6
    (n_if,) = struct.unpack_from(">H", data, pos)
    pos += 2
    interfaces = [cls(struct.unpack_from(">H", data, pos + 2 * k)[0]) for k in range(n_if)]
    pos += 2 * n_if

    def members(pos: int) -> tuple[int, set[tuple[str, str]]]:
        (n,) = struct.unpack_from(">H", data, pos)
        pos += 2
        out = set()
        for _ in range(n):
            _acc, name_idx, desc_idx, n_attr = struct.unpack_from(">HHHH", data, pos)
            pos += 8
            out.add((utf(name_idx), utf(desc_idx)))
            for _ in range(n_attr):
                (ln,) = struct.unpack_from(">I", data, pos + 2)
                pos += 6 + ln
        return pos, out

    pos, fields = members(pos)
    pos, methods = members(pos)
    info = ClassInfo(cls(this_idx), cls(super_idx) if super_idx else None, interfaces, fields, methods)
    if not want_refs:
        return info

    kinds = {9: "field", 10: "method", 11: "imethod"}
    for e in cp:
        if not e:
            continue
        if e[0] == 7:
            info.class_refs.add(utf(e[1]))
        elif e[0] in kinds:
            owner = cls(e[1])
            nat = cp[e[2]]
            info.member_refs.add((kinds[e[0]], owner, utf(nat[1]), utf(nat[2])))
            info.descriptors.add(utf(nat[2]))
        elif e[0] == 16:
            info.descriptors.add(utf(e[1]))
    for _n, d in fields | methods:
        info.descriptors.add(d)
    return info


def element_class(name: str) -> str | None:
    """`[[Lnet/minecraft/X;` -> `net/minecraft/X`; a primitive array -> None; a plain name -> itself."""
    if not name.startswith("["):
        return name
    m = DESC_CLASS.search(name)
    return m.group(1) if m else None


def is_target(name: str | None) -> bool:
    return bool(name) and name.startswith(TARGET_PREFIXES)


def is_jdk(name: str | None) -> bool:
    return bool(name) and name.startswith(JDK_PREFIXES)


# --- The universe: one Minecraft version's classes -------------------------------------------------------------------


class Universe:
    """Lazily parsed classes of a set of jars. First jar holding a name wins, as on a classpath."""

    def __init__(self, label: str, jars: list[Path]):
        self.label = label
        self._zips = [zipfile.ZipFile(j) for j in jars]
        self._index: dict[str, int] = {}
        for k, z in enumerate(self._zips):
            for n in z.namelist():
                if n.endswith(".class") and not n.startswith("META-INF/"):
                    self._index.setdefault(n[:-6], k)
        self._cache: dict[str, ClassInfo | None] = {}
        self.minecraft_classes = sum(1 for n in self._index if n.startswith("net/minecraft/"))

    def has(self, name: str) -> bool:
        return name in self._index

    def get(self, name: str) -> ClassInfo | None:
        if name not in self._cache:
            k = self._index.get(name)
            self._cache[name] = None if k is None else parse_class(self._zips[k].read(name + ".class"), False)
        return self._cache[name]

    def close(self) -> None:
        for z in self._zips:
            z.close()


def sha1(path: Path) -> str:
    h = hashlib.sha1()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def minecraft_universe(version: str) -> Universe:
    """The official client jar of `version` plus every library its version JSON names. Exit 2 on any gap."""
    vdir = LOOM / version
    client = vdir / "minecraft-client.jar"
    info = vdir / "mojang_minecraft_info.json"
    if not client.is_file() or not info.is_file():
        raise EnvironmentError2(f"no cached Minecraft {version} under {vdir} (build a node that uses it, or run "
                                f"gate 3 on it, so Loom downloads it)")
    meta = json.loads(info.read_text(encoding="utf-8"))
    want = meta.get("downloads", {}).get("client", {}).get("sha1")
    got = sha1(client)
    if want != got:
        raise EnvironmentError2(f"{client} is not Mojang's {version} client jar (sha1 {got}, version JSON says {want})")
    jars = [client]
    missing = []
    for lib in meta.get("libraries", []):
        parts = lib["name"].split(":")
        if len(parts) != 3:  # a classifier: natives, no classes to link against
            continue
        g, a, v = parts
        hits = sorted((MODULES / g / a / v).glob(f"*/{a}-{v}.jar"))
        if hits:
            jars.append(hits[0])
        else:
            missing.append(lib["name"])
    if missing:
        raise EnvironmentError2(f"Minecraft {version}: {len(missing)} libraries are not in the Gradle cache: "
                                + ", ".join(missing))
    return Universe(version, jars)


# --- The JDK fallback ------------------------------------------------------------------------------------------------


class Jdk:
    """Members of JDK classes, read with batched `javap -s -p` (no class-file access to the runtime image)."""

    # `[\w\s-]`: `non-sealed` is a modifier javap prints.
    HEADER = re.compile(r"^(?:[\w\s-]*?)\b(?:class|interface|enum|record)\s+([\w.$]+)(.*?)\{?\s*$")

    def __init__(self) -> None:
        self.javap = shutil.which("javap")
        self._classes: dict[str, ClassInfo | None] = {}

    def _load(self, names: list[str]) -> None:
        todo = [n for n in names if n not in self._classes]
        if not todo:
            return
        if not self.javap:
            raise EnvironmentError2("javap is not on PATH: the JDK fallback cannot run")
        proc = subprocess.run([self.javap, "-s", "-p", *[n.replace("/", ".") for n in todo]],
                              capture_output=True, text=True, encoding="utf-8", errors="replace")
        current: ClassInfo | None = None
        pending: str | None = None
        for raw in proc.stdout.splitlines():
            line = raw.strip()
            if not raw.startswith(" ") and not line.startswith("Compiled from"):
                m = self.HEADER.match(line)
                if m:
                    name = m.group(1).replace(".", "/")
                    rest = strip_generics(m.group(2))
                    sup = re.search(r"\bextends\s+([\w.$]+(?:\s*,\s*[\w.$]+)*)", rest)
                    imp = re.search(r"\bimplements\s+([\w.$]+(?:\s*,\s*[\w.$]+)*)", rest)
                    is_iface = re.search(r"\binterface\b", line) is not None
                    supers = [s.strip().replace(".", "/") for s in sup.group(1).split(",")] if sup else []
                    ifaces = [s.strip().replace(".", "/") for s in imp.group(1).split(",")] if imp else []
                    if is_iface:  # an interface `extends` its superinterfaces
                        ifaces, supers = supers + ifaces, []
                    current = ClassInfo(name, supers[0] if supers else (None if name == "java/lang/Object"
                                                                        else "java/lang/Object"),
                                        ifaces, set(), set())
                    self._classes[name] = current
                continue
            if current is None:
                continue
            if line.startswith("descriptor:"):
                desc = line.split(":", 1)[1].strip()
                if pending is not None:
                    (current.methods if desc.startswith("(") else current.fields).add((pending, desc))
                pending = None
            elif line and not line.startswith(("Code:", "}")):
                pending = member_name(strip_generics(line), current.name)
        for n in todo:
            self._classes.setdefault(n, None)

    def get(self, name: str) -> ClassInfo | None:
        self._load([name])
        return self._classes.get(name)

    def closure(self, names: set[str]) -> list[ClassInfo]:
        """Every class in `names` and its JDK supertypes, loaded one javap call per breadth-first round."""
        seen: set[str] = set()
        out: list[ClassInfo] = []
        round_ = sorted(names)
        while round_:
            self._load(round_)
            nxt: list[str] = []
            for n in round_:
                seen.add(n)
                info = self._classes.get(n)
                if info is None:
                    continue
                out.append(info)
                for s in [info.super_name, *info.interfaces]:
                    if s and s not in seen and s not in nxt:
                        nxt.append(s)
            round_ = nxt
        return out


def strip_generics(s: str) -> str:
    out, depth = [], 0
    for ch in s:
        if ch == "<":
            depth += 1
        elif ch == ">":
            depth -= 1
        elif depth == 0:
            out.append(ch)
    return "".join(out)


def member_name(decl: str, owner: str) -> str | None:
    decl = decl.rstrip(";").strip()
    if decl == "static {}":
        return "<clinit>"
    if "(" in decl:
        head = decl.split("(", 1)[0].split()
        if not head:
            return None
        name = head[-1]
        return "<init>" if name.replace(".", "/") == owner else name
    toks = decl.split()
    return toks[-1] if toks else None


# --- Resolution ------------------------------------------------------------------------------------------------------


@dataclass
class Report:
    jar: str
    version: str
    classes_checked: int = 0
    refs: int = 0
    by_kind: dict[str, int] = field(default_factory=lambda: {"class": 0, "method": 0, "field": 0})
    unresolved: list[str] = field(default_factory=list)
    loader_patched: list[str] = field(default_factory=list)


# A loader's own classes may call what that loader puts INTO a Minecraft class: NeoForge / Forge patch methods in
# (`Entity.getData`, `getPersistentData`), and Fabric API injects interfaces at run time (`Entity.getAttached`, from
# `AttachmentTarget`). Measured on mc/26.x (§94 M3a): 8 such refs, all the entity-data seam, which gate 3's
# persistence step drives on every loader x declared version. Common is loader-free, so it never lands here.
LOADER_PACKAGES = ("com/gmail/nossr50/fabric/", "com/gmail/nossr50/neoforge/", "com/gmail/nossr50/forge/")


class Resolver:
    def __init__(self, jar_classes: dict[str, ClassInfo], universe: Universe, jdk: Jdk):
        self.jar = jar_classes
        self.u = universe
        self.jdk = jdk
        self._closures: dict[str, tuple[list[ClassInfo], list[str], set[str], bool]] = {}
        self._resolved: dict[tuple[str, str, str, str], bool] = {}

    def closure(self, start: str) -> tuple[list[ClassInfo], list[str], set[str], bool]:
        """`start` and every supertype found in the jar or in Minecraft, breadth first.

        Returns (infos, missing names, the JDK frontier, whether any name is a Minecraft one). A JDK class is never
        expanded here: it can never lead back to Minecraft, and expanding it costs a javap call.
        """
        if start in self._closures:
            return self._closures[start]
        seen: set[str] = set()
        infos: list[ClassInfo] = []
        missing: list[str] = []
        frontier: set[str] = set()
        target = False
        queue = [start]
        while queue:
            name = queue.pop(0)
            if name in seen:
                continue
            seen.add(name)
            target = target or is_target(name)
            info = self.jar.get(name) or self.u.get(name)
            if info is None:
                (frontier.add(name) if is_jdk(name) else missing.append(name))
                continue
            infos.append(info)
            if info.super_name:
                queue.append(info.super_name)
            queue.extend(info.interfaces)
        out = (infos, missing, frontier, target)
        self._closures[start] = out
        return out

    def reaches_target(self, start: str) -> bool:
        return self.closure(start)[3]

    def resolve_member(self, kind: str, owner: str, name: str, desc: str) -> bool:
        key = (kind, owner, name, desc)
        if key not in self._resolved:
            self._resolved[key] = self._resolve(kind, owner, name, desc)
        return self._resolved[key]

    def _resolve(self, kind: str, owner: str, name: str, desc: str) -> bool:
        table = "fields" if kind == "field" else "methods"
        infos, _missing, frontier, _t = self.closure(owner)
        if any((name, desc) in getattr(i, table) for i in infos):
            return True
        if not frontier:
            return False
        # Signature-polymorphic MethodHandle / VarHandle calls carry the call site's descriptor, not a declared one.
        if kind != "field" and frontier & {"java/lang/invoke/MethodHandle", "java/lang/invoke/VarHandle"}:
            return True
        return any((name, desc) in getattr(i, table) for i in self.jdk.closure(frontier))


def check_jar(jar_classes: dict[str, ClassInfo], universe: Universe, jdk: Jdk, jar_label: str) -> Report:
    r = Report(jar_label, universe.label)
    res = Resolver(jar_classes, universe, jdk)
    missing_classes: dict[str, set[str]] = {}

    def need_class(name: str, user: str) -> None:
        el = element_class(name)
        if el is None or not is_target(el) or el in jar_classes:
            return
        r.refs += 1
        r.by_kind["class"] += 1
        if not universe.has(el):
            missing_classes.setdefault(el, set()).add(user)

    for cname, info in sorted(jar_classes.items()):
        r.classes_checked += 1
        for c in info.class_refs:
            need_class(c, cname)
        for sup in [info.super_name, *info.interfaces]:
            if sup:
                need_class(sup, cname)
        for d in info.descriptors:
            for c in DESC_CLASS.findall(d):
                need_class(c, cname)
        for kind, owner, name, desc in sorted(info.member_refs):
            el = element_class(owner)
            if el is None or el != owner:  # an array owner (`clone()` on a `[Lnet/minecraft/X;`): its class is above
                continue
            if is_target(owner):
                pass
            elif owner in jar_classes and res.reaches_target(owner):
                pass
            else:
                continue
            r.refs += 1
            r.by_kind["field" if kind == "field" else "method"] += 1
            if is_target(owner) and not universe.has(owner):
                continue  # already counted as a missing class
            if res.resolve_member(kind, owner, name, desc):
                continue
            line = f"{kind:7} {owner}.{name}{'' if kind != 'field' else ':'}{desc}   <- {cname}"
            if cname.startswith(LOADER_PACKAGES):
                r.loader_patched.append(line)
            else:
                r.unresolved.append(line)
    for c, users in sorted(missing_classes.items()):
        loader_only = all(u.startswith(LOADER_PACKAGES) for u in users)
        line = f"class   {c}   <- {', '.join(sorted(users)[:3])}{' ...' if len(users) > 3 else ''}"
        (r.loader_patched if loader_only else r.unresolved).append(line)
    return r


def read_jar(path: Path) -> dict[str, ClassInfo]:
    out: dict[str, ClassInfo] = {}
    with zipfile.ZipFile(path) as z:
        for n in z.namelist():
            # Jar-in-jar libraries (META-INF/jars) are their own jars: never linked as mcMMO's classes.
            if n.endswith(".class") and not n.startswith("META-INF/") and n != "module-info.class":
                info = parse_class(z.read(n), True)
                out[info.name] = info
    return out


# --- Nodes and jars --------------------------------------------------------------------------------------------------


def declared_versions() -> dict[str, list[str]]:
    props = (REPO / "gradle.properties").read_text(encoding="utf-8")
    out = {}
    for m in re.finditer(r"^supported_minecraft_versions\.([\w.]+)=(.+)$", props, re.M):
        out[m.group(1)] = [v.strip() for v in m.group(2).split(",") if v.strip()]
    if not out:
        raise EnvironmentError2("gradle.properties declares no supported_minecraft_versions.<node> keys")
    return out


def release_jar(node: str, versions: list[str]) -> Path:
    label = versions[0] if len(versions) == 1 else f"{versions[0]}-{versions[-1]}"
    hits = sorted(RELEASE_DIR.glob(f"mcmmo-*+{label}-*.jar"))
    if len(hits) != 1:
        raise EnvironmentError2(f"node {node}: expected exactly one release jar matching +{label}- in {RELEASE_DIR}, "
                                f"found {len(hits)} (build them: ./gradlew releaseJars)")
    return hits[0]


def run(jar: Path, versions: list[str], jdk: Jdk, verbose_loader: bool) -> tuple[int, list[Report]]:
    jar_classes = read_jar(jar)
    if not jar_classes:
        raise EnvironmentError2(f"{jar} holds zero classes")
    print(f"jar-linkage-check: {jar.name}: {len(jar_classes)} classes, versions {', '.join(versions)}")
    reports = []
    for v in versions:
        u = minecraft_universe(v)
        try:
            if u.minecraft_classes == 0:
                raise EnvironmentError2(f"Minecraft {v}'s universe holds zero net/minecraft classes")
            r = check_jar(jar_classes, u, jdk, jar.name)
        finally:
            u.close()
        if r.refs < MIN_REFS:
            raise EnvironmentError2(f"{jar.name} on {v}: only {r.refs} refs checked (floor {MIN_REFS}); the scan "
                                    f"measured nothing")
        verdict = "PASS" if not r.unresolved else "FAIL"
        print(f"  {v:8} {verdict}  {r.refs} refs ({r.by_kind['class']} class, {r.by_kind['method']} method, "
              f"{r.by_kind['field']} field), {len(r.unresolved)} unresolved, {len(r.loader_patched)} LOADER-PATCHED "
              f"(out of scope)")
        for line in r.unresolved:
            print(f"      UNRESOLVED {line}")
        if verbose_loader:
            for line in r.loader_patched:
                print(f"      LOADER-PATCHED {line}")
        reports.append(r)
    return (0 if all(not r.unresolved for r in reports) else 1), reports


# --- Self-test -------------------------------------------------------------------------------------------------------


class ClassWriter:
    """Just enough of a class-file writer to synthesize the self-test's fixtures."""

    def __init__(self, name: str, super_name: str | None = "java/lang/Object", interfaces: tuple[str, ...] = ()):
        self.pool: list[bytes] = []
        self.keys: dict[tuple, int] = {}
        self.this = self.cls(name)
        self.sup = self.cls(super_name) if super_name else 0
        self.ifaces = [self.cls(i) for i in interfaces]
        self.fields: list[tuple[int, int]] = []
        self.methods: list[tuple[int, int]] = []

    def _add(self, key: tuple, raw: bytes) -> int:
        if key not in self.keys:
            self.pool.append(raw)
            self.keys[key] = len(self.pool)
        return self.keys[key]

    def utf(self, s: str) -> int:
        b = s.encode("utf-8")
        return self._add(("u", s), b"\x01" + struct.pack(">H", len(b)) + b)

    def cls(self, name: str) -> int:
        return self._add(("c", name), b"\x07" + struct.pack(">H", self.utf(name)))

    def ref(self, kind: str, owner: str, name: str, desc: str) -> int:
        tag = {"field": 9, "method": 10, "imethod": 11}[kind]
        nat = self._add(("n", name, desc), b"\x0c" + struct.pack(">HH", self.utf(name), self.utf(desc)))
        return self._add(("r", kind, owner, name, desc), bytes([tag]) + struct.pack(">HH", self.cls(owner), nat))

    def field(self, name: str, desc: str) -> "ClassWriter":
        self.fields.append((self.utf(name), self.utf(desc)))
        return self

    def method(self, name: str, desc: str) -> "ClassWriter":
        self.methods.append((self.utf(name), self.utf(desc)))
        return self

    def bytes(self) -> bytes:
        out = io.BytesIO()
        out.write(b"\xca\xfe\xba\xbe" + struct.pack(">HHH", 0, 65, len(self.pool) + 1))
        for raw in self.pool:
            out.write(raw)
        out.write(struct.pack(">HHHH", 0x21, self.this, self.sup, len(self.ifaces)))
        for i in self.ifaces:
            out.write(struct.pack(">H", i))
        for group in (self.fields, self.methods):
            out.write(struct.pack(">H", len(group)))
            for n, d in group:
                out.write(struct.pack(">HHHH", 0x1, n, d, 0))
        out.write(struct.pack(">H", 0))
        return out.getvalue()


def write_jar(path: Path, classes: list[ClassWriter]) -> None:
    with zipfile.ZipFile(path, "w") as z:
        for c in classes:
            data = c.bytes()
            z.writestr(parse_class(data, False).name + ".class", data)


def self_test() -> int:
    passed = failed = 0

    def check(cond: bool, label: str) -> None:
        nonlocal passed, failed
        if cond:
            passed += 1
            print(f"  PASS  {label}")
        else:
            failed += 1
            print(f"  FAIL  {label}")

    print("jar-linkage-check self-test")
    mc = [
        ClassWriter("net/minecraft/world/Entity").method("tick", "()V").field("level", "Lnet/minecraft/world/Level;"),
        ClassWriter("net/minecraft/world/Level"),
        ClassWriter("net/minecraft/world/Living", "net/minecraft/world/Entity", ("net/minecraft/world/Named",))
        .method("heal", "(F)V"),
        ClassWriter("net/minecraft/world/Named", None).field("ID", "I").method("name", "()Ljava/lang/String;"),
        ClassWriter("net/minecraft/world/Mode", "java/lang/Enum"),
    ]
    jdk = Jdk()
    with tempfile.TemporaryDirectory() as tmp:
        mc_jar = Path(tmp) / "mc.jar"
        write_jar(mc_jar, mc)
        u = Universe("synthetic", [mc_jar])

        def verdict(writer: ClassWriter, extra: list[ClassWriter] = ()) -> Report:
            classes = {}
            for w in [writer, *extra]:
                data = w.bytes()
                info = parse_class(data, True)
                classes[info.name] = info
            return check_jar(classes, u, jdk, "fixture")

        def user(*refs: tuple[str, str, str, str], sup: str = "java/lang/Object") -> ClassWriter:
            w = ClassWriter("com/gmail/nossr50/Fixture", sup)
            for r in refs:
                w.ref(*r)
            return w

        r = verdict(user(("method", "net/minecraft/world/Entity", "tick", "()V")))
        check(not r.unresolved and r.refs >= 2, "a method the owner declares resolves")
        r = verdict(user(("method", "net/minecraft/world/Living", "tick", "()V")))
        check(not r.unresolved, "a method inherited through a superclass resolves")
        r = verdict(user(("field", "net/minecraft/world/Living", "ID", "I")))
        check(not r.unresolved, "a field inherited through a superinterface resolves")
        r = verdict(user(("method", "net/minecraft/world/Living", "name", "()Ljava/lang/String;")))
        check(not r.unresolved, "a default-style method found on a superinterface resolves")
        r = verdict(user(("method", "net/minecraft/world/Entity", "gone", "()V")))
        check(len(r.unresolved) == 1 and "gone" in r.unresolved[0], "a method no version has is UNRESOLVED")
        r = verdict(user(("method", "net/minecraft/world/Entity", "tick", "(I)V")))
        check(len(r.unresolved) == 1, "the right name with the wrong descriptor is UNRESOLVED")
        r = verdict(user(("field", "net/minecraft/world/Entity", "level", "Lnet/minecraft/world/Level;")))
        check(not r.unresolved, "a field resolves by name and type")
        r = verdict(user(("field", "net/minecraft/world/Entity", "level", "Lnet/minecraft/world/Missing;")))
        check(any("Missing" in x for x in r.unresolved), "a descriptor naming a missing class is UNRESOLVED")
        r = verdict(user(("method", "net/minecraft/world/Gone", "tick", "()V")))
        check(len(r.unresolved) == 1 and r.unresolved[0].startswith("class"), "a missing OWNER class is one finding")
        r = verdict(user(sup="net/minecraft/world/Gone"))
        check(len(r.unresolved) == 1, "a missing SUPERCLASS is UNRESOLVED")
        arr = ClassWriter("com/gmail/nossr50/Fixture")
        arr.cls("[[Lnet/minecraft/world/Gone;")
        r = verdict(arr)
        check(len(r.unresolved) == 1, "an array of a missing class is UNRESOLVED")
        # A jar class extending a Minecraft class (a mixin): its own-owned refs walk into Minecraft.
        r = verdict(user(("method", "com/gmail/nossr50/Fixture", "heal", "(F)V"), sup="net/minecraft/world/Living"))
        check(not r.unresolved and r.by_kind["method"] == 1, "a jar-owned ref reaching Minecraft is checked, resolves")
        r = verdict(user(("method", "com/gmail/nossr50/Fixture", "gone", "()V"), sup="net/minecraft/world/Living"))
        check(len(r.unresolved) == 1, "a jar-owned ref reaching Minecraft and missing is UNRESOLVED")
        own = ClassWriter("com/gmail/nossr50/Fixture", "net/minecraft/world/Living").method("shadowed", "()V")
        own.ref("method", "com/gmail/nossr50/Fixture", "shadowed", "()V")
        r = verdict(own)
        check(not r.unresolved, "a member the jar class itself declares (a mixin's shadow) resolves")
        r = verdict(user(("method", "com/gmail/nossr50/Fixture", "anything", "()V")))
        check(r.refs == 0 and not r.unresolved, "a jar-owned ref that never reaches Minecraft is out of scope")
        r = verdict(user(("method", "net/fabricmc/api/Thing", "x", "()V")))
        check(r.refs == 0, "a loader-API ref is out of scope")
        # The JDK fallback: a Minecraft enum's inherited Enum methods.
        if jdk.javap:
            r = verdict(user(("method", "net/minecraft/world/Mode", "ordinal", "()I")))
            check(not r.unresolved, "a JDK method inherited by a Minecraft enum resolves (javap)")
            r = verdict(user(("method", "net/minecraft/world/Mode", "hashCode", "()I")))
            check(not r.unresolved, "a java/lang/Object method two supertypes up resolves (javap)")
            r = verdict(user(("method", "net/minecraft/world/Mode", "ordinalz", "()I")))
            check(len(r.unresolved) == 1, "a method neither Minecraft nor the JDK has is UNRESOLVED")
        else:
            check(False, "javap is on PATH (the JDK fallback cannot be tested without it)")
        # Loader-package classes go to the LOADER-PATCHED list, not the verdict.
        lp = ClassWriter("com/gmail/nossr50/forge/Fixture")
        lp.ref("method", "net/minecraft/world/Entity", "forgeOnly", "()V")
        r = verdict(lp)
        check(not r.unresolved and len(r.loader_patched) == 1, "a loader class's patched-only call is LOADER-PATCHED")
        # The parser itself: a Long / Double constant takes two slots.
        w = ClassWriter("com/gmail/nossr50/Fixture")
        w._add(("L", 1), b"\x05" + struct.pack(">q", 7))
        w.pool.append(b"")  # the phantom second slot
        w.ref("method", "net/minecraft/world/Entity", "gone", "()V")
        r = verdict(w)
        check(len(r.unresolved) == 1, "a two-slot constant does not desynchronise the pool")
        try:
            parse_class(b"\x00\x00\x00\x00", True)
            check(False, "a non-class file is refused")
        except ValueError:
            check(True, "a non-class file is refused")
        u.close()
    print(f"self-test: {passed} passed, {failed} failed")
    return 0 if failed == 0 and passed >= 20 else 1


# --- Main ------------------------------------------------------------------------------------------------------------


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    ap.add_argument("--self-test", action="store_true")
    ap.add_argument("--control", action="store_true", help="the 26.3 node's jar on 26.1 must NOT link")
    ap.add_argument("--node", help="one node (default: every supported_minecraft_versions.<node>)")
    ap.add_argument("--jar", type=Path, help="an explicit jar (needs --versions)")
    ap.add_argument("--versions", help="comma-separated Minecraft versions for --jar")
    ap.add_argument("--list-loader-patched", action="store_true", help="name every LOADER-PATCHED ref")
    args = ap.parse_args()

    st = self_test()
    if args.self_test:
        return st
    if st != 0:
        print("REFUSED: the self-test failed, so a real run's verdict would mean nothing.")
        return 1

    jdk = Jdk()
    try:
        if args.control:
            nodes = declared_versions()
            jar = release_jar("26.3", nodes["26.3"])
            print("CONTROL: the 26.3 node's jar on Minecraft 26.1 (a cross-line jar must not link)")
            code, reports = run(jar, ["26.1"], jdk, False)
            # Both halves must fire: a resolver that accepts every MEMBER would still pass on missing classes alone.
            found = reports[0].unresolved
            members = [x for x in found if not x.startswith("class")]
            classes = [x for x in found if x.startswith("class")]
            if code == 1 and members and classes:
                print(f"CONTROL PASS: {len(members)} member + {len(classes)} class refs unresolved, as they must be")
                return 0
            print(f"CONTROL FAIL: the 26.3 jar on 26.1 left {len(members)} member and {len(classes)} class refs "
                  f"unresolved; both must be above zero, or the resolver resolves what it should not")
            return 1
        if args.jar:
            if not args.versions:
                raise EnvironmentError2("--jar needs --versions")
            code, _ = run(args.jar, [v.strip() for v in args.versions.split(",")], jdk, args.list_loader_patched)
            return code
        nodes = declared_versions()
        if args.node:
            if args.node not in nodes:
                raise EnvironmentError2(f"no supported_minecraft_versions.{args.node} in gradle.properties")
            nodes = {args.node: nodes[args.node]}
        worst = 0
        total = 0
        for node, versions in nodes.items():
            code, reports = run(release_jar(node, versions), versions, jdk, args.list_loader_patched)
            worst = max(worst, code)
            total += len(reports)
        print(f"VERDICT {'PASS' if worst == 0 else 'FAIL'}: {len(nodes)} jars x {total} version cells")
        return worst
    except EnvironmentError2 as e:
        print(f"ENVIRONMENT (exit 2, nothing proven): {e}")
        return 2


if __name__ == "__main__":
    sys.exit(main())
