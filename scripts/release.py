#!/usr/bin/env python3
"""Release tooling for the band branch's CI (TODO.md §97, 85.J): version plan, publish, and old-release cleanup.

Ported from ../CTCL 10765e8 tools/release.py, reshaped for this repo's layout:

* The band branch is `mc/<major>.x` (today `mc/26.x`). Its nodes are the `supported_minecraft_versions.<node>` keys
  in gradle.properties, and each node ships ONE jar carrying all four loaders (gradle/release.gradle releaseJars):
      mcmmo-<version>+<first>-<last>-Fabric-Quilt-Forge-NeoForge.jar     (or +<only> for a one-version node)
  A node with `quilt_unsupported.<node>=<dated reason>` (TODO.md R-an) drops `Quilt` from its name: ...-Fabric-Forge-NeoForge.jar
* The band owns the tags `v<x.y.z>+<base>` and `v<x.y.z>+<base>-<last>`, where <base> is the band's lowest Minecraft
  version and the label after `+` is the band's whole range (`v2.0.0+26.1-26.3`). The frozen per-line tags
  (`mc26.3-v1.5.2`) never match, so nothing here can touch a frozen release.
* The version is `mod_version` in gradle.properties (D1, TODO.md §97), never derived from commits:
      X-SNAPSHOT   builds, and never releases.
      X            releases as v<X>+<label> when that tag is free on origin.
  Refused (exit 1), because each one is a forgotten bump (ruling R-t): a bare X whose tag already points at another
  commit, and any X (snapshot or not) at or below the newest version the band has released.

    python scripts/release.py plan --branch mc/26.x
        key=value lines on stdout (also appended to $GITHUB_OUTPUT): version, release, tag, jars, nodes, ...
    python scripts/release.py publish --branch mc/26.x --version 2.0.0 --jars-dir <dir> --sha <sha> [--force]
        Refuses unless <dir> holds exactly the planned jars, each declaring <version>+mc<its range> and exactly its
        node's Minecraft versions in all three loaders' metadata. A DRY RUN (prints the release) unless --force; with
        --force it tags, releases every jar as Latest, and reads the release and the Latest badge back.
    python scripts/release.py check-jars --branch mc/26.x --version 2.0.0-SNAPSHOT --jars-dir <dir>
        publish's jar guards alone, on any version (a snapshot too). CI runs it on every push.
    python scripts/release.py cleanup --branch mc/26.x --keep v2.0.1+26.1-26.3 [--force]
        Deletes the band's other tags and releases. A DRY RUN unless --force. Logs every target with its commit and
        the command that restores it.

Every gh / git call goes through one Runner, so scripts/test_release.py drives every refusal with canned output.
"""

from __future__ import annotations

import argparse
import json
import os
import re
import subprocess
import sys
import tempfile
import time
import tomllib
import zipfile
from dataclasses import dataclass
from pathlib import Path
from typing import Callable, Sequence

Runner = Callable[[Sequence[str]], str]

DECLARED = re.compile(r"^(\d+)\.(\d+)\.(\d+)(-SNAPSHOT)?$")
SEMVER = re.compile(r"^(\d+)\.(\d+)\.(\d+)$")
BRANCH = re.compile(r"^mc/(\d+)\.x$")
MC_VERSION = re.compile(r"^\d+\.\d+(?:\.\d+)?$")
# Every jar carries every loader (AGENTS.md: no loader is dropped from a node), in release.gradle's name order.
LOADERS = ("Fabric", "Quilt", "Forge", "NeoForge")
# gradle.properties `quilt_unsupported.<node>=<dated reason>`: Quilt Loader cannot run that node's Fabric jar (R-an).
QUILT_UNSUPPORTED = "quilt_unsupported."
DATED = re.compile(r"\b\d{4}-\d{2}-\d{2}\b")
# The per-node pins a node must have for each loader that builds its own jar; Quilt rides the Fabric jar.
NODE_PINS = ("loader_version", "fabric_version", "neoforge_version", "forge_version")
NEOFORGE_TOML = "META-INF/neoforge.mods.toml"
FORGE_TOML = "META-INF/mods.toml"
FABRIC_JSON = "fabric.mod.json"
MOD_ID = "mcmmo"
NOTES_DIR = "release-notes"


def log(message: str) -> None:
    print(f"release: {message}", file=sys.stderr, flush=True)


class ReleaseError(Exception):
    """A guard refused. Nothing was changed."""


def run_command(args: Sequence[str]) -> str:
    log("$ " + " ".join(args))
    result = subprocess.run(list(args), capture_output=True, text=True, encoding="utf-8")
    if result.returncode != 0:
        raise ReleaseError(f"{args[0]} exited {result.returncode}: {result.stderr.strip()}")
    return result.stdout


# --- versions ---------------------------------------------------------------------------------

def version_key(version: str) -> tuple[int, ...]:
    return tuple(int(part) for part in version.split("."))


def parse_semver(version: str) -> tuple[int, int, int]:
    match = SEMVER.match(version)
    if not match:
        raise ReleaseError(f"not a plain x.y.z version: {version!r}")
    return int(match[1]), int(match[2]), int(match[3])


def parse_declared(value: str) -> tuple[str, bool]:
    """(x.y.z, is_snapshot) for a mod_version; anything else is refused (BandVersionLabelTest holds the same form)."""
    match = DECLARED.match(value)
    if not match:
        raise ReleaseError(f"mod_version {value!r} is not x.y.z or x.y.z-SNAPSHOT")
    base = f"{match[1]}.{match[2]}.{match[3]}"
    if base != ".".join(str(int(p)) for p in base.split(".")):
        raise ReleaseError(f"mod_version {value!r} has a zero-padded segment; Fabric would display it differently")
    return base, bool(match[4])


# --- band layout (mirrors gradle/release.gradle) ----------------------------------------------

def read_properties(path: Path) -> dict[str, str]:
    props = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if line and not line.startswith("#") and "=" in line:
            key, value = line.split("=", 1)
            props[key.strip()] = value.strip()
    return props


@dataclass(frozen=True)
class Node:
    name: str
    versions: tuple[str, ...]
    # Why Quilt cannot run this node's jar (gradle.properties quilt_unsupported.<node>, TODO.md R-an); "" = it can.
    quilt_unsupported: str = ""

    @property
    def loaders(self) -> tuple[str, ...]:
        return tuple(l for l in LOADERS if l != "Quilt" or not self.quilt_unsupported)

    @property
    def label(self) -> str:
        """release.gradle's range: the only version, or first-last."""
        return self.versions[0] if len(self.versions) == 1 else f"{self.versions[0]}-{self.versions[-1]}"

    def jar_name(self, archives: str, version: str) -> str:
        return f"{archives}-{version}+{self.label}-{'-'.join(self.loaders)}.jar"


@dataclass(frozen=True)
class Band:
    branch: str
    major: str
    nodes: tuple[Node, ...]
    archives: str
    declared: str
    java_version: str

    @property
    def base(self) -> str:
        return self.nodes[0].versions[0]

    @property
    def label(self) -> str:
        top = self.nodes[-1].versions[-1]
        return self.base if top == self.base else f"{self.base}-{top}"

    def tag(self, version: str) -> str:
        return f"v{version}+{self.label}"

    def jar_names(self, version: str) -> list[str]:
        return [node.jar_name(self.archives, version) for node in self.nodes]


def band_layout(branch: str, props: dict[str, str]) -> Band:
    match = BRANCH.match(branch)
    if not match:
        raise ReleaseError(f"not a band branch (mc/<major>.x): {branch!r}")
    major = match[1]
    archives = props.get("archives_base_name", "")
    if not archives:
        raise ReleaseError("gradle.properties has no archives_base_name: the jar names come from it")
    java = props.get("java_version", "")
    if not java.isdigit():
        raise ReleaseError(f"gradle.properties java_version={java!r} is not a plain major version")
    prefix = "supported_minecraft_versions."
    nodes = []
    for key, value in props.items():
        if not key.startswith(prefix):
            continue
        name = key.removeprefix(prefix)
        versions = tuple(v.strip() for v in value.split(",") if v.strip())
        if not versions:
            raise ReleaseError(f"{key} lists no Minecraft version")
        for v in versions:
            if not MC_VERSION.match(v):
                raise ReleaseError(f"{key} lists {v!r}, which is not a release version number")
            if v.split(".")[0] != major:
                raise ReleaseError(f"{key} lists {v}, outside band {branch}")
        if list(versions) != sorted(versions, key=version_key) or len(set(versions)) != len(versions):
            raise ReleaseError(f"{key} is not ascending without repeats: {value}")
        if name not in versions:
            raise ReleaseError(f"node {name} does not ship its own Minecraft version ({value})")
        missing = [f"{pin}.{name}" for pin in NODE_PINS if not props.get(f"{pin}.{name}")]
        if missing:
            raise ReleaseError(f"node {name} has no {', '.join(missing)}: every node ships every loader")
        quilt_unsupported = props.get(f"{QUILT_UNSUPPORTED}{name}", "")
        if f"{QUILT_UNSUPPORTED}{name}" in props and not DATED.search(quilt_unsupported):
            raise ReleaseError(f"{QUILT_UNSUPPORTED}{name}={quilt_unsupported!r} carries no date (YYYY-MM-DD): a "
                               "dropped loader needs a dated reason (AGENTS.md Build matrix, TODO.md R-an)")
        nodes.append(Node(name, versions, quilt_unsupported))
    if not nodes:
        raise ReleaseError("gradle.properties declares no supported_minecraft_versions.<node>: nothing to release")
    stray = sorted(k for k in props if k.startswith(QUILT_UNSUPPORTED)
                   and k.removeprefix(QUILT_UNSUPPORTED) not in {n.name for n in nodes})
    if stray:
        raise ReleaseError(f"{', '.join(stray)} names no declared node: a typo would leave Quilt claimed on the real one")
    if all(n.quilt_unsupported for n in nodes):
        raise ReleaseError("every node is quilt_unsupported: Quilt would vanish from the band; that is an owner ruling, "
                           "not a key")
    if not props.get("quilt_loader_version"):
        raise ReleaseError("gradle.properties has no quilt_loader_version: Quilt is a loader in its own right")
    nodes.sort(key=lambda n: version_key(n.versions[0]))
    for low, high in zip(nodes, nodes[1:]):
        if version_key(low.versions[-1]) >= version_key(high.versions[0]):
            raise ReleaseError(f"nodes {low.name} and {high.name} overlap: one Minecraft version, two jars")
    return Band(branch, major, tuple(nodes), archives, props.get("mod_version", ""), java)


def band_tag_pattern(band: Band) -> re.Pattern[str]:
    if not band.base:
        raise ReleaseError("refusing an empty band base")
    return re.compile(rf"^v(\d+\.\d+\.\d+)\+{re.escape(band.base)}(?:-\d+(?:\.\d+)*)?$")


def band_tags(band: Band, tags: Sequence[str]) -> list[str]:
    """The band's own tags, oldest first."""
    pattern = band_tag_pattern(band)
    owned = [t for t in tags if pattern.match(t)]
    return sorted(owned, key=lambda t: parse_semver(pattern.match(t)[1]))


def tag_version(tag: str) -> str:
    return tag[1:].split("+", 1)[0]


# --- remote state -----------------------------------------------------------------------------

def remote_tags(runner: Runner) -> dict[str, str]:
    """Tag name -> commit sha on origin (annotated tags peeled). ls-remote, never `git tag --list` (TODO.md)."""
    tags: dict[str, str] = {}
    for line in runner(["git", "ls-remote", "--tags", "origin"]).splitlines():
        if not line.strip():
            continue
        sha, ref = line.split("\t", 1)
        name = ref.removeprefix("refs/tags/")
        if name.endswith("^{}"):
            tags[name[:-3]] = sha
        else:
            tags.setdefault(name, sha)
    return tags


def release_tags(runner: Runner) -> set[str]:
    out = runner(["gh", "release", "list", "--limit", "1000", "--json", "tagName"])
    return {r["tagName"] for r in json.loads(out or "[]")}


# --- plan -------------------------------------------------------------------------------------

@dataclass(frozen=True)
class Plan:
    band: Band
    version: str
    release: bool
    previous_tag: str
    notes_file: str
    reason: str


def notes_path(root: Path, version: str) -> Path:
    return root / NOTES_DIR / f"{version}.md"


def make_plan(band: Band, tags: dict[str, str], head: str, root: Path) -> Plan:
    base, snapshot = parse_declared(band.declared)
    owned = band_tags(band, list(tags))
    newest = owned[-1] if owned else ""
    if snapshot:
        if newest and parse_semver(base) <= parse_semver(tag_version(newest)):
            raise ReleaseError(f"mod_version {band.declared} is at or below {newest}, which already shipped: "
                               f"set the next version's -SNAPSHOT")
        why = f"{band.declared} is a snapshot: build only, never released"
        return Plan(band, band.declared, False, newest, "", why)
    tag = band.tag(base)
    if tag in tags:
        if tags[tag] != head:
            raise ReleaseError(f"{tag} already shipped commit {tags[tag]}, not {head}: bump mod_version "
                               f"(ruling R-t: a forgotten bump must fail loudly)")
        previous = next((t for t in reversed(owned) if t != tag), "")
        reason = f"{tag} already points at {head}: a re-run, publish checks the release is whole"
    else:
        if newest and parse_semver(base) <= parse_semver(tag_version(newest)):
            raise ReleaseError(f"mod_version {base} is at or below {newest}, which already shipped: bump it")
        previous, reason = newest, f"{tag} is free: release"
    notes = notes_path(root, base)
    major_change = not previous or parse_semver(tag_version(previous))[0] != parse_semver(base)[0]
    if major_change and not notes.is_file():
        raise ReleaseError(f"{base} is a first or major release and has no {NOTES_DIR}/{base}.md: write its notes")
    return Plan(band, base, True, previous, str(notes) if notes.is_file() else "", reason)


def plan_outputs(plan: Plan) -> dict[str, str]:
    band = plan.band
    return {
        "band": band.branch,
        "label": band.label,
        "version": plan.version,
        "release": str(plan.release).lower(),
        "tag": band.tag(plan.version) if plan.release else "",
        "previous_tag": plan.previous_tag,
        "notes_file": plan.notes_file,
        "java_version": band.java_version,
        "nodes": json.dumps([n.name for n in band.nodes]),
        "jars": json.dumps(band.jar_names(plan.version)),
    }


def cmd_plan(args: argparse.Namespace, runner: Runner) -> int:
    root = Path(args.root)
    band = band_layout(args.branch, read_properties(root / "gradle.properties"))
    head = args.sha or runner(["git", "rev-parse", "HEAD"]).strip()
    plan = make_plan(band, remote_tags(runner), head, root)
    log(f"{band.branch}: {plan.reason}; version {plan.version}, label {band.label}, release={plan.release}")
    for node in band.nodes:
        log(f"  node {node.name}: {node.jar_name(band.archives, plan.version)} ({', '.join(node.versions)})")
    lines = "".join(f"{k}={v}\n" for k, v in plan_outputs(plan).items())
    sys.stdout.write(lines)
    if os.environ.get("GITHUB_OUTPUT"):
        with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as out:
            out.write(lines)
    return 0


# --- publish ----------------------------------------------------------------------------------

@dataclass(frozen=True)
class JarClaims:
    """What one release jar declares, per loader."""
    fabric: dict
    neoforge: dict
    forge: dict


def minecraft_range(versions: Sequence[str]) -> str:
    """The exact-release union neoforge/build.gradle and forge/build.gradle write: [26.1],[26.1.1],[26.1.2]."""
    return ",".join(f"[{v}]" for v in versions)


def toml_mod(path: str, text: str, jar: str) -> tuple[dict, dict[str, str]]:
    """The mcmmo [[mods]] entry and its dependencies (modId -> versionRange) from a mods.toml."""
    doc = tomllib.loads(text)
    mods = [m for m in doc.get("mods", []) if m.get("modId") == MOD_ID]
    if len(mods) != 1:
        raise ReleaseError(f"{jar}: {path} declares {len(mods)} {MOD_ID} mods, not 1")
    deps = {d.get("modId", ""): d.get("versionRange", "") for d in doc.get("dependencies", {}).get(MOD_ID, [])}
    return mods[0], deps


def read_claims(jar: Path) -> JarClaims:
    try:
        with zipfile.ZipFile(jar) as z:
            names = set(z.namelist())
            missing = [p for p in (FABRIC_JSON, NEOFORGE_TOML, FORGE_TOML) if p not in names]
            if missing:
                raise ReleaseError(f"{jar.name} has no {', '.join(missing)}: every jar ships every loader")
            fabric = json.loads(z.read(FABRIC_JSON).decode("utf-8"))
            neo_mod, neo_deps = toml_mod(NEOFORGE_TOML, z.read(NEOFORGE_TOML).decode("utf-8"), jar.name)
            forge_mod, forge_deps = toml_mod(FORGE_TOML, z.read(FORGE_TOML).decode("utf-8"), jar.name)
    except (zipfile.BadZipFile, KeyError, ValueError) as error:
        # ValueError covers bad JSON, TOML and UTF-8.
        raise ReleaseError(f"{jar.name}: unreadable loader metadata ({type(error).__name__}: {error})") from error
    return JarClaims({"id": fabric.get("id"), "version": fabric.get("version"), "depends": fabric.get("depends", {})},
                     {"version": neo_mod.get("version"), "deps": neo_deps},
                     {"version": forge_mod.get("version"), "deps": forge_deps})


def check_release_jars(band: Band, version: str, jars_dir: Path) -> list[tuple[Node, Path, JarClaims]]:
    """The planned jars in jars_dir, each proven to declare its own version, range and Minecraft versions."""
    expected = {node.jar_name(band.archives, version): node for node in band.nodes}
    found = {p.name for p in jars_dir.glob("*.jar")}
    if found != set(expected):
        raise ReleaseError(f"{jars_dir} holds {sorted(found)}, but the plan ships exactly {sorted(expected)}")
    checked = []
    for name, node in expected.items():
        path = jars_dir / name
        claims = read_claims(path)
        want = f"{version}+mc{node.label}"
        if claims.fabric["id"] != MOD_ID:
            raise ReleaseError(f"{name}: fabric.mod.json id is {claims.fabric['id']!r}, not {MOD_ID}")
        for loader, declared in (("Fabric", claims.fabric["version"]), ("NeoForge", claims.neoforge["version"]),
                                 ("Forge", claims.forge["version"])):
            if declared != want:
                raise ReleaseError(f"{name}: its {loader} metadata declares {declared!r}, not {want}")
        fabric_mc = claims.fabric["depends"].get("minecraft")
        fabric_mc = [fabric_mc] if isinstance(fabric_mc, str) else fabric_mc
        if fabric_mc != list(node.versions):
            raise ReleaseError(f"{name}: fabric.mod.json claims Minecraft {fabric_mc}, the node ships {list(node.versions)}")
        for loader, deps in (("NeoForge", claims.neoforge["deps"]), ("Forge", claims.forge["deps"])):
            if deps.get("minecraft") != minecraft_range(node.versions):
                raise ReleaseError(f"{name}: its {loader} metadata claims Minecraft {deps.get('minecraft')!r}, "
                                   f"not {minecraft_range(node.versions)}")
        log(f"  {name}: {want} on Minecraft {', '.join(node.versions)}, all three metadata files agree")
        checked.append((node, path, claims))
    return checked


BETA = re.compile(r"\d[\w.]*-beta[\w.]*")


def requirements_table(checked: Sequence[tuple[Node, Path, JarClaims]], quilt: str) -> str:
    """Read from the jars themselves, so the notes state exactly what each jar's metadata enforces."""
    rows = ["| Jar | Minecraft | Fabric / Quilt | NeoForge | Forge |", "|---|---|---|---|---|"]
    betas = []
    for node, path, claims in checked:
        dep = claims.fabric["depends"]
        quilt_cell = ("**not Quilt**: no Quilt Loader can run this Minecraft line yet" if node.quilt_unsupported
                      else f"Quilt Loader {quilt}")
        fabric = (f"Fabric Loader `{dep.get('fabricloader', '?')}`, Fabric API, Forge Config API Port "
                  f"`{dep.get('forgeconfigapiport', '?')}`; {quilt_cell}")
        neo = f"`{claims.neoforge['deps'].get('neoforge', '?')}`"
        forge = (f"`{claims.forge['deps'].get('forge', '?')}`, Forge Config API Port "
                 f"`{claims.forge['deps'].get('forgeconfigapiport', '?')}`")
        rows.append(f"| `{path.name}` | {', '.join(node.versions)} | {fabric} | {neo} | {forge} |")
        betas += [b for b in BETA.findall(claims.neoforge["deps"].get("neoforge", ""))]
    table = "\n".join(rows)
    if betas:
        table += ("\n\nNeoForge has no stable build yet for some of these Minecraft versions, so those floors are "
                  "its newest beta: " + ", ".join(f"`{b}`" for b in betas) + ".")
    return table


def release_notes(band: Band, version: str, checked, quilt: str, notes_file: str, previous: str, sha: str,
                  runner: Runner) -> str:
    parts = []
    if notes_file:
        parts.append(Path(notes_file).read_text(encoding="utf-8").strip())
    parts.append("## Downloads\n\nOne jar per Minecraft line; each jar runs on every loader its name lists.\n\n"
                 + requirements_table(checked, quilt))
    if previous:
        log_lines = runner(["git", "log", "--no-merges", "--format=- %s", f"{previous}..{sha}"]).strip()
        parts.append(f"## Changes since {previous}\n\n{log_lines or '(none)'}")
    parts.append(f"Built from `{sha}`.")
    return "\n\n".join(parts) + "\n"


def release_assets(runner: Runner, tag: str) -> set[str]:
    out = runner(["gh", "release", "view", tag, "--json", "assets"])
    return {a["name"] for a in json.loads(out or "{}").get("assets", [])}


def latest_tag(runner: Runner) -> str:
    return runner(["gh", "api", "repos/{owner}/{repo}/releases/latest", "--jq", ".tag_name"]).strip()


def read_back(runner: Runner, tag: str, names: set[str], tries: int = 3) -> None:
    """The published assets and the Latest badge, read from GitHub. Retried: both can lag the create briefly."""
    for attempt in range(1, tries + 1):
        assets = release_assets(runner, tag)
        latest = latest_tag(runner)
        if assets == names and latest == tag:
            log(f"read back {tag}: {len(assets)} jar(s), and it is the Latest release")
            return
        log(f"read back {tag}, try {attempt}/{tries}: assets {sorted(assets)}, Latest {latest!r}")
        if attempt < tries:
            time.sleep(10)
    if assets != names:
        raise ReleaseError(f"{tag} is published with {sorted(assets)}, not {sorted(names)}: fix the release by hand")
    # §80 / §81: the Latest badge went to the wrong band twice. It is part of what a release must get right.
    raise ReleaseError(f"{tag} is published, but GitHub's Latest release is {latest!r}: fix it by hand "
                       f"(gh release edit {tag} --latest)")


def cmd_publish(args: argparse.Namespace, runner: Runner) -> int:
    root = Path(args.root)
    props = read_properties(root / "gradle.properties")
    band = band_layout(args.branch, props)
    parse_semver(args.version)
    if args.version != band.declared:
        raise ReleaseError(f"--version {args.version} is not gradle.properties' mod_version {band.declared!r}")
    if not re.fullmatch(r"[0-9a-f]{40}", args.sha):
        raise ReleaseError(f"--sha must be a full commit sha, got {args.sha!r}")
    tags = remote_tags(runner)
    plan = make_plan(band, tags, args.sha, root)
    tag = band.tag(args.version)
    checked = check_release_jars(band, args.version, Path(args.jars_dir))
    names = {path.name for _, path, _ in checked}
    if tag in tags and tag in release_tags(runner):
        # make_plan has already refused a tag on another commit; this is a re-run of the same one.
        read_back(runner, tag, names)
        log(f"{tag} is already released at {args.sha} with every jar; nothing to do")
        return 0
    if tag in tags:
        raise ReleaseError(f"{tag} exists at {args.sha} with no release: delete the tag or release it by hand")
    notes = release_notes(band, args.version, checked, props["quilt_loader_version"], plan.notes_file,
                          plan.previous_tag, args.sha, runner)
    title = f"mcMMO {args.version} for Minecraft {band.label}"
    if not args.force:
        log(f"DRY RUN, would release {tag} at {args.sha}: {title}, {len(names)} jar(s), notes:")
        sys.stdout.write(notes)
        return 0
    with tempfile.NamedTemporaryFile("w", encoding="utf-8", suffix=".md", delete=False) as f:
        f.write(notes)
        notes_tmp = f.name
    try:
        runner(["gh", "release", "create", tag, *(str(p) for _, p, _ in checked), "--target", args.sha,
                "--title", title, "--notes-file", notes_tmp, "--latest"])
    finally:
        os.unlink(notes_tmp)
    log(f"released {tag} at {args.sha} with {len(names)} jar(s): {', '.join(sorted(names))}")
    read_back(runner, tag, names)
    return 0


def cmd_check_jars(args: argparse.Namespace, runner: Runner) -> int:
    """publish's jar guards alone, on any version a build can carry (a -SNAPSHOT too): CI runs it on every push."""
    band = band_layout(args.branch, read_properties(Path(args.root) / "gradle.properties"))
    parse_declared(args.version)
    if args.version != band.declared:
        raise ReleaseError(f"--version {args.version} is not gradle.properties' mod_version {band.declared!r}")
    checked = check_release_jars(band, args.version, Path(args.jars_dir))
    log(f"{len(checked)} jar(s) in {args.jars_dir} are exactly the planned ones, and each declares what it ships")
    return 0


# --- cleanup ----------------------------------------------------------------------------------

def cleanup_targets(band: Band, keep: str, tags: dict[str, str], releases: set[str]) -> list[str]:
    """The band's tags/releases to delete, oldest first. Raises instead of guessing."""
    pattern = band_tag_pattern(band)
    if not pattern.match(keep):
        raise ReleaseError(f"keep tag {keep!r} does not belong to band {band.branch} (v<x.y.z>+{band.base}...)")
    if keep not in tags:
        raise ReleaseError(f"keep tag {keep} is not on origin; refusing to clean up around a release that doesn't exist")
    if keep not in releases:
        raise ReleaseError(f"keep tag {keep} has no GitHub release; refusing to clean up")
    owned = band_tags(band, sorted(set(tags) | releases))
    newer = [t for t in owned if parse_semver(tag_version(t)) > parse_semver(tag_version(keep))]
    if newer:
        raise ReleaseError(f"band {band.branch} has tags newer than {keep}: {newer}; refusing to clean up")
    return [t for t in owned if t != keep]


def cmd_cleanup(args: argparse.Namespace, runner: Runner) -> int:
    band = band_layout(args.branch, read_properties(Path(args.root) / "gradle.properties"))
    tags = remote_tags(runner)
    releases = release_tags(runner)
    targets = cleanup_targets(band, args.keep, tags, releases)
    mode = "deleting" if args.force else "DRY RUN, would delete"
    log(f"{band.branch}: keeping {args.keep}; {mode} {len(targets)} older tag(s)")
    for tag in targets:
        sha = tags.get(tag, "unknown")
        log(f"  {tag} at {sha} (restore the tag: git tag {tag} {sha} && git push origin {tag}; "
            f"its jars are gone with the release)")
    if not args.force:
        return 0
    deleted = 0
    for tag in targets:
        if tag in releases:
            runner(["gh", "release", "delete", tag, "--cleanup-tag", "--yes"])
        else:
            runner(["git", "push", "origin", "--delete", f"refs/tags/{tag}"])
        deleted += 1
        log(f"deleted {tag} ({deleted}/{len(targets)})")
    log(f"{band.branch}: deleted {deleted} older tag(s); {args.keep} remains")
    return 0


# --- entry point ------------------------------------------------------------------------------

def parser() -> argparse.ArgumentParser:
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = p.add_subparsers(dest="command", required=True)
    plan = sub.add_parser("plan")
    plan.add_argument("--branch", required=True)
    plan.add_argument("--root", default=".", help="the checkout (gradle.properties, release-notes/)")
    plan.add_argument("--sha", help="the commit being planned (default: git rev-parse HEAD)")
    publish = sub.add_parser("publish")
    publish.add_argument("--branch", required=True)
    publish.add_argument("--root", default=".")
    publish.add_argument("--version", required=True)
    publish.add_argument("--jars-dir", required=True)
    publish.add_argument("--sha", required=True)
    publish.add_argument("--force", action="store_true", help="actually tag and release (default: dry run)")
    check = sub.add_parser("check-jars")
    check.add_argument("--branch", required=True)
    check.add_argument("--root", default=".")
    check.add_argument("--version", required=True)
    check.add_argument("--jars-dir", required=True)
    cleanup = sub.add_parser("cleanup")
    cleanup.add_argument("--branch", required=True)
    cleanup.add_argument("--root", default=".")
    cleanup.add_argument("--keep", required=True)
    cleanup.add_argument("--force", action="store_true", help="actually delete (default: dry run)")
    return p


def main(argv: Sequence[str] | None = None, runner: Runner = run_command) -> int:
    args = parser().parse_args(argv)
    handler = {"plan": cmd_plan, "publish": cmd_publish, "check-jars": cmd_check_jars,
               "cleanup": cmd_cleanup}[args.command]
    try:
        return handler(args, runner)
    except ReleaseError as error:
        log(f"REFUSED: {error}")
        return 1


if __name__ == "__main__":
    sys.exit(main())
