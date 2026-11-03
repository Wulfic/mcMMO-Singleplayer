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

# yaml_snapshot <config dir> <snapshot file>: 2 if the snapshot cannot be written.
yaml_snapshot() {
    local dir="$1" out="$2" f
    : > "$out" || { echo "❌ ENVIRONMENT: cannot write the YAML snapshot $out" >&2; return 2; }
    [[ -d "$dir" ]] || return 0
    for f in "$dir"/*.yml; do
        [[ -f "$f" ]] || continue
        printf '%s %s\n' "$(sha256sum "$f" | cut -d' ' -f1)" "$(basename "$f")" >> "$out"
    done
    return 0
}

# yaml_unchanged <config dir> <snapshot file>: 0 when every file in the snapshot still has its hash, 1 otherwise.
yaml_unchanged() {
    local dir="$1" snap="$2" sha name now changed=0 n=0
    [[ -f "$snap" ]] || { echo "FAIL: no YAML snapshot at $snap, so nothing was compared"; return 1; }
    while read -r sha name; do
        [[ -z "$name" ]] && continue
        n=$((n + 1))
        if [[ ! -f "$dir/$name" ]]; then
            echo "FAIL: $name was in $dir before the run and is gone after it"; changed=1; continue
        fi
        now="$(sha256sum "$dir/$name" | cut -d' ' -f1)"
        [[ "$now" == "$sha" ]] || { echo "FAIL: $name changed during the run ($sha -> $now)"; changed=1; }
    done < "$snap"
    if (( n == 0 )); then
        echo "  note  no YAML existed in $dir before the run (a first boot); nothing to compare"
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
    rm -rf "$tmp"
    return "$fails"
}
