#!/usr/bin/env python3
"""Gate 1's verdict for one node: read the JUnit XML each branch wrote, never Gradle's exit code alone (TODO.md §97).

    python scripts/ci_junit_totals.py --node 26.3 [--branch common --branch fabric ...] [--root .]

For every branch (default: common, fabric, neoforge, forge) it sums the <testsuite> attributes under
<branch>/versions/<node>/build/test-results/**/TEST-*.xml and prints one line per branch.

Exit 0: every branch ran at least one test, and none failed or errored.
Exit 1: a branch ran ZERO tests, or any test failed or errored, or an XML file is unreadable.
Exit 2: a branch has no test-results directory at all (the build never got there; nothing was measured).

⚠️ Counted from <testsuite tests= failures= errors= skipped=>, never by counting <testcase> elements: a PASSING
testcase is self-closing, so a parser looking for a child element under it counts zero (gotchas: the mutation harness
that lied first).
"""

from __future__ import annotations

import argparse
import sys
import xml.etree.ElementTree as ET
from dataclasses import dataclass
from pathlib import Path
from typing import Sequence

BRANCHES = ("common", "fabric", "neoforge", "forge")


@dataclass
class Totals:
    files: int = 0
    tests: int = 0
    failures: int = 0
    errors: int = 0
    skipped: int = 0


def branch_totals(results: Path) -> Totals:
    totals = Totals()
    for xml in sorted(results.rglob("TEST-*.xml")):
        try:
            root = ET.parse(xml).getroot()
        except ET.ParseError as error:
            raise ValueError(f"{xml}: unreadable JUnit XML ({error})") from error
        suites = [root] if root.tag == "testsuite" else root.findall("testsuite")
        if not suites:
            raise ValueError(f"{xml}: no <testsuite> in it")
        for suite in suites:
            try:
                totals.tests += int(suite.get("tests", ""))
                totals.failures += int(suite.get("failures", "0"))
                totals.errors += int(suite.get("errors", "0"))
                totals.skipped += int(suite.get("skipped", "0"))
            except ValueError as error:
                raise ValueError(f"{xml}: a <testsuite> count is not a number ({error})") from error
        totals.files += 1
    return totals


def main(argv: Sequence[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--node", required=True)
    ap.add_argument("--branch", action="append", help="repeatable; default: every branch")
    ap.add_argument("--root", default=".")
    args = ap.parse_args(argv)
    if not args.node.strip():
        print("junit: refusing an empty --node", file=sys.stderr)
        return 2
    verdict = 0
    for branch in args.branch or BRANCHES:
        results = Path(args.root) / branch / "versions" / args.node / "build" / "test-results"
        if not results.is_dir():
            print(f"junit: {branch} {args.node}: no {results} - the tests never ran, nothing was measured")
            verdict = max(verdict, 2)
            continue
        try:
            t = branch_totals(results)
        except ValueError as error:
            print(f"junit: {branch} {args.node}: FAIL {error}")
            verdict = max(verdict, 1) if verdict != 2 else 2
            continue
        ok = t.tests > 0 and t.failures == 0 and t.errors == 0
        why = "" if ok else (" - ZERO tests ran" if t.tests == 0 else " - failures")
        print(f"junit: {branch} {args.node}: {'PASS' if ok else 'FAIL'} tests={t.tests} failures={t.failures} "
              f"errors={t.errors} skipped={t.skipped} files={t.files}{why}")
        if not ok and verdict != 2:
            verdict = 1
    return verdict


if __name__ == "__main__":
    sys.exit(main())
