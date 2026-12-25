#!/usr/bin/env python3
"""The release proof grid (TODO.md §105 D8, B3): which launches a release needs, running them, and the proof table.

A cell is one loader build on one Minecraft version. It runs gate 3 (boot-check.sh), gate 14 (client-world-check.sh) and
gate 15 (client-world-check.sh --scenarios) on the band's RELEASE jar; a control cell runs gate 15 with mcMMO unhooked.

    python scripts/proof_grid.py plan --bands 26.4.1,26.3 --class full
    python scripts/proof_grid.py plan --bands 26.3 --class bugfix --touched mining.,fishing. --whole 26.3=forge
        Looks up every loader's newest published build, and writes run/proof/<mod_version>/plan.json: the cells, and the
        SHA-256 of every jar they prove. Run `./gradlew build releaseJars` first. --dry-run prints the cells only.
        --class is ruling R-au: `full` runs the whole scenario registry on every cell; `bugfix` runs only the touched
        skills, plus the whole registry on ONE loader per band (--whole: rotate it from release to release).
    python scripts/proof_grid.py run [--lanes 2] [--retry-red]
        Both launch gates' --self-test, then the cells. To resume after a crash or a shutdown, run it again: a gate with a
        recorded pass is skipped, one that was cut off runs again. A red gate runs again only with --retry-red.
    python scripts/proof_grid.py status
        The table for plans/proofs/<version>-release-proof.md, and the verdict.

Exit codes (run and status): 0 = every gate of every cell passed. 1 = a red gate, or a scenario that FAILED twice on one
cell: that is a finding, and a later pass does not clear it. 2 = nothing proven yet: refused, unfinished, or a gate that
launched nothing. Exit 2 is never a pass.

⚠️ No Gradle build while it runs: the jars must not change. Their SHA-256 is checked before every gate.
Nothing is deleted. mcMMO configs left by an earlier run are renamed aside, so each cell starts on a fresh one.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import threading
import time
import urllib.parse
import urllib.request
from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Callable, Iterable, Sequence

import release

REPO = Path(__file__).resolve().parent.parent
LOADERS = ("fabric", "quilt", "forge", "neoforge")
CELL_GATES = ("g3", "g14", "g15")
CONTROL_GATE = "g15c"
SELF_TESTS = {"boot-check": "scripts/boot-check.sh", "client-world-check": "scripts/client-world-check.sh"}
# 4 lanes ran out of memory and 3 were running when the PC went down (TODO.md §105 D8).
DEFAULT_LANES = 2
MAX_LANES = 4
FIRST_PORT = 25591
# What each gate prints when it passes. An exit 0 without it proved nothing.
PASS_LINE = {"g3": "✅ boot-check PASSED", "g14": "✅ client-world-check PASSED", "g15": "✅ gate 15 PASSED",
             "g15c": "✅ gate 15 CONTROL held"}
SUMMARY = re.compile(r"^\s*SUMMARY ran=(\d+) pass=(\d+) fail=(\d+) inconclusive=(\d+)\s*$", re.M)
SCENARIO = re.compile(r"^\s*(FAIL|INCONCLUSIVE) ([a-z][a-z0-9_]*(?:\.[a-z0-9_]+)+) ", re.M)
ONLY = re.compile(r"^[a-z][a-z_.]*(,[a-z][a-z_.]*)*$")  # client-world-check.sh's own --only form
SEGMENT = re.compile(r"\[([^,\[\]()]+),([^,\[\]()]+)\)")
PLAIN = re.compile(r"^\d+\.\d+\.\d+$")

Fetch = Callable[[str], str]


class GridError(Exception):
    """Refused, or nothing could be proven (exit 2)."""


def log(message: str) -> None:
    print(f"proof-grid: {message}", file=sys.stderr, flush=True)


# --- which builds to prove ---------------------------------------------------------------------

def build_key(build: str) -> tuple[int, ...]:
    """Orders loader builds; a pre-release sorts just below its release."""
    number, _, suffix = build.partition("-")
    try:
        return (*(int(p) for p in number.split(".")), 0 if suffix else 1)
    except ValueError:
        raise GridError(f"not a loader build number: {build!r}") from None


def http_get(url: str) -> str:
    request = urllib.request.Request(url, headers={"User-Agent": "mod-build-check"})
    with urllib.request.urlopen(request, timeout=30) as response:
        return response.read().decode("utf-8")


class Published:
    """The newest published build of each loader. A lookup that fails or finds nothing refuses: silently proving only the
    pinned builds is how 2.0.0 shipped broken on a NeoForge build inside its own range (TODO.md §98)."""

    def __init__(self, fetch: Fetch = http_get):
        self._fetch = fetch
        self._cache: dict[str, str] = {}

    def _get(self, url: str) -> str:
        if url not in self._cache:
            try:
                self._cache[url] = self._fetch(url)
            except (OSError, ValueError) as e:
                raise GridError(f"could not look up the newest builds: {url}: {e}") from e
        return self._cache[url]

    def _json(self, url: str):
        try:
            return json.loads(self._get(url))
        except json.JSONDecodeError as e:
            raise GridError(f"{url} did not answer with JSON: {e}") from e

    @staticmethod
    def _newest(what: str, builds: Iterable[str]) -> str:
        found = list(builds)
        if not found:
            raise GridError(f"no published build found for {what}: the lookup is broken, or nothing exists to prove")
        return max(found, key=build_key)

    def fabric(self) -> str:
        rows = self._json("https://meta.fabricmc.net/v2/versions/loader")
        return self._newest("Fabric Loader", (r["version"] for r in rows if r.get("stable") and PLAIN.match(r["version"])))

    def quilt(self) -> str:
        rows = self._json("https://meta.quiltmc.org/v3/versions/loader")
        return self._newest("Quilt Loader", (r["version"] for r in rows if PLAIN.match(r["version"])))

    def fabric_api(self, mc: str) -> str:
        query = urllib.parse.urlencode({"game_versions": json.dumps([mc]), "loaders": '["fabric"]'})
        rows = self._json(f"https://api.modrinth.com/v2/project/fabric-api/version?{query}")
        found = [r["version_number"] for r in rows if r.get("version_type") == "release"]
        if not found:
            raise GridError(f"no Fabric API release found for Minecraft {mc}")
        return max(found, key=fabric_api_key)

    def neoforge(self, mc: str) -> str:
        """The newest full release; the newest beta only where Minecraft `mc` has no release."""
        text = self._get("https://maven.neoforged.net/releases/net/neoforged/neoforge/maven-metadata.xml")
        line = mc if mc.count(".") == 2 else f"{mc}.0"
        builds = re.findall(rf"<version>({re.escape(line)}\.\d+(?:-beta)?)</version>", text)
        return self._newest(f"NeoForge on {mc}", [b for b in builds if "-" not in b] or builds)

    def forge(self, mc: str) -> str:
        """-recommended over -latest (AGENTS.md)."""
        promos = self._json("https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json").get("promos", {})
        build = promos.get(f"{mc}-recommended") or promos.get(f"{mc}-latest")
        return self._newest(f"Forge on {mc}", [build] if build else [])


def fabric_api_key(version: str) -> tuple[int, ...]:
    return build_key(version.partition("+")[0])


def segments(key: str, value: str, versions: Sequence[str]) -> dict[str, tuple[str, str]]:
    """A declared loader range, one [low,high) segment per Minecraft version, in order."""
    found = SEGMENT.findall(value)
    if SEGMENT.sub("", value).strip(", ") or len(found) != len(versions):
        raise GridError(f"{key}={value!r} is not one [low,high) segment per Minecraft version ({', '.join(versions)})")
    return dict(zip(versions, found))


@dataclass(frozen=True)
class Cell:
    id: str
    band: str
    loader: str
    build: str
    mc: str
    fabric_api: str  # "" on Forge and NeoForge
    control: bool
    only: str  # "" = the whole registry
    jar: str
    probe: str

    @property
    def gates(self) -> tuple[str, ...]:
        return (CONTROL_GATE,) if self.control else CELL_GATES

    @property
    def game_dir(self) -> str:
        """Every gate of a loader build runs in this directory, so two cells that share it never run at once."""
        return f"run/real/{self.loader}/{self.mc}/{self.build}"


def cell_builds(node: release.Node, props: dict[str, str], published: Published) -> list[tuple[str, str, str, str]]:
    """(loader, build, Minecraft version, Fabric API) for every cell of one band."""
    name, own = node.name, node.name
    cells: list[tuple[str, str, str, str]] = []

    def add(*cell: str) -> None:
        if cell not in cells:
            cells.append(cell)

    pin, floor = props[f"loader_version.{name}"], props.get(f"loader_floor.{name}", "")
    pin_api = props[f"fabric_version.{name}"]
    if not floor:
        raise GridError(f"gradle.properties has no loader_floor.{name}")
    newest_loader = max(published.fabric(), pin, key=build_key)

    def newest_api(mc: str) -> str:
        return max(published.fabric_api(mc), pin_api, key=fabric_api_key)

    for mc in node.versions:
        if mc == own:
            add("fabric", newest_loader, mc, newest_api(mc))
            add("fabric", floor, mc, pin_api)
            if pin != newest_loader:
                add("fabric", pin, mc, pin_api)
        else:
            add("fabric", pin, mc, newest_api(mc))

    if not node.quilt_unsupported:
        quilt = props["quilt_loader_version"]
        for mc in node.versions:
            add("quilt", quilt, mc, pin_api)
        add("quilt", max(published.quilt(), quilt, key=build_key), own, pin_api)

    for loader, newest_of in (("forge", published.forge), ("neoforge", published.neoforge)):
        key = f"{loader}_range.{name}"
        for mc, (low, high) in segments(key, props.get(key, ""), node.versions).items():
            newest = newest_of(mc)
            if build_key(newest) < build_key(low):
                raise GridError(f"{key} starts at {low}, above the newest published build for {mc} ({newest})")
            if build_key(newest) < build_key(high):
                add(loader, newest, mc, "")
            else:
                log(f"{loader} {newest} for {mc} is outside {key}'s [{low},{high}): not claimed, not proven")
            if mc == own:
                add(loader, props[f"{loader}_version.{name}"], mc, "")
            add(loader, low, mc, "")
    return cells


def jars_of(node: release.Node, archives: str, version: str, loader: str) -> tuple[str, str]:
    """(release jar, probe jar), repo-relative. Quilt runs Fabric's probe."""
    side = "fabric" if loader == "quilt" else loader
    return (f"build/release/{node.jar_name(archives, version)}",
            f"{side}/versions/{node.name}/build/libs/{archives}-{side}-probe-{version}+mc{node.label}.jar")


def build_cells(nodes: Sequence[release.Node], props: dict[str, str], archives: str, version: str, published: Published,
                touched: str = "", whole: dict[str, str] | None = None) -> list[Cell]:
    """`touched` set = R-au's bug-fix class: gate 15 is filtered, except on `whole[band]`'s loader."""
    if touched:
        if not ONLY.match(touched):
            raise GridError(f"--touched takes comma-separated scenario id prefixes (mining.,fishing.), got {touched!r}")
        whole = whole or {}
        for node in nodes:
            loaders = [loader.lower() for loader in node.loaders]
            if whole.get(node.name) not in loaders:
                raise GridError(f"--whole must name one loader for band {node.name} ({', '.join(loaders)}): R-au runs the "
                                f"whole registry there; got {whole.get(node.name)!r}")
        if stray := sorted(set(whole) - {n.name for n in nodes}):
            raise GridError(f"--whole names {', '.join(stray)}, which --bands does not")
    elif whole:
        raise GridError("--whole is for --class bugfix; --class full runs the whole registry everywhere")
    cells: list[Cell] = []
    controls: set[str] = set()
    for node in sorted(nodes, key=lambda n: release.version_key(n.versions[0]), reverse=True):
        for loader, build, mc, api in cell_builds(node, props, published):
            jar, probe = jars_of(node, archives, version, loader)
            only = "" if not touched or whole[node.name] == loader else touched
            pin_api = props[f"fabric_version.{node.name}"]
            suffix = f"-fapi{api.partition('+')[0]}" if api and api != pin_api else ""
            cells.append(Cell(f"{loader}-{mc}-{build}{suffix}", node.name, loader, build, mc, api, False, only, jar, probe))
        for loader in LOADERS:
            if loader in controls or (loader == "quilt" and node.quilt_unsupported):
                continue
            controls.add(loader)  # the newest band that ships this loader, on its pinned build
            build = props["quilt_loader_version" if loader == "quilt" else
                          f"{'loader' if loader == 'fabric' else loader}_version.{node.name}"]
            api = props[f"fabric_version.{node.name}"] if loader in ("fabric", "quilt") else ""
            jar, probe = jars_of(node, archives, version, loader)
            cells.append(Cell(f"{loader}-{node.name}-{build}-control", node.name, loader, build, node.name, api, True, touched,
                              jar, probe))
    ids = [c.id for c in cells]
    if not cells or len(set(ids)) != len(ids):
        raise GridError(f"the grid is empty or has a repeated cell: {ids}")
    return cells


# --- the plan and the results on disk ----------------------------------------------------------

def sha256(path: Path) -> str:
    try:
        with path.open("rb") as f:
            return hashlib.file_digest(f, "sha256").hexdigest()
    except OSError as e:
        raise GridError(f"cannot read {path}: {e} (build it with ./gradlew build releaseJars)") from e


class Grid:
    """One grid directory: plan.json (written once), results.jsonl (append only), logs/."""

    def __init__(self, directory: Path, repo: Path = REPO):
        self.dir, self.repo = directory, repo
        self.plan_file, self.results_file = directory / "plan.json", directory / "results.jsonl"
        self._write = threading.Lock()

    def create(self, version: str, kind: str, cells: Sequence[Cell]) -> None:
        shas = {jar: sha256(self.repo / jar) for jar in sorted({j for c in cells for j in (c.jar, c.probe)})}
        plan = {"version": version, "class": kind, "created": stamp(), "jars": shas, "cells": [asdict(c) for c in cells]}
        self.dir.mkdir(parents=True, exist_ok=True)
        try:
            with self.plan_file.open("x", encoding="utf-8", newline="\n") as f:
                json.dump(plan, f, indent=1)
        except FileExistsError:
            raise GridError(f"{self.plan_file} exists, and its results belong to it. Changed jars need a new grid: pass "
                            "another --grid") from None

    def load(self) -> tuple[dict, list[Cell]]:
        try:
            plan = json.loads(self.plan_file.read_text(encoding="utf-8"))
            cells = [Cell(**c) for c in plan["cells"]]
        except (OSError, ValueError, KeyError, TypeError) as e:
            raise GridError(f"no usable plan at {self.plan_file}: {e} (run `plan` first)") from e
        if not cells:
            raise GridError(f"{self.plan_file} holds no cells: nothing would be proven")
        return plan, cells

    def check_jars(self, plan: dict) -> None:
        for jar, want in plan["jars"].items():
            if (got := sha256(self.repo / jar)) != want:
                raise GridError(f"{jar} changed since the plan ({want[:12]} -> {got[:12]}): the results so far are not about "
                                "this jar")

    def record(self, **entry) -> None:
        """One line, on disk before this returns: a power cut loses at most the line being written."""
        line = json.dumps({"at": stamp(), **entry}, ensure_ascii=False)
        with self._write, self.results_file.open("ab") as f:
            f.write(b"\n" + line.encode("utf-8"))  # leading newline: a torn last line never swallows this one
            f.flush()
            os.fsync(f.fileno())

    def results(self) -> list[dict]:
        if not self.results_file.exists():
            return []
        entries = []
        for line in self.results_file.read_bytes().splitlines():
            if not line.strip():
                continue
            try:
                entry = json.loads(line)
                entry["cell"], entry["gate"], entry["exit"]
                entries.append(entry)
            except (ValueError, KeyError, TypeError):
                log(f"skipped a torn line in {self.results_file} (its gate counts as not run): {line[:80]!r}")
        return entries


def stamp() -> str:
    return time.strftime("%Y-%m-%d %H:%M:%S")


# --- reading a gate's output -------------------------------------------------------------------

def judge(gate: str, only: str, code: int, output: str) -> dict:
    """The recorded result: the gate's exit code, unless it claims a pass its own output does not show (then 2)."""
    entry: dict = {"exit": code, "note": "", "failed": []}
    summary = None
    if gate in ("g15", CONTROL_GATE):
        found = SUMMARY.findall(output)
        if found:
            summary = dict(zip(("ran", "pass", "fail", "inconclusive"), map(int, found[-1])))
            entry["note"] = f"{summary['pass']}/{summary['ran']} pass, {summary['fail']} fail, {summary['inconclusive']} inc"
        if gate == "g15":
            entry["failed"] = sorted({f"{verdict} {name}" for verdict, name in SCENARIO.findall(output)})
    if code == 0:
        problem = ""
        if PASS_LINE[gate] not in output:
            problem = f"exit 0 without {PASS_LINE[gate]!r}"
        elif gate in ("g15", CONTROL_GATE):
            wanted = "pass" if gate == "g15" else "fail"
            if not summary or not summary["ran"] or summary[wanted] != summary["ran"]:
                problem = f"exit 0, but the summary does not show every scenario as {wanted}"
            elif not only and "PARTIAL" in output:
                problem = "exit 0 on a PARTIAL run where the whole registry was asked for"
        if problem:
            entry["exit"], entry["note"] = 2, f"nothing proven: {problem}"
    elif code != 1:
        entry["exit"] = 2
        entry["note"] = f"nothing proven (exit {code}) {entry['note']}".strip()
    return entry


def latest(entries: Sequence[dict]) -> dict[tuple[str, str], dict]:
    return {(e["cell"], e["gate"]): e for e in entries}


def findings(entries: Sequence[dict]) -> list[str]:
    """Scenarios that FAILED in two runs of one cell. INCONCLUSIVE could not tell, so it only makes its own run red."""
    counts: dict[tuple[str, str], int] = {}
    for e in entries:
        for verdict, _, name in (f.partition(" ") for f in e.get("failed", [])):
            if verdict == "FAIL":
                counts[e["cell"], name] = counts.get((e["cell"], name), 0) + 1
    return [f"{cell}: {name} failed {n} times" for (cell, name), n in sorted(counts.items()) if n >= 2]


def report(plan: dict, cells: Sequence[Cell], entries: Sequence[dict]) -> tuple[int, str]:
    """(exit code, the proof table)."""
    now, found = latest(entries), findings(entries)
    red = missing = 0
    lines = [f"mcMMO {plan['version']}, class {plan['class']}, planned {plan['created']}", ""]
    lines += [f"- `{jar}` `{digest}`" for jar, digest in plan["jars"].items() if jar.startswith("build/release/")]
    lines += ["", "| cell | gate | result | finished | detail |", "|---|---|---|---|---|"]
    wanted = [("self-test", name, "") for name in SELF_TESTS]
    wanted += [(c.id, gate, c.only) for c in cells for gate in c.gates]
    for cell, gate, only in wanted:
        entry = now.get((cell, gate))
        scope = f"only `{only}`" if only and gate in ("g15", CONTROL_GATE) else ""
        if entry is None:
            missing += 1
            lines.append(f"| `{cell}` | {gate} | not run | | {scope} |")
            continue
        red += entry["exit"] == 1
        missing += entry["exit"] not in (0, 1)
        detail = "; ".join(filter(None, (entry.get("note", ""), scope, ", ".join(entry.get("failed", [])))))
        lines.append(f"| `{cell}` | {gate} | {entry['exit']} | {entry['at']} | {detail} |")
    lines.append("")
    lines += [f"FINDING: {f}" for f in found]
    code = 1 if red or found else 2 if missing else 0
    lines.append(f"{'GREEN' if code == 0 else 'NOT GREEN'}: {len(wanted) - red - missing} of {len(wanted)} gate runs passed, "
                 f"{red} red, {missing} not proven, {len(found)} finding(s); {len(cells)} cells")
    return code, "\n".join(lines)


# --- running -----------------------------------------------------------------------------------

def git_bash() -> str:
    """Windows' own `bash` is WSL, where neither the game nor Gradle's Java exists. Use the one beside git."""
    if os.name != "nt":
        return "bash"
    git = shutil.which("git")
    for parent in Path(git).resolve().parents if git else ():
        if (parent / "bin" / "bash.exe").is_file() and (parent / "usr").is_dir():
            return str(parent / "bin" / "bash.exe")
    raise GridError("Git Bash was not found beside git: the gates are bash scripts")


def posix(path: Path) -> str:
    """The path as the gate scripts spell it: C:\\x -> /c/x."""
    text = path.resolve().as_posix()
    return f"/{text[0].lower()}{text[2:]}" if text[1:2] == ":" else text


def gate_command(cell: Cell, gate: str, port: int, repo: Path = REPO) -> tuple[list[str], dict[str, str]]:
    """(script and arguments, extra environment) for one gate of one cell."""
    env = {"MCMMO_NODE": cell.band}
    target = [cell.jar] + ([] if cell.loader == "neoforge" else [cell.mc])  # a NeoForge build names its Minecraft
    api = [cell.fabric_api] if cell.fabric_api else []
    loader = ["--loader", cell.loader, "--loader-version", cell.build, "--probe", cell.probe]
    if gate == "g3":
        env["BOOT_CHECK_PORT"] = str(port)
        if cell.loader == "fabric":  # boot-check takes Fabric's loader version by position
            env["BOOT_CHECK_DIR"] = posix(repo / cell.game_dir / "server")
            return ["scripts/boot-check.sh", "--probe", cell.probe, *target, cell.build, *api], env
        return ["scripts/boot-check.sh", *loader, *target, *api], env
    mode = {"g14": [], "g15": ["--scenarios"], CONTROL_GATE: ["--scenarios", "--control"]}[gate]
    if cell.only and gate != "g14":
        mode += ["--only", cell.only]
    return ["scripts/client-world-check.sh", *mode, *loader, *target, *api], env


Launch = Callable[[Sequence[str], dict[str, str], Path], int]


def launch_bash(repo: Path) -> Launch:
    bash = git_bash()

    # Started from Git Bash, this process holds PWD=C:/...; a child bash trusts it, `pwd` then prints a drive path, and
    # boot-check refuses its own work directory. Without PWD, bash works it out as /c/....
    inherited = {k: v for k, v in os.environ.items() if k.upper() not in ("PWD", "OLDPWD")}

    def launch(command: Sequence[str], env: dict[str, str], output: Path) -> int:
        with output.open("wb") as out:
            return subprocess.run([bash, *command], cwd=repo, env={**inherited, **env}, stdin=subprocess.DEVNULL,
                                  stdout=out, stderr=subprocess.STDOUT).returncode
    return launch


def set_aside(directory: Path) -> None:
    """Rename an earlier run's mcMMO config away: ConfigLoader back-fills an old one, which the YAML guard reads as a rewrite."""
    if directory.is_dir():
        to = directory.with_name(f"{directory.name}.stale-{time.strftime('%Y%m%d-%H%M%S')}")
        directory.rename(to)
        log(f"set aside {directory} -> {to.name}")


class Runner:
    def __init__(self, grid: Grid, launch: Launch, retry_red: bool = False):
        self.grid, self.launch, self.retry_red = grid, launch, retry_red
        self.plan, self.cells = grid.load()
        self.logs = grid.dir / "logs"
        self._lock = threading.Condition()
        self._busy: set[str] = set()
        self._stop: Exception | None = None

    def todo(self, cell: Cell, now: dict[tuple[str, str], dict]) -> list[str]:
        def due(gate: str) -> bool:
            entry = now.get((cell.id, gate))
            return entry is None or entry["exit"] not in (0, 1) or (entry["exit"] == 1 and self.retry_red)
        return [g for g in cell.gates if due(g)]

    def _run(self, name: str, gate: str, command: Sequence[str], env: dict[str, str]) -> tuple[int, str]:
        output = self.logs / f"{name}.{gate}.{time.strftime('%Y%m%d-%H%M%S')}.txt"
        code = self.launch(command, env, output)
        return code, output.read_text(encoding="utf-8", errors="replace")

    def self_tests(self) -> None:
        """A launch gate whose own self-test is red proves nothing; 2.1.0 shipped with both red and unrecorded (§104 M3)."""
        codes: dict[str, int] = {}

        def one(name: str, script: str) -> None:
            code, _ = self._run("self-test", name, [script, "--self-test"], {})
            codes[name] = code
            self.grid.record(cell="self-test", gate=name, exit=code, note="", failed=[])

        self._together([lambda n=n, s=s: one(n, s) for n, s in SELF_TESTS.items()])
        if bad := {n: codes.get(n) for n in SELF_TESTS if codes.get(n) != 0}:
            raise GridError(f"a gate's --self-test failed ({bad}): no launch was started. See {self.logs}")

    def _together(self, jobs: Sequence[Callable[[], None]]) -> None:
        def guarded(job: Callable[[], None]) -> None:
            try:
                job()
            except Exception as e:  # re-raised below, once every other lane has finished its running gate
                log(f"a lane stopped: {type(e).__name__}: {e}")
                with self._lock:
                    self._stop = self._stop or e
                    self._lock.notify_all()
        threads = [threading.Thread(target=guarded, args=(job,)) for job in jobs]
        for t in threads:
            t.start()
        for t in threads:
            t.join()
        if self._stop:
            raise self._stop

    def _next(self, queue: list[tuple[Cell, list[str]]]) -> tuple[Cell, list[str]] | None:
        """The first queued cell whose game directory no other lane is using; waits when all of them are in use."""
        with self._lock:
            while queue and not self._stop:
                for i, (cell, gates) in enumerate(queue):
                    if cell.game_dir not in self._busy:
                        self._busy.add(cell.game_dir)
                        del queue[i]
                        return cell, gates
                self._lock.wait()
            return None

    def _lane(self, port: int, queue: list[tuple[Cell, list[str]]]) -> None:
        while (picked := self._next(queue)) is not None:
            cell, gates = picked
            try:
                for side in ("server", "client/game"):
                    set_aside(self.grid.repo / cell.game_dir / side / "config" / "mcmmo")
                for gate in gates:
                    if self._stop:
                        return
                    self.grid.check_jars(self.plan)
                    command, env = gate_command(cell, gate, port, self.grid.repo)
                    log(f"{cell.id} {gate} started")
                    code, output = self._run(cell.id, gate, command, env)
                    entry = judge(gate, cell.only, code, output)
                    self.grid.record(cell=cell.id, gate=gate, **entry)
                    log(f"{cell.id} {gate} exit {entry['exit']} {entry['note']} {' '.join(entry['failed'])}".rstrip())
            finally:
                with self._lock:
                    self._busy.discard(cell.game_dir)
                    self._lock.notify_all()

    def run(self, lanes: int) -> None:
        self.grid.check_jars(self.plan)
        self.logs.mkdir(parents=True, exist_ok=True)
        now = latest(self.grid.results())
        queue = [(cell, gates) for cell in self.cells if (gates := self.todo(cell, now))]
        if not queue:
            log("nothing left to run")
            return
        log(f"{len(queue)} of {len(self.cells)} cells to run, on {lanes} lanes")
        self.self_tests()
        self._together([lambda p=FIRST_PORT + n: self._lane(p, queue) for n in range(lanes)])


class OnlyOne:
    """One `run` per grid directory. The OS drops the lock when the process dies, so a crash never leaves a stale one."""

    def __init__(self, path: Path):
        self.path = path

    def __enter__(self) -> "OnlyOne":
        self._file = self.path.open("a+b")
        try:
            if os.name == "nt":
                import msvcrt
                self._file.seek(0)
                msvcrt.locking(self._file.fileno(), msvcrt.LK_NBLCK, 1)
            else:
                import fcntl
                fcntl.flock(self._file, fcntl.LOCK_EX | fcntl.LOCK_NB)
        except OSError as e:
            self._file.close()
            raise GridError(f"another run holds {self.path}: {e}") from e
        return self

    def __exit__(self, *_) -> None:
        self._file.close()


# --- command line ------------------------------------------------------------------------------

def parse_whole(value: str) -> dict[str, str]:
    pairs = [part.partition("=") for part in value.split(",") if part]
    whole = {band.strip(): loader.strip().lower() for band, _, loader in pairs}
    if len(whole) != len(pairs):
        raise GridError(f"--whole names a band twice: {value}")
    return whole


def cmd_plan(args: argparse.Namespace, published: Published, repo: Path = REPO) -> int:
    props = release.read_properties(repo / "gradle.properties")
    band = release.band_layout(args.branch, props)
    nodes = {n.name: n for n in band.nodes}
    asked = [b.strip() for b in args.bands.split(",") if b.strip()]
    if not asked:
        raise GridError(f"--bands is empty: name the bands whose jars change ({', '.join(nodes)}), never 'none means all'")
    if unknown := [b for b in asked if b not in nodes]:
        raise GridError(f"no such band: {', '.join(unknown)} (bands: {', '.join(nodes)})")
    if (args.kind == "bugfix") != bool(args.touched):
        raise GridError("--class bugfix needs --touched <scenario prefixes>, and --class full takes none")
    if not band.declared:
        raise GridError("gradle.properties has no mod_version")
    cells = build_cells([nodes[b] for b in dict.fromkeys(asked)], props, band.archives, band.declared, published, args.touched,
                        parse_whole(args.whole))
    for cell in cells:
        print(f"{cell.id:44} {' '.join(cell.gates):12} {('only ' + cell.only) if cell.only else 'whole registry'}")
    controls = sum(c.control for c in cells)
    print(f"{len(cells) - controls} cells + {controls} controls")
    if args.dry_run:
        return 0
    grid = Grid(args.grid or repo / "run" / "proof" / band.declared, repo)
    grid.create(band.declared, args.kind, cells)
    log(f"wrote {grid.plan_file}")
    return 0


def find_grid(args: argparse.Namespace, repo: Path = REPO) -> Grid:
    if args.grid:
        return Grid(args.grid, repo)
    version = release.read_properties(repo / "gradle.properties").get("mod_version", "")
    if not version:
        raise GridError("gradle.properties has no mod_version; pass --grid")
    return Grid(repo / "run" / "proof" / version, repo)


def cmd_status(grid: Grid) -> int:
    plan, cells = grid.load()
    code, text = report(plan, cells, grid.results())
    print(text)
    return code


def cmd_run(args: argparse.Namespace, grid: Grid, launch: Launch | None = None) -> int:
    if not 1 <= args.lanes <= MAX_LANES:
        raise GridError(f"--lanes is 1 to {MAX_LANES}: each lane is a game client and its server")
    grid.load()
    with OnlyOne(grid.dir / "run.lock"):
        Runner(grid, launch or launch_bash(grid.repo), args.retry_red).run(args.lanes)
    return cmd_status(grid)


def main(argv: Sequence[str] | None = None) -> int:
    for stream in (sys.stdout, sys.stderr):
        if hasattr(stream, "reconfigure"):
            stream.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    commands = parser.add_subparsers(dest="command", required=True)
    plan = commands.add_parser("plan", help="work out the cells and pin the jars")
    plan.add_argument("--branch", default="mc/26.x")
    plan.add_argument("--bands", required=True, help="comma-separated: the bands whose jars change")
    plan.add_argument("--class", dest="kind", required=True, choices=("full", "bugfix"))
    plan.add_argument("--touched", default="", help="bugfix: scenario id prefixes of the skills the fix touches")
    plan.add_argument("--whole", default="", help="bugfix: <band>=<loader>,... the loader that runs the whole registry")
    plan.add_argument("--dry-run", action="store_true", help="print the cells, write nothing")
    run = commands.add_parser("run", help="run, or resume, the grid")
    run.add_argument("--lanes", type=int, default=DEFAULT_LANES)
    run.add_argument("--retry-red", action="store_true", help="also re-run gates whose last result was red")
    status = commands.add_parser("status", help="the proof table and the verdict")
    for sub in (plan, run, status):
        sub.add_argument("--grid", type=Path, help="grid directory (default run/proof/<mod_version>)")
    args = parser.parse_args(argv)
    try:
        if args.command == "plan":
            return cmd_plan(args, Published())
        grid = find_grid(args)
        return cmd_run(args, grid) if args.command == "run" else cmd_status(grid)
    except (GridError, release.ReleaseError) as e:
        log(f"REFUSED: {e}")
        return 2


if __name__ == "__main__":
    sys.exit(main())
