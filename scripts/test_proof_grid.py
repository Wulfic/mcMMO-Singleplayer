"""Tests for scripts/proof_grid.py (TODO.md §105 B3). No network, no game: lookups and launches are canned.

Run: python -m unittest discover -s scripts -p "test_proof_grid.py" -v (CI's plan job runs every scripts/test_*.py).
"""

from __future__ import annotations

import argparse
import contextlib
import io
import json
import os
import tempfile
import threading
import time
import unittest
from pathlib import Path
from unittest import mock

import proof_grid as pg
import release

# gradle.properties as 2.1.1 pinned it. A copy on purpose: the golden grid below is about these pins, not today's.
PROPS = """\
archives_base_name=mcmmo
java_version=25
mod_version=2.1.1
quilt_loader_version=0.30.2
quilt_unsupported.26.4.1=2026-12-22: no Quilt Loader provides fabricloader 0.20
loader_version.26.4.1=0.20.1
loader_version.26.3=0.19.5
loader_version.26.2=0.19.3
loader_version.26.1.2=0.19.3
loader_floor.26.4.1=0.20.0
loader_floor.26.3=0.19.4
loader_floor.26.2=0.19.3
loader_floor.26.1.2=0.19.3
fabric_version.26.4.1=0.170.0+26.4.1
fabric_version.26.3=0.161.0+26.3
fabric_version.26.2=0.158.0+26.2
fabric_version.26.1.2=0.155.2+26.1.2
neoforge_version.26.4.1=26.4.1.5-beta
neoforge_version.26.3=26.3.0.99
neoforge_version.26.2=26.2.0.93
neoforge_version.26.1.2=26.1.2.124
neoforge_range.26.4.1=[26.4.0.34-beta,26.4.1),[26.4.1.5-beta,26.4.2)
neoforge_range.26.3=[26.3.0.99,26.3.1)
neoforge_range.26.2=[26.2.0.93,26.2.1)
neoforge_range.26.1.2=[26.1.0.19-beta,26.1.1),[26.1.1.15-beta,26.1.2),[26.1.2.124,26.1.3)
forge_version.26.4.1=68.0.1
forge_version.26.3=66.1.9
forge_version.26.2=65.1.5
forge_version.26.1.2=64.1.5
forge_range.26.4.1=[67.0.8,68),[68.0.1,69)
forge_range.26.3=[66.1.9,67)
forge_range.26.2=[65.1.5,66)
forge_range.26.1.2=[62.0.9,63),[63.0.2,64),[64.1.5,65)
supported_minecraft_versions.26.4.1=26.4,26.4.1
supported_minecraft_versions.26.3=26.3
supported_minecraft_versions.26.2=26.2
supported_minecraft_versions.26.1.2=26.1,26.1.1,26.1.2
"""
FABRIC_API = {"26.4.1": "0.170.1+26.4.1", "26.4": "0.170.1+26.4.1", "26.3": "0.170.0+26.3", "26.2": "0.161.2+26.2",
              "26.1.2": "0.155.5+26.1.2", "26.1.1": "0.155.5+26.1.2", "26.1": "0.155.5+26.1.2"}
NEOFORGE = ("26.1.0.0-alpha.9+snapshot-6", "26.1.0.19-beta", "26.1.1.15-beta", "26.1.2.9-beta", "26.1.2.124", "26.1.2.130",
            "26.2.0.93", "26.2.0.95", "26.3.0.99", "26.3.0.119", "26.3.0.120-beta", "26.4.0.34-beta", "26.4.1.5-beta")
PROMOS = {"26.1-latest": "62.0.9", "26.1.1-latest": "63.0.2", "26.1.2-latest": "64.1.9", "26.1.2-recommended": "64.1.8",
          "26.2-recommended": "65.1.10", "26.3-recommended": "66.1.13", "26.4-latest": "67.0.8", "26.4.1-latest": "68.0.2"}

# The grid 2.1.1 was proven on, written by hand in session 156 (TODO.md §104 M4).
GOLDEN = {
    ("fabric", "26.4.1"): {"0.20.1", "0.20.0"}, ("fabric", "26.4"): {"0.20.1"},
    ("fabric", "26.3"): {"0.20.1", "0.19.5", "0.19.4"}, ("fabric", "26.2"): {"0.20.1", "0.19.3"},
    ("fabric", "26.1.2"): {"0.20.1", "0.19.3"}, ("fabric", "26.1.1"): {"0.19.3"}, ("fabric", "26.1"): {"0.19.3"},
    ("quilt", "26.3"): {"0.30.2"}, ("quilt", "26.2"): {"0.30.2"}, ("quilt", "26.1.2"): {"0.30.2"},
    ("quilt", "26.1.1"): {"0.30.2"}, ("quilt", "26.1"): {"0.30.2"},
    ("forge", "26.4.1"): {"68.0.2", "68.0.1"}, ("forge", "26.4"): {"67.0.8"}, ("forge", "26.3"): {"66.1.13", "66.1.9"},
    ("forge", "26.2"): {"65.1.10", "65.1.5"}, ("forge", "26.1.2"): {"64.1.8", "64.1.5"}, ("forge", "26.1.1"): {"63.0.2"},
    ("forge", "26.1"): {"62.0.9"},
    ("neoforge", "26.4.1"): {"26.4.1.5-beta"}, ("neoforge", "26.4"): {"26.4.0.34-beta"},
    ("neoforge", "26.3"): {"26.3.0.119", "26.3.0.99"}, ("neoforge", "26.2"): {"26.2.0.95", "26.2.0.93"},
    ("neoforge", "26.1.2"): {"26.1.2.130", "26.1.2.124"}, ("neoforge", "26.1.1"): {"26.1.1.15-beta"},
    ("neoforge", "26.1"): {"26.1.0.19-beta"},
}
ALL_BANDS = "26.4.1,26.3,26.2,26.1.2"


def canned(url: str) -> str:
    if "meta.fabricmc.net" in url:
        return json.dumps([{"version": "0.21.0", "stable": False}, {"version": "0.20.1", "stable": True},
                           {"version": "0.9.9", "stable": True}])
    if "meta.quiltmc.org" in url:
        return json.dumps([{"version": "0.31.0-beta.9"}, {"version": "0.30.2"}, {"version": "0.4.0"}])
    if "api.modrinth.com" in url:
        mc = next(v for v in FABRIC_API if f"%22{v}%22" in url)
        return json.dumps([{"version_number": "9.9.9+x", "version_type": "beta"},
                           {"version_number": FABRIC_API[mc], "version_type": "release"},
                           {"version_number": "0.9.0+x", "version_type": "release"}])
    if "maven.neoforged.net" in url:
        return "".join(f"<version>{v}</version>\n" for v in NEOFORGE)
    if "promotions_slim" in url:
        return json.dumps({"promos": PROMOS})
    raise AssertionError(f"unexpected lookup: {url}")


def props(text: str = PROPS) -> dict[str, str]:
    return dict(line.split("=", 1) for line in text.splitlines())


def cells(bands=ALL_BANDS, text=PROPS, fetch=canned, **kwargs) -> list[pg.Cell]:
    values = props(text)
    nodes = {n.name: n for n in release.band_layout("mc/26.x", values).nodes}
    return pg.build_cells([nodes[b] for b in bands.split(",")], values, "mcmmo", "2.1.1", pg.Published(fetch), **kwargs)


class PlanTest(unittest.TestCase):
    def test_a_full_release_derives_the_hand_written_2_1_1_grid(self):
        grid = cells()
        got: dict[tuple[str, str], set[str]] = {}
        for c in grid:
            if not c.control:
                got.setdefault((c.loader, c.mc), set()).add(c.build)
        self.assertEqual(GOLDEN, got)
        self.assertEqual(38, sum(not c.control for c in grid))
        self.assertEqual({"fabric-26.4.1-0.20.1-control", "forge-26.4.1-68.0.1-control",
                          "neoforge-26.4.1-26.4.1.5-beta-control", "quilt-26.3-0.30.2-control"},
                         {c.id for c in grid if c.control})
        self.assertEqual({""}, {c.only for c in grid})

    def test_the_newest_fabric_loader_runs_the_newest_fabric_api_and_the_floor_runs_the_pin(self):
        api = {(c.mc, c.build): c.fabric_api for c in cells() if c.loader == "fabric" and not c.control}
        self.assertEqual("0.170.0+26.3", api["26.3", "0.20.1"])
        self.assertEqual("0.161.0+26.3", api["26.3", "0.19.4"])
        self.assertEqual("0.170.0+26.4.1", api["26.4.1", "0.20.0"])

    def test_a_published_build_above_the_declared_range_is_not_claimed(self):
        text = PROPS.replace("forge_range.26.3=[66.1.9,67)", "forge_range.26.3=[66.1.9,66.1.13)")
        self.assertEqual({"66.1.9"}, {c.build for c in cells("26.3", text) if c.loader == "forge"})

    def test_bugfix_filters_every_cell_but_the_one_whole_loader(self):
        grid = cells("26.3,26.1.2", touched="mining.,fishing.", whole={"26.3": "forge", "26.1.2": "quilt"})
        whole = {(c.band, c.loader) for c in grid if not c.only}
        self.assertEqual({("26.3", "forge"), ("26.1.2", "quilt")}, whole)
        self.assertEqual(3, sum(c.band == "26.1.2" and not c.only for c in grid), "every Minecraft version of the band")
        self.assertEqual({"", "mining.,fishing."}, {c.only for c in grid})

    def test_bugfix_refuses_without_a_shipped_whole_loader_per_band(self):
        for whole in ({}, {"26.4.1": "quilt"}, {"26.4.1": "forgee"}, {"26.4.1": "forge", "26.3": "forge"}):
            with self.subTest(whole=whole), self.assertRaises(pg.GridError):
                cells("26.4.1", touched="mining.", whole=whole)
        with self.assertRaises(pg.GridError):
            cells("26.4.1", touched="Mining!", whole={"26.4.1": "forge"})
        with self.assertRaises(pg.GridError):
            cells("26.4.1", whole={"26.4.1": "forge"})

    def test_a_lookup_that_fails_or_finds_nothing_refuses(self):
        def dead(url):
            raise OSError("no network")
        broken = {
            "network": dead,
            "not json": lambda url: "<html>",
            "no stable fabric": lambda url: "[]" if "fabricmc" in url else canned(url),
            "no quilt release": lambda url: '[{"version": "0.31.0-beta.1"}]' if "quiltmc" in url else canned(url),
            "no fabric api": lambda url: "[]" if "modrinth" in url else canned(url),
            "no neoforge": lambda url: "<metadata/>" if "neoforged" in url else canned(url),
            "no forge": lambda url: '{"promos": {}}' if "promotions" in url else canned(url),
        }
        for name, fetch in broken.items():
            with self.subTest(name), self.assertRaises(pg.GridError):
                cells("26.3", fetch=fetch)

    def test_a_range_that_does_not_match_the_versions_refuses(self):
        for bad in ("[62.0.9,63),[63.0.2,64)", "", "[62.0.9,63),[63.0.2,64),[64.1.5,65],", "[90.0.0,91),[63.0.2,64),[64.1.5,65)"):
            text = PROPS.replace("forge_range.26.1.2=[62.0.9,63),[63.0.2,64),[64.1.5,65)", f"forge_range.26.1.2={bad}")
            with self.subTest(bad), self.assertRaises(pg.GridError):
                cells("26.1.2", text)


class CommandTest(unittest.TestCase):
    def cell(self, loader, **kwargs):
        return next(c for c in cells(**kwargs) if c.loader == loader and c.mc == "26.3" and not c.control)

    def test_each_loader_gets_the_arguments_its_scripts_take(self):
        repo = Path("/r")
        jar = "build/release/mcmmo-2.1.1+26.3-Fabric-Quilt-Forge-NeoForge.jar"
        probe = "fabric/versions/26.3/build/libs/mcmmo-fabric-probe-2.1.1+mc26.3.jar"
        command, env = pg.gate_command(self.cell("fabric"), "g3", 25591, repo)
        self.assertEqual(["scripts/boot-check.sh", "--probe", probe, jar, "26.3", "0.20.1", "0.170.0+26.3"], command)
        self.assertTrue(env["BOOT_CHECK_DIR"].endswith("/run/real/fabric/26.3/0.20.1/server"))
        self.assertTrue(env["BOOT_CHECK_DIR"].startswith("/"), "boot-check refuses a drive path")
        self.assertEqual(("26.3", "25591"), (env["MCMMO_NODE"], env["BOOT_CHECK_PORT"]))
        command, _ = pg.gate_command(self.cell("quilt"), "g15", 25591, repo)
        self.assertEqual(["scripts/client-world-check.sh", "--scenarios", "--loader", "quilt", "--loader-version", "0.30.2",
                          "--probe", probe, jar, "26.3", "0.161.0+26.3"], command)
        command, _ = pg.gate_command(self.cell("neoforge"), "g14", 25591, repo)
        self.assertEqual(jar, command[-1], "a NeoForge build names its own Minecraft")
        command, _ = pg.gate_command(self.cell("forge"), "g14", 25591, repo)
        self.assertEqual([jar, "26.3"], command[-2:])

    def test_only_and_control_reach_gate_15_and_never_gate_14(self):
        grid = cells("26.3", touched="mining.", whole={"26.3": "forge"})
        fabric = next(c for c in grid if c.loader == "fabric")
        control = next(c for c in grid if c.control)
        self.assertNotIn("--only", pg.gate_command(fabric, "g14", 1)[0])
        self.assertEqual(["--scenarios", "--only", "mining."], pg.gate_command(fabric, "g15", 1)[0][1:4])
        self.assertEqual(["--scenarios", "--control", "--only", "mining."], pg.gate_command(control, "g15c", 1)[0][1:5])


def output(gate, ran=3, passed=None, failed=0, inconclusive=0, extra=""):
    if gate in ("g3", "g14"):
        return f"{pg.PASS_LINE[gate]} for 26.3\n"
    passed = ran - failed - inconclusive if passed is None else passed
    return f"{extra}      SUMMARY ran={ran} pass={passed} fail={failed} inconclusive={inconclusive}\n{pg.PASS_LINE[gate]} on X\n"


class JudgeTest(unittest.TestCase):
    def test_a_real_pass_is_a_pass(self):
        for gate in ("g3", "g14", "g15"):
            self.assertEqual(0, pg.judge(gate, "", 0, output(gate))["exit"])
        self.assertEqual(0, pg.judge("g15c", "", 0, output("g15c", failed=3))["exit"])
        self.assertEqual(0, pg.judge("g15", "mining.", 0, "PARTIAL\n" + output("g15"))["exit"])

    def test_an_exit_0_that_shows_no_pass_proves_nothing(self):
        bad = {
            "empty": ("g15", "", ""), "boot without its line": ("g3", "", "Done (1.2s)!"),
            "no summary": ("g15", "", pg.PASS_LINE["g15"]), "nothing ran": ("g15", "", output("g15", ran=0)),
            "one short": ("g15", "", output("g15", inconclusive=1)), "partial": ("g15", "", "PARTIAL\n" + output("g15")),
            "a control that passed one": ("g15c", "", output("g15c", failed=2)),
        }
        for name, (gate, only, text) in bad.items():
            with self.subTest(name):
                self.assertEqual(2, pg.judge(gate, only, 0, text)["exit"])

    def test_only_exit_1_is_a_verdict_against_the_mod(self):
        self.assertEqual(1, pg.judge("g14", "", 1, "x")["exit"])
        for code in (2, 137, -1, 3221226091):
            self.assertEqual(2, pg.judge("g14", "", code, "x")["exit"])

    def test_failed_scenarios_are_named_once_and_log_echoes_are_not(self):
        text = output("g15", failed=1, inconclusive=1, extra=(
            "      | [INFO] mcMMO scenarios: FAIL a.b 1 echoed\n      FAIL spears.momentum 6392 score: FAIL x.y 1\n"
            "      INCONCLUSIVE archery.xp.spectral 6505 z\n"))
        self.assertEqual(["FAIL spears.momentum", "INCONCLUSIVE archery.xp.spectral"], pg.judge("g15", "", 1, text)["failed"])


class GridCase(unittest.TestCase):
    """A temporary repo holding every jar the 26.3 band's plan names."""

    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.repo = Path(temp.name)
        (self.repo / "gradle.properties").write_text(PROPS, encoding="utf-8")
        self.cells = cells("26.3")
        for jar in {j for c in self.cells for j in (c.jar, c.probe)}:
            (self.repo / jar).parent.mkdir(parents=True, exist_ok=True)
            (self.repo / jar).write_bytes(jar.encode())
        self.grid = pg.Grid(self.repo / "grid", self.repo)
        self.launched: list[tuple[str, ...]] = []
        self.answers = {}  # (cell game dir, gate) -> (exit, output)
        self.quiet = io.StringIO()
        for redirect in (contextlib.redirect_stderr(self.quiet), contextlib.redirect_stdout(self.quiet)):
            redirect.__enter__()
            self.addCleanup(redirect.__exit__, None, None, None)

    def gate_of(self, command):
        if "--self-test" in command:
            return "self-test"
        if "boot-check" in command[0]:
            return "g3"
        return "g15c" if "--control" in command else "g15" if "--scenarios" in command else "g14"

    def launch(self, command, env, path):
        gate = self.gate_of(command)
        self.launched.append(tuple(command))
        code, text = self.answers.get(gate, (0, output(gate, failed=3 if gate == "g15c" else 0) if gate != "self-test" else ""))
        path.write_text(text, encoding="utf-8")
        return code

    def run_grid(self, lanes=2, retry=False, launch=None):
        self.launched.clear()
        args = argparse.Namespace(lanes=lanes, retry_red=retry)
        return pg.cmd_run(args, self.grid, launch or self.launch)

    def gates(self):
        return [self.gate_of(c) for c in self.launched if "--self-test" not in c]


class RunTest(GridCase):
    def setUp(self):
        super().setUp()
        self.grid.create("2.1.1", "full", self.cells)

    def test_all_green_is_0_and_a_second_run_launches_nothing(self):
        self.assertEqual(0, self.run_grid())
        self.assertEqual(sum(len(c.gates) for c in self.cells), len(self.gates()))
        self.assertEqual(0, self.run_grid())
        self.assertEqual([], self.launched)

    def test_an_unstarted_grid_is_not_green(self):
        self.assertEqual(2, pg.cmd_status(self.grid))

    def test_exit_2_is_never_green_and_runs_again(self):
        self.answers["g14"] = (2, "never launched")
        self.assertEqual(2, self.run_grid())
        self.answers.clear()
        self.assertEqual(0, self.run_grid())
        self.assertEqual({"g14"}, set(self.gates()))

    def test_red_is_1_and_runs_again_only_when_asked(self):
        self.answers["g15"] = (1, output("g15", failed=1, extra="      INCONCLUSIVE fishing.ice 1 x\n"))
        self.assertEqual(1, self.run_grid())
        self.answers.clear()
        self.assertEqual(1, self.run_grid())
        self.assertEqual([], self.gates())
        self.assertEqual(0, self.run_grid(retry=True))
        self.assertEqual({"g15"}, set(self.gates()))

    def test_a_scenario_that_failed_twice_on_a_cell_stays_a_finding_after_a_pass(self):
        self.answers["g15"] = (1, output("g15", failed=1, extra="      FAIL spears.momentum 1 x\n"))
        self.run_grid()
        self.run_grid(retry=True)
        self.answers.clear()
        self.assertEqual(1, self.run_grid(retry=True))
        self.assertIn("spears.momentum failed 2 times", self.quiet.getvalue())

    def test_a_run_cut_off_mid_gate_is_not_green_and_resumes_there(self):
        class PowerCut(Exception):
            pass

        def dies(command, env, path):
            if self.gate_of(command) == "g15":
                path.write_text(output("g15"), encoding="utf-8")  # even a finished-looking log is not a result
                raise PowerCut
            return self.launch(command, env, path)
        with self.assertRaises(PowerCut):
            self.run_grid(lanes=1, launch=dies)
        self.assertEqual(2, pg.cmd_status(self.grid))
        self.assertEqual(0, self.run_grid(lanes=1))
        self.assertEqual("g15", self.gates()[0])
        self.assertEqual(sum(len(c.gates) for c in self.cells) - 2, len(self.gates()))

    def test_a_torn_line_counts_as_not_run_and_spoils_no_other(self):
        self.run_grid()
        lines = self.grid.results_file.read_bytes().split(b"\n")
        self.grid.results_file.write_bytes(b"\n".join(lines[:-1]) + b"\n" + lines[-1][:30])
        self.assertEqual(2, pg.cmd_status(self.grid))
        self.assertEqual(0, self.run_grid())
        self.assertEqual(1, len(self.gates()))

    def test_a_changed_jar_stops_every_lane_before_the_next_launch(self):
        jar = self.repo / self.cells[0].jar

        def rebuilds(command, env, path):
            code = self.launch(command, env, path)
            if self.gate_of(command) == "g3":
                jar.write_bytes(b"rebuilt")
            return code
        with self.assertRaisesRegex(pg.GridError, "changed since the plan"):
            self.run_grid(launch=rebuilds)
        self.assertLessEqual(len(self.gates()), 2, "at most the gate each lane was already running")
        with self.assertRaisesRegex(pg.GridError, "changed since the plan"):
            self.run_grid()
        self.assertEqual([], self.launched)

    def test_a_red_self_test_launches_no_game(self):
        self.answers["self-test"] = (1, "")
        with self.assertRaisesRegex(pg.GridError, "self-test"):
            self.run_grid()
        self.assertEqual([], self.gates())
        self.assertNotEqual(0, pg.cmd_status(self.grid))

    def watched(self, chosen):
        """Runs `chosen` on two lanes; returns (game directories seen in use twice at once, most gates running at once)."""
        self.grid = pg.Grid(self.repo / "watched", self.repo)
        self.grid.create("2.1.1", "full", chosen)
        running, clashes, most, lock = [], [], [0], threading.Lock()

        def watch(command, env, path):
            if "--self-test" not in command:
                game = next(c.game_dir for c in chosen if c.build in command)
                with lock:
                    clashes.extend([game] if game in running else [])
                    running.append(game)
                    most[0] = max(most[0], len(running))
                time.sleep(0.05)
                with lock:
                    running.remove(game)
            return self.launch(command, env, path)
        self.assertEqual(0, self.run_grid(lanes=2, launch=watch))
        self.assertEqual(sum(len(c.gates) for c in chosen), len(self.gates()))
        return clashes, most[0]

    def test_two_cells_never_share_a_game_directory_at_once(self):
        control = next(c for c in self.cells if c.control)
        pair = [next(c for c in self.cells if c.game_dir == control.game_dir and not c.control), control]
        self.assertEqual(([], 1), self.watched(pair))

    def test_lanes_run_different_cells_at_the_same_time(self):
        self.assertEqual(([], 2), self.watched([c for c in self.cells if c.loader == "neoforge" and not c.control]))

    def test_an_old_config_is_renamed_aside_and_kept(self):
        config = self.repo / self.cells[0].game_dir / "client" / "game" / "config" / "mcmmo"
        config.mkdir(parents=True)
        (config / "config.yml").write_text("old", encoding="utf-8")
        self.assertEqual(0, self.run_grid(lanes=1))
        self.assertFalse(config.exists())
        kept = list(config.parent.glob("mcmmo.stale-*/config.yml"))
        self.assertEqual(["old"], [f.read_text(encoding="utf-8") for f in kept])

    def test_a_second_run_on_the_same_grid_is_refused(self):
        with pg.OnlyOne(self.grid.dir / "run.lock"):
            with self.assertRaisesRegex(pg.GridError, "another run"):
                self.run_grid()
        self.assertEqual([], self.launched)
        self.assertEqual(0, self.run_grid())

    def test_lanes_are_bounded(self):
        for lanes in (0, -1, 5):
            with self.subTest(lanes), self.assertRaises(pg.GridError):
                self.run_grid(lanes=lanes)


class PlanCommandTest(GridCase):
    def plan(self, **changes):
        args = dict(branch="mc/26.x", bands="26.3", kind="full", touched="", whole="", dry_run=False, grid=self.grid.dir)
        return pg.cmd_plan(argparse.Namespace(**{**args, **changes}), pg.Published(canned), self.repo)

    def test_it_pins_every_jar_and_never_overwrites_a_plan(self):
        self.assertEqual(0, self.plan())
        plan, planned = self.grid.load()
        self.assertEqual(self.cells, planned)
        self.assertEqual({j for c in planned for j in (c.jar, c.probe)}, set(plan["jars"]))
        before = self.grid.plan_file.read_bytes()
        with self.assertRaisesRegex(pg.GridError, "exists"):
            self.plan()
        self.assertEqual(before, self.grid.plan_file.read_bytes())

    def test_bad_arguments_write_nothing(self):
        for bad, why in (({"bands": ""}, "--bands is empty"), ({"bands": " , "}, "--bands is empty"),
                         ({"bands": "26.9"}, "no such band"), ({"kind": "bugfix"}, "needs --touched"),
                         ({"touched": "mining."}, "needs --touched"),
                         ({"kind": "bugfix", "touched": "mining.", "whole": "26.3=forge,26.3=fabric"}, "twice")):
            with self.subTest(bad), self.assertRaisesRegex(pg.GridError, why):
                self.plan(**bad)
        (self.repo / self.cells[0].jar).unlink()
        with self.assertRaisesRegex(pg.GridError, "cannot read"):
            self.plan()
        self.assertFalse(self.grid.plan_file.exists())

    def test_a_dry_run_writes_nothing(self):
        self.assertEqual(0, self.plan(dry_run=True))
        self.assertFalse(self.grid.dir.exists())

    def test_no_plan_or_an_empty_one_refuses(self):
        with self.assertRaises(pg.GridError):
            self.grid.load()
        self.grid.dir.mkdir()
        self.grid.plan_file.write_text('{"cells": [], "jars": {}}', encoding="utf-8")
        with self.assertRaisesRegex(pg.GridError, "no cells"):
            self.grid.load()


class LaunchTest(unittest.TestCase):
    def test_a_gate_script_sees_the_repo_as_an_absolute_posix_path(self):
        """boot-check deletes only under "$REPO/run/real/", and refuses a $REPO spelled C:/...."""
        with tempfile.TemporaryDirectory() as temp:
            repo = Path(temp).resolve()
            (repo / "where.sh").write_text('echo "$(cd "$(dirname "$0")" && pwd)|$EXTRA"; exit 7\n', encoding="utf-8", newline="\n")
            with mock.patch.dict(os.environ, {"PWD": repo.as_posix()}):
                code = pg.launch_bash(repo)(["where.sh"], {"EXTRA": "x y"}, repo / "out.txt")
            where, extra = (repo / "out.txt").read_text(encoding="utf-8").strip().split("|")
        self.assertEqual((7, "x y"), (code, extra))
        self.assertTrue(where.startswith("/"), where)


@unittest.skipUnless(os.name == "nt", "Windows only")
class GitBashTest(unittest.TestCase):
    def test_it_is_git_bash_and_never_wsl(self):
        self.assertNotIn("system32", pg.git_bash().lower())


if __name__ == "__main__":
    unittest.main()
