# shellcheck shell=bash
# Staging Fabric API beside mcMMO for a real Fabric or Quilt run. SOURCE this. Moved from boot-check.sh (TODO.md
# 85.F F.3b; only the refusal's wording now names no one harness) so gate 3 and the client check stage the same jar
# the same way; boot-check.sh's
# "fabric-api: cache, then download, then REFUSE" comment says why it refuses instead of warning (TODO §12.2).
#
#   stage_fabric_api 0.161.0+26.3 "$WORK/mods" 26.3 "$HOME/.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api"
#
# Returns 2 (nothing proven) when the jar can be had from neither the Gradle cache nor maven.fabricmc.net. A failed
# download leaves no partial jar in <mods dir>.

# stage_fabric_api <coordinate> <mods dir> <mc> <gradle cache root>
stage_fabric_api() {
    local FAPI="$1" mods="$2" MC="$3" FAPI_CACHE_ROOT="$4" FAPI_CACHE_DIR FAPI_URL FAPI_JAR
    FAPI_CACHE_DIR="$FAPI_CACHE_ROOT/$FAPI"
    FAPI_URL="https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/${FAPI}/fabric-api-${FAPI}.jar"
    FAPI_JAR="$(find "$FAPI_CACHE_DIR" -name "fabric-api-${FAPI}.jar" 2>/dev/null | head -1)"

    if [[ -n "$FAPI_JAR" ]]; then
        cp "$FAPI_JAR" "$mods/" || { echo "error: could not copy $FAPI_JAR" >&2; return 2; }
        echo "=== fabric-api $FAPI staged from the Gradle cache"
    else
        # The `+` in the coordinate is literal in a Maven path and needs no escaping (verified
        # 2026-08-17: 0.106.1+1.21.2 and 0.114.1+1.21.3 both return 200).
        echo "=== fabric-api $FAPI is not in the Gradle cache; fetching $FAPI_URL"
        if curl -fsS --max-time 300 -o "$mods/fabric-api-${FAPI}.jar" "$FAPI_URL"; then
            echo "=== fabric-api $FAPI staged from maven.fabricmc.net"
        else
            rm -f "$mods/fabric-api-${FAPI}.jar"
            {
                echo "❌ ENVIRONMENT: could not stage fabric-api ${FAPI} for MC ${MC}."
                echo "   cache: $FAPI_CACHE_DIR"
                echo "   url  : $FAPI_URL"
                echo "   Refusing to run without it. A missing dependency and a broken mod BOTH fail the same"
                echo "   way, and telling those apart is the harness's whole job."
                echo "   Fix: pass the right coordinate as the [fabricapi] argument, or build once against this MC version."
            } >&2
            return 2
        fi
    fi
}
