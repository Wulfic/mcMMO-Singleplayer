"""Static checks of .github/workflows/ci.yml against scripts/release.py (TODO.md §97). From ../CTCL 10765e8.

CI runs only on a band push, so a workflow that calls release.py with stale flags, reads a plan output that doesn't
exist, runs a bare Gradle task (Stonecutter runs it in every node), or releases without its gates fails only after
the push. These catch that first. Plain text parsing: the runner's python3 has no PyYAML.
Run: python -m unittest discover -s scripts -p "test_ci_workflow.py" -v
"""

from __future__ import annotations

import contextlib
import io
import re
import shlex
import tempfile
import unittest
from pathlib import Path
from unittest import mock

import release

REPO = Path(__file__).resolve().parent.parent
WORKFLOWS = REPO / ".github" / "workflows"
WORKFLOW = WORKFLOWS / "ci.yml"
BRANCHES = ("common", "fabric", "neoforge", "forge")
# Tasks only the root project has (stonecutter.gradle applies gradle/release.gradle).
ROOT_TASKS = {":releaseJars"}
# :<branch>:<node>:<task>, the branch and node literal or the workflow's loop / matrix variables.
QUALIFIED = re.compile(r"^:(?:common|fabric|neoforge|forge|\$branch):(?:\$NODE|\d+(?:\.\d+)+):[A-Za-z]\w*$")
FLAGS_VARIABLE = re.compile(r"^\$\{?[A-Z_]+\}?$")


def text() -> str:
    return WORKFLOW.read_text(encoding="utf-8")


def workflow_lines() -> list[str]:
    """ci.yml with shell line continuations joined."""
    return re.sub(r"\\\n\s*", " ", text()).splitlines()


def job(name: str) -> list[str]:
    lines = workflow_lines()
    start = lines.index(f"  {name}:")
    end = next((i for i in range(start + 1, len(lines)) if re.match(r"^  \S", lines[i])), len(lines))
    return lines[start:end]


def gradle_tasks(line: str) -> list[str]:
    """The task names on a `./gradlew ...` line, skipping flags, flag variables, and anything after a pipe."""
    command = line.split("./gradlew", 1)[1].split("|", 1)[0]
    return [t for t in shlex.split(command) if not t.startswith("-") and not FLAGS_VARIABLE.match(t)]


def index_of(lines: list[str], needle: str) -> int:
    hits = [i for i, line in enumerate(lines) if needle in line]
    if len(hits) != 1:
        raise AssertionError(f"expected exactly one line with {needle!r}, found {len(hits)}")
    return hits[0]


class WorkflowTest(unittest.TestCase):
    def test_the_old_per_line_workflow_is_gone(self):
        # release.yml triggered on mc/** and tagged mc<VER>-v<version>: next to ci.yml it would release twice.
        self.assertEqual(sorted(p.name for p in WORKFLOWS.glob("*.y*ml")), ["ci.yml"])

    def test_it_runs_on_every_band_push_and_nothing_else(self):
        t = text()
        self.assertIn("on:\n  push:\n    branches: ['mc/26.x']\n  workflow_dispatch:\n", t)
        # scripts/ci-watch.sh expects a run for every push because there is no filter.
        self.assertNotRegex(t, r"(?m)^\s+paths(-ignore)?:")
        self.assertNotIn("pull_request", t)
        self.assertNotIn("schedule", t)

    def test_every_release_call_parses(self):
        calls = [line.split("python3 scripts/release.py", 1)[1] for line in workflow_lines()
                 if "python3 scripts/release.py" in line]
        self.assertEqual(sorted(c.split()[0] for c in calls), ["check-jars", "cleanup", "plan", "publish"])
        for call in calls:
            with self.subTest(call=call.strip()), contextlib.redirect_stderr(io.StringIO()) as err:
                try:
                    release.parser().parse_args(shlex.split(call))
                except SystemExit:
                    self.fail(f"release.py rejects `{call.strip()}`: {err.getvalue().strip()}")

    def test_publish_and_cleanup_act_only_in_the_release_job(self):
        release_job = "\n".join(job("release"))
        for sub in ("publish", "cleanup"):
            [line] = [l for l in workflow_lines() if f"scripts/release.py {sub}" in l]
            self.assertIn(line, release_job, f"{sub} runs outside the release job")
            self.assertIn("--force", line, f"{sub} without --force is a dry run: the release would never happen")
        self.assertIn('--jars-dir release-jars --sha "$GITHUB_SHA"', release_job)
        self.assertIn('--keep "$TAG"', release_job)

    def test_the_release_job_waits_for_every_gate_and_the_plan(self):
        r = "\n".join(job("release"))
        self.assertIn("needs: [plan, test, jars]", r)
        for condition in ("needs.plan.outputs.release == 'true'", "needs.test.result == 'success'",
                          "needs.jars.result == 'success'", "!cancelled()"):
            self.assertIn(condition, r)
        self.assertIn("contents: write", r)
        # Only the release job may write.
        self.assertEqual(text().count("contents: write"), 1)
        self.assertIn("permissions:\n  contents: read\n", text())

    def test_the_plan_job_runs_the_tooling_tests_before_planning(self):
        p = job("plan")
        tests = index_of(p, 'python3 -m unittest discover -s scripts -p "test_*.py"')
        plan = index_of(p, "scripts/release.py plan")
        self.assertLess(tests, plan)
        self.assertIn('--sha "$GITHUB_SHA"', p[plan])

    def test_plan_outputs_the_workflow_reads_exist(self):
        t = text()
        declared = dict(re.findall(r"^ {6}(\w+): \$\{\{ steps\.plan\.outputs\.(\w+) \}\}$", t, re.MULTILINE))
        for key, value in declared.items():
            self.assertEqual(key, value, f"plan job output {key} maps to steps.plan.outputs.{value}")
        read = set(re.findall(r"needs\.plan\.outputs\.(\w+)", t))
        self.assertTrue(read)
        self.assertEqual(read - set(declared), set(), "outputs the workflow reads but the plan job doesn't export")
        with tempfile.TemporaryDirectory() as d:
            band = release.band_layout("mc/26.x", release.read_properties(REPO / "gradle.properties"))
            band = release.Band(band.branch, band.major, band.nodes, band.archives, "9.9.9-SNAPSHOT", band.java_version)
            with mock.patch.object(release, "log"):
                emitted = release.plan_outputs(release.make_plan(band, {}, "a" * 40, Path(d)))
        self.assertEqual(set(declared) - set(emitted), set(), "plan job outputs release.py never prints")

    def test_gradle_tasks_name_their_project_and_node(self):
        lines = [line for line in workflow_lines() if "./gradlew" in line and "chmod" not in line]
        self.assertEqual(len(lines), 2, "expected the gate 1 build and releaseJars")
        for line in lines:
            with self.subTest(line=line.strip()):
                self.assertNotRegex(line, r"=[\"']?\./gradlew", "spell out ./gradlew; don't store it in a variable")
                tasks = gradle_tasks(line)
                self.assertTrue(tasks, "a ./gradlew call with no task")
                bare = [t for t in tasks if t not in ROOT_TASKS and not QUALIFIED.match(t)]
                self.assertEqual(bare, [], "a bare task name runs in every Stonecutter node")

    def test_gate_1_builds_every_branch_in_its_own_invocation_then_reads_the_xml(self):
        t = job("test")
        loop = index_of(t, "for branch in")
        self.assertEqual(t[loop].split("for branch in", 1)[1].split(";")[0].split(), list(BRANCHES))
        build = index_of(t, './gradlew $GRADLE_FLAGS ":$branch:$NODE:build"')
        totals = index_of(t, 'python3 scripts/ci_junit_totals.py --node "$NODE"')
        self.assertLess(loop, build)
        self.assertLess(build, totals)
        self.assertIn("node: ${{ fromJSON(needs.plan.outputs.nodes) }}", "\n".join(t))

    def test_the_jars_job_stages_only_the_planned_jars_then_checks_them(self):
        j = job("jars")
        build = index_of(j, "./gradlew $GRADLE_FLAGS :releaseJars")
        compare = index_of(j, 'if [ "$got" != "$expected" ]; then')
        check = index_of(j, "scripts/release.py check-jars")
        upload = index_of(j, "name: release-jars")
        self.assertLess(build, compare)
        self.assertLess(compare, check)
        self.assertLess(check, upload)

    def test_every_jdk_is_the_planned_level(self):
        # BandToolchainLevelTest: the level lives in gradle.properties (java_version), never in this file.
        t = text()
        uses = re.findall(r"uses: actions/setup-java@\S+\n\s+with:\n\s+distribution: temurin\n\s+java-version: (.+)\n", t)
        self.assertEqual(len(uses), t.count("uses: actions/setup-java@"))
        self.assertEqual(set(uses), {"${{ needs.plan.outputs.java_version }}"})

    def test_setup_gradle_writes_the_cache(self):
        t = text()
        uses = re.findall(r"uses: gradle/actions/setup-gradle@", t)
        writing = re.findall(r"uses: gradle/actions/setup-gradle@\S+\n\s+with:\n\s+cache-read-only: false\n", t)
        self.assertTrue(uses)
        self.assertEqual(len(writing), len(uses), "setup-gradle is read-only off the default branch otherwise")


class GradleTasksTest(unittest.TestCase):
    """The parser the checks above rely on."""

    def test_flags_and_pipes_are_not_tasks(self):
        line = './gradlew $GRADLE_FLAGS -Pmod_version="$VERSION" ":$branch:$NODE:build" :forge:26.3:x | tee a.log'
        self.assertEqual(gradle_tasks(line), [":$branch:$NODE:build", ":forge:26.3:x"])

    def test_bare_and_qualified(self):
        for task in ("build", ":fabric:build", ":fabric:26.3", "releaseJars", ":$LOADER:26.3:build"):
            self.assertIsNone(QUALIFIED.match(task), task)
        for task in (":fabric:26.3:build", ":$branch:$NODE:build", ":common:26.1.2:test"):
            self.assertIsNotNone(QUALIFIED.match(task), task)


if __name__ == "__main__":
    unittest.main()
