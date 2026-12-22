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
#   @reject <regex>    NO server log line may match it (grep -E): the other polarity of an @expect
#   @settings <section>.<key> = <value>
#                      before boot, the run dir's config/mcmmo/settings.toml is kept aside and replaced by a file
#                      holding these keys; after the run it is put back byte-equal (or removed if there was none),
#                      and mcMMO's YAML in that dir must be byte-identical to before the run (TODO.md 85.R-am)
#   @allow-error <re>  an ERROR/FATAL line matching it is known and named, not a failure
#   @sh <shell>        run with bash from the repo root between console commands (output: stderr)
#   # comment, blank   ignored.  CRLF files are fine: every line is CR-stripped.
#
# HOW THIS DIFFERS FROM boot-check.sh: it runs the BUILT JAR on a freshly downloaded loader server
# (rung 6). This runs the source tree through Loom (rung 3), on the dev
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
# yaml_snapshot / yaml_unchanged: with @settings, mcMMO's YAML must be byte-identical after the run (TODO.md 85.R-am).
# shellcheck source=lib/yaml-guard.sh
. "$REPO/scripts/lib/yaml-guard.sh"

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
            REPO="$repo" refuse_unsupported_quilt "$node" || return 2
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

# --- @settings: the run's settings.toml (TODO.md 85.R-am, ruling 18) ------------------------------
# `@settings <section>.<key> = <value>` lines make the TOML the dev server boots with: a file holding just those keys,
# in their sections (the loader adds every other key with its default). The run dir's own settings.toml is kept aside
# and put back byte-equal afterwards, or the written file removed if there was none, so a check never leaves its
# polarity behind for the next run. Values are TOML literals, written as given.
TAB=$(printf '\t')

settings_toml() {  # cmdfile -> the TOML text; 2 on a malformed @settings line (named), nothing written
    local line section key value order="" body
    declare -A keys=()
    while IFS= read -r line; do
        if [[ ! "$line" =~ ^([a-z0-9_]+)\.([a-z0-9_]+)[[:space:]]*=[[:space:]]*([^[:space:]].*)$ ]]; then
            echo "malformed @settings line '$line': want <section>.<key> = <value>" >&2
            return 2
        fi
        section="${BASH_REMATCH[1]}" key="${BASH_REMATCH[2]}" value="${BASH_REMATCH[3]}"
        [[ " $order " == *" $section "* ]] || order="$order $section"
        keys[$section]+="${TAB}${key} = ${value}"$'\n'
    done < <(directive_lines "$1" @settings)
    for section in $order; do
        body+="[$section]"$'\n'"${keys[$section]}"
    done
    printf '%s' "$body"
}

# The settings.toml a run dir's server reads; refuses (2) a run dir that is not run/<loader>/<node>/server, because
# settings_apply replaces the file there.
settings_target() {  # repo run-dir
    [[ -n "$1" && "$2" =~ ^run/(fabric|quilt|neoforge|forge)/[0-9][0-9.]*/server$ ]] \
        || { echo "refusing to write settings.toml under '$2': not run/<loader>/<node>/server" >&2; return 2; }
    printf '%s\n' "$1/$2/config/mcmmo/settings.toml"
}

settings_apply() {  # toml-file text-file backup-file: keep the old file aside (verified), then write the new one
    local toml="$1" text="$2" backup="$3" root
    root="$(dirname "$toml")"
    # TODO.md §90.A: mcMMO 2 moves an unmarked, non-empty config/mcmmo aside at boot, and this file with it, so the
    # check would run on the defaults and could still pass. Refuse before anything is kept aside or written.
    if [[ -d "$root" && ! -f "$root/mcmmo-format.txt" && -n "$(ls -A -- "$root" 2>/dev/null)" ]]; then
        echo "refusing @settings: $root holds mcMMO 1.x data (no mcmmo-format.txt), which mcMMO 2 moves aside at boot." \
            "Boot this run dir once without @settings, then re-run" >&2
        return 2
    fi
    rm -f -- "$backup" "$backup.absent"
    if [[ -f "$toml" ]]; then
        cp -- "$toml" "$backup" && cmp -s -- "$toml" "$backup" \
            || { echo "could not keep $toml aside as $backup; nothing written" >&2; rm -f -- "$backup"; return 2; }
        echo "dev-server-smoke: @settings: $toml kept aside as $backup" >&2
    else
        : > "$backup.absent" || return 2
        echo "dev-server-smoke: @settings: no $toml before this run; it is removed after" >&2
    fi
    mkdir -p -- "$root" || { echo "could not create $root" >&2; return 2; }
    # A folder this function creates is a 2.x root by construction; mark it as mcMMO would (§90.A).
    if [[ ! -f "$root/mcmmo-format.txt" ]]; then
        printf '2\n' > "$root/mcmmo-format.txt.part" && mv -f -- "$root/mcmmo-format.txt.part" "$root/mcmmo-format.txt" \
            || { echo "could not write $root/mcmmo-format.txt" >&2; return 2; }
    fi
    cp -- "$text" "$toml.part" && mv -f -- "$toml.part" "$toml" \
        || { echo "could not write $toml" >&2; return 2; }
    echo "dev-server-smoke: @settings: $toml written ($(grep -c ' = ' "$text") key(s))" >&2
}

settings_restore() {  # toml-file backup-file: 0 once the run dir holds what it held before settings_apply
    local toml="$1" backup="$2"
    if [[ -f "$backup.absent" ]]; then
        rm -f -- "$toml" "$backup.absent" && echo "dev-server-smoke: @settings: $toml removed (there was none before)" >&2
        [[ ! -e "$toml" ]]
        return
    fi
    [[ -f "$backup" ]] || { echo "nothing kept aside at $backup: $toml left as the run left it" >&2; return 2; }
    cp -- "$backup" "$toml.part" && mv -f -- "$toml.part" "$toml" && cmp -s -- "$backup" "$toml" \
        || { echo "could not put $toml back; the original is at $backup" >&2; return 2; }
    rm -f -- "$backup"
    echo "dev-server-smoke: @settings: $toml put back byte-equal" >&2
}

# --- the server JVM this run started (TODO.md 85.R-am, ruling 10) ---------------------------------
# A Forge dev server that crashes at load can HANG with its JVM alive, after Gradle has given up (measured, M25 C4),
# and the next run then meets a JVM it did not start. So the script lists java processes before it launches and after
# the run, and the server is the ONE that is new, holds this repo's path, and is not Gradle's own (daemon, wrapper,
# worker: every one names org.gradle). One alive after the run is stopped by its PID; two or more are stopped NONE of,
# because another session may share this working copy (gotchas.md: six sessions, one working copy). Never by name.
java_procs() {  # -> "<windows pid><TAB><command line>" per java process; rc 2 where they cannot be listed
    command -v powershell.exe >/dev/null 2>&1 || return 2
    powershell.exe -NoProfile -NonInteractive -Command \
        'Get-CimInstance Win32_Process | Where-Object { $_.Name -eq "java.exe" -or $_.Name -eq "javaw.exe" } | ForEach-Object { "{0}`t{1}" -f $_.ProcessId, ($_.CommandLine -replace "[`r`n]", " ") }' \
        | tr -d "$CR"
}

norm_cmd() { printf '%s' "$1" | tr 'A-Z\\' 'a-z/'; }

pick_ours() {  # before-file after-file repo-path -> one pid per line; rc 2 (nothing printed) on an empty repo filter
    local repo_n pid cmd
    repo_n="$(norm_cmd "$3")"
    (( ${#repo_n} > 3 )) || { echo "pick_ours: refusing an empty repo filter" >&2; return 2; }
    while IFS="$TAB" read -r pid cmd; do
        [[ "$pid" =~ ^[0-9]+$ ]] || continue
        cut -f1 "$1" 2>/dev/null | grep -qx -- "$pid" && continue
        cmd="$(norm_cmd "$cmd")"
        [[ "$cmd" == *"$repo_n/"* ]] || continue
        [[ "$cmd" == *org.gradle* ]] && continue
        printf '%s\n' "$pid"
    done < "$2"
    return 0
}

leak_action() {  # count of picked JVMs alive after the run -> none | stop | refuse
    case "$1" in 0) echo none ;; 1) echo stop ;; *) echo refuse ;; esac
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
    while IFS= read -r re; do
        [[ -z "$re" ]] && continue
        if grep -qE -- "$re" "$log"; then echo "FAIL: a log line matches @reject $re:"; grep -E -- "$re" "$log" | head -3 | sed 's/^/      | /'; fail=1
        else echo "  ok    @reject $re"; fi
    done < <(directive_lines "$cmds" @reject)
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
    quilt_refusal_self_test; fail=$((fail + $?))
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

    echo "dev-server-smoke self-test: @reject (TODO.md 85.R-am, ruling 18)"
    warn='[10:00:08] [Server thread/WARN] (mcMMO/Settings) coreskills.yml: Mining.Enabled is true here but false in config/mcmmo/settings.toml; the TOML value is used and coreskills.yml is left as it is'
    printf '%s\n' 'mcmmo' '@expect Use /mcstats to view your skills' '@reject Mining\.Enabled is true here but false' > "$tmp/cmds.reject"
    case_ "an @reject that no line matches is PROVEN" 0 "$tmp/out.ok" "$tmp/cmds.reject" "${good[@]}"
    case_ "an @reject that a line matches FAILS" 1 "$tmp/out.ok" "$tmp/cmds.reject" "${good[@]}" "$warn"
    printf '%s\r\n' 'mcmmo' '@reject Mining\.Enabled is true here but false' > "$tmp/cmds.reject.crlf"
    case_ "a CRLF @reject still FAILS on its line" 1 "$tmp/out.ok" "$tmp/cmds.reject.crlf" "${good[@]}" "$warn"

    echo "dev-server-smoke self-test: @settings"
    schk() {  # name want-rc actual-rc
        if [[ "$2" == "$3" ]]; then echo "  PASS  $1 -> $3"; pass=$((pass+1)); else echo "  FAIL  $1 -> $3, wanted $2"; fail=$((fail+1)); fi
    }
    printf '%s\n' 'mcmmo' '@settings skills.mining_enabled = false' '@settings general.general_save_interval = 7' \
        '@settings skills.woodcutting_enabled = true' > "$tmp/cmds.set"
    got="$(settings_toml "$tmp/cmds.set")"; rc=$?
    want="$(printf '[skills]\n\tmining_enabled = false\n\twoodcutting_enabled = true\n[general]\n\tgeneral_save_interval = 7\n')"
    [[ "$rc" == 0 && "$got" == "$want" ]]; schk "@settings lines become one TOML section each, in first-seen order" 0 $?
    printf '%s\r\n' '@settings skills.mining_enabled = false' > "$tmp/cmds.set.crlf"
    got="$(settings_toml "$tmp/cmds.set.crlf")"
    [[ "$got" == "$(printf '[skills]\n\tmining_enabled = false\n')" ]]; schk "a CRLF @settings line leaves no CR in the TOML" 0 $?
    printf '%s\n' '@settings mining_enabled = false' > "$tmp/cmds.set.bad"
    settings_toml "$tmp/cmds.set.bad" >/dev/null 2>&1; schk "an @settings key with no section is refused" 2 $?
    printf '%s\n' '@settings skills.Mining = false' > "$tmp/cmds.set.bad"
    settings_toml "$tmp/cmds.set.bad" >/dev/null 2>&1; schk "an @settings key that is not a settings id is refused" 2 $?
    printf '%s\n' '@settings skills.mining_enabled =' > "$tmp/cmds.set.bad"
    settings_toml "$tmp/cmds.set.bad" >/dev/null 2>&1; schk "an @settings line with no value is refused" 2 $?
    settings_target "$REPO" run/fabric/26.3/server >/dev/null 2>&1; schk "the target under run/fabric/26.3/server is taken" 0 $?
    for bad in "" run/fabric/26.3 run/fabric/../x/server build/26.3/server run/paper/26.3/server /tmp/x; do
        settings_target "$REPO" "$bad" >/dev/null 2>&1; schk "the target under '$bad' is refused" 2 $?
    done
    settings_target "" run/fabric/26.3/server >/dev/null 2>&1; schk "an empty repo is refused" 2 $?
    # The round trip, both ways: an existing file comes back byte-equal; a file that was absent is gone again.
    mkdir -p "$tmp/rd/config/mcmmo"; printf '2\n' > "$tmp/rd/config/mcmmo/mcmmo-format.txt"
    printf '[skills]\n\tmining_enabled = true\n\t# the player kept a comment\n' > "$tmp/rd/config/mcmmo/settings.toml"
    cp "$tmp/rd/config/mcmmo/settings.toml" "$tmp/original.toml"
    settings_toml "$tmp/cmds.set" > "$tmp/want.toml"
    settings_apply "$tmp/rd/config/mcmmo/settings.toml" "$tmp/want.toml" "$tmp/kept" 2>/dev/null
    cmp -s "$tmp/want.toml" "$tmp/rd/config/mcmmo/settings.toml" && cmp -s "$tmp/original.toml" "$tmp/kept"
    schk "apply writes the check's TOML and keeps the original aside, byte-equal" 0 $?
    printf 'the server rewrote it\n' >> "$tmp/rd/config/mcmmo/settings.toml"
    settings_restore "$tmp/rd/config/mcmmo/settings.toml" "$tmp/kept" 2>/dev/null
    cmp -s "$tmp/original.toml" "$tmp/rd/config/mcmmo/settings.toml" && [[ ! -e "$tmp/kept" ]]
    schk "restore puts the original back byte-equal, whatever the run wrote" 0 $?
    rm -f "$tmp/rd/config/mcmmo/settings.toml"
    settings_apply "$tmp/rd/config/mcmmo/settings.toml" "$tmp/want.toml" "$tmp/kept" 2>/dev/null
    settings_restore "$tmp/rd/config/mcmmo/settings.toml" "$tmp/kept" 2>/dev/null
    [[ ! -e "$tmp/rd/config/mcmmo/settings.toml" && ! -e "$tmp/kept.absent" ]]; schk "with no file before, restore removes the one it wrote" 0 $?
    printf 'x\n' > "$tmp/rd/config/mcmmo/settings.toml"
    settings_restore "$tmp/rd/config/mcmmo/settings.toml" "$tmp/never-kept" 2>/dev/null; rc=$?
    [[ "$rc" == 2 && -f "$tmp/rd/config/mcmmo/settings.toml" ]]; schk "restore with nothing kept aside refuses and deletes nothing" 0 $?
    # A failed keep-aside writes nothing: the backup path is a directory, so the copy cannot land there.
    printf 'original\n' > "$tmp/rd/config/mcmmo/settings.toml"; mkdir -p "$tmp/kept-is-a-dir"
    settings_apply "$tmp/rd/config/mcmmo/settings.toml" "$tmp/want.toml" "$tmp/kept-is-a-dir" >/dev/null 2>&1; rc=$?
    [[ "$rc" == 2 && "$(cat "$tmp/rd/config/mcmmo/settings.toml")" == original ]]; schk "a failed keep-aside writes nothing (fail closed)" 0 $?
    # §90.A: a 1.x config/mcmmo (no marker) is refused with nothing written; an absent one is created marked.
    mkdir -p "$tmp/rd1x/config/mcmmo"; printf 'General: {}\n' > "$tmp/rd1x/config/mcmmo/config.yml"
    settings_apply "$tmp/rd1x/config/mcmmo/settings.toml" "$tmp/want.toml" "$tmp/kept1x" >/dev/null 2>&1; rc=$?
    [[ "$rc" == 2 && "$(ls -A "$tmp/rd1x/config/mcmmo")" == config.yml && ! -e "$tmp/kept1x" && ! -e "$tmp/kept1x.absent" ]]
    schk "a config/mcmmo holding 1.x data is refused and nothing is written" 0 $?
    settings_apply "$tmp/rdnew/config/mcmmo/settings.toml" "$tmp/want.toml" "$tmp/keptnew" 2>/dev/null
    [[ "$(head -1 "$tmp/rdnew/config/mcmmo/mcmmo-format.txt" 2>/dev/null)" == 2 ]] && cmp -s "$tmp/want.toml" "$tmp/rdnew/config/mcmmo/settings.toml"
    schk "an absent config/mcmmo is created with the 2.x marker and the check's TOML" 0 $?

    echo "dev-server-smoke self-test: the leaked server JVM (ruling 10)"
    repo_w='C:\Users\tyler\Repos\mcMMO-Singleplayer'
    {
        printf '100\t"C:\\jdk\\bin\\java.exe" -cp C:\\Users\\tyler\\Repos\\mcMMO-Singleplayer\\x Main\n'
        printf '200\t"C:\\jdk\\bin\\java.exe" org.gradle.launcher.daemon.bootstrap.GradleDaemon 9.6.0\n'
    } > "$tmp/before"
    {
        cat "$tmp/before"
        printf '300\t"C:\\jdk\\bin\\java.exe" -classpath "C:\\Users\\tyler\\Repos\\mcMMO-Singleplayer\\gradle\\wrapper\\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain runServer\n'
        printf '400\t"C:\\jdk\\bin\\java.exe" -Dfabric.dli.config=C:\\Users\\tyler\\Repos\\Other\\.gradle\\loom-cache\\launch.cfg Main\n'
        printf '450\t"C:\\jdk\\bin\\java.exe" -Dx=C:\\Users\\tyler\\Repos\\mcMMO-Singleplayer-old\\run Main\n'
        printf '460\t"C:\\jdk\\bin\\java.exe" -cp C:\\Users\\tyler\\Repos\\mcMMO-Singleplayer\\build worker.org.gradle.process.internal.worker.GradleWorkerMain\n'
        printf '500\t"C:\\jdk\\bin\\java.exe" -Dfabric.dli.config=c:/users/tyler/repos/mcmmo-singleplayer/.gradle/loom-cache/launch.cfg net.fabricmc.devlaunchinjector.Main\n'
    } > "$tmp/after"
    got="$(pick_ours "$tmp/before" "$tmp/after" "$repo_w" | paste -sd' ')"
    [[ "$got" == 500 ]]; schk "only the NEW, this-repo, non-Gradle JVM is picked (got '$got')" 0 $?
    printf '600\t"C:\\jdk\\bin\\java.exe" @C:\\Users\\tyler\\Repos\\mcMMO-Singleplayer\\neoforge\\build\\moddev\\server.args\n' >> "$tmp/after"
    got="$(pick_ours "$tmp/before" "$tmp/after" "$repo_w" | paste -sd' ')"
    [[ "$got" == "500 600" ]]; schk "two new ones are both reported (got '$got')" 0 $?
    got="$(pick_ours "$tmp/before" "$tmp/after" "" 2>/dev/null)"; rc=$?
    [[ "$rc" == 2 && -z "$got" ]]; schk "an empty repo filter picks NOTHING and refuses" 0 $?
    got="$(pick_ours "$tmp/after" "$tmp/after" "$repo_w")"
    [[ -z "$got" ]]; schk "nothing new since the before-list picks nothing" 0 $?
    for n_want in "0 none" "1 stop" "2 refuse" "5 refuse"; do
        [[ "$(leak_action "${n_want% *}")" == "${n_want#* }" ]]; schk "${n_want% *} alive -> ${n_want#* }" 0 $?
    done
    if grep -qE '^ *taskkill //PID "\$\{leaked\[0\]\}" //F' "$0" && ! grep -qE '^[^#]*(taskkill|pkill|killall)[^#]*(//IM|-f |java)' "$0"; then
        echo "  PASS  the run stops a leaked JVM by its PID only, never by image name"; pass=$((pass+1))
    else
        echo "  FAIL  the leaked-JVM stop is not by PID only"; fail=$((fail+1))
    fi

    # FLOOR on what RAN, not on what was declared: a case loop that skipped would otherwise read
    # as "0 failed" -- the vacuity this repo keeps catching (§75).
    total=$((pass+fail))
    echo "dev-server-smoke self-test: $pass passed, $fail failed ($total ran)"
    if (( total < 88 )); then echo "  FAIL  only $total cases ran; expected at least 88"; exit 1; fi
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

# @settings: the TOML this run boots with. Built and checked BEFORE anything is kept aside or written.
SETTINGS_TOML=""
SETTINGS_BACKUP="$WORK/settings.toml.before"
YAML_DIR="$REPO/$RUN_DIR/config/mcmmo"
if [[ -n "$COMMANDS_FILE" ]] && [[ -n "$(directive_lines "$COMMANDS_FILE" @settings)" ]]; then
    SETTINGS_TOML="$(settings_target "$REPO" "$RUN_DIR")" || exit 2
    settings_toml "$COMMANDS_FILE" > "$WORK/settings.toml.want" || exit 2
    yaml_snapshot "$YAML_DIR" "$WORK/yaml-before.sha256" || exit 2
    settings_apply "$SETTINGS_TOML" "$WORK/settings.toml.want" "$SETTINGS_BACKUP" || exit 2
    # Put back on ANY exit from here on, the verdict's included.
    trap 'settings_restore "$SETTINGS_TOML" "$SETTINGS_BACKUP" || echo "dev-server-smoke: ❌ settings.toml NOT restored; the original is at $SETTINGS_BACKUP" >&2' EXIT
fi

# The java processes before launch: the server JVM is the one that is new afterwards (ruling 10).
LEAK_CHECK=1
java_procs > "$WORK/java-before.txt" || { LEAK_CHECK=0; echo "dev-server-smoke: java processes cannot be listed here (no powershell.exe); a server JVM left alive after the run would go unseen" >&2; }
REPO_WIN="$REPO"
command -v cygpath >/dev/null 2>&1 && REPO_WIN="$(cygpath -w "$REPO")"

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

if (( up )) && (( LEAK_CHECK )); then
    # Evidence that the selector sees the live server: exactly one candidate is the expected answer.
    java_procs > "$WORK/java-running.txt" \
        && echo "dev-server-smoke: this run's server JVM: $(pick_ours "$WORK/java-before.txt" "$WORK/java-running.txt" "$REPO_WIN" | paste -sd' ') (want exactly one)" >&2
fi
if (( up )); then
    echo "$CANARY" >> "$CONSOLE"
    for _ in $(seq 1 30); do grep -qF "$CANARY" "$LOG" 2>/dev/null && break; sleep 1; done
    if [[ -n "$COMMANDS_FILE" ]]; then
        while IFS= read -r line || [[ -n "$line" ]]; do
            line="${line%"$CR"}"
            [[ -z "$line" || "$line" == \#* || "$line" == "@expect "* || "$line" == "@allow-error "* \
                || "$line" == "@reject "* || "$line" == "@settings "* ]] && continue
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
    echo "dev-server-smoke: Gradle has not exited 180s after 'stop'. The server JVM may still be running; the leak check" >&2
    echo "  below stops it if exactly one new JVM holds this repo's path, and otherwise names them. Never kill java by name." >&2
fi
reap

# A server JVM of this run still alive now is a leak (ruling 10): stop it if it is provably ours, else name them all.
LEAK_RC=0
if (( LEAK_CHECK )); then
    if java_procs > "$WORK/java-after.txt"; then
        mapfile -t leaked < <(pick_ours "$WORK/java-before.txt" "$WORK/java-after.txt" "$REPO_WIN")
        case "$(leak_action "${#leaked[@]}")" in
            none) ;;
            stop)
                echo "dev-server-smoke: ⚠️ this run's server JVM is still alive after the run; stopping it (Windows pid ${leaked[0]}):" >&2
                grep "^${leaked[0]}${TAB}" "$WORK/java-after.txt" | cut -f2 | cut -c1-300 | sed 's/^/  | /' >&2
                taskkill //PID "${leaked[0]}" //F >&2
                for _ in $(seq 1 15); do
                    java_procs | cut -f1 | grep -qx -- "${leaked[0]}" || break
                    sleep 1
                done
                if java_procs | cut -f1 | grep -qx -- "${leaked[0]}"; then
                    echo "dev-server-smoke: ❌ pid ${leaked[0]} is still alive; stop it yourself" >&2; LEAK_RC=2
                else
                    echo "dev-server-smoke: pid ${leaked[0]} stopped" >&2
                fi
                for _ in $(seq 1 60); do gradle_done && break; sleep 1; done ;;
            refuse)
                echo "dev-server-smoke: ❌ ${#leaked[@]} new java processes holding this repo's path are alive after the run; NONE stopped (another session may own some):" >&2
                for p in "${leaked[@]}"; do grep "^${p}${TAB}" "$WORK/java-after.txt" | cut -c1-300 | sed 's/^/  | /' >&2; done
                LEAK_RC=2 ;;
        esac
    else
        echo "dev-server-smoke: java processes could not be listed after the run; a leaked server JVM would go unseen" >&2
    fi
fi

echo "=== dev-server-smoke verdict ($LOADER, $TASK)"
smoke_verdict "$LOG" "$MARKER" "$OUT" "$CANARY" "$COMMANDS_FILE" "$INIT_RE" "$LOADER_RE"
rc=$?
if [[ -n "$SETTINGS_TOML" ]]; then
    yaml_unchanged "$YAML_DIR" "$WORK/yaml-before.sha256" || { (( rc == 0 )) && rc=1; }
fi
(( LEAK_RC == 2 && rc == 0 )) && rc=2
if (( rc == 2 )) && ! fresh_log; then
    echo "--- tail of $OUT:"; tail -25 "$OUT"
fi
case "$rc" in
    0) echo "=== ✅ dev-server-smoke PROVEN" ;;
    1) echo "=== ❌ dev-server-smoke FAILED (the mod) -- log: $LOG" ;;
    *) echo "=== ⚠️ dev-server-smoke proved NOTHING (environment) -- exit 2 is never a pass" ;;
esac
exit "$rc"
