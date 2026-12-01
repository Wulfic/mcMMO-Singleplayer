#!/usr/bin/env python3
"""Write `master` from the band: the ONLY writer of `master` once it is docs only (TODO.md §99, 85.K).

`master` holds docs and no code (owner, session 147). Its whole tree is computed from ONE band commit, with git
plumbing, so `master` is never checked out and no working tree is touched:

    from the band, as is:      README.md, LICENSE, McMMO.png, .gitattributes, .github/FUNDING.yml, wiki/**
    from the band's master-docs/, at the root:   BANDS.md, AGENTS.md, .gitignore

The first run IS the 85.K strip (every other path leaves `master`); every later run is the docs sync. There is no
merge in either direction: `master` is an ancestor of the band, so `git merge master` into a band would apply the
strip's deletions to it (§99 finding 4).

    python scripts/master-docs.py                    # DRY RUN: what master's next commit would add / change / remove
    python scripts/master-docs.py --force            # write it: commit-tree + update-ref, old value checked
    python scripts/master-docs.py --source mc/27.x   # another band (default mc/26.x)

Refused (exit 1, `master` unchanged):
  * a computed path outside the allowlist (the docs-only invariant, checked on the RESULT on every run);
  * a source that is not a band (no stonecutter.gradle), or that is `master` itself;
  * a required file missing or EMPTY (README.md, LICENSE, wiki/Home.md, master-docs/*): an empty source would
    otherwise delete master's docs;
  * the sync removing more than half of master's current wiki/ pages (unless --allow-removals);
  * a relative Markdown link in the computed tree that resolves to nothing in it;
  * `master` moving between the read and the write (update-ref's old value).
Exit 2: git itself failed, or the repository is unusable; nothing was written.
"""

from __future__ import annotations

import argparse
import os
import posixpath
import re
import subprocess
import sys
import tempfile
from dataclasses import dataclass
from typing import Sequence

FROM_BAND = ("README.md", "LICENSE", "McMMO.png", ".gitattributes", ".github/FUNDING.yml")
WIKI = "wiki/"
MASTER_ONLY_DIR = "master-docs/"
MASTER_ONLY = ("BANDS.md", "AGENTS.md", ".gitignore")
ALLOWED = frozenset(FROM_BAND) | frozenset(MASTER_ONLY)
REQUIRED_NONEMPTY = ("README.md", "LICENSE", "wiki/Home.md") + tuple(MASTER_ONLY)
BAND_MARKER = "stonecutter.gradle"
LINK = re.compile(r"\]\(\s*<?([^)\s>]+)")


def log(message: str) -> None:
    print(f"master-docs: {message}", file=sys.stderr, flush=True)


class Refused(Exception):
    """A guard refused. Nothing was written."""


class GitFailed(Exception):
    """git itself failed. Nothing was written."""


@dataclass(frozen=True)
class Entry:
    mode: str
    kind: str
    sha: str
    size: int


def git(repo: str, args: Sequence[str], env: dict | None = None, stdin: str | None = None) -> str:
    # BYTES on stdin, never text mode: on Windows a text-mode pipe turns "\n" into "\r\n", and update-index then
    # reads every path as "README.md\r", prints "Ignoring path", and still exits 0 with an EMPTY index (measured,
    # session 147). write_tree() also reads the tree back, so a silent drop cannot reach master.
    result = subprocess.run(["git", "-C", repo, *args], capture_output=True, env=env,
                            input=stdin.encode("utf-8") if stdin is not None else None)
    stderr = result.stderr.decode("utf-8", "replace").strip()
    if result.returncode != 0:
        raise GitFailed(f"git {' '.join(args)} exited {result.returncode}: {stderr}")
    return result.stdout.decode("utf-8")


def resolve(repo: str, ref: str) -> str:
    try:
        return git(repo, ["rev-parse", "--verify", "--quiet", f"{ref}^{{commit}}"]).strip()
    except GitFailed as error:
        raise Refused(f"{ref} does not name a commit") from error


def tree(repo: str, commit: str) -> dict[str, Entry]:
    """Every blob in a commit's tree: path -> Entry (with its size, so an empty file is visible)."""
    out = git(repo, ["ls-tree", "-r", "-l", "-z", commit])
    entries: dict[str, Entry] = {}
    for record in out.split("\0"):
        if not record:
            continue
        meta, path = record.split("\t", 1)
        mode, kind, sha, size = meta.split()
        entries[path] = Entry(mode, kind, sha, int(size) if size.isdigit() else 0)
    return entries


def compute(band: dict[str, Entry]) -> dict[str, Entry]:
    """master's next tree, from the band's tree alone."""
    out: dict[str, Entry] = {}
    for path, entry in band.items():
        if path in FROM_BAND or path.startswith(WIKI):
            out[path] = entry
        elif path.startswith(MASTER_ONLY_DIR):
            out[path[len(MASTER_ONLY_DIR):]] = entry
    return out


def outside_allowlist(paths) -> list[str]:
    return sorted(p for p in paths if p not in ALLOWED and not p.startswith(WIKI))


def broken_links(repo: str, docs: dict[str, Entry]) -> list[str]:
    """Relative Markdown links that resolve to nothing in the computed tree. A link that climbs out of the tree's
    root (README's `../../wiki/X`, GitHub-relative) is GitHub's to resolve and is not checked."""
    dirs = {posixpath.dirname(p) for p in docs} | {""}
    for p in list(dirs):
        while p:
            p = posixpath.dirname(p)
            dirs.add(p)
    broken = []
    for path, entry in sorted(docs.items()):
        if not path.endswith(".md"):
            continue
        text = git(repo, ["cat-file", "blob", entry.sha])
        for target in LINK.findall(text):
            target = target.split("#", 1)[0]
            if not target or re.match(r"^[a-zA-Z][a-zA-Z0-9+.-]*:", target):
                continue
            resolved = posixpath.normpath(posixpath.join(posixpath.dirname(path), target))
            if resolved == ".." or resolved.startswith("../"):
                continue
            resolved = resolved.rstrip("/") if resolved != "." else ""
            if resolved in docs or resolved in dirs or resolved + ".md" in docs:
                continue
            broken.append(f"{path} -> {target}")
    return broken


def check(repo: str, band: dict[str, Entry], master: dict[str, Entry], docs: dict[str, Entry],
          allow_removals: bool) -> None:
    if BAND_MARKER not in band:
        raise Refused(f"the source has no {BAND_MARKER}: it is not a band, so it cannot be master's source")
    outside = outside_allowlist(docs)
    if outside:
        raise Refused(f"{len(outside)} path(s) outside master's allowlist: {', '.join(outside[:10])}")
    for path in REQUIRED_NONEMPTY:
        if path not in docs or docs[path].size == 0:
            raise Refused(f"{path} is missing or empty in the source: refusing to write master without it")
    old_wiki = {p for p in master if p.startswith(WIKI)}
    gone = sorted(old_wiki - set(docs))
    if old_wiki and len(gone) * 2 > len(old_wiki) and not allow_removals:
        raise Refused(f"the sync would remove {len(gone)} of master's {len(old_wiki)} wiki/ files "
                      f"(more than half; --allow-removals if intended): {', '.join(gone[:10])}")
    broken = broken_links(repo, docs)
    if broken:
        raise Refused(f"{len(broken)} broken relative link(s): {'; '.join(broken[:10])}")


def write_tree(repo: str, docs: dict[str, Entry]) -> str:
    with tempfile.TemporaryDirectory() as scratch:
        env = dict(os.environ, GIT_INDEX_FILE=os.path.join(scratch, "index"))
        records = "".join(f"{e.mode} {e.sha}\t{p}\0" for p, e in sorted(docs.items()))
        git(repo, ["update-index", "-z", "--add", "--index-info"], env=env, stdin=records)
        written = git(repo, ["write-tree"], env=env).strip()
    readback = git(repo, ["ls-tree", "-r", "-z", "--format=%(objectmode) %(objectname)\t%(path)", written])
    got = {r.split("\t", 1)[1]: tuple(r.split("\t", 1)[0].split()) for r in readback.split("\0") if r}
    want = {p: (e.mode, e.sha) for p, e in docs.items()}
    if got != want:
        missing, extra = sorted(set(want) - set(got)), sorted(set(got) - set(want))
        raise GitFailed(f"the written tree {written} does not hold the computed one "
                        f"(missing {missing[:5]}, extra {extra[:5]}, {len(got)} vs {len(want)} files)")
    return written


def report(master: dict[str, Entry], docs: dict[str, Entry]) -> tuple[list[str], list[str], list[str]]:
    added = sorted(set(docs) - set(master))
    removed = sorted(set(master) - set(docs))
    changed = sorted(p for p in set(docs) & set(master)
                     if (docs[p].sha, docs[p].mode) != (master[p].sha, master[p].mode))
    return added, changed, removed


def run(repo: str, source: str, target: str, force: bool, allow_removals: bool) -> int:
    branch_ref = f"refs/heads/{target}"
    old = resolve(repo, branch_ref)
    head = subprocess.run(["git", "-C", repo, "symbolic-ref", "-q", "HEAD"], capture_output=True).stdout
    if head.decode("utf-8").strip() == branch_ref:
        raise Refused(f"{target} is checked out here: moving its ref would leave this working tree's index and files "
                      f"describing the old commit. Check out the band first")
    src = resolve(repo, source)
    if src == old:
        raise Refused(f"the source {source} is {target} itself")
    band, master = tree(repo, src), tree(repo, old)
    docs = compute(band)
    check(repo, band, master, docs, allow_removals)
    new_tree = write_tree(repo, docs)
    added, changed, removed = report(master, docs)
    log(f"source {source} = {src}; {target} = {old}")
    for label, paths in (("add", added), ("change", changed), ("remove", removed)):
        shown = paths if len(paths) <= 40 else paths[:40] + [f"... and {len(paths) - 40} more"]
        for p in shown:
            log(f"  {label:6} {p}")
    log(f"{target}'s next tree: {len(docs)} files; add {len(added)}, change {len(changed)}, remove {len(removed)}")
    if new_tree == git(repo, ["rev-parse", f"{old}^{{tree}}"]).strip():
        log(f"{target} already matches {source}: nothing to write")
        return 0
    if not force:
        log(f"DRY RUN: {target} not written. Re-run with --force to commit this tree onto {target}.")
        return 0
    message = (f"docs: master from {source} {src[:12]} (scripts/master-docs.py, TODO.md §99)\n\n"
               f"{len(docs)} files; add {len(added)}, change {len(changed)}, remove {len(removed)}.\n")
    new = git(repo, ["commit-tree", new_tree, "-p", old, "-F", "-"], stdin=message).strip()
    try:
        git(repo, ["update-ref", "-m", "master-docs.py", branch_ref, new, old])
    except GitFailed as error:
        raise Refused(f"{target} moved since it was read ({old}); nothing written: {error}") from error
    log(f"WROTE {target}: {old} -> {new}")
    log(f"undo (local, before any push): git update-ref {branch_ref} {old} {new}")
    return 0


def main(argv: Sequence[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    parser.add_argument("--source", default="mc/26.x", help="the band commit master is computed from")
    parser.add_argument("--target", default="master", help="the branch written (refs/heads/<target>)")
    parser.add_argument("--repo", default=".", help="the repository")
    parser.add_argument("--force", action="store_true", help="write the ref; without it, a dry run")
    parser.add_argument("--allow-removals", action="store_true", help="permit removing over half of wiki/")
    args = parser.parse_args(argv)
    try:
        return run(args.repo, args.source, args.target, args.force, args.allow_removals)
    except Refused as error:
        log(f"REFUSED: {error}")
        return 1
    except GitFailed as error:
        log(f"ERROR: {error}")
        return 2


if __name__ == "__main__":
    sys.exit(main())
