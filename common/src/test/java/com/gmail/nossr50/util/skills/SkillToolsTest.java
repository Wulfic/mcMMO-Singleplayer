package com.gmail.nossr50.util.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import org.junit.jupiter.api.Test;

/**
 * MC-free coverage for the ported {@link SkillTools} relationship registry and the two enums it
 * binds together ({@link SubSkillType}, {@link SuperAbilityType}). All of this is derived from the
 * enum constants + the (English) locale bundle, so it constructs standalone with no world session
 * and no loaded config — the config-backed getters are exercised via {@code GeneralConfigTest}.
 */
class SkillToolsTest {

    private final SkillTools skillTools = new SkillTools();

    @Test
    void everySubSkillResolvesToItsNamePrefixParent() {
        for (SubSkillType subSkill : SubSkillType.values()) {
            PrimarySkillType parent = skillTools.getPrimarySkillBySubSkill(subSkill);
            assertNotNull(parent, () -> subSkill + " has no parent skill");
            String prefix = subSkill.name().substring(0, subSkill.name().indexOf('_'));
            assertTrue(parent.name().equalsIgnoreCase(prefix),
                    () -> subSkill + " -> " + parent + " but prefix was " + prefix);
        }
    }

    @Test
    void primarySkillChildrenContainTheirSubSkills() {
        assertTrue(skillTools.getSubSkills(PrimarySkillType.MINING)
                .contains(SubSkillType.MINING_SUPER_BREAKER));
        assertTrue(skillTools.getSubSkills(PrimarySkillType.SWORDS)
                .contains(SubSkillType.SWORDS_SERRATED_STRIKES));
    }

    @Test
    void everySuperAbilityResolvesToAParent() {
        for (SuperAbilityType ability : SuperAbilityType.values()) {
            assertNotNull(skillTools.getPrimarySkillBySuperAbility(ability),
                    () -> ability + " has no parent skill");
        }
        assertSame(PrimarySkillType.MINING,
                skillTools.getPrimarySkillBySuperAbility(SuperAbilityType.SUPER_BREAKER));
        assertSame(PrimarySkillType.MINING,
                skillTools.getPrimarySkillBySuperAbility(SuperAbilityType.BLAST_MINING));
    }

    @Test
    void mainActivatedAbilityIgnoresBlastMining() {
        // Mining owns both SUPER_BREAKER and BLAST_MINING; the "main" (tool-readying) ability
        // map must resolve to SUPER_BREAKER, not BLAST_MINING.
        assertSame(SuperAbilityType.SUPER_BREAKER,
                skillTools.getSuperAbility(PrimarySkillType.MINING));
    }

    @Test
    void toolMapMatchesLegacyAssignments() {
        assertSame(ToolType.PICKAXE, skillTools.getPrimarySkillToolType(PrimarySkillType.MINING));
        assertSame(ToolType.AXE, skillTools.getPrimarySkillToolType(PrimarySkillType.AXES));
        assertSame(ToolType.AXE, skillTools.getPrimarySkillToolType(PrimarySkillType.WOODCUTTING));
        assertSame(ToolType.FISTS, skillTools.getPrimarySkillToolType(PrimarySkillType.UNARMED));
        // Archery's bow readies Explosive Shot (88.E E.2); skills without a readying tool have no mapping.
        assertSame(ToolType.BOW, skillTools.getPrimarySkillToolType(PrimarySkillType.ARCHERY));
        // Crossbows' crossbow readies Super Shotgun (E.3).
        assertSame(ToolType.CROSSBOW, skillTools.getPrimarySkillToolType(PrimarySkillType.CROSSBOWS));
        // Tridents' trident readies Tempest (E.4).
        assertSame(ToolType.TRIDENTS, skillTools.getPrimarySkillToolType(PrimarySkillType.TRIDENTS));
        // Spears' spear readies Skewer (E.5).
        assertSame(ToolType.SPEARS, skillTools.getPrimarySkillToolType(PrimarySkillType.SPEARS));
        assertNull(skillTools.getPrimarySkillToolType(PrimarySkillType.FISHING));
    }

    @Test
    void childSkillClassification() {
        assertTrue(SkillTools.isChildSkill(PrimarySkillType.SALVAGE));
        assertTrue(SkillTools.isChildSkill(PrimarySkillType.SMELTING));
        // The three movement skills are ordinary XP-bearing primaries. Until 2026-08-17 a fourth,
        // derived AGILITY child skill sat on top of them holding the mean of all three; retiring it
        // is why the child count below is 2 and not 3.
        assertFalse(SkillTools.isChildSkill(PrimarySkillType.PARKOUR));
        assertFalse(SkillTools.isChildSkill(PrimarySkillType.SWIMMING));
        assertFalse(SkillTools.isChildSkill(PrimarySkillType.FLYING));
        assertFalse(SkillTools.isChildSkill(PrimarySkillType.MINING));
        // Stealth is a standalone primary, not a fourth Agility movement domain: its payoff is
        // not-being-seen rather than locomotion, and it earns its own XP from sneak distance.
        assertFalse(SkillTools.isChildSkill(PrimarySkillType.STEALTH));
        // Unarmored is standalone too — it earns its own XP from damage taken, and nothing derives
        // its level from anything else.
        assertFalse(SkillTools.isChildSkill(PrimarySkillType.UNARMORED));
        // Hunter is standalone: it earns its own XP from kills, and its second (mastery) axis is a
        // per-mob counter that no parent skill could possibly derive.
        assertFalse(SkillTools.isChildSkill(PrimarySkillType.HUNTER));
        // 2 of them children -- Salvage and Smelting. Re-derived from the enum rather than
        // hardcoded, so adding a skill without deciding whether it is a child cannot silently pass.
        assertEquals(2, skillTools.getChildSkills().size());
        assertEquals(PrimarySkillType.values().length - 2, SkillTools.NON_CHILD_SKILLS.size());
    }

    @Test
    void childSkillParents() {
        assertEquals(SkillTools.SALVAGE_PARENTS,
                skillTools.getChildSkillParents(PrimarySkillType.SALVAGE));
        assertEquals(SkillTools.SMELTING_PARENTS,
                skillTools.getChildSkillParents(PrimarySkillType.SMELTING));
        assertThrows(IllegalArgumentException.class,
                () -> skillTools.getChildSkillParents(PrimarySkillType.MINING));
    }

    @Test
    void combatSkillsPinnedToCurrentGameVersion() {
        // MC 1.21.11 target: Spears + Maces present, 10 combat skills total.
        assertEquals(10, skillTools.getCombatSkills().size());
        assertTrue(skillTools.getCombatSkills().contains(PrimarySkillType.SPEARS));
        assertTrue(skillTools.getCombatSkills().contains(PrimarySkillType.MACES));
        // Hunter belongs here despite owning no weapon: membership of this list is what wires the
        // Enabled_For_PVE/Enabled_For_PVP switches and the /mcstats grouping, both of which it wants.
        // Contrast Unarmored, which is defensive and deliberately sits in MISC_SKILLS instead.
        assertTrue(skillTools.getCombatSkills().contains(PrimarySkillType.HUNTER));
    }

    @Test
    void matchSkillIsCaseInsensitiveAndNullForUnknown() {
        assertSame(PrimarySkillType.MINING, skillTools.matchSkill("mining"));
        assertSame(PrimarySkillType.WOODCUTTING, skillTools.matchSkill("WoodCutting"));
        assertNull(skillTools.matchSkill("not_a_skill"));
        assertNull(skillTools.matchSkill("all"));
    }

    @Test
    void superAbilityToStringAndPrettyName() {
        assertEquals("Super_Breaker", SuperAbilityType.SUPER_BREAKER.toString());
        assertEquals("Super Breaker", SuperAbilityType.SUPER_BREAKER.getName());
    }

    @Test
    void subSkillNiceNameStripsParentPrefix() {
        assertEquals("SuperBreaker",
                SubSkillType.MINING_SUPER_BREAKER.getNiceNameNoSpaces(
                        SubSkillType.MINING_SUPER_BREAKER));
        // getParentSkill routes through the lazily-built McMMOMod.getSkillTools().
        assertSame(PrimarySkillType.MINING, SubSkillType.MINING_SUPER_BREAKER.getParentSkill());
    }
}
