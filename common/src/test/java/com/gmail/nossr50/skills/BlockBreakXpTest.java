package com.gmail.nossr50.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * The gathering rule against the real bundled {@code experience.yml} (owner ruling, TODO.md §87.C1): legacy
 * {@code BlockListener#onBlockBreak}'s order and tool gate. Herbalism first with any tool; Mining with a pickaxe or a
 * hoe; Woodcutting with an axe; Excavation with a shovel; otherwise nothing.
 */
class BlockBreakXpTest {

    @BeforeEach
    void loadConfig(@TempDir Path dir) {
        McMMOMod.setExperienceConfig(new ExperienceConfig(dir));
    }

    @AfterEach
    void clearConfig() {
        McMMOMod.setExperienceConfig(null);
    }

    private static void assertPays(String block, GatherTool tool, PrimarySkillType skill, int xp) {
        assertEquals(skill, BlockBreakXp.branch(block, tool), block + " with " + tool);
        final BlockBreakXp.Reward reward = BlockBreakXp.resolve(block, tool);
        assertEquals(new BlockBreakXp.Reward(skill, xp), reward, block + " with " + tool);
    }

    private static void assertPaysNothing(String block, GatherTool tool) {
        assertNull(BlockBreakXp.branch(block, tool), block + " with " + tool + " has a branch");
        assertNull(BlockBreakXp.resolve(block, tool), block + " with " + tool + " pays");
    }

    @Test
    void miningPaysWithAPickaxeOrAHoe() {
        assertPays("minecraft:stone", GatherTool.PICKAXE, PrimarySkillType.MINING, 15);
        assertPays("minecraft:stone", GatherTool.HOE, PrimarySkillType.MINING, 15);
        assertPays("coal_ore", GatherTool.PICKAXE, PrimarySkillType.MINING, 400);
    }

    @ParameterizedTest
    @EnumSource(value = GatherTool.class, names = {"AXE", "SHOVEL", "OTHER"})
    void miningPaysNothingWithAnyOtherTool(GatherTool tool) {
        assertPaysNothing("minecraft:stone", tool);
    }

    @Test
    void woodcuttingPaysOnlyWithAnAxe() {
        assertPays("minecraft:oak_log", GatherTool.AXE, PrimarySkillType.WOODCUTTING, 70);
    }

    @ParameterizedTest
    @EnumSource(value = GatherTool.class, names = {"PICKAXE", "HOE", "SHOVEL", "OTHER"})
    void woodcuttingPaysNothingWithAnyOtherTool(GatherTool tool) {
        assertPaysNothing("minecraft:oak_log", tool);
    }

    @Test
    void excavationPaysOnlyWithAShovel() {
        assertPays("minecraft:dirt", GatherTool.SHOVEL, PrimarySkillType.EXCAVATION, 40);
    }

    @ParameterizedTest
    @EnumSource(value = GatherTool.class, names = {"PICKAXE", "HOE", "AXE", "OTHER"})
    void excavationPaysNothingWithAnyOtherTool(GatherTool tool) {
        assertPaysNothing("minecraft:dirt", tool);
    }

    @ParameterizedTest
    @EnumSource(GatherTool.class)
    void herbalismPaysWithAnyTool(GatherTool tool) {
        assertPays("minecraft:poppy", tool, PrimarySkillType.HERBALISM, 100);
    }

    /**
     * 🔑 The three blocks the bundled config lists under Woodcutting AND Herbalism belong to Herbalism, with an axe
     * too: Herbalism is the first branch. The port before §87.C1 paid Woodcutting's figure for all three.
     */
    @ParameterizedTest
    @EnumSource(GatherTool.class)
    void blocksInTwoSkillsBelongToHerbalismWhateverTheTool(GatherTool tool) {
        assertPays("minecraft:shroomlight", tool, PrimarySkillType.HERBALISM, 250);
        assertPays("nether_wart_block", tool, PrimarySkillType.HERBALISM, 3);
        assertPays("warped_wart_block", tool, PrimarySkillType.HERBALISM, 3);
    }

    /** A block a pickaxe is meant for but experience.yml does not pay: the Mining branch (its bonus drops), no XP. */
    @Test
    void aPickaxeBlockWithNoXpIsTheMiningBranchWithNoReward() {
        assertEquals(PrimarySkillType.MINING, BlockBreakXp.branch("minecraft:cobblestone", GatherTool.PICKAXE));
        assertNull(BlockBreakXp.resolve("minecraft:cobblestone", GatherTool.PICKAXE));
        assertNull(BlockBreakXp.branch("minecraft:cobblestone", GatherTool.OTHER));
    }

    @ParameterizedTest
    @EnumSource(GatherTool.class)
    void aBlockNoSkillListsHasNoBranch(GatherTool tool) {
        assertPaysNothing("minecraft:bedrock", tool);
    }

    @Test
    void unloadedConfigHasNoBranch() {
        McMMOMod.setExperienceConfig(null);
        assertPaysNothing("minecraft:stone", GatherTool.PICKAXE);
        assertPaysNothing("minecraft:poppy", GatherTool.OTHER);
    }
}
