package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.FACE;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.SWEEP_TIMEOUT_TICKS;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.first;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.levelThatHolds;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.name;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.requireUnthrottledXp;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.scaledXp;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.platform.BlockUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Herbalism's main XP paths (TODO.md §87.C2), each scored against the plant rule {@link PlantSpecimens} restates from
 * legacy: every Herbalism block in its natural form, crops by maturity (and a crop the player planted), multi-block
 * plants and the tall-plant cap, a chorus tree's delayed payment for what fell, berry harvesting, creative, and any
 * tool. Every scenario with a multi-block break also checks the owner's ruling for it (§87.C2): every block paid for
 * fell. Rolls are forced OFF for each break, so no bonus round, Green Thumb replant or Hylian Luck moves anything, and
 * every scenario asserts Herbalism XP that only mcMMO pays, so none can pass under the unhooked control.
 */
final class HerbalismScenarios {

    /** How long a broken plant gets to finish coming down: a 5-tall cane falls a block a tick. */
    private static final int SETTLE_TICKS = 30;
    /** Past the 40 ticks mcMMO waits before paying a chorus tree's other blocks. */
    private static final int CHORUS_WAIT_TICKS = 70;
    private static final PrimarySkillType HERBALISM = PrimarySkillType.HERBALISM;

    private HerbalismScenarios() {
    }

    static List<Scenario> all() {
        return List.of(xpEveryBlock(), maturity(), multiBlock(), chorus(), berryHarvest(), creativePaysNothing(),
                anyTool());
    }

    private static ItemStack hoe(ScenarioContext ctx) {
        return BlockSweeps.efficient(ctx, Items.NETHERITE_HOE);
    }

    // --- one break, scored -----------------------------------------------------------------------------------------

    /**
     * Stand the plant, take the tool, break {@code target}: Herbalism moves by the restated rule's figure (nothing at
     * all when it says 0), no other skill moves, and every block paid for fell. {@code alsoCheck} runs last.
     */
    private static Step paidBreak(String what, Consumer<ScenarioContext> build,
            Function<ScenarioContext, BlockPos> target, Function<ScenarioContext, ItemStack> tool, int settleTicks,
            Consumer<ScenarioContext> alsoCheck) {
        final PlantSpecimens.Plan[] plan = new PlantSpecimens.Plan[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return Step.sequence(what, List.of(
                Step.server("stand it, take the tool", ctx -> {
                    build.accept(ctx);
                    ctx.holdInMainHand(tool.apply(ctx));
                    plan[0] = PlantSpecimens.plan(ctx.level(), target.apply(ctx));
                    require(plan[0].later().isEmpty(), "a chorus block above it is paid later: herbalism.xp.chorus "
                            + "measures that, this break cannot");
                    levelThatHolds(ctx, HERBALISM, scaledXp(HERBALISM, plan[0].nowRaw()));
                    Rolls.set(Rolls.Mode.OFF);
                    before.putAll(ctx.skillSnapshot());
                }),
                Actions.breakBlock("break it", target, FACE),
                Step.waitTicks(settleTicks),
                Step.server("score it", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    score(ctx, plan[0].nowRaw(), before);
                    checkPaidFell(ctx.level(), plan[0].now());
                    alsoCheck.accept(ctx);
                })));
    }

    private static Step paidBreak(String what, Consumer<ScenarioContext> build,
            Function<ScenarioContext, BlockPos> target, Function<ScenarioContext, ItemStack> tool, int settleTicks) {
        return paidBreak(what, build, target, tool, settleTicks, ctx -> { });
    }

    /** Herbalism moved by {@code raw} configured XP times its multipliers, and nothing else moved; or nothing did. */
    private static void score(ScenarioContext ctx, int raw, Map<PrimarySkillType, String> before) {
        final List<String> moved = ctx.movedSince(before);
        if (raw == 0) {
            check(moved.isEmpty(), "the rule pays nothing for it, and " + moved + " moved");
            return;
        }
        final float expected = scaledXp(HERBALISM, raw);
        final float gained = ctx.xp(HERBALISM);
        check(Math.abs(gained - expected) < 0.001F, "Herbalism gained " + gained + " XP; the rule pays " + expected
                + " (" + raw + " configured; skills that moved: " + moved + ")");
        check(moved.size() == 1, "skills other than Herbalism moved: " + moved);
    }

    /** The owner's ruling (§87.C2): pay what falls. */
    private static void checkPaidFell(ServerLevel level, List<PlantSpecimens.Paid> paid) {
        final List<String> standing = new ArrayList<>();
        for (PlantSpecimens.Paid block : paid) {
            if (!block.fell(level)) {
                standing.add(name(block.state().getBlock()) + " at " + block.pos().toShortString());
            }
        }
        check(standing.isEmpty(), "paid for blocks still standing: " + standing);
    }

    // --- every block -----------------------------------------------------------------------------------------------

    /**
     * Every block experience.yml pays Herbalism for, read from this Minecraft's registry, in its smallest natural form
     * (both halves of a two-block plant, an ageable at its maximum age) on whatever it needs, broken with a hoe.
     */
    static Scenario xpEveryBlock() {
        final List<Block> blocks = new ArrayList<>();
        return new Scenario("herbalism.xp.every_block", "the unhooked control: a break nobody hooks pays nothing",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("check the config and list the blocks", ctx -> {
                    requireUnthrottledXp();
                    blocks.addAll(BlockSweeps.xpBlocks(HERBALISM));
                }),
                Step.each("Herbalism XP blocks", ctx -> blocks, BlockSweeps::name, block -> paidBreak(name(block),
                        ctx -> PlantSpecimens.stand(ctx, first(ctx), block, PlantSpecimens.MATURE),
                        BlockSweeps::first, HerbalismScenarios::hoe, 5))));
    }

    // --- maturity --------------------------------------------------------------------------------------------------

    private record CropAge(Block block, int age) {
        String name() {
            return BlockSweeps.name(block) + " age " + age;
        }
    }

    /**
     * Every crop (an ageable block that pays Herbalism and is not a multi-block plant, found by its {@code age}
     * property) at every age: paid at maturity only. Then a crop the player plants with a real use-on packet, which
     * mcMMO flags as placed: grown, it still pays (legacy pays crops on maturity, not on who planted them); at age 0
     * it pays nothing. A poppy placed the same way pays nothing, so the exemption is the crops' alone.
     */
    static Scenario maturity() {
        final List<CropAge> cells = new ArrayList<>();
        return new Scenario("herbalism.xp.maturity", "every immature age, the planted crop at age 0 and the "
                + "planted poppy must pay nothing", SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("list the crops and their ages", ctx -> {
                    requireUnthrottledXp();
                    for (Block block : BuiltInRegistries.BLOCK) {
                        final IntegerProperty age = PlantSpecimens.age(block.defaultBlockState());
                        if (age != null && PlantSpecimens.xp(name(block)) > 0
                                && !PlantSpecimens.multiBlock(name(block))) {
                            for (int value : age.getPossibleValues()) {
                                cells.add(new CropAge(block, value));
                            }
                        }
                    }
                    require(!cells.isEmpty(), "no ageable block pays Herbalism XP");
                }),
                Step.each("crop x age", ctx -> cells, CropAge::name, cell -> paidBreak(cell.name(), ctx -> {
                    final BlockState state = PlantSpecimens.stand(ctx, first(ctx), cell.block(), cell.age());
                    require(state.getValue(PlantSpecimens.age(state)) == cell.age(), "stood at the wrong age: "
                            + state);
                }, BlockSweeps::first, HerbalismScenarios::hoe, 2)),
                plantedByThePlayer("wheat the player planted, grown", () -> Items.WHEAT_SEEDS, true, true),
                plantedByThePlayer("wheat the player planted, at age 0", () -> Items.WHEAT_SEEDS, true, false),
                plantedByThePlayer("a poppy the player placed", () -> Items.POPPY, false, false)));
    }

    /**
     * The player places {@code item} on the floor (on farmland when {@code farmland}) with a real use-on packet; mcMMO
     * must flag it as placed; {@code grow} ages it to its maximum; then it is broken. A crop pays by the restated rule
     * (maturity); anything else placed by the player pays nothing. {@code item} is read when the step runs, as every
     * {@code Items} access here: {@code ScenarioRegistryTest} builds the scenarios with no Minecraft bootstrapped.
     */
    private static Step plantedByThePlayer(String what, Supplier<Item> item, boolean farmland, boolean grow) {
        final int[] raw = new int[1];
        final Block[] planted = new Block[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return Step.sequence(what, List.of(
                Step.server("the ground, and the item in hand", ctx -> {
                    PlantSpecimens.clearArena(ctx, first(ctx));
                    if (farmland) {
                        ctx.level().setBlockAndUpdate(first(ctx).below(), Blocks.FARMLAND.defaultBlockState());
                    }
                    ctx.holdInMainHand(new ItemStack(item.get()));
                }),
                Actions.useItemOn("place it", ctx -> first(ctx).below(), Direction.UP),
                Step.untilServer("it stands where it was placed", ctx -> !ctx.level().getBlockState(first(ctx))
                        .isAir(), 40, Verdict.Kind.INCONCLUSIVE),
                Step.server("mcMMO flagged it as placed; the hoe", ctx -> {
                    final ServerLevel level = ctx.level();
                    check(BlockUtils.isRewardIneligible(level, first(ctx)), "mcMMO did not flag "
                            + level.getBlockState(first(ctx)) + " as placed by the player");
                    BlockState state = level.getBlockState(first(ctx));
                    planted[0] = state.getBlock();
                    final IntegerProperty age = PlantSpecimens.age(state);
                    if (grow) {
                        require(age != null, state + " does not age, so it cannot be grown");
                        state = state.setValue(age, Collections.max(age.getPossibleValues()));
                        level.setBlockAndUpdate(first(ctx), state);
                        require(BlockUtils.isRewardIneligible(level, first(ctx)), "growing it cleared mcMMO's "
                                + "placed flag, so this is no longer a crop the player planted");
                    }
                    raw[0] = age != null ? PlantSpecimens.plan(level, first(ctx)).nowRaw() : 0;
                    ctx.holdInMainHand(hoe(ctx));
                    levelThatHolds(ctx, HERBALISM, scaledXp(HERBALISM, raw[0]));
                    Rolls.set(Rolls.Mode.OFF);
                    before.putAll(ctx.skillSnapshot());
                }),
                Actions.breakBlock("break it", BlockSweeps::first, FACE),
                Step.waitTicks(2),
                Step.server("score it", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    score(ctx, raw[0], before);
                })));
    }

    // --- multi-block plants ----------------------------------------------------------------------------------------

    private record PlantCase(String name, Consumer<ScenarioContext> build, Function<ScenarioContext, BlockPos> target,
            Consumer<ScenarioContext> alsoCheck) {
        PlantCase(String name, Consumer<ScenarioContext> build, Function<ScenarioContext, BlockPos> target) {
            this(name, build, target, ctx -> { });
        }
    }

    private static List<BlockState> times(BlockState state, int count) {
        return Collections.nCopies(count, state);
    }

    /** A column on {@code ground} (water beside it when {@code water}), from {@code first} up. */
    private static void grow(ScenarioContext ctx, Block ground, boolean water, List<BlockState> bottomUp) {
        final BlockPos pos = first(ctx);
        PlantSpecimens.clearArena(ctx, pos);
        ctx.level().setBlockAndUpdate(pos.below(), ground.defaultBlockState());
        if (water) {
            ctx.level().setBlockAndUpdate(pos.below().south(), Blocks.WATER.defaultBlockState());
        }
        PlantSpecimens.column(ctx, pos, bottomUp);
    }

    /** A plant hanging from a ceiling three blocks above {@code first}, {@code topDown} from just under it. */
    private static void hang(ScenarioContext ctx, List<BlockState> topDown) {
        final BlockPos pos = first(ctx);
        PlantSpecimens.clearArena(ctx, pos);
        ctx.level().setBlockAndUpdate(pos.above(topDown.size()), Blocks.STONE.defaultBlockState());
        final List<BlockState> bottomUp = new ArrayList<>(topDown);
        Collections.reverse(bottomUp);
        PlantSpecimens.column(ctx, pos, bottomUp);
    }

    private static Consumer<ScenarioContext> stillStands(Block block, String what) {
        return ctx -> check(ctx.level().getBlockState(first(ctx)).is(block), what + " fell, but it still had "
                + "its support");
    }

    /** Built when the scenario runs: {@code Blocks} needs a bootstrapped Minecraft. */
    private static List<PlantCase> multiBlockCases() {
        final BlockState cane = Blocks.SUGAR_CANE.defaultBlockState();
        final BlockState cactus = Blocks.CACTUS.defaultBlockState();
        final BlockState moss = Blocks.PALE_HANGING_MOSS.defaultBlockState();
        final Function<ScenarioContext, BlockPos> bottom = BlockSweeps::first;
        final Function<ScenarioContext, BlockPos> middle = ctx -> first(ctx).above();
        final Function<ScenarioContext, BlockPos> top = ctx -> first(ctx).above(2);
        final List<BlockState> cactusAndFlower = new ArrayList<>(times(cactus, 2));
        cactusAndFlower.add(Blocks.CACTUS_FLOWER.defaultBlockState());
        final List<BlockState> kelp = new ArrayList<>(times(Blocks.KELP_PLANT.defaultBlockState(), 3));
        kelp.add(Blocks.KELP.defaultBlockState());
        final List<BlockState> twisting = new ArrayList<>(times(Blocks.TWISTING_VINES_PLANT.defaultBlockState(), 3));
        twisting.add(Blocks.TWISTING_VINES.defaultBlockState());
        return List.of(
                new PlantCase("sugar cane 3 tall, broken at the bottom",
                        ctx -> grow(ctx, Blocks.SAND, true, times(cane, 3)), bottom),
                new PlantCase("sugar cane 5 tall, broken at the bottom (the tall-plant cap)",
                        ctx -> grow(ctx, Blocks.SAND, true, times(cane, 5)), bottom),
                new PlantCase("sugar cane 3 tall, broken in the middle",
                        ctx -> grow(ctx, Blocks.SAND, true, times(cane, 3)), middle,
                        stillStands(Blocks.SUGAR_CANE, "the cane below the break")),
                new PlantCase("cactus 3 tall, broken at the bottom",
                        ctx -> grow(ctx, Blocks.SAND, false, times(cactus, 3)), bottom),
                new PlantCase("cactus 3 tall, broken in the middle",
                        ctx -> grow(ctx, Blocks.SAND, false, times(cactus, 3)), middle,
                        stillStands(Blocks.CACTUS, "the cactus below the break")),
                new PlantCase("the cactus that break left standing, broken on its own",
                        ctx -> require(ctx.level().getBlockState(first(ctx)).is(Blocks.CACTUS)
                                && ctx.level().getBlockState(first(ctx).above()).isAir(), "the cactus the last case "
                                + "left standing is not there alone"), bottom),
                new PlantCase("cactus 2 tall with its flower (the tall-plant cap)",
                        ctx -> grow(ctx, Blocks.SAND, false, cactusAndFlower), bottom),
                new PlantCase("bamboo 5 tall", ctx -> grow(ctx, Blocks.GRASS_BLOCK, false,
                        times(Blocks.BAMBOO.defaultBlockState(), 5)), bottom),
                new PlantCase("kelp: 3 stalks and the tip", ctx -> grow(ctx, Blocks.SAND, false, kelp), bottom),
                new PlantCase("twisting vines: 3 and the tip",
                        ctx -> grow(ctx, Blocks.GRASS_BLOCK, false, twisting), bottom),
                new PlantCase("weeping vines: 2 and the tip, hanging, broken at the top",
                        ctx -> hang(ctx, List.of(Blocks.WEEPING_VINES_PLANT.defaultBlockState(),
                                Blocks.WEEPING_VINES_PLANT.defaultBlockState(),
                                Blocks.WEEPING_VINES.defaultBlockState())),
                        top),
                new PlantCase("cave vines: 2 and the tip, hanging, broken at the top",
                        ctx -> hang(ctx, List.of(Blocks.CAVE_VINES_PLANT.defaultBlockState(),
                                Blocks.CAVE_VINES_PLANT.defaultBlockState(),
                                Blocks.CAVE_VINES.defaultBlockState())), top),
                new PlantCase("pale hanging moss: 3 hanging, broken at the top",
                        ctx -> hang(ctx, List.of(moss.setValue(BlockStateProperties.TIP, false),
                                moss.setValue(BlockStateProperties.TIP, false),
                                moss.setValue(BlockStateProperties.TIP, true))), top),
                new PlantCase("tall grass, broken at the bottom", ctx -> tallGrass(ctx), bottom),
                new PlantCase("tall grass, broken at the top", ctx -> tallGrass(ctx), middle));
    }

    private static void tallGrass(ScenarioContext ctx) {
        PlantSpecimens.clearArena(ctx, first(ctx));
        PlantSpecimens.place(ctx, first(ctx), Blocks.TALL_GRASS.defaultBlockState());
    }

    /**
     * Sugar cane, cactus (whole, from the middle, the block a middle break leaves, with its flower), bamboo, kelp,
     * twisting vines, the three hanging plants and tall grass from either half: the restated rule's figure, the
     * tall-plant cap, and every block paid for fell.
     */
    static Scenario multiBlock() {
        return new Scenario("herbalism.xp.multi_block", "the unhooked control: a break nobody hooks pays nothing",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("check the config", ctx -> requireUnthrottledXp()),
                Step.each("multi-block plants", ctx -> multiBlockCases(), PlantCase::name, plant -> paidBreak(
                        plant.name(), plant.build(), plant.target(), HerbalismScenarios::hoe, SETTLE_TICKS,
                        plant.alsoCheck()))));
    }

    // --- chorus ----------------------------------------------------------------------------------------------------

    /**
     * A chorus tree on end stone: a trunk of 3, a branch east and one north off its top, each with a flower (age 5, so
     * it never grows). Relative to {@code first}: plants at (0,0,0) (0,1,0) (0,2,0) (1,2,0) (0,2,-1), flowers at
     * (1,3,0) (0,3,-1).
     */
    private static void chorusTree(ScenarioContext ctx) {
        final BlockPos pos = first(ctx);
        PlantSpecimens.clearArena(ctx, pos);
        ctx.level().setBlockAndUpdate(pos.below(), Blocks.END_STONE.defaultBlockState());
        final BlockState plant = Blocks.CHORUS_PLANT.defaultBlockState();
        final BlockState flower = Blocks.CHORUS_FLOWER.defaultBlockState().setValue(BlockStateProperties.AGE_5, 5);
        final List<BlockPos> plants = List.of(pos, pos.above(), pos.above(2), pos.offset(1, 2, 0),
                pos.offset(0, 2, -1));
        final List<BlockPos> flowers = List.of(pos.offset(1, 3, 0), pos.offset(0, 3, -1));
        for (BlockPos at : plants) {
            ctx.level().setBlock(at, plant, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        for (BlockPos at : flowers) {
            ctx.level().setBlock(at, flower, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        final List<BlockPos> all = new ArrayList<>(plants);
        all.addAll(flowers);
        for (BlockPos at : all) {
            final BlockState state = ctx.level().getBlockState(at);
            require(state.canSurvive(ctx.level(), at), "the chorus tree does not stand: " + state + " at "
                    + at.toShortString());
        }
    }

    /**
     * Broken at its base, the tree comes down whole: the base is paid at once and everything else 40 ticks later.
     * A side branch broken off takes only its own flower down: the trunk, the other branch and its flower stay, and
     * only what fell is paid.
     */
    static Scenario chorus() {
        return new Scenario("herbalism.xp.chorus", "the branch broken off: the blocks still standing must not be "
                + "paid", 20 * 60, List.of(
                chorusCase("the tree broken at its base", BlockSweeps::first, true),
                chorusCase("a side branch broken off", ctx -> first(ctx).offset(1, 2, 0), false)));
    }

    private static Step chorusCase(String what, Function<ScenarioContext, BlockPos> target, boolean whole) {
        final PlantSpecimens.Plan[] plan = new PlantSpecimens.Plan[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return Step.sequence(what, List.of(
                Step.server("a chorus tree on end stone, a hoe", ctx -> {
                    chorusTree(ctx);
                    ctx.holdInMainHand(hoe(ctx));
                    plan[0] = PlantSpecimens.plan(ctx.level(), target.apply(ctx));
                    require(!plan[0].later().isEmpty(), "the rule pays nothing of the tree later, so its delay "
                            + "cannot be seen");
                    int most = plan[0].nowRaw();
                    for (PlantSpecimens.Paid paid : plan[0].later()) {
                        most += PlantSpecimens.xp(PlantSpecimens.path(paid.state()));
                    }
                    levelThatHolds(ctx, HERBALISM, scaledXp(HERBALISM, most));
                    Rolls.set(Rolls.Mode.OFF);
                    before.putAll(ctx.skillSnapshot());
                }),
                Actions.breakBlock("break it", target, FACE),
                Step.server("at once: only the block broken is paid", ctx -> score(ctx, plan[0].nowRaw(), before)),
                Step.waitTicks(CHORUS_WAIT_TICKS),
                Step.server("40 ticks on: the blocks that fell are paid, and only those", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    final ServerLevel level = ctx.level();
                    final long fell = plan[0].later().stream().filter(paid -> paid.fell(level)).count();
                    if (whole) {
                        require(fell == plan[0].later().size(), "the tree did not come down whole: " + fell + " of "
                                + plan[0].later().size() + " fell");
                    } else {
                        require(fell > 0 && fell < plan[0].later().size(), "the branch should take some of the "
                                + "tree and leave the rest; " + fell + " of " + plan[0].later().size() + " fell");
                    }
                    score(ctx, plan[0].nowRaw() + plan[0].laterRaw(level), before);
                    ctx.note(what + ": " + fell + " of " + plan[0].later().size() + " other blocks fell");
                })));
    }

    // --- berry harvest ---------------------------------------------------------------------------------------------

    /**
     * Right-click a sweet berry bush with an empty hand (a real use-on packet) at each age: legacy {@code
     * processBerryBushHarvesting} pays nothing below age 2, its XP at age 2 and twice that at age 3, once vanilla has
     * reaped the bush back to age 1. Bone meal on an age-2 bush grows it rather than reaping it, and pays nothing.
     */
    static Scenario berryHarvest() {
        return new Scenario("herbalism.xp.berry_harvest", "ages 0 and 1, and bone meal on an age-2 bush, must pay "
                + "nothing", List.of(
                Step.server("check the config", ctx -> requireUnthrottledXp()),
                Step.each("bush age", ctx -> List.of(0, 1, 2, 3), age -> "age " + age,
                        age -> berryUse("age " + age + ", an empty hand", age, () -> ItemStack.EMPTY)),
                berryUse("age 2, bone meal", 2, () -> new ItemStack(Items.BONE_MEAL))));
    }

    private static Step berryUse(String what, int age, Supplier<ItemStack> held) {
        final int[] raw = new int[1];
        final boolean[] reaps = new boolean[1];
        final boolean[] boneMeal = new boolean[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return Step.sequence(what, List.of(
                Step.server("a sweet berry bush", ctx -> {
                    PlantSpecimens.stand(ctx, first(ctx), Blocks.SWEET_BERRY_BUSH, age);
                    final ItemStack stack = held.get();
                    ctx.holdInMainHand(stack);
                    reaps[0] = age >= 2 && stack.isEmpty();
                    boneMeal[0] = stack.is(Items.BONE_MEAL);
                    final int xp = PlantSpecimens.xp("sweet_berry_bush");
                    raw[0] = !reaps[0] ? 0 : age == 2 ? xp : 2 * xp;
                    levelThatHolds(ctx, HERBALISM, scaledXp(HERBALISM, raw[0]));
                    Rolls.set(Rolls.Mode.OFF);
                    before.putAll(ctx.skillSnapshot());
                }),
                Actions.useItemOn("right-click it", BlockSweeps::first, FACE),
                Step.waitTicks(4),
                Step.server("score it", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    final BlockState now = ctx.level().getBlockState(first(ctx));
                    final int nowAge = now.is(Blocks.SWEET_BERRY_BUSH) ? now.getValue(BlockStateProperties.AGE_3) : -1;
                    if (reaps[0]) {
                        require(nowAge == 1, "vanilla did not reap the bush back to age 1 (now " + now + ")");
                    } else if (boneMeal[0]) {
                        require(nowAge == age + 1, "the bone meal did not grow the bush (now " + now + ")");
                    }
                    score(ctx, raw[0], before);
                })));
    }

    // --- creative --------------------------------------------------------------------------------------------------

    private record Plant(String name, Consumer<ScenarioContext> build) {
    }

    /** Built when the scenario runs. */
    private static List<Plant> creativePlants() {
        return List.of(
                new Plant("mature wheat", ctx -> PlantSpecimens.stand(ctx, first(ctx), Blocks.WHEAT,
                        PlantSpecimens.MATURE)),
                new Plant("a poppy", ctx -> PlantSpecimens.stand(ctx, first(ctx), Blocks.POPPY, PlantSpecimens.MATURE)),
                new Plant("sugar cane 2 tall", ctx -> grow(ctx, Blocks.SAND, true,
                        times(Blocks.SUGAR_CANE.defaultBlockState(), 2))),
                new Plant("a chorus flower", ctx -> PlantSpecimens.stand(ctx, first(ctx), Blocks.CHORUS_FLOWER,
                        PlantSpecimens.MATURE)));
    }

    /**
     * Creative pays nothing (§87.A M3) on each of Herbalism's three break paths: a crop, a plant on the gathering
     * path, a multi-block plant, and a chorus flower. The same player in survival is then paid for each.
     */
    static Scenario creativePaysNothing() {
        return new Scenario("herbalism.xp.creative", "the same player, switched to survival, is paid for each",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("check the config", ctx -> requireUnthrottledXp()),
                Step.each("plant", ctx -> creativePlants(), Plant::name, plant -> {
                    final Map<PrimarySkillType, String> creative = new EnumMap<>(PrimarySkillType.class);
                    return Step.sequence(plant.name(), List.of(
                            Step.server("creative, the plant, a hoe", ctx -> {
                                plant.build().accept(ctx);
                                ctx.holdInMainHand(hoe(ctx));
                                ctx.player().setGameMode(GameType.CREATIVE);
                                Rolls.set(Rolls.Mode.OFF);
                                creative.putAll(ctx.skillSnapshot());
                            }),
                            Step.untilClient("the client plays in CREATIVE", ctx -> ctx.minecraft().gameMode != null
                                    && ctx.minecraft().gameMode.getPlayerMode() == GameType.CREATIVE, 100,
                                    Verdict.Kind.INCONCLUSIVE),
                            Actions.breakBlock("break it in creative", BlockSweeps::first, FACE),
                            Step.waitTicks(5),
                            Step.server("creative paid nothing; back to survival", ctx -> {
                                Rolls.set(Rolls.Mode.NATURAL);
                                check(ctx.movedSince(creative).isEmpty(), "a creative break moved "
                                        + ctx.movedSince(creative));
                                ctx.player().setGameMode(GameType.SURVIVAL);
                            }),
                            Step.untilClient("the client plays in SURVIVAL", ScenarioContext::clientInSurvival, 100,
                                    Verdict.Kind.INCONCLUSIVE),
                            paidBreak("in survival", plant.build(), BlockSweeps::first, HerbalismScenarios::hoe,
                                    SETTLE_TICKS)));
                })));
    }

    // --- any tool --------------------------------------------------------------------------------------------------

    private record ToolCell(Plant plant, Item tool) {
        String name() {
            return plant.name() + " with " + (tool == Items.AIR ? "a bare hand" : BlockSweeps.name(tool));
        }

        ItemStack stack() {
            return tool == Items.AIR ? ItemStack.EMPTY : new ItemStack(tool);
        }
    }

    /** Built when the scenario runs. */
    private static List<ToolCell> toolCells() {
        final List<Plant> plants = List.of(
                new Plant("mature wheat", ctx -> PlantSpecimens.stand(ctx, first(ctx), Blocks.WHEAT,
                        PlantSpecimens.MATURE)),
                new Plant("sugar cane 2 tall", ctx -> grow(ctx, Blocks.SAND, true,
                        times(Blocks.SUGAR_CANE.defaultBlockState(), 2))),
                new Plant("a dandelion", ctx -> PlantSpecimens.stand(ctx, first(ctx), Blocks.DANDELION,
                        PlantSpecimens.MATURE)));
        final List<ToolCell> cells = new ArrayList<>();
        for (Plant plant : plants) {
            for (Item tool : List.of(Items.AIR, Items.STICK, Items.IRON_PICKAXE, Items.IRON_HOE, Items.IRON_AXE,
                    Items.IRON_SHOVEL, Items.IRON_SWORD)) {
                cells.add(new ToolCell(plant, tool));
            }
        }
        return cells;
    }

    /**
     * Herbalism pays with anything in hand (legacy: its branch comes first and checks no tool) on each break path: a
     * crop, a multi-block plant and a flower, against every kind of tool and none. 87.C1's tool-gate matrix covered the
     * flower's path only; the crop and multi-block paths never consult the gathering rule.
     */
    static Scenario anyTool() {
        return new Scenario("herbalism.xp.any_tool", "the unhooked control: a break nobody hooks pays nothing",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("check the config", ctx -> requireUnthrottledXp()),
                Step.each("plant x tool", ctx -> toolCells(), ToolCell::name, cell -> paidBreak(cell.name(),
                        cell.plant().build(), BlockSweeps::first, ctx -> cell.stack(), SETTLE_TICKS))));
    }
}
