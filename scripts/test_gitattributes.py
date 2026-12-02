"""Tests that a local build packs the same resource bytes CI packs (TODO.md §99 M4).

`processResources` copies resource files byte for byte. With `* text=auto` alone, a Windows checkout
(`core.autocrlf=true`) writes CRLF while CI's ubuntu runner writes LF, so 2.0.0's proven jars and its published jars
differed in 11 - 12 resources (§98 M3). `.gitattributes` now pins `eol=lf`; these tests fail if that is undone, or if
a working tree has drifted from its committed bytes anyway (an editor writing CRLF into a resource).

Run: python -m unittest discover -s scripts -p "test_gitattributes.py" -v (CI's plan job runs every scripts/test_*.py).
"""

from __future__ import annotations

import subprocess
import unittest
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent

# Measured 2026-12-02: 434 tracked files under */src/main/resources/. A floor well under that, so a path change that
# empties the list fails loudly instead of passing over zero files.
MIN_RESOURCES = 400


def _git(*args: str, stdin: bytes | None = None) -> bytes:
    return subprocess.run(["git", *args], cwd=REPO, input=stdin, check=True, capture_output=True).stdout


def _resources() -> list[str]:
    out = _git("ls-files", "-z").decode("utf-8")
    return [p for p in out.split("\0") if p and "/src/main/resources/" in p]


def _attrs(paths: list[str]) -> dict[str, dict[str, str]]:
    """`git check-attr eol text` for each path: {path: {"eol": ..., "text": ...}}."""
    raw = _git("check-attr", "-z", "--stdin", "eol", "text", stdin="\0".join(paths).encode("utf-8") + b"\0")
    fields = raw.decode("utf-8").split("\0")
    result: dict[str, dict[str, str]] = {}
    for i in range(0, len(fields) - 2, 3):
        path, attr, value = fields[i], fields[i + 1], fields[i + 2]
        result.setdefault(path, {})[attr] = value
    return result


def _index_blobs(paths: list[str]) -> dict[str, bytes]:
    """The staged blob of each path, read in one `git cat-file --batch` call."""
    request = "".join(f":{p}\n" for p in paths).encode("utf-8")
    raw = _git("cat-file", "--batch", stdin=request)
    blobs: dict[str, bytes] = {}
    pos = 0
    for p in paths:
        header_end = raw.index(b"\n", pos)
        header = raw[pos:header_end].split()
        if len(header) != 3:
            raise AssertionError(f"git cat-file gave no blob for {p}: {raw[pos:header_end]!r}")
        size = int(header[2])
        blobs[p] = raw[header_end + 1 : header_end + 1 + size]
        pos = header_end + 1 + size + 1
    return blobs


class GitAttributesTest(unittest.TestCase):
    def test_resources_are_numerous_enough_to_mean_something(self):
        self.assertGreaterEqual(len(_resources()), MIN_RESOURCES)

    def test_every_text_resource_checks_out_lf(self):
        resources = _resources()
        attrs = _attrs(resources)
        self.assertEqual(set(attrs), set(resources), "check-attr answered for a different path set")
        text = [p for p in resources if attrs[p]["text"] != "unset"]
        self.assertGreaterEqual(len(text), MIN_RESOURCES, "too few text resources: is every file binary now?")
        wrong = sorted(p for p in text if attrs[p]["eol"] != "lf")
        self.assertEqual(wrong, [], f"{len(wrong)} resource(s) would not check out LF on Windows")

    def test_batch_files_keep_crlf(self):
        self.assertEqual(_attrs(["gradlew.bat"])["gradlew.bat"]["eol"], "crlf")

    def test_working_tree_resources_have_no_cr_their_commit_lacks(self):
        resources = _resources()
        blobs = _index_blobs(resources)
        drifted = []
        for p in resources:
            work = (REPO / p).read_bytes()
            if b"\r" in work and b"\r" not in blobs[p]:
                drifted.append(p)
        self.assertEqual(
            sorted(drifted),
            [],
            f"{len(drifted)} resource(s) hold CR in this working tree but not in git; this jar would differ from "
            "CI's. Re-write them as LF (each must then equal its index blob).",
        )


if __name__ == "__main__":
    unittest.main()
