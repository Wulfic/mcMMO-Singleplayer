# shellcheck shell=bash
# Staging Forge Config API Port beside mcMMO for a real Fabric, Quilt or Forge run (TODO.md 85.R-am, M24 point G).
# SOURCE this. mcMMO's settings.toml is a NeoForge ModConfigSpec: NeoForge has it natively, every other loader needs
# FCAP, a REQUIRED separate install that mcMMO's metadata declares. A real-install gate that leaves it out proves a
# load failure, not the mod, so every such gate stages it, from this one table.
#
#   stage_fcap fabric 26.3.1 "$WORK/mods" "$REPO/run/real/fcap"     # fabric | quilt | forge | neoforge
#
# The file is Modrinth's (version_type release), SHA-1 checked against the table below before it is copied, and kept in
# <cache dir> (under run/, gitignored) so a re-run does not download it again. A cached file is re-checked every time.
#
# MCMMO_NO_FCAP=1 is the CONTROL: nothing is staged and it says so, so the same run must then FAIL at load on mcMMO's
# own declared dependency. A control that passes means the dependency is not declared, or not enforced.
#
# Returns 2 (nothing proven) for an unknown loader or pin, a failed download, or a SHA-1 mismatch. A bad or partial
# file never reaches <mods dir> and never stays in the cache.

# loader pin sha1 url, read from api.modrinth.com/v2/project/forge-config-api-port/version on 2026-11-02 (all release;
# the 26.4.4 rows 2026-12-22, TODO.md §103).
# Quilt runs the Fabric jar. The pins are gradle.properties' fcap_version.<node>.
FCAP_TABLE='
fabric 26.1.5 82e4deaa210b75d3b51a268769ad24cc85796235 https://cdn.modrinth.com/data/ohNO6lps/versions/jUe0ucoE/ForgeConfigAPIPort-v26.1.5-mc26.1.x-Fabric.jar
fabric 26.2.1 a4083de0d8e0c19b993d21f7a576216efb5ceb23 https://cdn.modrinth.com/data/ohNO6lps/versions/rSd3GiG8/ForgeConfigAPIPort-v26.2.1-mc26.2.x-Fabric.jar
fabric 26.3.1 a0d802d2cb010a5054c72f1ccf248433b6e0bafb https://cdn.modrinth.com/data/ohNO6lps/versions/JpKvrr9J/ForgeConfigAPIPort-v26.3.1-mc26.3.x-Fabric.jar
forge 26.1.5 7e4e7457885ef231a7d8789b97555d41ff6f0c92 https://cdn.modrinth.com/data/ohNO6lps/versions/i7zweACx/ForgeConfigAPIPort-v26.1.5-mc26.1.x-Forge.jar
forge 26.2.1 db3767bb5d0408bb6ce2cd11e3fef08b0bb8572b https://cdn.modrinth.com/data/ohNO6lps/versions/ImT7xcIV/ForgeConfigAPIPort-v26.2.1-mc26.2.x-Forge.jar
forge 26.3.1 9c5f71072e3ce55b29ca7a89aa7c7572d1d7ad08 https://cdn.modrinth.com/data/ohNO6lps/versions/8ihfEzf3/ForgeConfigAPIPort-v26.3.1-mc26.3.x-Forge.jar
fabric 26.4.4 f69c01b13ce4cdc1d128e1fbbeaa21cf86ea5bf3 https://cdn.modrinth.com/data/ohNO6lps/versions/m3XFVcWH/forgeconfigapiport-v26.4.4-mc26.4.x%2Bfabric.jar
forge 26.4.4 7c7c300922711885e7a5694cd458421f5cb9b6b1 https://cdn.modrinth.com/data/ohNO6lps/versions/bxe8AjzV/forgeconfigapiport-v26.4.4-mc26.4.x%2Bforge.jar
'

# fcap_row <jar loader> <pin>: prints "<sha1> <url>", or returns 1 when the table has no such row.
fcap_row() {
    local loader="$1" pin="$2" row
    row="$(printf '%s\n' "$FCAP_TABLE" | awk -v l="$loader" -v p="$pin" '$1 == l && $2 == p { print $3, $4 }')"
    [[ -n "$row" ]] || return 1
    printf '%s\n' "$row"
}

# fcap_sha1_ok <file> <sha1>
fcap_sha1_ok() {
    [[ -f "$1" ]] && [[ "$(sha1sum "$1" | cut -d' ' -f1)" == "$2" ]]
}

# stage_fcap <loader> <pin> <mods dir> <cache dir>
stage_fcap() {
    local loader="$1" pin="$2" mods="$3" cache="$4" jar_loader row sha url name cached
    if [[ "${MCMMO_NO_FCAP:-}" == "1" ]]; then
        echo "=== CONTROL (MCMMO_NO_FCAP=1): Forge Config API Port NOT staged; this run must fail at load"
        return 0
    fi
    case "$loader" in
        neoforge) echo "=== Forge Config API Port: not staged on NeoForge (ModConfigSpec is native)"; return 0 ;;
        fabric | quilt) jar_loader=fabric ;;
        forge) jar_loader=forge ;;
        *) echo "❌ ENVIRONMENT: stage_fcap: unknown loader '$loader'" >&2; return 2 ;;
    esac
    if ! row="$(fcap_row "$jar_loader" "$pin")"; then
        echo "❌ ENVIRONMENT: no Forge Config API Port row for $jar_loader $pin in scripts/lib/fcap.sh." >&2
        echo "   Add it from api.modrinth.com (version_type release, its sha1), or fix fcap_version." >&2
        return 2
    fi
    sha="${row%% *}"
    url="${row#* }"
    name="${url##*/}"
    cached="$cache/$name"
    mkdir -p "$cache" || { echo "❌ ENVIRONMENT: could not create $cache" >&2; return 2; }
    if ! fcap_sha1_ok "$cached" "$sha"; then
        rm -f "$cached"
        echo "=== Forge Config API Port $jar_loader $pin: fetching $url"
        if ! curl -fsS --max-time 300 -o "$cached.part" "$url"; then
            rm -f "$cached.part"
            echo "❌ ENVIRONMENT: could not download $url" >&2
            return 2
        fi
        if ! fcap_sha1_ok "$cached.part" "$sha"; then
            echo "❌ ENVIRONMENT: $name has SHA-1 $(sha1sum "$cached.part" | cut -d' ' -f1), the table says $sha. Refused." >&2
            rm -f "$cached.part"
            return 2
        fi
        mv "$cached.part" "$cached" || { echo "❌ ENVIRONMENT: could not move $cached.part" >&2; return 2; }
    fi
    cp "$cached" "$mods/" || { echo "❌ ENVIRONMENT: could not copy $cached to $mods" >&2; return 2; }
    echo "=== Forge Config API Port $jar_loader $pin staged ($name, SHA-1 $sha)"
}

# fcap_self_test: the refusals and the table, with no network. Prints one line per case, returns the failure count.
fcap_self_test() {
    local fails=0 tmp out
    tmp="$(mktemp -d)"
    check() {  # name expected-rc actual-rc
        if [[ "$2" == "$3" ]]; then echo "  ok   $1"; else echo "  FAIL $1 (expected rc $2, got $3)"; fails=$((fails + 1)); fi
    }
    local l p
    for l in fabric forge; do
        for p in 26.1.5 26.2.1 26.3.1 26.4.4; do
            fcap_row "$l" "$p" > /dev/null; check "table has $l $p" 0 $?
        done
    done
    fcap_row neoforge 26.3.1 > /dev/null; check "no neoforge row (native)" 1 $?
    mkdir -p "$tmp/mods" "$tmp/cache"
    stage_fcap fabric 9.9.9 "$tmp/mods" "$tmp/cache" > /dev/null 2>&1; check "unknown pin refused" 2 $?
    stage_fcap paper 26.3.1 "$tmp/mods" "$tmp/cache" > /dev/null 2>&1; check "unknown loader refused" 2 $?
    stage_fcap neoforge 26.3.1 "$tmp/mods" "$tmp/cache" > /dev/null 2>&1; check "neoforge stages nothing" 0 $?
    MCMMO_NO_FCAP=1 stage_fcap fabric 26.3.1 "$tmp/mods" "$tmp/cache" > /dev/null 2>&1; check "control stages nothing" 0 $?
    out="$(ls -A "$tmp/mods")"; [[ -z "$out" ]]; check "mods dir still empty" 0 $?
    printf 'not the jar' > "$tmp/x"; fcap_sha1_ok "$tmp/x" a0d802d2cb010a5054c72f1ccf248433b6e0bafb; check "wrong bytes fail the SHA-1" 1 $?

    # The cache path, offline: a planted row in a local table whose URL cannot be fetched, so only the cache can serve it.
    local planted_sha
    printf 'planted fcap jar' > "$tmp/cache/planted.jar"
    planted_sha="$(sha1sum "$tmp/cache/planted.jar" | cut -d' ' -f1)"
    FCAP_TABLE="fabric 0.0.1 $planted_sha https://invalid.invalid/planted.jar" \
        stage_fcap quilt 0.0.1 "$tmp/mods" "$tmp/cache" > /dev/null 2>&1; check "a good cached file is staged (quilt -> fabric row)" 0 $?
    [[ -f "$tmp/mods/planted.jar" ]]; check "...into the mods dir" 0 $?
    rm -f "$tmp/mods/planted.jar"
    printf 'tampered' > "$tmp/cache/planted.jar"
    FCAP_TABLE="fabric 0.0.1 $planted_sha https://invalid.invalid/planted.jar" \
        stage_fcap fabric 0.0.1 "$tmp/mods" "$tmp/cache" > /dev/null 2>&1; check "a tampered cached file with no download is refused" 2 $?
    [[ ! -e "$tmp/mods/planted.jar" && ! -e "$tmp/cache/planted.jar" ]]; check "...and reaches neither mods nor the cache" 0 $?

    # Every pin the build declares has a row for both jars that need one.
    if [[ -n "${REPO:-}" && -f "$REPO/gradle.properties" ]]; then
        local pins
        pins="$(sed -n 's/^fcap_version\.[^=]*=\([^[:space:]]*\).*/\1/p' "$REPO/gradle.properties" | tr -d '\r')"
        [[ -n "$pins" ]]; check "gradle.properties declares fcap_version pins" 0 $?
        for p in $pins; do
            fcap_row fabric "$p" > /dev/null && fcap_row forge "$p" > /dev/null; check "pin $p has a fabric and a forge row" 0 $?
        done
    else
        echo "  FAIL no \$REPO/gradle.properties to read the pins from"; fails=$((fails + 1))
    fi
    rm -rf "$tmp"
    return "$fails"
}
