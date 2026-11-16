package com.gmail.nossr50.datatypes.skills;

import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.text.StringUtils;
import java.util.Locale;

public enum SubSkillType {
    /* !! Warning -- Do not let subskills share a name with any existing PrimarySkillType as it will clash with the static import !! */

    /*
     * AGILITY — RETIRED 2026-08-17. There is deliberately no block here.
     *
     * Agility's last two sub-skills each carried one rank per movement medium (land, water, air) and
     * were gated on the MEAN of Parkour/Swimming/Flying, because no single parent's level could
     * honestly gate all three ranks. Retiring the child skill dissolved that ladder, so each rank
     * became its own parent's single-rank sub-skill: see FLEET_FOOTED and SECOND_WIND in the PARKOUR,
     * SWIMMING and FLYING blocks below.
     */

    /* ALCHEMY */
    ALCHEMY_CATALYSIS(1),
    ALCHEMY_CONCOCTIONS(8),

    /* ARCHERY */
    ARCHERY_ARROW_RETRIEVAL(1),
    ARCHERY_DAZE,
    ARCHERY_SKILL_SHOT(20),
    ARCHERY_ARCHERY_LIMIT_BREAK(10),
    ARCHERY_EXPLOSIVE_SHOT(1),

    /* Axes */
    AXES_ARMOR_IMPACT(20),
    AXES_AXE_MASTERY(4),
    AXES_AXES_LIMIT_BREAK(10),
    AXES_CRITICAL_STRIKES(1),
    AXES_GREATER_IMPACT(1),
    AXES_SKULL_SPLITTER(1),

    /*
     * COOKING
     *
     * Pass 2. Three sub-skills, and the roster is deliberately small rather than padded: a quality
     * tier (Gourmet Meal, Precision Cooking, Meal Memory) was CUT outright because stamping a
     * component onto a food stack JAMS the furnace -- canAcceptRecipeOutput compares the WHOLE
     * component map with no exclusion list, so one stamped steak stops the smoker until a human
     * empties it. Cook's Diet is cut too (Cooking grants no hunger, ever); Butchery belongs to
     * Husbandry; Flavor Burst and a super ability are cut by the effect budget.
     *
     * ⚠️ Two of the three are NOT covered by the per-skill disable switch for free. SkillGating
     * enforces at Permissions, RankUtils booleans and ProbabilityUtil#isSkillRNGSuccessful, so
     * MASTER_CHEF (an RNG proc) is free while KITCHEN_EFFICIENCY (a multiplier) and POWER_COOK (a
     * deterministic effect) each need an explicit gate at their own call site.
     *
     * ⚠️ COOKING_SMELTING and COOKING_ALCHEMY would collide with a PrimarySkillType name. Do not
     * reach for them later.
     */
    COOKING_POWER_COOK(5),
    COOKING_MASTER_CHEF(5),
    COOKING_KITCHEN_EFFICIENCY(3),

    /* CROSSBOWS */
    CROSSBOWS_CROSSBOWS_LIMIT_BREAK(10),
    CROSSBOWS_TRICK_SHOT(3),
    CROSSBOWS_POWERED_SHOT(20),
    CROSSBOWS_SUPER_SHOTGUN(1),

    /* Excavation */
    EXCAVATION_ARCHAEOLOGY(8),
    EXCAVATION_GIGA_DRILL_BREAKER(1),

    /* Fishing */
    FISHING_FISHERMANS_DIET(5),
    FISHING_ICE_FISHING(1),
    FISHING_MAGIC_HUNTER(1),
    FISHING_MASTER_ANGLER(8),
    FISHING_TREASURE_HUNTER(8),
    FISHING_SHAKE(8),

    /*
     * FLYING
     *
     * One of Agility's three parents. Both constants MOVED HERE FROM AGILITY_* on 2026-08-10, and
     * this is the pair the move mattered most for: gated on the mean of three, Glide (350) needed
     * Flying 1050 and Solar Wings (750) needed Flying 2250 from a player who only ever flew -- both
     * past the level cap of 1000, so a specialist could NEVER unlock either one. They were
     * unreachable, not merely slow. Same numbers, read against Flying itself, are now earnable by
     * flying.
     *
     * ⚠️ FLEET_FOOTED and SECOND_WIND ARRIVED 2026-08-17 as the air third of the two retired AGILITY_*
     * sub-skills. Their unlock levels were FLATTENED, not carried over: as ranks 3 and 3 of a shared
     * ladder they sat at 400 and 750 of the MEAN of three skills, which a pure flier could never reach
     * (Agility caps at 333 for them). Read against Flying itself they are 1 and 250 — the same numbers
     * the land third gets, because the 1/2/3 ordering encoded unlock ORDER on one ladder and there is
     * no order left to encode.
     */
    FLYING_GLIDE(1),
    FLYING_SOLAR_WINGS(1),
    FLYING_FLEET_FOOTED(1),
    FLYING_SECOND_WIND(1),

    /* Herbalism */
    HERBALISM_DOUBLE_DROPS(1),
    HERBALISM_VERDANT_BOUNTY(1),
    HERBALISM_FARMERS_DIET(5),
    HERBALISM_GREEN_TERRA(1),
    HERBALISM_GREEN_THUMB(4),
    HERBALISM_HYLIAN_LUCK,
    HERBALISM_SHROOM_THUMB,

    /*
     * HUNTER
     *
     * Pass 2. Mob Mastery is deliberately absent and always will be: it unlocks on a per-mob kill
     * counter, not on a skill level, so it cannot be expressed in skillranks.yml and a constant here
     * would produce a sub-skill whose rank display lies (see HunterManager's class javadoc).
     *
     * Trophy Hunter's four ranks ARE the four mob tiers -- rank N means "you may trophy-hunt a tier-N
     * creature" -- so the rank number indexes MobTiers directly rather than a second ladder living in
     * advanced.yml and drifting from skillranks.yml. Same call Unarmored's Iron Skin made.
     *
     * Field Dressing (rare-slot weighting on the bonus roll) is not here: D-HU6 ruled it the upgrade
     * path for AFTER §G measures whether a proportional re-roll is satisfying, and it needs loot-table
     * introspection this port does not have.
     *
     * Quarry Sense is one rank at level 1, mirroring Taming's Beast Lore exactly -- it is the same
     * kind of thing (an inspection readout) and it is the ONLY in-world window onto a counter that is
     * invisible from the first kill, so level-gating it would recreate the very problem D-HU7 says it
     * exists to solve.
     */
    HUNTER_QUARRY_SENSE(1),
    HUNTER_TROPHY_HUNTER(4),

    /* Husbandry */
    // Pass 2, stages 1-6 — the skill's full planned roster, nothing outstanding.
    HUSBANDRY_MULTI_BREED(1),
    HUSBANDRY_TWINS(1),
    HUSBANDRY_SELECTIVE_BREEDING(1),
    HUSBANDRY_ACCELERATED_GROWTH(1),
    HUSBANDRY_BROOD(1),
    HUSBANDRY_BOUNTIFUL_HARVEST(1),
    HUSBANDRY_HIDDEN_BOUNTY(1),
    HUSBANDRY_BEEKEEPER(1),
    HUSBANDRY_HERDSMANS_CALL(1),

    /* Maces */
    MACES_MACES_LIMIT_BREAK(10),
    MACES_CRUSH(4),
    MACES_CRIPPLE(4),
    MACES_SHOCKWAVE(1),

    /* Mining */
    MINING_BIGGER_BOMBS(1),
    MINING_BLAST_MINING(8),
    MINING_DEMOLITIONS_EXPERTISE(1),
    MINING_DOUBLE_DROPS(1),
    MINING_SUPER_BREAKER(1),
    MINING_MOTHER_LODE(1),

    /*
     * PARKOUR
     *
     * Parkour is one of Agility's three parent skills, so a sub-skill parked here is gated on the
     * Parkour level itself (the parent map keys off the enum name's prefix) rather than on the mean
     * of Parkour, Swimming and Flying that AGILITY_* sub-skills read. Everything below is here for
     * the same reason: a swimmer and a flier should not drag the average that gates a
     * running-and-jumping perk.
     *
     * ⚠️ DODGE, ATHLETE and SMASH MOVED HERE FROM AGILITY_* on 2026-08-10, and the rank NUMBERS were
     * deliberately left unchanged (owner's ruling). Read against one parent instead of the mean of
     * three, the same threshold unlocks roughly 3x sooner for a specialist -- Smash at 150 now wants
     * Parkour 150, where it used to want Parkour 450 from a player who neither swims nor flies. That
     * is the correction, not a side effect: gating a sprint-attack perk on a player's swimming was
     * the same defect GitHub #4 fixed for Roll.
     *
     * Dodge is the one whose home was arguable -- it is a combat reaction, not a medium -- and it is
     * here because it always paid its XP here (MovementManager#EPISODIC_XP_SKILL). Its gate now
     * levels off the very hits it pays for, closing the asymmetry the Roll move left behind.
     */
    PARKOUR_SNOW_WALKER(1),
    PARKOUR_DODGE(1),
    PARKOUR_ATHLETE(1),
    PARKOUR_SMASH(1),
    /*
     * ⚠️ FLEET_FOOTED and SECOND_WIND ARRIVED 2026-08-17 as the land third of the two retired AGILITY_*
     * sub-skills. See the FLYING block for why the unlock levels were flattened rather than carried
     * over. PARKOUR_SECOND_WIND is additionally the NOMINAL binding for SuperAbilityType.SECOND_WIND,
     * which stays a single ability whose body is chosen by the medium — that binding is only correct
     * while all three SECOND_WIND sub-skills unlock at the same level, and a test says so.
     */
    PARKOUR_FLEET_FOOTED(1),
    PARKOUR_SECOND_WIND(1),
    /*
     * ⚠️ MOVED FROM AGILITY_ROLL, 2026-08-03 — GitHub #4 ("rolling never procs"), and the move IS
     * the fix.
     *
     * Roll's odds are `skillLevel / MaxBonusLevel * ChanceMax`, which with the shipped RetroMode
     * numbers is `level / 10` percent. Under AGILITY that level was the *mean* of Parkour, Swimming
     * and Flying — but fall XP is paid to PARKOUR alone (MovementManager#EPISODIC_XP_SKILL), so
     * falling levelled Roll's own gate at a third rate and only while the player also swam and flew.
     * The reporter's PARKOUR 126 / SWIMMING 8 / FLYING 0 bought Agility 44: a 4.4% roll, 8.8%
     * graceful. Legacy Acrobatics had no such gap — it earned XP from the very falls Roll gates on,
     * a self-reinforcing loop this rename restores.
     *
     * Consequence worth knowing: Dodge stays on AGILITY (it is a combat reaction, not a landing) yet
     * still pays its XP into Parkour. That asymmetry is deliberate, not an oversight.
     */
    PARKOUR_ROLL,

    /* Repair */
    REPAIR_ARCANE_FORGING(8),
    REPAIR_REPAIR_MASTERY(1),
    REPAIR_SUPER_REPAIR(1),

    /* Salvage */
    SALVAGE_SCRAP_COLLECTOR(8),
    SALVAGE_ARCANE_SALVAGE(8),

    /* Smelting */
    SMELTING_FUEL_EFFICIENCY(3),
    SMELTING_SECOND_SMELT,
    SMELTING_UNDERSTANDING_THE_ART(8),

    /* Spears */
    SPEARS_SPEARS_LIMIT_BREAK(10),
    SPEARS_MOMENTUM(10),
    SPEARS_SPEAR_MASTERY(8),
    SPEARS_SKEWER(1),

    /* Stealth */
    // Pass 2. Thief (mobs notice you less while sneaking) is deliberately absent rather than
    // present-and-disabled: it needs a mixin on mob target selection, and a dead enum constant with
    // no ranks, no config and no behaviour reads as a half-wired sub-skill to everything that
    // iterates this enum — /mcstats included.
    STEALTH_PADFOOT(1),
    STEALTH_ASSASSIN(1),
    STEALTH_SMOKE_BOMB(1),

    /*
     * SWIMMING
     *
     * One of Agility's three parents. Both constants MOVED HERE FROM AGILITY_* on 2026-08-10. Holding
     * your breath and finding treasure in silt are things a swimmer earns by swimming; under the
     * three-skill mean they were gated on how much the player also ran and flew.
     *
     * ⚠️ FLEET_FOOTED and SECOND_WIND ARRIVED 2026-08-17 as the water third of the two retired
     * AGILITY_* sub-skills. See the FLYING block for why the unlock levels were flattened rather than
     * carried over.
     */
    SWIMMING_LEAD_LUNGS(1),
    SWIMMING_LAKE_RAIDER(1),
    SWIMMING_FLEET_FOOTED(1),
    SWIMMING_SECOND_WIND(1),

    /* Swords */
    SWORDS_COUNTER_ATTACK(1),
    SWORDS_RUPTURE(4),
    SWORDS_SERRATED_STRIKES(1),
    SWORDS_STAB(2),
    SWORDS_SWORDS_LIMIT_BREAK(10),

    /* Taming */
    TAMING_BEAST_LORE(1),
    TAMING_CALL_OF_THE_WILD(1),
    TAMING_ENVIRONMENTALLY_AWARE(1),
    TAMING_FAST_FOOD_SERVICE(1),
    TAMING_GORE(1),
    TAMING_HOLY_HOUND(1),
    TAMING_PUMMEL(1),
    TAMING_SHARPENED_CLAWS(1),
    TAMING_SHOCK_PROOF(1),
    TAMING_THICK_FUR(1),

    /* Tridents */
    TRIDENTS_IMPALE(10),
    TRIDENTS_TRIDENTS_LIMIT_BREAK(10),
    TRIDENTS_TEMPEST(1),

    /* Unarmed */
    UNARMED_ARROW_DEFLECT(1),
    UNARMED_BERSERK(1),
    // §71: was rank-less, and that is what made it unconditional. A SubSkillType declared with no
    // rank count gets numRanks = 0, RankUtils.getRank short-circuits to -1 ("no unlockable levels"),
    // and hasUnlockedSubskill reads -1 as always-unlocked — so its skillranks.yml entry was never
    // consulted at all. Block Cracker is the one sub-skill in that group with no probability ramp
    // behind the gate (rollBlockCracker's isNonRNGSkillActivationSuccessful hard-returns true since
    // the Bukkit hook was cut in Phase 10.2), so always-unlocked meant literally always-on.
    // Declaring one rank is what makes the unlock level load-bearing.
    UNARMED_BLOCK_CRACKER(1),
    // Disarm and Iron Grip are deliberately absent, not merely unimplemented: both require
    // `target instanceof Player` (Disarm drops the victim's held item; Iron Grip resists it), which
    // is unreachable in singleplayer. Legacy's constants, ranks, plaques, locale keys and
    // `Skills.Unarmed.Disarm.*` config block were all removed with them, because a rank plaque or a
    // /mcstats line about a mechanic that can never fire is a lie the mod tells the player.
    UNARMED_STEEL_ARM_STYLE(20),
    UNARMED_UNARMED_LIMIT_BREAK(10),

    /* Unarmored */
    // Pass 2. Iron Skin's four ranks ARE the wiki's four armour tiers (leather / gold / iron /
    // diamond), so the rank number indexes the tier table directly rather than a second set of
    // breakpoint levels living in advanced.yml alongside skillranks.yml and drifting from it.
    UNARMORED_IRON_SKIN(4),
    UNARMORED_THORNY_SKIN(1),

    /* Woodcutting */
    WOODCUTTING_KNOCK_ON_WOOD(2),
    WOODCUTTING_HARVEST_LUMBER(1),
    WOODCUTTING_LEAF_BLOWER(1),
    WOODCUTTING_TREE_FELLER(1),
    WOODCUTTING_CLEAN_CUTS(1);

    private final int numRanks;
    //TODO: SuperAbilityType should also contain flags for active by default? Not sure if it should work that way.

    /**
     * If our SubSkillType has more than 1 rank define it
     *
     * @param numRanks The number of ranks our SubSkillType has
     */
    SubSkillType(int numRanks) {
        this.numRanks = numRanks;
    }

    SubSkillType() {
        this.numRanks = 0;
    }

    public int getNumRanks() {
        return numRanks;
    }

    /**
     * !!! This relies on the immutable lists in PrimarySkillType being populated !!! If we add
     * skills, those immutable lists need to be updated
     *
     * @return the parent skill of this subskill
     */
    public PrimarySkillType getParentSkill() {
        return McMMOMod.getSkillTools().getPrimarySkillBySubSkill(this);
    }

    /**
     * Returns the root address for this skill in the advanced.yml file
     *
     * @return the root address for this skill in advanced.yml
     */
    public String getAdvConfigAddress() {
        return "Skills." + StringUtils.getCapitalized(getParentSkill().toString()) + "."
                + getConfigName(toString());
    }

    /**
     * Returns the root address for this skill in the rankskills.yml file
     *
     * @return the root address for this skill in rankskills.yml
     */
    public String getRankConfigAddress() {
        return StringUtils.getCapitalized(getParentSkill().toString()) + "." + getConfigName(
                toString());
    }

    /**
     * Get the string representation of the permission node for this subskill
     *
     * @return the permission node for this subskill
     */
    public String getPermissionNodeAddress() {
        //TODO: This could be optimized
        return "mcmmo.ability." + getParentSkill().toString().toLowerCase(Locale.ENGLISH) + "."
                + getConfigName(toString()).toLowerCase(Locale.ENGLISH);
    }

    /**
     * Returns the name of the skill as it is used in advanced.yml and other config files
     *
     * @return the yaml identifier for this skill
     */
    private String getConfigName(String subSkillName) {
        /*
         * Our ENUM constants name is something like PREFIX_SUB_SKILL_NAME
         * We need to remove the prefix and then format the subskill to follow the naming conventions of our yaml configs
         *
         * So this method uses this kind of formatting
         * "PARENTSKILL_COOL_SUBSKILL_ULTRA" -> "Cool Subskill Ultra" - > "CoolSubskillUltra"
         *
         */


        /*
         * Find where to begin our substring (after the prefix)
         */
        StringBuilder endResult = new StringBuilder();
        int subStringIndex = getSubStringIndex(subSkillName);

        /*
         * Split the string up so we can capitalize each part
         */
        String subskillNameWithoutPrefix = subSkillName.substring(subStringIndex);
        if (subskillNameWithoutPrefix.contains("_")) {
            String[] splitStrings = subskillNameWithoutPrefix.split("_");

            for (String string : splitStrings) {
                endResult.append(StringUtils.getCapitalized(string));
            }
        } else {
            endResult.append(StringUtils.getCapitalized(subskillNameWithoutPrefix));
        }

        return endResult.toString();
    }

    public String getWikiUrl() {
        // remove the text before the first underscore
        int subStringIndex = getSubStringIndex(name());
        String afterPrefix = name().substring(subStringIndex);
        // replace _ or spaces with -
        return afterPrefix.replace("_", "-").replace(" ", "-").toLowerCase(Locale.ENGLISH);
    }

    /**
     * Returns the name of the parent skill from the Locale file
     *
     * @return The parent skill as defined in the locale
     */
    public String getParentNiceNameLocale() {
        return LocaleLoader.getString(
                StringUtils.getCapitalized(getParentSkill().toString()) + ".SkillName");
    }

    /**
     * Gets the "nice" name of the subskill without spaces
     *
     * @param subSkillType target subskill
     * @return the "nice" name without spaces
     */
    public String getNiceNameNoSpaces(SubSkillType subSkillType) {
        return getConfigName(subSkillType.toString());
    }

    /**
     * This finds the substring index for our SubSkillType's name after its parent name prefix
     *
     * @param subSkillName The name to process
     * @return The value of the substring index after our parent's prefix
     */
    private int getSubStringIndex(String subSkillName) {
        char[] enumNameCharArray = subSkillName.toCharArray();
        int subStringIndex = 0;

        //Find where to start our substring for this constants name
        for (int i = 0; i < enumNameCharArray.length; i++) {
            if (enumNameCharArray[i] == '_') {
                subStringIndex = i + 1; //Start the substring after this char

                break;
            }
        }
        return subStringIndex;
    }

    public String getLocaleKeyRoot() {
        return StringUtils.getCapitalized(getParentSkill().toString()) + ".SubSkill."
                + getConfigName(toString());
    }

    public String getLocaleName() {
        return getFromLocaleSubAddress(".Name");
    }

    public String getLocaleDescription() {
        return getFromLocaleSubAddress(".Description");
    }

    public String getLocaleStatDescription() {
        return getFromLocaleSubAddress(".Stat");
    }

    public String getLocaleKeyStatDescription() {
        return getLocaleKeyFromSubAddress(".Stat");
    }

    public String getLocaleStatExtraDescription() {
        return getFromLocaleSubAddress(".Stat.Extra");
    }

    public String getLocaleKeyStatExtraDescription() {
        return getLocaleKeyFromSubAddress(".Stat.Extra");
    }

    public String getLocaleStat(String... vars) {
        return LocaleLoader.getString("Ability.Generic.Template", (Object[]) vars);
    }

    public String getCustomLocaleStat(String... vars) {
        return LocaleLoader.getString("Ability.Generic.Template.Custom", (Object[]) vars);
    }

    private String getFromLocaleSubAddress(String s) {
        return LocaleLoader.getString(getLocaleKeyRoot() + s);
    }

    private String getLocaleKeyFromSubAddress(String s) {
        return getLocaleKeyRoot() + s;
    }
}
