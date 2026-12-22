# shellcheck shell=bash
# Per-node gradle.properties lookup for the Stonecutter build (TODO.md 85.D). SOURCE this; needs $REPO.
#
# A node is one Minecraft line, named after the version it compiles against (settings.gradle). Its
# values are gradle.properties keys written `<name>.<node>`; shared values stay unsuffixed. There is
# no minecraft_version key: the node's name IS the Minecraft version.
#
# MCMMO_NODE picks the node. Unset, it is the ACTIVE node: `stonecutter.active "<v>"` in
# stonecutter.gradle, the one the checked-in sources are written for.
#
# 🔴 Fail closed. A node settings.gradle does not declare is refused by require_node (exit 2 from the
# caller), never looked up: an unknown node finds no `<name>.<node>` key, and a lookup that then fell
# back to the unsuffixed key would quietly hand back another line's value.
#
# Branches (TODO.md 85.E): settings.gradle declares its nodes once per Stonecutter branch, in a
# `branch('<name>') { versions ... }` block. fabric's node compiles common's node of the same name, so the
# two MUST declare the same nodes, and declared_nodes refuses (prints nothing, returns 2) when they don't.
# A neoforge branch (TODO.md 85.G) compiles common's node the same way: it is optional, and when settings.gradle
# declares it, it must declare the same nodes too.

branch_nodes() {  # branch -> the nodes its branch('<branch>') block declares, one per line
    awk -v want="$1" '
        { sub(/\r$/, "") }
        match($0, /branch\([\047"][^\047"]+[\047"]\)/) {
            b = substr($0, RSTART + 8, RLENGTH - 10); cur = (b == want); next
        }
        cur && /^[[:space:]]*versions[[:space:]]/ { sub(/^[[:space:]]*versions[[:space:]]+/, ""); print }
        cur && /^[[:space:]]*}/ { cur = 0 }
    ' "$REPO/settings.gradle" | tr ',' '\n' | tr -d "'\" \t" | grep -v '^$'
}

declared_nodes() {  # every node settings.gradle declares, once each, one per line; 2 if branches disagree
    local common fabric neoforge
    common="$(branch_nodes common)"
    fabric="$(branch_nodes fabric)"
    if [[ -z "$common" || -z "$fabric" ]]; then
        echo "error: settings.gradle declares no nodes for branch('common') and branch('fabric') (TODO.md 85.E)" >&2
        return 2
    fi
    if [[ "$common" != "$fabric" ]]; then
        echo "error: settings.gradle's branches declare different nodes -- common: $(paste -sd' ' <<< "$common"), fabric: $(paste -sd' ' <<< "$fabric"). fabric's node compiles common's node of the same name, so they must match." >&2
        return 2
    fi
    if grep -qE "branch\([\"']neoforge[\"']\)" "$REPO/settings.gradle"; then
        neoforge="$(branch_nodes neoforge)"
        if [[ "$common" != "$neoforge" ]]; then
            echo "error: settings.gradle's branches declare different nodes -- common: $(paste -sd' ' <<< "$common"), neoforge: $(paste -sd' ' <<< "$neoforge"). neoforge's node compiles common's node of the same name, so they must match." >&2
            return 2
        fi
    fi
    printf '%s\n' "$common"
}

mcmmo_node() {  # the node in effect
    if [[ -n "${MCMMO_NODE:-}" ]]; then
        printf '%s\n' "$MCMMO_NODE"
    else
        sed -nE 's/^stonecutter\.active "([^"]+)".*/\1/p' "$REPO/stonecutter.gradle" | head -n1
    fi
}

require_node() {  # returns 0 if the node in effect is declared, else prints why and returns 2
    local n; n="$(mcmmo_node)"
    if [[ -z "$n" ]]; then
        echo "error: no node -- set MCMMO_NODE, or check stonecutter.gradle's stonecutter.active line" >&2
        return 2
    fi
    if ! declared_nodes | grep -qxF "$n"; then
        echo "error: node '$n' is not declared in settings.gradle (declared: $(declared_nodes | paste -sd' '))" >&2
        return 2
    fi
}

node_for_minecraft() {  # mc -> the declared node whose supported_minecraft_versions lists it; nothing and 1 if none
    local n
    while read -r n; do
        MCMMO_NODE="$n" prop supported_minecraft_versions | tr ',' '\n' | grep -qxF "$1" && { printf '%s\n' "$n"; return 0; }
    done < <(declared_nodes)
    return 1
}

prop() {  # key -> the node's value: `<key>.<node>`, else the shared `<key>`; whitespace (and CR) stripped
    local n v; n="$(mcmmo_node)"
    if [[ "$1" == minecraft_version ]]; then printf '%s\n' "$n"; return; fi
    v="$(grep -E "^$1\.${n//./\\.}=" "$REPO/gradle.properties" 2>/dev/null | head -n1 | cut -d= -f2- | tr -d '[:space:]')"
    [[ -n "$v" ]] || v="$(grep -E "^$1=" "$REPO/gradle.properties" 2>/dev/null | head -n1 | cut -d= -f2- | tr -d '[:space:]')"
    printf '%s\n' "$v"
}

quilt_unsupported_reason() {  # node -> its quilt_unsupported.<node> value, raw (CR stripped); empty when Quilt runs it
    grep -E "^quilt_unsupported\.${1//./\\.}=" "$REPO/gradle.properties" 2>/dev/null | head -n1 | cut -d= -f2- | tr -d '\r'
}

# TODO.md R-an: a node whose jar Quilt Loader cannot run says so in gradle.properties (quilt_unsupported.<node>=<dated
# reason>). A Quilt gate on it would only measure that refusal, so it is refused up front: exit 2, nothing proven,
# never a pass and never a silent skip. QuiltFloorTest fails the day Quilt could run it.
refuse_unsupported_quilt() {  # node -> 0 when Quilt runs it; else prints why and returns 2
    local r; r="$(quilt_unsupported_reason "$1")"
    [[ -z "$r" ]] && return 0
    echo "❌ REFUSED (exit 2, nothing proven): Quilt Loader cannot run node $1's jar -- gradle.properties quilt_unsupported.$1=$r (TODO.md R-an). Not a pass." >&2
    return 2
}

# The refusal, fed planted gradle.properties. Prints one line per case; returns the failure count.
quilt_refusal_self_test() {
    local tmp fails=0 rc
    tmp="$(mktemp -d)"
    printf '%s\n' 'quilt_unsupported.9.9.1=2026-12-22: no Quilt Loader provides fabricloader 0.20' 'loader_version.9.9=1' > "$tmp/gradle.properties"
    ( REPO="$tmp"; refuse_unsupported_quilt 9.9.1 ) 2>/dev/null; rc=$?
    if [[ $rc == 2 ]]; then echo "  PASS  quilt on a quilt_unsupported node -> refused (2)"; else echo "  FAIL  quilt on a quilt_unsupported node: rc $rc, want 2"; fails=$((fails+1)); fi
    ( REPO="$tmp"; refuse_unsupported_quilt 9.9 ) 2>/dev/null; rc=$?
    if [[ $rc == 0 ]]; then echo "  PASS  quilt on a node with no key -> allowed (0)"; else echo "  FAIL  quilt on a node with no key: rc $rc, want 0"; fails=$((fails+1)); fi
    ( REPO="$tmp"; refuse_unsupported_quilt 9.9.1.0 ) 2>/dev/null; rc=$?
    if [[ $rc == 0 ]]; then echo "  PASS  a longer node id is not matched by a prefix -> allowed (0)"; else echo "  FAIL  prefix match on 9.9.1.0: rc $rc"; fails=$((fails+1)); fi
    rm -rf "$tmp"
    return $fails
}
