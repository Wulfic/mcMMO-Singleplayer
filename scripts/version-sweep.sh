#!/usr/bin/env bash
# Run gates 3 and 5 across every version this branch DECLARES -- not just the one it pins.
# (Gate 6 was the third until TODO.md §87.F deleted it; its checks are gate 15's, client-world-check.sh --scenarios.)
#
# WHY THIS EXISTS
# A band ships a RANGE (supported_minecraft_versions), and the release page tells players every
# version in it is supported. Until §60 the three gates had only ever run on each band's
# minecraft_version, so seven declared versions across five bands had never been booted, brewed or
# played. §60 closed that BY HAND -- sixteen invocations, each carrying its own fabric-api
# coordinate. This is that sweep as one command, so the next person does not have to remember it.
#
# ⚠️ SEQUENTIAL BY DESIGN (owner's ruling, 2026-09-03). One server at a time, one port. There is
# deliberately no --jobs: a parallel path nobody runs is an unexercised path, and "a code path only
# ever exercised on one input cannot have its other paths tested" is the whole finding of §60.
#
# ⚠️ THIS IS NOT A NEW SHIP GATE. It drives gates 3 and 5; it does not add one.
#
# Usage:
#   scripts/version-sweep.sh                          # this branch's declared versions
#   scripts/version-sweep.sh --versions 1.21,1.21.1   # an explicit list
#   scripts/version-sweep.sh --jar path/to/mcmmo.jar  # a band's jar, from another branch's build
#   scripts/version-sweep.sh --gates 3                # a subset; any gate but 3 and 5 is refused (exit 2)
#   scripts/version-sweep.sh --port 25599             # step around whatever holds 25565
#   scripts/version-sweep.sh --dry-run                # resolve everything, run nothing
#   scripts/version-sweep.sh --self-test              # prove the resolution and the scoring
#
# EXIT CODES -- keeping these apart is the entire point of the matrix:
#   0  every requested gate passed on every requested version
#   1  a MOD failure: some gate returned 1. A real defect; read that run's own output.
#   2  ENVIRONMENT only: something could not be staged, or a port was busy. NOTHING was proven
#      about the mod. A driver that printed ❌ for both would re-introduce, one layer up, exactly
#      the confusion §60 and §61 removed from the harnesses underneath it.
set -uo pipefail

REPO="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
# prop: the per-node gradle.properties lookup (MCMMO_NODE; unset = the active Stonecutter node).
# shellcheck source=lib/node-props.sh
. "$REPO/scripts/lib/node-props.sh"

FAPI_METADATA_URL="https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml"

# --- resolve the fabric-api coordinate for one Minecraft version --------------------------------
# Pure: reads a metadata file, never the network, so --self-test can drive it with a fixture.
#
# 🔑 It REFUSES (exit 1) when a version has no build rather than falling back to gradle.properties'
# coordinate. Falling back would stage 26.2's fabric-api onto 1.21 and then report whatever happened
# as a fact about the mod -- staging the wrong version's dependency is the precise shape of defect
# this whole section exists to remove.
# ⚠️ The suffix match is ANCHORED. "+1.21" must not match "+1.21.1": those are different Minecrafts,
# and picking the wrong one produces a run that looks entirely normal.
resolve_fapi() {  # mc, metadata-file
    local mc="$1" f="${2:-}" best
    [[ -n "$f" && -f "$f" ]] || return 2
    best="$(grep -oE '<version>[^<]+</version>' "$f" \
            | sed -e 's|<version>||' -e 's|</version>||' \
            | grep -E "\\+${mc//./\\.}\$" \
            | sort -V | tail -1)"
    [[ -n "$best" ]] || return 1
    printf '%s\n' "$best"
}

# --- score one gate run --------------------------------------------------------------------------
# The harnesses agree on 0/1/2 and this preserves the distinction all the way to the matrix.
gate_label() {  # rc
    case "$1" in
        0) printf 'PASS' ;;
        2) printf 'ENV' ;;
        *) printf 'FAIL' ;;
    esac
}

# --- which gates may be asked for ------------------------------------------------------------------
# 🔑 Every requested gate must be one this script runs, or it refuses (exit 2). Without this, a gate
# it does not know -- 6 above all, deleted in TODO.md §87.F -- is silently skipped: every row reads
# "-", nothing fails, and the closing line says every requested gate passed having run nothing. An
# empty list is refused for the same reason (no filter must never mean "nothing, and green").
# (gate 6's inverted-control scoring, control_label / control_wanted, went with it.)
check_gates() {  # comma-separated gate list
    local g n=0 _gl
    [[ -n "$1" ]] || { echo "error: --gates is empty; name 3, 5 or both" >&2; return 2; }
    IFS=',' read -r -a _gl <<< "$1"
    for g in "${_gl[@]}"; do
        g="$(printf '%s' "$g" | tr -d '[:space:]')"
        case "$g" in
            3|5) n=$((n+1)) ;;
            6) echo "error: gate 6 (gameplay-smoke.sh) was deleted in TODO.md §87.F; its checks are gate 15's:" \
                    "scripts/client-world-check.sh --scenarios" >&2; return 2 ;;
            *) echo "error: gate '$g' is not one this script runs (3 and 5 only)" >&2; return 2 ;;
        esac
    done
    [[ "$n" -gt 0 ]] || { echo "error: --gates names no gate; name 3, 5 or both" >&2; return 2; }
}

# --- the closing verdict ---------------------------------------------------------------------------
# ⚠️ A --dry-run once printed "✅ every requested gate passed on every requested version" having run
# nothing at all. That is a status line asserting a state that never happened -- the failure this
# repo has now corrected in four separate documents -- so the verdict is computed, not written out
# at three separate exit points, and "dry" is a value it can return.
verdict_line() {  # dry, any_mod_failure, any_env_failure
    [[ "$1" == "1" ]] && { printf 'DRY'; return; }
    [[ "$2" == "1" ]] && { printf 'FAIL'; return; }
    [[ "$3" == "1" ]] && { printf 'ENV'; return; }
    printf 'PASS'
}

# --- the mcMMO jar -------------------------------------------------------------------------------
# Same rule brew-smoke.sh settled: refuse an ambiguous build/libs rather than taking the first hit.
# The FABRIC node's build/libs (TODO.md 85.E): it holds the jar that ships. common's jar
# (mcmmo-common-*.jar, also an `mcmmo-*.jar`) is in common/versions/ and ships nowhere.
resolve_jar() {
    local libs="$REPO/fabric/versions/$(mcmmo_node)/build/libs" hits n
    hits="$(find "$libs" -maxdepth 1 -name 'mcmmo-*.jar' ! -name '*-sources.jar' ! -name '*baseline*' 2>/dev/null)"
    n="$(printf '%s\n' "$hits" | grep -c .)"
    if [[ "$n" == "1" ]]; then printf '%s\n' "$hits"; return 0; fi
    {
        echo "error: build/libs holds $n candidate jars, so this script will not guess."
        echo "  Fix: --jar <path>   (§61 measured this refusal firing in 3s on a tree with 40 jars,"
        echo "  which is a good refusal -- but it exits 2, and an exit 2 you did not engineer looks"
        echo "  exactly like the one you did.)"
    } >&2
    return 2
}

# --- self-test ------------------------------------------------------------------------------------
if [[ "${1:-}" == "--self-test" ]]; then
    tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
    pass=0; fail=0

    cat > "$tmp/meta.xml" <<'XML'
<metadata>
  <versioning><versions>
    <version>0.99.0+1.21</version>
    <version>0.102.0+1.21</version>
    <version>0.100.1+1.21.1</version>
    <version>0.128.2+1.21.6</version>
    <version>0.99.0+1.21.7</version>
    <version>0.102.0+1.21.7</version>
    <version>0.158.0+26.2</version>
  </versions></versioning>
</metadata>
XML

    rchk() { # name, mc, file, want_rc, want_out
        local name="$1" got rc
        got="$(resolve_fapi "$2" "$3")"; rc=$?
        if [[ "$rc" == "$4" && "$got" == "$5" ]]; then
            echo "  PASS  $name"; pass=$((pass+1))
        else
            echo "  FAIL  $name: rc=$rc (want $4) out='$got' (want '$5')"; fail=$((fail+1))
        fi
    }
    echo "version-sweep self-test: fabric-api resolution"
    # 🔑 Numeric, not lexical: "0.99.0" sorts ABOVE "0.102.0" as a string, and picking it would
    # stage a real jar for the right Minecraft that is simply the wrong build -- nothing downstream
    # would notice. 1.21.7 is used here because it is the one Minecraft in the fixture whose two
    # builds differ ONLY in that way, so this case cannot pass for the anchor's reasons instead.
    rchk "newest build wins numerically, not lexically" 1.21.7  "$tmp/meta.xml" 0 "0.102.0+1.21.7"
    # 🔑 The anchored suffix, and it needs its own query. ⚠️ The case that used to stand here asked
    # for 1.21.1 and asserted the 1.21.1 build -- which an UNANCHORED pattern also returns, so it
    # was named for a property it did not test. Asking for 1.21 is what distinguishes them: without
    # the $, "+1.21" also matches "+1.21.6" and this returns the 1.21.6 build for 1.21.
    rchk "'+1.21' must not match the 1.21.6 build"      1.21    "$tmp/meta.xml" 0 "0.102.0+1.21"
    rchk "an ordinary exact hit"                        1.21.1  "$tmp/meta.xml" 0 "0.100.1+1.21.1"
    rchk "another ordinary exact hit"                   1.21.6  "$tmp/meta.xml" 0 "0.128.2+1.21.6"
    # 🔑 The guard that matters: no build means REFUSE, never fall back to some other version's.
    rchk "no build for the version -> refuse, never guess" 1.21.9 "$tmp/meta.xml" 1 ""
    rchk "missing metadata file -> exit 2 (environment)"  1.21   "$tmp/nope.xml"  2 ""

    lchk() { # name, fn, rc, want
        local name="$1" got
        got="$("$2" "$3")"
        if [[ "$got" == "$4" ]]; then
            echo "  PASS  $name"; pass=$((pass+1))
        else
            echo "  FAIL  $name: got '$got' want '$4'"; fail=$((fail+1))
        fi
    }
    echo
    echo "version-sweep self-test: scoring"
    lchk "gate 0 -> PASS"            gate_label 0 PASS
    lchk "gate 1 -> FAIL (the mod)"  gate_label 1 FAIL
    # 🔑 If these two ever collapse to one label, the driver has undone §61 one layer up.
    lchk "gate 2 -> ENV (not FAIL)"  gate_label 2 ENV

    vchk() { # name, dry, mod, env, want
        local got; got="$(verdict_line "$2" "$3" "$4")"
        if [[ "$got" == "$5" ]]; then
            echo "  PASS  $1"; pass=$((pass+1))
        else
            echo "  FAIL  $1: got '$got' want '$5'"; fail=$((fail+1))
        fi
    }
    echo
    echo "version-sweep self-test: which gates may be asked for"
    gchk() { # name, gate list, want rc
        local rc
        check_gates "$2" 2>/dev/null; rc=$?
        if [[ "$rc" == "$3" ]]; then
            echo "  PASS  $1"; pass=$((pass+1))
        else
            echo "  FAIL  $1: rc=$rc want $3"; fail=$((fail+1))
        fi
    }
    gchk "3,5 -> accepted"                               "3,5"  0
    gchk "3 alone -> accepted"                           "3"    0
    # 🔑 The one this exists for: a deleted gate must not be skipped into a green sweep.
    gchk "6 (deleted in §87.F) -> refused"               "6"    2
    gchk "3,6 -> refused, not run as 3 alone"            "3,6"  2
    gchk "an unknown gate -> refused"                    "4"    2
    gchk "empty -> refused, never 'nothing, and green'"  ""     2
    gchk "only commas -> refused"                        ",,"   2

    echo
    echo "version-sweep self-test: the closing verdict"
    vchk "nothing wrong            -> PASS" 0 0 0 PASS
    vchk "a mod failure            -> FAIL" 0 1 0 FAIL
    vchk "environment only         -> ENV"  0 0 1 ENV
    # 🔑 A mod failure outranks an environment one: the defect is the finding, the busy port is not.
    vchk "both                     -> FAIL outranks ENV" 0 1 1 FAIL
    # 🔑🔑 The one this function exists for. A dry run RAN NOTHING and must never claim a pass.
    vchk "a dry run                -> DRY, never PASS"   1 0 0 DRY

    echo
    echo "  $pass passed, $fail failed"
    [[ "$fail" -eq 0 ]]; exit $?
fi

# --- arguments -------------------------------------------------------------------------------------
VERSIONS=""; JAR=""; GATES="3,5"; PORT="25565"; DRY=0
while [[ $# -gt 0 ]]; do
    case "$1" in
        --versions) VERSIONS="$2"; shift 2 ;;
        --jar)      JAR="$2";      shift 2 ;;
        --gates)    GATES="$2";    shift 2 ;;
        --port)     PORT="$2";     shift 2 ;;
        --dry-run)  DRY=1;         shift ;;
        *) echo "usage: scripts/version-sweep.sh [--versions a,b] [--jar p] [--gates 3,5] [--port n] [--dry-run|--self-test]" >&2; exit 2 ;;
    esac
done
check_gates "$GATES" || exit 2

[[ -n "$VERSIONS" ]] || VERSIONS="$(prop supported_minecraft_versions)"
[[ -n "$VERSIONS" ]] || { echo "error: no versions -- gradle.properties has no supported_minecraft_versions" >&2; exit 2; }
if [[ -z "$JAR" ]]; then JAR="$(resolve_jar)" || exit 2; fi
[[ -f "$JAR" ]] || { echo "error: --jar $JAR is not a file" >&2; exit 2; }
LOADER="$(prop loader_version)"

echo "=== version-sweep"
echo "    jar      : $JAR"
echo "    versions : $VERSIONS"
echo "    gates    : $GATES   loader: $LOADER   port: $PORT"
echo "    ⚠️ sequential by design; expect roughly a quarter of an hour per version with all gates"

META="$REPO/build/version-sweep/maven-metadata.xml"
mkdir -p "$(dirname "$META")"
if ! curl -fsS --max-time 120 -o "$META" "$FAPI_METADATA_URL"; then
    echo "❌ ENVIRONMENT: could not fetch $FAPI_METADATA_URL" >&2
    exit 2
fi

IFS=',' read -r -a VLIST <<< "$VERSIONS"
IFS=',' read -r -a GLIST <<< "$GATES"
wants() { local g; for g in "${GLIST[@]}"; do [[ "$g" == "$1" ]] && return 0; done; return 1; }

ROWS=()
worst_mod=0; worst_env=0

for v in "${VLIST[@]}"; do
    v="$(printf '%s' "$v" | tr -d '[:space:]')"
    [[ -n "$v" ]] || continue
    fapi="$(resolve_fapi "$v" "$META")"; rrc=$?
    if [[ "$rrc" != "0" ]]; then
        echo
        echo "--- $v: ❌ ENVIRONMENT — no fabric-api build for this Minecraft (refusing to guess)"
        ROWS+=("$v|ENV|ENV")
        worst_env=1
        continue
    fi
    echo
    echo "--- $v   fabric-api $fapi"
    if [[ "$DRY" == "1" ]]; then
        ROWS+=("$v|dry|dry")
        continue
    fi

    g3="-"; g5="-"
    if wants 3; then
        BOOT_CHECK_PORT="$PORT" "$REPO/scripts/boot-check.sh" "$JAR" "$v" "$LOADER" "$fapi"
        g3="$(gate_label $?)"; echo "    gate 3: $g3"
    fi
    if wants 5; then
        BREW_SMOKE_PORT="$PORT" BREW_SMOKE_JAR="$JAR" BREW_SMOKE_MC="$v" \
            BREW_SMOKE_LOADER="$LOADER" BREW_SMOKE_FAPI="$fapi" "$REPO/scripts/brew-smoke.sh"
        g5="$(gate_label $?)"; echo "    gate 5: $g5"
    fi
    ROWS+=("$v|$g3|$g5")
    for cell in "$g3" "$g5"; do
        [[ "$cell" == "FAIL" ]] && worst_mod=1
        [[ "$cell" == "ENV"  ]] && worst_env=1
    done
done

echo
printf '%-10s %-8s %-8s\n' version gate3 gate5
printf '%-10s %-8s %-8s\n' '---------' '-------' '-------'
for r in "${ROWS[@]}"; do
    IFS='|' read -r a b c <<< "$r"
    printf '%-10s %-8s %-8s\n' "$a" "$b" "$c"
done
echo

case "$(verdict_line "$DRY" "$worst_mod" "$worst_env")" in
    DRY)  echo "=== 🔎 DRY RUN — every version resolved a fabric-api build; NOTHING was executed"; exit 0 ;;
    FAIL) echo "=== ❌ a gate reported a MOD failure — read that run's own output"; exit 1 ;;
    ENV)  echo "=== ⚠️ ENVIRONMENT only — nothing was proven about the mod on those rows"; exit 2 ;;
    *)    echo "=== ✅ every requested gate passed on every requested version"; exit 0 ;;
esac
