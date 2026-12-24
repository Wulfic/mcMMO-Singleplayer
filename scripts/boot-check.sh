#!/usr/bin/env bash
# Boot a BUILT mcMMO jar on a real standalone Fabric server and smoke-test it from the console.
#
# Why this exists rather than `./gradlew runServer`: runServer builds and runs from the source tree,
# so it can never verify a *shipped artifact*. Phase 0 needed to prove the archived rollback jar
# actually boots, and Phases 5.6/6.2 need to prove each band's jar boots. That is this script.
#
# Usage:
#   scripts/boot-check.sh build/libs/mcmmo-2.2.050-SNAPSHOT.jar             # version from gradle.properties
#   scripts/boot-check.sh path/to/mcmmo.jar 1.21.8                          # explicit MC version
#   scripts/boot-check.sh path/to/mcmmo.jar 1.21.8 0.19.3 0.130.0+1.21.8    # explicit loader / fabric-api
#   scripts/boot-check.sh --probe <mcmmo-fabric-probe.jar> <mcmmo.jar> 26.3   # Fabric + the persistence probe
#   scripts/boot-check.sh --loader neoforge --loader-version 26.1.0.19-beta \
#       --probe <mcmmo-neoforge-probe.jar> <mcmmo-neoforge.jar>              # NeoForge; Minecraft from the build
#   scripts/boot-check.sh --loader quilt --loader-version 0.30.1 [--probe <mcmmo-fabric-probe.jar>] \
#       <mcmmo.jar> 26.1 [fabricapi]                                         # Quilt; MC required
#   scripts/boot-check.sh --loader forge --loader-version 62.0.9 \
#       --probe <mcmmo-forge-probe.jar> <mcmmo-forge.jar> 26.1               # Forge; MC required
#   scripts/boot-check.sh --self-test                                       # prove the staging refusal
#
# NeoForge (TODO.md 85.G M13): the build's server is installed into run/real/neoforge/<mc>/<build>/server with
# its own installer, SHA-1 checked (lib/server-jars.sh). --probe adds the forward probe mod
# (neoforge/src/gametest, `:neoforge:<node>:probeJar`), and its verdict file must read PASS.
#
# Quilt (TODO.md 85.F F.3a): the Fabric jar + Fabric API on a real Quilt Loader server, installed into
# run/real/quilt/<mc>/<v>/server by Quilt's installer (quilt_installer_version, SHA-1 checked). The Minecraft
# version is REQUIRED (a Quilt build implies none) and must be in a node's supported_minecraft_versions; that
# node's fabric_version is the default fabric-api. The verdict also needs Quilt's own loader line.
#
# Forge (TODO.md 85.H H.2): the build's server, installed into run/real/forge/<mc>/<build>/server by its installer
# (SHA-1 checked). The Minecraft version is REQUIRED (Forge's maven names a build by both) and must be in a node's
# supported_minecraft_versions. --probe adds the forward probe (forge/src/gametest, `:forge:<node>:probeJar`). The
# verdict needs Forge's own loader line, and the MixinExtras version that loaded is printed (ruling 7).
#
# --probe means TWO boots (TODO.md 85.H M22b): boot 1 runs the forward probe and stamps mcMMO's two entity markers;
# once its JVM has exited, boot 2 re-opens the SAME world with -Dmcmmo.forwardProbe.phase=verify and reads them back
# into forward-probe-verify.txt, which must also read PASS. Boot 2 never clears the world (boot_clear_paths). Boot 1's
# log is kept as boot-1.log. On Fabric and Quilt (85.R-am M26 B) the probe is `:fabric:<node>:probeJar` and runs the
# persistence step only: Fabric's forwards are gate 15's (gate 6's until §87.F). Each verdict file's second line
# names the scope that ran.
#
# ENV:
#   BOOT_CHECK_PORT=<n>   bind this port instead of 25565. A busy 25565 used to spend 420s and
#                         then report exit 1 (THE MOD IS BAD) for a purely environmental fact.
#
# EXIT CODES — 1 and 2 are not interchangeable, and that is the whole of TODO §12.2:
#   0  the server reached "Done (", a canary command was provably rejected, mcMMO initialised,
#      /mcmmo rendered, /mcstats dispatched, and the log held no ERROR or mixin failure
#   1  THE MOD IS BAD — the server was staged correctly and the run failed anyway
#   2  ENVIRONMENT — bad usage, or a dependency that could not be staged. Nothing was proven
#      about the mod. Never report this as a boot failure.
set -uo pipefail

REPO="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
# prop: the per-node gradle.properties lookup (MCMMO_NODE; unset = the active Stonecutter node).
# shellcheck source=lib/node-props.sh
. "$REPO/scripts/lib/node-props.sh"
# stage_fabric_api: fabric-api into mods/ -- the Gradle cache, then maven.fabricmc.net, then REFUSE.
# shellcheck source=lib/fabric-api.sh
. "$REPO/scripts/lib/fabric-api.sh"
# stage_fcap: Forge Config API Port into mods/ for Fabric, Quilt and Forge (TODO.md 85.R-am); MCMMO_NO_FCAP=1 = control.
# shellcheck source=lib/fcap.sh
. "$REPO/scripts/lib/fcap.sh"
# yaml_snapshot / yaml_unchanged: the player's YAML is byte-identical after the run (TODO.md 85.R-am, M25).
# shellcheck source=lib/yaml-guard.sh
. "$REPO/scripts/lib/yaml-guard.sh"

# --- server.properties, with the port ------------------------------------------------------------
# A function rather than an inline printf so --self-test can assert the port actually REACHES the
# file. A port that is resolved correctly and then never written is the failure this shape prevents.
server_props() {  # level, port
    printf 'level-name=%s\nlevel-type=minecraft\\:flat\nonline-mode=false\nmax-tick-time=-1\nsync-chunk-writes=false\nview-distance=4\nspawn-protection=0\nserver-port=%s\n' "$1" "$2"
}

# --- classify the server log ----------------------------------------------------------------------
# Echoes "up", "portbusy", or nothing (not decided yet). Extracted from the wait loop below so that
# --self-test can drive it with synthetic logs: the loop needs a real JVM, and a test that
# re-implemented this grep would be testing a COPY of the logic rather than the logic itself.
#
# 🔑 Why a busy port earns its own verdict. Measured 2026-09-03: a server that cannot bind logs
# "**** FAILED TO BIND TO PORT!" and SHUTS ITSELF DOWN, so "Done (" never arrives. Without this
# branch the loop waits out all 420 seconds and the script exits 1 -- THE MOD IS BAD -- for a port
# that was merely in use. That is the same ENVIRONMENT-reported-as-mod-failure confusion the
# fabric-api refusal exists to prevent, and telling the two apart is this script's whole job.
# ⚠️ The line lands in logs/latest.log, which is the file this loop already reads.
boot_verdict() {  # log
    [[ -f "$1" ]] || return 0
    # "up" is checked first on purpose: a server that reached Done( is up whatever else it logged.
    grep -q 'Done (' "$1" 2>/dev/null && { echo up; return 0; }
    grep -q 'FAILED TO BIND TO PORT' "$1" 2>/dev/null && { echo portbusy; return 0; }
    return 0
}

# --- count the log's ERROR/FATAL lines, and wait for the server to stop -----------------------------
# log_errors prints the lines that count, one per line; the caller counts them. await_server_stop
# returns once the server has stopped. Both live in the shared lib (TODO.md 85.E M10) and are
# functions, so --self-test drives the REAL code with synthetic logs, as boot_verdict above.
# shellcheck source=lib/server-log.sh
. "$REPO/scripts/lib/server-log.sh"

# --- clear the work directory, and PROVE it cleared ---------------------------------------------
# ⚠️⚠️ AN UNCHECKED `rm -rf` HERE IS NOT A TIDINESS BUG -- IT IS A FALSE VERDICT ABOUT THE MOD.
# On Windows a file still held open by a server from an earlier run cannot be removed: `rm` writes
# to stderr, returns non-zero, and an unchecked call sails straight past it. The run then proceeds
# with the PREVIOUS run's `logs/` in place, and boot_verdict above reads that stale log, finds its
# `Done (`, and reports the server "up" -- a server that never started.
#
# 🔑 Measured in gameplay-smoke.sh on 2026-09-10, where it turned a port collision into
# `gate 6: FAIL` (THE MOD IS BAD) while `**** FAILED TO BIND TO PORT!` sat in the log it graded.
# This file has the same unchecked clear and the same "up wins" rule, so it has the same defect --
# fixing an instrument does not fix the class.
#
# ⚠️ The refusal is exit 2 (ENVIRONMENT), never 1: nothing was proven about the mod.
clear_work() {  # paths...
    rm -rf "$@" 2>/dev/null
    local left=() p
    for p in "$@"; do [[ -e "$p" ]] && left+=("$p"); done
    (( ${#left[@]} == 0 )) && return 0
    {
        echo "❌ ENVIRONMENT: the work directory could not be cleared. Still present:"
        printf '     %s\n' "${left[@]}"
        echo "   Almost always a server from an earlier run still holding these files open."
        echo "   Grading would read THAT run's log, so nothing here would be about this mod."
        echo "   Fix: wait for it to exit, or kill it, then re-run."
    } >&2
    return 2
}

# --- NeoForge (TODO.md 85.G M13) -----------------------------------------------------------------
# loader_server / loader_args / fetch_checked: install a real NeoForge server, SHA-1 checked.
# neoforge_minecraft: the Minecraft version a NeoForge build is for.
# shellcheck source=lib/server-jars.sh
. "$REPO/scripts/lib/server-jars.sh"

# The work directory is where this script deletes (mods/*.jar, logs/, the world), so it must sit inside a
# root made for that: a real server's install, this script's own build dir, or a temp dir (the self-test).
# 🔑 Each root ends in `/`: a bare prefix would let `build/boot-check-other/` pass as `build/boot-check`.
# Refuses (returns 2) on an empty, relative or `..`-bearing path, so nothing is resolved behind its back.
work_dir_ok() {  # dir
    local d="$1" root
    if [[ -z "$d" || "$d" != /* || "$d" == *"/.."* ]]; then
        echo "❌ ENVIRONMENT: refusing work directory '$d': not an absolute path free of '..'." >&2
        return 2
    fi
    for root in "$REPO/run/real/" "$REPO/build/boot-check/" "/tmp/" "${TMPDIR:+${TMPDIR%/}/}"; do
        [[ -n "$root" && "$d/" == "$root"?* ]] && return 0
    done
    {
        echo "❌ ENVIRONMENT: refusing work directory '$d': this script deletes inside it, and it is not under"
        echo "   $REPO/run/real/, $REPO/build/boot-check/ or a temp dir."
    } >&2
    return 2
}

# The forward probe's verdict file (neoforge/src/gametest, McMMOForwardProbe): 0 only if its FIRST line is
# `PASS <n>`. The probe writes it at ServerStopped, and the caller cleared it before the run, so a file
# here is this run's.
probe_verdict() {  # file
    [[ -f "$1" ]] || return 1
    head -1 "$1" | tr -d '\r' | grep -qE '^PASS [0-9]+$'
}

# The no-FCAP control's verdict (TODO.md 85.R-am, rulings 18-20): 0 only if the loader refused mcMMO for the ONE reason
# the control exists to show, its declared forgeconfigapiport dependency missing, on one line naming both mods. A boot
# that failed for anything else is 1: it would also "fail at load" with FCAP present, so it proves nothing about the
# declaration. 2 for a loader that has no control (NeoForge: ModConfigSpec is native).
# Each loader's line was read from a real control boot (session 57), never written from memory.
fcap_control_verdict() {  # loader, files...
    local loader="$1" re
    shift
    case "$loader" in
        # "- Mod 'mcMMO' (mcmmo) <v> requires version 26.3.1 or later of forgeconfigapiport, which is missing!"
        fabric) re="\(mcmmo\) .*requires .*forgeconfigapiport, which is missing" ;;
        # Quilt names the mod by its display name, on a line of its own: "mcMMO requires version [26.3.1, ∞) of
        # forgeconfigapiport, which is missing!"
        quilt) re="^mcMMO requires version .* of forgeconfigapiport, which is missing!$" ;;
        # "	Mod ID: 'forgeconfigapiport', Requested by: 'mcmmo', Expected range: '[26.3.1,)', Actual version: '[MISSING]'"
        forge) re="Mod ID: 'forgeconfigapiport', Requested by: 'mcmmo', .*Actual version: '\[MISSING\]'" ;;
        *) return 2 ;;
    esac
    cat -- "$@" 2>/dev/null | tr -d '\r' | grep -qE -- "$re"
}

# The paths each boot clears, one per line (TODO.md 85.H M22b). With --probe the world is booted TWICE: boot 1
# stamps mcMMO's two entity markers, boot 2 re-opens the same world and reads them back. 🔴 So boot 2's list must
# NEVER hold the world: clearing it there makes every marker "lost" and the check says the loader's storage is
# broken. Boot 2 clears LESS than boot 1, never more. Any other phase is refused (2).
boot_clear_paths() {  # work dir, level name, phase (1|2)
    [[ -n "$1" && -n "$2" ]] || return 2
    case "$3" in
        1) printf '%s\n' "$1/logs" "$1/$2" "$1/commands.txt" "$1/java.exit" "$1/forward-probe.txt" \
               "$1/forward-probe-verify.txt" "$1/boot-1.log" ;;
        2) printf '%s\n' "$1/logs" "$1/commands.txt" "$1/java.exit" "$1/forward-probe-verify.txt" ;;
        *) return 2 ;;
    esac
}

# The JVM line one boot runs, one argument per line (TODO.md 85.R-am M26 B). Boot 1 carries the stamp phase when a
# probe is staged, boot 2 always the verify phase, and both launch the SAME loader. 🔴 Boot 2 was written for NeoForge
# and Forge only, with their launch tail inline: a Fabric boot 2 would have run a NeoForge line. <launch> is the Fabric
# or Quilt launch jar, or the NeoForge / Forge args file (relative, so the Windows JVM reads it against its cwd and
# MSYS never rewrites a path in it). A boot 2 with no probe, an unknown phase or loader, or no <launch> is refused (2).
launch_cmd() {  # loader, phase (1|2), probe staged (0|1), launch
    local -a props=()
    [[ -n "$4" ]] || return 2
    case "$2" in
        1) [[ "$3" == 1 ]] && props=(-Dmcmmo.forwardProbe=forward-probe.txt -Dmcmmo.forwardProbe.phase=stamp) ;;
        2) [[ "$3" == 1 ]] || return 2
           props=(-Dmcmmo.forwardProbe=forward-probe-verify.txt -Dmcmmo.forwardProbe.phase=verify) ;;
        *) return 2 ;;
    esac
    case "$1" in
        fabric | quilt) printf '%s\n' java -Xmx2G ${props[@]+"${props[@]}"} -jar "$4" nogui ;;
        # 3G, as ../Commitment's smokes run the installer's own launch line (its run.bat).
        neoforge | forge) printf '%s\n' java -Xmx3G ${props[@]+"${props[@]}"} @user_jvm_args.txt "@$4" nogui ;;
        *) return 2 ;;
    esac
}

# 🔴 The Fabric server launcher is cached in a work dir keyed by Minecraft ONLY, and until 2026-10-29 (TODO.md 85.F
# M16) a cached one was reused whatever loader was asked for: `boot-check.sh <jar> 26.3 0.19.3` printed
# "loader 0.19.3", booted Fabric Loader 0.19.5 and PASSED. So the launcher carries a stamp of what it was fetched
# for, and the verdict reads the loader the server ITSELF reports, never the request.
#
# launcher_current: 0 only if <stamp> says exactly <want> ("<mc> <loader> <installer>").
launcher_current() {  # stamp file, want
    [[ -f "$1" ]] && [[ "$(tr -d '\r' < "$1")" == "$2" ]]
}
# loader_ran (lib/server-log.sh) reads the loader the server itself reports.

# --- self-test ---------------------------------------------------------------------------------
# Proves the refusal added in §12.2, and its converse. Boots nothing: BOOT_CHECK_STAGE_ONLY stops
# the script the moment staging has succeeded, which is the only part being asserted on.
# ⚠️ The converse case is not decoration. A refusal that fires on EVERYTHING is just a broken
# script, and it would pass a one-sided test perfectly.
if [[ "${1:-}" == "--self-test" ]]; then
    tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
    : > "$tmp/fake-mcmmo.jar"
    st_mc="$(prop minecraft_version)"; st_loader="$(prop loader_version)"; st_fapi="$(prop fabric_version)"
    mkdir -p "$tmp/emptycache" "$tmp/bin"

    # A curl that records the URL it was asked for and obeys STUB_CURL_RC. It exists so the
    # DOWNLOAD path is proven offline and deterministically -- a case that only ever hits the
    # Gradle cache leaves the new code untested, which is how the original defect survived.
    cat > "$tmp/bin/curl" <<'STUB'
#!/usr/bin/env bash
out=""; url=""
while [ $# -gt 0 ]; do
  case "$1" in
    --max-time) shift 2 ;;
    -o)         out="$2"; shift 2 ;;
    -*)         shift ;;
    *)          url="$1"; shift ;;
  esac
done
echo "$url" >> "$STUB_CURL_LOG"
[ -n "$out" ] && [ "${STUB_CURL_RC:-0}" = "0" ] && : > "$out"
exit "${STUB_CURL_RC:-0}"
STUB
    chmod +x "$tmp/bin/curl"

    pass=0; fail=0
    chk() { # name, fapi, cache_root(""=real), stub_rc(""=real curl), want_rc, want_staged
        local name="$1" fapi="$2" cache="$3" stub="$4" want="$5" want_staged="$6"
        local rc staged=0 booted=0 work="$tmp/w$RANDOM"
        : > "$tmp/curl.log"
        (
            export BOOT_CHECK_STAGE_ONLY=1 BOOT_CHECK_DIR="$work"
            [ -n "$cache" ] && export BOOT_CHECK_FAPI_CACHE="$cache"
            [ -n "$stub" ] && export PATH="$tmp/bin:$PATH" STUB_CURL_RC="$stub" STUB_CURL_LOG="$tmp/curl.log"
            bash "${BASH_SOURCE[0]}" "$tmp/fake-mcmmo.jar" "$st_mc" "$st_loader" "$fapi"
        ) >"$tmp/out.txt" 2>&1
        rc=$?
        [[ -f "$work/mods/fabric-api-${fapi}.jar" ]] && staged=1
        # A staging refusal must happen BEFORE any JVM is launched -- if it booted, the
        # distinction this whole change is about has already been lost.
        [[ -f "$work/server-console.out" ]] && booted=1
        if [[ "$rc" == "$want" && "$staged" == "$want_staged" && "$booted" == "0" ]]; then
            echo "  PASS  $name (exit $rc, staged=$staged, booted=$booted)"; pass=$((pass+1))
        else
            echo "  FAIL  $name: exit=$rc (want $want) staged=$staged (want $want_staged) booted=$booted (want 0)"
            sed 's/^/        | /' "$tmp/out.txt"; fail=$((fail+1))
        fi
    }
    echo "boot-check self-test"
    chk "cache hit           -> staged, proceeds"                "$st_fapi" ""                 ""  0 1
    chk "cache miss + fetch  -> staged from maven, proceeds"     "$st_fapi" "$tmp/emptycache"  0   0 1
    chk "cache miss + 404    -> exit 2 (environment), never 1"   "$st_fapi" "$tmp/emptycache"  22  2 0

    # The download case is only worth anything if it asked for the RIGHT artifact. Assert the
    # exact coordinate URL rather than trusting that "curl was called".
    want_url="https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/${st_fapi}/fabric-api-${st_fapi}.jar"
    got_url="$(head -1 "$tmp/curl.log" 2>/dev/null)"
    if [[ "$got_url" == "$want_url" ]]; then
        echo "  PASS  the fetch asks for the exact maven coordinate"; pass=$((pass+1))
    else
        echo "  FAIL  wrong URL:"; echo "        got : $got_url"; echo "        want: $want_url"; fail=$((fail+1))
    fi

    # --- §61: the boot verdict, driven with synthetic logs ------------------------------------
    # These call the REAL boot_verdict. Re-grepping the log inside the test would score a copy of
    # the logic and pass while the shipped function was broken.
    verdchk() { # name, log-content, want
        local name="$1" want="$3" got
        printf '%s\n' "$2" > "$tmp/verdict.log"
        got="$(boot_verdict "$tmp/verdict.log")"
        if [[ "$got" == "$want" ]]; then
            echo "  PASS  $name (verdict '${got:-<none>}')"; pass=$((pass+1))
        else
            echo "  FAIL  $name: got '${got:-<none>}', want '${want:-<none>}'"; fail=$((fail+1))
        fi
    }
    verdchk "verdict: 'Done (' -> up" \
        '[15:00:00] [Server thread/INFO]: Done (12.345s)! For help, type "help"' up
    verdchk "verdict: bind failure -> portbusy" \
        '[15:00:00] [Server thread/WARN]: **** FAILED TO BIND TO PORT!' portbusy
    verdchk "verdict: neither -> undecided (keep waiting)" \
        '[15:00:00] [Server thread/INFO]: Preparing spawn area: 0%' ''
    # Cannot occur in a real run, but the precedence must be deliberate rather than incidental.
    verdchk "verdict: both -> up wins" \
        "$(printf 'FAILED TO BIND TO PORT\nDone (1.0s)!')" up

    # --- §83: the ERROR count, driven with synthetic logs ------------------------------------
    # These call the REAL log_errors. The first case is the one the old `\[ERROR\]` regex scored as
    # ZERO on every run this gate ever made -- it is the regression this block exists to hold.
    errchk() { # name, log-content, want-count
        local name="$1" want="$3" got
        printf '%s\n' "$2" > "$tmp/errors.log"
        got="$(log_errors "$tmp/errors.log" | grep -c .)"
        if [[ "$got" == "$want" ]]; then
            echo "  PASS  $name (counted $got)"; pass=$((pass+1))
        else
            echo "  FAIL  $name: counted $got, want $want"; fail=$((fail+1))
        fi
    }
    errchk "errors: [thread/ERROR] is counted (the old regex saw 0)" \
        '[19:46:14] [Worker-Main-13/ERROR]: Registry loading errors:' 1
    errchk "errors: [thread/FATAL] is counted" \
        '[19:46:14] [Server thread/FATAL]: Unhandled exception' 1
    errchk "errors: the harness's own superflat line alone -> 0" \
        '[20:17:53] [main/ERROR]: No key layers in MapLike[{}]' 0
    errchk "errors: the harness line does not mask a real one" \
        "$(printf '%s\n%s' '[20:17:53] [main/ERROR]: No key layers in MapLike[{}]' \
            '[20:17:54] [Worker-Main-2/ERROR]: Registry loading errors:')" 1
    # The old regex matched a literal "[ERROR]" ANYWHERE, so it would have counted this INFO line.
    errchk "errors: the word in an INFO message is not a level -> 0" \
        '[15:00:00] [Server thread/INFO]: a message that merely says [ERROR] in its text' 0
    errchk "errors: WARN is not ERROR -> 0" \
        '[15:00:00] [Server thread/WARN]: Can'"'"'t keep up!' 0

    # --- 85.E M10: the shutdown wait, driven with synthetic logs (small timeouts) --------------
    # The REAL await_server_stop. The first case is 26.3's actual tail: no `All dimensions are saved`.
    stopchk() { # name, log-content, timeout, want-rc
        local name="$1" want="$4" rc
        printf '%s\n' "$2" > "$tmp/stop.log"
        await_server_stop "$tmp/stop.log" "$3" 1; rc=$?
        if [[ "$rc" == "$want" ]]; then
            echo "  PASS  $name (rc $rc)"; pass=$((pass+1))
        else
            echo "  FAIL  $name: rc $rc, want $want"; fail=$((fail+1))
        fi
    }
    stopchk "stop: 26.3's tail (no 'All dimensions are saved') -> stopped" \
        "$(printf '%s\n%s' '[02:07:33] [Server thread/INFO]: Stopping server' \
            "[02:07:33] [Server thread/INFO]: Saving chunks for level 'ServerLevel[bootcheck]'/minecraft:the_nether")" 5 0
    # git-bash's grep strips the CR itself, so this case cannot fail on Windows; it holds elsewhere.
    stopchk "stop: a CRLF 'Stopping server' line -> stopped" \
        "$(printf '[02:07:33] [Server thread/INFO]: Stopping server\r')" 5 0
    # The old wait's second defect: a save logged BEFORE `stop` is not the shutdown.
    stopchk "stop: 'All dimensions are saved' without 'Stopping server' -> NOT stopped" \
        '[02:09:48] [Server thread/INFO]: ThreadedAnvilChunkStorage: All dimensions are saved' 2 1
    stopchk "stop: the words inside a chat line are not vanilla's -> NOT stopped" \
        '[02:09:48] [Server thread/INFO]: <Tester> Stopping server soon' 2 1

    # The port must reach the FILE. Resolving it into a variable and never writing it is exactly
    # the bug that would leave every run on 25565 while the log claims otherwise.
    if [[ "$(server_props bootcheck 25599 | grep -c '^server-port=25599$')" == "1" ]]; then
        echo "  PASS  server_props writes exactly one server-port, with the given port"; pass=$((pass+1))
    else
        echo "  FAIL  server_props writes exactly one server-port, with the given port -- it did not"; fail=$((fail+1))
        server_props bootcheck 25599 | sed 's/^/        | /'
    fi
    # The rest of the file must survive the change -- a properties file that lost level-type boots
    # a DIFFERENT world and every block coordinate the gates assert would move.
    if [[ "$(server_props bootcheck 25599 | grep -c '^level-type=minecraft\\:flat$')" == "1" ]]; then
        echo "  PASS  server_props still writes the superflat level-type"; pass=$((pass+1))
    else
        echo "  FAIL  server_props still writes the superflat level-type -- it lost it"; fail=$((fail+1))
    fi

    echo
    echo "boot-check self-test: clearing the work directory"
    # Calls the REAL clear_work. `rm` is stubbed to a no-op to stand in for a Windows file lock,
    # which cannot be produced portably here -- the branch under test is "rm ran and the path is
    # STILL THERE", reached identically either way.
    cwchk() {  # name, stub-rm?, want-rc
        local name="$1" stub="$2" want="$3" rc
        rm -rf "$tmp/cw"; mkdir -p "$tmp/cw"; : > "$tmp/cw/held.log"
        if [[ "$stub" == "yes" ]]; then
            rm() { :; }
            clear_work "$tmp/cw" 2>/dev/null; rc=$?
            unset -f rm
        else
            clear_work "$tmp/cw"; rc=$?
        fi
        if [[ "$rc" == "$want" ]]; then
            echo "  PASS  $name (exit $rc)"; pass=$((pass+1))
        else
            echo "  FAIL  $name: exit=$rc (want $want)"; fail=$((fail+1))
        fi
    }
    # The refusal, and the CONVERSE CONTROL: a clear_work that always returned 2 would satisfy the
    # first line perfectly and break every real run.
    cwchk "a path that survives removal -> exit 2 (ENVIRONMENT), never 1" yes 2
    cwchk "a path that really goes      -> exit 0, the run may proceed"   no  0
    if [[ -e "$tmp/cw" ]]; then
        echo "  FAIL  clear_work returned 0 but the directory is still there"; fail=$((fail+1))
    else
        echo "  PASS  clear_work's exit 0 means the path is actually gone"; pass=$((pass+1))
    fi
    # A refusal the CALLER SWALLOWS is not a refusal (§61 found exactly that in brew-smoke's `both`
    # mode). Only calls below the self-test are real; the ones above are this test driving it. Since M22b
    # the clear runs inside boot_server, which returns the 2, so every boot_server call must also turn a 2
    # into exit 2 on its next line.
    cw_body="$(sed -n '/^# --- arguments ---/,$p' "$0")"
    cw_calls=$(grep -cE '^ *clear_work ' <<< "$cw_body")
    cw_guarded=$(grep -cE '^ *clear_work .*\|\| (exit|return) 2$' <<< "$cw_body")
    bs_calls=$(grep -cE '^ *boot_server [0-9]' <<< "$cw_body")
    bs_guarded=$(grep -A1 -E '^ *boot_server [0-9]; rc=\$\?$' <<< "$cw_body" \
        | grep -cE '^ *(\(\( rc == 0 \)\) \|\| exit "\$rc"|\(\( rc == 2 \)\) && exit 2)$')
    if [[ "$cw_calls" -ge 1 && "$cw_calls" == "$cw_guarded" && "$bs_calls" -ge 2 && "$bs_calls" == "$bs_guarded" ]]; then
        echo "  PASS  every clear_work call site propagates its refusal ($cw_guarded/$cw_calls, boot_server $bs_guarded/$bs_calls)"; pass=$((pass+1))
    else
        # Zero call sites is a FAILURE, not a pass: it means this check measured nothing.
        echo "  FAIL  clear_work call sites: $cw_guarded of $cw_calls propagate the refusal, boot_server $bs_guarded of $bs_calls"; fail=$((fail+1))
    fi

    echo
    echo "boot-check self-test: NeoForge (TODO.md 85.G M13)"
    : > "$tmp/fake-probe.jar"
    # name, want-rc, args... -- the script under BOOT_CHECK_STAGE_ONLY, in a fresh temp work dir. `timeout`
    # because the one defect this guards (`shift 2` on a lone flag) is an infinite loop, not an exit code.
    argchk() {
        local name="$1" want="$2" rc work="$tmp/a$RANDOM"; shift 2
        BOOT_CHECK_STAGE_ONLY=1 BOOT_CHECK_DIR="$work" timeout 30 bash "${BASH_SOURCE[0]}" "$@" >"$tmp/out.txt" 2>&1
        rc=$?
        if [[ "$rc" == "$want" && ! -f "$work/server-console.out" ]]; then
            echo "  PASS  $name (exit $rc)"; pass=$((pass+1))
        else
            echo "  FAIL  $name: exit=$rc (want $want)"; sed 's/^/        | /' "$tmp/out.txt"; fail=$((fail+1))
        fi
    }
    argchk "an unknown loader -> exit 2"                    2 --loader forgee "$tmp/fake-mcmmo.jar"
    argchk "neoforge with no --loader-version -> exit 2"    2 --loader neoforge "$tmp/fake-mcmmo.jar"
    argchk "a garbage NeoForge build -> exit 2"             2 --loader neoforge --loader-version 26.3 "$tmp/fake-mcmmo.jar"
    argchk "a Minecraft that is not the build's -> exit 2"  2 --loader neoforge --loader-version 26.3.0.99 "$tmp/fake-mcmmo.jar" 26.2
    argchk "--loader-version on fabric -> exit 2"           2 --loader-version 0.19.5 "$tmp/fake-mcmmo.jar"
    argchk "fabric: a missing probe jar -> exit 2"          2 --probe "$tmp/nope.jar" "$tmp/fake-mcmmo.jar"
    argchk "a missing probe jar -> exit 2"                  2 --loader neoforge --loader-version 26.3.0.99 --probe "$tmp/nope.jar" "$tmp/fake-mcmmo.jar"
    argchk "a flag with no value -> exit 2, no hang"        2 "$tmp/fake-mcmmo.jar" --loader
    argchk "an unknown option -> exit 2"                    2 --loadr neoforge "$tmp/fake-mcmmo.jar"

    # The converse: valid NeoForge arguments stage mcMMO AND the probe, and a stale jar from an earlier run goes.
    nfwork="$tmp/nf$RANDOM"; mkdir -p "$nfwork/mods"; : > "$nfwork/mods/stale-other-mod.jar"
    BOOT_CHECK_STAGE_ONLY=1 BOOT_CHECK_DIR="$nfwork" bash "${BASH_SOURCE[0]}" --loader neoforge \
        --loader-version 26.1.0.19-beta --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" >"$tmp/out.txt" 2>&1
    rc=$?
    if [[ "$rc" == 0 && -f "$nfwork/mods/fake-mcmmo.jar" && -f "$nfwork/mods/fake-probe.jar" \
            && ! -e "$nfwork/mods/stale-other-mod.jar" && "$(ls "$nfwork/mods" | wc -l)" == 2 ]]; then
        echo "  PASS  valid NeoForge arguments stage mcMMO + the probe only, no fabric-api, no FCAP (exit 0)"; pass=$((pass+1))
    else
        echo "  FAIL  valid NeoForge arguments: exit=$rc, mods/ = $(ls "$nfwork/mods" | paste -sd' ')"
        sed 's/^/        | /' "$tmp/out.txt"; fail=$((fail+1))
    fi

    # The converse on Fabric (85.R-am M26 B): --probe stages mcMMO + fabric-api + FCAP + the probe, from a fake cache.
    mkdir -p "$tmp/fcache/$st_fapi/h"; : > "$tmp/fcache/$st_fapi/h/fabric-api-$st_fapi.jar"
    fbwork="$tmp/fb$RANDOM"; mkdir -p "$fbwork/mods"; : > "$fbwork/mods/stale-other-mod.jar"
    fb_fcap="$(fcap_row fabric "$(prop fcap_version)" | awk '{print $2}')"; fb_fcap="${fb_fcap##*/}"
    BOOT_CHECK_STAGE_ONLY=1 BOOT_CHECK_DIR="$fbwork" BOOT_CHECK_FAPI_CACHE="$tmp/fcache" bash "${BASH_SOURCE[0]}" \
        --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" "$st_mc" "$st_loader" "$st_fapi" >"$tmp/out.txt" 2>&1
    rc=$?
    if [[ "$rc" == 0 && -f "$fbwork/mods/fake-mcmmo.jar" && -f "$fbwork/mods/fabric-api-$st_fapi.jar" \
            && -f "$fbwork/mods/$fb_fcap" && -f "$fbwork/mods/fake-probe.jar" \
            && ! -e "$fbwork/mods/stale-other-mod.jar" && "$(ls "$fbwork/mods" | wc -l)" == 4 ]]; then
        echo "  PASS  valid Fabric --probe arguments stage mcMMO + fabric-api $st_fapi + $fb_fcap + the probe only (exit 0)"; pass=$((pass+1))
    else
        echo "  FAIL  valid Fabric --probe arguments: exit=$rc, want $fb_fcap, mods/ = $(ls "$fbwork/mods" | paste -sd' ')"
        sed 's/^/        | /' "$tmp/out.txt"; fail=$((fail+1))
    fi

    echo
    echo "boot-check self-test: the launch line per loader and boot (TODO.md 85.R-am M26 B)"
    # The REAL launch_cmd, compared whole: boot 2 must carry the verify phase on the loader it was asked for.
    lcmdchk() {  # name, want ("" = refused with 2), loader, phase, probe, launch
        local name="$1" want="$2" got rc; shift 2
        got="$(launch_cmd "$@")"; rc=$?; got="$(printf '%s' "$got" | paste -sd' ')"
        if [[ -z "$want" && "$rc" == 2 ]] || [[ -n "$want" && "$rc" == 0 && "$got" == "$want" ]]; then
            echo "  PASS  $name"; pass=$((pass+1))
        else
            echo "  FAIL  $name: rc $rc, got '$got'"; echo "        want '${want:-<refused, 2>}'"; fail=$((fail+1))
        fi
    }
    stamp_p="-Dmcmmo.forwardProbe=forward-probe.txt -Dmcmmo.forwardProbe.phase=stamp"
    verify_p="-Dmcmmo.forwardProbe=forward-probe-verify.txt -Dmcmmo.forwardProbe.phase=verify"
    for lk in fabric quilt; do
        lcmdchk "launch: $lk boot 1, no probe -> no probe property" "java -Xmx2G -jar L.jar nogui"           "$lk" 1 0 L.jar
        lcmdchk "launch: $lk boot 1, probe -> stamp"               "java -Xmx2G $stamp_p -jar L.jar nogui"  "$lk" 1 1 L.jar
        lcmdchk "launch: $lk boot 2 -> verify, on $lk's own line"  "java -Xmx2G $verify_p -jar L.jar nogui" "$lk" 2 1 L.jar
    done
    for lk in neoforge forge; do
        lcmdchk "launch: $lk boot 1, no probe -> no probe property" "java -Xmx3G @user_jvm_args.txt @a.txt nogui"           "$lk" 1 0 a.txt
        lcmdchk "launch: $lk boot 1, probe -> stamp"               "java -Xmx3G $stamp_p @user_jvm_args.txt @a.txt nogui"  "$lk" 1 1 a.txt
        lcmdchk "launch: $lk boot 2 -> verify, on $lk's own line"  "java -Xmx3G $verify_p @user_jvm_args.txt @a.txt nogui" "$lk" 2 1 a.txt
    done
    lcmdchk "launch: boot 2 with no probe -> refused"        "" fabric 2 0 L.jar
    lcmdchk "launch: phase 3 -> refused"                     "" forge 3 1 a.txt
    lcmdchk "launch: an unknown loader -> refused"           "" forgee 1 1 a.txt
    lcmdchk "launch: no launch jar / args file -> refused"   "" quilt 1 1 ""
    # Every launch line below the self-test is launch_cmd's: an inline `LAUNCH_CMD=(java ...` is the M26 B defect.
    lc_body="$(sed -n '/^# --- arguments ---/,$p' "$0")"
    lc_inline=$(grep -cE '^ *LAUNCH_CMD=\(' <<< "$lc_body")
    lc_calls=$(grep -cE 'launch_cmd "\$LOADER_KIND" [12] ' <<< "$lc_body")
    if [[ "$lc_inline" == 0 && "$lc_calls" == 2 ]]; then
        echo "  PASS  both boots' launch lines come from launch_cmd (2 calls, 0 inline)"; pass=$((pass+1))
    else
        echo "  FAIL  launch lines: $lc_calls launch_cmd calls (want 2), $lc_inline inline LAUNCH_CMD=( (want 0)"; fail=$((fail+1))
    fi

    echo
    echo "boot-check self-test: Forge (TODO.md 85.H H.2)"
    argchk "forge with no --loader-version -> exit 2"       2 --loader forge "$tmp/fake-mcmmo.jar" 26.3
    argchk "a garbage Forge build -> exit 2"                2 --loader forge --loader-version 66.1 "$tmp/fake-mcmmo.jar" 26.3
    argchk "a Forge maven version as the build -> exit 2"   2 --loader forge --loader-version 26.3-66.1.0 "$tmp/fake-mcmmo.jar" 26.3
    argchk "forge with no Minecraft version -> exit 2"      2 --loader forge --loader-version 66.1.0 "$tmp/fake-mcmmo.jar"
    argchk "forge on a Minecraft no node ships -> exit 2"   2 --loader forge --loader-version 66.1.0 "$tmp/fake-mcmmo.jar" 25.9
    argchk "forge with a 3rd positional -> exit 2"          2 --loader forge --loader-version 66.1.0 "$tmp/fake-mcmmo.jar" 26.3 x
    argchk "forge: a missing probe jar -> exit 2"           2 --loader forge --loader-version 66.1.0 --probe "$tmp/nope.jar" "$tmp/fake-mcmmo.jar" 26.3
    # The converse: valid Forge arguments stage mcMMO AND the probe, no fabric-api, and a stale jar goes.
    fwork="$tmp/f$RANDOM"; mkdir -p "$fwork/mods"; : > "$fwork/mods/stale-other-mod.jar"
    BOOT_CHECK_STAGE_ONLY=1 BOOT_CHECK_DIR="$fwork" bash "${BASH_SOURCE[0]}" --loader forge --loader-version 62.0.9 \
        --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" 26.1 >"$tmp/out.txt" 2>&1
    rc=$?
    if [[ "$rc" == 0 && -f "$fwork/mods/fake-mcmmo.jar" && -f "$fwork/mods/fake-probe.jar" \
            && -f "$fwork/mods/ForgeConfigAPIPort-v26.1.5-mc26.1.x-Forge.jar" \
            && ! -e "$fwork/mods/stale-other-mod.jar" && "$(ls "$fwork/mods" | wc -l)" == 3 ]]; then
        echo "  PASS  valid Forge arguments stage mcMMO + the probe + node 26.1.2's Forge FCAP 26.1.5 only (exit 0)"; pass=$((pass+1))
    else
        echo "  FAIL  valid Forge arguments: exit=$rc, mods/ = $(ls "$fwork/mods" | paste -sd' ')"
        sed 's/^/        | /' "$tmp/out.txt"; fail=$((fail+1))
    fi

    echo
    echo "boot-check self-test: Quilt (TODO.md 85.F F.3a)"
    quilt_refusal_self_test; fail=$((fail + $?))
    argchk "quilt with no --loader-version -> exit 2"       2 --loader quilt "$tmp/fake-mcmmo.jar" 26.3
    argchk "a garbage Quilt version -> exit 2"              2 --loader quilt --loader-version 0.30 "$tmp/fake-mcmmo.jar" 26.3
    argchk "quilt with no Minecraft version -> exit 2"      2 --loader quilt --loader-version 0.30.1 "$tmp/fake-mcmmo.jar"
    argchk "a Minecraft no node ships -> exit 2"            2 --loader quilt --loader-version 0.30.1 "$tmp/fake-mcmmo.jar" 25.9
    argchk "quilt: a missing probe jar -> exit 2"           2 --loader quilt --loader-version 0.30.1 --probe "$tmp/nope.jar" "$tmp/fake-mcmmo.jar" 26.3
    argchk "quilt with a 4th positional -> exit 2"          2 --loader quilt --loader-version 0.30.1 "$tmp/fake-mcmmo.jar" 26.3 x y
    # The converse: valid Quilt arguments stage mcMMO + the fabric-api of the node that SHIPS that Minecraft (26.1 is the
    # 26.1.2 node's), from a fake cache, and a stale jar goes. A default read from the active node would stage another.
    q_node="$(node_for_minecraft 26.1)"; q_fapi="$(MCMMO_NODE="$q_node" prop fabric_version)"
    mkdir -p "$tmp/qcache/$q_fapi/h"; : > "$tmp/qcache/$q_fapi/h/fabric-api-$q_fapi.jar"
    qwork="$tmp/q$RANDOM"; mkdir -p "$qwork/mods"; : > "$qwork/mods/stale-other-mod.jar"
    BOOT_CHECK_STAGE_ONLY=1 BOOT_CHECK_DIR="$qwork" BOOT_CHECK_FAPI_CACHE="$tmp/qcache" bash "${BASH_SOURCE[0]}" \
        --loader quilt --loader-version 0.30.1 --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" 26.1 >"$tmp/out.txt" 2>&1
    rc=$?
    if [[ "$rc" == 0 && -n "$q_fapi" && -f "$qwork/mods/fake-mcmmo.jar" && -f "$qwork/mods/fabric-api-$q_fapi.jar" \
            && -f "$qwork/mods/ForgeConfigAPIPort-v26.1.5-mc26.1.x-Fabric.jar" && -f "$qwork/mods/fake-probe.jar" \
            && ! -e "$qwork/mods/stale-other-mod.jar" && "$(ls "$qwork/mods" | wc -l)" == 4 ]]; then
        echo "  PASS  valid Quilt arguments stage mcMMO + node $q_node's fabric-api $q_fapi + its Fabric FCAP 26.1.5 + the probe only (exit 0)"; pass=$((pass+1))
    else
        echo "  FAIL  valid Quilt arguments: exit=$rc, fapi='$q_fapi', mods/ = $(ls "$qwork/mods" | paste -sd' ')"
        sed 's/^/        | /' "$tmp/out.txt"; fail=$((fail+1))
    fi
    nmchk() {  # mc, want
        local got; got="$(node_for_minecraft "$1")"
        if [[ "$got" == "$2" ]]; then
            echo "  PASS  node_for_minecraft $1 -> '${got}'"; pass=$((pass+1))
        else
            echo "  FAIL  node_for_minecraft $1: got '$got', want '$2'"; fail=$((fail+1))
        fi
    }
    nmchk 26.1   26.1.2
    nmchk 26.1.1 26.1.2
    nmchk 26.3   26.3
    nmchk 26.4   26.4.1
    nmchk 26.4.1 26.4.1
    nmchk 25.9   ""
    nmchk 26     ""
    got_qart="$(QUILT_INSTALLER_VERSION=0.15.1 loader_artifact quilt 0.30.1)"
    if [[ "$got_qart" == "0.30.1 https://maven.quiltmc.org/repository/release/org/quiltmc/quilt-installer/0.15.1/quilt-installer-0.15.1" ]] \
            && ! QUILT_INSTALLER_VERSION="" loader_artifact quilt 0.30.1 >/dev/null 2>&1 \
            && ! QUILT_INSTALLER_VERSION=0.15.1 loader_server quilt 0.30.1 "$tmp/qs" "" 2>/dev/null && [[ ! -e "$tmp/qs" ]]; then
        echo "  PASS  loader_artifact quilt names the installer's coordinate; no installer version or no MC is refused"; pass=$((pass+1))
    else
        echo "  FAIL  loader_artifact quilt='$got_qart', or an empty installer version / MC was accepted"; fail=$((fail+1))
    fi

    mcchk() {  # build, want
        local got; got="$(neoforge_minecraft "$1")"
        if [[ "$got" == "$2" ]]; then
            echo "  PASS  neoforge_minecraft $1 -> '${got}'"; pass=$((pass+1))
        else
            echo "  FAIL  neoforge_minecraft $1: got '$got', want '$2'"; fail=$((fail+1))
        fi
    }
    mcchk 26.1.0.19-beta 26.1
    mcchk 26.1.1.15-beta 26.1.1
    mcchk 26.1.2.124     26.1.2
    mcchk 26.3.0.99      26.3
    mcchk 26.3           ""
    mcchk 26.3.0.99-rc1  ""

    want_args="libraries/net/neoforged/neoforge/26.3.0.99/unix_args.txt"
    case "$(uname -s)" in MINGW* | MSYS* | CYGWIN*) want_args="libraries/net/neoforged/neoforge/26.3.0.99/win_args.txt" ;; esac
    got_args="$(loader_args neoforge 26.3.0.99)"
    got_art="$(loader_artifact neoforge 26.3.0.99)"
    if [[ "$got_args" == "$want_args" \
            && "$got_art" == "26.3.0.99 https://maven.neoforged.net/releases/net/neoforged/neoforge/26.3.0.99/neoforge-26.3.0.99" ]]; then
        echo "  PASS  loader_args / loader_artifact name the exact file and coordinate"; pass=$((pass+1))
    else
        echo "  FAIL  loader_args='$got_args' (want $want_args), loader_artifact='$got_art'"; fail=$((fail+1))
    fi
    if ! loader_artifact forgee 26.3 >/dev/null 2>&1; then
        echo "  PASS  loader_artifact refuses a loader it has no row for"; pass=$((pass+1))
    else
        echo "  FAIL  loader_artifact accepted 'forgee', which has no row"; fail=$((fail+1))
    fi
    # Forge (TODO.md 85.H H.2): the coordinate and argument file of <mc>-<build>; a bare build names no installer.
    want_fargs="libraries/net/minecraftforge/forge/26.3-66.1.0/unix_args.txt"
    case "$(uname -s)" in MINGW* | MSYS* | CYGWIN*) want_fargs="libraries/net/minecraftforge/forge/26.3-66.1.0/win_args.txt" ;; esac
    got_fargs="$(loader_args forge 26.3-66.1.0)"
    got_fart="$(loader_artifact forge 26.3-66.1.0)"
    if [[ "$got_fargs" == "$want_fargs" \
            && "$got_fart" == "26.3-66.1.0 https://maven.minecraftforge.net/net/minecraftforge/forge/26.3-66.1.0/forge-26.3-66.1.0" \
            && "$(loader_artifact forge 26.1.2-64.1.5)" == "26.1.2-64.1.5 https://maven.minecraftforge.net/net/minecraftforge/forge/26.1.2-64.1.5/forge-26.1.2-64.1.5" ]] \
            && ! loader_artifact forge 66.1.0 >/dev/null 2>&1 && ! loader_artifact forge 26.3-66.1 >/dev/null 2>&1 \
            && ! loader_server forge 66.1.0 "$tmp/fs" 2>/dev/null && [[ ! -e "$tmp/fs" ]]; then
        echo "  PASS  loader_args / loader_artifact forge name the exact file and coordinate; a bare build is refused"; pass=$((pass+1))
    else
        echo "  FAIL  loader_args forge='$got_fargs' (want $want_fargs), loader_artifact forge='$got_fart', or a bare build was accepted"; fail=$((fail+1))
    fi

    # fetch_checked against the stub curl, which writes an EMPTY file (SHA-1 da39a3ee...). The REAL function.
    empty_sha=da39a3ee5e6b4b0d3255bfef95601890afd80709
    fcchk() {  # name, sha, want-rc, want-kept(0/1)
        local name="$1" rc dest="$tmp/fc$RANDOM/x.jar" has=0
        : > "$tmp/curl.log"
        ( export PATH="$tmp/bin:$PATH" STUB_CURL_RC=0 STUB_CURL_LOG="$tmp/curl.log"; fetch_checked "https://example.invalid/x.jar" "$2" "$dest" ) 2>/dev/null
        rc=$?
        [[ -f "$dest" ]] && has=1
        if [[ "$rc" == "$3" && "$has" == "$4" && ! -e "$dest.tmp" ]]; then
            echo "  PASS  $name (rc $rc, kept=$has)"; pass=$((pass+1))
        else
            echo "  FAIL  $name: rc $rc (want $3), kept=$has (want $4), tmp left=$([[ -e "$dest.tmp" ]] && echo yes || echo no)"; fail=$((fail+1))
        fi
    }
    fcchk "fetch_checked: the SHA-1 matches -> kept"           "$empty_sha" 0 1
    fcchk "fetch_checked: the SHA-1 differs -> NOTHING kept"   "0000000000000000000000000000000000000000" 1 0
    fcchk "fetch_checked: no SHA-1 at all -> refused"          "" 1 0
    if [[ ! -s "$tmp/curl.log" ]]; then
        echo "  PASS  fetch_checked with no SHA-1 never downloads"; pass=$((pass+1))
    else
        echo "  FAIL  fetch_checked with no SHA-1 still called curl"; fail=$((fail+1))
    fi

    pvchk() {  # name, content ("" = no file), want-rc
        local name="$1" rc f="$tmp/pv$RANDOM.txt"
        [[ -n "$2" ]] && printf '%s\n' "$2" > "$f"
        probe_verdict "$f"; rc=$?
        if [[ "$rc" == "$3" ]]; then
            echo "  PASS  $name (rc $rc)"; pass=$((pass+1))
        else
            echo "  FAIL  $name: rc $rc, want $3"; fail=$((fail+1))
        fi
    }
    pvchk "probe_verdict: 'PASS 31' -> 0"                     "PASS 31" 0
    pvchk "probe_verdict: a CRLF 'PASS 31' -> 0"              "$(printf 'PASS 31\r')" 0
    pvchk "probe_verdict: 'FAIL: useBlock' -> 1"              "FAIL: useBlock" 1
    pvchk "probe_verdict: PASS on a later line only -> 1"     "$(printf 'FAIL: x\nPASS 3')" 1
    pvchk "probe_verdict: a bare 'PASS' (no count) -> 1"      "PASS" 1
    pvchk "probe_verdict: no file -> 1"                       "" 1

    # TODO.md 85.H M22b: boot 2 re-opens boot 1's world. Each row is two-sided where it can be: the world is in
    # boot 1's list AND not in boot 2's, so a function that returned one list for both fails one of them.
    bcchk() {  # name, phase, path, want ("in" | "out"), [level, default bootcheck]
        local name="$1" got list
        list="$(boot_clear_paths /w "${5-bootcheck}" "$2")"
        if grep -qxF "$3" <<< "$list"; then got=in; else got=out; fi
        if [[ "$got" == "$4" ]]; then
            echo "  PASS  $name"; pass=$((pass+1))
        else
            echo "  FAIL  $name: $3 is $got, want $4"; fail=$((fail+1))
        fi
    }
    bcchk "clear paths: boot 1 clears the world"                 1 /w/bootcheck in
    bcchk "clear paths: boot 2 NEVER clears the world"           2 /w/bootcheck out
    bcchk "clear paths: boot 1 clears both verdict files"        1 /w/forward-probe-verify.txt in
    bcchk "clear paths: boot 2 clears its own verdict"           2 /w/forward-probe-verify.txt in
    bcchk "clear paths: boot 2 keeps boot 1's verdict"           2 /w/forward-probe.txt out
    bcchk "clear paths: boot 2 clears logs (a stale log grades)" 2 /w/logs in
    bcchk "clear paths: boot 2 clears the java exit marker"      2 /w/java.exit in
    bcrc() {  # name, want-rc, args...
        local name="$1" want="$2" rc; shift 2
        boot_clear_paths "$@" >/dev/null; rc=$?
        if [[ "$rc" == "$want" ]]; then
            echo "  PASS  $name (rc $rc)"; pass=$((pass+1))
        else
            echo "  FAIL  $name: rc $rc, want $want"; fail=$((fail+1))
        fi
    }
    bcrc "clear paths: an unknown phase -> refused"   2 /w bootcheck 3
    bcrc "clear paths: no level name -> refused"      2 /w "" 1
    bcrc "clear paths: no work dir -> refused"        2 "" bootcheck 1
    bcrc "clear paths: boot 2 -> ok"                  0 /w bootcheck 2

    # TODO.md 85.F M16: the cached launcher answered a request for another loader, and nothing noticed.
    lcchk() {  # name, stamp content ("" = no file), want, want-rc
        local name="$1" rc f="$tmp/lc$RANDOM.for"
        [[ -n "$2" ]] && printf '%s\n' "$2" > "$f"
        launcher_current "$f" "$3"; rc=$?
        if [[ "$rc" == "$4" ]]; then
            echo "  PASS  $name (rc $rc)"; pass=$((pass+1))
        else
            echo "  FAIL  $name: rc $rc, want $4"; fail=$((fail+1))
        fi
    }
    lcchk "launcher stamp: the same mc/loader/installer -> current"  "26.3 0.19.3 1.1.2" "26.3 0.19.3 1.1.2" 0
    lcchk "launcher stamp: a CRLF stamp of the same -> current"      "$(printf '26.3 0.19.3 1.1.2\r')" "26.3 0.19.3 1.1.2" 0
    lcchk "launcher stamp: another loader -> refetch"                "26.3 0.19.5 1.1.2" "26.3 0.19.3 1.1.2" 1
    lcchk "launcher stamp: a loader sharing the prefix -> refetch"   "26.3 0.19.35 1.1.2" "26.3 0.19.3 1.1.2" 1
    lcchk "launcher stamp: none (a pre-stamp launcher) -> refetch"   "" "26.3 0.19.3 1.1.2" 1
    flchk() {  # name, log line ("" = empty log), want output, [loader name, default Fabric]
        local name="$1" got f="$tmp/fl$RANDOM.log"
        printf '%s\n' "$2" > "$f"
        got="$(loader_ran "$f" "${4:-Fabric}")"
        if [[ "$got" == "$3" ]]; then
            echo "  PASS  $name ('$got')"; pass=$((pass+1))
        else
            echo "  FAIL  $name: got '$got', want '$3'"; fail=$((fail+1))
        fi
    }
    flchk "loader line: Fabric -> mc and loader" \
        "[03:42:35] [main/INFO]: Loading Minecraft 26.3 with Fabric Loader 0.19.5" "26.3 0.19.5"
    flchk "loader line: a CRLF line -> the same, no CR" \
        "$(printf '[03:42:35] [main/INFO]: Loading Minecraft 26.3 with Fabric Loader 0.19.3\r')" "26.3 0.19.3"
    flchk "loader line: a Quilt server -> nothing" \
        "[03:42:35] [main/INFO]: Loading Minecraft 26.3 with Quilt Loader 0.30.1" ""
    flchk "loader line: no line -> nothing"  "" ""
    flchk "loader line: Quilt -> mc and loader" \
        "[03:42:35] [main/INFO]: Loading Minecraft 26.3 with Quilt Loader 0.30.1" "26.3 0.30.1" Quilt
    flchk "loader line: a CRLF Quilt line -> the same, no CR" \
        "$(printf '[03:42:35] [main/INFO]: Loading Minecraft 26.1.1 with Quilt Loader 0.30.1\r')" "26.1.1 0.30.1" Quilt
    flchk "loader line: a Fabric server, asked for Quilt -> nothing" \
        "[03:42:35] [main/INFO]: Loading Minecraft 26.3 with Fabric Loader 0.19.5" "" Quilt
    # Forge's own line (TODO.md 85.H H.2), as Forge 66.1.0 logs it.
    rdchk() {  # name, reader, log line ("" = empty log), want output
        local name="$1" got f="$tmp/rd$RANDOM.log"
        printf '%s\n' "$3" > "$f"
        got="$("$2" "$f")"
        if [[ "$got" == "$4" ]]; then
            echo "  PASS  $name ('$got')"; pass=$((pass+1))
        else
            echo "  FAIL  $name: got '$got', want '$4'"; fail=$((fail+1))
        fi
    }
    rdchk "forge line: -> mc and build" forge_ran \
        "[29Oct2026 18:29:21.626] [modloading-worker-0/INFO] [net.minecraftforge.common.ForgeMod/FORGEMOD]: Forge mod loading, version 66.1.0, for MC 26.3 with MCP 20260918.230105" \
        "26.3 66.1.0"
    rdchk "forge line: a CRLF line -> the same, no CR" forge_ran \
        "$(printf '[x] [y/INFO] [z/FORGEMOD]: Forge mod loading, version 62.0.9, for MC 26.1 with MCP 1\r')" "26.1 62.0.9"
    rdchk "forge line: a Fabric log -> nothing" forge_ran \
        "[03:42:35] [main/INFO]: Loading Minecraft 26.3 with Fabric Loader 0.19.5" ""
    rdchk "forge line: no line -> nothing" forge_ran "" ""
    rdchk "MixinExtras: the version initialised" mixinextras_loaded \
        "[29Oct2026 18:29:11.121] [main/INFO] [MixinExtras|Service/]: Initializing MixinExtras via com.llamalad7.mixinextras.service.MixinExtrasServiceImpl(version=0.5.4)." \
        "0.5.4"
    rdchk "MixinExtras: no line -> nothing" mixinextras_loaded "" ""

    # The work-dir guard, on the REAL function and through the script. 🔑 `build/boot-check-guardtest` shares
    # the string prefix `build/boot-check`; a guard without the trailing `/` passes it and deletes inside it.
    wdchk() {  # name, dir, want-rc
        local name="$1" rc; work_dir_ok "$2" 2>/dev/null; rc=$?
        if [[ "$rc" == "$3" ]]; then
            echo "  PASS  $name (rc $rc)"; pass=$((pass+1))
        else
            echo "  FAIL  $name: rc $rc, want $3"; fail=$((fail+1))
        fi
    }
    wdchk "work dir: empty -> refused"                    ""                                   2
    wdchk "work dir: relative -> refused"                 "run/real/x"                         2
    wdchk "work dir: '..' -> refused"                     "$REPO/run/real/../../x"             2
    wdchk "work dir: the repo itself -> refused"          "$REPO"                              2
    wdchk "work dir: the root of run/real -> refused"     "$REPO/run/real"                     2
    wdchk "work dir: a prefix sibling -> refused"         "$REPO/build/boot-check-guardtest/x" 2
    wdchk "work dir: a real server's install -> ok"       "$REPO/run/real/neoforge/26.3/26.3.0.99/server" 0
    wdchk "work dir: this script's build dir -> ok"       "$REPO/build/boot-check/26.3"        0
    # Its own dir per run (a broken guard stages into it, and the next run must not grade that), and NeoForge
    # arguments, so a broken guard stages one empty jar there rather than a copy of fabric-api.
    outside="$REPO/build/boot-check-guardtest-$$"
    mkdir -p "$outside/mods"; : > "$outside/mods/must-survive.jar"
    BOOT_CHECK_STAGE_ONLY=1 BOOT_CHECK_DIR="$outside" bash "${BASH_SOURCE[0]}" --loader neoforge         --loader-version 26.3.0.99 "$tmp/fake-mcmmo.jar" >"$tmp/out.txt" 2>&1
    rc=$?
    if [[ "$rc" == 2 && -f "$outside/mods/must-survive.jar" && ! -e "$outside/mods/fake-mcmmo.jar" ]]; then
        echo "  PASS  the script refuses a work dir outside its roots, and deletes nothing there (exit 2)"; pass=$((pass+1))
    else
        echo "  FAIL  outside work dir: exit=$rc, survived=$([[ -f "$outside/mods/must-survive.jar" ]] && echo yes || echo NO)"
        sed 's/^/        | /' "$tmp/out.txt"; fail=$((fail+1))
    fi
    rm -f "$outside/mods/must-survive.jar" "$outside/mods/fake-mcmmo.jar"; rmdir "$outside/mods" "$outside"

    echo
    echo "boot-check self-test: Forge Config API Port (TODO.md 85.R-am, M25 C6)"
    # The control's verdict, on each loader's REAL line (measured session 57) and on what must not pass for it.
    ctlchk() {  # name, loader, want-rc, log-content
        local rc
        printf '%s\n' "$4" > "$tmp/control.log"
        fcap_control_verdict "$2" "$tmp/control.log"; rc=$?
        if [[ "$rc" == "$3" ]]; then echo "  PASS  $1 (rc $rc)"; pass=$((pass+1))
        else echo "  FAIL  $1: rc $rc, want $3"; fail=$((fail+1)); fi
    }
    fab_line="	 - Mod 'mcMMO' (mcmmo) 1.5.2-SNAPSHOT+mc26.3 requires version 26.3.1 or later of forgeconfigapiport, which is missing!"
    qui_line='mcMMO requires version [26.3.1, ∞) of forgeconfigapiport, which is missing!'
    frg_line="	Mod ID: 'forgeconfigapiport', Requested by: 'mcmmo', Expected range: '[26.3.1,)', Actual version: '[MISSING]'"
    ctlchk "control: Fabric's missing-FCAP line holds it"          fabric 0 "$fab_line"
    ctlchk "control: Quilt's missing-FCAP line holds it"           quilt 0 "$qui_line"
    ctlchk "control: Forge's missing-FCAP line holds it"           forge 0 "$frg_line"
    # The CR held in a variable, never a bare ANSI-C one (ShellCrStripHazardTest says why).
    cr="$(printf '\r')"
    ctlchk "control: a CRLF log still holds it"                    forge 0 "$frg_line$cr"
    ctlchk "control: a booted log does not"                        fabric 1 '[15:00:00] [Server thread/INFO]: Done (12.345s)! For help, type "help"'
    ctlchk "control: an unrelated load failure does not"           fabric 1 "	 - Mod 'mcMMO' (mcmmo) 1.5.2 requires version 0.161.0 or later of fabric-api, which is missing!"
    ctlchk "control: ANOTHER mod's missing FCAP does not"          forge 1 "	Mod ID: 'forgeconfigapiport', Requested by: 'othermod', Expected range: '[26.3.1,)', Actual version: '[MISSING]'"
    ctlchk "control: an FCAP of the wrong version does not"        forge 1 "	Mod ID: 'forgeconfigapiport', Requested by: 'mcmmo', Expected range: '[26.3.1,)', Actual version: '26.2.1'"
    ctlchk "control: one loader's line does not hold another's"    quilt 1 "$fab_line"
    ctlchk "control: NeoForge has no control"                      neoforge 2 "$frg_line"
    # Staging: each non-NeoForge run stages the FCAP jar of the node that ships its Minecraft; the control stages none.
    fwork="$tmp/ff$RANDOM"
    MCMMO_NO_FCAP=1 BOOT_CHECK_STAGE_ONLY=1 BOOT_CHECK_DIR="$fwork" bash "${BASH_SOURCE[0]}" --loader forge \
        --loader-version 62.0.9 "$tmp/fake-mcmmo.jar" 26.1 >"$tmp/out.txt" 2>&1
    rc=$?
    if [[ "$rc" == 0 && "$(ls "$fwork/mods")" == fake-mcmmo.jar ]] && grep -q 'CONTROL (MCMMO_NO_FCAP=1)' "$tmp/out.txt"; then
        echo "  PASS  the control stages mcMMO alone and says it is the control (exit 0)"; pass=$((pass+1))
    else
        echo "  FAIL  the control: exit=$rc, mods/ = $(ls "$fwork/mods" | paste -sd' ')"; sed 's/^/        | /' "$tmp/out.txt"; fail=$((fail+1))
    fi
    yaml_guard_self_test > "$tmp/lib.txt"; rc=$?
    if [[ "$rc" == 0 ]] && (( $(grep -c '^  ok ' "$tmp/lib.txt") >= 19 )); then
        echo "  PASS  lib/yaml-guard.sh self-test ($(grep -c '^  ok ' "$tmp/lib.txt") ok)"; pass=$((pass+1))
    else echo "  FAIL  lib/yaml-guard.sh self-test:"; sed 's/^/        | /' "$tmp/lib.txt"; fail=$((fail+1)); fi
    fcap_self_test > "$tmp/lib.txt"; rc=$?
    if [[ "$rc" == 0 ]] && (( $(grep -c '^  ok ' "$tmp/lib.txt") >= 21 )); then
        echo "  PASS  lib/fcap.sh self-test ($(grep -c '^  ok ' "$tmp/lib.txt") ok)"; pass=$((pass+1))
    else echo "  FAIL  lib/fcap.sh self-test:"; sed 's/^/        | /' "$tmp/lib.txt"; fail=$((fail+1)); fi

    echo
    echo "  $pass passed, $fail failed"
    # FLOOR on what RAN (§75): a block that silently stopped running would otherwise read as "0 failed".
    if (( pass + fail < 124 )); then echo "  FAIL  only $((pass + fail)) cases ran; expected at least 124"; exit 1; fi
    [[ "$fail" -eq 0 ]]; exit $?
fi

# --- arguments ---------------------------------------------------------------------------------
# --loader neoforge (TODO.md 85.G M13) takes its build as --loader-version, and the Minecraft version is
# DERIVED from it. Fabric keeps its positionals, so every existing call means what it meant.
LOADER_KIND=fabric
LOADER_BUILD=""
PROBE_JAR=""
positional=()
while (( $# > 0 )); do
    case "$1" in
        --loader | --loader-version | --probe)
            # `shift 2` with one argument left shifts NOTHING, and this loop would never end.
            (( $# >= 2 )) || { echo "error: $1 needs a value" >&2; exit 2; }
            case "$1" in
                --loader) LOADER_KIND="$2" ;;
                --loader-version) LOADER_BUILD="$2" ;;
                --probe) PROBE_JAR="$2" ;;
            esac
            shift 2 ;;
        --*) echo "error: unknown option $1" >&2; exit 2 ;;
        *) positional+=("$1"); shift ;;
    esac
done
set -- "${positional[@]}"

JAR="${1:-}"
[[ -n "$JAR" && -f "$JAR" ]] || {
    echo "usage: scripts/boot-check.sh [--probe <fabric-probe.jar>] <mcmmo.jar> [mcversion] [loader] [fabricapi]" >&2
    echo "       scripts/boot-check.sh --loader neoforge --loader-version <build> [--probe <probe.jar>] <mcmmo-neoforge.jar> [mcversion]" >&2
    echo "       scripts/boot-check.sh --loader quilt --loader-version <quilt loader> [--probe <fabric-probe.jar>] <mcmmo.jar> <mcversion> [fabricapi]" >&2
    echo "       scripts/boot-check.sh --loader forge --loader-version <build> [--probe <probe.jar>] <mcmmo-forge.jar> <mcversion>" >&2
    exit 2
}
JAR="$(cd "$(dirname "$JAR")" && pwd)/$(basename "$JAR")"

case "$LOADER_KIND" in
    fabric)
        if [[ -n "$LOADER_BUILD" ]]; then
            echo "error: --loader-version is the other loaders'. Fabric takes [mcversion] [loader] [fabricapi]." >&2
            exit 2
        fi
        MC="${2:-$(prop minecraft_version)}"
        LOADER="${3:-$(prop loader_version)}"
        FAPI="${4:-$(prop fabric_version)}"
        INSTALLER="$(prop fabric_installer_version)"
        [[ "$INSTALLER" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] \
            || { echo "error: gradle.properties fabric_installer_version is not a release version: '$INSTALLER'" >&2; exit 2; }
        INIT_NAME=Fabric
        WORK="${BOOT_CHECK_DIR:-$REPO/build/boot-check/$MC}"
        ;;
    neoforge)
        nf_mc="$(neoforge_minecraft "$LOADER_BUILD")"
        [[ -n "$nf_mc" ]] || { echo "error: --loader neoforge needs --loader-version <build> (e.g. 26.3.0.99), got '$LOADER_BUILD'" >&2; exit 2; }
        (( $# <= 2 )) || { echo "error: --loader neoforge takes <jar> [mcversion]; the loader is --loader-version" >&2; exit 2; }
        MC="${2:-$nf_mc}"
        [[ "$MC" == "$nf_mc" ]] || { echo "error: NeoForge $LOADER_BUILD is for Minecraft $nf_mc, not $MC" >&2; exit 2; }
        INIT_NAME=NeoForge
        WORK="${BOOT_CHECK_DIR:-$REPO/run/real/neoforge/$MC/$LOADER_BUILD/server}"
        ;;
    quilt)
        [[ "$LOADER_BUILD" =~ ^[0-9]+\.[0-9]+\.[0-9]+(-beta\.[0-9]+)?$ ]] \
            || { echo "error: --loader quilt needs --loader-version <Quilt Loader> (e.g. 0.30.1), got '$LOADER_BUILD'" >&2; exit 2; }
        (( $# >= 2 && $# <= 3 )) || { echo "error: --loader quilt takes <jar> <mcversion> [fabricapi]; a Quilt build implies no Minecraft version" >&2; exit 2; }
        MC="$2"
        # The node that SHIPS this Minecraft, so its fabric-api is the default; never the active node's.
        Q_NODE="$(node_for_minecraft "$MC")" \
            || { echo "error: no node declares Minecraft $MC in supported_minecraft_versions (nodes: $(declared_nodes | paste -sd' '))" >&2; exit 2; }
        refuse_unsupported_quilt "$Q_NODE" || exit 2
        LOADER="$LOADER_BUILD"
        FAPI="${3:-$(MCMMO_NODE="$Q_NODE" prop fabric_version)}"
        QUILT_INSTALLER_VERSION="$(prop quilt_installer_version)"
        INIT_NAME=Fabric
        WORK="${BOOT_CHECK_DIR:-$REPO/run/real/quilt/$MC/$LOADER_BUILD/server}"
        ;;
    forge)
        [[ "$LOADER_BUILD" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] \
            || { echo "error: --loader forge needs --loader-version <Forge build> (e.g. 66.1.0), got '$LOADER_BUILD'" >&2; exit 2; }
        (( $# == 2 )) || { echo "error: --loader forge takes <jar> <mcversion>; a Forge build implies no Minecraft version" >&2; exit 2; }
        MC="$2"
        F_NODE="$(node_for_minecraft "$MC")" \
            || { echo "error: no node declares Minecraft $MC in supported_minecraft_versions (nodes: $(declared_nodes | paste -sd' '))" >&2; exit 2; }
        INIT_NAME=Forge
        WORK="${BOOT_CHECK_DIR:-$REPO/run/real/forge/$MC/$LOADER_BUILD/server}"
        ;;
    *) echo "error: --loader is fabric, neoforge, quilt or forge, got '$LOADER_KIND'" >&2; exit 2 ;;
esac
# The probe jar: the loader's own (`:<loader>:<node>:probeJar`; Quilt runs Fabric's). Every loader takes one.
HAS_PROBE=0
if [[ -n "$PROBE_JAR" ]]; then
    [[ -f "$PROBE_JAR" ]] || { echo "error: no probe jar at $PROBE_JAR" >&2; exit 2; }
    PROBE_JAR="$(cd "$(dirname "$PROBE_JAR")" && pwd)/$(basename "$PROBE_JAR")"
    HAS_PROBE=1
fi
# An env var, not a 5th positional -- the same call the fabric-api coordinate already made.
PORT="${BOOT_CHECK_PORT:-25565}"

# Before the first mkdir or rm in it.
work_dir_ok "$WORK" || exit 2
LOG="$WORK/logs/latest.log"
mkdir -p "$WORK/mods"

if [[ "$LOADER_KIND" == fabric ]]; then
    echo "=== boot-check: MC $MC / loader $LOADER / fabric-api $FAPI${PROBE_JAR:+ / probe $PROBE_JAR}"
elif [[ "$LOADER_KIND" == quilt ]]; then
    echo "=== boot-check: MC $MC / Quilt Loader $LOADER (installer $QUILT_INSTALLER_VERSION, node $Q_NODE) / fabric-api $FAPI${PROBE_JAR:+ / probe $PROBE_JAR}"
elif [[ "$LOADER_KIND" == forge ]]; then
    echo "=== boot-check: MC $MC / Forge $LOADER_BUILD (node $F_NODE)${PROBE_JAR:+ / probe $PROBE_JAR}"
else
    echo "=== boot-check: MC $MC / NeoForge $LOADER_BUILD${PROBE_JAR:+ / probe $PROBE_JAR}"
fi
echo "=== jar: $JAR"
command -v sha256sum >/dev/null && sha256sum "$JAR"

# --- fabric-api: cache, then download, then REFUSE ----------------------------------------------
# ⚠️⚠️ THIS USED TO `warn:` AND CARRY ON, and that is TODO §12.2. The server then booted with no
# fabric-api, mcMMO could not load, the log never reached "Done (", and the verdict printed
#     ❌ FAIL: never reached 'Done ('
# at exit 1 -- the same code a real mod failure returns. A dependency that was never staged is then
# indistinguishable from the mod breaking the server, which is the one distinction this script
# exists to make.
#
# 🔑 It bit hardest exactly where it was least expected: a band's NON-PINNED version. Gradle only
# ever resolves the pinned coordinate, so asking for a second version's fabric-api asks for
# something Loom was never told to fetch -- i.e. the gate was weakest on the extra run that exists
# to widen coverage.
#
# Staged BEFORE the launcher download on purpose: it is the cheaper check and the one that used to
# fail silently, so failing fast here costs nothing and saves a download that would be discarded.
rm -f "$WORK"/mods/*.jar
cp "$JAR" "$WORK/mods/" || { echo "error: could not stage $JAR into $WORK/mods" >&2; exit 2; }

# fabric-api is Fabric's and Quilt's (Quilt runs the Fabric jar on Fabric API, R-ag); NeoForge and Forge need nothing beside
# mcMMO (and, with --probe, the probe).
if [[ "$LOADER_KIND" == fabric || "$LOADER_KIND" == quilt ]]; then
    stage_fabric_api "$FAPI" "$WORK/mods" "$MC" \
        "${BOOT_CHECK_FAPI_CACHE:-$HOME/.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api}" || exit 2
fi
# Forge Config API Port: mcMMO's settings.toml needs it everywhere but NeoForge, and mcMMO declares it required. The pin
# is the fcap_version of the node that SHIPS this Minecraft, as fabric-api's default is.
if [[ "$LOADER_KIND" != neoforge ]]; then
    FCAP_NODE="$(node_for_minecraft "$MC")" \
        || { echo "error: no node declares Minecraft $MC in supported_minecraft_versions, so no fcap_version applies" >&2; exit 2; }
    stage_fcap "$LOADER_KIND" "$(MCMMO_NODE="$FCAP_NODE" prop fcap_version)" "$WORK/mods" \
        "${BOOT_CHECK_FCAP_CACHE:-$REPO/run/real/fcap}" || exit 2
fi
if [[ -n "$PROBE_JAR" ]]; then
    cp "$PROBE_JAR" "$WORK/mods/" || { echo "error: could not stage $PROBE_JAR into $WORK/mods" >&2; exit 2; }
    echo "=== probe staged: $(basename "$PROBE_JAR")"
fi

# The self-test asserts staging and nothing else, so it stops here -- before any download or JVM.
if [[ -n "${BOOT_CHECK_STAGE_ONLY:-}" ]]; then
    echo "=== BOOT_CHECK_STAGE_ONLY set — staging succeeded, stopping before the server launcher"
    exit 0
fi

# --- server launcher -------------------------------------------------------------------------
# exit 2, not 1, on either loader: a server that could not be fetched or installed says nothing about the mod.
PROBE_FILE="$WORK/forward-probe.txt"
if [[ "$LOADER_KIND" == fabric ]]; then
    # The path stays put: brew-smoke.sh launches this same file. A launcher fetched for another
    # loader (or with no stamp) is replaced, through a temp file, so a failed fetch leaves no half-written jar.
    LAUNCH="$WORK/fabric-server-launch.jar"
    LAUNCH_STAMP="$WORK/fabric-server-launch.for"
    LAUNCH_WANT="$MC $LOADER $INSTALLER"
    if [[ ! -f "$LAUNCH" ]] || ! launcher_current "$LAUNCH_STAMP" "$LAUNCH_WANT"; then
        URL="https://meta.fabricmc.net/v2/versions/loader/${MC}/${LOADER}/${INSTALLER}/server/jar"
        cached=none
        [[ -f "$LAUNCH" ]] && cached='no stamp'
        [[ -f "$LAUNCH" && -f "$LAUNCH_STAMP" ]] && cached="$(tr -d '\r' < "$LAUNCH_STAMP")"
        echo "=== downloading $URL (cached launcher: $cached)"
        rm -f "$LAUNCH_STAMP" "$LAUNCH.part"
        if ! curl -fsS --max-time 300 -o "$LAUNCH.part" "$URL"; then
            rm -f "$LAUNCH.part"
            echo "❌ ENVIRONMENT: could not fetch the server launcher for $MC / $LOADER" >&2; exit 2
        fi
        mv -f "$LAUNCH.part" "$LAUNCH" || { echo "❌ ENVIRONMENT: could not replace $LAUNCH" >&2; exit 2; }
        printf '%s\n' "$LAUNCH_WANT" > "$LAUNCH_STAMP"
    fi
    LAUNCH_TARGET="$LAUNCH"
elif [[ "$LOADER_KIND" == quilt ]]; then
    # The installer's own launch jar; it finds server.jar through quilt-server-launcher.properties beside it.
    loader_server quilt "$LOADER" "$WORK" "$MC" || { echo "❌ ENVIRONMENT: could not install a Quilt $LOADER server for $MC into $WORK" >&2; exit 2; }
    LAUNCH_TARGET=quilt-server-launch.jar
else
    # NeoForge and Forge: the installer's own launch line (its run.bat), as ../Commitment's smokes run it.
    # Forge's installer is named by <mc>-<build> (lib/server-jars.sh).
    NF_LOADER="$LOADER_KIND" NF_VERSION="$LOADER_BUILD" NF_NAME=NeoForge
    [[ "$LOADER_KIND" == forge ]] && NF_VERSION="$MC-$LOADER_BUILD" NF_NAME=Forge
    loader_server "$NF_LOADER" "$NF_VERSION" "$WORK" || { echo "❌ ENVIRONMENT: could not install a $NF_NAME $NF_VERSION server into $WORK" >&2; exit 2; }
    LAUNCH_TARGET="$(loader_args "$NF_LOADER" "$NF_VERSION")" || exit 2
fi
launch_list="$(launch_cmd "$LOADER_KIND" 1 "$HAS_PROBE" "$LAUNCH_TARGET")" \
    || { echo "error: no launch line for $LOADER_KIND boot 1 (launch '$LAUNCH_TARGET')" >&2; exit 2; }
mapfile -t LAUNCH_CMD <<< "$launch_list"
VERIFY_FILE="$WORK/forward-probe-verify.txt"

LEVEL=bootcheck
echo "eula=true" > "$WORK/eula.txt"
server_props "$LEVEL" "$PORT" > "$WORK/server.properties"

cd "$WORK" || exit 2

# Kill ONLY the tail this script started, identified by the PID it recorded for itself.
#
# ⚠️⚠️ Do not be tempted by `pkill -f tail` or "kill every /usr/bin/tail". Two separate failures:
# MSYS `pkill` silently does not kill them (verified: 8 alive, pkill reported success, all 8 still
# running), and a blanket kill also destroys the caller's own `… | tail -20`, which closes this
# script's stdout and kills it with SIGPIPE (exit 141) before it can print a verdict.
reap() {
    local p w
    [[ -f "$WORK/tail.pid" ]] || return 0
    p="$(cat "$WORK/tail.pid" 2>/dev/null)"
    [[ -n "$p" ]] || return 0
    kill "$p" 2>/dev/null
    sleep 1
    if kill -0 "$p" 2>/dev/null && command -v taskkill >/dev/null 2>&1; then
        # MSYS PID -> Windows PID: column 1 is the MSYS pid, column 4 is the WINPID taskkill needs.
        w="$(ps -W 2>/dev/null | awk -v p="$p" '$1==p {print $4}' | head -1)"
        [[ -n "$w" ]] && taskkill //PID "$w" //F >/dev/null 2>&1
    fi
    rm -f "$WORK/tail.pid"
}

# One boot of $LAUNCH_CMD: clear what this phase clears (boot_clear_paths), launch, wait for "Done (". Returns 0
# once the server is up on the loader asked for, 1 if it never booted (THE MOD IS BAD), 2 for the environment (a
# busy port, another loader than asked, a work dir that would not clear). With --probe it runs twice (M22b).
boot_server() {  # phase (1|2)
    local list ran
    local -a paths
    list="$(boot_clear_paths "$WORK" "$LEVEL" "$1")" || return 2
    mapfile -t paths <<< "$list"
    clear_work "${paths[@]}" || return 2
    : > "$WORK/commands.txt"

    # ⚠️⚠️ NEVER drive the JVM from a mkfifo. Under git-bash on Windows, MSYS emulates the FIFO and a
    # native Win32 JVM cannot read it: the console handler dies instantly with
    # `java.io.IOException: The handle is invalid`, the server keeps running, and EVERY command is
    # silently discarded -- while the boot still reaches "Done (" and still logs zero errors. That
    # failure is indistinguishable from success. `tail -f` on a regular file pipes natively.
    #
    # ⚠️⚠️ Never `wait` on this pipeline. Under MSYS bash `$!` is the PID of the PIPELINE, not of java,
    # and the pipeline cannot finish while `tail -f` lives -- so `wait` hangs forever after a run that
    # otherwise completed perfectly (server booted, every command ran, clean shutdown in the log). Both
    # early drafts of this script died exactly there, ten minutes at a time. Progress is therefore
    # tracked ONLY through the log, which is the one signal that reflects the server rather than the
    # shell's process bookkeeping. The one exception is java.exit, which the right-hand subshell writes
    # when java itself has exited: boot 2 must not open the world while boot 1's JVM still holds it.
    #
    # ⚠️⚠️ The `> server-console.out 2>&1` is NOT cosmetic. A backgrounded pipeline inherits the
    # script's stdout, and `tail -f` never exits -- so it holds that pipe open forever. Anything
    # consuming this script's output (`… | tail -20`, a CI log collector, command substitution) then
    # blocks after the script has already finished, and it looks exactly like the server hung.
    # Redirecting to a file means nothing but the script itself ever writes to stdout.
    # The subshell records its own PID and then `exec`s tail, so tail INHERITS that exact PID and
    # reap() can target it precisely instead of pattern-matching every tail on the machine.
    ( echo $BASHPID > tail.pid; exec tail -f -n +1 commands.txt ) \
        | ( "${LAUNCH_CMD[@]}" > server-console.out 2>&1; echo $? > java.exit ) &

    booted=0
    verdict=""
    for _ in $(seq 1 420); do
        verdict="$(boot_verdict "$LOG")"
        [[ "$verdict" == "up" ]] && { booted=1; break; }
        # Break immediately rather than waiting out the remaining ~400s: the server has already gone.
        [[ "$verdict" == "portbusy" ]] && break
        # The JVM itself has exited (a load failure, the no-FCAP control): no "Done (" can follow.
        [[ -s "$WORK/java.exit" ]] && break
        sleep 1
    done
    if [[ "$verdict" == "portbusy" ]]; then
        {
            echo "❌ ENVIRONMENT: port $PORT is already in use — the server shut down before it booted (boot $1)."
            echo "   Nothing was proven about the mod. Exit 2 for the same reason a missing dependency"
            echo "   is: \"never reached 'Done ('\" would have been a verdict on the mod, and wrong."
            echo "   Fix: BOOT_CHECK_PORT=<free port> scripts/boot-check.sh ...   (or free port $PORT)"
        } >&2
        echo "stop" >> "$WORK/commands.txt"
        sleep 3; reap
        return 2
    fi
    # The loader that RAN, from the server's own line (see launcher_current). Another loader than the one asked
    # for is exit 2: nothing was proven on the requested one. No line at all on a server that never booted falls
    # through to the exit 1 below, as before.
    if [[ "$LOADER_KIND" == fabric || "$LOADER_KIND" == quilt ]]; then
        LOADER_NAME=Fabric; [[ "$LOADER_KIND" == quilt ]] && LOADER_NAME=Quilt
        ran="$(loader_ran "$LOG" "$LOADER_NAME")"
        if [[ "$ran" != "$MC $LOADER" && ( -n "$ran" || "$booted" == "1" ) ]]; then
            {
                echo "❌ ENVIRONMENT: asked for Minecraft $MC on $LOADER_NAME Loader $LOADER; the server's log reports '${ran:-no loader line}'."
                echo "   Nothing was proven about the mod on $LOADER_NAME Loader $LOADER. Check the launcher in $WORK."
            } >&2
            echo "stop" >> "$WORK/commands.txt"
            sleep 10; reap
            return 2
        fi
    elif [[ "$LOADER_KIND" == forge ]]; then
        ran="$(forge_ran "$LOG")"
        if [[ "$ran" != "$MC $LOADER_BUILD" && ( -n "$ran" || "$booted" == "1" ) ]]; then
            {
                echo "❌ ENVIRONMENT: asked for Minecraft $MC on Forge $LOADER_BUILD; the server's log reports '${ran:-no Forge line}'."
                echo "   Nothing was proven about the mod on Forge $LOADER_BUILD. Check the install in $WORK."
            } >&2
            echo "stop" >> "$WORK/commands.txt"
            sleep 10; reap
            return 2
        fi
    fi
    if [[ "$booted" != "1" ]]; then
        echo "❌ FAIL: never reached 'Done (' on boot $1 — see $LOG" >&2
        echo "stop" >> "$WORK/commands.txt"
        sleep 10; reap
        return 1
    fi
    return 0
}

# The probe drives its sequence over server ticks from ServerStarted. `stop` before it finishes would grade a
# half-run sequence, so wait for its own end line (it logs ABORTED on a step that threw or an unknown phase).
await_probe_end() {
    for _ in $(seq 1 240); do grep -qE 'mcMMO forward probe: (all steps ran|ABORTED)' "$LOG" 2>/dev/null && return 0; sleep 1; done
    return 1
}

YAML_SNAP="$WORK/yaml-before.sha256"
yaml_snapshot "$WORK/config/mcmmo" "$YAML_SNAP" || exit 2

boot_server 1; rc=$?
(( rc == 2 )) && exit 2
# The control (MCMMO_NO_FCAP=1): the server must NOT boot, and the loader must say why.
if [[ "${MCMMO_NO_FCAP:-}" == "1" && "$LOADER_KIND" != neoforge ]]; then
    echo "=== results ($MC): the no-FCAP control on $LOADER_KIND ==="
    if (( rc == 0 )); then
        echo "stop" >> "$WORK/commands.txt"
        await_server_stop "$LOG" 90 || echo "warn: no 'Stopping server' followed by a quiet log within 90 s" >&2
        reap
        echo "=== ❌ CONTROL FAILED: the server BOOTED without Forge Config API Port, so mcMMO's dependency on it is not"
        echo "    declared, or the loader does not enforce it (log: $LOG)"
        exit 1
    fi
    if fcap_control_verdict "$LOADER_KIND" "$LOG" "$WORK/server-console.out"; then
        echo "=== ✅ CONTROL held: $LOADER_KIND refused mcMMO for its missing forgeconfigapiport dependency, at load"
        exit 0
    fi
    echo "=== ❌ CONTROL FAILED: the server did not boot, but not on mcMMO's forgeconfigapiport dependency. Read:"
    echo "    $LOG"
    echo "    $WORK/server-console.out"
    exit 1
fi
(( rc == 0 )) || exit "$rc"

# 🔑 Canary FIRST. Until an invalid command is provably rejected in the log, nothing below proves
# anything -- a dead console looks exactly like a passing test.
CANARY="boot-check-canary-$$"
echo "$CANARY" >> "$WORK/commands.txt"
for _ in $(seq 1 30); do grep -q "$CANARY" "$LOG" 2>/dev/null && break; sleep 1; done

{ echo "mcmmo"; echo "mcstats"; echo "help mcstats"; } >> "$WORK/commands.txt"
for _ in $(seq 1 30); do grep -q '/mcstats \[' "$LOG" 2>/dev/null && break; sleep 1; done
sleep 2
[[ -n "$PROBE_JAR" ]] && await_probe_end
echo "stop" >> "$WORK/commands.txt"
# Shutdown is confirmed from the log, not from process state -- see the note above.
await_server_stop "$LOG" 90 || echo "warn: no 'Stopping server' followed by a quiet log within 90 s" >&2
# The probe writes its verdict at ServerStopped, the last thing before the JVM exits.
if [[ -n "$PROBE_JAR" ]]; then
    for _ in $(seq 1 30); do [[ -s "$PROBE_FILE" ]] && break; sleep 1; done
fi
reap

# --- verdict -----------------------------------------------------------------------------------
fail=0
chk() { if grep -q "$2" "$LOG" 2>/dev/null; then echo "  ✅ $1"; else echo "  ❌ $1"; fail=1; fi; }
echo "=== results ($MC) ==="
[[ "$LOADER_KIND" == fabric || "$LOADER_KIND" == quilt ]] && echo "  ✅ ran $LOADER_NAME Loader $LOADER (the server's own line)"
[[ "$LOADER_KIND" == forge ]] && echo "  ✅ ran Forge $LOADER_BUILD for MC $MC (the server's own line)"
# Information, not a gate: which MixinExtras applied mcMMO's @Redirect (TODO.md 85.H ruling 7). A failed apply is
# already a mixin failure below.
mixinextras_ver="$(mixinextras_loaded "$LOG")"
echo "  ℹ MixinExtras loaded: ${mixinextras_ver:-none logged}"
chk "console live (canary rejected)"  "$CANARY"
chk "mcMMO initialised"               "mcMMO ($INIT_NAME) initializing"
chk "configs loaded"                  "mcMMO configs loaded"
chk "/mcmmo renders"                  "Use /mcstats to view your skills"
chk "/mcstats dispatches"             "A player is required to run this command here"
chk "clean shutdown"                  "mcMMO server session stopping"

# ERROR / FATAL lines and mixin failures in $LOG; either one sets fail.
# NB: `grep -c` prints 0 and exits 1 when there are no matches, so a `|| echo 0` fallback appends a
# SECOND zero and the arithmetic tests below break on "0\n0". The count alone is already correct.
grade_errors() {
    local err_lines errs known mixf
    err_lines="$(log_errors "$LOG")"
    errs=0; [[ -n "$err_lines" ]] && errs=$(printf '%s\n' "$err_lines" | wc -l | tr -d ' ')
    known=$(grep -cF "$KNOWN_HARNESS_ERROR" "$LOG" 2>/dev/null); known=${known:-0}
    mixf=$(grep -icE "mixin apply failed|InvalidInjectionException|Critical injection failure" "$LOG" 2>/dev/null); mixf=${mixf:-0}
    echo "  ERROR/FATAL lines: $errs   (+$known excluded: the harness's own superflat '$KNOWN_HARNESS_ERROR')"
    [[ -n "$err_lines" ]] && printf '%s\n' "$err_lines" | head -10 | sed 's/^/      | /'
    echo "  mixin failures:    $mixf"
    [[ "$errs" -eq 0 ]] || fail=1
    [[ "$mixf" -eq 0 ]] || fail=1
}

# A probe verdict file; anything but a first line `PASS <n>` sets fail and prints the file.
grade_probe() {  # label, file
    if probe_verdict "$2"; then
        echo "  ✅ $1: $(head -1 "$2" | tr -d '\r\n') ($(sed -n '2s/^scope: //p' "$2" | tr -d '\r\n'))"
    else
        echo "  ❌ $1 (verdict file: $2)"
        if [[ -f "$2" ]]; then sed 's/^/      | /' "$2" | head -40; else echo "      | (never written)"; fi
        fail=1
    fi
}

grade_errors
[[ -n "$PROBE_JAR" ]] && grade_probe "probe, boot 1" "$PROBE_FILE"

# --- boot 2: the same world again, the persistence read-back (TODO.md 85.H M22b) -----------------
# Boot 1's probe stamped mcMMO's two entity markers on a pig and the server saved the world as it stopped. Boot 2
# re-opens THAT world (boot_clear_paths 2 never clears it) and the probe reads the markers back: the only check
# that the loader's storage writes them into the save rather than holding them for one session. Every --probe run
# does it (ruling 4). Skipped when boot 1 already failed: the verdict is exit 1 either way, and a boot 2 on a
# world whose stamp step may never have run would only add a second, misleading failure.
if [[ -n "$PROBE_JAR" ]]; then
    if [[ "$fail" -ne 0 ]]; then
        echo "  ⏭ boot 2 (persistence) not run: boot 1 failed"
    else
        # Boot 1's JVM must be GONE before boot 2 opens its world: a live one still holds session.lock.
        for _ in $(seq 1 60); do [[ -s "$WORK/java.exit" ]] && break; sleep 1; done
        if [[ ! -s "$WORK/java.exit" ]]; then
            echo "❌ ENVIRONMENT: boot 1's server had not exited 60 s after it stopped; boot 2 was not started." >&2
            echo "   Nothing was proven about persistence. Its log: $LOG" >&2
            exit 2
        fi
        cp "$LOG" "$WORK/boot-1.log" || { echo "❌ ENVIRONMENT: could not keep boot 1's log as $WORK/boot-1.log" >&2; exit 2; }
        echo "=== boot 2 ($MC): the same world, -Dmcmmo.forwardProbe.phase=verify (boot 1's log kept: $WORK/boot-1.log)"
        launch_list="$(launch_cmd "$LOADER_KIND" 2 "$HAS_PROBE" "$LAUNCH_TARGET")" \
            || { echo "error: no launch line for $LOADER_KIND boot 2 (launch '$LAUNCH_TARGET')" >&2; exit 2; }
        mapfile -t LAUNCH_CMD <<< "$launch_list"
        boot_server 2; rc=$?
        (( rc == 2 )) && exit 2
        if (( rc == 0 )); then
            await_probe_end
            echo "stop" >> "$WORK/commands.txt"
            await_server_stop "$LOG" 90 || echo "warn: boot 2: no 'Stopping server' followed by a quiet log within 90 s" >&2
            for _ in $(seq 1 30); do [[ -s "$VERIFY_FILE" ]] && break; sleep 1; done
            reap
        else
            fail=1
        fi
        echo "=== results, boot 2: persistence ($MC) ==="
        chk "mcMMO initialised"               "mcMMO ($INIT_NAME) initializing"
        chk "clean shutdown"                  "mcMMO server session stopping"
        grade_errors
        grade_probe "persistence probe" "$VERIFY_FILE"
    fi
fi

echo "=== the player's YAML ($WORK/config/mcmmo) ==="
yaml_unchanged "$WORK/config/mcmmo" "$YAML_SNAP" | sed 's/^/  /'
[[ "${PIPESTATUS[0]}" == 0 ]] || fail=1

if [[ "$fail" -eq 0 ]]; then echo "=== ✅ boot-check PASSED for $MC"; else echo "=== ❌ boot-check FAILED for $MC (log: $LOG)"; fi
exit $fail
