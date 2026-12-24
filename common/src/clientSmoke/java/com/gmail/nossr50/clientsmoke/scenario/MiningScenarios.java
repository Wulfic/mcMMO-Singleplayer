package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.DROP_RADIUS;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.FACE;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.SWEEP_TIMEOUT_TICKS;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.configName;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.configuredChance;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.expectedXp;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.first;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.levelThatHolds;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.name;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.placeAlone;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.requireUnthrottledXp;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.second;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.testableOnlyIf;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.util.player.PlayerLevelUtils;
import com.gmail.nossr50.util.skills.RankUtils;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.UnaryOperator;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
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

    /** How many times vanilla's own drop is rolled to learn its range before a drop scenario counts against it. */
    private static final int VANILLA_DROP_SAMPLES = 32;
    /** A bound on Super Breaker's length at the levels used here, so a FAIL, not a hang. */
    private static final int ABILITY_END_TIMEOUT_TICKS = 20 * 60;
    /** Seconds of Super Breaker the drop-rate scenario needs for its breaks. */
    private static final int SUPER_BREAKER_SECONDS_NEEDED = 10;

    private MiningScenarios() {
    }

    static List<Scenario> all() {
        return List.of(
                xpEveryBlock(),
                creativePaysNothing(),
                playerPlacedPaysNothing(),
                doubleDropsEveryBlock(Rolls.Mode.ON),
                doubleDropsEveryBlock(Rolls.Mode.OFF),
                doubleDropsRate(),
                motherLodeRate(),
                superBreakerDropRate(),
                superBreaker(),
                superBreakerStorageBlocks(),
                superBreakerTaggedBlocks());
    }

    // --- the block lists, from this Minecraft's registry and mcMMO's config ------------------------------------------

    /** Server thread: every block config.yml's Bonus_Drops.Mining switches on, minus the ones mcMMO refuses. */
    private static List<Block> miningBonusDropBlocks(ScenarioContext ctx) {
        final List<Block> blocks = new ArrayList<>();
        for (Block block : Vanilla.blocks()) {
            if (McMMOMod.getGeneralConfig().getDoubleDropsEnabled(PrimarySkillType.MINING, configName(block))
                    && !ctx.mmo().getMiningManager().isDropIllegal(name(block))) {
                blocks.add(block);
            }
        }
        return blocks;
    }

    // --- shared steps ----------------------------------------------------------------------------------------------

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
                    blocks.addAll(BlockSweeps.xpBlocks(PrimarySkillType.MINING));
                }),
                Step.each("Mining XP blocks", ctx -> blocks, BlockSweeps::name, block -> {
                    final float expected = expectedXp(PrimarySkillType.MINING, block);
                    final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
                    return Step.sequence(name(block), List.of(
                            Step.server("place it alone", ctx -> {
                                placeAlone(ctx, first(ctx), block);
                                ctx.holdInMainHand(ctx.fastNetheritePickaxe());
                                levelThatHolds(ctx, PrimarySkillType.MINING, expected);
                                before.putAll(ctx.skillSnapshot());
                            }),
                            Actions.breakBlock("break it", BlockSweeps::first, FACE),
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
                Actions.breakBlock("break the first stone in creative", BlockSweeps::first, FACE),
                Step.waitTicks(2),
                Step.server("creative paid nothing; now survival", ctx -> {
                    check(ctx.movedSince(before).isEmpty(), "a creative break moved " + ctx.movedSince(before));
                    check(ctx.forwards(ScenarioContext.BONUS_ROUNDS) == rounds[0], "a creative break got a bonus drop");
                    ctx.player().setGameMode(GameType.SURVIVAL);
                }),
                Step.untilClient("the client plays in SURVIVAL", ScenarioContext::clientInSurvival, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Actions.breakBlock("break the second stone in survival", BlockSweeps::second, FACE),
                Step.server("survival paid", ctx -> {
                    check(ctx.xp(PrimarySkillType.MINING) > 0.0F, "the survival break after the creative one paid no "
                            + "Mining XP");
                    final int asked = ctx.forwards(ScenarioContext.BONUS_ROUNDS) - rounds[0];
                    check(asked == 1, "the survival break with every roll forced ON got " + asked + " bonus rounds, "
                            + "not 1");
                })));
    }

    /**
     * A block the player placed pays nothing (§A; gate 6's mine-placed phase, ported by ruling 38, TODO.md §87.F): a
     * stone placed with a real use-on packet and broken with a pickaxe moves no skill; then a stone the world set beside
     * it pays experience.yml's figure, which keeps this failing under the control. Tree Feller's placed check is a
     * different path ({@code woodcutting.tree_feller.player_placed}); this is the XP path's own.
     */
    static Scenario playerPlacedPaysNothing() {
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final float[] expected = new float[1];
        return new Scenario("mining.xp.player_placed", "the stone the world set beside it is paid", List.of(
                Step.server("set up: a stone in hand, a world-set stone beside the spot", ctx -> {
                    requireUnthrottledXp();
                    expected[0] = expectedXp(PrimarySkillType.MINING, Blocks.STONE);
                    require(expected[0] > 0.0F, "experience.yml pays no Mining XP for stone");
                    placeAlone(ctx, second(ctx), Blocks.STONE);
                    require(ctx.level().getBlockState(first(ctx)).isAir(), "the spot to place on is not clear");
                    ctx.holdInMainHand(new ItemStack(Items.STONE));
                }),
                Actions.useItemOn("place the stone on the floor", ctx -> first(ctx).below(), Direction.UP),
                Step.server("the stone is placed; a pickaxe in hand", ctx -> {
                    require(ctx.level().getBlockState(first(ctx)).is(Blocks.STONE), "the player's stone was not "
                            + "placed (the spot holds " + ctx.level().getBlockState(first(ctx)) + ")");
                    ctx.holdInMainHand(ctx.fastNetheritePickaxe());
                    levelThatHolds(ctx, PrimarySkillType.MINING, expected[0]);
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                }),
                Actions.breakBlock("break the placed stone", BlockSweeps::first, FACE),
                Step.server("the placed stone paid nothing", ctx -> {
                    check(ctx.movedSince(before).isEmpty(), "breaking a stone the player placed moved "
                            + ctx.movedSince(before));
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                }),
                Actions.breakBlock("break the world-set stone", BlockSweeps::second, FACE),
                Step.server("the world-set stone paid", ctx -> {
                    final List<String> moved = ctx.movedSince(before);
                    final float gained = ctx.xp(PrimarySkillType.MINING);
                    check(Math.abs(gained - expected[0]) < 0.001F, "Mining gained " + gained + " XP for the world-set "
                            + "stone; experience.yml says " + expected[0] + " (skills that moved: " + moved + ")");
                    check(moved.size() == 1, "skills other than Mining moved: " + moved);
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
                Step.each("Mining bonus-drop blocks", ctx -> blocks, BlockSweeps::name,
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
                Actions.breakBlock("break it", BlockSweeps::first, FACE),
                Step.waitTicks(2),
                Step.server("score the drops", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    // The proof mcMMO processed the break is its roll, not its XP: config.yml gives bonus drops to
                    // blocks experience.yml pays nothing for (cobblestone, polished basalt; measured, §87.B).
                    check(Rolls.forcedDraws() > drawsBefore[0], "mcMMO never rolled for it, so it never processed "
                            + "the break");
                    check(expectedXp(PrimarySkillType.MINING, block) <= 0.0F || ctx.xp(PrimarySkillType.MINING) > 0.0F,
                            "experience.yml pays it Mining XP and none was paid");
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
                Actions.useItemOn("ready the pickaxe", BlockSweeps::first, FACE),
                Actions.breakBlock("activate Super Breaker on the first stone", BlockSweeps::first, FACE),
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
                Actions.breakBlock("break it", BlockSweeps::first, FACE),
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
                Actions.useItemOn("right-click the first stone", BlockSweeps::first, FACE),
                Step.server("the pickaxe is ready", ctx -> check(ctx.mmo().getToolPreparationMode(ToolType.PICKAXE),
                        "a right-click on stone with a pickaxe at Mining " + unlock[0] + " (Super Breaker's unlock) "
                                + "did not ready the pickaxe")),
                Actions.breakBlock("strike and break the first stone", BlockSweeps::first, FACE),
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
                Actions.useItemOn("right-click the second stone during the cooldown", BlockSweeps::second, FACE),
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
                Actions.useItemOn("right-click the second stone after the cooldown", BlockSweeps::second, FACE),
                Step.server("the pickaxe readies again", ctx -> check(ctx.mmo().getToolPreparationMode(ToolType.PICKAXE),
                        "the pickaxe did not ready once Super Breaker's cooldown had passed")),
                Actions.breakBlock("strike and break the second stone", BlockSweeps::second, FACE),
                Step.server("Super Breaker is on again", ctx -> check(ctx.mmo().getAbilityMode(
                        SuperAbilityType.SUPER_BREAKER), "Super Breaker did not activate after its cooldown")),
                abilityEnds()));
    }

    /**
     * Super Breaker readies on the blocks a pickaxe is meant for, by their registry ids (owner ruling 30, TODO.md
     * §87.E7a-3): upstream listed the iron block as {@code block_of_iron}, so a readied pickaxe striking one never fired.
     * The converse is in the scenario: the same readied strike on oak planks, which no pickaxe list names, fires nothing.
     */
    static Scenario superBreakerStorageBlocks() {
        return new Scenario("mining.super_breaker.storage_blocks",
                "the same readied strike on oak planks (no pickaxe block) leaves Super Breaker off", List.of(
                Step.server("set up: Mining at Super Breaker's unlock, an iron pickaxe, oak planks and an iron block",
                        ctx -> {
                            ctx.setLevel(PrimarySkillType.MINING, Math.max(
                                    RankUtils.getSuperAbilityUnlockRequirement(SuperAbilityType.SUPER_BREAKER),
                                    Math.max(1, PlayerLevelUtils.EARLY_GAME_CUTOFF)));
                            ctx.holdInMainHand(new ItemStack(Items.IRON_PICKAXE));
                            ctx.place(first(ctx), Blocks.OAK_PLANKS.defaultBlockState());
                            ctx.place(second(ctx), Blocks.IRON_BLOCK.defaultBlockState());
                            Rolls.set(Rolls.Mode.OFF);
                        }),
                Abilities.readies("right-click the oak planks", BlockSweeps::first, FACE, ToolType.PICKAXE),
                Actions.strike("strike the oak planks with the readied pickaxe", BlockSweeps::first, FACE),
                Abilities.off(SuperAbilityType.SUPER_BREAKER, "a readied pickaxe striking oak planks"),
                Step.server("put the pickaxe down", ctx -> ctx.mmo().setToolPreparationMode(ToolType.PICKAXE, false)),
                Abilities.readies("right-click the iron block", BlockSweeps::second, FACE, ToolType.PICKAXE),
                Actions.strike("strike the iron block with the readied pickaxe", BlockSweeps::second, FACE),
                Abilities.on(SuperAbilityType.SUPER_BREAKER, "a readied pickaxe striking an iron block"),
                Abilities.ends(SuperAbilityType.SUPER_BREAKER)));
    }

    /**
     * Super Breaker starts on every vanilla block in {@code #minecraft:mineable/pickaxe} (TODO.md §104 M3, ruling R-ar):
     * deepslate tiles are in the tag but in neither upstream's hand list nor a Mining XP row, so before R-ar a readied
     * pickaxe striking them fired nothing. In game this proves the server-start scan read the bound tag. And the strike
     * pays no Mining XP: the tag widens which blocks count as pickaxe blocks, never what pays.
     */
    static Scenario superBreakerTaggedBlocks() {
        final float[] mining = new float[1];
        return new Scenario("mining.super_breaker.tagged_blocks",
                "a readied pickaxe striking deepslate tiles (tagged, unlisted) pays no Mining XP", List.of(
                Step.server("set up: Mining at Super Breaker's unlock, an iron pickaxe, deepslate tiles", ctx -> {
                    require(Blocks.DEEPSLATE_TILES.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE),
                            "deepslate tiles are not in #minecraft:mineable/pickaxe on this Minecraft");
                    require(expectedXp(PrimarySkillType.MINING, Blocks.DEEPSLATE_TILES) == 0,
                            "deepslate tiles have a Mining XP row, so they test nothing about the tag");
                    ctx.setLevel(PrimarySkillType.MINING, Math.max(
                            RankUtils.getSuperAbilityUnlockRequirement(SuperAbilityType.SUPER_BREAKER),
                            Math.max(1, PlayerLevelUtils.EARLY_GAME_CUTOFF)));
                    ctx.holdInMainHand(new ItemStack(Items.IRON_PICKAXE));
                    ctx.place(first(ctx), Blocks.DEEPSLATE_TILES.defaultBlockState());
                    mining[0] = ctx.xp(PrimarySkillType.MINING);
                    Rolls.set(Rolls.Mode.OFF);
                }),
                Abilities.readies("right-click the deepslate tiles", BlockSweeps::first, FACE, ToolType.PICKAXE),
                Actions.strike("strike the deepslate tiles with the readied pickaxe", BlockSweeps::first, FACE),
                Abilities.on(SuperAbilityType.SUPER_BREAKER, "a readied pickaxe striking deepslate tiles"),
                Step.server("the strike paid no Mining XP", ctx -> check(ctx.xp(PrimarySkillType.MINING) == mining[0],
                        "striking deepslate tiles moved Mining XP from " + mining[0] + " to "
                                + ctx.xp(PrimarySkillType.MINING))),
                Abilities.ends(SuperAbilityType.SUPER_BREAKER)));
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
