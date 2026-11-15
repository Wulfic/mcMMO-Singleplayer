# shellcheck shell=bash
# Reading a dedicated server's logs/latest.log: what counts as an error, and when the server has
# stopped. SOURCE this. Shared by boot-check.sh and brew-smoke.sh (TODO.md 85.E M10). It was made
# because each server harness carried its own copy and they had drifted: gameplay-smoke.sh (gate 6,
# deleted in §87.F) still counted errors with the regex §83 proved could never match.

# 🔴🔴 §83: THE OLD CHECK WAS VACUOUS FOR ITS WHOLE LIFE. It was `grep -cE "\[ERROR\]|\[FATAL\]"`,
# and this log never writes a bare `[ERROR]` -- the level shares a bracket with the thread:
#     [19:46:14] [Worker-Main-13/ERROR]: Registry loading errors:
# So it printed `ERROR/FATAL lines: 0` over a log holding two, on every run on every version, and
# every recorded "0 ERROR" from this gate measured nothing. It was found on GitHub #20, where 26.3
# refused a mcMMO advancement and the server logged ERROR lines this check could not see (the run
# still failed, only because the server never reached `Done (`).
#
# ⚠️ ONE line is excluded, by its EXACT text, and the exclusion is printed rather than silent:
#     No key layers in MapLike[{}]
# It is this harness's own doing -- server_props writes a superflat level-type with no
# generator-settings -- and it is logged by vanilla with NO MOD INSTALLED (measured: the brew-smoke
# vanilla control, 0 mcMMO lines, logs it too). All 16 declared versions log exactly that line and no
# other ERROR on a clean boot. Do NOT widen this into a pattern: every other ERROR is a finding.
KNOWN_HARNESS_ERROR='No key layers in MapLike[{}]'
log_errors() {  # log
    [[ -f "$1" ]] || return 0
    grep -E '^\[[^]]*\] \[[^]]*/(ERROR|FATAL)\]' "$1" 2>/dev/null | grep -vF "$KNOWN_HARNESS_ERROR"
    return 0
}

# Returns 0 once vanilla has logged `Stopping server` and the log has then not grown for QUIET
# seconds; 1 if that has not happened within TIMEOUT seconds.
#
# ⚠️ NOT `All dimensions are saved`. Measured 2026-10-27: 26.3 never logs it, so the old wait ran out
# its full 90 s on every 26.3 run. And on the versions that do log it, it is ALSO logged by saves
# before `stop` (a 26.2 boot-check log has one 5 s before `Stopping server`), so the old wait could
# end on the wrong save.
# ⚠️ NOT the process: under MSYS `$!` is the PID of the pipeline, not of java (boot-check.sh's note).
# 🔑 The log mixes LF and CRLF lines, so the `$` anchor allows one CR before it. Measured: git-bash's
# grep strips the CR itself, so on Windows the allowance changes nothing (deleting it leaves the
# self-test green there). It is for a grep that does not strip it.
await_server_stop() {  # log [timeout=90] [quiet=3]
    local log="$1" timeout="${2:-90}" quiet="${3:-3}" i size last="" still=0 cr
    cr=$(printf '\r')
    for ((i = 0; i < timeout; i++)); do
        if grep -qE "[]:)] Stopping server${cr}?\$" "$log" 2>/dev/null; then
            size=$(wc -c < "$log" 2>/dev/null)
            if [[ "$size" == "$last" ]]; then
                still=$((still + 1))
                (( still >= quiet )) && return 0
            else
                still=0; last="$size"
            fi
        fi
        sleep 1
    done
    return 1
}

# loader_ran: "<mc> <loader>" from the game's own "Loading Minecraft <mc> with <Fabric|Quilt> Loader <v>" line (a
# server's log or a client's console); nothing when there is no such line for that loader (a NeoForge log has neither,
# a Quilt log no Fabric one). Moved here from boot-check.sh so client-world-check.sh reads it the same way (85.F F.3b).
loader_ran() {  # log, Fabric | Quilt
    grep -m1 -oE "Loading Minecraft [^ ]+ with $2 Loader [^ ]+" "$1" 2>/dev/null | tr -d '\r' \
        | sed -E "s/^Loading Minecraft ([^ ]+) with $2 Loader ([^ ]+)\$/\1 \2/"
}

# forge_ran: "<mc> <build>" from Forge's own "Forge mod loading, version <build>, for MC <mc> with MCP ..." line
# (TODO.md 85.H H.2); nothing on a log with no such line. The 85.F lesson: the loader asked for is proven from the
# game's own line, never from the install that was staged.
forge_ran() {  # log
    grep -m1 -oE "Forge mod loading, version [^ ,]+, for MC [^ ]+ with" "$1" 2>/dev/null | tr -d '\r' \
        | sed -E 's/^Forge mod loading, version ([^ ,]+), for MC ([^ ]+) with$/\2 \1/'
}

# mixinextras_loaded: the MixinExtras version the game initialised ("Initializing MixinExtras via ...(version=X)"),
# the copy that applies mcMMO's @Redirect (TODO.md 85.H ruling 7); nothing on a log with no such line.
mixinextras_loaded() {  # log
    grep -m1 -oE "Initializing MixinExtras via [^ ]+\(version=[^)]+\)" "$1" 2>/dev/null | tr -d '\r' \
        | sed -E 's/^.*\(version=([^)]+)\)$/\1/'
}
