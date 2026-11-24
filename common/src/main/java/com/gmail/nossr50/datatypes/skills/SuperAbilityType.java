package com.gmail.nossr50.datatypes.skills;

import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.locale.McLocale;
import org.jetbrains.annotations.NotNull;
import com.gmail.nossr50.util.text.StringUtils;

public enum SuperAbilityType {
    /**
     * Archery's super ability (88.E E.2, owner-approved design; upstream never designed one): while it is on, every
     * arrow fired from a bow explodes where it lands, hurting only hostile mobs. Readied by a sneaking draw, fired by
     * the next bow shot.
     */
    EXPLOSIVE_SHOT("Archery.Skills.ExplosiveShot.On",
            "Archery.Skills.ExplosiveShot.Off",
            "Archery.Skills.ExplosiveShot.Other.On",
            "Archery.Skills.ExplosiveShot.Refresh",
            "Archery.Skills.ExplosiveShot.Other.Off",
            "Archery.SubSkill.ExplosiveShot.Name"),
    BERSERK(
            "Unarmed.Skills.Berserk.On",
            "Unarmed.Skills.Berserk.Off",
            "Unarmed.Skills.Berserk.Other.On",
            "Unarmed.Skills.Berserk.Refresh",
            "Unarmed.Skills.Berserk.Other.Off",
            "Unarmed.SubSkill.Berserk.Name"),

    SUPER_BREAKER(
            "Mining.Skills.SuperBreaker.On",
            "Mining.Skills.SuperBreaker.Off",
            "Mining.Skills.SuperBreaker.Other.On",
            "Mining.Skills.SuperBreaker.Refresh",
            "Mining.Skills.SuperBreaker.Other.Off",
            "Mining.SubSkill.SuperBreaker.Name"),

    GIGA_DRILL_BREAKER(
            "Excavation.Skills.GigaDrillBreaker.On",
            "Excavation.Skills.GigaDrillBreaker.Off",
            "Excavation.Skills.GigaDrillBreaker.Other.On",
            "Excavation.Skills.GigaDrillBreaker.Refresh",
            "Excavation.Skills.GigaDrillBreaker.Other.Off",
            "Excavation.SubSkill.GigaDrillBreaker.Name"),

    GREEN_TERRA(
            "Herbalism.Skills.GTe.On",
            "Herbalism.Skills.GTe.Off",
            "Herbalism.Skills.GTe.Other.On",
            "Herbalism.Skills.GTe.Refresh",
            "Herbalism.Skills.GTe.Other.Off",
            "Herbalism.SubSkill.GreenTerra.Name"),

    SKULL_SPLITTER(
            "Axes.Skills.SS.On",
            "Axes.Skills.SS.Off",
            "Axes.Skills.SS.Other.On",
            "Axes.Skills.SS.Refresh",
            "Axes.Skills.SS.Other.Off",
            "Axes.SubSkill.SkullSplitter.Name"),

    TREE_FELLER(
            "Woodcutting.Skills.TreeFeller.On",
            "Woodcutting.Skills.TreeFeller.Off",
            "Woodcutting.Skills.TreeFeller.Other.On",
            "Woodcutting.Skills.TreeFeller.Refresh",
            "Woodcutting.Skills.TreeFeller.Other.Off",
            "Woodcutting.SubSkill.TreeFeller.Name"),

    SERRATED_STRIKES(
            "Swords.Skills.SS.On",
            "Swords.Skills.SS.Off",
            "Swords.Skills.SS.Other.On",
            "Swords.Skills.SS.Refresh",
            "Swords.Skills.SS.Other.Off",
            "Swords.SubSkill.SerratedStrikes.Name"),
    /**
     * Crossbows' super ability (88.E E.3, owner-approved design; upstream never designed one): while it is on, every
     * crossbow shot also fires extra bolts in a fan outside vanilla's own (Multishot's) spread, copies of what was
     * loaded that cost no ammo or durability and cannot be picked up. Readied by a sneaking right-click with the
     * crossbow, fired by the next crossbow shot.
     */
    SUPER_SHOTGUN(
            "Crossbows.Skills.SSG.On",
            "Crossbows.Skills.SSG.Off",
            "Crossbows.Skills.SSG.Other.On",
            "Crossbows.Skills.SSG.Refresh",
            "Crossbows.Skills.SSG.Other.Off",
            "Crossbows.SubSkill.SuperShotgun.Name"),
    /**
     * Tridents' super ability (88.E E.4, owner-approved design; upstream never designed one): while it is on, a thrown
     * trident that hits a mob calls down a lightning bolt that is only for show and deals {@code Bonus_Damage} more,
     * and every trident thrown comes back as if it had Loyalty. Readied by a sneaking right-click with the trident,
     * fired by the next throw.
     */
    TEMPEST(
            "Tridents.Skills.Tempest.On",
            "Tridents.Skills.Tempest.Off",
            "Tridents.Skills.Tempest.Other.On",
            "Tridents.Skills.Tempest.Refresh",
            "Tridents.Skills.Tempest.Other.Off",
            "Tridents.SubSkill.Tempest.Name"),
    /**
     * Maces' super ability (88.E E.1, owner-approved design; upstream never designed one): while it
     * is on, every mace hit sends a shockwave through the hostile mobs around the one struck. Readied
     * like the tool supers (right-click), fired by the next mace hit.
     */
    SHOCKWAVE(
            "Maces.Skills.Shockwave.On",
            "Maces.Skills.Shockwave.Off",
            "Maces.Skills.Shockwave.Other.On",
            "Maces.Skills.Shockwave.Refresh",
            "Maces.Skills.Shockwave.Other.Off",
            "Maces.SubSkill.Shockwave.Name"),
    /**
     * Spears' super ability (88.E E.5, owner-approved design; upstream never designed one): while it is
     * on, a spear hit (the jab or the charge) runs on past the last mob it struck and hits up to three
     * more hostile mobs in a line behind it. Readied by a sneaking right-click with the spear, fired by
     * the next spear hit.
     */
    SKEWER(
            "Spears.Skills.Skewer.On",
            "Spears.Skills.Skewer.Off",
            "Spears.Skills.Skewer.Other.On",
            "Spears.Skills.Skewer.Refresh",
            "Spears.Skills.Skewer.Other.Off",
            "Spears.SubSkill.Skewer.Name"),

    /**
     * The movement active (Pass 2). The mod's first super ability that is not gated on holding a
     * tool: it is triggered by a held item and dispatched on the player's <em>movement state</em>,
     * with a different body per medium (land lunge / water buff / air boost). One ability rather than
     * three keeps it to one cooldown slot, one item and one cooldown block — from the player's seat
     * it is simply "the movement button".
     *
     * <p>It is the only super ability with no single parent skill. It belonged to Agility until that
     * skill was retired on 2026-08-17; each body is now gated on the skill for the medium it fires in
     * — Parkour, Swimming or Flying — while the ability itself stays one constant. Staying one
     * constant is deliberate: three would be three independent cooldowns, and a player could lunge on
     * land, dive and surge, then glide and soar without waiting for any of them.
     */
    SECOND_WIND(
            "Movement.Skills.SecondWind.On",
            "Movement.Skills.SecondWind.Off",
            "Movement.Skills.SecondWind.Other.On",
            "Movement.Skills.SecondWind.Refresh",
            "Movement.Skills.SecondWind.Other.Off",
            "Parkour.SubSkill.SecondWind.Name"),

    /**
     * Stealth's active (Pass 2). Like {@link #SECOND_WIND} it is not gated on holding a tool — it is
     * triggered by a configured held item — so it does <b>not</b> go through
     * {@code McMMOPlayer#checkAbilityActivation}, which dereferences the skill's {@code ToolType}.
     */
    SMOKE_BOMB(
            "Stealth.Skills.SmokeBomb.On",
            "Stealth.Skills.SmokeBomb.Off",
            "Stealth.Skills.SmokeBomb.Other.On",
            "Stealth.Skills.SmokeBomb.Refresh",
            "Stealth.Skills.SmokeBomb.Other.Off",
            "Stealth.SubSkill.SmokeBomb.Name"),

    /**
     * Husbandry's active (Pass 2). A third tool-free super: triggered by a held item and dispatched on
     * nothing but the player's own position, so like {@link #SECOND_WIND} and {@link #SMOKE_BOMB} it
     * does <b>not</b> route through {@code McMMOPlayer#checkAbilityActivation}, which dereferences the
     * skill's {@code ToolType} — Husbandry has none, because four of its six verbs use a different tool
     * and two use none at all.
     */
    HERDSMANS_CALL(
            "Husbandry.Skills.HerdsmansCall.On",
            "Husbandry.Skills.HerdsmansCall.Off",
            "Husbandry.Skills.HerdsmansCall.Other.On",
            "Husbandry.Skills.HerdsmansCall.Refresh",
            "Husbandry.Skills.HerdsmansCall.Other.Off",
            "Husbandry.SubSkill.HerdsmansCall.Name"),

    /**
     * Has cooldown - but has to share a skill with Super Breaker, so needs special treatment
     */
    BLAST_MINING(
            null,
            null,
            "Mining.Blast.Other.On",
            "Mining.Blast.Refresh",
            null,
            "Mining.SubSkill.BlastMining.Name"),
    ;

    /*
     * Defining their associated SubSkillType definitions
     * This is a bit of a band-aid fix until the new skill system is in place
     */
    // TODO: This is stupid
    static {
        BERSERK.subSkillTypeDefinition = SubSkillType.UNARMED_BERSERK;
        SUPER_BREAKER.subSkillTypeDefinition = SubSkillType.MINING_SUPER_BREAKER;
        GIGA_DRILL_BREAKER.subSkillTypeDefinition = SubSkillType.EXCAVATION_GIGA_DRILL_BREAKER;
        GREEN_TERRA.subSkillTypeDefinition = SubSkillType.HERBALISM_GREEN_TERRA;
        SKULL_SPLITTER.subSkillTypeDefinition = SubSkillType.AXES_SKULL_SPLITTER;
        TREE_FELLER.subSkillTypeDefinition = SubSkillType.WOODCUTTING_TREE_FELLER;
        SERRATED_STRIKES.subSkillTypeDefinition = SubSkillType.SWORDS_SERRATED_STRIKES;
        SHOCKWAVE.subSkillTypeDefinition = SubSkillType.MACES_SHOCKWAVE;
        EXPLOSIVE_SHOT.subSkillTypeDefinition = SubSkillType.ARCHERY_EXPLOSIVE_SHOT;
        SUPER_SHOTGUN.subSkillTypeDefinition = SubSkillType.CROSSBOWS_SUPER_SHOTGUN;
        TEMPEST.subSkillTypeDefinition = SubSkillType.TRIDENTS_TEMPEST;
        SKEWER.subSkillTypeDefinition = SubSkillType.SPEARS_SKEWER;
        // ⚠️ NOMINAL binding, and the only one in this map that is. Second Wind has THREE sub-skills
        // (PARKOUR_/SWIMMING_/FLYING_SECOND_WIND, one per medium) because a sub-skill's parent is
        // derived from its enum name prefix and no one constant can span three parents -- but it is
        // still ONE ability with one cooldown, so this field can only name one of them.
        //
        // That is safe ONLY because all three unlock at the same level, which is what makes the one
        // answer correct for every medium. It is a coupling, not a coincidence: let the three
        // diverge and this binding starts lying silently, in the two callers below. Deliberately NOT
        // left null "to be resolved per medium" -- PlaceholderSuperAbilityTest requires non-null, and
        // a null here is an NPE on a path no test walks.
        //
        // Callers: RankUtils#getSuperAbilityUnlockLevel and McMMOPlayer#processAbilityActivation.
        // Anything that needs the medium's ACTUAL sub-skill asks Medium#secondWindSubSkill().
        // Pinned by SuperAbilityTypeTest#allSecondWindSubSkillsUnlockAtTheSameLevel, which
        // asserts every medium's unlock level EQUALS this binding's -- not the literal number,
        // so it fails on divergence however it arrives -- plus
        // #theNominalBindingIsOneOfTheThreePerMediumSecondWinds for the identity half.
        SECOND_WIND.subSkillTypeDefinition = SubSkillType.PARKOUR_SECOND_WIND;
        SMOKE_BOMB.subSkillTypeDefinition = SubSkillType.STEALTH_SMOKE_BOMB;
        HERDSMANS_CALL.subSkillTypeDefinition = SubSkillType.HUSBANDRY_HERDSMANS_CALL;
        BLAST_MINING.subSkillTypeDefinition = SubSkillType.MINING_BLAST_MINING;
    }

    private final String abilityOn;
    private final String abilityOff;
    private final String abilityPlayer;
    private final String abilityRefresh;
    private final String abilityPlayerOff;
    private SubSkillType subSkillTypeDefinition;
    private final String localizedName;

    SuperAbilityType(String abilityOn, String abilityOff, String abilityPlayer,
            String abilityRefresh, String abilityPlayerOff, String localizedName) {
        this.abilityOn = abilityOn;
        this.abilityOff = abilityOff;
        this.abilityPlayer = abilityPlayer;
        this.abilityRefresh = abilityRefresh;
        this.abilityPlayerOff = abilityPlayerOff;
        this.localizedName = localizedName;
    }

    public int getCooldown() {
        return McMMOMod.getSkillTools().getSuperAbilityCooldown(this);
    }

    public int getMaxLength() {
        return McMMOMod.getGeneralConfig().getMaxLength(this);
    }

    public String getAbilityOn() {
        return abilityOn;
    }

    public String getAbilityOff() {
        return abilityOff;
    }

    public String getAbilityPlayer() {
        return abilityPlayer;
    }

    public String getAbilityPlayerOff() {
        return abilityPlayerOff;
    }

    public String getAbilityRefresh() {
        return abilityRefresh;
    }

    public String getName() {
        // Legacy used StringUtils.getPrettySuperAbilityString(this); the ported StringUtils
        // keeps only the String-based getPrettyString. name() ("SUPER_BREAKER") prettifies
        // identically ("Super Breaker").
        return StringUtils.getPrettyString(name());
    }

    public String getLocalizedName(@NotNull McLocale locale) {
        return LocaleLoader.getString(locale, localizedName);
    }

    @Override
    public String toString() {
        String baseString = name();
        String[] substrings = baseString.split("_");
        String formattedString = "";

        int size = 1;

        for (String string : substrings) {
            formattedString = formattedString.concat(StringUtils.getCapitalized(string));

            if (size < substrings.length) {
                formattedString = formattedString.concat("_");
            }

            size++;
        }

        return formattedString;
    }

    // PORT Phase 6/10: getPermissions(Player) — dropped here. In singleplayer permission
    // checks collapse to op-level/config/always-allow (Phase 6); the Bukkit Player + Permissions
    // dependency is re-added against the platform/ player adapter when abilities port.

    // PORT: blockCheck(Block) stays off this enum for good — it would drag Minecraft types into an
    // otherwise MC-free datatype. Its BERSERK branch now lives as BlockUtils#affectedByBerserk; its
    // other branches were each only a sibling BlockUtils check (affectedByGigaDrillBreaker /
    // canMakeMossy / affectedBySuperBreaker / hasWoodcuttingXP) called directly at their call site.

    /**
     * Grabs the associated SubSkillType definition for this SuperAbilityType
     *
     * @return the matching SubSkillType definition for this SuperAbilityType
     */
    public SubSkillType getSubSkillTypeDefinition() {
        return subSkillTypeDefinition;
    }
}
