package com.gmail.nossr50.skills;

import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.BlockRules;
import com.gmail.nossr50.util.text.ConfigStringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The gathering rule: which skill a broken block belongs to, given the tool that broke it, and the XP that skill pays
 * for it from {@code experience.yml}.
 *
 * <p>It is legacy {@code BlockListener#onBlockBreak}'s {@code if / else if} chain (owner ruling, TODO.md §87.C1):
 * <ol>
 *   <li><b>Herbalism</b>, with any tool, for a block with Herbalism XP;</li>
 *   <li><b>Mining</b>, with a pickaxe or a hoe, for a block with Mining XP or one a pickaxe is meant for
 *       ({@link BlockRules#affectedBySuperBreaker});</li>
 *   <li><b>Woodcutting</b>, with an axe, for a block with Woodcutting XP;</li>
 *   <li><b>Excavation</b>, with a shovel, for a block with Excavation XP.</li>
 * </ol>
 * The first branch that matches owns the break: its XP, and its skill's bonus drops, treasures and super-ability block
 * work. No branch, no reward. 🔑 The order is not theoretical: the bundled config lists Shroomlight and the Nether /
 * Warped Wart Blocks under both Woodcutting and Herbalism, and they belong to Herbalism even when broken with an axe.
 *
 * <p>Kept MC-free (a registry-path string and a {@link GatherTool}), so the rule is unit-tested against the real
 * bundled {@code experience.yml}.
 */
public final class BlockBreakXp {

    /** A resolved block-break XP reward: which skill earns it and how much. */
    public record Reward(@NotNull PrimarySkillType skill, int xp) {
    }

    private BlockBreakXp() {
    }

    /**
     * The gathering skill that owns breaking this block with this tool, or {@code null} when none does (configs not
     * loaded, a block no skill lists, or the wrong tool for the skill that lists it).
     *
     * @param blockRegistryId the broken block's registry id ({@code "minecraft:oak_log"} or a bare {@code "oak_log"})
     * @param tool            what broke it
     */
    public static @Nullable PrimarySkillType branch(@NotNull String blockRegistryId, @NotNull GatherTool tool) {
        final ExperienceConfig config = McMMOMod.getExperienceConfig();
        if (config == null) {
            return null;
        }
        final String materialConfigString = ConfigStringUtils.getMaterialConfigString(blockRegistryId);
        if (config.getXp(PrimarySkillType.HERBALISM, materialConfigString) > 0) {
            return PrimarySkillType.HERBALISM;
        }
        if ((tool == GatherTool.PICKAXE || tool == GatherTool.HOE)
                && BlockRules.affectedBySuperBreaker(stripNamespace(blockRegistryId))) {
            return PrimarySkillType.MINING;
        }
        if (tool == GatherTool.AXE && config.getXp(PrimarySkillType.WOODCUTTING, materialConfigString) > 0) {
            return PrimarySkillType.WOODCUTTING;
        }
        if (tool == GatherTool.SHOVEL && config.getXp(PrimarySkillType.EXCAVATION, materialConfigString) > 0) {
            return PrimarySkillType.EXCAVATION;
        }
        return null;
    }

    /**
     * The XP reward for breaking this block with this tool: the {@link #branch}'s skill and that skill's configured XP
     * for the block, or {@code null} when there is no branch or the branch pays nothing (a block a pickaxe is meant
     * for but experience.yml does not list, such as cobblestone, is the Mining branch with no XP).
     */
    public static @Nullable Reward resolve(@NotNull String blockRegistryId, @NotNull GatherTool tool) {
        final PrimarySkillType skill = branch(blockRegistryId, tool);
        if (skill == null) {
            return null;
        }
        final int xp = McMMOMod.getExperienceConfig().getXp(skill,
                ConfigStringUtils.getMaterialConfigString(blockRegistryId));
        return xp > 0 ? new Reward(skill, xp) : null;
    }

    private static String stripNamespace(String blockRegistryId) {
        final int colon = blockRegistryId.indexOf(':');
        return colon < 0 ? blockRegistryId : blockRegistryId.substring(colon + 1);
    }
}
