#!/usr/bin/env bash
# Ship gate 14 (TODO.md 83): launch the REAL game client, create a NEW singleplayer world with mcMMO
# loaded, join it, and confirm mcMMO is running in that world.
#
# 🔴 WHY THIS EXISTS. v1.5.1 reached every Minecraft 26.3 player unable to create or join a world
# (GitHub #20). One bundled advancement failed 26.3's registry validation, and a failed registry load
# is a world that never loads. The suite was green; every structural gate was green; the gates that
# launch anything were recorded as "NOT run" and nothing stopped the push. AGENTS.md now makes this
# gate a hard precondition of any push that releases.
#
# ⚠️ A dedicated server (boot-check.sh, gate 3) is a PROXY for the game. It did reproduce #20, but it
# cannot see anything client-side -- a client mixin, a renderer, a screen, the create-world flow
# itself. This gate drives Fabric's client game test, which creates the world through the client the
# way a player does. Vanilla `--quickPlaySingleplayer` cannot do that: for a world that does not
# exist it shows an error screen (bytecode-read on 26.3), it never creates one.
#
# Usage:
#   scripts/client-world-check.sh               # the ACTIVE Stonecutter node, from the source tree
#   scripts/client-world-check.sh --node 26.2   # one named node (TODO.md 85.D)
#   scripts/client-world-check.sh --self-test   # prove the verdict logic, both polarities; launches nothing
#   scripts/client-world-check.sh --loader neoforge --loader-version 26.1.0.19-beta \
#       --probe <mcmmo-neoforge-probe.jar> <mcmmo-neoforge.jar>      # NeoForge (TODO.md 85.G M14), the BUILT jar
#   scripts/client-world-check.sh --loader quilt --loader-version 0.30.1 \
#       --probe <mcmmo-fabric-probe.jar> <mcmmo.jar> 26.1 [fabricapi]  # Quilt (TODO.md 85.F F.3b), the BUILT jar
#   scripts/client-world-check.sh --loader fabric --loader-version 0.19.3 \
#       --probe <mcmmo-fabric-probe.jar> <mcmmo.jar> 26.3 [fabricapi]  # a REAL Fabric install, the BUILT jar
#   scripts/client-world-check.sh --loader forge --loader-version 62.0.9 \
#       --probe <mcmmo-forge-probe.jar> <mcmmo-forge.jar> 26.1         # Forge (TODO.md 85.H H.3), the BUILT jar
#
# A game window OPENS. That is the point, not a side effect: this is the game, launched.
#
# ⚠️ SCOPE, stated rather than hidden: on Fabric it runs the node's own Minecraft only (the version the
# node is named after), from the source tree (`:<node>:runClientGameTest`), not the built jar and not every
# version in the node's `supported_minecraft_versions`. Gate 3 on the built jar covers the range.
# 🔴 The task is always node-QUALIFIED: a bare `runClientGameTest` launches EVERY node's client.
#
# NeoForge has no client game-test API, so `--loader neoforge` runs a REAL install instead (owner ruling,
# TODO.md 85.G M14): that build's own installer puts a client in run/real/neoforge/<mc>/<build>/client
# (lib/server-jars.sh, SHA-1 checked), scripts/mclaunch.py does the launcher's part, and the BUILT mcMMO jar
# plus the probe jar (`:neoforge:<node>:probeJar`, which carries common's ClientSmoke) go in mods/. Any NeoForge
# build installs this way, so it reaches the two 26.1 betas as it reaches the releases. Minecraft is derived
# from the build. Beyond Fabric's assertions the smoke leaves the world through the pause menu's own call and
# checks the disconnect forward ran and the profile reached the disk.
#
# Quilt, and Fabric WITH --loader-version, take the same route (TODO.md 85.F F.3b): that loader's installer
# (fabric_installer_version / quilt_installer_version, SHA-1 checked) puts a client for <mc> in
# run/real/<loader>/<mc>/<v>/client, and mods/ holds exactly the BUILT mcMMO jar, the Fabric API of the node that ships
# <mc>, and the Fabric probe (`:fabric:<node>:probeJar`, common's ClientSmoke + its recorder). The game's own
# "Loading Minecraft <mc> with <Fabric|Quilt> Loader <v>" line must name exactly that loader and version, or nothing
# was proven (exit 2). `--loader fabric` with no --loader-version is the dev-tree run above, unchanged.
#
# Forge takes the NeoForge route (TODO.md 85.H H.3): the installer of <mc>-<build> puts a client in
# run/real/forge/<mc>/<build>/client, and mods/ holds the BUILT jar and the Forge probe (`:forge:<node>:probeJar`,
# common's ClientSmoke + McMMOForgeClientSmoke). A Forge build implies no Minecraft version, so <mc> is required and
# must be declared by a node. Forge's own "Forge mod loading, version <build>, for MC <mc>" line must name exactly that
# build and Minecraft, or nothing was proven (exit 2).
#
# EXIT CODES -- the same contract as boot-check.sh; 1 and 2 are not interchangeable:
#   0  the client created and joined a new world, mcMMO's session was that world's server, the
#      joined player had an mcMMO profile, and the PASS marker was logged
#   1  FAIL -- the game launched and the check failed, crashed, or never logged its PASS marker
#   2  NOTHING PROVEN -- the game never launched (Gradle failed first: compile error, a download, no
#      display), or the node is not declared in settings.gradle. Never report this as a pass, and
#      never as a verdict on the mod.
set -uo pipefail

REPO="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
# mcmmo_node, require_node: the per-node lookup (MCMMO_NODE).
# shellcheck source=lib/node-props.sh
. "$REPO/scripts/lib/node-props.sh"
GAMETEST_SRC="$REPO/fabric/src/gametest/java/com/gmail/nossr50/gametest/WorldLoadClientGameTest.java"

# 🔑 Logged by WorldLoadClientGameTest ONLY after every check passed. Change both together.
PASS_MARKER='mcMMO client world check: PASSED'
# Fabric Loader's first line. Its presence is the difference between "the game ran and said no" (1)
# and "the game never ran" (2).
LAUNCH_MARKER='Loading Minecraft '

# The Gradle task for the node in effect, in the fabric branch (TODO.md 85.E). A function so --self-test
# asserts the qualification.
client_task() { echo ":fabric:$(mcmmo_node):runClientGameTest"; }
# Where Loom runs that task: the fabric node's build dir, which holds the screenshot.
client_run_dir() { echo "$REPO/fabric/versions/$(mcmmo_node)/build/run"; }

# --- an installed client: NeoForge (TODO.md 85.G M14), Fabric and Quilt (85.F F.3b) ------------------------------
# loader_client / loader_client_version / neoforge_minecraft: install a real client, SHA-1 checked.
INSTALLERS_DIR="${INSTALLERS_DIR:-$REPO/run/real/installers}"
# shellcheck source=lib/server-jars.sh
. "$REPO/scripts/lib/server-jars.sh"
# stage_fabric_api: the jar gate 3 stages, the same way (cache, maven, refuse).
# shellcheck source=lib/fabric-api.sh
. "$REPO/scripts/lib/fabric-api.sh"
# stage_fcap: Forge Config API Port beside mcMMO on Fabric, Quilt and Forge (TODO.md 85.R-am); MCMMO_NO_FCAP=1 = control.
# shellcheck source=lib/fcap.sh
. "$REPO/scripts/lib/fcap.sh"
# yaml_snapshot / yaml_unchanged: the game dir's mcMMO YAML is byte-identical after the run (TODO.md 85.R-am, M25).
# shellcheck source=lib/yaml-guard.sh
. "$REPO/scripts/lib/yaml-guard.sh"
# loader_ran: the loader the game itself reports, gate 3's parser.
# shellcheck source=lib/server-log.sh
. "$REPO/scripts/lib/server-log.sh"
CLIENT_SMOKE_SRC="$REPO/common/src/clientSmoke/java/com/gmail/nossr50/clientsmoke/ClientSmoke.java"
# 🔑 ClientSmoke.PROPERTY. Change both together (the self-test checks they agree).
CLIENT_SMOKE_PROPERTY='mcmmo.clientSmoke'
# FML's first line in a client's console. Its presence is the difference between 1 and 2, as LAUNCH_MARKER is.
NF_LAUNCH_MARKER='Starting FancyModLoader version'
# A hung client is killed after this long (../CTCL uses the same 15 minutes); only the process this script started.
CLIENT_TIMEOUT="${CLIENT_CHECK_TIMEOUT:-900}"
# Content-addressed and SHA-1 checked by mclaunch.py, so one store serves every version and run.
MCLAUNCH_ASSETS="${MCLAUNCH_ASSETS:-$HOME/.gradle/caches/mcmmo-mclaunch/assets}"

# 0 when the console shows the game started on the loader asked for: FML's line for NeoForge; for Fabric and Quilt
# the game's own "Loading Minecraft <mc> with <Fabric|Quilt> Loader <v>" naming exactly <mc> and <v>, and for Forge
# its "Forge mod loading, version <build>, for MC <mc>" naming exactly both, so a run that fell back to another
# loader or version proves nothing.
launched_as_asked() {  # loader, mc, build, console
    local loader="$1" mc="$2" build="$3" console="$4"
    [[ -f "$console" ]] || return 1
    case "$loader" in
        neoforge) grep -qF "$NF_LAUNCH_MARKER" "$console" ;;
        fabric) [[ "$(loader_ran "$console" Fabric)" == "$mc $build" ]] ;;
        quilt) [[ "$(loader_ran "$console" Quilt)" == "$mc $build" ]] ;;
        forge) [[ "$(forge_ran "$console")" == "$mc $build" ]] ;;
        *) return 1 ;;
    esac
}

# Echoes pass | fail | env for an installed-client run. A function so --self-test drives the REAL logic.
#   env  : no console, or not launched as asked (launched_as_asked) -- nothing was proven
#   pass : the client exited 0 AND the result file's FIRST line starts with `PASS:` (the caller removed any
#          earlier file before launching, so a file here is this run's)
#   fail : anything else -- a FAIL line, no result (a crash or a kill), a PASS with a non-zero exit
installed_client_verdict() {  # loader, mc, build, client_rc, console, result
    local loader="$1" mc="$2" build="$3" rc="$4" console="$5" result="$6"
    if ! launched_as_asked "$loader" "$mc" "$build" "$console"; then
        echo env; return 0
    fi
    if [[ "$rc" == "0" && -f "$result" ]] && head -1 "$result" | tr -d '\r' | grep -q '^PASS: '; then
        echo pass; return 0
    fi
    echo fail
}

# The client dir is where this script deletes (mods/*.jar, the stale result), so it must sit inside the real
# installs' root, or a temp dir (the self-test). 🔑 Each root ends in `/`, as boot-check's work_dir_ok.
client_dir_ok() {  # dir
    local d="$1" root
    if [[ -z "$d" || "$d" != /* || "$d" == *"/.."* ]]; then
        echo "❌ ENVIRONMENT: refusing client directory '$d': not an absolute path free of '..'." >&2
        return 2
    fi
    for root in "$REPO/run/real/neoforge/" "$REPO/run/real/fabric/" "$REPO/run/real/quilt/" "$REPO/run/real/forge/" "/tmp/" "${TMPDIR:+${TMPDIR%/}/}"; do
        [[ -n "$root" && "$d/" == "$root"?* ]] && return 0
    done
    echo "❌ ENVIRONMENT: refusing client directory '$d': this script deletes inside it, and it is not under $REPO/run/real/{neoforge,fabric,quilt,forge}/ or a temp dir." >&2
    return 2
}

# A path as the Windows Python and java see it under Git Bash; unchanged elsewhere.
native() {
    if command -v cygpath >/dev/null 2>&1; then cygpath -w "$1"; else echo "$1"; fi
}

# Kills ONE process: the client this script started (boot-check's reap explains the MSYS -> Windows PID step).
kill_ours() {  # pid
    local p="$1" w
    kill "$p" 2>/dev/null
    sleep 2
    if kill -0 "$p" 2>/dev/null && command -v taskkill >/dev/null 2>&1; then
        w="$(ps -W 2>/dev/null | awk -v p="$p" '$1==p {print $4}' | head -1)"
        [[ -n "$w" ]] && taskkill //PID "$w" //F >/dev/null 2>&1
    fi
}

# What server-jars.sh installs for a loader build: Forge's maven version names its Minecraft (<mc>-<build>, ../CTCL's
# coordinate); every other loader's build alone. A function so --self-test asserts it.
install_id() {  # loader, build, mc
    if [[ "$1" == forge ]]; then echo "$3-$2"; else echo "$2"; fi
}

# The whole installed-client run (NeoForge, Fabric, Quilt, Forge). Exit codes as the header says.
run_installed() {  # loader, build, mc, probe jar, mcmmo jar, fabric-api coordinate (fabric/quilt; '' otherwise)
    local loader="$1" build="$2" mc="$3" probe="$4" jar="$5" fapi="$6" name inst root game result console rc pid verdict waited py java cmd=()
    case "$loader" in neoforge) name=NeoForge ;; fabric) name="Fabric Loader" ;; quilt) name="Quilt Loader" ;; forge) name=Forge ;; esac
    inst="$(install_id "$loader" "$build" "$mc")"
    root="${CLIENT_CHECK_DIR:-$REPO/run/real/$loader/$mc/$build/client}"
    client_dir_ok "$root" || return 2
    game="$root/game"
    result="$game/mcmmo-client-smoke.txt"
    console="$game/client-console.log"

    # mods/ holds exactly the jars under test: a jar left from another run would be tested too.
    mkdir -p "$game/mods" || { echo "❌ ENVIRONMENT: cannot create $game/mods" >&2; return 2; }
    rm -f -- "$game"/mods/*.jar "$result"
    if compgen -G "$game/mods/*.jar" >/dev/null || [[ -e "$result" ]]; then
        echo "❌ ENVIRONMENT: could not clear $game/mods or $result (a client from an earlier run still open?)" >&2
        return 2
    fi
    cp -- "$jar" "$probe" "$game/mods/" || { echo "❌ ENVIRONMENT: could not stage the jars in $game/mods" >&2; return 2; }
    if [[ "$loader" == fabric || "$loader" == quilt ]]; then
        stage_fabric_api "$fapi" "$game/mods" "$mc" \
            "${CLIENT_CHECK_FAPI_CACHE:-$HOME/.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api}" || return 2
    fi
    # The pin is the fcap_version of the node that ships this Minecraft, as gate 3 stages it.
    if [[ "$loader" != neoforge ]]; then
        local fcap_node
        fcap_node="$(node_for_minecraft "$mc")" \
            || { echo "❌ ENVIRONMENT: no node declares Minecraft $mc, so no fcap_version applies" >&2; return 2; }
        stage_fcap "$loader" "$(MCMMO_NODE="$fcap_node" prop fcap_version)" "$game/mods" \
            "${CLIENT_CHECK_FCAP_CACHE:-$REPO/run/real/fcap}" || return 2
    fi
    echo "=== staged: $(cd "$game/mods" && ls | paste -sd' ')"
    [[ -n "${CLIENT_CHECK_STAGE_ONLY:-}" ]] && return 0

    loader_client "$loader" "$inst" "$root" "$mc" \
        || { echo "❌ ENVIRONMENT: could not install a $name $build client into $root. Nothing was proven." >&2; return 2; }
    py="$(command -v python || command -v python3)" || { echo "❌ ENVIRONMENT: no python for mclaunch.py" >&2; return 2; }
    java="$(command -v java)" || { echo "❌ ENVIRONMENT: no java on PATH" >&2; return 2; }
    "$py" "$(native "$REPO/scripts/mclaunch.py")" --root "$(native "$root")" \
        --version "$(loader_client_version "$loader" "$inst" "$mc")" --game-dir "$(native "$game")" \
        --assets "$(native "$MCLAUNCH_ASSETS")" --java "$(native "$java")" --username McMMOSmoke \
        --out "$(native "$game/command.json")" "--jvm-arg=-Xmx3G" \
        "--jvm-arg=-D$CLIENT_SMOKE_PROPERTY=$(native "$result")" \
        || { echo "❌ ENVIRONMENT: mclaunch.py could not prepare the client. Nothing was proven." >&2; return 2; }
    mapfile -d '' -t cmd < <("$py" -c 'import json, sys; sys.stdout.write("\0".join(json.load(open(sys.argv[1], encoding="utf-8"))["command"]))' "$(native "$game/command.json")")
    (( ${#cmd[@]} > 2 )) || { echo "❌ ENVIRONMENT: $game/command.json holds no command" >&2; return 2; }
    # The java mclaunch was given, as this shell spells it.
    cmd[0]="$java"

    yaml_snapshot "$game/config/mcmmo" "$root/yaml-before.sha256" || return 2
    echo "=== client-world-check (ship gate 14): $name $build, Minecraft $mc -- a game window will open"
    echo "=== console: $console"
    # Every argument is already a Windows path: MSYS must not rewrite any of them.
    ( cd "$game" && MSYS_NO_PATHCONV=1 MSYS2_ARG_CONV_EXCL='*' exec "${cmd[@]}" ) > "$console" 2>&1 &
    pid=$!
    waited=0
    while kill -0 "$pid" 2>/dev/null && (( waited < CLIENT_TIMEOUT )); do sleep 2; waited=$((waited + 2)); done
    if kill -0 "$pid" 2>/dev/null; then
        echo "❌ the client was still running after ${CLIENT_TIMEOUT}s; killing it (pid $pid, ours)" >&2
        kill_ours "$pid"
    fi
    wait "$pid"; rc=$?
    echo "=== client exit: $rc"

    verdict="$(installed_client_verdict "$loader" "$mc" "$build" "$rc" "$console" "$result")"
    grep -E "mcMMO client smoke|Loading Minecraft|Forge mod loading|Incompatible mod|requires version|Registry loading errors|Failed to load registries|Mixin apply failed|MixinTransformerError|Exception in thread" "$console" \
        | head -20 | sed 's/^/      | /'
    [[ -f "$result" ]] && echo "=== result: $(head -1 "$result" | tr -d '\r')"
    # The smoke writes settings.toml (rulings 18-19); the YAML it must never touch.
    if ! yaml_unchanged "$game/config/mcmmo" "$root/yaml-before.sha256"; then
        [[ "$verdict" == pass ]] && verdict=fail
    fi
    case "$verdict" in
        pass) echo "=== ✅ client-world-check PASSED on $name $build (Minecraft $mc)"; return 0 ;;
        env)
            echo "❌ NOTHING PROVEN: the game never launched on $name $build for Minecraft $mc (client exit $rc). This is not a verdict on the mod." >&2
            echo "   Read $console." >&2
            return 2 ;;
        *) echo "❌ FAIL: the client launched and the check failed (exit $rc). See $console and $result" >&2; return 1 ;;
    esac
}

# --- the verdict -----------------------------------------------------------------------------------
# Echoes pass | fail | env. A function so --self-test drives the REAL logic with synthetic logs.
#
# ⚠️⚠️ Gradle's exit code ALONE IS NOT A VERDICT, in either direction:
#   * exit 0 with no PASS marker is a run that tested NOTHING -- an entrypoint that was never found
#     runs zero client game tests and the game exits cleanly. That is FAIL, never pass.
#   * exit 0 with no LAUNCH marker means the game never started at all, so nothing was proven.
#   * a PASS marker with a non-zero exit (a crash after the checks) FAILS CLOSED.
client_verdict() {  # gradle_rc, log
    local rc="$1" log="$2"
    if [[ ! -f "$log" ]] || ! grep -qF "$LAUNCH_MARKER" "$log"; then
        echo env; return 0
    fi
    if [[ "$rc" == "0" ]] && grep -qF "$PASS_MARKER" "$log"; then
        echo pass; return 0
    fi
    echo fail
}

# --- self-test -------------------------------------------------------------------------------------
if [[ "${1:-}" == "--self-test" ]]; then
    tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
    pass=0; fail=0
    vchk() {  # name, gradle_rc, log-content, want
        local name="$1" rc="$2" want="$4" got
        printf '%s\n' "$3" > "$tmp/run.log"
        got="$(client_verdict "$rc" "$tmp/run.log")"
        if [[ "$got" == "$want" ]]; then
            echo "  PASS  $name (verdict '$got')"; pass=$((pass+1))
        else
            echo "  FAIL  $name: got '$got', want '$want'"; fail=$((fail+1))
        fi
    }
    launched='[12:00:00] [main/INFO]: Loading Minecraft 26.3 with Fabric Loader 0.19.5'
    echo "client-world-check self-test"
    vchk "launched + exit 0 + PASS marker          -> pass" 0 \
        "$(printf '%s\n%s' "$launched" "[12:01:00] [Client/INFO]: $PASS_MARKER")" pass
    # The two that make this a gate rather than a relay of Gradle's exit code.
    vchk "launched + exit 0 + NO marker (0 tests)  -> fail" 0 "$launched" fail
    vchk "launched + exit 1 + PASS marker (crash)  -> fail" 1 \
        "$(printf '%s\n%s' "$launched" "[12:01:00] [Client/INFO]: $PASS_MARKER")" fail
    vchk "launched + exit 1 + GitHub #20's error   -> fail" 1 \
        "$(printf '%s\n%s' "$launched" \
            'Caused by: java.lang.IllegalStateException: Visible advancement roots must have background')" fail
    vchk "never launched + exit 1 (compile error)  -> env" 1 \
        'error: cannot find symbol' env
    vchk "never launched + exit 0                  -> env" 0 \
        'BUILD SUCCESSFUL in 3s' env

    # The marker is a CONTRACT between two files. If the Java side changes its string, every real
    # run would report FAIL for a check that passed -- or, worse, a looser grep would pass anything.
    if grep -qF "\"$PASS_MARKER\"" "$GAMETEST_SRC" 2>/dev/null; then
        echo "  PASS  the game test declares exactly this PASS marker"; pass=$((pass+1))
    else
        echo "  FAIL  $GAMETEST_SRC does not declare the PASS marker \"$PASS_MARKER\""; fail=$((fail+1))
    fi

    # 🔴 The task must be branch- and node-qualified: a bare runClientGameTest launches every node's
    # client, and common has no client to launch.
    if [[ "$(client_task)" == ":fabric:$(mcmmo_node):runClientGameTest" && -n "$(mcmmo_node)" ]]; then
        echo "  PASS  the task is branch- and node-qualified ($(client_task))"; pass=$((pass+1))
    else
        echo "  FAIL  the task is '$(client_task)', not :fabric:<node>:runClientGameTest"; fail=$((fail+1))
    fi
    if [[ "$(client_run_dir)" == "$REPO/fabric/versions/$(mcmmo_node)/build/run" && -d "$REPO/fabric/versions" ]]; then
        echo "  PASS  the screenshot is looked for under the fabric node's build dir"; pass=$((pass+1))
    else
        echo "  FAIL  the screenshot root '$(client_run_dir)' is not an existing fabric/versions/<node> build dir"; fail=$((fail+1))
    fi
    if ( MCMMO_NODE=1.0.0-not-a-node; require_node ) 2>/dev/null; then
        echo "  FAIL  an undeclared node was accepted"; fail=$((fail+1))
    else
        echo "  PASS  a node settings.gradle does not declare is refused"; pass=$((pass+1))
    fi

    # --- NeoForge (TODO.md 85.G M14) ---
    ivchk() {  # name, loader, mc, build, client_rc, console-content ('' = no file), result-content ('' = no file), want
        local name="$1" loader="$2" mc="$3" build="$4" rc="$5" want="$8" got
        rm -f "$tmp/console.log" "$tmp/result.txt"
        [[ -n "$6" ]] && printf '%s\n' "$6" > "$tmp/console.log"
        [[ -n "$7" ]] && printf '%s\n' "$7" > "$tmp/result.txt"
        got="$(installed_client_verdict "$loader" "$mc" "$build" "$rc" "$tmp/console.log" "$tmp/result.txt")"
        if [[ "$got" == "$want" ]]; then
            echo "  PASS  $name (verdict '$got')"; pass=$((pass+1))
        else
            echo "  FAIL  $name: got '$got', want '$want'"; fail=$((fail+1))
        fi
    }
    nvchk() { ivchk "$1" neoforge 26.3 26.3.0.99 "${@:2}"; }
    fml='[04:17:57] [main/INFO] [ne.ne.fm.lo.FMLLoader/]: Starting FancyModLoader version 11.0.5 (CLIENT in PROD)'
    nvchk "neoforge: launched + exit 0 + PASS result        -> pass" 0 "$fml" "PASS: a new world was created" pass
    nvchk "neoforge: a CRLF PASS result                     -> pass" 0 "$fml" "$(printf 'PASS: x\r')" pass
    nvchk "neoforge: launched + exit 0 + NO result (crash)  -> fail" 0 "$fml" "" fail
    nvchk "neoforge: launched + exit 0 + FAIL result        -> fail" 0 "$fml" "FAIL: TITLE: no save" fail
    nvchk "neoforge: launched + exit 1 + PASS result        -> fail" 1 "$fml" "PASS: x" fail
    nvchk "neoforge: PASS on a later line only              -> fail" 0 "$fml" "$(printf 'FAIL: x\nPASS: y')" fail
    nvchk "neoforge: a bare 'PASS' (no colon)               -> fail" 0 "$fml" "PASS" fail
    nvchk "neoforge: console without FML's line + exit 1    -> env" 1 "Error: could not find main class" "" env
    nvchk "neoforge: no console at all                      -> env" 0 "" "PASS: x" env

    # --- Fabric and Quilt installs (TODO.md 85.F F.3b): the loader line must name exactly the loader asked for ---
    fab='[12:00:00] [main/INFO] (FabricLoader/GameProvider) Loading Minecraft 26.3 with Fabric Loader 0.19.3'
    qlt='[12:00:00] [main/INFO]: Loading Minecraft 26.1 with Quilt Loader 0.30.1'
    ivchk "fabric: its line + exit 0 + PASS result          -> pass" fabric 26.3 0.19.3 0 "$fab" "PASS: x" pass
    ivchk "quilt: its line (CRLF) + exit 0 + PASS result    -> pass" quilt 26.1 0.30.1 0 "$(printf '%s\r' "$qlt")" "PASS: x" pass
    ivchk "quilt: its line + exit 0 + NO result (crash)     -> fail" quilt 26.1 0.30.1 0 "$qlt" "" fail
    ivchk "fabric: ANOTHER loader version ran (0.19.5)      -> env" fabric 26.3 0.19.5 0 "$fab" "PASS: x" env
    ivchk "fabric: another Minecraft ran (26.2 asked)       -> env" fabric 26.2 0.19.3 0 "$fab" "PASS: x" env
    ivchk "quilt: a FABRIC line only (fell back)            -> env" quilt 26.3 0.19.3 0 "$fab" "PASS: x" env
    ivchk "fabric: no console at all                        -> env" fabric 26.3 0.19.3 0 "" "PASS: x" env

    # --- Forge (TODO.md 85.H H.3): Forge's own line must name exactly the build AND the Minecraft asked for ---
    fvchk() { ivchk "$1" forge 26.3 66.1.0 "${@:2}"; }
    fml_forge='[31Oct2026 12:00:00.000] [modloading-worker-0/INFO] [net.minecraftforge.common.ForgeMod/FORGEMOD]: Forge mod loading, version 66.1.0, for MC 26.3 with MCP 20260918.230105'
    fvchk "forge: its line + exit 0 + PASS result          -> pass" 0 "$fml_forge" "PASS: x" pass
    fvchk "forge: its line (CRLF) + exit 0 + PASS result   -> pass" 0 "$(printf '%s\r' "$fml_forge")" "PASS: x" pass
    fvchk "forge: its line + exit 0 + NO result (crash)    -> fail" 0 "$fml_forge" "" fail
    fvchk "forge: its line + exit 0 + FAIL result          -> fail" 0 "$fml_forge" "FAIL: SESSION: no root" fail
    ivchk "forge: ANOTHER build ran (66.1.2 asked)         -> env" forge 26.3 66.1.2 0 "$fml_forge" "PASS: x" env
    ivchk "forge: another Minecraft ran (26.2 asked)       -> env" forge 26.2 66.1.0 0 "$fml_forge" "PASS: x" env
    fvchk "forge: NeoForge's FML line only                 -> env" 0 "$fml" "PASS: x" env
    fvchk "forge: no console at all                        -> env" 0 "" "PASS: x" env

    # The property and the PASS prefix are a CONTRACT with ClientSmoke.java.
    if grep -qF "PROPERTY = \"$CLIENT_SMOKE_PROPERTY\"" "$CLIENT_SMOKE_SRC" 2>/dev/null \
            && grep -qF '"PASS: ' "$CLIENT_SMOKE_SRC"; then
        echo "  PASS  ClientSmoke declares this property and writes 'PASS: '"; pass=$((pass+1))
    else
        echo "  FAIL  $CLIENT_SMOKE_SRC does not declare PROPERTY = \"$CLIENT_SMOKE_PROPERTY\" or write 'PASS: '"; fail=$((fail+1))
    fi

    # The argument refusals: exit 2, and nothing launched or installed (each refuses before any of that).
    : > "$tmp/fake-mcmmo.jar"; : > "$tmp/fake-probe.jar"
    argchk() {  # name, want rc, args...
        local name="$1" want="$2" rc; shift 2
        CLIENT_CHECK_DIR="$tmp/never" bash "${BASH_SOURCE[0]}" "$@" >"$tmp/out.txt" 2>&1; rc=$?
        if [[ "$rc" == "$want" && ! -e "$tmp/never" ]]; then
            echo "  PASS  $name"; pass=$((pass+1))
        else
            echo "  FAIL  $name: exit $rc (want $want), dir created: $([[ -e "$tmp/never" ]] && echo yes || echo no)"
            sed 's/^/        | /' "$tmp/out.txt"; fail=$((fail+1))
        fi
    }
    argchk "neoforge with no --loader-version -> exit 2"  2 --loader neoforge --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar"
    argchk "a garbage NeoForge build -> exit 2"           2 --loader neoforge --loader-version 26.3 --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar"
    argchk "neoforge with no --probe -> exit 2"           2 --loader neoforge --loader-version 26.3.0.99 "$tmp/fake-mcmmo.jar"
    argchk "a missing probe jar -> exit 2"                2 --loader neoforge --loader-version 26.3.0.99 --probe "$tmp/nope.jar" "$tmp/fake-mcmmo.jar"
    argchk "a missing mcMMO jar -> exit 2"                2 --loader neoforge --loader-version 26.3.0.99 --probe "$tmp/fake-probe.jar" "$tmp/nope.jar"
    argchk "two jars -> exit 2"                           2 --loader neoforge --loader-version 26.3.0.99 --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" "$tmp/fake-mcmmo.jar"
    argchk "--probe on fabric -> exit 2"                  2 --probe "$tmp/fake-probe.jar"
    argchk "a jar on fabric -> exit 2"                    2 "$tmp/fake-mcmmo.jar"
    argchk "an unknown loader -> exit 2"                  2 --loader forgee --loader-version 66.1.0 --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" 26.3
    argchk "a flag with no value -> exit 2, no hang"      2 --loader
    argchk "quilt with no --loader-version -> exit 2"     2 --loader quilt --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" 26.3
    argchk "a garbage Quilt version -> exit 2"            2 --loader quilt --loader-version 26.3 --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" 26.3
    argchk "quilt with no Minecraft version -> exit 2"    2 --loader quilt --loader-version 0.30.1 --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar"
    argchk "quilt on an undeclared Minecraft -> exit 2"   2 --loader quilt --loader-version 0.30.1 --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" 25.9
    argchk "a Fabric install with no --probe -> exit 2"   2 --loader fabric --loader-version 0.19.3 "$tmp/fake-mcmmo.jar" 26.3
    argchk "a Fabric install, 4 positionals -> exit 2"    2 --loader fabric --loader-version 0.19.3 --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" 26.3 x y
    argchk "forge with no --loader-version -> exit 2"     2 --loader forge --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" 26.3
    argchk "a Forge maven version as the build -> exit 2" 2 --loader forge --loader-version 26.3-66.1.0 --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" 26.3
    argchk "forge with no --probe -> exit 2"              2 --loader forge --loader-version 66.1.0 "$tmp/fake-mcmmo.jar" 26.3
    argchk "forge with no Minecraft version -> exit 2"    2 --loader forge --loader-version 66.1.0 --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar"
    argchk "forge on a Minecraft no node ships -> exit 2" 2 --loader forge --loader-version 66.1.0 --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" 26.4
    argchk "forge with a 3rd positional -> exit 2"        2 --loader forge --loader-version 66.1.0 --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" 26.3 x

    # The converse: valid arguments stage EXACTLY the two jars, and a stale jar and a stale result go.
    nfdir="$tmp/nfclient"
    mkdir -p "$nfdir/game/mods"; : > "$nfdir/game/mods/stale.jar"; echo "PASS: old run" > "$nfdir/game/mcmmo-client-smoke.txt"
    CLIENT_CHECK_STAGE_ONLY=1 CLIENT_CHECK_DIR="$nfdir" bash "${BASH_SOURCE[0]}" --loader neoforge \
        --loader-version 26.1.0.19-beta --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" >"$tmp/out.txt" 2>&1
    rc=$?
    staged="$(cd "$nfdir/game/mods" && ls | tr '\n' ' ')"
    if [[ "$rc" == 0 && "$staged" == "fake-mcmmo.jar fake-probe.jar " && ! -e "$nfdir/game/mcmmo-client-smoke.txt" ]]; then
        echo "  PASS  valid NeoForge arguments stage the two jars only and drop the stale result (exit 0)"; pass=$((pass+1))
    else
        echo "  FAIL  staging: exit $rc, mods/ = '$staged', stale result $([[ -e "$nfdir/game/mcmmo-client-smoke.txt" ]] && echo KEPT || echo gone)"
        sed 's/^/        | /' "$tmp/out.txt"; fail=$((fail+1))
    fi

    # The converse on Quilt: mods/ = EXACTLY mcMMO + fabric-api + probe, the stale jar and result gone. fabric-api comes
    # from a fake Gradle cache through stage_fabric_api, the path a real run takes first.
    qdir="$tmp/qclient"
    mkdir -p "$qdir/game/mods" "$tmp/fapicache/9.9.9+test/abc"; : > "$tmp/fapicache/9.9.9+test/abc/fabric-api-9.9.9+test.jar"
    : > "$qdir/game/mods/stale.jar"; echo "PASS: old run" > "$qdir/game/mcmmo-client-smoke.txt"
    CLIENT_CHECK_STAGE_ONLY=1 CLIENT_CHECK_DIR="$qdir" CLIENT_CHECK_FAPI_CACHE="$tmp/fapicache" bash "${BASH_SOURCE[0]}" \
        --loader quilt --loader-version 0.30.1 --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" 26.3 9.9.9+test >"$tmp/out.txt" 2>&1
    rc=$?
    staged="$(cd "$qdir/game/mods" && ls | tr '\n' ' ')"
    if [[ "$rc" == 0 && "$staged" == "ForgeConfigAPIPort-v26.3.1-mc26.3.x-Fabric.jar fabric-api-9.9.9+test.jar fake-mcmmo.jar fake-probe.jar " \
            && ! -e "$qdir/game/mcmmo-client-smoke.txt" ]]; then
        echo "  PASS  valid Quilt arguments stage mcMMO + fabric-api + node 26.3's Fabric FCAP + probe only and drop the stale result (exit 0)"; pass=$((pass+1))
    else
        echo "  FAIL  Quilt staging: exit $rc, mods/ = '$staged', stale result $([[ -e "$qdir/game/mcmmo-client-smoke.txt" ]] && echo KEPT || echo gone)"
        sed 's/^/        | /' "$tmp/out.txt"; fail=$((fail+1))
    fi

    # The converse on Forge: mods/ = EXACTLY mcMMO + probe (no fabric-api), the stale jar and result gone.
    fdir="$tmp/fclient"
    mkdir -p "$fdir/game/mods"; : > "$fdir/game/mods/stale.jar"; echo "PASS: old run" > "$fdir/game/mcmmo-client-smoke.txt"
    CLIENT_CHECK_STAGE_ONLY=1 CLIENT_CHECK_DIR="$fdir" bash "${BASH_SOURCE[0]}" --loader forge --loader-version 62.0.9 \
        --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" 26.1 >"$tmp/out.txt" 2>&1
    rc=$?
    staged="$(cd "$fdir/game/mods" && ls | tr '\n' ' ')"
    if [[ "$rc" == 0 && "$staged" == "ForgeConfigAPIPort-v26.1.5-mc26.1.x-Forge.jar fake-mcmmo.jar fake-probe.jar " \
            && ! -e "$fdir/game/mcmmo-client-smoke.txt" ]]; then
        echo "  PASS  valid Forge arguments stage mcMMO + node 26.1.2's Forge FCAP + probe only and drop the stale result (exit 0)"; pass=$((pass+1))
    else
        echo "  FAIL  Forge staging: exit $rc, mods/ = '$staged', stale result $([[ -e "$fdir/game/mcmmo-client-smoke.txt" ]] && echo KEPT || echo gone)"
        sed 's/^/        | /' "$tmp/out.txt"; fail=$((fail+1))
    fi

    # The client dir guard, both ways. The sibling case is why each root ends in `/`.
    if ! client_dir_ok "$REPO/run/real/neoforge-other/x" 2>/dev/null && ! client_dir_ok "$REPO/build" 2>/dev/null \
            && ! client_dir_ok "$REPO/run/real/neoforge/../x" 2>/dev/null && ! client_dir_ok "relative/x" 2>/dev/null \
            && client_dir_ok "$REPO/run/real/neoforge/26.1/26.1.0.19-beta/client" 2>/dev/null; then
        echo "  PASS  the client dir guard refuses a sibling, the repo's build, '..' and a relative path, and takes run/real/neoforge/"; pass=$((pass+1))
    else
        echo "  FAIL  the client dir guard"; fail=$((fail+1))
    fi
    if client_dir_ok "$REPO/run/real/fabric/26.3/0.19.3/client" 2>/dev/null && client_dir_ok "$REPO/run/real/quilt/26.1/0.30.1/client" 2>/dev/null \
            && ! client_dir_ok "$REPO/run/real/fabricx/26.3/client" 2>/dev/null && ! client_dir_ok "$REPO/run/real/quilt" 2>/dev/null; then
        echo "  PASS  the client dir guard takes run/real/fabric/ and run/real/quilt/, and refuses a sibling and the root itself"; pass=$((pass+1))
    else
        echo "  FAIL  the client dir guard on the fabric / quilt roots"; fail=$((fail+1))
    fi
    if client_dir_ok "$REPO/run/real/forge/26.1/62.0.9/client" 2>/dev/null \
            && ! client_dir_ok "$REPO/run/real/forgex/26.1/client" 2>/dev/null && ! client_dir_ok "$REPO/run/real/forge" 2>/dev/null; then
        echo "  PASS  the client dir guard takes run/real/forge/, and refuses a sibling and the root itself"; pass=$((pass+1))
    else
        echo "  FAIL  the client dir guard on the forge root"; fail=$((fail+1))
    fi
    # A guard refusal must create and write NOTHING.
    if CLIENT_CHECK_STAGE_ONLY=1 CLIENT_CHECK_DIR="$REPO/build/client-world-check-guard-$$" bash "${BASH_SOURCE[0]}" \
            --loader neoforge --loader-version 26.3.0.99 --probe "$tmp/fake-probe.jar" "$tmp/fake-mcmmo.jar" >/dev/null 2>&1; then
        echo "  FAIL  a client dir under build/ was accepted"; fail=$((fail+1))
    elif [[ -e "$REPO/build/client-world-check-guard-$$" ]]; then
        echo "  FAIL  the refused client dir was created anyway"; fail=$((fail+1))
    else
        echo "  PASS  a refused client dir is neither created nor written (exit non-zero)"; pass=$((pass+1))
    fi

    if [[ "$(loader_client_version neoforge 26.3.0.99)" == "neoforge-26.3.0.99" ]] \
            && [[ "$(neoforge_minecraft 26.1.0.19-beta)" == "26.1" && "$(neoforge_minecraft 26.1.2.124)" == "26.1.2" ]]; then
        echo "  PASS  loader_client_version + neoforge_minecraft name the installed id and the Minecraft line"; pass=$((pass+1))
    else
        echo "  FAIL  loader_client_version / neoforge_minecraft"; fail=$((fail+1))
    fi
    if [[ "$(FABRIC_INSTALLER_VERSION=1.1.2 loader_client_version fabric 0.19.3 26.3)" == "fabric-loader-0.19.3-26.3" ]] \
            && [[ "$(QUILT_INSTALLER_VERSION=0.15.1 loader_client_version quilt 0.30.1 26.1)" == "quilt-loader-0.30.1-26.1" ]] \
            && ! (FABRIC_INSTALLER_VERSION=1.1.2 loader_client_version fabric 0.19.3) >/dev/null 2>&1 \
            && ! (FABRIC_INSTALLER_VERSION='' loader_client_version fabric 0.19.3 26.3) >/dev/null 2>&1; then
        echo "  PASS  loader_client_version names the Fabric and Quilt ids; no MC or no installer version is refused"; pass=$((pass+1))
    else
        echo "  FAIL  loader_client_version fabric / quilt"; fail=$((fail+1))
    fi
    # Forge installs by <mc>-<build> and launches <mc>-forge-<build>; a bare build names no Minecraft and is refused.
    if [[ "$(install_id forge 62.0.9 26.1)" == "26.1-62.0.9" && "$(install_id neoforge 26.3.0.99 26.3)" == "26.3.0.99" \
            && "$(install_id quilt 0.30.1 26.1)" == "0.30.1" ]] \
            && [[ "$(loader_client_version forge 26.1-62.0.9)" == "26.1-forge-62.0.9" \
                && "$(loader_client_version forge 26.1.2-64.1.5)" == "26.1.2-forge-64.1.5" ]] \
            && ! loader_client_version forge 66.1.0 >/dev/null 2>&1 && ! loader_client forge 66.1.0 "$tmp/fc" 2>/dev/null \
            && [[ ! -e "$tmp/fc" ]]; then
        echo "  PASS  install_id + loader_client_version name Forge's <mc>-<build> and <mc>-forge-<build>; a bare build is refused"; pass=$((pass+1))
    else
        echo "  FAIL  install_id / loader_client_version forge"; fail=$((fail+1))
    fi

    # mclaunch.py's own tests (rules, inheritance, SHA-1-checked downloads): it is half of this gate.
    if (cd "$REPO/scripts" && python -m unittest discover -s . -p "test_mclaunch.py") >"$tmp/out.txt" 2>&1 \
            && grep -qE '^Ran [1-9][0-9]* tests' "$tmp/out.txt"; then
        echo "  PASS  scripts/test_mclaunch.py ($(grep -oE '^Ran [0-9]+ tests' "$tmp/out.txt"))"; pass=$((pass+1))
    else
        echo "  FAIL  scripts/test_mclaunch.py"; sed 's/^/        | /' "$tmp/out.txt"; fail=$((fail+1))
    fi

    echo
    echo "  $pass passed, $fail failed"
    # A self-test that ran nothing proves nothing: 68 checks are declared above (10 Fabric dev, 25 NeoForge, 16 for
    # the Fabric and Quilt installs: 7 verdicts, 6 refusals, staging, the dir guard, the client ids; 17 for Forge: 8
    # verdicts, 6 refusals, staging, the dir guard, the ids).
    [[ "$fail" -eq 0 && "$pass" -eq 68 ]]; exit $?
fi

# --- arguments ---------------------------------------------------------------------------------
# Fabric (the default) takes --node only, as before. NeoForge takes its build, the probe jar and the built jar.
# Quilt, and Fabric with --loader-version, take the loader, the Fabric probe jar, the built jar, the Minecraft version
# and optionally a fabric-api coordinate. Forge takes its build, the probe jar, the built jar and the Minecraft version.
LOADER_KIND=fabric
LOADER_BUILD=""
PROBE_JAR=""
positional=()
while (( $# > 0 )); do
    case "$1" in
        --node | --loader | --loader-version | --probe)
            # `shift 2` with one argument left shifts NOTHING, and this loop would never end.
            (( $# >= 2 )) || { echo "error: $1 needs a value" >&2; exit 2; }
            case "$1" in
                --node) export MCMMO_NODE="$2" ;;
                --loader) LOADER_KIND="$2" ;;
                --loader-version) LOADER_BUILD="$2" ;;
                --probe) PROBE_JAR="$2" ;;
            esac
            shift 2 ;;
        --*) echo "error: unknown option $1" >&2; exit 2 ;;
        *) positional+=("$1"); shift ;;
    esac
done

abs() { echo "$(cd "$(dirname "$1")" && pwd)/$(basename "$1")"; }
# --loader fabric WITH --loader-version is a real Fabric install, the same route as Quilt.
[[ "$LOADER_KIND" == fabric && -n "$LOADER_BUILD" ]] && LOADER_KIND=fabric-installed
case "$LOADER_KIND" in
    fabric)
        if [[ -n "$PROBE_JAR" || ${#positional[@]} -gt 0 ]]; then
            echo "usage: scripts/client-world-check.sh [--self-test | --node <v>]  (the dev-tree Fabric run: no jar, no --probe;" >&2
            echo "       a real Fabric install takes --loader fabric --loader-version <v> --probe <probe jar> <jar> <mc>)" >&2
            exit 2
        fi ;;
    neoforge)
        [[ -n "$(neoforge_minecraft "$LOADER_BUILD")" ]] \
            || { echo "error: --loader neoforge needs --loader-version <build> (e.g. 26.3.0.99), got '$LOADER_BUILD'" >&2; exit 2; }
        [[ -n "$PROBE_JAR" && -f "$PROBE_JAR" ]] \
            || { echo "error: --loader neoforge needs --probe <the node's mcmmo-neoforge-probe jar>, got '$PROBE_JAR'" >&2; exit 2; }
        [[ ${#positional[@]} -eq 1 && -f "${positional[0]}" ]] \
            || { echo "error: --loader neoforge takes exactly one jar, the built mcmmo-neoforge jar" >&2; exit 2; }
        run_installed neoforge "$LOADER_BUILD" "$(neoforge_minecraft "$LOADER_BUILD")" "$(abs "$PROBE_JAR")" \
            "$(abs "${positional[0]}")" ""
        exit $? ;;
    quilt | fabric-installed)
        kind="${LOADER_KIND%-installed}"
        [[ "$LOADER_BUILD" =~ ^[0-9]+\.[0-9]+\.[0-9]+(-beta\.[0-9]+)?$ ]] \
            || { echo "error: --loader $kind needs --loader-version <loader> (e.g. 0.30.1), got '$LOADER_BUILD'" >&2; exit 2; }
        [[ -n "$PROBE_JAR" && -f "$PROBE_JAR" ]] \
            || { echo "error: --loader $kind needs --probe <the node's mcmmo-fabric-probe jar>, got '$PROBE_JAR'" >&2; exit 2; }
        (( ${#positional[@]} >= 2 && ${#positional[@]} <= 3 )) && [[ -f "${positional[0]}" ]] \
            || { echo "error: --loader $kind takes <the built mcmmo jar> <mcversion> [fabricapi]; a loader version implies no Minecraft" >&2; exit 2; }
        mc="${positional[1]}"
        # The node that SHIPS this Minecraft, so its fabric-api is the default; never the active node's (as gate 3).
        mc_node="$(node_for_minecraft "$mc")" \
            || { echo "error: no node declares Minecraft $mc in supported_minecraft_versions (nodes: $(declared_nodes | paste -sd' '))" >&2; exit 2; }
        fapi="${positional[2]:-$(MCMMO_NODE="$mc_node" prop fabric_version)}"
        FABRIC_INSTALLER_VERSION="$(prop fabric_installer_version)"
        QUILT_INSTALLER_VERSION="$(prop quilt_installer_version)"
        echo "=== $kind $LOADER_BUILD, Minecraft $mc (node $mc_node), fabric-api $fapi, installer $([[ $kind == fabric ]] && echo "$FABRIC_INSTALLER_VERSION" || echo "$QUILT_INSTALLER_VERSION")"
        run_installed "$kind" "$LOADER_BUILD" "$mc" "$(abs "$PROBE_JAR")" "$(abs "${positional[0]}")" "$fapi"
        exit $? ;;
    forge)
        # A bare build, as boot-check's forge row: the Minecraft version is the second positional.
        [[ "$LOADER_BUILD" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]             || { echo "error: --loader forge needs --loader-version <Forge build> (e.g. 66.1.0), got '$LOADER_BUILD'" >&2; exit 2; }
        [[ -n "$PROBE_JAR" && -f "$PROBE_JAR" ]]             || { echo "error: --loader forge needs --probe <the node's mcmmo-forge-probe jar>, got '$PROBE_JAR'" >&2; exit 2; }
        [[ ${#positional[@]} -eq 2 && -f "${positional[0]}" ]]             || { echo "error: --loader forge takes <the built mcmmo-forge jar> <mcversion>; a Forge build implies no Minecraft" >&2; exit 2; }
        mc="${positional[1]}"
        mc_node="$(node_for_minecraft "$mc")"             || { echo "error: no node declares Minecraft $mc in supported_minecraft_versions (nodes: $(declared_nodes | paste -sd' '))" >&2; exit 2; }
        echo "=== forge $LOADER_BUILD, Minecraft $mc (node $mc_node)"
        run_installed forge "$LOADER_BUILD" "$mc" "$(abs "$PROBE_JAR")" "$(abs "${positional[0]}")" ""
        exit $? ;;
    *) echo "error: --loader is fabric, quilt, neoforge or forge, got '$LOADER_KIND'" >&2; exit 2 ;;
esac
require_node || exit 2
[[ -f "$GAMETEST_SRC" ]] || { echo "❌ ENVIRONMENT: $GAMETEST_SRC is missing -- this branch has no gate 14 game test" >&2; exit 2; }

MC="$(mcmmo_node)"
TASK="$(client_task)"
OUT="$REPO/build/client-world-check/$MC"
LOG="$OUT/run.log"
mkdir -p "$OUT" || { echo "❌ ENVIRONMENT: cannot create $OUT" >&2; exit 2; }

echo "=== client-world-check (ship gate 14): Minecraft $MC ($TASK) -- a game window will open"
echo "=== log: $LOG"
# ⚠️ Gradle's own exit code, captured directly -- `./gradlew ... | tee` would hand back tee's.
( cd "$REPO" && timeout 1500 ./gradlew --no-daemon --stacktrace "$TASK" ) > "$LOG" 2>&1
rc=$?
echo "=== gradle exit: $rc"

verdict="$(client_verdict "$rc" "$LOG")"
# Whatever the verdict, show the lines a person would look for first.
grep -E "mcMMO client world check|Registry loading errors|Failed to load registries|Visible advancement|Only advancement roots|Failed to load datapacks|FAILURE: Build failed" "$LOG" \
    | head -20 | sed 's/^/      | /'

case "$verdict" in
    pass)
        echo "=== ✅ client-world-check PASSED for $MC: a new world was created and joined with mcMMO running"
        shot="$(find "$(client_run_dir)" -name 'mcmmo-gate14-new-world*.png' 2>/dev/null | head -1)"
        [[ -n "$shot" ]] && echo "=== screenshot: $shot"
        exit 0 ;;
    env)
        echo "❌ NOTHING PROVEN: the game never launched (gradle exit $rc). This is not a verdict on the mod." >&2
        echo "   Read $LOG -- a compile error, a failed download or no display are the usual causes." >&2
        exit 2 ;;
    *)
        if [[ "$rc" == "0" ]]; then
            echo "❌ FAIL: the game launched and exited cleanly but never logged \"$PASS_MARKER\"." >&2
            echo "   A run that tested nothing is not a pass. Is the fabric-client-gametest entrypoint found?" >&2
        else
            echo "❌ FAIL: the game launched and the world check failed (gradle exit $rc). See $LOG" >&2
        fi
        exit 1 ;;
esac
