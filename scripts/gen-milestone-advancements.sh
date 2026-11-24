#!/usr/bin/env bash
# Generate the bundled milestone advancement datapack JSON that powers the optional
# "Advancement Plaques" support. Each file is a vanilla advancement with an `impossible`
# trigger, granted programmatically by PlatformPlayer#grantMilestoneAdvancement at the moment a
# milestone is reached (see com.gmail.nossr50.util.skills.Milestones).
#
# This is the single source of truth for the *presentation* (icon / title / frame) of each
# plaque. The set of ids the runtime can grant lives in Milestones.java; the drift-guard test
# MilestoneAdvancementResourcesTest asserts that the two agree in BOTH directions — every
# grantable id has a file, and every file is grantable.
#
# Re-run after changing the skill list, the sub-skill list, the tiers, or any plaque text:
#   scripts/gen-milestone-advancements.sh
#
# ---------------------------------------------------------------------------------------------
# WHAT THE PLAYER ACTUALLY SEES  (bytecode-verified against 1.21.11, do not "improve" on memory)
#
#   net.minecraft.client.toast.AdvancementToast#draw reads exactly three things:
#       display.getFrame().getToastText()   -- "Advancement Made!" / "Goal Reached!" /
#                                              "Challenge Complete!", picked by `frame`
#       display.getTitle()                  -- run through TextRenderer#wrapLines, so it may wrap
#                                              to a second line but no further
#       display.getIcon()
#
#   It never calls getDescription(). The description is therefore visible ONLY in the advancement
#   GUI tab, which is why root.json below carries a `display` (a root without one renders no tab
#   at all, and every description in this datapack would render nowhere).
#
#   Consequence for authoring: the TITLE is the only thing a toast can use to say what happened.
#   Keep titles specific and short; put the detail in the description for the tab.
#
#   `frame` is also the escalation knob -- it changes the toast's banner text AND its sound, so
#   the ladder below climbs task -> goal -> challenge rather than repainting the same toast.
#
# VISIBILITY (net.minecraft.advancement.AdvancementDisplays): a node shows when it is complete, or
# when a descendant is. Milestones are `hidden: true` so unearned ones stay out of the tab; the
# root and the per-skill hubs are never granted at all and surface automatically once something
# beneath them is earned. That makes the tab a trophy case rather than a checklist.
# ---------------------------------------------------------------------------------------------
#
# 1.21 datapack folders are singular ("advancement"); the icon uses the 1.21 ItemStack codec
# ({"id": "..."}).
#
# TEXT (TODO.md §93 L3): every title and description is {"translate": <key>, "fallback": <English>}, and its parts
# (the skill's name, the role, the sub-skill's name) are `with` arguments built the same way, so the client reads
# them in its own language from assets/mcmmo/lang/<code>.json, and a client without mcMMO's assets renders the
# fallbacks: the English, never a raw key. The English is READ from locale_en_US.properties (the mcmmo.advancement.*
# keys, and the Overhaul.Name / SubSkill names for the derived mcmmo.skill.* / mcmmo.subskill.* keys); a missing key
# aborts. After changing any of those strings, run this AND `./gradlew :common:26.3:clientLang --args=--write`.
# MilestoneAdvancementTranslationTest holds every fallback to en_us.json.

set -euo pipefail

# The carriage return, held in a variable rather than written as $'\r' at each use site.
# NOT style: an unquoted $'\r' re-lexes to an EMPTY word inside a command substitution, so
# ${line%$'\r'} strips nothing at all the moment the expansion is moved into a $( ) -- same
# syntax, same exit status, no error, and the CR survives. Measured: top level 73746f70,
# nested 73746f70 0d. This form is correct in BOTH positions, so the strip survives being
# refactored. ShellCrStripHazardTest refuses the bare form anywhere under scripts/.
# (Only CR re-lexes away; $'\t' survives it, which is why ci-watch.sh is deliberately
# untouched.)
CR=$(printf '\r')

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
# The Stonecutter branch `common` holds every loader-free source and resource (TODO.md 85.E).
ROOT="$REPO_ROOT/common/src/main/resources/data/mcmmo/advancement/milestone"
LOCALE="$REPO_ROOT/common/src/main/resources/com/gmail/nossr50/locale/locale_en_US.properties"
SUBSKILL_ENUM="$REPO_ROOT/common/src/main/java/com/gmail/nossr50/datatypes/skills/SubSkillType.java"

for required in "$LOCALE" "$SUBSKILL_ENUM"; do
    [[ -f "$required" ]] || { echo "error: missing required source file: $required" >&2; exit 1; }
done

# Thematic vanilla icon per skill (lowercase enum name -> minecraft item id).
declare -A ICON=(
    # No [agility] row: the skill was retired 2026-08-17. This table is hand-maintained rather than
    # derived from PrimarySkillType.values(), and the script rm -rf's its output directory before
    # regenerating -- so a row left here for a deleted skill silently RE-CREATES its whole
    # advancement tree on the next run. Deleting the JSONs is only half the job.
    [alchemy]=brewing_stand
    [archery]=bow
    [axes]=diamond_axe
    # The food, not the appliance. Smelting already holds the furnace family (blast_furnace), and a
    # smoker or campfire icon would put the two skills in the same visual bucket when the whole
    # point of the boundary is that ore pays one and food pays the other. A steak is also the
    # skill's own headline example.
    [cooking]=cooked_beef
    [crossbows]=crossbow
    [excavation]=diamond_shovel
    [fishing]=fishing_rod
    [flying]=elytra
    [herbalism]=wheat
    # A trophy taken off something you killed, which is exactly what the skill's horizontal axis is.
    # Not a weapon: Hunter is deliberately weapon-agnostic (the bonus keys off WHAT you are hitting,
    # not what you are holding), so any sword or bow icon would say the opposite of the design.
    [hunter]=skeleton_skull
    # Not wheat (Herbalism has it) and not an egg -- egg laying is a passive timer this skill
    # deliberately refuses to pay for. A lead is the tool for handling livestock generally, which is
    # what the skill is, rather than any one of its six verbs.
    [husbandry]=lead
    [maces]=mace
    [mining]=diamond_pickaxe
    [parkour]=leather_boots
    [repair]=anvil
    [salvage]=grindstone
    [smelting]=blast_furnace
    [spears]=pointed_dripstone
    # A sculk sensor is the game's own "something moved" detector, and sneaking is how you beat it.
    [stealth]=sculk_sensor
    [swimming]=heart_of_the_sea
    [swords]=diamond_sword
    [taming]=bone
    [tridents]=trident
    [unarmed]=iron_ingot
    # Not any armour piece: the skill is about NOT wearing one. A turtle helmet is the closest
    # vanilla gets to "protection that is part of you".
    [unarmored]=turtle_scute
    [woodcutting]=oak_log
)

# Skill level tiers. MUST match Milestones.TIER_KEYS / TIER_THRESHOLDS, in order.
TIER_KEYS=(apprentice adept expert master grandmaster)
declare -A TIER_THRESHOLD=(
    [apprentice]=100
    [adept]=250
    [expert]=500
    [master]=750
    [grandmaster]=1000
)
# Escalating frame (banner text + sound) and title colour, so the ladder feels like a ladder.
declare -A TIER_FRAME=(
    [apprentice]=task
    [adept]=task
    [expert]=goal
    [master]=goal
    [grandmaster]=challenge
)
declare -A TIER_COLOR=(
    [apprentice]=white
    [adept]=green
    [expert]=aqua
    [master]=gold
    [grandmaster]=light_purple
)

# Power-level tiers (must match Milestones.POWER_TIERS) and their icons. The roles, the tier names and the
# power standings are the mcmmo.advancement.* keys of locale_en_US.properties (TODO.md §93 L3), with their reasons.
POWER_TIERS=(500 1000 2000 3500 5000 10000)
declare -A POWER_ICON=(
    [500]=iron_ingot
    [1000]=gold_ingot
    [2000]=diamond
    [3500]=emerald
    [5000]=netherite_ingot
    [10000]=nether_star
)

# --- helpers ---------------------------------------------------------------------------------

# NOTE ON SPEED: every helper below is pure bash on purpose. Git Bash on Windows spawns processes
# at roughly 100 ms apiece, and this script writes ~380 files -- one `sed` per string plus a
# `mkdir` per file put the original at over two minutes. Parameter expansion and a single
# pre-read of the locale keep it under a second. Do not reintroduce sed/tr/dirname in these loops.

# JSON-escape a string for embedding in a "..." literal (backslash and quote only -- all text here
# is plain ASCII prose). Sets the global `ESCAPED` rather than echoing, to avoid a subshell.
json_escape() {
    ESCAPED="${1//\\/\\\\}"
    ESCAPED="${ESCAPED//\"/\\\"}"
}

# The advancement-tab background, written on the ROOT and on nothing else.
#
# 🔴 GitHub #20: without it Minecraft 26.3 cannot create OR join a world. 26.3's
# Advancement.validate (bytecode-read) refuses BOTH halves of this rule at registry load:
#     no parent + a display + no background  -> "Visible advancement roots must have background"
#     a parent  + a background               -> "Only advancement roots can have background"
# ⚠️ "Visible" means HAS A DISPLAY. It does not read `hidden`, so a hidden root would fail the same
# way. One bad file fails the whole advancement registry, and with it the world load.
# Older versions accept the key and simply use it, so this one value is correct on every live band.
# The format is a texture id WITHOUT `textures/` or `.png` -- vanilla's own story/root.json writes
# exactly this on 1.21.11, 26.1.2, 26.2 and 26.3.
ROOT_BACKGROUND="minecraft:gui/advancements/backgrounds/stone"

# need <key>: the English value of <key> in locale_en_US.properties, into the global `VALUE`. A missing key aborts:
# a plaque must never ship with a key the client cannot read and a fallback nobody wrote.
need() {
    if [[ -z "${LOCALE_STRINGS[$1]+x}" ]]; then
        echo "error: no locale entry '$1' in locale_en_US.properties" >&2
        exit 1
    fi
    VALUE="${LOCALE_STRINGS[$1]}"
}

# name_part <client key> <server key>: a `with` argument naming something (a skill, a role, a sub-skill), as one line
# of JSON into the global `PART`. Its English is <server key>'s; for a role the two keys are the same.
name_part() {
    need "$2"
    json_escape "$VALUE"
    PART="{\"translate\": \"$1\", \"fallback\": \"$ESCAPED\"}"
}

# number_part <n>: a plain-text `with` argument (a level, a rank count), into the global `PART`.
number_part() {
    PART="{\"text\": \"$1\"}"
}

# component <key> [<part>...]: the body lines of a title or description, into the global `COMPONENT`: the key, its
# English as the fallback, and the parts as `with` arguments. write_adv adds the colour after them.
component() {
    local key="$1"
    shift
    need "$key"
    json_escape "$VALUE"
    COMPONENT="      \"translate\": \"$key\",
      \"fallback\": \"$ESCAPED\","
    if (( $# > 0 )); then
        COMPONENT+="
      \"with\": ["
        local first=1 arg
        for arg in "$@"; do
            (( first )) || COMPONENT+=","
            first=0
            COMPONENT+="
        $arg"
        done
        COMPONENT+="
      ],"
    fi
}

# write_adv <outfile> <parent-path|""> <icon> <frame> <color> <title body> <desc body> <hidden> <show_toast>
# The two bodies come from `component`. An empty <parent-path> writes a root (no `parent` key, and the one
# `background`). The containing directory must already exist (see the bulk mkdir in the generate section).
write_adv() {
    local outfile="$1" parent="$2" icon="$3" frame="$4" color="$5"
    local title="$6" desc="$7" hidden="$8" toast="$9"

    {
        printf '{\n'
        if [[ -n "$parent" ]]; then
            printf '  "parent": "mcmmo:milestone/%s",\n' "$parent"
        fi
        printf '  "display": {\n'
        if [[ -z "$parent" ]]; then
            printf '    "background": "%s",\n' "$ROOT_BACKGROUND"
        fi
        printf '    "icon": {\n'
        printf '      "id": "minecraft:%s"\n' "$icon"
        printf '    },\n'
        printf '    "title": {\n'
        printf '%s\n' "$title"
        printf '      "color": "%s",\n' "$color"
        printf '      "bold": true\n'
        printf '    },\n'
        printf '    "description": {\n'
        printf '%s\n' "$desc"
        printf '      "color": "yellow"\n'
        printf '    },\n'
        printf '    "frame": "%s",\n' "$frame"
        printf '    "show_toast": %s,\n' "$toast"
        printf '    "announce_to_chat": false,\n'
        printf '    "hidden": %s\n' "$hidden"
        printf '  },\n'
        printf '  "criteria": {\n'
        printf '    "milestone": {\n'
        printf '      "trigger": "minecraft:impossible"\n'
        printf '    }\n'
        printf '  },\n'
        printf '  "requirements": [\n'
        printf '    [\n'
        printf '      "milestone"\n'
        printf '    ]\n'
        printf '  ]\n'
        printf '}\n'
    } > "$outfile"
}

# The whole locale file, read once into key -> value. Re-grepping it per sub-skill was ~93 process
# spawns for data that never changes.
#
# ⚠️ The trailing-CR strip is load-bearing, not defensive tidiness. locale_en_US.properties is stored
# with CRLF endings, so on a Windows checkout every value read here ends in a literal carriage
# return -- which this script then embeds INSIDE a JSON string, producing titles like
# "Skull Splitter\r Unlocked". Nothing catches that: the JSON stays valid, the drift-guard test only
# compares advancement *ids*, and the damage is only visible on a toast in game. Every one of the
# 340 generated files is affected, so running the generator on Windows silently rewrites the whole
# datapack. Strip it at the single point where the file is read.
declare -A LOCALE_STRINGS=()
while IFS= read -r line || [[ -n "$line" ]]; do
    line="${line%"$CR"}"
    [[ "$line" == *=* ]] || continue
    [[ "$line" == \#* ]] && continue
    LOCALE_STRINGS["${line%%=*}"]="${line#*=}"
done < "$LOCALE"

# SubSkillType enum constant -> the locale key of its display name, into the global `ABILITY_KEY`.
#
# Mirrors SubSkillType#getConfigName: strip everything up to and including the FIRST underscore
# (that prefix is the parent skill), then CamelCase the rest. The locale key is
#   <Parent>.SubSkill.<CamelCase>.Name
# Looking the name up here rather than duplicating it means a renamed ability cannot silently keep
# an outdated plaque title -- a missing key aborts generation instead.
subskill_display_name() {
    local enum_name="$1"
    local parent="${enum_name%%_*}"
    local remainder="${enum_name#*_}"

    # Substring and case conversion cannot be combined in one expansion (`${part:1,,}` parses the
    # `,,` as arithmetic and fails), so each tail is lowered on its own line.
    local camel="" part tail
    local IFS='_'
    for part in $remainder; do
        tail="${part:1}"
        camel+="${part:0:1}${tail,,}"
    done
    unset IFS

    tail="${parent:1}"
    local key="${parent:0:1}${tail,,}.SubSkill.${camel}.Name"
    if [[ -z "${LOCALE_STRINGS[$key]+x}" ]]; then
        echo "error: no locale entry '${key}' for sub-skill ${enum_name}" >&2
        echo "       (add it to locale_en_US.properties, or fix the enum name)" >&2
        exit 1
    fi
    ABILITY_KEY="$key"
}

# --- generate --------------------------------------------------------------------------------

# The sub-skill roster, read once: "ENUM_NAME rank_count" per line, straight off the enum
# declaration so a new sub-skill cannot be forgotten here.
mapfile -t SUBSKILLS < <(sed -n 's/^    \([A-Z][A-Z_]*\)(\([0-9]\+\)).*/\1 \2/p' "$SUBSKILL_ENUM")
if (( ${#SUBSKILLS[@]} == 0 )); then
    echo "error: parsed zero sub-skills out of $SUBSKILL_ENUM -- has the enum format changed?" >&2
    exit 1
fi

# Clean and recreate so removed skills/tiers/sub-skills don't leave orphan files behind.
rm -rf "$ROOT"

# Every directory up front, in two calls rather than one mkdir per file.
dirs=("$ROOT/skill" "$ROOT/maxed" "$ROOT/power")
for skill in "${!ICON[@]}"; do
    dirs+=("$ROOT/level/$skill")
done
for entry in "${SUBSKILLS[@]}"; do
    enum_name="${entry%% *}"
    dirs+=("$ROOT/rank/${enum_name,,}")
done
mkdir -p "${dirs[@]}"

count=0

# The tab itself. Never granted -- it surfaces the moment any milestone beneath it is earned, and
# `show_toast: false` keeps that from popping a toast of its own.
component mcmmo.advancement.root.title; title="$COMPONENT"
component mcmmo.advancement.root.description; desc="$COMPONENT"
write_adv "$ROOT/root.json" "" nether_star task gold "$title" "$desc" false false
count=$((count + 1))

for skill in "${!ICON[@]}"; do
    icon="${ICON[$skill]}"
    name_part "mcmmo.skill.$skill" "Overhaul.Name.${skill^}"; skill_part="$PART"
    name_part "mcmmo.advancement.role.$skill" "mcmmo.advancement.role.$skill"; role_part="$PART"

    # Per-skill hub, so the tab is one readable branch per skill instead of one 300-wide row.
    # Never granted; visible once any of its children is earned. Its title is the skill's own name.
    need "Overhaul.Name.${skill^}"
    json_escape "$VALUE"
    title="      \"translate\": \"mcmmo.skill.$skill\",
      \"fallback\": \"$ESCAPED\","
    component mcmmo.advancement.skill.description "$skill_part"; desc="$COMPONENT"
    write_adv "$ROOT/skill/$skill.json" "root" "$icon" task white "$title" "$desc" false false
    count=$((count + 1))

    for tier in "${TIER_KEYS[@]}"; do
        threshold="${TIER_THRESHOLD[$tier]}"
        if [[ "$tier" == "${TIER_KEYS[0]}" ]]; then
            # The first tier is a floor rather than a gate (a configured Level_Interval below 100
            # can fire it earlier), so it must not claim a level it cannot promise.
            component mcmmo.advancement.level.first.description "$skill_part"
        else
            number_part "$threshold"
            component mcmmo.advancement.level.reached.description "$skill_part" "$PART"
        fi
        desc="$COMPONENT"
        component "mcmmo.advancement.level.$tier" "$role_part"; title="$COMPONENT"
        write_adv "$ROOT/level/$skill/$tier.json" "skill/$skill" "$icon" \
            "${TIER_FRAME[$tier]}" "${TIER_COLOR[$tier]}" "$title" "$desc" true true
        count=$((count + 1))
    done

    component mcmmo.advancement.maxed.title "$role_part"; title="$COMPONENT"
    component mcmmo.advancement.maxed.description "$skill_part"; desc="$COMPONENT"
    write_adv "$ROOT/maxed/$skill.json" "skill/$skill" "$icon" challenge light_purple "$title" "$desc" true true
    count=$((count + 1))
done

# Rank plaques: one pair per sub-skill, titled with the ability's real name.
for entry in "${SUBSKILLS[@]}"; do
    enum_name="${entry%% *}"
    num_ranks="${entry##* }"
    parent_skill="${enum_name%%_*}"
    parent_skill="${parent_skill,,}"
    if [[ -z "${ICON[$parent_skill]+x}" ]]; then
        echo "error: sub-skill ${enum_name} has parent '${parent_skill}', which is not a known skill" >&2
        exit 1
    fi
    icon="${ICON[$parent_skill]}"
    subskill_display_name "$enum_name"   # -> $ABILITY_KEY
    key="${enum_name,,}"
    name_part "mcmmo.subskill.$key" "$ABILITY_KEY"; ability_part="$PART"

    component mcmmo.advancement.rank.unlocked.title "$ability_part"; title="$COMPONENT"
    component mcmmo.advancement.rank.unlocked.description "$ability_part"; desc="$COMPONENT"
    write_adv "$ROOT/rank/$key/unlocked.json" "skill/$parent_skill" "$icon" goal aqua "$title" "$desc" true true
    count=$((count + 1))

    # A single-rank ability can never be "improved", so shipping the file would be dead content.
    if (( num_ranks > 1 )); then
        component mcmmo.advancement.rank.improved.title "$ability_part"; title="$COMPONENT"
        number_part "$num_ranks"
        component mcmmo.advancement.rank.improved.description "$ability_part" "$PART"; desc="$COMPONENT"
        write_adv "$ROOT/rank/$key/improved.json" "skill/$parent_skill" "$icon" task aqua "$title" "$desc" true true
        count=$((count + 1))
    fi
done

for tier in "${POWER_TIERS[@]}"; do
    component "mcmmo.advancement.power.$tier.title"; title="$COMPONENT"
    component "mcmmo.advancement.power.$tier.description"; desc="$COMPONENT"
    write_adv "$ROOT/power/$tier.json" "root" "${POWER_ICON[$tier]}" challenge gold "$title" "$desc" true true
    count=$((count + 1))
done

echo "Generated $count milestone advancement files under $ROOT"
