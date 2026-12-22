"""Tests for scripts/release.py (TODO.md §97). Every refusal is fed its bad input, and every gh / git call is canned.

Run: python -m unittest discover -s scripts -p "test_release.py" -v (CI's plan job runs every scripts/test_*.py).
"""

from __future__ import annotations

import io
import json
import tempfile
import unittest
import zipfile
from contextlib import redirect_stderr, redirect_stdout
from pathlib import Path
from unittest import mock

import release

REPO = Path(__file__).resolve().parent.parent
HEAD = "a" * 40
OTHER = "b" * 40

PROPS = """\
archives_base_name=mcmmo
java_version=25
mod_version={version}
quilt_loader_version=0.30.2
supported_minecraft_versions.26.3=26.3
supported_minecraft_versions.26.2=26.2
supported_minecraft_versions.26.1.2=26.1,26.1.1,26.1.2
""" + "".join(f"{pin}.{node}=1\n" for pin in release.NODE_PINS for node in ("26.1.2", "26.2", "26.3"))

LABEL = "26.1-26.3"
NODES = {"26.1.2": ("26.1", "26.1.1", "26.1.2"), "26.2": ("26.2",), "26.3": ("26.3",)}


def node_label(versions):
    return versions[0] if len(versions) == 1 else f"{versions[0]}-{versions[-1]}"


def toml(version, mc, loader_dep, loader_range):
    return f"""modLoader = "javafml"
[[mods]]
modId = "mcmmo"
version = "{version}"
[[dependencies.mcmmo]]
modId = "{loader_dep}"
versionRange = "{loader_range}"
[[dependencies.mcmmo]]
modId = "forgeconfigapiport"
versionRange = "[26.1.5,)"
[[dependencies.mcmmo]]
modId = "minecraft"
versionRange = "{mc}"
"""


def write_jar(path: Path, version: str, versions, *, fabric_version=None, neo_version=None, forge_version=None,
              fabric_mc=None, neo_mc=None, forge_mc=None, drop=(), neo_range="[26.3.0.99,26.3.1)"):
    want = f"{version}+mc{node_label(versions)}"
    mc_range = ",".join(f"[{v}]" for v in versions)
    files = {
        "fabric.mod.json": json.dumps({"id": "mcmmo", "version": fabric_version or want, "depends": {
            "fabricloader": ">=0.19.3", "minecraft": list(fabric_mc or versions), "forgeconfigapiport": ">=26.1.5"}}),
        "META-INF/neoforge.mods.toml": toml(neo_version or want, neo_mc or mc_range, "neoforge", neo_range),
        "META-INF/mods.toml": toml(forge_version or want, forge_mc or mc_range, "forge", "[66.1.9,67)"),
    }
    with zipfile.ZipFile(path, "w") as z:
        for name, text in files.items():
            if name not in drop:
                z.writestr(name, text)


class Checkout:
    """A temporary checkout: gradle.properties, release-notes/, a jars dir."""

    def __init__(self, version="2.0.0", notes=True, props=None):
        self.dir = tempfile.TemporaryDirectory()
        self.root = Path(self.dir.name)
        (self.root / "gradle.properties").write_text(props or PROPS.format(version=version), encoding="utf-8")
        if notes:
            (self.root / "release-notes").mkdir()
            (self.root / "release-notes" / "2.0.0.md").write_text("# 2.0 is a clean break\n", encoding="utf-8")
        self.jars = self.root / "jars"
        self.jars.mkdir()

    def write_jars(self, version, **overrides):
        for node, versions in NODES.items():
            name = f"mcmmo-{version}+{node_label(versions)}-Fabric-Quilt-Forge-NeoForge.jar"
            write_jar(self.jars / name, version, versions, **overrides.get(node, {}))

    def close(self):
        self.dir.cleanup()


class FakeRunner:
    """Answers each command from a table keyed by its first words; records every call."""

    def __init__(self, tags=None, releases=(), assets=None, latest=""):
        self.calls = []
        self.tags = dict(tags or {})
        self.releases = set(releases)
        self.assets = assets
        self.latest = latest

    def __call__(self, args):
        args = list(args)
        self.calls.append(args)
        if args[:3] == ["git", "ls-remote", "--tags"]:
            return "".join(f"{sha}\trefs/tags/{t}\n" for t, sha in self.tags.items())
        if args[:2] == ["git", "rev-parse"]:
            return HEAD + "\n"
        if args[:2] == ["git", "log"]:
            return "- fix: something\n"
        if args[:3] == ["gh", "release", "list"]:
            return json.dumps([{"tagName": t} for t in sorted(self.releases)])
        if args[:3] == ["gh", "release", "view"]:
            return json.dumps({"assets": [{"name": n} for n in sorted(self.assets or [])]})
        if args[:2] == ["gh", "api"]:
            return self.latest + "\n"
        if args[:3] == ["gh", "release", "create"]:
            # What GitHub would then serve: the uploaded jars, and this tag as Latest.
            self.releases.add(args[3])
            self.tags.setdefault(args[3], HEAD)
            if self.assets is None:
                self.assets = {Path(a).name for a in args if a.endswith(".jar")}
            if not self.latest:
                self.latest = args[3]
            return ""
        if args[:3] in (["gh", "release", "delete"], ["git", "push", "origin"]):
            return ""
        raise AssertionError(f"unexpected command {args}")

    def ran(self, *prefix):
        return [c for c in self.calls if c[:len(prefix)] == list(prefix)]


def run(argv, runner):
    out, err = io.StringIO(), io.StringIO()
    with redirect_stdout(out), redirect_stderr(err), mock.patch("time.sleep"):
        code = release.main(argv, runner)
    return code, out.getvalue(), err.getvalue()


class LayoutTest(unittest.TestCase):
    def layout(self, text, branch="mc/26.x"):
        return release.band_layout(branch, {k: v for k, v in
                                            (l.split("=", 1) for l in text.splitlines() if "=" in l)})

    def test_the_real_gradle_properties_plans_four_jars_quilt_on_all_but_26_4(self):
        # TODO.md §103 / R-an: the 26.4.1 node ships 26.4 + 26.4.1 and is quilt_unsupported.
        band = release.band_layout("mc/26.x", release.read_properties(REPO / "gradle.properties"))
        self.assertEqual(band.label, "26.1-26.4.1")
        self.assertEqual([n.name for n in band.nodes], ["26.1.2", "26.2", "26.3", "26.4.1"])
        self.assertEqual(band.jar_names("2.1.0"), [
            "mcmmo-2.1.0+26.1-26.1.2-Fabric-Quilt-Forge-NeoForge.jar",
            "mcmmo-2.1.0+26.2-Fabric-Quilt-Forge-NeoForge.jar",
            "mcmmo-2.1.0+26.3-Fabric-Quilt-Forge-NeoForge.jar",
            "mcmmo-2.1.0+26.4-26.4.1-Fabric-Forge-NeoForge.jar"])

    def test_the_jar_names_match_release_gradle(self):
        # release.gradle releaseName: "${base}-${version}+${range}-${loaders.join('-')}.jar", the range first-last.
        text = (REPO / "gradle" / "release.gradle").read_text(encoding="utf-8")
        self.assertIn("\"${base}-${version}+${range}-${loaders.join('-')}.jar\"", text)
        self.assertIn('"${versions.first()}-${versions.last()}"', text)

    def test_refusals(self):
        base = PROPS.format(version="2.0.0")
        cases = {
            "not a band branch": (base, "master"),
            "not a band branch ": (base, "mc/26.3"),
            "archives_base_name": (base.replace("archives_base_name=mcmmo\n", ""), "mc/26.x"),
            "java_version": (base.replace("java_version=25", "java_version=25.0"), "mc/26.x"),
            "no forge_version.26.2": (base.replace("\nforge_version.26.2=1\n", "\n"), "mc/26.x"),
            "outside band": (base.replace("=26.2\n", "=27.2\n"), "mc/26.x"),
            "quilt_loader_version": (base.replace("quilt_loader_version=0.30.2\n", ""), "mc/26.x"),
            "overlap": (base.replace("=26.2\n", "=26.1.2,26.2\n"), "mc/26.x"),
            "not a release version": (base.replace("=26.3\n", "=26.3-rc1,26.3\n"), "mc/26.x"),
            "does not ship its own": (base.replace("26.2=26.2\n", "26.2=26.2.1\n"), "mc/26.x"),
            "nothing to release": ("archives_base_name=mcmmo\njava_version=25\nquilt_loader_version=1\n", "mc/26.x"),
        }
        for expected, (text, branch) in cases.items():
            with self.subTest(expected), self.assertRaises(release.ReleaseError) as caught:
                self.layout(text, branch)
            self.assertIn(expected.strip(), str(caught.exception))

    def test_a_quilt_unsupported_node_drops_quilt_from_its_name_only(self):
        # TODO.md R-an: the key drops Quilt from that node's jar name and from no other node's.
        band = self.layout(PROPS.format(version="2.1.0")
                           + "quilt_unsupported.26.3=2026-12-22: no Quilt Loader provides fabricloader 0.20\n")
        self.assertEqual(band.jar_names("2.1.0"), [
            "mcmmo-2.1.0+26.1-26.1.2-Fabric-Quilt-Forge-NeoForge.jar",
            "mcmmo-2.1.0+26.2-Fabric-Quilt-Forge-NeoForge.jar",
            "mcmmo-2.1.0+26.3-Fabric-Forge-NeoForge.jar"])
        self.assertEqual([n.loaders for n in band.nodes][-1], ("Fabric", "Forge", "NeoForge"))

    def test_quilt_unsupported_refusals(self):
        base = PROPS.format(version="2.1.0")
        cases = {
            "carries no date": base + "quilt_unsupported.26.3=no Quilt yet\n",
            "carries no date ": base + "quilt_unsupported.26.3=\n",
            "names no declared node": base + "quilt_unsupported.26.4=2026-12-22: typo\n",
            "every node is quilt_unsupported": base + "".join(
                f"quilt_unsupported.{n}=2026-12-22: x\n" for n in NODES),
        }
        for expected, text in cases.items():
            with self.subTest(expected), self.assertRaises(release.ReleaseError) as caught:
                self.layout(text)
            self.assertIn(expected.strip(), str(caught.exception))

    def test_the_notes_say_not_quilt_for_a_quilt_unsupported_node(self):
        node = release.Node("26.3", ("26.3",), "2026-12-22: x")
        claims = mock.Mock(fabric={"depends": {"fabricloader": ">=0.20.0", "forgeconfigapiport": ">=26.4.4"}},
                           neoforge={"deps": {"neoforge": "[1,2)"}}, forge={"deps": {"forge": "[1,2)"}})
        table = release.requirements_table([(node, Path("a.jar"), claims),
                                            (release.Node("26.2", ("26.2",)), Path("b.jar"), claims)], "0.30.2")
        rows = table.splitlines()
        self.assertIn("**not Quilt**", rows[2])
        self.assertNotIn("Quilt Loader 0.30.2", rows[2])
        self.assertIn("Quilt Loader 0.30.2", rows[3])

    def test_frozen_and_foreign_tags_are_never_the_bands(self):
        band = self.layout(PROPS.format(version="2.0.0"))
        tags = ["mc26.3-v1.5.2", "mc26.1.2-v1.5.2", "mc1.21.11-v1.5.2", "v3.0.0+27.1-27.2", "v1.0.0+26.10-26.12",
                "v2.0.0+26.1-26.3", "v2.1.0+26.1", "2.0.0+26.1-26.3"]
        self.assertEqual(release.band_tags(band, tags), ["v2.0.0+26.1-26.3", "v2.1.0+26.1"])


class PlanTest(unittest.TestCase):
    def setUp(self):
        self.checkout = None

    def tearDown(self):
        if self.checkout:
            self.checkout.close()

    def plan(self, version, tags=None, notes=True):
        if self.checkout:
            self.checkout.close()
        self.checkout = Checkout(version, notes)
        return run(["plan", "--branch", "mc/26.x", "--root", str(self.checkout.root), "--sha", HEAD],
                   FakeRunner(tags))

    def outputs(self, out):
        return dict(line.split("=", 1) for line in out.splitlines())

    def test_a_snapshot_never_releases(self):
        code, out, _ = self.plan("2.0.0-SNAPSHOT")
        self.assertEqual(code, 0)
        o = self.outputs(out)
        self.assertEqual((o["release"], o["version"], o["tag"]), ("false", "2.0.0-SNAPSHOT", ""))
        self.assertEqual(json.loads(o["jars"])[0], "mcmmo-2.0.0-SNAPSHOT+26.1-26.1.2-Fabric-Quilt-Forge-NeoForge.jar")
        self.assertEqual(o["java_version"], "25")

    def test_a_snapshot_at_or_below_a_shipped_version_is_refused(self):
        for version in ("2.0.0-SNAPSHOT", "1.9.0-SNAPSHOT"):
            with self.subTest(version):
                code, _, err = self.plan(version, {"v2.0.0+26.1-26.3": OTHER})
                self.assertEqual(code, 1)
                self.assertIn("already shipped", err)

    def test_a_free_bare_version_releases(self):
        code, out, _ = self.plan("2.0.0", {"mc26.3-v1.5.2": OTHER})
        self.assertEqual(code, 0)
        o = self.outputs(out)
        self.assertEqual((o["release"], o["tag"], o["previous_tag"]), ("true", "v2.0.0+26.1-26.3", ""))
        self.assertTrue(o["notes_file"].endswith("2.0.0.md"))

    def test_a_first_release_without_notes_is_refused(self):
        code, _, err = self.plan("2.0.0", notes=False)
        self.assertEqual(code, 1)
        self.assertIn("release-notes/2.0.0.md", err)

    def test_a_major_release_without_notes_is_refused_and_a_minor_one_is_not(self):
        code, _, err = self.plan("3.0.0", {"v2.0.0+26.1-26.3": OTHER}, notes=False)
        self.assertEqual(code, 1)
        self.assertIn("3.0.0.md", err)
        code, out, _ = self.plan("2.1.0", {"v2.0.0+26.1-26.3": OTHER}, notes=False)
        self.assertEqual(code, 0)
        o = self.outputs(out)
        self.assertEqual((o["release"], o["previous_tag"], o["notes_file"]), ("true", "v2.0.0+26.1-26.3", ""))

    def test_a_forgotten_bump_fails_loudly(self):
        # Ruling R-t: the tag already shipped another commit.
        code, _, err = self.plan("2.0.0", {"v2.0.0+26.1-26.3": OTHER})
        self.assertEqual(code, 1)
        self.assertIn("bump mod_version", err)

    def test_a_rerun_of_the_released_commit_is_a_release_again(self):
        code, out, _ = self.plan("2.0.0", {"v2.0.0+26.1-26.3": HEAD})
        self.assertEqual(code, 0)
        self.assertEqual(self.outputs(out)["release"], "true")

    def test_going_backwards_is_refused(self):
        code, _, err = self.plan("2.0.1", {"v2.1.0+26.1-26.3": OTHER})
        self.assertEqual(code, 1)
        self.assertIn("at or below v2.1.0", err)

    def test_a_malformed_mod_version_is_refused(self):
        for version in ("2.0", "2.0.0-beta", "2.0.01", "v2.0.0", ""):
            with self.subTest(version):
                code, _, err = self.plan(version)
                self.assertEqual(code, 1)
                self.assertIn("mod_version", err)


class PublishTest(unittest.TestCase):
    def setUp(self):
        self.checkout = Checkout("2.0.0")

    def tearDown(self):
        self.checkout.close()

    def publish(self, runner, *extra, version="2.0.0", sha=HEAD):
        return run(["publish", "--branch", "mc/26.x", "--root", str(self.checkout.root), "--version", version,
                    "--jars-dir", str(self.checkout.jars), "--sha", sha, *extra], runner)

    def test_a_dry_run_checks_everything_and_creates_nothing(self):
        self.checkout.write_jars("2.0.0")
        runner = FakeRunner()
        code, out, err = self.publish(runner)
        self.assertEqual(code, 0, err)
        self.assertEqual(runner.ran("gh", "release", "create"), [])
        self.assertIn("DRY RUN", err)
        self.assertTrue(out.startswith("# 2.0 is a clean break"), out[:80])
        self.assertIn("mcmmo-2.0.0+26.1-26.1.2-Fabric-Quilt-Forge-NeoForge.jar", out)

    def test_force_releases_every_jar_as_latest_and_reads_it_back(self):
        self.checkout.write_jars("2.0.0")
        runner = FakeRunner()
        code, _, err = self.publish(runner, "--force")
        self.assertEqual(code, 0, err)
        [create] = runner.ran("gh", "release", "create")
        self.assertEqual(create[3], "v2.0.0+26.1-26.3")
        self.assertEqual(sum(a.endswith(".jar") for a in create), 3)
        self.assertIn("--latest", create)
        self.assertEqual(create[create.index("--target") + 1], HEAD)
        self.assertTrue(runner.ran("gh", "api"), "the Latest badge was never read back")
        self.assertIn("it is the Latest release", err)

    def test_a_latest_badge_on_another_release_fails_the_publish(self):
        self.checkout.write_jars("2.0.0")
        code, _, err = self.publish(FakeRunner(latest="mc26.3-v1.5.2"), "--force")
        self.assertEqual(code, 1)
        self.assertIn("Latest release is 'mc26.3-v1.5.2'", err)

    def test_a_release_missing_a_jar_fails_the_read_back(self):
        self.checkout.write_jars("2.0.0")
        code, _, err = self.publish(FakeRunner(assets={"one.jar"}), "--force")
        self.assertEqual(code, 1)
        self.assertIn("fix the release by hand", err)

    def test_a_rerun_of_a_whole_release_does_nothing(self):
        self.checkout.write_jars("2.0.0")
        names = {p.name for p in self.checkout.jars.glob("*.jar")}
        tag = "v2.0.0+26.1-26.3"
        runner = FakeRunner({tag: HEAD}, {tag}, names, tag)
        code, _, err = self.publish(runner, "--force")
        self.assertEqual(code, 0, err)
        self.assertEqual(runner.ran("gh", "release", "create"), [])

    def test_a_tag_on_another_commit_is_refused(self):
        self.checkout.write_jars("2.0.0")
        runner = FakeRunner({"v2.0.0+26.1-26.3": OTHER})
        code, _, err = self.publish(runner, "--force")
        self.assertEqual(code, 1)
        self.assertEqual(runner.ran("gh", "release", "create"), [])

    def test_jar_refusals(self):
        want = "2.0.0+mc26.3"
        cases = {
            "an extra jar": ({}, "stray.jar", "but the plan ships exactly"),
            "a wrong NeoForge version": ({"26.3": {"neo_version": "2.0.0+mc26.2"}}, None, "NeoForge metadata declares"),
            "a wrong Fabric version": ({"26.2": {"fabric_version": "1.5.2+mc26.2"}}, None, "Fabric metadata declares"),
            "a wrong Forge version": ({"26.1.2": {"forge_version": want}}, None, "Forge metadata declares"),
            "a Fabric Minecraft claim": ({"26.1.2": {"fabric_mc": ("26.1", "26.1.2")}}, None, "fabric.mod.json claims"),
            "a NeoForge Minecraft claim": ({"26.3": {"neo_mc": "[26.3],[26.3.1]"}}, None, "NeoForge metadata claims"),
            "a Forge Minecraft claim": ({"26.2": {"forge_mc": "[26.2,)"}}, None, "Forge metadata claims"),
            "no mods.toml": ({"26.3": {"drop": ("META-INF/mods.toml",)}}, None, "every jar ships every loader"),
        }
        for name, (overrides, stray, expected) in cases.items():
            with self.subTest(name):
                for p in self.checkout.jars.glob("*.jar"):
                    p.unlink()
                self.checkout.write_jars("2.0.0", **overrides)
                if stray:
                    (self.checkout.jars / stray).write_bytes(b"")
                runner = FakeRunner()
                code, _, err = self.publish(runner, "--force")
                self.assertEqual(code, 1, name)
                self.assertIn(expected, err)
                self.assertEqual(runner.ran("gh", "release", "create"), [], name)

    def test_a_missing_jar_is_refused(self):
        self.checkout.write_jars("2.0.0")
        next(self.checkout.jars.glob("*26.2-*.jar")).unlink()
        code, _, err = self.publish(FakeRunner(), "--force")
        self.assertEqual(code, 1)
        self.assertIn("but the plan ships exactly", err)

    def test_argument_refusals(self):
        self.checkout.write_jars("2.0.0")
        for extra, expected in ((dict(version="2.0.1"), "is not gradle.properties' mod_version"),
                                (dict(version="2.0.0-SNAPSHOT"), "not a plain x.y.z"),
                                (dict(sha="abc123"), "full commit sha")):
            with self.subTest(expected):
                runner = FakeRunner()
                code, _, err = self.publish(runner, "--force", **extra)
                self.assertEqual(code, 1)
                self.assertIn(expected, err)
                self.assertEqual(runner.ran("gh", "release", "create"), [])

    def test_the_notes_carry_the_beta_floor_and_the_changes_since_the_last_release(self):
        self.checkout.close()
        self.checkout = Checkout("2.1.0", notes=False)
        self.checkout.write_jars("2.1.0", **{"26.1.2": {"neo_range": "[26.1.0.19-beta,26.1.1),[26.1.2.124,26.1.3)"}})
        code, out, err = self.publish(FakeRunner({"v2.0.0+26.1-26.3": OTHER}, {"v2.0.0+26.1-26.3"}), version="2.1.0")
        self.assertEqual(code, 0, err)
        self.assertIn("`26.1.0.19-beta`", out)
        self.assertIn("## Changes since v2.0.0+26.1-26.3", out)
        self.assertIn("- fix: something", out)


class CheckJarsTest(unittest.TestCase):
    def test_a_snapshot_builds_jars_are_checked_too(self):
        checkout = Checkout("2.0.0-SNAPSHOT", notes=False)
        try:
            argv = ["check-jars", "--branch", "mc/26.x", "--root", str(checkout.root), "--version", "2.0.0-SNAPSHOT",
                    "--jars-dir", str(checkout.jars)]
            checkout.write_jars("2.0.0-SNAPSHOT")
            code, _, err = run(argv, FakeRunner())
            self.assertEqual(code, 0, err)
            next(checkout.jars.glob("*26.3-*.jar")).unlink()
            checkout.write_jars("2.0.0-SNAPSHOT", **{"26.3": {"neo_version": "1.5.2-SNAPSHOT+mc26.3"}})
            code, _, err = run(argv, FakeRunner())
            self.assertEqual(code, 1)
            self.assertIn("NeoForge metadata declares", err)
            code, _, err = run(argv[:6] + ["2.0.1-SNAPSHOT"] + argv[7:], FakeRunner())
            self.assertEqual(code, 1)
            self.assertIn("is not gradle.properties' mod_version", err)
        finally:
            checkout.close()


class CleanupTest(unittest.TestCase):
    TAGS = {"v2.0.0+26.1-26.3": "1" * 40, "v2.0.1+26.1-26.3": "2" * 40, "v2.1.0+26.1-26.3": "3" * 40,
            "mc26.3-v1.5.2": "4" * 40, "mc1.21.11-v1.5.2": "5" * 40}

    def setUp(self):
        self.checkout = Checkout("2.1.0")

    def tearDown(self):
        self.checkout.close()

    def cleanup(self, keep, runner, *extra):
        return run(["cleanup", "--branch", "mc/26.x", "--root", str(self.checkout.root), "--keep", keep, *extra],
                   runner)

    def runner(self, releases=None, tags=None):
        tags = tags if tags is not None else self.TAGS
        return FakeRunner(tags, releases if releases is not None else set(tags))

    def deletions(self, runner):
        return runner.ran("gh", "release", "delete") + runner.ran("git", "push", "origin")

    def test_the_default_is_a_dry_run(self):
        runner = self.runner()
        code, _, err = self.cleanup("v2.1.0+26.1-26.3", runner)
        self.assertEqual(code, 0)
        self.assertEqual(self.deletions(runner), [])
        self.assertIn("DRY RUN, would delete 2", err)
        self.assertIn("git tag v2.0.0+26.1-26.3 " + "1" * 40, err)

    def test_force_deletes_the_bands_older_releases_and_never_a_frozen_one(self):
        runner = self.runner(releases={"v2.0.0+26.1-26.3", "v2.1.0+26.1-26.3", "mc26.3-v1.5.2"})
        code, _, err = self.cleanup("v2.1.0+26.1-26.3", runner, "--force")
        self.assertEqual(code, 0, err)
        self.assertEqual(runner.ran("gh", "release", "delete"),
                         [["gh", "release", "delete", "v2.0.0+26.1-26.3", "--cleanup-tag", "--yes"]])
        self.assertEqual(runner.ran("git", "push", "origin"),
                         [["git", "push", "origin", "--delete", "refs/tags/v2.0.1+26.1-26.3"]])
        touched = " ".join(" ".join(c) for c in self.deletions(runner))
        self.assertNotIn("1.5.2", touched)

    def test_refusals_delete_nothing(self):
        cases = {
            "does not belong to band": ("mc26.3-v1.5.2", self.runner()),
            "does not belong to band ": ("", self.runner()),
            "is not on origin": ("v2.2.0+26.1-26.3", self.runner()),
            "has no GitHub release": ("v2.1.0+26.1-26.3", self.runner(releases={"v2.0.0+26.1-26.3"})),
            "newer than": ("v2.0.1+26.1-26.3", self.runner()),
        }
        for expected, (keep, runner) in cases.items():
            with self.subTest(expected):
                code, _, err = self.cleanup(keep, runner, "--force")
                self.assertEqual(code, 1)
                self.assertIn(expected.strip(), err)
                self.assertEqual(self.deletions(runner), [])


if __name__ == "__main__":
    unittest.main()
