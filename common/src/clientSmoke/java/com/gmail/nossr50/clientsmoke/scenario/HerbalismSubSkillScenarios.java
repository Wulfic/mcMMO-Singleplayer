package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.DROP_RADIUS;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.FACE;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.datatypes.treasure.HylianTreasure;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.Materials;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Herbalism's chance sub-skills (TODO.md §87.E9): Green Thumb's crop replant (owner ruling 36: nothing below its
 * unlock) and its wheat-seed block conversion, Shroom Thumb, and Hylian Luck (owner ruling 37: graded chances, so a
 * later row can win). Every level and chance is read from the loaded configs; Hylian Luck's expected treasure is
 * walked from the loaded {@code treasures.yml} with the same draws the round forces. Under the unhooked control the
 * break and use-on forwards never reach mcMMO, so nothing replants, converts or turns up a treasure.
 */
final class HerbalismSubSkillScenarios {

    private static final int TIMEOUT_TICKS = 20 * 60 * 3;
    /** Green Thumb re-sets a crop {@code Misc.TICK_CONVERSION_FACTOR} (20) ticks after the break; read well after. */
    private static final int REPLANT_WAIT_TICKS = 40;
    /** A use-on lands within a tick or two; a drop is on the ground the tick the block breaks. */
    private static final int SETTLE_TICKS = 5;
    private static final PrimarySkillType HERBALISM = PrimarySkillType.HERBALISM;

    private HerbalismSubSkillScenarios() {
    }

    static List<Scenario> all() {
        return List.of(greenThumbReplant(), greenThumbBlock(), shroomThumb(), hylianLuck());
    }

    private static int unlock(SubSkillType subSkill, int rank) {
        return Anvils.unlockLevel(subSkill, rank);
    }

    private static BlockPos spot(ScenarioContext ctx) {
        return ctx.at(2, 0, 0);
    }

    private static int otherSlot(ScenarioContext ctx) {
        return (ctx.player().getInventory().getSelectedSlot() + 1) % 9;
    }

    /** {@code item} in the player's inventory only (never the ground: a broken crop drops its own seeds). */
    private static int carried(ScenarioContext ctx, Item item) {
        final Inventory inventory = ctx.player().getInventory();
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(item)) {
                count += inventory.getItem(slot).getCount();
            }
        }
        return count;
    }

    private static void arena(ScenarioContext ctx) {
        BlockSweeps.requireUnthrottledXp();
        Rolls.set(Rolls.Mode.OFF);
        ctx.clearAround(spot(ctx), DROP_RADIUS);
    }

    // --- Green Thumb: the crop replant ----------------------------------------------------------------------------

    /**
     * Wheat at {@code age} on farmland, an iron hoe, 16 seeds in another slot, Herbalism at {@code level}, every draw
     * {@code mode}; broken (sneaking when asked); then whether wheat stands there again and at what age
     * ({@code key.age}, -1 for none).
     */
    private static Step replantRound(String what, String key, int age, ToIntFunction<ScenarioContext> level,
            Rolls.Mode mode, boolean sneaking) {
        final int[] at = new int[1];
        final Step broken = Actions.breakBlock(what + ": break the wheat", HerbalismSubSkillScenarios::spot, FACE);
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server(what + ": wheat, a hoe, seeds", ctx -> {
            ctx.clearAround(spot(ctx), DROP_RADIUS);
            ctx.place(spot(ctx).below(), Blocks.FARMLAND.defaultBlockState());
            ctx.place(spot(ctx), Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, age));
            at[0] = level.applyAsInt(ctx);
            ctx.setLevel(HERBALISM, at[0]);
            ctx.holdInMainHand(new ItemStack(Items.IRON_HOE));
            ctx.player().getInventory().setItem(otherSlot(ctx), new ItemStack(Items.WHEAT_SEEDS, 16));
            Rolls.set(mode);
        }));
        steps.add(sneaking ? Abilities.withShift(what + ": sneaking", broken) : broken);
        if (sneaking) {
            steps.add(Abilities.letGoOfShift());
        }
        steps.add(Step.waitTicks(REPLANT_WAIT_TICKS));
        steps.add(Step.server(what + ": what stands there now", ctx -> {
            Rolls.set(Rolls.Mode.OFF);
            require(ctx.skillLevel(HERBALISM) == at[0], key + ": Herbalism levelled on the break");
            final BlockState now = ctx.level().getBlockState(spot(ctx));
            final int replanted = now.is(Blocks.WHEAT) ? now.getValue(BlockStateProperties.AGE_7) : -1;
            ctx.remember(key + ".age", replanted);
            ctx.note(String.format("%s: Herbalism %d, %s, the spot now %s", key, at[0], mode, now));
            ctx.clearAround(spot(ctx), DROP_RADIUS);
        }));
        return Step.sequence(what, steps);
    }

    private static void scoreReplant(ScenarioContext ctx, String key, int expectedAge, String name) {
        final int age = ctx.recallInt(key + ".age");
        check(age == expectedAge, name + ": " + (age < 0 ? "nothing was replanted" : "wheat came back at age " + age)
                + (expectedAge < 0 ? ", where nothing may replant" : ", expected age " + expectedAge));
    }

    /**
     * Mature wheat broken with a hoe: one level below Green Thumb, rolls ON, nothing replants (ruling 36). At rank 1,
     * ON: back a second later at age 1 (wheat comes back at its Green Thumb stage); OFF: nothing; sneaking, ON:
     * nothing. At rank 4, ON: age 4. Unripe wheat at rank 1, ON: back at age 0.
     */
    static Scenario greenThumbReplant() {
        final SubSkillType greenThumb = SubSkillType.HERBALISM_GREEN_THUMB;
        final ToIntFunction<ScenarioContext> rank1 = ctx -> unlock(greenThumb, 1);
        return new Scenario("herbalism.green_thumb.replant", "under the control no broken crop replants",
                TIMEOUT_TICKS, List.of(
                        Step.server("the arena", HerbalismSubSkillScenarios::arena),
                        replantRound("one level below Green Thumb, rolls ON", "gt.below", 7,
                                ctx -> unlock(greenThumb, 1) - 1, Rolls.Mode.ON, false),
                        replantRound("rank 1, rolls ON", "gt.rank1", 7, rank1, Rolls.Mode.ON, false),
                        replantRound("rank 1, rolls OFF", "gt.lost", 7, rank1, Rolls.Mode.OFF, false),
                        replantRound("rank 1, rolls ON, sneaking", "gt.sneaking", 7, rank1, Rolls.Mode.ON, true),
                        replantRound("rank 4, rolls ON", "gt.rank4", 7, ctx -> unlock(greenThumb, 4), Rolls.Mode.ON,
                                false),
                        replantRound("rank 1, unripe wheat, rolls ON", "gt.unripe", 3, rank1, Rolls.Mode.ON, false),
                        Step.server("score", ctx -> {
                            scoreReplant(ctx, "gt.below", -1, "one level below Green Thumb (ruling 36)");
                            scoreReplant(ctx, "gt.rank1", 1, "Green Thumb rank 1");
                            scoreReplant(ctx, "gt.lost", -1, "a lost Green Thumb roll");
                            scoreReplant(ctx, "gt.sneaking", -1, "a sneaking break");
                            scoreReplant(ctx, "gt.rank4", 4, "Green Thumb rank 4");
                            scoreReplant(ctx, "gt.unripe", 0, "unripe wheat at rank 1");
                        })));
    }

    // --- Green Thumb: the block conversion, and Shroom Thumb ------------------------------------------------------

    /**
     * {@code block} at the spot, {@code hand} in the main hand and {@code pack} in another slot, Herbalism at
     * {@code level}, every draw {@code mode}; one right-click on it. Remembers {@code key.block} and, for each item in
     * {@code counted}, {@code key.<item>} = how many the click spent.
     */
    private static Step useRound(String what, String key, Block block, Supplier<ItemStack> hand,
            Supplier<ItemStack> pack, ToIntFunction<ScenarioContext> level, Rolls.Mode mode, List<Item> counted) {
        final int[] before = new int[counted.size()];
        return Step.sequence(what, List.of(
                Step.server(what + ": the block, the hand, the level", ctx -> {
                    ctx.clearAround(spot(ctx), DROP_RADIUS);
                    ctx.place(spot(ctx), block.defaultBlockState());
                    ctx.setLevel(HERBALISM, level.applyAsInt(ctx));
                    ctx.holdInMainHand(hand.get());
                    ctx.player().getInventory().setItem(otherSlot(ctx), pack.get());
                    for (int i = 0; i < counted.size(); i++) {
                        before[i] = carried(ctx, counted.get(i));
                    }
                    Rolls.set(mode);
                }),
                Actions.useItemOn(what + ": right-click it", HerbalismSubSkillScenarios::spot, FACE),
                Step.waitTicks(SETTLE_TICKS),
                Step.server(what + ": scored", ctx -> {
                    Rolls.set(Rolls.Mode.OFF);
                    final Block now = ctx.level().getBlockState(spot(ctx)).getBlock();
                    ctx.remember(key + ".block", now);
                    final StringBuilder spent = new StringBuilder();
                    for (int i = 0; i < counted.size(); i++) {
                        final int used = before[i] - carried(ctx, counted.get(i));
                        ctx.remember(key + "." + BlockSweeps.name(counted.get(i)), used);
                        spent.append(' ').append(BlockSweeps.name(counted.get(i))).append(' ').append(used);
                    }
                    ctx.note(key + ": now " + BlockSweeps.name(now) + ", spent" + spent);
                })));
    }

    private static void scoreUse(ScenarioContext ctx, String key, Block expected, Map<Item, Integer> spent,
            String name) {
        final Block now = ctx.recall(key + ".block", Block.class);
        check(now == expected, name + ": the block became " + BlockSweeps.name(now) + ", expected "
                + BlockSweeps.name(expected));
        for (Map.Entry<Item, Integer> entry : spent.entrySet()) {
            final int used = ctx.recallInt(key + "." + BlockSweeps.name(entry.getKey()));
            check(used == entry.getValue(), name + ": " + used + " " + BlockSweeps.name(entry.getKey()) + " spent, "
                    + "expected " + entry.getValue());
        }
    }

    /**
     * Wheat seeds on cobblestone: one level below Green Thumb, rolls ON, it stays and no seed is spent. At rank 1, ON:
     * mossy cobblestone for one seed; OFF: it stays, and the seed is still spent (legacy). Dirt at rank 1, ON: grass.
     */
    static Scenario greenThumbBlock() {
        final SubSkillType greenThumb = SubSkillType.HERBALISM_GREEN_THUMB;
        final ToIntFunction<ScenarioContext> rank1 = ctx -> unlock(greenThumb, 1);
        // Built per round, in game: an ItemStack made while the registry is built (client init) crashes, its
        // components not bound yet.
        final Supplier<ItemStack> seeds = () -> new ItemStack(Items.WHEAT_SEEDS, 4);
        final Supplier<ItemStack> none = () -> ItemStack.EMPTY;
        final List<Item> counted = List.of(Items.WHEAT_SEEDS);
        return new Scenario("herbalism.green_thumb.block", "under the control no right-click with seeds converts",
                TIMEOUT_TICKS, List.of(
                        Step.server("the arena", HerbalismSubSkillScenarios::arena),
                        useRound("cobblestone, one level below, rolls ON", "gtb.below", Blocks.COBBLESTONE, seeds,
                                none, ctx -> unlock(greenThumb, 1) - 1, Rolls.Mode.ON, counted),
                        useRound("cobblestone, rank 1, rolls ON", "gtb.won", Blocks.COBBLESTONE, seeds,
                                none, rank1, Rolls.Mode.ON, counted),
                        useRound("cobblestone, rank 1, rolls OFF", "gtb.lost", Blocks.COBBLESTONE, seeds,
                                none, rank1, Rolls.Mode.OFF, counted),
                        useRound("dirt, rank 1, rolls ON", "gtb.dirt", Blocks.DIRT, seeds, none, rank1,
                                Rolls.Mode.ON, counted),
                        Step.server("score", ctx -> {
                            scoreUse(ctx, "gtb.below", Blocks.COBBLESTONE, Map.of(Items.WHEAT_SEEDS, 0),
                                    "one level below Green Thumb");
                            scoreUse(ctx, "gtb.won", Blocks.MOSSY_COBBLESTONE, Map.of(Items.WHEAT_SEEDS, 1),
                                    "a won Green Thumb on cobblestone");
                            scoreUse(ctx, "gtb.lost", Blocks.COBBLESTONE, Map.of(Items.WHEAT_SEEDS, 1),
                                    "a lost Green Thumb on cobblestone");
                            scoreUse(ctx, "gtb.dirt", Blocks.GRASS_BLOCK, Map.of(Items.WHEAT_SEEDS, 1),
                                    "a won Green Thumb on dirt");
                        })));
    }

    /**
     * A brown mushroom in hand, a red one in the pack, on dirt (Herbalism 100: Shroom Thumb has no ladder): rolls ON,
     * mycelium for one of each; OFF, dirt, and one of each still spent (legacy). No red mushroom, ON: dirt, no red
     * spent and the brown one never spent by mcMMO.
     */
    static Scenario shroomThumb() {
        final ToIntFunction<ScenarioContext> level = ctx -> 100;
        final Supplier<ItemStack> brown = () -> new ItemStack(Items.BROWN_MUSHROOM, 4);
        final Supplier<ItemStack> red = () -> new ItemStack(Items.RED_MUSHROOM, 4);
        final Supplier<ItemStack> none = () -> ItemStack.EMPTY;
        final List<Item> counted = List.of(Items.BROWN_MUSHROOM, Items.RED_MUSHROOM);
        return new Scenario("herbalism.shroom_thumb", "under the control no mushroom click turns dirt to mycelium",
                TIMEOUT_TICKS, List.of(
                        Step.server("the arena", HerbalismSubSkillScenarios::arena),
                        useRound("dirt, rolls ON", "st.won", Blocks.DIRT, brown, red, level, Rolls.Mode.ON, counted),
                        useRound("dirt, rolls OFF", "st.lost", Blocks.DIRT, brown, red, level, Rolls.Mode.OFF,
                                counted),
                        useRound("dirt, no red mushroom, rolls ON", "st.nored", Blocks.DIRT, brown, none,
                                level, Rolls.Mode.ON, counted),
                        Step.server("score", ctx -> {
                            scoreUse(ctx, "st.won", Blocks.MYCELIUM, Map.of(Items.BROWN_MUSHROOM, 1,
                                    Items.RED_MUSHROOM, 1), "a won Shroom Thumb");
                            scoreUse(ctx, "st.lost", Blocks.DIRT, Map.of(Items.BROWN_MUSHROOM, 1, Items.RED_MUSHROOM,
                                    1), "a lost Shroom Thumb");
                            // Vanilla may still place the held brown mushroom beside the dirt if the light allows it,
                            // so only the dirt and the red count are judged here.
                            scoreUse(ctx, "st.nored", Blocks.DIRT, Map.of(Items.RED_MUSHROOM, 0),
                                    "no red mushroom in the pack");
                        })));
    }

    // --- Hylian Luck ----------------------------------------------------------------------------------------------

    /**
     * The treasure the loaded {@code treasures.yml} gives for {@code group} at Herbalism {@code level} when the main
     * roll is won and the static rolls draw {@code draws} in order (the tail repeating): the first-match walk, in file
     * order, as {@code HerbalismManager#rollHylianLuck} does it. Null: no row wins.
     */
    private static Item expectedTreasure(String group, int level, double tail, double... draws) {
        final List<HylianTreasure> rows = McMMOMod.getTreasureConfig().getHylianTreasures(group);
        require(!rows.isEmpty(), "treasures.yml has no Hylian Luck row for " + group);
        int next = 0;
        for (HylianTreasure row : rows) {
            if (level < row.getDropLevel()) {
                continue;
            }
            final double draw = next < draws.length ? draws[next] : tail;
            next++;
            if (row.getDropChance() / 100.0D >= draw) {
                return Materials.item(row.getDrop().getMaterialId()).orElseThrow(
                        () -> new Verdict.Inconclusive("Hylian treasure " + row.getDrop().getMaterialId()
                                + " is no item here"));
            }
        }
        return null;
    }

    /** Every Hylian Luck treasure item in the loaded table, plus the two blocks' own drops. */
    private static List<Item> hylianItems() {
        final List<Item> items = new ArrayList<>(List.of(Items.POPPY, Items.FLOWER_POT));
        for (String group : List.of("Flowers", "Bushes", "Pots")) {
            for (HylianTreasure row : McMMOMod.getTreasureConfig().getHylianTreasures(group)) {
                Materials.item(row.getDrop().getMaterialId()).filter(item -> !items.contains(item))
                        .ifPresent(items::add);
            }
        }
        return items;
    }

    /**
     * {@code block} on grass at the spot, an iron sword, Herbalism at {@code level}, the draws {@code pin}ned; broken.
     * Remembers {@code key.draws}, whether the spot is empty ({@code key.gone}) and every Hylian item's count on the
     * ground and in the pack ({@code key.<item>}).
     */
    private static Step hylianRound(String what, String key, Block block, int level, Consumer<ScenarioContext> pin) {
        final int[] draws = new int[1];
        return Step.sequence(what, List.of(
                Step.server(what + ": the block, a sword, the level", ctx -> {
                    ctx.clearAround(spot(ctx), DROP_RADIUS);
                    ctx.place(spot(ctx).below(), Blocks.GRASS_BLOCK.defaultBlockState());
                    ctx.place(spot(ctx), block.defaultBlockState());
                    ctx.setLevel(HERBALISM, level);
                    ctx.holdInMainHand(new ItemStack(Items.IRON_SWORD));
                    draws[0] = Rolls.forcedDraws();
                    pin.accept(ctx);
                }),
                Actions.breakBlockMayCancel(what + ": break it", HerbalismSubSkillScenarios::spot, FACE),
                Step.waitTicks(SETTLE_TICKS),
                Step.server(what + ": scored", ctx -> {
                    ctx.remember(key + ".draws", Rolls.forcedDraws() - draws[0]);
                    Rolls.set(Rolls.Mode.OFF);
                    ctx.remember(key + ".gone", ctx.level().getBlockState(spot(ctx)).isAir());
                    final StringBuilder found = new StringBuilder();
                    for (Item item : hylianItems()) {
                        final int count = ctx.countItems(item, spot(ctx), DROP_RADIUS);
                        ctx.remember(key + "." + BlockSweeps.name(item), count);
                        if (count > 0) {
                            found.append(' ').append(BlockSweeps.name(item)).append(' ').append(count);
                        }
                    }
                    ctx.note(String.format("%s: Herbalism %d, %d draws, found%s", key, level,
                            ctx.recallInt(key + ".draws"), found.length() == 0 ? " nothing" : found));
                    ctx.clearAround(spot(ctx), DROP_RADIUS);
                })));
    }

    /** Server thread: {@code key} turned up exactly one {@code item} and none of the other Hylian items. */
    private static void scoreOnly(ScenarioContext ctx, String key, Item item, String name) {
        for (Item other : hylianItems()) {
            final int count = ctx.recallInt(key + "." + BlockSweeps.name(other));
            final int want = other == item ? 1 : 0;
            check(count == want, name + ": " + count + " " + BlockSweeps.name(other) + ", expected " + want);
        }
    }

    /**
     * An iron sword, Herbalism 100. A poppy, rolls OFF: the poppy drops. A poppy, rolls ON: the Flowers group's first
     * row (ruling 37: an apple), no poppy, 2 draws. A flower pot, OFF: gone, nothing drops (legacy). A pot, the main
     * roll won and the statics lost, lost, won: the third Pots row (a gold nugget), 4 draws: a row below the first can
     * drop. A poppy at Herbalism 0, ON: the poppy drops (the main chance is 0).
     */
    static Scenario hylianLuck() {
        final double won = Rolls.Mode.ON.draw();
        final double lost = Rolls.Mode.OFF.draw();
        final int level = 100;
        return new Scenario("herbalism.hylian_luck", "under the control a sword-broken poppy always drops itself",
                TIMEOUT_TICKS, List.of(
                        Step.server("the arena", HerbalismSubSkillScenarios::arena),
                        hylianRound("a poppy, rolls OFF", "hl.lost", Blocks.POPPY, level,
                                ctx -> Rolls.set(Rolls.Mode.OFF)),
                        hylianRound("a poppy, rolls ON", "hl.won", Blocks.POPPY, level,
                                ctx -> Rolls.set(Rolls.Mode.ON)),
                        hylianRound("a flower pot, rolls OFF", "hl.pot.lost", Blocks.FLOWER_POT, level,
                                ctx -> Rolls.set(Rolls.Mode.OFF)),
                        hylianRound("a flower pot, won / lost / lost / won", "hl.pot.third", Blocks.FLOWER_POT,
                                level, ctx -> Rolls.sequence(lost, won, lost, lost, won)),
                        hylianRound("a poppy at Herbalism 0, rolls ON", "hl.zero", Blocks.POPPY, 0,
                                ctx -> Rolls.set(Rolls.Mode.ON)),
                        Step.server("score", ctx -> {
                            scoreOnly(ctx, "hl.lost", Items.POPPY, "a poppy, the Hylian roll lost");
                            final Item flower = expectedTreasure("Flowers", level, won);
                            require(flower != null, "no Flowers row wins on won draws");
                            scoreOnly(ctx, "hl.won", flower, "a poppy, every roll won");
                            check(ctx.recallInt("hl.won.draws") == 2, "a won poppy drew "
                                    + ctx.recallInt("hl.won.draws") + " rolls, not 2 (the main roll, the first row)");
                            check(ctx.recall("hl.pot.lost.gone", Boolean.class), "a sword-struck pot on a lost roll "
                                    + "is still standing");
                            scoreOnly(ctx, "hl.pot.lost", null, "a flower pot, the Hylian roll lost");
                            final Item third = expectedTreasure("Pots", level, lost, lost, lost, won);
                            final Item first = expectedTreasure("Pots", level, won);
                            require(third != null && third != first, "the loaded treasures.yml's Pots rows cannot "
                                    + "show a later row winning (" + first + " either way): it predates ruling 37; "
                                    + "delete the run's treasures.yml");
                            scoreOnly(ctx, "hl.pot.third", third, "a flower pot, statics lost / lost / won");
                            check(ctx.recallInt("hl.pot.third.draws") == 4, "the pot walk drew "
                                    + ctx.recallInt("hl.pot.third.draws") + " rolls, not 4");
                            scoreOnly(ctx, "hl.zero", Items.POPPY, "a poppy at Herbalism 0");
                        })));
    }
}
