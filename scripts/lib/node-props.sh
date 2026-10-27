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

declared_nodes() {  # every node settings.gradle declares, one per line
    sed -nE "s/^[[:space:]]*versions[[:space:]]+(.*)$/\1/p" "$REPO/settings.gradle" \
        | tr ',' '\n' | tr -d "'\" \t\r" | grep -v '^$'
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

prop() {  # key -> the node's value: `<key>.<node>`, else the shared `<key>`; whitespace (and CR) stripped
    local n v; n="$(mcmmo_node)"
    if [[ "$1" == minecraft_version ]]; then printf '%s\n' "$n"; return; fi
    v="$(grep -E "^$1\.${n//./\\.}=" "$REPO/gradle.properties" 2>/dev/null | head -n1 | cut -d= -f2- | tr -d '[:space:]')"
    [[ -n "$v" ]] || v="$(grep -E "^$1=" "$REPO/gradle.properties" 2>/dev/null | head -n1 | cut -d= -f2- | tr -d '[:space:]')"
    printf '%s\n' "$v"
}
