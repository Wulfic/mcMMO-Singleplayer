package com.gmail.nossr50.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.CombatXp.MobCategory;
import com.gmail.nossr50.util.MaterialMapStore;
import com.gmail.nossr50.util.text.ConfigStringUtils;
import com.gmail.nossr50.util.text.RegistryKeys;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * TODO.md §88.C C.1: another mod's id never reads a vanilla row, and a player can key one by its full id.
 *
 * <p>🔴 Before C.1 every lookup stripped the namespace: {@code othermod:copper_ore} paid vanilla Copper_Ore's Mining
 * XP, {@code othermod:zombie} paid Zombie's combat multiplier, and {@code othermod:iron_sword} was an iron sword.
 * Each test below names the vanilla namesake as its control, so a test cannot pass by everything paying 0.
 */
class NamespacedKeyingTest {

    private ExperienceConfig config;

    @BeforeEach
    void loadConfigWithTwoNamespacedRows(@TempDir Path dir) throws Exception {
        new ExperienceConfig(dir);
        final Path file = dir.resolve("experience.yml");
        String yaml = Files.readString(file);
        final String nl = yaml.contains("\r\n") ? "\r\n" : "\n";
        yaml = insertAfterOnce(yaml, "    Mining:" + nl + "        Sculk: 4" + nl,
                "        \"othermod:diamond_ore\": 5" + nl);
        yaml = insertAfterOnce(yaml, "        Multiplier:" + nl + "            Animals: 1.0" + nl,
                "            \"othermod:goblin\": 2.5" + nl);
        Files.writeString(file, yaml);
        config = new ExperienceConfig(dir);
        McMMOMod.setExperienceConfig(config);
    }

    @AfterEach
    void clearConfig() {
        McMMOMod.setExperienceConfig(null);
    }

    private static String insertAfterOnce(String text, String anchor, String insert) {
        final int at = text.indexOf(anchor);
        if (at < 0 || text.indexOf(anchor, at + 1) >= 0) {
            throw new IllegalStateException("anchor must occur exactly once in experience.yml: " + anchor.strip());
        }
        return text.substring(0, at + anchor.length()) + insert + text.substring(at + anchor.length());
    }

    @Test
    void aQuotedNamespacedYamlKeyIsReadWholeBesideTheVanillaRow() {
        assertEquals(5, config.getXp(PrimarySkillType.MINING,
                ConfigStringUtils.getMaterialConfigString("othermod:diamond_ore")));
        assertEquals(2400, config.getXp(PrimarySkillType.MINING,
                ConfigStringUtils.getMaterialConfigString("minecraft:diamond_ore")), "the vanilla row is untouched");
    }

    @Test
    void aModdedOreNoOneKeyedPaysNothingWhereItsVanillaNamesakePays() {
        assertEquals(new BlockBreakXp.Reward(PrimarySkillType.MINING, 1400),
                BlockBreakXp.resolve("minecraft:copper_ore", GatherTool.PICKAXE), "control: vanilla copper ore pays");
        assertNull(BlockBreakXp.resolve("othermod:copper_ore", GatherTool.PICKAXE),
                "another mod's copper_ore must not read vanilla's Copper_Ore row");
        assertNull(BlockBreakXp.branch("othermod:copper_ore", GatherTool.PICKAXE),
                "and is not Mining's block at all until it is keyed (or C.2's tag default lands)");
    }

    @Test
    void aModdedOreThePlayerKeyedPaysItsOwnRowNotTheVanillaOne() {
        assertEquals(new BlockBreakXp.Reward(PrimarySkillType.MINING, 5),
                BlockBreakXp.resolve("othermod:diamond_ore", GatherTool.PICKAXE));
        assertEquals(new BlockBreakXp.Reward(PrimarySkillType.MINING, 2400),
                BlockBreakXp.resolve("minecraft:diamond_ore", GatherTool.PICKAXE));
    }

    @Test
    void aModdedMonsterNoOneKeyedDoesNotPayItsVanillaNamesakesMultiplier() {
        assertTrue(CombatXp.baseXp("minecraft:zombie", MobCategory.MONSTER) > 0, "control: vanilla zombie pays");
        assertEquals(0.0, CombatXp.baseXp("othermod:zombie", MobCategory.MONSTER),
                "with no tag defaults installed an unlisted modded monster pays 0 (C.2's 1.0: ModDefaultsTest)");
    }

    @Test
    void aModdedMonsterThePlayerKeyedPaysItsOwnMultiplier() {
        // Zombie is 2.0 in the shipped file, so the ratio pins goblin's 2.5 without restating the x10 scalar.
        assertEquals(1.25, CombatXp.baseXp("othermod:goblin", MobCategory.MONSTER)
                / CombatXp.baseXp("minecraft:zombie", MobCategory.MONSTER), 1e-9);
    }

    @Test
    void theVanillaClassificationTablesAnswerForMinecraftIdsOnly() {
        final MaterialMapStore store = McMMOMod.getMaterialMapStore();
        assertTrue(store.isSword(RegistryKeys.key("minecraft:iron_sword")), "control");
        assertFalse(store.isSword(RegistryKeys.key("othermod:iron_sword")));
        assertTrue(store.isOre(RegistryKeys.key("minecraft:diamond_ore")), "control");
        assertFalse(store.isOre(RegistryKeys.key("othermod:diamond_ore")));
        assertEquals(0, store.getWeaponTier(RegistryKeys.key("othermod:netherite_sword")));
        assertTrue(store.getWeaponTier(RegistryKeys.key("minecraft:netherite_sword")) > 0, "control");
    }
}
