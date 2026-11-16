package com.gmail.nossr50.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.compat.TagDefaults;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.CombatXp.MobCategory;
import com.gmail.nossr50.util.MaterialMapStore;
import com.gmail.nossr50.util.text.ConfigStringUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * TODO.md §88.C C.2: what the tag defaults do to every consumer, against the real bundled YAML, and that an explicit
 * row (a {@code 0} or {@code false} included) beats them.
 *
 * <p>Each default is asserted beside its control: the same id with the defaults off, or the vanilla namesake, so a
 * consumer that ignores the defaults, or applies them to everything, fails.
 */
class ModDefaultsTest {

    private ExperienceConfig xp;
    private GeneralConfig general;

    /** One session's tag view: an ore per tier, a log, leaves, a crop, a sword, a pickaxe-only block. */
    private static TagDefaults sessionDefaults(boolean enabled) {
        final TagDefaults.Builder b = new TagDefaults.Builder(enabled, new int[] {0, 32, 131, 250, 1561, 2031});
        b.block("othermod:ruby_ore", List.of("c:ores", "minecraft:needs_diamond_tool", "minecraft:mineable/pickaxe"),
                null, 0);
        b.block("othermod:tin_ore", List.of("c:ores", "minecraft:needs_iron_tool", "minecraft:mineable/pickaxe"),
                null, 0);
        b.block("othermod:zinc_ore", List.of("c:ores", "minecraft:needs_stone_tool"), null, 0);
        b.block("othermod:salt_ore", List.of("c:ores"), null, 0);
        b.block("othermod:zero_ore", List.of("c:ores", "minecraft:needs_diamond_tool"), null, 0);
        b.block("othermod:five_ore", List.of("c:ores", "minecraft:needs_diamond_tool"), null, 0);
        b.block("othermod:vetoed_ore", List.of("c:ores"), null, 0);
        b.block("othermod:machine", List.of("minecraft:mineable/pickaxe"), null, 0);
        b.block("othermod:palm_log", List.of("minecraft:logs"), null, 0);
        b.block("othermod:palm_leaves", List.of("minecraft:leaves"), null, 0);
        b.block("othermod:rice", List.of("minecraft:crops"), "othermod:rice_seeds", 7);
        b.item("othermod:ruby_sword", List.of("minecraft:swords"), 1800);
        b.item("othermod:ruby_helmet", List.of("minecraft:head_armor"), 400);
        return b.build();
    }

    @BeforeEach
    void load(@TempDir Path dir) throws Exception {
        new ExperienceConfig(dir);
        new GeneralConfig(dir);
        final Path exp = dir.resolve("experience.yml");
        String yaml = Files.readString(exp);
        final String nl = yaml.contains("\r\n") ? "\r\n" : "\n";
        yaml = insertAfterOnce(yaml, "    Mining:" + nl + "        Sculk: 4" + nl,
                "        \"othermod:zero_ore\": 0" + nl + "        \"othermod:five_ore\": 5" + nl);
        yaml = insertAfterOnce(yaml, "        Multiplier:" + nl + "            Animals: 1.0" + nl,
                "            \"othermod:goblin\": 2.5" + nl + "            \"othermod:pacifist\": 0" + nl);
        yaml = replaceOnce(yaml, "        Ore_Needs_Iron_Tool: 1300", "        Ore_Needs_Iron_Tool: 777");
        Files.writeString(exp, yaml);
        final Path cfg = dir.resolve("config.yml");
        String conf = Files.readString(cfg);
        conf = insertAfterOnce(conf, "    Mining:" + nl + "        Tuff: true" + nl,
                "        \"othermod:vetoed_ore\": false" + nl);
        conf = replaceOnce(conf, "    Bonus_Drops:" + nl + "        Mining: true" + nl + "        Woodcutting: true",
                "    Bonus_Drops:" + nl + "        Mining: true" + nl + "        Woodcutting: false");
        Files.writeString(cfg, conf);
        xp = new ExperienceConfig(dir);
        general = new GeneralConfig(dir);
        McMMOMod.setExperienceConfig(xp);
        TagDefaults.install(sessionDefaults(true));
    }

    @AfterEach
    void clear() {
        McMMOMod.setExperienceConfig(null);
        TagDefaults.reset();
    }

    private static String insertAfterOnce(String text, String anchor, String insert) {
        final int at = text.indexOf(anchor);
        if (at < 0 || text.indexOf(anchor, at + 1) >= 0) {
            throw new IllegalStateException("anchor must occur exactly once: " + anchor.strip());
        }
        return text.substring(0, at + anchor.length()) + insert + text.substring(at + anchor.length());
    }

    private static String replaceOnce(String text, String anchor, String replacement) {
        return insertAfterOnce(text, anchor, "").replace(anchor, replacement);
    }

    private int miningXp(String id) {
        return xp.getXp(PrimarySkillType.MINING, ConfigStringUtils.getMaterialConfigString(id));
    }

    // --- XP -------------------------------------------------------------------

    @Test
    void aModdedOrePaysByItsHarvestTierFromTheModDefaultsKeys() {
        assertEquals(2400, miningXp("othermod:ruby_ore"));
        assertEquals(777, miningXp("othermod:tin_ore"), "read from Mod_Defaults.Mining.Ore_Needs_Iron_Tool");
        assertEquals(900, miningXp("othermod:zinc_ore"));
        assertEquals(400, miningXp("othermod:salt_ore"));
        assertEquals(0, miningXp("othermod:machine"), "pickaxe-mineable but no ore: no XP");
        TagDefaults.install(sessionDefaults(false));
        assertEquals(0, miningXp("othermod:ruby_ore"), "control: the same ore with the defaults off");
    }

    @Test
    void anExplicitRowBeatsTheTagDefaultAZeroIncluded() {
        assertEquals(5, miningXp("othermod:five_ore"), "a row beats the diamond-tier default");
        assertEquals(0, miningXp("othermod:zero_ore"), "an explicit 0 is kept for a modded key, not dropped");
        assertEquals(2400, miningXp("othermod:ruby_ore"), "control: the same tier with no row pays the default");
    }

    @Test
    void aModdedLogAndCropPayWoodcuttingAndHerbalism() {
        assertEquals(70, xp.getXp(PrimarySkillType.WOODCUTTING, "othermod:palm_log"));
        assertEquals(0, xp.getXp(PrimarySkillType.WOODCUTTING, "othermod:palm_leaves"));
        assertEquals(50, xp.getXp(PrimarySkillType.HERBALISM, "othermod:rice"));
        assertEquals(0, xp.getXp(PrimarySkillType.HERBALISM, "othermod:palm_log"));
        assertEquals(0, xp.getXp(PrimarySkillType.EXCAVATION, "othermod:rice"), "no Excavation default at all");
    }

    @Test
    void vanillaWithNoRowStaysAtZero() {
        // Cobblestone has no Mining row; nothing here may give it one.
        assertEquals(0, miningXp("minecraft:cobblestone"));
        assertEquals(2400, miningXp("minecraft:diamond_ore"), "control: vanilla rows are untouched");
    }

    // --- the gathering branch -------------------------------------------------

    @Test
    void blockBreakXpBranchesOnTheDefaults() {
        assertEquals(new BlockBreakXp.Reward(PrimarySkillType.MINING, 2400),
                BlockBreakXp.resolve("othermod:ruby_ore", GatherTool.PICKAXE));
        assertNull(BlockBreakXp.resolve("othermod:ruby_ore", GatherTool.AXE), "wrong tool");
        assertEquals(new BlockBreakXp.Reward(PrimarySkillType.WOODCUTTING, 70),
                BlockBreakXp.resolve("othermod:palm_log", GatherTool.AXE));
        assertEquals(new BlockBreakXp.Reward(PrimarySkillType.HERBALISM, 50),
                BlockBreakXp.resolve("othermod:rice", GatherTool.OTHER));
        assertEquals(PrimarySkillType.MINING, BlockBreakXp.branch("othermod:machine", GatherTool.PICKAXE),
                "a pickaxe block is Mining's (Super Breaker) though it pays nothing");
        assertNull(BlockBreakXp.resolve("othermod:machine", GatherTool.PICKAXE));
        assertNull(BlockBreakXp.branch("othermod:zero_ore", GatherTool.SHOVEL));
    }

    // --- bonus drops ----------------------------------------------------------

    @Test
    void aDefaultedBlockGetsBonusDropsUnlessARowOrTheSkillToggleSaysNo() {
        assertTrue(general.getDoubleDropsEnabled(PrimarySkillType.MINING, "othermod:salt_ore"));
        assertFalse(general.getDoubleDropsEnabled(PrimarySkillType.MINING, "othermod:vetoed_ore"),
                "an explicit false row beats the default");
        assertFalse(general.getDoubleDropsEnabled(PrimarySkillType.MINING, "othermod:machine"), "not an ore");
        assertFalse(general.getDoubleDropsEnabled(PrimarySkillType.WOODCUTTING, "othermod:palm_log"),
                "Mod_Defaults.Bonus_Drops.Woodcutting was set false");
        assertTrue(general.getDoubleDropsEnabled(PrimarySkillType.HERBALISM, "othermod:rice"));
        assertFalse(general.getDoubleDropsEnabled(PrimarySkillType.MINING, "Bedrock"),
                "a vanilla block with no row stays off");
        assertTrue(general.getDoubleDropsEnabled(PrimarySkillType.MINING, "Tuff"), "control: a vanilla row");
        TagDefaults.install(sessionDefaults(false));
        assertFalse(general.getDoubleDropsEnabled(PrimarySkillType.MINING, "othermod:salt_ore"), "defaults off");
    }

    @Test
    void theMasterSwitchDefaultsOn() {
        assertTrue(general.getModDefaultsEnabled());
    }

    /** TODO.md §88.C C.4 (owner, session 118): automatic Repair / Salvage each have a switch, under the master one. */
    @Test
    void theGearSwitchesDefaultOnAndEachTurnsOffAloneAndTheMasterTurnsOffBoth(@TempDir Path dir) throws Exception {
        assertTrue(general.getModDefaultRepair());
        assertTrue(general.getModDefaultSalvage());

        new GeneralConfig(dir);
        final Path cfg = dir.resolve("config.yml");
        final String shipped = Files.readString(cfg);
        Files.writeString(cfg, replaceOnce(shipped, "    Salvage: true", "    Salvage: false"));
        final GeneralConfig noSalvage = new GeneralConfig(dir);
        assertTrue(noSalvage.getModDefaultRepair());
        assertFalse(noSalvage.getModDefaultSalvage());

        Files.writeString(cfg, replaceOnce(shipped, "    Repair: true", "    Repair: false"));
        final GeneralConfig noRepair = new GeneralConfig(dir);
        assertFalse(noRepair.getModDefaultRepair());
        assertTrue(noRepair.getModDefaultSalvage());

        Files.writeString(cfg, replaceOnce(shipped, "Mod_Defaults:" + (shipped.contains("\r\n") ? "\r\n" : "\n")
                + "    Enabled: true", "Mod_Defaults:" + (shipped.contains("\r\n") ? "\r\n" : "\n")
                + "    Enabled: false"));
        final GeneralConfig masterOff = new GeneralConfig(dir);
        assertFalse(masterOff.getModDefaultRepair());
        assertFalse(masterOff.getModDefaultSalvage());
    }

    // --- combat ---------------------------------------------------------------

    @Test
    void anUnlistedModdedMonsterPaysTheModDefaultAndARowBeatsIt() {
        final double zombie = CombatXp.baseXp("minecraft:zombie", MobCategory.MONSTER);
        assertTrue(zombie > 0, "control");
        // Zombie is 2.0 in the shipped file, so ratios pin the multipliers without restating the x10 scalar.
        assertEquals(0.5, CombatXp.baseXp("othermod:wraith", MobCategory.MONSTER) / zombie, 1e-9,
                "Mod_Defaults.Combat.Monster 1.0");
        assertEquals(1.25, CombatXp.baseXp("othermod:goblin", MobCategory.MONSTER) / zombie, 1e-9);
        assertEquals(0.0, CombatXp.baseXp("othermod:pacifist", MobCategory.MONSTER), "an explicit 0 row");
        assertEquals(0.0, CombatXp.baseXp("minecraft:not_a_listed_mob", MobCategory.MONSTER),
                "a vanilla monster with no row still pays 0 (CombatMultiplierCoverageTest keeps them listed)");
        TagDefaults.install(sessionDefaults(false));
        assertEquals(0.0, CombatXp.baseXp("othermod:wraith", MobCategory.MONSTER), "defaults off");
    }

    // --- classification -------------------------------------------------------

    @Test
    void theStoreAnswersForModdedContentFromTheDefaults() {
        final MaterialMapStore store = McMMOMod.getMaterialMapStore();
        assertTrue(store.isSword("othermod:ruby_sword"));
        assertFalse(store.isAxe("othermod:ruby_sword"));
        assertTrue(store.isTool("othermod:ruby_sword"));
        assertEquals(4, store.getWeaponTier("othermod:ruby_sword"), "1800 durability: diamond's rung");
        assertTrue(store.isArmor("othermod:ruby_helmet"));
        assertFalse(store.isArmor("othermod:ruby_sword"));
        assertTrue(store.isOre("othermod:salt_ore"));
        assertFalse(store.isOre("othermod:machine"));
        assertTrue(store.isIntendedToolPickaxe("othermod:machine"));
        assertFalse(store.isIntendedToolPickaxe("othermod:palm_log"));
        assertTrue(store.isTreeFellerDestructible("othermod:palm_leaves"));
        assertFalse(store.isTreeFellerDestructible("othermod:palm_log"));
        assertTrue(store.isSword("iron_sword"), "control: vanilla unchanged");
        assertEquals(3, store.getWeaponTier("iron_sword"));
        TagDefaults.reset();
        assertFalse(store.isSword("othermod:ruby_sword"), "with no session defaults, nothing modded is classified");
        assertEquals(0, store.getWeaponTier("othermod:ruby_sword"));
    }
}
