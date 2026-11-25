# shellcheck shell=bash
# The player's YAML is never written by mcMMO's settings.toml work (TODO.md 85.R-am, M25 proof). SOURCE this. A gate
# snapshots the sha256 of every *.yml in mcMMO's config dir BEFORE its run and compares AFTER it, so a run that rewrote
# one fails, naming the file. Shared by dev-server-smoke.sh, boot-check.sh and client-world-check.sh.
#
#   yaml_snapshot "$RUN/config/mcmmo" "$WORK/yaml.sha256"     # before
#   yaml_unchanged "$RUN/config/mcmmo" "$WORK/yaml.sha256"    # after: 0 = unchanged, 1 = changed (each one printed)
#
# Only files that existed BEFORE are compared: a first boot creates the YAML set, and a new file is not a rewrite.
# A snapshot of a dir with no YAML at all is an EMPTY file, and yaml_unchanged says so rather than passing silently.
#
# 🔑 The 2.0 clean break (TODO.md §90.A, ruling 40; DataFormatFence) is NOT a rewrite. A config dir holding 1.x data
# is moved, whole, to a sibling <dir>-1.x-backup[-n] on the next start, and 2.0 writes a fresh set in its place. So a
# file that changed or vanished passes when, and only when, a byte-identical copy sits in a backup sibling that did
# NOT exist at snapshot time (the snapshot lists the siblings already there in <snapshot>.backups). That is stronger
# than the old check, not weaker: it proves the set-aside kept the player's bytes. A backup from an earlier run never
# excuses a change, and a snapshot with no .backups list excuses nothing (fail closed). Found by §97 M2: the release
# proof's install dirs held 1.x YAML, and gates 3 / 14 failed 17 cells on the clean break doing its job.
#
# The backup sibling suffix is DataFormatFence.BACKUP_SUFFIX. Change both together.
YAML_GUARD_BACKUP_SUFFIX='-1.x-backup'

# yaml_backup_siblings <config dir>: the basenames of the 1.x backup siblings that exist now, one per line.
yaml_backup_siblings() {
    local dir="$1" b
    for b in "$dir$YAML_GUARD_BACKUP_SUFFIX" "$dir$YAML_GUARD_BACKUP_SUFFIX"-*; do
        [[ -d "$b" ]] && basename "$b"
    done
    return 0
}

# yaml_snapshot <config dir> <snapshot file>: 2 if the snapshot cannot be written.
yaml_snapshot() {
    local dir="$1" out="$2" f
    : > "$out" || { echo "❌ ENVIRONMENT: cannot write the YAML snapshot $out" >&2; return 2; }
    yaml_backup_siblings "$dir" > "$out.backups" \
        || { echo "❌ ENVIRONMENT: cannot write the backup list $out.backups" >&2; return 2; }
    [[ -d "$dir" ]] || return 0
    for f in "$dir"/*.yml; do
        [[ -f "$f" ]] || continue
        printf '%s %s\n' "$(sha256sum "$f" | cut -d' ' -f1)" "$(basename "$f")" >> "$out"
    done
    return 0
}

# yaml_moved_intact <config dir> <snapshot file> <name> <sha>: 0 and prints the backup dir when <name> with exactly
# <sha> is in a backup sibling that the snapshot's .backups list does not name; 1 otherwise (and always 1 when the
# snapshot has no .backups list).
yaml_moved_intact() {
    local dir="$1" snap="$2" name="$3" sha="$4" b
    [[ -f "$snap.backups" ]] || return 1
    while read -r b; do
        grep -qxF -- "$b" "$snap.backups" && continue
        local f="$(dirname "$dir")/$b/$name"
        [[ -f "$f" && "$(sha256sum "$f" | cut -d' ' -f1)" == "$sha" ]] && { echo "$(dirname "$dir")/$b"; return 0; }
    done < <(yaml_backup_siblings "$dir")
    return 1
}

# yaml_unchanged <config dir> <snapshot file>: 0 when every file in the snapshot still has its hash, or was set aside
# intact by the clean break (above); 1 otherwise.
yaml_unchanged() {
    local dir="$1" snap="$2" sha name now changed=0 n=0 moved=0 to
    [[ -f "$snap" ]] || { echo "FAIL: no YAML snapshot at $snap, so nothing was compared"; return 1; }
    while read -r sha name; do
        [[ -z "$name" ]] && continue
        n=$((n + 1))
        now=""
        [[ -f "$dir/$name" ]] && now="$(sha256sum "$dir/$name" | cut -d' ' -f1)"
        [[ "$now" == "$sha" ]] && continue
        if to="$(yaml_moved_intact "$dir" "$snap" "$name" "$sha")"; then
            echo "  moved $name: set aside intact in $to by the 2.0 clean break (§90.A), not a rewrite"
            moved=$((moved + 1)); continue
        fi
        if [[ -z "$now" ]]; then
            echo "FAIL: $name was in $dir before the run and is gone after it"
        else
            echo "FAIL: $name changed during the run ($sha -> $now)"
        fi
        changed=1
    done < "$snap"
    if (( n == 0 )); then
        echo "  note  no YAML existed in $dir before the run (a first boot); nothing to compare"
    elif (( changed == 0 && moved > 0 )); then
        echo "  ok    the clean break set aside $moved of the $n YAML file(s) byte-identical; the rest are unchanged"
    elif (( changed == 0 )); then
        echo "  ok    the $n YAML file(s) in $dir are byte-identical to before the run"
    fi
    return "$changed"
}

# yaml_guard_self_test: prints one line per case, returns the failure count.
yaml_guard_self_test() {
    local fails=0 tmp
    tmp="$(mktemp -d)"
    ycheck() {  # name expected-rc actual-rc
        if [[ "$2" == "$3" ]]; then echo "  ok   $1"; else echo "  FAIL $1 (expected rc $2, got $3)"; fails=$((fails + 1)); fi
    }
    mkdir -p "$tmp/cfg"
    printf 'Mining:\n  Enabled: true\n' > "$tmp/cfg/coreskills.yml"
    printf 'General: {}\n' > "$tmp/cfg/config.yml"
    yaml_snapshot "$tmp/cfg" "$tmp/snap"; ycheck "snapshot written" 0 $?
    [[ "$(wc -l < "$tmp/snap")" -eq 2 ]]; ycheck "snapshot holds both files" 0 $?
    yaml_unchanged "$tmp/cfg" "$tmp/snap" > /dev/null; ycheck "untouched YAML passes" 0 $?
    printf 'brand-new: 1\n' > "$tmp/cfg/new.yml"
    yaml_unchanged "$tmp/cfg" "$tmp/snap" > /dev/null; ycheck "a NEW file is not a rewrite" 0 $?
    printf 'Mining:\n  Enabled: false\n' > "$tmp/cfg/coreskills.yml"
    yaml_unchanged "$tmp/cfg" "$tmp/snap" > /dev/null; ycheck "a rewritten file FAILS" 1 $?
    # Output captured first: under a caller's pipefail, `yaml_unchanged | grep` is the FAIL's rc 1, not grep's.
    local said
    said="$(yaml_unchanged "$tmp/cfg" "$tmp/snap")"
    grep -q 'coreskills.yml changed' <<< "$said"; ycheck "...and names it" 0 $?
    printf 'Mining:\n  Enabled: true\n' > "$tmp/cfg/coreskills.yml"
    rm -f "$tmp/cfg/config.yml"
    yaml_unchanged "$tmp/cfg" "$tmp/snap" > /dev/null; ycheck "a vanished file FAILS" 1 $?
    yaml_unchanged "$tmp/cfg" "$tmp/no-such-snap" > /dev/null; ycheck "no snapshot FAILS (nothing compared)" 1 $?
    yaml_snapshot "$tmp/missing-dir" "$tmp/empty"; ycheck "a missing dir snapshots empty" 0 $?
    said="$(yaml_unchanged "$tmp/missing-dir" "$tmp/empty")"
    grep -q 'nothing to compare' <<< "$said"; ycheck "...and says so" 0 $?
    # The 2.0 clean break (§90.A): the whole dir moved to a NEW backup sibling, a fresh set written in its place.
    local fence rc
    fence="$(dirname "${BASH_SOURCE[0]}")/../../common/src/main/java/com/gmail/nossr50/config/DataFormatFence.java"
    grep -qF "BACKUP_SUFFIX = \"$YAML_GUARD_BACKUP_SUFFIX\";" "$fence"
    ycheck "the backup suffix is DataFormatFence.BACKUP_SUFFIX's" 0 $?
    rm -rf "$tmp/cfg" "$tmp"/cfg-1.x-backup*
    mkdir -p "$tmp/cfg"
    printf 'Mining:\n  Enabled: true\n' > "$tmp/cfg/coreskills.yml"
    printf 'General: {}\n' > "$tmp/cfg/config.yml"
    yaml_snapshot "$tmp/cfg" "$tmp/snap"
    [[ -f "$tmp/snap.backups" && ! -s "$tmp/snap.backups" ]]; ycheck "the snapshot lists no backup sibling yet" 0 $?
    mv "$tmp/cfg" "$tmp/cfg-1.x-backup"; mkdir -p "$tmp/cfg"
    printf 'Mining:\n  Enabled: true # 2.0\n' > "$tmp/cfg/coreskills.yml"
    said="$(yaml_unchanged "$tmp/cfg" "$tmp/snap")"; rc=$?
    ycheck "the clean break's set-aside PASSES (config.yml gone, coreskills.yml new)" 0 "$rc"
    [[ "$(grep -c '^  moved ' <<< "$said")" -eq 2 ]]; ycheck "...and names both moves" 0 $?
    printf 'tampered\n' > "$tmp/cfg-1.x-backup/config.yml"
    yaml_unchanged "$tmp/cfg" "$tmp/snap" > /dev/null; ycheck "a backup copy that is NOT byte-identical FAILS" 1 $?
    rm -f "$tmp/cfg-1.x-backup/config.yml"
    yaml_unchanged "$tmp/cfg" "$tmp/snap" > /dev/null; ycheck "a file missing from the backup FAILS" 1 $?
    rm -f "$tmp/snap.backups"; printf 'General: {}\n' > "$tmp/cfg-1.x-backup/config.yml"
    yaml_unchanged "$tmp/cfg" "$tmp/snap" > /dev/null; ycheck "no .backups list excuses nothing (fail closed)" 1 $?
    # A backup from an EARLIER run holds the same bytes, and this run rewrites the file in place: still a rewrite.
    rm -rf "$tmp/cfg" "$tmp"/cfg-1.x-backup*
    mkdir -p "$tmp/cfg" "$tmp/cfg-1.x-backup"
    printf 'General: {}\n' > "$tmp/cfg/config.yml"; cp "$tmp/cfg/config.yml" "$tmp/cfg-1.x-backup/config.yml"
    yaml_snapshot "$tmp/cfg" "$tmp/snap"
    printf 'General: {rewritten: 1}\n' > "$tmp/cfg/config.yml"
    yaml_unchanged "$tmp/cfg" "$tmp/snap" > /dev/null; ycheck "an OLD backup never excuses an in-place rewrite" 1 $?
    mkdir -p "$tmp/cfg-1.x-backup-2"; cp "$tmp/cfg-1.x-backup/config.yml" "$tmp/cfg-1.x-backup-2/config.yml"
    yaml_unchanged "$tmp/cfg" "$tmp/snap" > /dev/null; ycheck "...but a NEW -2 sibling holding it does" 0 $?
    rm -rf "$tmp"
    return "$fails"
}
