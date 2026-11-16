package com.gmail.nossr50.util.skills;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.text.StringUtils;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.VisibleForTesting;

public class SkillTools {
    // TODO: Java has immutable types now, switch to those
    // TODO: Figure out which ones we don't need, this was copy pasted from a diff branch
    public final @NotNull ImmutableList<String> LOCALIZED_SKILL_NAMES;
    public final @NotNull ImmutableList<String> FORMATTED_SUBSKILL_NAMES;
    public final @NotNull ImmutableSet<String> EXACT_SUBSKILL_NAMES;
    public final @NotNull ImmutableList<PrimarySkillType> CHILD_SKILLS;
    public static final @NotNull ImmutableList<PrimarySkillType> NON_CHILD_SKILLS;
    public static final @NotNull ImmutableList<PrimarySkillType> SALVAGE_PARENTS;
    public static final @NotNull ImmutableList<PrimarySkillType> SMELTING_PARENTS;
    public final @NotNull ImmutableList<PrimarySkillType> COMBAT_SKILLS;
    public final @NotNull ImmutableList<PrimarySkillType> GATHERING_SKILLS;
    public final @NotNull ImmutableList<PrimarySkillType> MISC_SKILLS;

    /** Parent skill -> the child skills it feeds. Inverted from {@link #getChildSkillParents}. */
    private final @NotNull ImmutableMap<PrimarySkillType, ImmutableList<PrimarySkillType>>
            childSkillsByParent;

    private final @NotNull ImmutableMap<SubSkillType, PrimarySkillType> subSkillParentRelationshipMap;
    private final @NotNull ImmutableMap<SuperAbilityType, PrimarySkillType> superAbilityParentRelationshipMap;
    private final @NotNull ImmutableMap<PrimarySkillType, Set<SubSkillType>> primarySkillChildrenMap;

    private final ImmutableMap<PrimarySkillType, SuperAbilityType> mainActivatedAbilityChildMap;
    private final ImmutableMap<PrimarySkillType, ToolType> primarySkillToolMap;

    static {
        // Build NON_CHILD_SKILLS once from the enum values
        ArrayList<PrimarySkillType> tempNonChildSkills = new ArrayList<>();
        for (PrimarySkillType primarySkillType : PrimarySkillType.values()) {
            if (!isChildSkill(primarySkillType)) {
                tempNonChildSkills.add(primarySkillType);
            }
        }
        NON_CHILD_SKILLS = ImmutableList.copyOf(tempNonChildSkills);

        // AGILITY was retired 2026-08-17, so there is no AGILITY_PARENTS list any more. Parkour,
        // Swimming and Flying are three ordinary non-child skills now: nothing derives a level from
        // their mean, and each owns the movement perks specific to it.
        SALVAGE_PARENTS = ImmutableList.of(
                PrimarySkillType.REPAIR,
                PrimarySkillType.FISHING
        );
        SMELTING_PARENTS = ImmutableList.of(
                PrimarySkillType.MINING,
                PrimarySkillType.REPAIR
        );
    }

    public SkillTools() {
        /*
         * Setup subskill -> parent relationship map
         */
        this.subSkillParentRelationshipMap = buildSubSkillParentMap();

        /*
         * Setup primary -> (collection) subskill map
         */
        this.primarySkillChildrenMap = buildPrimarySkillChildrenMap(subSkillParentRelationshipMap);

        /*
         * Setup primary -> tooltype map
         */
        this.primarySkillToolMap = buildPrimarySkillToolMap();

        /*
         * Setup ability -> primary map
         * Setup primary -> ability map
         */
        var abilityMaps = buildSuperAbilityMaps();
        this.superAbilityParentRelationshipMap = abilityMaps.superAbilityParentRelationshipMap();
        this.mainActivatedAbilityChildMap = abilityMaps.mainActivatedAbilityChildMap();

        /*
         * Build child skill list
         */
        this.CHILD_SKILLS = buildChildSkills();
        this.childSkillsByParent = buildChildSkillsByParent(this.CHILD_SKILLS);

        /*
         * Build categorized skill lists
         */
        this.COMBAT_SKILLS = buildCombatSkills();
        this.GATHERING_SKILLS = ImmutableList.of(
                PrimarySkillType.EXCAVATION,
                PrimarySkillType.FISHING,
                PrimarySkillType.HERBALISM,
                // Four of Husbandry's six XP verbs are gathering -- shear, brush, hive, milk -- and
                // the other two (breed, raise) produce the livestock the other four harvest.
                PrimarySkillType.HUSBANDRY,
                PrimarySkillType.MINING,
                PrimarySkillType.WOODCUTTING
        );
        this.MISC_SKILLS = ImmutableList.of(
                PrimarySkillType.ALCHEMY,
                // Cooking sits with Smelting, Repair and Salvage rather than in GATHERING_SKILLS:
                // it consumes what the gathering skills produce and makes something else out of it.
                // Nothing is harvested from the world on any of its seams -- a furnace, a crafting
                // grid and a campfire are all processing steps on an item you already had.
                PrimarySkillType.COOKING,
                PrimarySkillType.FLYING,
                PrimarySkillType.PARKOUR,
                PrimarySkillType.REPAIR,
                PrimarySkillType.SALVAGE,
                PrimarySkillType.SMELTING,
                PrimarySkillType.STEALTH,
                PrimarySkillType.SWIMMING,
                // Unarmored is defensive rather than offensive: it has no weapon, no attack bonus
                // and no target. COMBAT_SKILLS is the list of things you hit people with, and
                // membership of it drives the Enabled_For_PVE/PVP gates that Unarmored has no use
                // for, so it sits with the other passives.
                PrimarySkillType.UNARMORED
        );

        /*
         * Build formatted/localized/etc string lists
         */
        this.LOCALIZED_SKILL_NAMES = ImmutableList.copyOf(buildLocalizedPrimarySkillNames());
        this.FORMATTED_SUBSKILL_NAMES = ImmutableList.copyOf(buildFormattedSubSkillNameList());
        this.EXACT_SUBSKILL_NAMES = ImmutableSet.copyOf(buildExactSubSkillNameList());
    }

    @VisibleForTesting
    @NotNull
    ImmutableMap<SubSkillType, PrimarySkillType> buildSubSkillParentMap() {
        EnumMap<SubSkillType, PrimarySkillType> tempSubParentMap =
                new EnumMap<>(SubSkillType.class);

        // SubSkillType names use a convention: <PRIMARY>_SOMETHING
        for (SubSkillType subSkillType : SubSkillType.values()) {
            String enumName = subSkillType.name();
            int underscoreIndex = enumName.indexOf('_');
            String parentPrefix = underscoreIndex == -1
                    ? enumName
                    : enumName.substring(0, underscoreIndex);

            for (PrimarySkillType primarySkillType : PrimarySkillType.values()) {
                if (primarySkillType.name().equalsIgnoreCase(parentPrefix)) {
                    tempSubParentMap.put(subSkillType, primarySkillType);
                    break;
                }
            }
        }

        return ImmutableMap.copyOf(tempSubParentMap);
    }

    @VisibleForTesting
    @NotNull
    ImmutableMap<PrimarySkillType, Set<SubSkillType>> buildPrimarySkillChildrenMap(
            ImmutableMap<SubSkillType, PrimarySkillType> subParentMap) {

        EnumMap<PrimarySkillType, Set<SubSkillType>> tempPrimaryChildMap =
                new EnumMap<>(PrimarySkillType.class);

        // Initialize empty sets
        for (PrimarySkillType primarySkillType : PrimarySkillType.values()) {
            tempPrimaryChildMap.put(primarySkillType, new HashSet<>());
        }

        // Fill sets
        for (SubSkillType subSkillType : SubSkillType.values()) {
            PrimarySkillType parentSkill = subParentMap.get(subSkillType);
            if (parentSkill != null) {
                tempPrimaryChildMap.get(parentSkill).add(subSkillType);
            }
        }

        return ImmutableMap.copyOf(tempPrimaryChildMap);
    }

    @VisibleForTesting
    @NotNull
    ImmutableMap<PrimarySkillType, ToolType> buildPrimarySkillToolMap() {
        EnumMap<PrimarySkillType, ToolType> tempToolMap =
                new EnumMap<>(PrimarySkillType.class);

        tempToolMap.put(PrimarySkillType.AXES, ToolType.AXE);
        tempToolMap.put(PrimarySkillType.WOODCUTTING, ToolType.AXE);
        tempToolMap.put(PrimarySkillType.UNARMED, ToolType.FISTS);
        tempToolMap.put(PrimarySkillType.SWORDS, ToolType.SWORD);
        tempToolMap.put(PrimarySkillType.EXCAVATION, ToolType.SHOVEL);
        tempToolMap.put(PrimarySkillType.HERBALISM, ToolType.HOE);
        tempToolMap.put(PrimarySkillType.MINING, ToolType.PICKAXE);
        tempToolMap.put(PrimarySkillType.MACES, ToolType.MACES);
        tempToolMap.put(PrimarySkillType.ARCHERY, ToolType.BOW);
        tempToolMap.put(PrimarySkillType.CROSSBOWS, ToolType.CROSSBOW);
        tempToolMap.put(PrimarySkillType.TRIDENTS, ToolType.TRIDENTS);
        tempToolMap.put(PrimarySkillType.SPEARS, ToolType.SPEARS);

        return ImmutableMap.copyOf(tempToolMap);
    }

    /**
     * Holder for the two super ability maps, so we can build them in one pass.
     */
    @VisibleForTesting
    record SuperAbilityMaps(
            @NotNull ImmutableMap<SuperAbilityType, PrimarySkillType> superAbilityParentRelationshipMap,
            @NotNull ImmutableMap<PrimarySkillType, SuperAbilityType> mainActivatedAbilityChildMap) {
    }

    @VisibleForTesting
    @NotNull
    SuperAbilityMaps buildSuperAbilityMaps() {
        final Map<SuperAbilityType, PrimarySkillType> tempAbilityParentRelationshipMap =
                new EnumMap<>(SuperAbilityType.class);
        final Map<PrimarySkillType, SuperAbilityType> tempMainActivatedAbilityChildMap =
                new EnumMap<>(PrimarySkillType.class);

        for (SuperAbilityType superAbilityType : SuperAbilityType.values()) {
            final PrimarySkillType parent = getSuperAbilityParent(superAbilityType);
            tempAbilityParentRelationshipMap.put(superAbilityType, parent);

            // Every skill's headline ability, used by /mcstats to name and time it.
            //
            // Blast Mining is excluded because Mining's headline ability is Super Breaker; Second
            // Wind is NOT excluded — it must show on the stats screen.
            //
            // ⚠️ THREE of these parents have no tool behind them: PARKOUR (Second Wind, nominally
            // — see getSuperAbilityParent), STEALTH (Smoke Bomb) and HUSBANDRY (Herdsman's Call).
            // getPrimarySkillToolType answers null for all three, and that is safe ONLY because the
            // tool-readying path (McMMOPlayer#processAbilityActivation / #checkAbilityActivation,
            // both of which dereference that tool) is driven exclusively by SuperAbilityListener
            // with the seven hard-coded tool skills (and Archery / Crossbows / Tridents / Spears, readied only by a
            // sneaking right-click with the bow / crossbow / trident / spear). All three are triggered by a HELD ITEM instead
            // and must never be routed through those two methods.
            //
            // ⚠️ SWIMMING and FLYING get no entry here at all, because Second Wind's one nominal
            // parent is PARKOUR. That is deliberate, not an omission — a swimmer's Second Wind is
            // the same ability with a different body. SkillStatsRenderer resolves it BY NAME rather
            // than through this map for exactly that reason (phase D); resolving it through here
            // NPE'd the moment a swimmer opened their stats screen.
            if (superAbilityType != SuperAbilityType.BLAST_MINING) {
                tempMainActivatedAbilityChildMap.put(parent, superAbilityType);
            }
        }

        return new SuperAbilityMaps(
                ImmutableMap.copyOf(tempAbilityParentRelationshipMap),
                ImmutableMap.copyOf(tempMainActivatedAbilityChildMap)
        );
    }

    @VisibleForTesting
    @NotNull
    ImmutableList<PrimarySkillType> buildChildSkills() {
        List<PrimarySkillType> childSkills = new ArrayList<>();
        for (PrimarySkillType primarySkillType : PrimarySkillType.values()) {
            if (isChildSkill(primarySkillType)) {
                childSkills.add(primarySkillType);
            }
        }
        return ImmutableList.copyOf(childSkills);
    }

    @VisibleForTesting
    @NotNull
    ImmutableList<PrimarySkillType> buildCombatSkills() {
        // Legacy branched this list on the running game version. Here it is a fixed list on every
        // band: membership is what wires the combat config keys and the /mcstats grouping, and a
        // skill whose weapon does not exist on a given Minecraft version is inert, not absent --
        // ItemUtils matches id paths, so nothing classifies and the skill simply never fires.
        // Deliberately names no version: the wording this replaced ("the port pins MC 1.21.11 ...
        // which has both Spears and Maces") went false the moment mc/1.21.10 was cut.
        return ImmutableList.of(
                PrimarySkillType.ARCHERY,
                PrimarySkillType.AXES,
                PrimarySkillType.CROSSBOWS,
                // Hunter is combat without being a weapon skill: its bonus keys off WHAT you are
                // hitting, not what you are holding, so it applies through every weapon and through
                // none. Membership here is what wires Enabled_For_PVE/Enabled_For_PVP and the
                // /mcstats grouping, both of which it wants -- unlike Unarmored, which is defensive
                // and sits in MISC_SKILLS for exactly the opposite reason.
                PrimarySkillType.HUNTER,
                PrimarySkillType.MACES,
                PrimarySkillType.SWORDS,
                PrimarySkillType.SPEARS,
                PrimarySkillType.TAMING,
                PrimarySkillType.TRIDENTS,
                PrimarySkillType.UNARMED
        );
    }

    private @NotNull PrimarySkillType getSuperAbilityParent(SuperAbilityType superAbilityType) {
        return switch (superAbilityType) {
            case BERSERK -> PrimarySkillType.UNARMED;
            case GREEN_TERRA -> PrimarySkillType.HERBALISM;
            case TREE_FELLER -> PrimarySkillType.WOODCUTTING;
            case SUPER_BREAKER, BLAST_MINING -> PrimarySkillType.MINING;
            case SKULL_SPLITTER -> PrimarySkillType.AXES;
            case SERRATED_STRIKES -> PrimarySkillType.SWORDS;
            case GIGA_DRILL_BREAKER -> PrimarySkillType.EXCAVATION;
            case SUPER_SHOTGUN -> PrimarySkillType.CROSSBOWS;
            case TEMPEST -> PrimarySkillType.TRIDENTS;
            case EXPLOSIVE_SHOT -> PrimarySkillType.ARCHERY;
            case SHOCKWAVE -> PrimarySkillType.MACES;
            case SKEWER -> PrimarySkillType.SPEARS;
            // NOMINAL, and the same choice A-2 made for SECOND_WIND.subSkillTypeDefinition:
            // Second Wind is ONE super ability whose body is resolved from the medium at
            // activation, so it has no single parent. PARKOUR is named because the land body is
            // the default one and because Second Wind is the only super ability any of the three
            // movement skills has — so nothing is displaced from the headline-ability map.
            // ⚠️ Do NOT read this as "Second Wind is a Parkour ability". SWIMMING and FLYING
            // deliberately answer null from getSuperAbility(); SkillStatsRenderer#calculateLength
            // resolves the ability BY NAME for exactly that reason (phase D).
            case SECOND_WIND -> PrimarySkillType.PARKOUR;
            case SMOKE_BOMB -> PrimarySkillType.STEALTH;
            case HERDSMANS_CALL -> PrimarySkillType.HUSBANDRY;
        };
    }

    /**
     * Makes a list of the "nice" version of sub skill names. Used in tab completion mostly.
     *
     * @return a list of formatted sub skill names
     */
    private @NotNull ArrayList<String> buildFormattedSubSkillNameList() {
        ArrayList<String> subSkillNameList = new ArrayList<>();

        for (SubSkillType subSkillType : SubSkillType.values()) {
            subSkillNameList.add(subSkillType.getNiceNameNoSpaces(subSkillType));
        }

        return subSkillNameList;
    }

    private @NotNull HashSet<String> buildExactSubSkillNameList() {
        HashSet<String> subSkillNameExactSet = new HashSet<>();

        for (SubSkillType subSkillType : SubSkillType.values()) {
            subSkillNameExactSet.add(subSkillType.toString());
        }

        return subSkillNameExactSet;
    }

    /**
     * Builds a list of localized {@link PrimarySkillType} names
     *
     * @return list of localized {@link PrimarySkillType} names
     */
    @VisibleForTesting
    private @NotNull ArrayList<String> buildLocalizedPrimarySkillNames() {
        ArrayList<String> localizedSkillNameList = new ArrayList<>();

        for (PrimarySkillType primarySkillType : PrimarySkillType.values()) {
            localizedSkillNameList.add(getLocalizedSkillName(primarySkillType));
        }

        Collections.sort(localizedSkillNameList);

        return localizedSkillNameList;
    }

    /**
     * Matches a string of a skill to a skill.
     * This is NOT case-sensitive.
     * <p>
     * Matches against the hard coded English "name" of the skill. The legacy localized-name
     * branch is dropped: the port is English-only (see the English-only LocaleLoader), so it
     * was dead for the {@code en_US} case anyway.
     *
     * @param skillName target skill name
     * @return the matching PrimarySkillType if one is found, otherwise null
     */
    public PrimarySkillType matchSkill(String skillName) {
        for (PrimarySkillType type : PrimarySkillType.values()) {
            if (type.name().equalsIgnoreCase(skillName)) {
                return type;
            }
        }

        if (!skillName.equalsIgnoreCase("all")) {
            McMMOMod.LOGGER.warn("Invalid mcMMO skill ({})", skillName);
        }

        return null;
    }

    /**
     * Gets the PrimarySkillType to which a SubSkillType belongs.
     * Returns null if it does not belong to one (which should be impossible in most circumstances).
     *
     * @param subSkillType target subskill
     * @return the PrimarySkillType of this SubSkill, null if it doesn't exist
     */
    public PrimarySkillType getPrimarySkillBySubSkill(SubSkillType subSkillType) {
        return subSkillParentRelationshipMap.get(subSkillType);
    }

    /**
     * Gets the PrimarySkillType to which a SuperAbilityType belongs.
     * Returns null if it does not belong to one (which should be impossible in most circumstances).
     *
     * @param superAbilityType target super ability
     * @return the PrimarySkillType of this SuperAbilityType, null if it doesn't exist
     */
    public PrimarySkillType getPrimarySkillBySuperAbility(SuperAbilityType superAbilityType) {
        return superAbilityParentRelationshipMap.get(superAbilityType);
    }

    public SuperAbilityType getSuperAbility(PrimarySkillType primarySkillType) {
        return mainActivatedAbilityChildMap.get(primarySkillType);
    }

    // PORT Phase 10: isSuperAbilityUnlocked(PrimarySkillType, Player) — dropped here. Needs the
    // Bukkit Player + RankUtils.hasUnlockedSubskill; re-add against the platform/ player adapter
    // when RankUtils/RankConfig port with the skills.

    public boolean getPVPEnabled(PrimarySkillType primarySkillType) {
        return McMMOMod.getGeneralConfig().getPVPEnabled(primarySkillType);
    }

    public boolean getPVEEnabled(PrimarySkillType primarySkillType) {
        return McMMOMod.getGeneralConfig().getPVEEnabled(primarySkillType);
    }

    // getHardcoreStatLossEnabled / getHardcoreVampirismEnabled were removed here (2026-08-06)
    // along with the GeneralConfig getters they delegated to and the Hardcore config.yml section.
    // Both features only trigger when another PLAYER kills you.

    public ToolType getPrimarySkillToolType(PrimarySkillType primarySkillType) {
        return primarySkillToolMap.get(primarySkillType);
    }

    public Set<SubSkillType> getSubSkills(PrimarySkillType primarySkillType) {
        return primarySkillChildrenMap.get(primarySkillType);
    }

    public double getXpMultiplier(PrimarySkillType primarySkillType) {
        return McMMOMod.getExperienceConfig().getFormulaSkillModifier(primarySkillType);
    }

    public static boolean isChildSkill(PrimarySkillType primarySkillType) {
        return switch (primarySkillType) {
            case SALVAGE, SMELTING -> true;
            default -> false;
        };
    }

    /**
     * Whether a child skill's own XP gains are divided among its parents.
     *
     * <p>Being a child skill answers where the <em>level</em> comes from — the mean of the parents'
     * levels — and that is a separate question from whether the child pays XP back <em>up</em>. The
     * two used to be the same switch, which is what GitHub #19 reported: smelting an ore credited
     * Mining and Repair, so a furnace levelled two skills the player never actually used, and
     * Smelting (derived from their mean) rose passively off the back of it. Double-dipping in both
     * directions.
     *
     * <p>{@code SMELTING} therefore returns {@code false}: a smelt awards nothing to either parent
     * and Smelting's level continues to track the mean, which is the passive behaviour the issue
     * asks for. {@code SALVAGE} is unchanged and still feeds Repair and Fishing — the issue named
     * Smelting only, and a control test asserts Salvage still splits, so this predicate is proved to
     * discriminate rather than to switch the whole mechanism off.
     *
     * <p>Answering {@code true} for a non-child skill is meaningless but harmless; callers ask this
     * only after {@link #isChildSkill(PrimarySkillType)}.
     *
     * @param primarySkillType the child skill whose gain is being routed
     * @return {@code true} when the gain should be divided among the parents
     */
    public static boolean childSkillFeedsParents(PrimarySkillType primarySkillType) {
        return switch (primarySkillType) {
            case SMELTING -> false;
            default -> true;
        };
    }

    /**
     * Get the localized name for a {@link PrimarySkillType}
     *
     * @param primarySkillType target {@link PrimarySkillType}
     * @return the localized name for a {@link PrimarySkillType}
     */
    public String getLocalizedSkillName(PrimarySkillType primarySkillType) {
        return LocaleLoader.getString(
                StringUtils.getCapitalized(primarySkillType.toString()) + ".SkillName");
    }

    // PORT Phase 6/10: doesPlayerHaveSkillPermission(Player, PrimarySkillType) — dropped. Needs
    // Bukkit Player + Permissions; permission model is reworked for singleplayer in Phase 6.

    // PORT §C: canCombatSkillsTrigger(PrimarySkillType, Entity) now lives on the MC-typed
    // platform/CombatUtils — deciding "player or tamed" needs the entity types, which this
    // MC-free class cannot hold. It still reads the switches through getPVPEnabled/getPVEEnabled
    // below.

    public String getCapitalizedPrimarySkillName(PrimarySkillType primarySkillType) {
        return StringUtils.getCapitalized(primarySkillType.toString());
    }

    public int getSuperAbilityCooldown(SuperAbilityType superAbilityType) {
        return McMMOMod.getGeneralConfig().getCooldown(superAbilityType);
    }

    public int getSuperAbilityMaxLength(SuperAbilityType superAbilityType) {
        return McMMOMod.getGeneralConfig().getMaxLength(superAbilityType);
    }

    public int getLevelCap(@NotNull PrimarySkillType primarySkillType) {
        return McMMOMod.getGeneralConfig().getLevelCap(primarySkillType);
    }

    // PORT Phase 6/10: superAbilityPermissionCheck(SuperAbilityType, Player) — dropped. Delegated
    // to the deferred SuperAbilityType.getPermissions(Player); re-add with the Phase 6 permission
    // rework.

    public @NotNull List<PrimarySkillType> getChildSkills() {
        return CHILD_SKILLS;
    }

    public @NotNull ImmutableList<PrimarySkillType> getNonChildSkills() {
        return NON_CHILD_SKILLS;
    }

    public @NotNull ImmutableList<PrimarySkillType> getCombatSkills() {
        return COMBAT_SKILLS;
    }

    public @NotNull ImmutableList<PrimarySkillType> getGatheringSkills() {
        return GATHERING_SKILLS;
    }

    public @NotNull ImmutableList<PrimarySkillType> getMiscSkills() {
        return MISC_SKILLS;
    }

    /**
     * Invert the child -> parents relationship into parent -> children.
     *
     * <p>Built from {@link #getChildSkillParents(PrimarySkillType)} rather than written out a second
     * time, so adding a child skill (or re-parenting one, as Agility was in Pass 2) updates both
     * directions from one edit.
     */
    private static @NotNull ImmutableMap<PrimarySkillType, ImmutableList<PrimarySkillType>>
            buildChildSkillsByParent(@NotNull ImmutableList<PrimarySkillType> childSkills) {
        final EnumMap<PrimarySkillType, List<PrimarySkillType>> byParent =
                new EnumMap<>(PrimarySkillType.class);
        for (PrimarySkillType child : childSkills) {
            for (PrimarySkillType parent : switch (child) {
                case SALVAGE -> SALVAGE_PARENTS;
                case SMELTING -> SMELTING_PARENTS;
                default -> ImmutableList.<PrimarySkillType>of();
            }) {
                byParent.computeIfAbsent(parent, p -> new ArrayList<>()).add(child);
            }
        }

        final EnumMap<PrimarySkillType, ImmutableList<PrimarySkillType>> frozen =
                new EnumMap<>(PrimarySkillType.class);
        byParent.forEach((parent, children) -> frozen.put(parent, ImmutableList.copyOf(children)));
        return ImmutableMap.copyOf(frozen);
    }

    public @NotNull ImmutableList<PrimarySkillType> getChildSkillParents(
            PrimarySkillType childSkill) throws IllegalArgumentException {
        return switch (childSkill) {
            case SALVAGE -> SALVAGE_PARENTS;
            case SMELTING -> SMELTING_PARENTS;
            default -> throw new IllegalArgumentException(
                    "Skill " + childSkill + " is not a child skill");
        };
    }

    /**
     * The child skills that {@code parent} feeds — the inverse of
     * {@link #getChildSkillParents(PrimarySkillType)}.
     *
     * <p>Derived from that method rather than kept as a second hand-written table, so the two can
     * never disagree about who a skill's parents are. Returns an empty list for the common case of a
     * skill that parents nothing, and never throws: callers ask this of <em>every</em> skill that
     * gains XP, so an exception for "not a parent" would be the normal path.
     *
     * <p>Used to refresh a child skill's XP bar when one of its parents gains: a child earns no XP
     * of its own, so it would otherwise never show a bar at all.
     */
    public @NotNull ImmutableList<PrimarySkillType> getChildSkillsOf(
            @NotNull PrimarySkillType parent) {
        final ImmutableList<PrimarySkillType> children = childSkillsByParent.get(parent);
        return children == null ? ImmutableList.of() : children;
    }
}
