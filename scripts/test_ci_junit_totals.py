"""Tests for scripts/ci_junit_totals.py: each verdict fed the input that must produce it.

Run: python -m unittest discover -s scripts -p "test_ci_junit_totals.py" -v
"""

from __future__ import annotations

import io
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path

import ci_junit_totals

PASSING = '<testsuite name="A" tests="{n}" failures="0" errors="0" skipped="1"><testcase name="t"/></testsuite>'


class JunitTotalsTest(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.TemporaryDirectory()
        self.root = Path(self.dir.name)

    def tearDown(self):
        self.dir.cleanup()

    def xml(self, branch, text, name="TEST-A.xml", node="26.3"):
        d = self.root / branch / "versions" / node / "build" / "test-results" / "test"
        d.mkdir(parents=True, exist_ok=True)
        (d / name).write_text(text, encoding="utf-8")

    def run_main(self, *branches):
        out = io.StringIO()
        argv = ["--node", "26.3", "--root", str(self.root)] + [a for b in branches for a in ("--branch", b)]
        with redirect_stdout(out):
            code = ci_junit_totals.main(argv)
        return code, out.getvalue()

    def test_every_branch_green_passes_and_sums_every_file(self):
        self.xml("common", PASSING.format(n=3))
        self.xml("common", PASSING.format(n=4), "TEST-B.xml")
        self.xml("fabric", PASSING.format(n=2))
        code, out = self.run_main("common", "fabric")
        self.assertEqual(code, 0, out)
        self.assertIn("common 26.3: PASS tests=7 failures=0 errors=0 skipped=2 files=2", out)

    def test_zero_tests_fails(self):
        self.xml("common", PASSING.format(n=0))
        code, out = self.run_main("common")
        self.assertEqual(code, 1)
        self.assertIn("ZERO tests ran", out)

    def test_an_empty_results_dir_fails_as_zero(self):
        (self.root / "fabric" / "versions" / "26.3" / "build" / "test-results").mkdir(parents=True)
        code, out = self.run_main("fabric")
        self.assertEqual(code, 1)
        self.assertIn("ZERO tests ran", out)

    def test_a_failure_or_an_error_fails(self):
        for attr in ("failures", "errors"):
            with self.subTest(attr):
                self.xml("forge", f'<testsuite tests="5" {attr}="1"><testcase name="t"/></testsuite>')
                code, out = self.run_main("forge")
                self.assertEqual(code, 1)
                self.assertIn(f"{attr}=1", out)

    def test_a_missing_branch_is_exit_2_not_a_pass(self):
        self.xml("common", PASSING.format(n=3))
        code, out = self.run_main("common", "neoforge")
        self.assertEqual(code, 2)
        self.assertIn("never ran", out)

    def test_unreadable_xml_fails(self):
        for text in ("<testsuite tests=", '<testsuite tests="x"/>', "<other/>"):
            with self.subTest(text):
                self.xml("common", text)
                code, _ = self.run_main("common")
                self.assertEqual(code, 1)

    def test_an_empty_node_is_refused(self):
        with redirect_stdout(io.StringIO()):
            self.assertEqual(ci_junit_totals.main(["--node", " ", "--root", str(self.root)]), 2)


if __name__ == "__main__":
    unittest.main()
