package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.testableOnlyIf;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.player.PlayerLevelUtils;
import com.gmail.nossr50.util.skills.RankUtils;
import com.gmail.nossr50.util.text.ConfigStringUtils;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Mining end to end (TODO.md §87.B, revised scope): every block experience.yml pays Mining for, every block
 * config.yml gives Mining bonus drops, the Double Drops / Mother Lode / Super Breaker chances pinned at their
 * boundaries, creative paying nothing, and Super Breaker's whole cycle. Every block list, level, rank, chance and XP
 * figure is read from mcMMO's config and this Minecraft's block registry at run time, never written here. Every
 * scenario also asserts something only mcMMO does (XP paid, a bonus round asked for, a tool readied), so none can pass
 * under the unhooked control.
 */
final class MiningScenarios {

    /** The face of the arena's blocks that looks back at the player (who stands at x - 2, facing +x). */
    private static final Direction FACE = Direction.WEST;
    /** Where dropped items are counted and cleared, around the broken block. */
    private static final double DROP_RADIUS = 4.0D;
    /** How many times vanilla's own drop is rolled to learn its range before a drop scenario counts against it. */
    private static final int VANILLA_DROP_SAMPLES = 32;
    /** A bound on Super Breaker's length at the levels used here, so a FAIL, not a hang. */
    private static final int ABILITY_END_TIMEOUT_TICKS = 20 * 60;
    /** Seconds of Super Breaker the drop-rate scenario needs for its breaks. */
    private static final int SUPER_BREAKER_SECONDS_NEEDED = 10;
    /** A sweep over every configured block. */
    private static final int SWEEP_TIMEOUT_TICKS = 20 * 600;

    private MiningScenarios() {
    }

    static List<Scenario> all() {
        return List.of(
                xpEveryBlock(),
                creativePaysNothing(),
                doubleDropsEveryBlock(Rolls.Mode.ON),
                doubleDropsEveryBlock(Rolls.Mode.OFF),
                doubleDropsRate(),
                motherLodeRate(),
                superBreakerDropRate(),
                superBreaker());
    }

    private static BlockPos first(ScenarioContext ctx) {
        return ctx.at(2, 0, 0);
    }

    private static BlockPos second(ScenarioContext ctx) {
        return ctx.at(2, 0, 1);
    }

    // --- the block lists, from this Minecraft's registry and mcMMO's config ------------------------------------------

    private static String name(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).getPath();
    }

    private static String configName(Block block) {
        return ConfigStringUtils.getMaterialConfigString(name(block));
    }

    /** Every block of this Minecraft that experience.yml pays Mining XP for. */
    private static List<Block> miningXpBlocks() {
        final ExperienceConfig experience = McMMOMod.getExperienceConfig();
        final List<Block> blocks = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (experience.getXp(PrimarySkillType.MINING, configName(block)) > 0) {
                blocks.add(block);
            }
        }
        return blocks;
    }

    /** Server thread: every block config.yml's Bonus_Drops.Mining switches on, minus the ones mcMMO refuses. */
    private static List<Block> miningBonusDropBlocks(ScenarioContext ctx) {
        final List<Block> blocks = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (McMMOMod.getGeneralConfig().getDoubleDropsEnabled(PrimarySkillType.MINING, configName(block))
                    && !ctx.mmo().getMiningManager().isDropIllegal(name(block))) {
                blocks.add(block);
            }
        }
        return blocks;
    }

    // --- shared steps ----------------------------------------------------------------------------------------------

    /**
     * Server thread: clear the arena around {@code pos} (drops, monsters, a fluid or a block an earlier item left)
     * and stand {@code block} there alone. A block that cannot is a skip, named in the PASS line.
     */
    private static BlockState placeAlone(ScenarioContext ctx, BlockPos pos, Block block) {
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

    /** The configured XP for one Mining break, after the per-skill and global multipliers. */
    private static float expectedXp(Block block) {
        final ExperienceConfig experience = McMMOMod.getExperienceConfig();
        return (float) (experience.getXp(PrimarySkillType.MINING, configName(block))
                * experience.getFormulaSkillModifier(PrimarySkillType.MINING)
                * experience.getExperienceGainsGlobalMultiplier());
    }

    /**
     * Server thread: Mining at the lowest level, from the early-game cutoff up, where {@code gain} cannot complete a
     * level, so the raw XP afterwards is the gain itself. From the cutoff up the early-game boost no longer applies.
     */
    private static void levelThatHolds(ScenarioContext ctx, float gain) {
        final PlayerProfile profile = ctx.profile();
        int level = PlayerLevelUtils.EARLY_GAME_CUTOFF;
        ctx.setLevel(PrimarySkillType.MINING, level);
        while (profile.getXpToLevel(PrimarySkillType.MINING) <= gain) {
            require(level < 10_000, "no Mining level below 10000 holds a gain of " + gain + " XP");
            ctx.setLevel(PrimarySkillType.MINING, ++level);
        }
    }

    /**
     * The chance advanced.yml promises for a dynamic sub-skill at {@code level}: ChanceMax reached at MaxBonusLevel,
     * linear below it (the file's own comments). Computed here, never through mcMMO's ProbabilityUtil.
     */
    private static double configuredChance(SubSkillType subSkill, int level) {
        final AdvancedConfig advanced = McMMOMod.getAdvancedConfig();
        final double max = advanced.getMaxBonusLevel(subSkill);
        final double ceiling = advanced.getMaximumProbability(subSkill) / 100.0D;
        return max <= 0 ? ceiling : Math.min(level / max, 1.0D) * ceiling;
    }

    private static void requireUnthrottledXp() {
        require(!McMMOMod.getExperienceConfig().getDiminishedReturnsEnabled(), "Diminished_Returns is on in "
                + "experience.yml, so a gain depends on the gains before it");
    }

    // --- XP --------------------------------------------------------------------------------------------------------

    /**
     * Every block experience.yml pays Mining for, broken alone in survival with a netherite pickaxe: Mining gains
     * exactly the configured figure times its multipliers, and no other skill moves.
     */
    static Scenario xpEveryBlock() {
        final List<Block> blocks = new ArrayList<>();
        return new Scenario("mining.xp.every_block", "the unhooked control: a break nobody hooks pays nothing",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("check the config and list the blocks", ctx -> {
                    requireUnthrottledXp();
                    blocks.addAll(miningXpBlocks());
                }),
                Step.each("Mining XP blocks", ctx -> blocks, MiningScenarios::name, block -> {
                    final float expected = expectedXp(block);
                    final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
                    return Step.sequence(name(block), List.of(
                            Step.server("place it alone", ctx -> {
                                placeAlone(ctx, first(ctx), block);
                                ctx.holdInMainHand(ctx.fastNetheritePickaxe());
                                levelThatHolds(ctx, expected);
                                before.putAll(ctx.skillSnapshot());
                            }),
                            Actions.breakBlock("break it", MiningScenarios::first, FACE),
                            Step.server("score the XP", ctx -> {
                                final List<String> moved = ctx.movedSince(before);
                                final float gained = ctx.xp(PrimarySkillType.MINING);
                                check(Math.abs(gained - expected) < 0.001F, "Mining gained " + gained
                                        + " XP; experience.yml says " + expected + " (skills that moved: " + moved + ")");
                                check(moved.size() == 1, "skills other than Mining moved: " + moved);
                            })));
                })));
    }

    /**
     * Creative pays nothing (§87.A M3): a creative break gives no XP and no bonus round even with every roll forced to
     * succeed; then the same player in survival is paid for the same block, which keeps this failing under the control.
     */
    static Scenario creativePaysNothing() {
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final int[] rounds = new int[1];
        return new Scenario("mining.xp.creative", "the same player, switched to survival, is paid for the same block",
                List.of(
                Step.server("set up: creative, an iron pickaxe, two stone blocks, every roll forced ON", ctx -> {
                    requireUnthrottledXp();
                    ctx.setLevel(PrimarySkillType.MINING, Math.max(1, RankUtils.getUnlockLevel(
                            SubSkillType.MINING_DOUBLE_DROPS)));
                    ctx.holdInMainHand(new ItemStack(Items.IRON_PICKAXE));
                    ctx.place(first(ctx), Blocks.STONE.defaultBlockState());
                    ctx.place(second(ctx), Blocks.STONE.defaultBlockState());
                    ctx.player().setGameMode(GameType.CREATIVE);
                    Rolls.set(Rolls.Mode.ON);
                }),
                Step.untilClient("the client plays in CREATIVE", ctx -> ctx.minecraft().gameMode != null
                        && ctx.minecraft().gameMode.getPlayerMode() == GameType.CREATIVE, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Step.server("note the state", ctx -> {
                    before.putAll(ctx.skillSnapshot());
                    rounds[0] = ctx.forwards(ScenarioContext.BONUS_ROUNDS);
                }),
                Actions.breakBlock("break the first stone in creative", MiningScenarios::first, FACE),
                Step.waitTicks(2),
                Step.server("creative paid nothing; now survival", ctx -> {
                    check(ctx.movedSince(before).isEmpty(), "a creative break moved " + ctx.movedSince(before));
                    check(ctx.forwards(ScenarioContext.BONUS_ROUNDS) == rounds[0], "a creative break got a bonus drop");
                    ctx.player().setGameMode(GameType.SURVIVAL);
                }),
                Step.untilClient("the client plays in SURVIVAL", ScenarioContext::clientInSurvival, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Actions.breakBlock("break the second stone in survival", MiningScenarios::second, FACE),
                Step.server("survival paid", ctx -> {
                    check(ctx.xp(PrimarySkillType.MINING) > 0.0F, "the survival break after the creative one paid no "
                            + "Mining XP");
                    final int asked = ctx.forwards(ScenarioContext.BONUS_ROUNDS) - rounds[0];
                    check(asked == 1, "the survival break with every roll forced ON got " + asked + " bonus rounds, "
                            + "not 1");
                })));
    }

    // --- bonus drops: every block ----------------------------------------------------------------------------------

    /**
     * Every Bonus_Drops.Mining block at Double Drops' unlock (below Mother Lode's), broken alone. ON: mcMMO asks for
     * exactly one bonus round and each item lands within twice vanilla's own range for that block and tool. OFF: no
     * round, and each item within vanilla's range. Both check mcMMO rolled for the block, so the OFF twin cannot pass
     * on a break mcMMO never saw, and that Mining XP was paid wherever experience.yml pays it.
     */
    static Scenario doubleDropsEveryBlock(Rolls.Mode mode) {
        final boolean on = mode == Rolls.Mode.ON;
        final String id = "mining.double_drops.every_block." + (on ? "on" : "off");
        final String twin = "mining.double_drops.every_block." + (on ? "off" : "on");
        final int rounds = on ? 1 : 0;
        final List<Block> blocks = new ArrayList<>();
        final int[] unlock = new int[1];
        return new Scenario(id, Scenario.TWIN + twin, SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("check the ranks and list the blocks", ctx -> {
                    unlock[0] = Math.max(1, RankUtils.getUnlockLevel(SubSkillType.MINING_DOUBLE_DROPS));
                    final int motherLode = RankUtils.getUnlockLevel(SubSkillType.MINING_MOTHER_LODE);
                    require(unlock[0] < motherLode, "Mother Lode unlocks at " + motherLode + ", at or below Double "
                            + "Drops' " + unlock[0] + ", so a forced triple would confound the count");
                    blocks.addAll(miningBonusDropBlocks(ctx));
                }),
                Step.each("Mining bonus-drop blocks", ctx -> blocks, MiningScenarios::name,
                        block -> bonusDropItem(block, mode, rounds, unlock))));
    }

    private static Step bonusDropItem(Block block, Rolls.Mode mode, int expectedRounds, int[] level) {
        final Map<Item, int[]> vanilla = new HashMap<>();
        final Map<Item, Integer> before = new HashMap<>();
        final int[] roundsBefore = new int[1];
        final int[] drawsBefore = new int[1];
        return Step.sequence(name(block), List.of(
                Step.server("place it alone and learn vanilla's drop", ctx -> {
                    final BlockState state = placeAlone(ctx, first(ctx), block);
                    ctx.holdInMainHand(ctx.fastNetheritePickaxe());
                    ctx.setLevel(PrimarySkillType.MINING, level[0]);
                    vanilla.putAll(ctx.sampleVanillaDrops(state, first(ctx), VANILLA_DROP_SAMPLES));
                    testableOnlyIf(!vanilla.isEmpty(), "vanilla drops nothing for it with a netherite pickaxe");
                    testableOnlyIf(vanilla.values().stream().anyMatch(range -> range[0] > 0), "vanilla's drop can be "
                            + "nothing at all, so a bonus cannot be counted in the world");
                    for (Item item : vanilla.keySet()) {
                        before.put(item, ctx.countItems(item, first(ctx), DROP_RADIUS));
                    }
                    roundsBefore[0] = ctx.forwards(ScenarioContext.BONUS_ROUNDS);
                    drawsBefore[0] = Rolls.forcedDraws();
                    Rolls.set(mode);
                }),
                Actions.breakBlock("break it", MiningScenarios::first, FACE),
                Step.waitTicks(2),
                Step.server("score the drops", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    // The proof mcMMO processed the break is its roll, not its XP: config.yml gives bonus drops to
                    // blocks experience.yml pays nothing for (cobblestone, polished basalt; measured, §87.B).
                    check(Rolls.forcedDraws() > drawsBefore[0], "mcMMO never rolled for it, so it never processed "
                            + "the break");
                    check(expectedXp(block) <= 0.0F || ctx.xp(PrimarySkillType.MINING) > 0.0F, "experience.yml pays "
                            + "it Mining XP and none was paid");
                    final int asked = ctx.forwards(ScenarioContext.BONUS_ROUNDS) - roundsBefore[0];
                    check(asked == expectedRounds, "mcMMO asked for " + asked + " bonus rounds with every roll forced "
                            + mode + "; Double Drops gives " + expectedRounds);
                    scoreDrops(ctx, vanilla, before, 1 + expectedRounds, mode.toString());
                })));
    }

    /** Each item vanilla drops landed within {@code copies} times vanilla's own range. */
    private static void scoreDrops(ScenarioContext ctx, Map<Item, int[]> vanilla, Map<Item, Integer> before,
            int copies, String why) {
        final List<String> wrong = new ArrayList<>();
        for (Map.Entry<Item, int[]> entry : vanilla.entrySet()) {
            final int dropped = ctx.countItems(entry.getKey(), first(ctx), DROP_RADIUS) - before.get(entry.getKey());
            final int low = copies * entry.getValue()[0];
            final int high = copies * entry.getValue()[1];
            if (dropped < low || dropped > high) {
                wrong.add(BuiltInRegistries.ITEM.getKey(entry.getKey()).getPath() + " " + dropped + " (vanilla "
                        + entry.getValue()[0] + "-" + entry.getValue()[1] + ", so " + low + "-" + high + ")");
            }
        }
        check(wrong.isEmpty(), copies + " cop" + (copies == 1 ? "y" : "ies") + " of the drop expected (" + why
                + "): " + wrong);
    }

    // --- bonus drops: the rate, pinned at its boundaries -----------------------------------------------------------

    /** One forced draw at one level, and how many bonus rounds the configured chance says it must give. */
    private record RatePoint(int level, double draw, int rounds, String why) {
        String name() {
            return "level " + level + ", draw " + draw;
        }
    }

    /**
     * Double Drops' chance at levels from its unlock to just below MaxBonusLevel (all below Mother Lode's unlock): a
     * draw just below advanced.yml's chance must give one bonus round, one just above none.
     */
    static Scenario doubleDropsRate() {
        final List<RatePoint> points = new ArrayList<>();
        return new Scenario("mining.double_drops.rate",
                "each level's draw just above the configured chance gives no bonus", SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("the boundaries advanced.yml implies", ctx -> points.addAll(doubleDropsPoints())),
                Step.each("Double Drops chance boundaries", ctx -> points, RatePoint::name,
                        point -> rateItem(point, UnaryOperator.identity()))));
    }

    private static List<RatePoint> doubleDropsPoints() {
        final int unlock = Math.max(1, RankUtils.getUnlockLevel(SubSkillType.MINING_DOUBLE_DROPS));
        final int max = McMMOMod.getAdvancedConfig().getMaxBonusLevel(SubSkillType.MINING_DOUBLE_DROPS);
        final int motherLode = RankUtils.getUnlockLevel(SubSkillType.MINING_MOTHER_LODE);
        final TreeSet<Integer> levels = new TreeSet<>();
        for (int level : new int[] {unlock, max / 4, max / 2, max - 1}) {
            if (level >= unlock && level < motherLode && level < max) {
                levels.add(level);
            }
        }
        require(!levels.isEmpty(), "no level between Double Drops' unlock (" + unlock + ") and both MaxBonusLevel ("
                + max + ") and Mother Lode's unlock (" + motherLode + ")");
        final List<RatePoint> points = new ArrayList<>();
        for (int level : levels) {
            final double chance = configuredChance(SubSkillType.MINING_DOUBLE_DROPS, level);
            require(chance > Rolls.BOUNDARY && chance + Rolls.BOUNDARY <= 1.0D, "Double Drops' chance at level "
                    + level + " is " + chance + ", with no room for a draw on both sides");
            points.add(new RatePoint(level, chance - Rolls.BOUNDARY, 1, "just below the chance " + chance));
            points.add(new RatePoint(level, chance + Rolls.BOUNDARY, 0, "just above the chance " + chance));
        }
        return points;
    }

    /**
     * Mother Lode's chance at its unlock: a draw just below it gives two bonus rounds (a triple); one just above falls
     * through to Double Drops, whose own chance at that level decides one round or none.
     */
    static Scenario motherLodeRate() {
        final List<RatePoint> points = new ArrayList<>();
        return new Scenario("mining.mother_lode.rate",
                "the draw just above the configured chance gives no triple", List.of(
                Step.server("the boundaries advanced.yml implies", ctx -> points.addAll(motherLodePoints())),
                Step.each("Mother Lode chance boundaries", ctx -> points, RatePoint::name,
                        point -> rateItem(point, UnaryOperator.identity()))));
    }

    private static List<RatePoint> motherLodePoints() {
        final int level = RankUtils.getUnlockLevel(SubSkillType.MINING_MOTHER_LODE);
        final double chance = configuredChance(SubSkillType.MINING_MOTHER_LODE, level);
        final double doubleDrops = configuredChance(SubSkillType.MINING_DOUBLE_DROPS, level);
        require(chance > Rolls.BOUNDARY && chance + Rolls.BOUNDARY <= 1.0D, "Mother Lode's chance at its unlock ("
                + level + ") is " + chance + ", with no room for a draw on both sides");
        final double above = chance + Rolls.BOUNDARY;
        return List.of(
                new RatePoint(level, chance - Rolls.BOUNDARY, 2, "just below Mother Lode's chance " + chance),
                new RatePoint(level, above, doubleDrops >= above ? 1 : 0, "just above Mother Lode's chance "
                        + chance + ", Double Drops' chance there is " + doubleDrops));
    }

    /**
     * Super Breaker's boost of the Double Drops chance (GitHub #5): with the ability on, a draw just above the
     * un-boosted chance still gives a bonus, a draw just below the boosted chance gives one (two rounds when
     * advanced.yml allows triple drops), and one just above the boosted chance none, where that chance is below 100%.
     */
    static Scenario superBreakerDropRate() {
        final int[] rateLevel = new int[1];
        final List<RatePoint> points = new ArrayList<>();
        return new Scenario("mining.super_breaker.drop_rate",
                "a draw just above the boosted chance gives no bonus, where the boosted chance is below 100%",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("set up: a Super Breaker that lasts long enough; an iron pickaxe; stone", ctx -> {
                    final McMMOPlayer mmoPlayer = ctx.mmo();
                    final int unlock = Math.max(1, RankUtils.getSuperAbilityUnlockRequirement(
                            SuperAbilityType.SUPER_BREAKER));
                    int level = unlock;
                    ctx.setLevel(PrimarySkillType.MINING, level);
                    while (mmoPlayer.calculateAbilityActivationTicks(PrimarySkillType.MINING,
                            SuperAbilityType.SUPER_BREAKER) < SUPER_BREAKER_SECONDS_NEEDED) {
                        require(level < 10_000, "Super Breaker never lasts " + SUPER_BREAKER_SECONDS_NEEDED + " s");
                        ctx.setLevel(PrimarySkillType.MINING, ++level);
                    }
                    rateLevel[0] = Math.min(unlock, RankUtils.getUnlockLevel(SubSkillType.MINING_MOTHER_LODE) - 1);
                    require(rateLevel[0] >= Math.max(1, RankUtils.getUnlockLevel(SubSkillType.MINING_DOUBLE_DROPS)),
                            "no level has Double Drops and not Mother Lode at Super Breaker's unlock");
                    ctx.holdInMainHand(new ItemStack(Items.IRON_PICKAXE));
                    ctx.place(first(ctx), Blocks.STONE.defaultBlockState());
                    Rolls.set(Rolls.Mode.OFF);
                }),
                Actions.useItemOn("ready the pickaxe", MiningScenarios::first, FACE),
                Actions.breakBlock("activate Super Breaker on the first stone", MiningScenarios::first, FACE),
                Step.server("Super Breaker is on; drop to the rate level", ctx -> {
                    // A FAIL, not INCONCLUSIVE: the use and attack forwards fired (Actions checked), so this is mcMMO
                    // not acting (the control run showed it mislabelled).
                    check(ctx.mmo().getAbilityMode(SuperAbilityType.SUPER_BREAKER), "the readied strike did not "
                            + "activate Super Breaker");
                    // The ability's length was fixed at activation; the chance is read at each break.
                    ctx.setLevel(PrimarySkillType.MINING, rateLevel[0]);
                    points.addAll(superBreakerPoints(rateLevel[0]));
                }),
                Step.each("Super Breaker's boosted chance", ctx -> points, RatePoint::name,
                        point -> rateItem(point, body -> Step.sequence("with Super Breaker on", List.of(
                                Step.server("Super Breaker is still on", ctx -> require(ctx.mmo().getAbilityMode(
                                        SuperAbilityType.SUPER_BREAKER), "Super Breaker ended before this point")),
                                body)))),
                abilityEnds()));
    }

    /**
     * Wait out this scenario's Super Breaker: its end task is scheduled by ticks and would otherwise switch off the
     * next scenario's activation.
     */
    private static Step abilityEnds() {
        return Step.untilServer("Super Breaker ends on its own",
                ctx -> !ctx.mmo().getAbilityMode(SuperAbilityType.SUPER_BREAKER), ABILITY_END_TIMEOUT_TICKS,
                Verdict.Kind.FAIL);
    }

    private static List<RatePoint> superBreakerPoints(int level) {
        final AdvancedConfig advanced = McMMOMod.getAdvancedConfig();
        final double chance = configuredChance(SubSkillType.MINING_DOUBLE_DROPS, level);
        final double multiplier = advanced.getSuperBreakerBonusDropChanceMultiplier();
        final double boosted = chance * multiplier;
        final int onSuccess = advanced.getAllowMiningTripleDrops() ? 2 : 1;
        final List<RatePoint> points = new ArrayList<>();
        if (multiplier > 1.0D && chance + Rolls.BOUNDARY < Math.min(boosted, 1.0D)) {
            points.add(new RatePoint(level, chance + Rolls.BOUNDARY, onSuccess, "just above the un-boosted chance "
                    + chance + ", below the boosted " + boosted));
        }
        points.add(new RatePoint(level, Math.min(boosted, 1.0D) - Rolls.BOUNDARY, onSuccess,
                "just below the boosted chance " + boosted));
        if (boosted + Rolls.BOUNDARY <= 1.0D) {
            points.add(new RatePoint(level, boosted + Rolls.BOUNDARY, 0, "just above the boosted chance " + boosted));
        }
        return points;
    }

    /**
     * Place stone, set the level, force the draw, break, and count the bonus rounds and the cobblestone: both must be
     * what the configured chance says for that draw. With Super Breaker on the held (buffed) pickaxe is kept.
     */
    private static Step rateItem(RatePoint point, UnaryOperator<Step> wrap) {
        final int[] rounds = new int[1];
        final int[] cobble = new int[1];
        final float[] xp = new float[1];
        return wrap.apply(Step.sequence(point.name(), List.of(
                Step.server("place stone, set the level, force the draw", ctx -> {
                    placeAlone(ctx, first(ctx), Blocks.STONE);
                    if (!ctx.mmo().getAbilityMode(SuperAbilityType.SUPER_BREAKER)) {
                        ctx.holdInMainHand(new ItemStack(Items.IRON_PICKAXE));
                    }
                    ctx.setLevel(PrimarySkillType.MINING, point.level());
                    rounds[0] = ctx.forwards(ScenarioContext.BONUS_ROUNDS);
                    cobble[0] = ctx.countItems(Items.COBBLESTONE, first(ctx), DROP_RADIUS);
                    xp[0] = ctx.xp(PrimarySkillType.MINING);
                    Rolls.force(point.draw());
                }),
                Actions.breakBlock("break it", MiningScenarios::first, FACE),
                Step.waitTicks(2),
                Step.server("score it", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    check(ctx.xp(PrimarySkillType.MINING) > xp[0], "mcMMO paid no Mining XP, so it never "
                            + "processed the break");
                    final int asked = ctx.forwards(ScenarioContext.BONUS_ROUNDS) - rounds[0];
                    final int dropped = ctx.countItems(Items.COBBLESTONE, first(ctx), DROP_RADIUS) - cobble[0];
                    check(asked == point.rounds(), point.why() + ": mcMMO asked for " + asked + " bonus rounds, the "
                            + "config says " + point.rounds());
                    check(dropped == 1 + point.rounds(), point.why() + ": " + dropped + " cobblestone dropped, the "
                            + "config says " + (1 + point.rounds()));
                }))));
    }

    // --- Super Breaker ---------------------------------------------------------------------------------------------

    /**
     * Super Breaker: a right-click on stone readies the pickaxe, the strike that starts breaking activates the ability
     * and buffs the pickaxe's Efficiency by advanced.yml's figure, the ability ends on its own and takes the buff with
     * it, the ready is refused while the cooldown runs, and once the stored cooldown is in the past the pickaxe
     * readies and the ability activates again (§87.A M5: the cooldown is a wall-clock timestamp on the profile).
     */
    static Scenario superBreaker() {
        final int[] unlock = new int[1];
        final float[] mining = new float[1];
        return new Scenario("mining.super_breaker",
                "the ready is refused while the cooldown runs, and accepted once it has passed", List.of(
                Step.server("set up: Mining at Super Breaker's unlock, an iron pickaxe, two stone blocks", ctx -> {
                    unlock[0] = Math.max(RankUtils.getSuperAbilityUnlockRequirement(SuperAbilityType.SUPER_BREAKER),
                            Math.max(1, PlayerLevelUtils.EARLY_GAME_CUTOFF));
                    ctx.setLevel(PrimarySkillType.MINING, unlock[0]);
                    ctx.holdInMainHand(new ItemStack(Items.IRON_PICKAXE));
                    ctx.place(first(ctx), Blocks.STONE.defaultBlockState());
                    ctx.place(second(ctx), Blocks.STONE.defaultBlockState());
                    mining[0] = ctx.xp(PrimarySkillType.MINING);
                    // No bonus drop: nothing here counts drops, and a forced roll keeps the run deterministic.
                    Rolls.set(Rolls.Mode.OFF);
                }),
                Actions.useItemOn("right-click the first stone", MiningScenarios::first, FACE),
                Step.server("the pickaxe is ready", ctx -> check(ctx.mmo().getToolPreparationMode(ToolType.PICKAXE),
                        "a right-click on stone with a pickaxe at Mining " + unlock[0] + " (Super Breaker's unlock) "
                                + "did not ready the pickaxe")),
                Actions.breakBlock("strike and break the first stone", MiningScenarios::first, FACE),
                Step.server("Super Breaker is on and buffs the pickaxe", ctx -> {
                    final McMMOPlayer mmoPlayer = ctx.mmo();
                    check(mmoPlayer.getAbilityMode(SuperAbilityType.SUPER_BREAKER), "the strike with the readied "
                            + "pickaxe did not activate Super Breaker");
                    final int buff = McMMOMod.getAdvancedConfig().getEnchantBuff();
                    final int efficiency = efficiency(ctx, ctx.mainHand());
                    check(efficiency == buff, "the pickaxe has Efficiency " + efficiency + " with Super Breaker on; "
                            + "advanced.yml's EnchantBuff is " + buff);
                    check(ctx.xp(PrimarySkillType.MINING) > mining[0], "the stone broken under Super Breaker paid no "
                            + "Mining XP");
                }),
                abilityEnds(),
                Step.server("the buff went with it, and the cooldown runs", ctx -> {
                    final ItemStack pickaxe = pickaxe(ctx);
                    check(efficiency(ctx, pickaxe) == 0, "the pickaxe kept Efficiency " + efficiency(ctx, pickaxe)
                            + " after Super Breaker ended");
                    check(ctx.mmo().isAbilityOnCooldown(SuperAbilityType.SUPER_BREAKER),
                            "Super Breaker is not on cooldown right after it ended");
                }),
                Actions.useItemOn("right-click the second stone during the cooldown", MiningScenarios::second, FACE),
                Step.server("the ready was refused, then the cooldown is moved into the past", ctx -> {
                    final McMMOPlayer mmoPlayer = ctx.mmo();
                    check(!mmoPlayer.getToolPreparationMode(ToolType.PICKAXE), "the pickaxe readied while Super "
                            + "Breaker was on cooldown");
                    final long cooldownSeconds = SuperAbilityType.SUPER_BREAKER.getCooldown();
                    mmoPlayer.setAbilityDATS(SuperAbilityType.SUPER_BREAKER,
                            System.currentTimeMillis() - (cooldownSeconds + 2L) * 1000L);
                    require(!mmoPlayer.isAbilityOnCooldown(SuperAbilityType.SUPER_BREAKER), "moving the stored "
                            + "deactivation " + (cooldownSeconds + 2L) + " s back did not end the cooldown");
                }),
                Actions.useItemOn("right-click the second stone after the cooldown", MiningScenarios::second, FACE),
                Step.server("the pickaxe readies again", ctx -> check(ctx.mmo().getToolPreparationMode(ToolType.PICKAXE),
                        "the pickaxe did not ready once Super Breaker's cooldown had passed")),
                Actions.breakBlock("strike and break the second stone", MiningScenarios::second, FACE),
                Step.server("Super Breaker is on again", ctx -> check(ctx.mmo().getAbilityMode(
                        SuperAbilityType.SUPER_BREAKER), "Super Breaker did not activate after its cooldown")),
                abilityEnds()));
    }

    private static int efficiency(ScenarioContext ctx, ItemStack stack) {
        final Holder<Enchantment> efficiency = ctx.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.EFFICIENCY);
        return EnchantmentHelper.getItemEnchantmentLevel(efficiency, stack);
    }

    /** The scenario's one iron pickaxe, wherever it is in the inventory now. */
    private static ItemStack pickaxe(ScenarioContext ctx) {
        final Inventory inventory = ctx.player().getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(Items.IRON_PICKAXE)) {
                return inventory.getItem(slot);
            }
        }
        throw new Verdict.Inconclusive("the scenario's iron pickaxe is no longer in the inventory");
    }
}
