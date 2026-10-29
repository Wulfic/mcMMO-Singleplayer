#!/usr/bin/env bash
# Dev-server smoke (TODO.md 85.B): boot the DEV server from the SOURCE TREE (`runServer`), type
# console commands into it, stop it cleanly, and grade the log. Rung 3 of the dev-server ladder.
#
# Usage:
#   scripts/dev-server-smoke.sh                                   # boot + canary + stop
#   scripts/dev-server-smoke.sh scripts/checks/boot.txt           # ... plus a commands file
#   scripts/dev-server-smoke.sh --loader fabric scripts/checks/boot.txt
#   scripts/dev-server-smoke.sh --loader quilt scripts/checks/boot.txt    # the Fabric jar's source on Quilt Loader
#   scripts/dev-server-smoke.sh --node 26.2 scripts/checks/boot.txt   # one Stonecutter node
#   scripts/dev-server-smoke.sh --self-test                       # the verdict, synthetic logs
#
# Exit codes -- read them, never the last sentence printed:
#   0  PROVEN    Done ( reached, mcMMO's init line, the console canary echoed, every @expect
#                matched, ZERO ERROR/FATAL lines (bar @allow-error), Gradle exited BUILD SUCCESSFUL
#   1  THE MOD   the server launched and one of the above did not hold
#   2  NOTHING   port busy, Gradle died before the server launched, a loader with no project on
#                this branch, a node settings.gradle does not declare, a missing commands file.
#                Never a pass, never a verdict on the mod.
#
# --node picks the Stonecutter node (TODO.md 85.D); without it, the ACTIVE node (stonecutter.gradle).
# 🔴 The task is always node-QUALIFIED: a bare `runServer` starts EVERY node's server on one port.
#
# Commands file, one line each:
#   <command>          typed into the server console, after `Done (`, one per second
#   @expect <regex>    the server log must contain a line matching it (grep -E)
#   @allow-error <re>  an ERROR/FATAL line matching it is known and named, not a failure
#   @sh <shell>        run with bash from the repo root between console commands (output: stderr)
#   # comment, blank   ignored.  CRLF files are fine: every line is CR-stripped.
#
# HOW THIS DIFFERS FROM boot-check.sh AND gameplay-smoke.sh: those two run the BUILT JAR on a freshly
# downloaded loader server (rung 6). This runs the source tree through Loom (rung 3), on the dev
# server's own port and run dir (build.gradle, `dev_server_port`). It can never prove the artifact.
#
# PROCESS MECHANICS are boot-check.sh's, for the reasons written there, each measured on Windows:
#   - NEVER a mkfifo: a native JVM cannot read an MSYS FIFO, the console dies with "The handle is
#     invalid", and the boot still reaches Done ( with zero errors. `tail -f` on a regular file works.
#   - NEVER `wait`: `$!` is the pipeline, which cannot end while `tail -f` lives. Progress is read
#     ONLY from the log and from Gradle's own output file.
#   - Kill ONLY our own tail, by the PID it recorded. NEVER kill java: the owner's game and other
#     repos' servers are java too. The server is stopped with `stop` on its console.
set -uo pipefail

# The carriage return, held in a variable: a bare $'\r' re-lexes to an EMPTY word inside $( ), so
# the strip silently does nothing. ShellCrStripHazardTest refuses the bare form under scripts/.
CR=$(printf '\r')

REPO="$(cd "$(dirname "$0")/.." && pwd)"

# prop, mcmmo_node, require_node, declared_nodes: the per-node lookup (MCMMO_NODE).
# shellcheck source=lib/node-props.sh
. "$REPO/scripts/lib/node-props.sh"

# --- loader -> how to start its dev server --------------------------------------------------------
# Prints "task|run dir|init-line regex|loader-line regex" for the node in effect; the loader-line regex is empty
# where the task cannot start any other loader. Returns 2 for anything this branch cannot start.
# The layout it knows (TODO.md 85.E, 85.G, 85.H): Stonecutter branches `common` (no runs), `fabric`, `neoforge` and
# `forge`, so a loader's dev server is `:<loader>:<node>:runServer` in run/<loader>/<node>/server (<loader>/build.gradle).
# 🔴 FAIL CLOSED both ways. A tree without the common + fabric pair (the old single project, or a half-made
# split) is refused, and so is a neoforge or forge tree with no project of that loader: answering with a stale
# task would boot the wrong project and grade it as the right one.
# Quilt (TODO.md 85.F F.2) runs the Fabric project's runQuiltServer: Loom's dev classpath with Quilt Loader swapped in.
# 🔴 Its run must log "Loading Minecraft <node> with Quilt Loader <quilt_dev_loader_version>", or it is red: a run that
# silently fell back to Fabric Loader proves nothing about Quilt, and the mod list proves nothing at all (gotchas.md).
resolve_loader() {  # loader [repo]
    local loader="$1" repo="${2:-$REPO}" node
    if [[ ! -f "$repo/common/build.gradle" || ! -f "$repo/fabric/build.gradle" ]]; then
        echo "this tree is not the common + fabric split resolve_loader knows (no common/build.gradle or fabric/build.gradle under $repo). Teach it the layout (TODO.md 85.E) before trusting a run." >&2
        return 2
    fi
    case "$loader" in
        fabric)
            require_node || return 2
            node="$(mcmmo_node)"
            echo ":fabric:${node}:runServer|run/fabric/${node}/server|mcMMO \\(Fabric\\) initializing|" ;;
        quilt)
            require_node || return 2
            node="$(mcmmo_node)"
            qv="$(REPO="$repo" prop quilt_dev_loader_version)"
            if [[ ! "$qv" =~ ^[0-9A-Za-z.+-]+$ ]]; then
                echo "gradle.properties has no usable quilt_dev_loader_version ('$qv') under $repo (TODO.md 85.F F.2)." >&2
                return 2
            fi
            echo ":fabric:${node}:runQuiltServer|run/quilt/${node}/server|mcMMO \\(Fabric\\) initializing|Loading Minecraft ${node//./\\.} with Quilt Loader ${qv//./\\.}\$" ;;
        neoforge)
            if [[ ! -f "$repo/neoforge/build.gradle" ]]; then
                echo "no neoforge project on this branch (TODO.md 85.G). Nothing to start." >&2
                return 2
            fi
            require_node || return 2
            node="$(mcmmo_node)"
            echo ":neoforge:${node}:runServer|run/neoforge/${node}/server|mcMMO \\(NeoForge\\) initializing|" ;;
        forge)
            if [[ ! -f "$repo/forge/build.gradle" ]]; then
                echo "no forge project on this branch (TODO.md 85.H). Nothing to start." >&2
                return 2
            fi
            require_node || return 2
            node="$(mcmmo_node)"
            echo ":forge:${node}:runServer|run/forge/${node}/server|mcMMO \(Forge\) initializing|" ;;
        *)
            echo "unknown loader '$loader' (known: fabric, quilt, neoforge, forge)" >&2
            return 2 ;;
    esac
}

# --- the commands file, CR-stripped ---------------------------------------------------------------
directive_lines() {  # file directive -> each payload of "<directive> <payload>", one per line
    local line
    [[ -n "$1" && -f "$1" ]] || return 0
    while IFS= read -r line || [[ -n "$line" ]]; do
        line="${line%"$CR"}"
        [[ "$line" == "$2 "* ]] && printf '%s\n' "${line#"$2 "}"
    done < "$1"
    return 0
}

# --- ERROR/FATAL lines ----------------------------------------------------------------------------
# 🔴 The level shares a bracket with the thread -- `[Worker-Main-13/ERROR]` -- so a bare `\[ERROR\]`
# matches NOTHING, ever. boot-check.sh's count printed 0 for its whole life that way (§83). Anchored
# to the line's own bracket pair, so an INFO line that merely says "[ERROR]" in its text is not one.
log_errors() {  # log cmdfile -> the ERROR/FATAL lines that count, one per line
    local lines re
    [[ -f "$1" ]] || return 0
    lines="$(grep -E '^\[[^]]*\] \[[^]]*/(ERROR|FATAL)\]' "$1" 2>/dev/null)"
    while IFS= read -r re; do
        [[ -z "$re" || -z "$lines" ]] && continue
        lines="$(grep -vE -- "$re" <<< "$lines")"
    done < <(directive_lines "$2" @allow-error)
    [[ -n "$lines" ]] && printf '%s\n' "$lines"
    return 0
}

# --- the verdict ----------------------------------------------------------------------------------
# A function so --self-test drives the REAL logic with synthetic logs: a test that re-implemented
# this would be testing a copy. Prints one line per finding; returns 0 / 1 / 2 as documented above.
smoke_verdict() {  # log marker gradle-out canary cmdfile init-regex [loader-line-regex]
    local log="$1" marker="$2" out="$3" canary="$4" cmds="$5" init_re="$6" loader_re="${7:-}" fail=0 errs re
    # A log older than the marker is the PREVIOUS run's. Grading it would report a server that never
    # started as booted -- the exact defect clear_work() exists for in boot-check.sh.
    if [[ ! -f "$log" || ! "$log" -nt "$marker" ]]; then
        echo "ENVIRONMENT: no server log from THIS run ($log). The server never launched; nothing was proven."
        return 2
    fi
    if grep -q 'FAILED TO BIND TO PORT' "$log" 2>/dev/null; then
        echo "ENVIRONMENT: the server could not bind its port and shut itself down. Nothing was proven about the mod."
        return 2
    fi
    grep -q 'Done (' "$log" || { echo "FAIL: the server never reached 'Done ('"; fail=1; }
    grep -qE -- "$init_re" "$log" || { echo "FAIL: mcMMO's init line is missing ($init_re)"; fail=1; }
    if [[ -n "$loader_re" ]] && ! grep -qE -- "$loader_re" "$log"; then
        echo "FAIL: the loader that ran is not the one asked for: no log line matches '$loader_re'"; fail=1
    fi
    # Until the console provably reaches the server, every command and @expect below proves nothing:
    # a dead console looks exactly like a run where nothing went wrong.
    grep -qF -- "$canary" "$log" || { echo "FAIL: console dead -- the canary '$canary' never reached the server"; fail=1; }
    errs="$(log_errors "$log" "$cmds")"
    if [[ -n "$errs" ]]; then
        echo "FAIL: $(printf '%s\n' "$errs" | wc -l | tr -d ' ') ERROR/FATAL line(s):"
        printf '%s\n' "$errs" | head -10 | sed 's/^/      | /'
        fail=1
    fi
    while IFS= read -r re; do
        [[ -z "$re" ]] && continue
        if grep -qE -- "$re" "$log"; then echo "  ok    @expect $re"; else echo "FAIL: no log line matches @expect $re"; fail=1; fi
    done < <(directive_lines "$cmds" @expect)
    # Vanilla's own `Stopping server`, accepting both log formats: `]: Stopping server` (a real
    # server) and `(Minecraft) Stopping server` (Loom's dev log). NOT `All dimensions are saved`:
    # measured 2026-10-27, every 1.21.x and 26.1-26.2 log has it and 26.3's has none.
    grep -qE '[]:)] Stopping server$' "$log" || { echo "FAIL: no clean shutdown in the log (vanilla 'Stopping server')"; fail=1; }
    grep -q '^BUILD SUCCESSFUL' "$out" 2>/dev/null || { echo "FAIL: Gradle did not report BUILD SUCCESSFUL after the server stopped"; fail=1; }
    return "$fail"
}

# --- self-test ------------------------------------------------------------------------------------
if [[ "${1:-}" == "--self-test" ]]; then
    tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
    pass=0; fail=0
    canary="dev-server-smoke-canary-selftest"
    good=(
        '[10:00:00] [main/INFO] (mcmmo) mcMMO (Fabric) initializing'
        '[10:00:09] [Server thread/INFO] (Minecraft) Done (8.123s)! For help, type "help"'
        "[10:00:10] [Server thread/INFO] (Minecraft) Unknown or incomplete command, see below for error ...$canary<--[HERE]"
        '[10:00:11] [Server thread/INFO] (Minecraft) Use /mcstats to view your skills'
        '[10:00:12] [Server thread/INFO] (Minecraft) Stopping server'
    )
    : > "$tmp/marker"
    touch -d '2000-01-01 00:00:00' "$tmp/marker"
    printf 'BUILD SUCCESSFUL in 1m 2s\n' > "$tmp/out.ok"
    printf 'mcmmo\n@expect Use /mcstats to view your skills\n' > "$tmp/cmds"
    # The same file with CRLF endings: a CR left on the @expect regex would make it match NOTHING.
    printf 'mcmmo\r\n@expect Use /mcstats to view your skills\r\n' > "$tmp/cmds.crlf"
    init='mcMMO \(Fabric\) initializing'

    case_() {  # name expected-rc out-file cmds-file log-lines...
        local name="$1" want="$2" out="$3" cmds="$4" got
        shift 4
        printf '%s\n' "$@" > "$tmp/log"
        got="$(smoke_verdict "$tmp/log" "$tmp/marker" "$out" "$canary" "$cmds" "$init")"
        local rc=$?
        if [[ "$rc" == "$want" ]]; then
            echo "  PASS  $name -> $rc"; pass=$((pass+1))
        else
            echo "  FAIL  $name -> $rc, wanted $want"; printf '%s\n' "$got" | sed 's/^/        /'; fail=$((fail+1))
        fi
    }

    echo "dev-server-smoke self-test: the verdict"
    case_ "a clean run is PROVEN" 0 "$tmp/out.ok" "$tmp/cmds" "${good[@]}"
    case_ "the same run from a CRLF commands file is PROVEN" 0 "$tmp/out.ok" "$tmp/cmds.crlf" "${good[@]}"
    case_ "[thread/ERROR] FAILS (the line the old bare regex never saw)" 1 "$tmp/out.ok" "$tmp/cmds" \
        "${good[@]}" '[10:00:05] [Worker-Main-13/ERROR] (Minecraft) Registry loading errors:'
    case_ "[thread/FATAL] FAILS" 1 "$tmp/out.ok" "$tmp/cmds" \
        "${good[@]}" '[10:00:05] [main/FATAL] (mcmmo) boom'
    case_ "an INFO line that merely SAYS [ERROR] is not an error" 0 "$tmp/out.ok" "$tmp/cmds" \
        "${good[@]}" '[10:00:05] [Server thread/INFO] (mcmmo) a message that says [ERROR] in its text'
    printf '@allow-error Registry loading errors\n' >> "$tmp/cmds.allow"
    cat "$tmp/cmds" >> "$tmp/cmds.allow"
    case_ "an ERROR named by @allow-error is allowed" 0 "$tmp/out.ok" "$tmp/cmds.allow" \
        "${good[@]}" '[10:00:05] [Worker-Main-13/ERROR] (Minecraft) Registry loading errors:'
    case_ "...but @allow-error does not excuse a DIFFERENT error" 1 "$tmp/out.ok" "$tmp/cmds.allow" \
        "${good[@]}" '[10:00:05] [Worker-Main-13/ERROR] (Minecraft) Registry loading errors:' \
        '[10:00:06] [Server thread/ERROR] (mcmmo) something else'
    case_ "a missing @expect FAILS (the reverted-effect case)" 1 "$tmp/out.ok" "$tmp/cmds" \
        "${good[0]}" "${good[1]}" "${good[2]}" "${good[4]}"
    case_ "no Done ( FAILS" 1 "$tmp/out.ok" "$tmp/cmds" "${good[0]}" "${good[2]}" "${good[3]}" "${good[4]}"
    case_ "no mcMMO init line FAILS" 1 "$tmp/out.ok" "$tmp/cmds" "${good[1]}" "${good[2]}" "${good[3]}" "${good[4]}"
    case_ "a dead console (no canary) FAILS" 1 "$tmp/out.ok" "$tmp/cmds" "${good[0]}" "${good[1]}" "${good[3]}" "${good[4]}"
    case_ "no clean shutdown FAILS" 1 "$tmp/out.ok" "$tmp/cmds" "${good[0]}" "${good[1]}" "${good[2]}" "${good[3]}"
    # The /stop command's own chat echo is not the server stopping.
    case_ "only the 'Stopping the server' chat echo FAILS" 1 "$tmp/out.ok" "$tmp/cmds" \
        "${good[0]}" "${good[1]}" "${good[2]}" "${good[3]}" \
        '[10:00:12] [Server thread/INFO] (Minecraft) System chat: Stopping the server'
    case_ "a real server's ']: Stopping server' format is PROVEN" 0 "$tmp/out.ok" "$tmp/cmds" \
        "${good[0]}" "${good[1]}" "${good[2]}" "${good[3]}" '[10:00:12] [Server thread/INFO]: Stopping server'
    printf 'BUILD FAILED in 9s\n' > "$tmp/out.bad"
    case_ "Gradle not BUILD SUCCESSFUL FAILS" 1 "$tmp/out.bad" "$tmp/cmds" "${good[@]}"
    case_ "a port bind failure is ENVIRONMENT, not the mod" 2 "$tmp/out.ok" "$tmp/cmds" \
        '[10:00:00] [main/INFO] (mcmmo) mcMMO (Fabric) initializing' \
        '[10:00:05] [Server thread/WARN] (Minecraft) **** FAILED TO BIND TO PORT!'

    # The loader line (TODO.md 85.F F.2): a Quilt run must say Quilt ran, the version asked for, on this node.
    qline='[10:00:00] [main/INFO] (Quilt Loader/GameProvider) Loading Minecraft 26.3 with Quilt Loader 0.31.0-beta.4'
    qre='Loading Minecraft 26\.3 with Quilt Loader 0\.31\.0-beta\.4$'
    lcase() {  # name expected-rc log-lines...
        local name="$1" want="$2" got rc
        shift 2
        printf '%s\n' "$@" > "$tmp/log"
        got="$(smoke_verdict "$tmp/log" "$tmp/marker" "$tmp/out.ok" "$canary" "$tmp/cmds" "$init" "$qre")"
        rc=$?
        if [[ "$rc" == "$want" ]]; then
            echo "  PASS  $name -> $rc"; pass=$((pass+1))
        else
            echo "  FAIL  $name -> $rc, wanted $want"; printf '%s\n' "$got" | sed 's/^/        /'; fail=$((fail+1))
        fi
    }
    lcase "a Quilt run that says Quilt ran is PROVEN" 0 "$qline" "${good[@]}"
    lcase "a Quilt run with NO loader line FAILS" 1 "${good[@]}"
    lcase "a run that fell back to FABRIC Loader FAILS" 1 \
        '[10:00:00] [main/INFO] (FabricLoader/GameProvider) Loading Minecraft 26.3 with Fabric Loader 0.19.5' "${good[@]}"
    lcase "another Quilt version FAILS (the pin asked for did not run)" 1 \
        '[10:00:00] [main/INFO] (Quilt Loader/GameProvider) Loading Minecraft 26.3 with Quilt Loader 0.30.1' "${good[@]}"
    lcase "a later beta whose version merely STARTS with the pin FAILS" 1 "${qline}0" "${good[@]}"
    lcase "another node's Minecraft FAILS" 1 \
        '[10:00:00] [main/INFO] (Quilt Loader/GameProvider) Loading Minecraft 26.2 with Quilt Loader 0.31.0-beta.4' "${good[@]}"
    lcase "the loader line does not excuse a missing init line (the silent non-run)" 1 \
        "$qline" "${good[1]}" "${good[2]}" "${good[3]}" "${good[4]}"

    # A STALE log: every line of a perfect run, but older than this run's marker. Must be 2, never 0.
    printf '%s\n' "${good[@]}" > "$tmp/log"
    touch -d '1999-01-01 00:00:00' "$tmp/log"
    smoke_verdict "$tmp/log" "$tmp/marker" "$tmp/out.ok" "$canary" "$tmp/cmds" "$init" >/dev/null
    rc=$?
    if [[ "$rc" == 2 ]]; then echo "  PASS  a PREVIOUS run's perfect log is not this run's -> 2"; pass=$((pass+1))
    else echo "  FAIL  a stale perfect log graded $rc, wanted 2"; fail=$((fail+1)); fi
    rm -f "$tmp/log"
    smoke_verdict "$tmp/log" "$tmp/marker" "$tmp/out.ok" "$canary" "$tmp/cmds" "$init" >/dev/null
    rc=$?
    if [[ "$rc" == 2 ]]; then echo "  PASS  no log at all -> 2"; pass=$((pass+1))
    else echo "  FAIL  no log graded $rc, wanted 2"; fail=$((fail+1)); fi

    echo "dev-server-smoke self-test: loader resolution"
    lchk() {  # name expected-rc loader [repo]
        resolve_loader "$3" "${4:-$REPO}" >/dev/null 2>&1
        local rc=$?
        if [[ "$rc" == "$2" ]]; then echo "  PASS  $1 -> $rc"; pass=$((pass+1))
        else echo "  FAIL  $1 -> $rc, wanted $2"; fail=$((fail+1)); fi
    }
    lchk "fabric resolves on this branch" 0 fabric
    lchk "quilt resolves on this branch (the Fabric project's runQuiltServer)" 0 quilt
    mkdir -p "$tmp/noqv/common" "$tmp/noqv/fabric"
    : > "$tmp/noqv/common/build.gradle"; : > "$tmp/noqv/fabric/build.gradle"
    cp "$REPO/settings.gradle" "$tmp/noqv/settings.gradle"
    grep -v '^quilt_dev_loader_version=' "$REPO/gradle.properties" > "$tmp/noqv/gradle.properties"
    lchk "quilt with no quilt_dev_loader_version is refused" 2 quilt "$tmp/noqv"
    lchk "neoforge resolves on this branch" 0 neoforge
    lchk "forge resolves on this branch" 0 forge
    lchk "an unknown loader is refused" 2 bukkit
    mkdir -p "$tmp/single"; : > "$tmp/single/build.gradle"
    lchk "fabric in the old SINGLE-project tree is refused (fail closed)" 2 fabric "$tmp/single"
    mkdir -p "$tmp/half/fabric"; : > "$tmp/half/fabric/build.gradle"
    lchk "fabric in a half-made split (no common/) is refused" 2 fabric "$tmp/half"
    mkdir -p "$tmp/nonf/common" "$tmp/nonf/fabric"
    : > "$tmp/nonf/common/build.gradle"; : > "$tmp/nonf/fabric/build.gradle"
    lchk "neoforge in a tree with no neoforge project is refused" 2 neoforge "$tmp/nonf"
    lchk "forge in a tree with no forge project is refused" 2 forge "$tmp/nonf"
    node="$(mcmmo_node)"
    resolved="$(resolve_loader neoforge 2>/dev/null)"
    task="${resolved%%|*}"; rest="${resolved#*|}"; rundir="${rest%%|*}"
    if [[ "$task" == ":neoforge:${node}:runServer" && "$rundir" == "run/neoforge/${node}/server" ]]; then echo "  PASS  neoforge starts :neoforge:${node}:runServer in run/neoforge/${node}/server"; pass=$((pass+1))
    else echo "  FAIL  neoforge resolved to task '$task' in '$rundir'"; fail=$((fail+1)); fi
    if grep -qF "rootProject.file(\"run/neoforge/\${node}\")" "$REPO/neoforge/build.gradle"; then echo "  PASS  neoforge/build.gradle puts the runs under run/neoforge/<node>/, as resolved"; pass=$((pass+1))
    else echo "  FAIL  neoforge/build.gradle no longer roots its runs at run/neoforge/<node>/; the run dir above is stale"; fail=$((fail+1)); fi
    resolved="$(resolve_loader forge 2>/dev/null)"
    task="${resolved%%|*}"; rest="${resolved#*|}"; rundir="${rest%%|*}"; rest="${rest#*|}"; finit="${rest%%|*}"
    if [[ "$task" == ":forge:${node}:runServer" && "$rundir" == "run/forge/${node}/server" ]]; then echo "  PASS  forge starts :forge:${node}:runServer in run/forge/${node}/server"; pass=$((pass+1))
    else echo "  FAIL  forge resolved to task '$task' in '$rundir'"; fail=$((fail+1)); fi
    if [[ "$finit" == 'mcMMO \(Forge\) initializing' ]]; then echo "  PASS  forge is graded on the Forge jar's own init line"; pass=$((pass+1))
    else echo "  FAIL  forge's init regex is '$finit'"; fail=$((fail+1)); fi
    if grep -qF "rootProject.file(\"run/forge/\${node}\")" "$REPO/forge/build.gradle"; then echo "  PASS  forge/build.gradle puts the runs under run/forge/<node>/, as resolved"; pass=$((pass+1))
    else echo "  FAIL  forge/build.gradle no longer roots its runs at run/forge/<node>/; the run dir above is stale"; fail=$((fail+1)); fi
    resolved="$(resolve_loader fabric 2>/dev/null)"
    task="${resolved%%|*}"; rest="${resolved#*|}"; rundir="${rest%%|*}"
    if [[ "$task" == ":fabric:${node}:runServer" ]]; then echo "  PASS  fabric starts ONE branch- and node-qualified task (:fabric:${node}:runServer)"; pass=$((pass+1))
    else echo "  FAIL  fabric resolved to task '$task', wanted :fabric:${node}:runServer"; fail=$((fail+1)); fi
    if [[ "$rundir" == "run/fabric/${node}/server" ]]; then echo "  PASS  fabric's run dir is run/fabric/${node}/server"; pass=$((pass+1))
    else echo "  FAIL  fabric's run dir is '$rundir', wanted run/fabric/${node}/server"; fail=$((fail+1)); fi
    if grep -qF "rootProject.file(\"run/fabric/\${node}\")" "$REPO/fabric/build.gradle"; then echo "  PASS  fabric/build.gradle puts the runs under run/fabric/<node>/, as resolved"; pass=$((pass+1))
    else echo "  FAIL  fabric/build.gradle no longer roots its runs at run/fabric/<node>/; the run dir above is stale"; fail=$((fail+1)); fi
    MCMMO_NODE=1.0.0-not-a-node lchk "a node settings.gradle does not declare is refused" 2 fabric
    MCMMO_NODE=1.0.0-not-a-node lchk "quilt on a node settings.gradle does not declare is refused" 2 quilt
    resolved="$(resolve_loader quilt 2>/dev/null)"
    task="${resolved%%|*}"; rest="${resolved#*|}"; rundir="${rest%%|*}"; rest="${rest#*|}"; qinit="${rest%%|*}"; qloader="${rest#*|}"
    if [[ "$task" == ":fabric:${node}:runQuiltServer" && "$rundir" == "run/quilt/${node}/server" ]]; then echo "  PASS  quilt starts :fabric:${node}:runQuiltServer in run/quilt/${node}/server"; pass=$((pass+1))
    else echo "  FAIL  quilt resolved to task '$task' in '$rundir'"; fail=$((fail+1)); fi
    if [[ "$qinit" == 'mcMMO \(Fabric\) initializing' ]]; then echo "  PASS  quilt is graded on the Fabric jar's init line"; pass=$((pass+1))
    else echo "  FAIL  quilt's init regex is '$qinit'"; fail=$((fail+1)); fi
    qv="$(prop quilt_dev_loader_version)"
    if [[ -n "$qv" ]] && grep -qE -- "$qloader" <<< "[main/INFO] (Quilt Loader/GameProvider) Loading Minecraft ${node} with Quilt Loader ${qv}" \
        && ! grep -qE -- "$qloader" <<< "[main/INFO] (FabricLoader/GameProvider) Loading Minecraft ${node} with Fabric Loader ${qv}"; then
        echo "  PASS  quilt requires 'Loading Minecraft ${node} with Quilt Loader ${qv}' (quilt_dev_loader_version), and a Fabric line misses it"; pass=$((pass+1))
    else echo "  FAIL  quilt's loader regex '$qloader' does not hold the node and quilt_dev_loader_version '$qv'"; fail=$((fail+1)); fi
    if grep -qF "rootProject.file(\"run/quilt/\${node}\")" "$REPO/fabric/build.gradle" && grep -qF "tasks.register('runQuiltServer'" "$REPO/fabric/build.gradle"; then echo "  PASS  fabric/build.gradle registers runQuiltServer and roots it at run/quilt/<node>/, as resolved"; pass=$((pass+1))
    else echo "  FAIL  fabric/build.gradle no longer registers runQuiltServer under run/quilt/<node>/; the quilt row above is stale"; fail=$((fail+1)); fi
    if grep -qF "args '--port', devServerPort" "$REPO/fabric/build.gradle"; then echo "  PASS  fabric/build.gradle passes the port to runQuiltServer"; pass=$((pass+1))
    else echo "  FAIL  fabric/build.gradle no longer passes dev_server_port to runQuiltServer"; fail=$((fail+1)); fi

    echo "dev-server-smoke self-test: the node lookup (scripts/lib/node-props.sh)"
    nchk() {  # name expected-rc settings-text
        mkdir -p "$tmp/nodes"; printf '%s\n' "$3" > "$tmp/nodes/settings.gradle"
        ( REPO="$tmp/nodes"; declared_nodes >/dev/null 2>&1 )
        local rc=$?
        if [[ "$rc" == "$2" ]]; then echo "  PASS  $1 -> $rc"; pass=$((pass+1))
        else echo "  FAIL  $1 -> $rc, wanted $2"; fail=$((fail+1)); fi
    }
    nchk "matching branches are declared" 0 "$(printf "branch('common') {\n versions '26.2', '26.3'\n}\nbranch('fabric') {\n versions '26.2', '26.3'\n}")"
    nchk "branches declaring DIFFERENT nodes are refused" 2 "$(printf "branch('common') {\n versions '26.2', '26.3'\n}\nbranch('fabric') {\n versions '26.3'\n}")"
    nchk "a settings.gradle with no branches is refused" 2 "versions '26.2', '26.3'"
    nchk "a matching neoforge branch is declared" 0 "$(printf "branch('common') {\n versions '26.2', '26.3'\n}\nbranch('fabric') {\n versions '26.2', '26.3'\n}\nbranch('neoforge') {\n versions '26.2', '26.3'\n}")"
    nchk "a neoforge branch declaring DIFFERENT nodes is refused" 2 "$(printf "branch('common') {\n versions '26.2', '26.3'\n}\nbranch('fabric') {\n versions '26.2', '26.3'\n}\nbranch('neoforge') {\n versions '26.3'\n}")"
    n_real="$(declared_nodes | wc -l)"; n_uniq="$(declared_nodes | sort -u | wc -l)"
    if (( n_real > 0 && n_real == n_uniq )); then echo "  PASS  this repo declares $n_real distinct nodes, each once"; pass=$((pass+1))
    else echo "  FAIL  this repo's declared_nodes gave $n_real lines, $n_uniq distinct"; fail=$((fail+1)); fi

    echo "dev-server-smoke self-test: the port"
    port="$(prop dev_server_port)"
    if [[ "$port" =~ ^[0-9]+$ && "$port" != 25565 ]]; then echo "  PASS  dev_server_port is a number and is not 25565 ($port)"; pass=$((pass+1))
    else echo "  FAIL  dev_server_port is '$port'"; fail=$((fail+1)); fi
    if grep -q "programArgs '--port', devServerPort" "$REPO/fabric/build.gradle"; then echo "  PASS  fabric/build.gradle passes the port to the server run"; pass=$((pass+1))
    else echo "  FAIL  fabric/build.gradle no longer passes dev_server_port to the server run"; fail=$((fail+1)); fi

    # FLOOR on what RAN, not on what was declared: a case loop that skipped would otherwise read
    # as "0 failed" -- the vacuity this repo keeps catching (§75).
    total=$((pass+fail))
    echo "dev-server-smoke self-test: $pass passed, $fail failed ($total ran)"
    if (( total < 55 )); then echo "  FAIL  only $total cases ran; expected at least 55"; exit 1; fi
    (( fail == 0 )) || exit 1
    exit 0
fi

# --- arguments ------------------------------------------------------------------------------------
LOADER=fabric
COMMANDS_FILE=""
while (( $# )); do
    case "$1" in
        --loader) LOADER="${2:-}"; shift 2 ;;
        --node) export MCMMO_NODE="${2:-}"; shift 2 ;;
        -*) echo "unknown option $1" >&2; exit 2 ;;
        *) COMMANDS_FILE="$1"; shift ;;
    esac
done

if ! resolved="$(resolve_loader "$LOADER")"; then exit 2; fi
TASK="${resolved%%|*}"; rest="${resolved#*|}"
RUN_DIR="${rest%%|*}"; rest="${rest#*|}"
INIT_RE="${rest%%|*}"; LOADER_RE="${rest#*|}"

PORT="$(prop dev_server_port)"
if [[ ! "$PORT" =~ ^[0-9]+$ ]]; then
    echo "gradle.properties has no usable dev_server_port ('$PORT')" >&2; exit 2
fi
if [[ -n "$COMMANDS_FILE" && ! -f "$COMMANDS_FILE" ]]; then
    echo "commands file not found: $COMMANDS_FILE" >&2; exit 2
fi
if netstat -an 2>/dev/null | grep -qE "[:.]${PORT}[[:space:]].*LISTEN"; then
    echo "port $PORT is already listening: refusing to start a second dev server. Nothing was proven." >&2
    exit 2
fi

BOOT_TIMEOUT="${BOOT_TIMEOUT:-600}"
WORK="$REPO/build/dev-server-smoke/$(mcmmo_node)"
LOG="$REPO/$RUN_DIR/logs/latest.log"
OUT="$WORK/gradle.out"
CONSOLE="$WORK/console.txt"
MARKER="$WORK/marker"
CANARY="dev-server-smoke-canary-$$"
mkdir -p "$WORK" || exit 2
: > "$CONSOLE"; : > "$OUT"
touch "$MARKER"
sleep 1   # the log must be STRICTLY newer than the marker; a same-second write would read as stale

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
gradle_done() { grep -qE '^BUILD (SUCCESSFUL|FAILED)' "$OUT" 2>/dev/null; }
fresh_log() { [[ -f "$LOG" && "$LOG" -nt "$MARKER" ]]; }

echo "dev-server-smoke: $LOADER -> ./gradlew $TASK on port $PORT (gradle output: $OUT, log: $LOG)"
cd "$REPO" || exit 2
# The `> "$OUT" 2>&1` is load-bearing: a backgrounded `tail -f` holds whatever stdout it inherits
# open forever, and a caller piping this script (`| tail`) would hang after the verdict.
( echo $BASHPID > "$WORK/tail.pid"; exec tail -f -n +1 "$CONSOLE" ) \
    | ./gradlew "$TASK" --console=plain > "$OUT" 2>&1 &

up=0
for _ in $(seq 1 "$BOOT_TIMEOUT"); do
    if fresh_log; then
        grep -q 'Done (' "$LOG" && { up=1; break; }
        grep -q 'FAILED TO BIND TO PORT' "$LOG" && break
    fi
    gradle_done && break
    sleep 1
done
if (( ! up )) && ! gradle_done; then
    echo "dev-server-smoke: no 'Done (' after ${BOOT_TIMEOUT}s; sending stop" >&2
fi

if (( up )); then
    echo "$CANARY" >> "$CONSOLE"
    for _ in $(seq 1 30); do grep -qF "$CANARY" "$LOG" 2>/dev/null && break; sleep 1; done
    if [[ -n "$COMMANDS_FILE" ]]; then
        while IFS= read -r line || [[ -n "$line" ]]; do
            line="${line%"$CR"}"
            [[ -z "$line" || "$line" == \#* || "$line" == "@expect "* || "$line" == "@allow-error "* ]] && continue
            if [[ "$line" == "@sh "* ]]; then
                echo "dev-server-smoke: \$ ${line#@sh }" >&2
                bash -c "${line#@sh }" >&2 || echo "dev-server-smoke: @sh step failed: ${line#@sh }" >&2
                continue
            fi
            echo "$line" >> "$CONSOLE"
            sleep 1
        done < "$COMMANDS_FILE"
        sleep 2
    fi
fi
gradle_done || echo "stop" >> "$CONSOLE"
for _ in $(seq 1 180); do gradle_done && break; sleep 1; done
if ! gradle_done; then
    echo "dev-server-smoke: Gradle has not exited 180s after 'stop'. The server JVM may still be running:" >&2
    echo "  find it by COMMAND LINE (this repo's path + KnotServer) and stop it yourself. Never kill java by name." >&2
fi
reap

echo "=== dev-server-smoke verdict ($LOADER, $TASK)"
smoke_verdict "$LOG" "$MARKER" "$OUT" "$CANARY" "$COMMANDS_FILE" "$INIT_RE" "$LOADER_RE"
rc=$?
if (( rc == 2 )) && ! fresh_log; then
    echo "--- tail of $OUT:"; tail -25 "$OUT"
fi
case "$rc" in
    0) echo "=== ✅ dev-server-smoke PROVEN" ;;
    1) echo "=== ❌ dev-server-smoke FAILED (the mod) -- log: $LOG" ;;
    *) echo "=== ⚠️ dev-server-smoke proved NOTHING (environment) -- exit 2 is never a pass" ;;
esac
exit "$rc"
