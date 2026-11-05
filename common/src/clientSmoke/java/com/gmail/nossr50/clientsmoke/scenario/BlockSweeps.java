package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.testableOnlyIf;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.player.PlayerLevelUtils;
import com.gmail.nossr50.util.text.ConfigStringUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * What every block-break scenario shares (TODO.md §87.B, §87.C1): the arena's two block positions, the block lists
 * from this Minecraft's registry and mcMMO's config, standing one block alone, the configured XP, a level that holds a
 * gain, and the gathering rule restated from legacy.
 */
final class BlockSweeps {

    /** The face of the arena's blocks that looks back at the player (who stands at x - 2, facing +x). */
    static final Direction FACE = Direction.WEST;
    /** Where dropped items are counted and cleared, around the broken block. */
    static final double DROP_RADIUS = 4.0D;
    /** A sweep over every configured block. */
    static final int SWEEP_TIMEOUT_TICKS = 20 * 600;

    private BlockSweeps() {
    }

    static BlockPos first(ScenarioContext ctx) {
        return ctx.at(2, 0, 0);
    }

    static BlockPos second(ScenarioContext ctx) {
        return ctx.at(2, 0, 1);
    }

    static String name(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).getPath();
    }

    static String name(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getPath();
    }

    static String configName(Block block) {
        return ConfigStringUtils.getMaterialConfigString(name(block));
    }

    /** Every block of this Minecraft that experience.yml pays {@code skill} XP for. */
    static List<Block> xpBlocks(PrimarySkillType skill) {
        final ExperienceConfig experience = McMMOMod.getExperienceConfig();
        final List<Block> blocks = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (experience.getXp(skill, configName(block)) > 0) {
                blocks.add(block);
            }
        }
        return blocks;
    }

    /** The configured XP for one break that {@code skill} is paid for, after its own and the global multipliers. */
    static float expectedXp(PrimarySkillType skill, Block block) {
        return scaledXp(skill, McMMOMod.getExperienceConfig().getXp(skill, configName(block)));
    }

    /** {@code raw} configured XP for {@code skill}, after its own and the global multipliers. */
    static float scaledXp(PrimarySkillType skill, double raw) {
        final ExperienceConfig experience = McMMOMod.getExperienceConfig();
        return (float) (raw * experience.getFormulaSkillModifier(skill)
                * experience.getExperienceGainsGlobalMultiplier());
    }

    /**
     * Server thread: {@code skill} at the lowest level, from the early-game cutoff up, where {@code gain} cannot
     * complete a level, so the raw XP afterwards is the gain itself. From the cutoff up the early-game boost no
     * longer applies.
     */
    static void levelThatHolds(ScenarioContext ctx, PrimarySkillType skill, float gain) {
        final PlayerProfile profile = ctx.profile();
        int level = PlayerLevelUtils.EARLY_GAME_CUTOFF;
        ctx.setLevel(skill, level);
        while (profile.getXpToLevel(skill) <= gain) {
            require(level < 10_000, "no " + skill + " level below 10000 holds a gain of " + gain + " XP");
            ctx.setLevel(skill, ++level);
        }
    }

    /**
     * The chance advanced.yml promises for a dynamic sub-skill at {@code level}: ChanceMax reached at MaxBonusLevel,
     * linear below it (the file's own comments). Computed here, never through mcMMO's ProbabilityUtil.
     */
    static double configuredChance(SubSkillType subSkill, int level) {
        final AdvancedConfig advanced = McMMOMod.getAdvancedConfig();
        final double max = advanced.getMaxBonusLevel(subSkill);
        final double ceiling = advanced.getMaximumProbability(subSkill) / 100.0D;
        return max <= 0 ? ceiling : Math.min(level / max, 1.0D) * ceiling;
    }

    static void requireUnthrottledXp() {
        require(!McMMOMod.getExperienceConfig().getDiminishedReturnsEnabled(), "Diminished_Returns is on in "
                + "experience.yml, so a gain depends on the gains before it");
    }

    /**
     * The gathering rule, restated here from legacy {@code BlockListener#onBlockBreak} ({@code legacy/}, the
     * {@code if / else if} chain) and NOT read from mcMMO's own {@code BlockBreakXp}, so a scenario that holds mcMMO
     * to it is not mcMMO grading itself (owner ruling, TODO.md §87.C1): the skill paid for breaking {@code block} with
     * {@code tool}, or null when none is. Herbalism with anything; Mining with a pickaxe or a hoe; Woodcutting with an
     * axe; Excavation with a shovel. The tools are vanilla's own item tags, not mcMMO's material lists.
     */
    static @Nullable PrimarySkillType legacyPayer(Block block, ItemStack tool) {
        final ExperienceConfig experience = McMMOMod.getExperienceConfig();
        final String config = configName(block);
        if (experience.getXp(PrimarySkillType.HERBALISM, config) > 0) {
            return PrimarySkillType.HERBALISM;
        }
        if ((tool.is(ItemTags.PICKAXES) || tool.is(ItemTags.HOES))
                && experience.getXp(PrimarySkillType.MINING, config) > 0) {
            return PrimarySkillType.MINING;
        }
        if (tool.is(ItemTags.AXES) && experience.getXp(PrimarySkillType.WOODCUTTING, config) > 0) {
            return PrimarySkillType.WOODCUTTING;
        }
        if (tool.is(ItemTags.SHOVELS) && experience.getXp(PrimarySkillType.EXCAVATION, config) > 0) {
            return PrimarySkillType.EXCAVATION;
        }
        return null;
    }

    /** {@code item} with Efficiency V: every block of the tool's own kind breaks with it in seconds. */
    static ItemStack efficient(ScenarioContext ctx, Item item) {
        final ItemStack stack = new ItemStack(item);
        stack.enchant(ctx.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.EFFICIENCY), 5);
        return stack;
    }

    /**
     * Server thread: clear the arena around {@code pos} (drops, monsters, a fluid or a block an earlier item left)
     * and stand {@code block} there alone. A block that cannot is a skip, named in the PASS line.
     */
    static BlockState placeAlone(ScenarioContext ctx, BlockPos pos, Block block) {
        ctx.clearAround(pos, DROP_RADIUS + 2.0D);
        // The whole arena above the ground, the player's own column included: a fluid an earlier item left (a
        // waterlogged block breaks into a water source) would put the player in water, and mining in water is 1/25
        // speed (measured, §87.B: every multi-tick break after one waterlogged sculk vein timed out).
        for (BlockPos around : BlockPos.betweenClosed(ctx.origin().offset(-1, 0, -2), pos.offset(1, 2, 2))) {
            if (!ctx.level().getBlockState(around).isAir()) {
                ctx.level().setBlockAndUpdate(around, Blocks.AIR.defaultBlockState());
            }
        }
        // The default state first; else the first of its dry states that stands here (a sculk vein facing the ground).
        BlockState state = block.defaultBlockState();
        if (!state.canSurvive(ctx.level(), pos)) {
            state = block.getStateDefinition().getPossibleStates().stream()
                    .filter(candidate -> candidate.getFluidState().isEmpty())
                    .filter(candidate -> candidate.canSurvive(ctx.level(), pos)).findFirst().orElse(state);
        }
        testableOnlyIf(state.canSurvive(ctx.level(), pos), "no state of it can stand alone on "
                + name(ctx.level().getBlockState(pos.below()).getBlock()));
        ctx.level().setBlockAndUpdate(pos, state);
        testableOnlyIf(ctx.level().getBlockState(pos).is(block), "did not stay placed (became "
                + ctx.level().getBlockState(pos) + ")");
        return state;
    }
}
