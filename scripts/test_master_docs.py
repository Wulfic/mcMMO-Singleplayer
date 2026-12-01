"""Tests for scripts/master-docs.py (TODO.md §99, 85.K). Each refusal is fed its bad input in a throwaway repo, and
every refusal asserts `master` did NOT move.

Run: python -m unittest discover -s scripts -p "test_master_docs.py" -v (CI's plan job runs every scripts/test_*.py).
"""

from __future__ import annotations

import importlib.util
import io
import subprocess
import sys
import tempfile
import unittest
from contextlib import redirect_stderr
from pathlib import Path
from unittest import mock

_SPEC = importlib.util.spec_from_file_location("master_docs", Path(__file__).resolve().parent / "master-docs.py")
md = importlib.util.module_from_spec(_SPEC)
sys.modules["master_docs"] = md  # dataclass resolves postponed annotations through sys.modules
_SPEC.loader.exec_module(md)

BAND_FILES = {
    "stonecutter.gradle": "plugins {}\n",
    "common/src/Main.java": "class Main {}\n",
    "scripts/tool.py": "print()\n",
    "TODO.md": "work\n",
    "README.md": "# mcMMO\nSee [install](wiki/Installation.md), [bands](BANDS.md), [wiki](../../wiki/Skills),\n"
                 "[licence](LICENSE), [site](https://example.org/x) and [top](#top).\n",
    "LICENSE": "GPL\n",
    "McMMO.png": "PNG\n",
    ".gitattributes": "* text=auto\n",
    ".gitignore": "build/\n",
    ".github/FUNDING.yml": "github: x\n",
    ".github/workflows/ci.yml": "on: push\n",
    "wiki/Home.md": "[Installation](Installation) and [Skills](Skills.md)\n",
    "wiki/Installation.md": "back [home](Home)\n",
    "wiki/Skills.md": "skills\n",
    "wiki/schema.json": "{}\n",
    "master-docs/BANDS.md": "| band |\n",
    "master-docs/AGENTS.md": "master is docs only\n",
    "master-docs/.gitignore": "*.tmp\n",
}
EXPECTED_MASTER = {"README.md", "LICENSE", "McMMO.png", ".gitattributes", ".github/FUNDING.yml", "wiki/Home.md",
                   "wiki/Installation.md", "wiki/Skills.md", "wiki/schema.json", "BANDS.md", "AGENTS.md",
                   ".gitignore"}


class Repo:
    def __init__(self, root: Path):
        self.root = str(root)
        self.git("init", "-q", "-b", "master")
        self.git("config", "user.email", "t@example.invalid")
        self.git("config", "user.name", "t")
        self.git("config", "core.autocrlf", "false")

    def git(self, *args: str) -> str:
        return subprocess.run(["git", "-C", self.root, *args], check=True, capture_output=True, text=True).stdout

    def write(self, files: dict[str, str | None]) -> None:
        for path, text in files.items():
            if text is None:
                self.git("rm", "-q", "--", path)
                continue
            target = Path(self.root, path)
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(text.encode())
            self.git("add", "--", path)

    def commit(self, message: str) -> str:
        self.git("commit", "-q", "--allow-empty", "-m", message)
        return self.rev("HEAD")

    def rev(self, ref: str) -> str:
        return self.git("rev-parse", ref).strip()

    def files(self, ref: str) -> set[str]:
        return set(self.git("ls-tree", "-r", "--name-only", ref).split())


class MasterDocsTest(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.repo = Repo(Path(self._tmp.name))
        # master: the old code branch, with wiki pages and the old release workflow
        self.repo.write({"stonecutter.gradle": "old\n", "src/Old.java": "x\n", "README.md": "old\n",
                         "wiki/Home.md": "old home\n", "wiki/Skills.md": "old\n",
                         ".github/workflows/release.yml": "on: push\n"})
        self.repo.commit("old master")
        self.repo.git("checkout", "-q", "-b", "mc/26.x")
        self.repo.write(BAND_FILES)
        self.repo.commit("band")
        # The band stays checked out, as in real use: master is written by ref, never checked out.
        self.master_before = self.repo.rev("master")

    def tearDown(self):
        self._tmp.cleanup()

    def run_tool(self, *args: str) -> tuple[int, str]:
        err = io.StringIO()
        with redirect_stderr(err):
            code = md.main(["--repo", self.repo.root, *args])
        return code, err.getvalue()

    def band(self, files: dict[str, str | None]) -> None:
        self.repo.write(files)
        self.repo.commit("band change")

    def assert_refused(self, needle: str, *args: str) -> None:
        code, err = self.run_tool(*args)
        self.assertEqual(code, 1, err)
        self.assertIn("REFUSED", err)
        self.assertIn(needle, err)
        self.assertEqual(self.repo.rev("master"), self.master_before, "a refusal moved master")

    # --- the good path ---------------------------------------------------------------------------

    def test_dry_run_is_the_default_and_writes_nothing(self):
        code, err = self.run_tool()
        self.assertEqual(code, 0, err)
        flat = " ".join(err.split())
        self.assertIn("DRY RUN", flat)
        self.assertIn("remove src/Old.java", flat)
        self.assertIn("remove .github/workflows/release.yml", flat)
        self.assertIn("12 files; add 9, change 3, remove 3", flat)
        self.assertEqual(self.repo.rev("master"), self.master_before)

    def test_force_writes_exactly_the_allowlist_onto_master(self):
        code, err = self.run_tool("--force")
        self.assertEqual(code, 0, err)
        self.assertEqual(self.repo.files("master"), EXPECTED_MASTER)
        self.assertEqual(self.repo.rev("master^"), self.master_before, "master's new commit is not on top of master")
        self.assertEqual(self.repo.git("show", "master:AGENTS.md"), "master is docs only\n")
        self.assertEqual(self.repo.git("show", "master:.gitignore"), "*.tmp\n", ".gitignore must be master-docs'")
        self.assertEqual(self.repo.git("show", "master:wiki/Home.md"), BAND_FILES["wiki/Home.md"])
        self.assertIn(f"undo (local, before any push): git update-ref refs/heads/master {self.master_before}", err)

    def test_second_run_with_nothing_new_writes_no_commit(self):
        self.assertEqual(self.run_tool("--force")[0], 0)
        written = self.repo.rev("master")
        code, err = self.run_tool("--force")
        self.assertEqual(code, 0, err)
        self.assertIn("nothing to write", err)
        self.assertEqual(self.repo.rev("master"), written)

    def test_a_later_sync_carries_a_wiki_edit(self):
        self.assertEqual(self.run_tool("--force")[0], 0)
        self.band({"wiki/Skills.md": "skills, edited\n"})
        code, err = self.run_tool("--force")
        self.assertEqual(code, 0, err)
        self.assertIn("add 0, change 1, remove 0", err)
        self.assertEqual(self.repo.git("show", "master:wiki/Skills.md"), "skills, edited\n")

    def test_the_band_itself_is_never_touched(self):
        band_before = self.repo.rev("mc/26.x")
        self.assertEqual(self.run_tool("--force")[0], 0)
        self.assertEqual(self.repo.rev("mc/26.x"), band_before)
        self.assertIn("common/src/Main.java", self.repo.files("mc/26.x"))
        self.assertEqual(self.repo.git("status", "--porcelain"), "", "the working tree was touched")

    # --- every refusal, fed its bad input --------------------------------------------------------

    def test_refuses_a_path_outside_the_allowlist(self):
        self.band({"master-docs/scripts/evil.py": "x\n"})
        self.assert_refused("outside master's allowlist")

    def test_allowlist_check_itself(self):
        self.assertEqual(md.outside_allowlist(EXPECTED_MASTER), [])
        self.assertEqual(md.outside_allowlist({"src/A.java", "wiki/x.md", "TODO.md"}), ["TODO.md", "src/A.java"])

    def test_refuses_a_source_that_is_not_a_band(self):
        self.band({"stonecutter.gradle": None})
        self.assert_refused("not a band")

    def test_refuses_master_as_its_own_source(self):
        self.assert_refused("itself", "--source", "master")

    def test_refuses_an_unknown_source(self):
        self.assert_refused("does not name a commit", "--source", "mc/nope")

    def test_refuses_an_empty_readme(self):
        self.band({"README.md": ""})
        self.assert_refused("README.md is missing or empty")

    def test_refuses_a_missing_wiki_home(self):
        self.band({"wiki/Home.md": None, "wiki/Installation.md": "x\n", "README.md": "# r\n"})
        self.assert_refused("wiki/Home.md is missing or empty")

    def test_refuses_a_missing_master_only_file(self):
        self.band({"master-docs/AGENTS.md": None})
        self.assert_refused("AGENTS.md is missing or empty")

    def test_refuses_removing_most_of_masters_wiki(self):
        self.assertEqual(self.run_tool("--force")[0], 0)
        self.master_before = self.repo.rev("master")
        self.band({"wiki/Installation.md": None, "wiki/Skills.md": None, "wiki/schema.json": None,
                   "README.md": "# r\n", "wiki/Home.md": "home\n"})
        self.assert_refused("would remove 3 of master's 4 wiki/ files")
        code, err = self.run_tool("--allow-removals")
        self.assertEqual(code, 0, err)

    def test_refuses_a_broken_relative_link(self):
        self.band({"README.md": "see [plans](plans/completed/)\n"})
        self.assert_refused("README.md -> plans/completed/")

    def test_refuses_a_broken_wiki_page_link(self):
        self.band({"wiki/Skills.md": "see [gone](Nowhere)\n"})
        self.assert_refused("wiki/Skills.md -> Nowhere")

    def test_refuses_to_write_the_checked_out_branch(self):
        self.repo.git("checkout", "-q", "master")
        self.assert_refused("checked out here")

    def test_refuses_when_master_moves_between_read_and_write(self):
        real = md.write_tree

        def racing(repo, docs):
            out = real(repo, docs)
            racer = self.repo.git("commit-tree", "master^{tree}", "-p", "master", "-m", "a racing write").strip()
            self.repo.git("update-ref", "refs/heads/master", racer)
            return out

        with mock.patch.object(md, "write_tree", racing):
            code, err = self.run_tool("--force")
        self.assertEqual(code, 1, err)
        self.assertIn("moved since it was read", err)
        self.assertEqual(self.repo.git("log", "-1", "--format=%s", "master").strip(), "a racing write")

    def test_a_tree_that_lost_a_path_is_never_committed(self):
        real = md.git

        def lossy(repo, args, env=None, stdin=None):
            if args and args[0] == "update-index":
                stdin = "\0".join(r for r in stdin.split("\0") if not r.endswith("\tLICENSE"))
            return real(repo, args, env=env, stdin=stdin)

        with mock.patch.object(md, "git", lossy):
            code, err = self.run_tool("--force")
        self.assertEqual(code, 2, err)
        self.assertIn("does not hold the computed one", err)
        self.assertIn("LICENSE", err)
        self.assertEqual(self.repo.rev("master"), self.master_before)


if __name__ == "__main__":
    unittest.main()
