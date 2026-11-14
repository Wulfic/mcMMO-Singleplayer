package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.Brews.Brew;
import com.gmail.nossr50.clientsmoke.scenario.Brews.Payment;
import com.gmail.nossr50.clientsmoke.scenario.Brews.Row;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.GameType;

/**
 * Alchemy in a real brewing stand (TODO.md §87.C6c-2): putting mcMMO's ingredients in by click, shift-click and hopper
 * at and above the Concoctions tier (C6c-1), the brew gate, who gets paid, and every transition potions.yml declares.
 * Under the unhooked control {@code ControlAlchemyProbeMixin} cuts the slot, the hopper and both brew checks, and the
 * {@code useBlock} forward is cut already, so every scenario has a half only mcMMO can produce.
 */
final class AlchemyScenarios {

    private static final int TIMEOUT_TICKS = 20 * 60 * 2;
    private static final int SWEEP_TIMEOUT_TICKS = 20 * 60 * 8;
    private static final int RUN_TIMEOUT_TICKS = 20 * 60;
    private static final int SWEEP_RUN_TIMEOUT_TICKS = 20 * 60 * 6;
    /** Owned stands the sweep brews in, reused (call 3): with 100-tick brews loaded 5 ticks apart, 20 are ever busy. */
    private static final int SWEEP_STANDS = 24;
    /** Long enough for a refusal to have shown: a click lands within a tick or two, a hopper moves every 8. */
    private static final int SETTLE_TICKS = 10;
    private static final int HOPPER_SETTLE_TICKS = 60;
    private static final String BEFORE = "alchemy.before";

    private AlchemyScenarios() {
    }

    static List<Scenario> all() {
        return List.of(placeClick(), placeShiftClick(), placeHopper(), brewGate(), brewUnowned(), threeBottles(),
                everyTransition(), creative(), preventHopper());
    }

    // --- placement -------------------------------------------------------------------------------------------------

    private static BlockPos standAt(ScenarioContext ctx) {
        return ctx.at(2, 0, 0);
    }

    /** One container click from the client on the menu it shows, as a player's mouse sends it. */
    private static Step click(String what, int slot, int button, ContainerInput input) {
        return Step.client(what, ctx -> {
            final LocalPlayer player = ctx.minecraft().player;
            ctx.minecraft().gameMode.handleContainerInput(player.containerMenu.containerId, slot, button, input,
                    player);
        });
    }

    /** Server: the open menu's {@code slot} holds {@code count} of {@code item} (count 0: empty). */
    private static boolean slotHolds(ScenarioContext ctx, int slot, Item item, int count) {
        final ItemStack stack = ctx.player().containerMenu.getSlot(slot).getItem();
        return count == 0 ? stack.isEmpty() : stack.is(item) && stack.getCount() == count;
    }

    private static boolean cursorHolds(ScenarioContext ctx, Item item, int count) {
        final ItemStack carried = ctx.player().containerMenu.getCarried();
        return count == 0 ? carried.isEmpty() : carried.is(item) && carried.getCount() == count;
    }

    private static String menuState(ScenarioContext ctx) {
        return "ingredient slot " + ctx.player().containerMenu.getSlot(Brews.INGREDIENT).getItem() + ", cursor "
                + ctx.player().containerMenu.getCarried();
    }

    /** Client: the menu the client shows has {@code count} of {@code item} in {@code slot}. */
    private static Step clientShows(String what, int slot, Item item, int count, Verdict.Kind onTimeout) {
        return Step.untilClient(what, ctx -> {
            final LocalPlayer player = ctx.minecraft().player;
            if (player == null) {
                return false;
            }
            final ItemStack stack = player.containerMenu.getSlot(slot).getItem();
            return count == 0 ? stack.isEmpty() : stack.is(item) && stack.getCount() == count;
        }, 40, onTimeout);
    }

    /** Server thread: {@code item} x {@code count} in the player's inventory index {@code index}. */
    private static void give(ScenarioContext ctx, int index, Item item, int count) {
        ctx.player().getInventory().setItem(index, new ItemStack(item, count));
    }

    /** Server thread: potions.yml lists {@code ingredient} at exactly {@code tier}, or the scenario measures nothing. */
    private static void requireTier(String ingredient, int tier) {
        require(Brews.tierOf(ingredient) == tier, "potions.yml lists " + ingredient + " at tier "
                + Brews.tierOf(ingredient) + ", the scenario needs " + tier);
    }

    /**
     * At Concoctions tier 2, PICKUP clicks on the ingredient slot: QUARTZ (tier 3) stays on the cursor, NETHER_WART
     * (vanilla) goes in and comes back out, one CARROT (tier 2) goes in by a right-click and the other three by a
     * left-click; the client then shows what the server holds.
     */
    static Scenario placeClick() {
        final int quartz = Brews.MENU_INVENTORY;
        final int wart = Brews.MENU_INVENTORY + 1;
        final int carrot = Brews.MENU_INVENTORY + 2;
        final int slot = Brews.INGREDIENT;
        return new Scenario("alchemy.place.click", "NETHER_WART goes in by the same clicks", TIMEOUT_TICKS, List.of(
                Step.server("a stand; Concoctions tier 2; quartz, wart, four carrots", ctx -> {
                    Brews.ready(ctx);
                    requireTier("CARROT", 2);
                    requireTier("QUARTZ", 3);
                    Brews.levelForTier(ctx, 2, 0.0F);
                    Brews.placeStand(ctx, standAt(ctx));
                    give(ctx, Brews.INVENTORY_INDEX, Items.QUARTZ, 1);
                    give(ctx, Brews.INVENTORY_INDEX + 1, Items.NETHER_WART, 1);
                    give(ctx, Brews.INVENTORY_INDEX + 2, Items.CARROT, 4);
                }),
                Brews.open(AlchemyScenarios::standAt),
                clientShows("the client shows the carrots", carrot, Items.CARROT, 4, Verdict.Kind.INCONCLUSIVE),
                click("pick up the quartz", quartz, 0, ContainerInput.PICKUP),
                Step.untilServer("the quartz on the cursor", ctx -> cursorHolds(ctx, Items.QUARTZ, 1), 40,
                        Verdict.Kind.INCONCLUSIVE),
                click("drop it on the ingredient slot", slot, 0, ContainerInput.PICKUP),
                Step.waitTicks(SETTLE_TICKS),
                Step.server("the quartz was refused", ctx -> check(slotHolds(ctx, slot, Items.QUARTZ, 0)
                        && cursorHolds(ctx, Items.QUARTZ, 1), "a tier-3 ingredient went in at tier 2: "
                        + menuState(ctx))),
                click("put the quartz back", quartz, 0, ContainerInput.PICKUP),
                Step.untilServer("the cursor is empty", ctx -> cursorHolds(ctx, Items.QUARTZ, 0), 40,
                        Verdict.Kind.INCONCLUSIVE),
                click("pick up the wart", wart, 0, ContainerInput.PICKUP),
                click("drop it on the ingredient slot", slot, 0, ContainerInput.PICKUP),
                Step.untilServer("the wart went in (vanilla)", ctx -> slotHolds(ctx, slot, Items.NETHER_WART, 1), 40,
                        Verdict.Kind.INCONCLUSIVE, () -> "the slot never took a vanilla ingredient"),
                click("take the wart back", slot, 0, ContainerInput.PICKUP),
                click("put it back", wart, 0, ContainerInput.PICKUP),
                Step.untilServer("the slot and cursor are empty", ctx -> slotHolds(ctx, slot, Items.NETHER_WART, 0)
                        && cursorHolds(ctx, Items.NETHER_WART, 0), 40, Verdict.Kind.INCONCLUSIVE),
                click("pick up the carrots", carrot, 0, ContainerInput.PICKUP),
                Step.untilServer("four carrots on the cursor", ctx -> cursorHolds(ctx, Items.CARROT, 4), 40,
                        Verdict.Kind.INCONCLUSIVE),
                click("right-click one onto the ingredient slot", slot, 1, ContainerInput.PICKUP),
                Step.waitTicks(SETTLE_TICKS),
                Step.server("one carrot went in", ctx -> check(slotHolds(ctx, slot, Items.CARROT, 1)
                        && cursorHolds(ctx, Items.CARROT, 3), "a right-click of a tier-2 ingredient at tier 2: "
                        + menuState(ctx))),
                click("left-click the rest on", slot, 0, ContainerInput.PICKUP),
                Step.waitTicks(SETTLE_TICKS),
                Step.server("all four went in", ctx -> check(slotHolds(ctx, slot, Items.CARROT, 4)
                        && cursorHolds(ctx, Items.CARROT, 0), "a left-click of a tier-2 ingredient at tier 2: "
                        + menuState(ctx))),
                clientShows("the client shows the four carrots in the stand", slot, Items.CARROT, 4,
                        Verdict.Kind.FAIL)));
    }

    /**
     * At tier 2, QUICK_MOVE from the inventory: QUARTZ first, onto an empty ingredient slot, goes elsewhere in the
     * inventory; then CARROT lands in the ingredient slot, on the server and, after the sync, on the client.
     */
    static Scenario placeShiftClick() {
        final int quartz = Brews.MENU_INVENTORY;
        final int carrot = Brews.MENU_INVENTORY + 1;
        final int slot = Brews.INGREDIENT;
        return new Scenario("alchemy.place.shift_click", "the quartz the same click moves stays out", TIMEOUT_TICKS,
                List.of(
                Step.server("a stand; tier 2; quartz, two carrots", ctx -> {
                    Brews.ready(ctx);
                    requireTier("CARROT", 2);
                    requireTier("QUARTZ", 3);
                    Brews.levelForTier(ctx, 2, 0.0F);
                    Brews.placeStand(ctx, standAt(ctx));
                    give(ctx, Brews.INVENTORY_INDEX, Items.QUARTZ, 1);
                    give(ctx, Brews.INVENTORY_INDEX + 1, Items.CARROT, 2);
                }),
                Brews.open(AlchemyScenarios::standAt),
                clientShows("the client shows the carrots", carrot, Items.CARROT, 2, Verdict.Kind.INCONCLUSIVE),
                click("shift-click the quartz", quartz, 0, ContainerInput.QUICK_MOVE),
                Step.waitTicks(SETTLE_TICKS),
                Step.server("the quartz stayed out of the stand", ctx -> {
                    check(slotHolds(ctx, slot, Items.QUARTZ, 0), "a shift-click put a tier-3 ingredient in at tier 2: "
                            + menuState(ctx));
                    require(Anvils.countInInventory(ctx, Items.QUARTZ) == 1, "the quartz left the inventory");
                }),
                click("shift-click the carrots", carrot, 0, ContainerInput.QUICK_MOVE),
                Step.waitTicks(SETTLE_TICKS),
                Step.server("the carrots went in", ctx -> check(slotHolds(ctx, slot, Items.CARROT, 2),
                        "a shift-click of a tier-2 ingredient at tier 2: " + menuState(ctx))),
                clientShows("the client shows them in the stand", slot, Items.CARROT, 2, Verdict.Kind.FAIL)));
    }

    /** A hopper over one stand, filled with one {@code item}. */
    private record Feed(BlockPos stand, Item item, boolean owned, boolean goesIn) {
        String name() {
            return item + " into " + (owned ? "an owned" : "an unowned") + " stand";
        }
    }

    private static HopperBlockEntity hopper(ScenarioContext ctx, BlockPos stand) {
        final HopperBlockEntity hopper =
                ctx.level().getBlockEntity(stand.above()) instanceof HopperBlockEntity h ? h : null;
        require(hopper != null, "no hopper above " + stand);
        return hopper;
    }

    /** Server thread: a hopper above {@code feed}'s stand, pointing down into it, holding one {@code item}. */
    private static void feed(ScenarioContext ctx, Feed feed) {
        ctx.place(feed.stand().above(), Blocks.HOPPER.defaultBlockState());
        Brews.track(feed.stand().above());
        hopper(ctx, feed.stand()).setItem(0, new ItemStack(feed.item()));
    }

    /** Server thread: where {@code feed}'s item is now, a FAIL message or null. */
    private static String fedWrong(ScenarioContext ctx, Feed feed) {
        final boolean in = Brews.stand(ctx, feed.stand()).getItem(Brews.INGREDIENT).is(feed.item());
        final boolean held = hopper(ctx, feed.stand()).getItem(0).is(feed.item());
        if (feed.goesIn() ? in : held && !in) {
            return null;
        }
        return feed.name() + ": " + (in ? "went in" : held ? "stayed in the hopper" : "is in neither");
    }

    /**
     * Hoppers over four stands at once: the owner at tier 2 gets CARROT in and QUARTZ refused; an unowned stand (tier
     * 1) gets LILY_PAD in and CARROT refused. Then {@code Enabled_for_Hoppers: false}: LILY_PAD stays in the hopper.
     */
    // --- Prevent_Hopper_Transfer_* (TODO.md §87.E9) -----------------------------------------------------------------

    /** One stand's feed: a hopper above it with nether wart, a hopper on its west side with a water bottle and powder. */
    private record SideFeed(BlockPos stand) {
        BlockPos top() {
            return stand.above();
        }

        BlockPos side() {
            return stand.west();
        }
    }

    /** Server thread: {@code feed}'s stand (its fuel slot empty, so powder has room) and both hoppers, loaded. */
    private static void sideFeed(ScenarioContext ctx, SideFeed feed) {
        Brews.placeStand(ctx, feed.stand());
        Brews.stand(ctx, feed.stand()).setItem(Brews.FUEL, ItemStack.EMPTY);
        ctx.place(feed.side(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
        Brews.track(feed.side());
        ctx.place(feed.top(), Blocks.HOPPER.defaultBlockState());
        Brews.track(feed.top());
        hopperAt(ctx, feed.top()).setItem(0, new ItemStack(Items.NETHER_WART));
        final HopperBlockEntity side = hopperAt(ctx, feed.side());
        side.setItem(0, PotionContents.createItemStack(Items.POTION, Potions.WATER));
        side.setItem(1, new ItemStack(Items.BLAZE_POWDER));
    }

    private static HopperBlockEntity hopperAt(ScenarioContext ctx, BlockPos pos) {
        final HopperBlockEntity hopper = ctx.level().getBlockEntity(pos) instanceof HopperBlockEntity h ? h : null;
        require(hopper != null, "no hopper at " + pos);
        return hopper;
    }

    private static boolean holds(HopperBlockEntity hopper, Item item) {
        for (int slot = 0; slot < hopper.getContainerSize(); slot++) {
            if (hopper.getItem(slot).is(item)) {
                return true;
            }
        }
        return false;
    }

    /** Server thread: null when the wart / bottle / powder each stayed or left as told, else what went wrong. */
    private static String sideFeedWrong(ScenarioContext ctx, SideFeed feed, boolean wartStays, boolean bottleStays) {
        final List<String> wrong = new ArrayList<>();
        if (holds(hopperAt(ctx, feed.top()), Items.NETHER_WART) != wartStays) {
            wrong.add("the nether wart " + (wartStays ? "went in" : "stayed in its hopper"));
        }
        if (holds(hopperAt(ctx, feed.side()), Items.POTION) != bottleStays) {
            wrong.add("the water bottle " + (bottleStays ? "went in" : "stayed in its hopper"));
        }
        if (holds(hopperAt(ctx, feed.side()), Items.BLAZE_POWDER)) {
            wrong.add("the blaze powder stayed in its hopper (fuel is never blocked)");
        }
        return wrong.isEmpty() ? null : String.join(", ", wrong);
    }

    private static Step sideFeedRound(String what, SideFeed[] feed, Consumer<ScenarioContext> config,
            boolean wartStays, boolean bottleStays) {
        return Step.sequence(what, List.of(
                Step.server(what + ": the switches, a stand, two hoppers", ctx -> {
                    config.accept(ctx);
                    sideFeed(ctx, feed[0]);
                }),
                Step.waitTicks(HOPPER_SETTLE_TICKS),
                Step.server(what + ": where everything is", ctx -> {
                    final String wrong = sideFeedWrong(ctx, feed[0], wartStays, bottleStays);
                    check(wrong == null, what + ": " + wrong);
                })));
    }

    /**
     * Both switches off: the wart (from above), the water bottle and the powder (from the side) all go in. Ingredients
     * on: the wart stays in its hopper, the bottle and powder go in. Bottles on (Ingredients off): the bottle stays,
     * the wart and powder go in. The switches shut slots, never fuel.
     */
    static Scenario preventHopper() {
        final SideFeed[] off = new SideFeed[1];
        final SideFeed[] ingredients = new SideFeed[1];
        final SideFeed[] bottles = new SideFeed[1];
        final String preventIngredients = "Skills.Alchemy.Prevent_Hopper_Transfer_Ingredients";
        final String preventBottles = "Skills.Alchemy.Prevent_Hopper_Transfer_Bottles";
        return new Scenario("alchemy.hopper.prevent", "under the control a shut slot still takes from its hopper",
                TIMEOUT_TICKS, List.of(
                        Step.server("three spots", ctx -> {
                            Brews.ready(ctx);
                            off[0] = new SideFeed(ctx.at(3, 0, -3));
                            ingredients[0] = new SideFeed(ctx.at(3, 0, 0));
                            bottles[0] = new SideFeed(ctx.at(3, 0, 3));
                        }),
                        sideFeedRound("both switches off", off, ctx -> {
                            ConfigOverrides.setGeneral(preventIngredients, false,
                                    () -> !McMMOMod.getGeneralConfig().getPreventHopperTransferIngredients());
                            ConfigOverrides.setGeneral(preventBottles, false,
                                    () -> !McMMOMod.getGeneralConfig().getPreventHopperTransferBottles());
                        }, false, false),
                        sideFeedRound("Prevent_Hopper_Transfer_Ingredients on", ingredients,
                                ctx -> ConfigOverrides.setGeneral(preventIngredients, true,
                                        () -> McMMOMod.getGeneralConfig().getPreventHopperTransferIngredients()),
                                true, false),
                        sideFeedRound("Prevent_Hopper_Transfer_Bottles on, Ingredients off", bottles, ctx -> {
                            ConfigOverrides.setGeneral(preventIngredients, false,
                                    () -> !McMMOMod.getGeneralConfig().getPreventHopperTransferIngredients());
                            ConfigOverrides.setGeneral(preventBottles, true,
                                    () -> McMMOMod.getGeneralConfig().getPreventHopperTransferBottles());
                        }, false, true)));
    }

    static Scenario placeHopper() {
        final List<Feed> feeds = new ArrayList<>();
        final List<String> stillOut = new java.util.concurrent.CopyOnWriteArrayList<>();
        final Feed[] off = new Feed[1];
        return new Scenario("alchemy.place.hopper", "the above-tier item stays in its hopper; the option off keeps "
                + "hoppers vanilla", TIMEOUT_TICKS, List.of(
                Step.server("four stands, two to claim; tier 2", ctx -> {
                    Brews.ready(ctx);
                    requireTier("CARROT", 2);
                    requireTier("QUARTZ", 3);
                    requireTier("WATER_LILY", 1);
                    Brews.levelForTier(ctx, 2, 0.0F);
                    feeds.add(new Feed(ctx.at(2, 0, -2), Items.CARROT, true, true));
                    feeds.add(new Feed(ctx.at(2, 0, 0), Items.QUARTZ, true, false));
                    feeds.add(new Feed(ctx.at(2, 0, 2), Items.LILY_PAD, false, true));
                    feeds.add(new Feed(ctx.at(0, 0, -2), Items.CARROT, false, false));
                    off[0] = new Feed(ctx.at(0, 0, 2), Items.LILY_PAD, false, false);
                    for (Feed feed : feeds) {
                        Brews.placeStand(ctx, feed.stand());
                    }
                    Brews.placeStand(ctx, off[0].stand());
                }),
                Step.each("claim", ctx -> feeds.stream().filter(Feed::owned).toList(), Feed::name,
                        feed -> Brews.claim("claim the stand for " + feed.name(), ctx -> feed.stand())),
                Step.server("close the menu; a hopper over every stand", ctx -> {
                    ctx.player().closeContainer();
                    feeds.forEach(feed -> feed(ctx, feed));
                }),
                Step.untilServer("the allowed items went in", ctx -> {
                    stillOut.clear();
                    feeds.stream().filter(Feed::goesIn).map(feed -> fedWrong(ctx, feed))
                            .filter(java.util.Objects::nonNull).forEach(stillOut::add);
                    return stillOut.isEmpty();
                }, HOPPER_SETTLE_TICKS, Verdict.Kind.FAIL, () -> String.join(" | ", stillOut)),
                Step.waitTicks(HOPPER_SETTLE_TICKS),
                Step.server("every hopper did what its stand's tier says", ctx -> {
                    final List<String> wrong = feeds.stream().map(feed -> fedWrong(ctx, feed))
                            .filter(java.util.Objects::nonNull).toList();
                    check(wrong.isEmpty(), String.join(" | ", wrong));
                }),
                Step.server("Enabled_for_Hoppers: false; a lily pad over an unowned stand", ctx -> {
                    Brews.setHopperOption(false);
                    feed(ctx, off[0]);
                }),
                Step.waitTicks(HOPPER_SETTLE_TICKS),
                Step.server("it stayed in the hopper", ctx -> {
                    final String wrong = fedWrong(ctx, off[0]);
                    Brews.restoreHopperOption();
                    check(wrong == null, "with Enabled_for_Hoppers false, " + wrong);
                })));
    }

    // --- the brew ---------------------------------------------------------------------------------------------------

    /** Server thread: the row {@code potion} + {@code ingredient} as written, or INCONCLUSIVE. */
    private static Row row(String potion, String ingredient) {
        return Brews.rows().stream().filter(r -> r.potion().equals(potion) && r.ingredient().equals(ingredient))
                .findFirst().orElseThrow(() -> new Verdict.Inconclusive("potions.yml has no " + potion + " + "
                        + ingredient));
    }

    /**
     * Server thread: mcMMO must brew {@code row} in the stand at {@code pos} and pay its stage ({@code pays}). A row
     * that pays must pay something: a stage priced 0 makes "it pays" and "it pays nobody" the same observation.
     */
    private static Brew mcmmoBrew(Row row, BlockPos pos, boolean pays) {
        final Brew priced = Brews.mcmmo(row.name(), pos, List.of(Brews.requireBottle(row.potion())),
                Brews.ingredient(row.ingredient()), List.of(Brews.requireBottle(row.child())));
        require(priced.expectedXp > 0.0F, row.name() + " pays " + priced.expectedXp + " XP, so it cannot show a "
                + "payment");
        return pays ? priced : new Brew(priced.name + " (pays nobody)", pos, List.of(priced.bottles),
                priced.ingredient, true, List.of(priced.outputs), 0.0F);
    }

    /** {@code brews} in their stands, run, then scored: only Alchemy may move. */
    private static List<Step> brewAndScore(String what, List<Brew> brews, boolean zero) {
        final List<Payment> payments = new ArrayList<>();
        return List.of(
                Step.server("before " + what, ctx -> ctx.remember(BEFORE, new Anvils.Snapshot(ctx.skillSnapshot()))),
                Brews.run(what, () -> brews, payments, zero, RUN_TIMEOUT_TICKS),
                Step.server("score " + what, ctx -> Brews.scored(ctx, brews, payments,
                        ctx.recall(BEFORE, Anvils.Snapshot.class))));
    }

    private static List<Step> concat(List<List<Step>> parts) {
        final List<Step> all = new ArrayList<>();
        parts.forEach(all::addAll);
        return all;
    }

    /**
     * The brew is judged at the owner's tier. At tier 2, put in directly: AWKWARD + QUARTZ (tier 3) never starts,
     * AWKWARD + CARROT (tier 2) brews its child and pays. At tier 1, AWKWARD + PHANTOM_MEMBRANE (tier 2, and vanilla's)
     * brews vanilla's slow falling for no XP (owner ruling 5); at tier 2 the same pays.
     */
    static Scenario brewGate() {
        final List<Brew> tier2 = new ArrayList<>();
        final List<Brew> tier1 = new ArrayList<>();
        final List<Brew> again = new ArrayList<>();
        final Function<ScenarioContext, BlockPos> quartz = ctx -> ctx.at(2, 0, -2);
        final Function<ScenarioContext, BlockPos> carrot = ctx -> ctx.at(2, 0, 0);
        final Function<ScenarioContext, BlockPos> membrane = ctx -> ctx.at(2, 0, 2);
        return new Scenario("alchemy.tier.brew_gate", "the tier-2 brew in the next stand brews and pays",
                TIMEOUT_TICKS, concat(List.of(
                List.of(Step.server("three stands; tier 2", ctx -> {
                    Brews.ready(ctx);
                    requireTier("QUARTZ", 3);
                    requireTier("CARROT", 2);
                    requireTier("PHANTOM_MEMBRANE", 2);
                    final Row above = row("POTION_OF_AWKWARD", "QUARTZ");
                    final Row at = row("POTION_OF_AWKWARD", "CARROT");
                    final Row vanilla = row("POTION_OF_AWKWARD", "PHANTOM_MEMBRANE");
                    final ItemStack awkward = Brews.requireBottle("POTION_OF_AWKWARD");
                    tier2.add(new Brew(above.name() + " at tier 2", quartz.apply(ctx), List.of(awkward),
                            new ItemStack(Items.QUARTZ), false, List.of(awkward), 0.0F));
                    tier2.add(mcmmoBrew(at, carrot.apply(ctx), true));
                    tier1.add(new Brew(vanilla.name() + " at tier 1 (vanilla's)", membrane.apply(ctx),
                            List.of(awkward), new ItemStack(Items.PHANTOM_MEMBRANE), true,
                            List.of(PotionContents.createItemStack(Items.POTION,
                                    net.minecraft.world.item.alchemy.Potions.SLOW_FALLING)), 0.0F));
                    again.add(mcmmoBrew(vanilla, membrane.apply(ctx), true));
                    Brews.levelForTier(ctx, 2, tier2.get(1).expectedXp);
                    for (BlockPos pos : List.of(quartz.apply(ctx), carrot.apply(ctx), membrane.apply(ctx))) {
                        Brews.placeStand(ctx, pos);
                    }
                }),
                Brews.claim("claim the quartz stand", quartz),
                Brews.claim("claim the carrot stand", carrot),
                Brews.claim("claim the membrane stand", membrane)),
                brewAndScore("the tier-2 brews", tier2, false),
                List.of(Step.server("tier 1", ctx -> Brews.levelForTier(ctx, 1, 0.0F))),
                brewAndScore("the membrane at tier 1", tier1, false),
                List.of(Step.server("tier 2", ctx -> Brews.levelForTier(ctx, 2, again.get(0).expectedXp))),
                brewAndScore("the membrane at tier 2", again, false))));
    }

    /**
     * POTION_OF_RESISTANCE + GLOWSTONE_DUST (mcMMO's own potion, no vanilla recipe) in a stand nobody clicked brews at
     * tier 1 and pays nobody; the player clicks it, and the same brew pays its stage 3. Not gate 5's REDSTONE: that
     * extension is a same-stage swap, stage 5, which pays 0, so "it pays" could not fail (mutation d, measured).
     */
    static Scenario brewUnowned() {
        final List<Brew> unowned = new ArrayList<>();
        final List<Brew> owned = new ArrayList<>();
        return new Scenario("alchemy.brew.unowned", "the same stand, clicked, pays", TIMEOUT_TICKS, concat(List.of(
                List.of(Step.server("a stand nobody clicked", ctx -> {
                    Brews.ready(ctx);
                    final Row row = row("POTION_OF_RESISTANCE", "GLOWSTONE_DUST");
                    requireTier("GLOWSTONE_DUST", 1);
                    unowned.add(mcmmoBrew(row, standAt(ctx), false));
                    owned.add(mcmmoBrew(row, standAt(ctx), true));
                    Brews.levelForTier(ctx, 1, owned.get(0).expectedXp);
                    Brews.placeStand(ctx, standAt(ctx));
                })),
                brewAndScore("the unowned brew", unowned, false),
                List.of(Brews.claim("click the stand", AlchemyScenarios::standAt)),
                brewAndScore("the clicked brew", owned, false))));
    }

    /** Three different bottles, one GUNPOWDER: three children, one gunpowder used, the three stages paid. */
    static Scenario threeBottles() {
        final List<Brew> brew = new ArrayList<>();
        return new Scenario("alchemy.brew.three_bottles", "every bottle's child and stage", TIMEOUT_TICKS,
                concat(List.of(
                List.of(Step.server("three potions GUNPOWDER brews", ctx -> {
                    Brews.ready(ctx);
                    requireTier("GUNPOWDER", 1);
                    final List<String> keys = Brews.potionKeys();
                    final List<ItemStack> bottles = new ArrayList<>();
                    final List<ItemStack> outputs = new ArrayList<>();
                    final List<String> names = new ArrayList<>();
                    for (Row row : Brews.rows()) {
                        final ItemStack bottle = Brews.bottle(row.potion());
                        final ItemStack child = Brews.bottle(row.child());
                        if (bottles.size() < 3 && row.ingredient().equals("GUNPOWDER") && bottle != null
                                && child != null && row.potion().equals(Brews.resolver(keys, bottle))
                                && bottle.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS) != null
                                && bottle.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS).potion()
                                        .isPresent()) {
                            bottles.add(bottle);
                            outputs.add(child);
                            names.add(row.potion());
                        }
                    }
                    require(bottles.size() == 3, "fewer than three potions brew with GUNPOWDER: " + names);
                    brew.add(Brews.mcmmo(names + " + GUNPOWDER", standAt(ctx), bottles, Items.GUNPOWDER, outputs));
                    // Any tier brews GUNPOWDER (tier 1, and tiers cascade); only tier 8's band is open-ended, so it
                    // is the one sure to hold three stages (a lower band can be too narrow: measured, fabric-26.3).
                    Brews.levelForTier(ctx, 8, brew.get(0).expectedXp);
                    Brews.placeStand(ctx, standAt(ctx));
                    ctx.note("bottles " + names);
                }),
                Brews.claim("claim the stand", AlchemyScenarios::standAt)),
                brewAndScore("the three bottles", brew, false))));
    }

    /**
     * Every transition in potions.yml (439), each in its own load of one of {@link #SWEEP_STANDS} owned stands at
     * Concoctions tier 8: its child (as the first potion in file order with that bottle decides, C6c-M5), one
     * ingredient used, its stage's price. A row whose ingredient is in no tier is a FAIL (owner ruling 6).
     */
    static Scenario everyTransition() {
        final List<Brew> brews = new ArrayList<>();
        final List<BlockPos> stands = new ArrayList<>();
        final List<String> wrong = new ArrayList<>();
        final List<Payment> payments = new ArrayList<>();
        return new Scenario("alchemy.brew.every_transition", "every transition brews its own child and stage",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("every transition; tier 8", ctx -> {
                    Brews.ready(ctx);
                    final List<Row> rows = Brews.rows();
                    final List<String> keys = Brews.potionKeys();
                    final List<BlockPos> ring = Kitchens.ring(ctx);
                    require(ring.size() >= SWEEP_STANDS, "fewer places in reach than stands");
                    stands.addAll(ring.subList(0, SWEEP_STANDS));
                    final List<String> skipped = new ArrayList<>();
                    final List<String> shadowed = new ArrayList<>();
                    final Set<String> brewed = new LinkedHashSet<>();
                    float most = 0.0F;
                    for (Row row : rows) {
                        brewed.add(row.ingredient());
                        final int tier = Brews.tierOf(row.ingredient());
                        if (tier == 0) {
                            wrong.add(row.name() + ": " + row.ingredient() + " is in no Concoctions tier, so this brew "
                                    + "can never happen");
                        }
                        final ItemStack input = Brews.bottle(row.potion());
                        if (input == null) {
                            skipped.add(row.name() + " (the input did not load)");
                            continue;
                        }
                        final Item ingredient = Brews.ingredient(row.ingredient());
                        final String decides = Brews.resolver(keys, input);
                        require(decides != null, row.potion() + "'s own bottle resolves to no potion");
                        final String child = Brews.potionsFile().getString("Potions." + decides + ".Children."
                                + row.ingredient());
                        if (!decides.equals(row.potion())) {
                            shadowed.add(row.name() + " (decided by " + decides + (child == null ? ", which has no "
                                    + row.ingredient() + " brew" : ": " + child) + ")");
                        }
                        final BlockPos pos = stands.get(brews.size() % SWEEP_STANDS);
                        final Brew brew;
                        if (child == null) {
                            brew = new Brew(row.name(), pos, List.of(input), new ItemStack(ingredient), null, null,
                                    0.0F);
                        } else {
                            final ItemStack made = Brews.bottle(child);
                            if (made == null) {
                                // Two different facts: a child the file never defines is a defect in the file
                                // (LINGERING_POTION_OF_WIND_CHARGING, measured); one defined but not loaded is this
                                // Minecraft version lacking its potion or effect.
                                skipped.add(row.name() + " (" + child + (Brews.potionsFile().contains("Potions." + child)
                                        ? " did not load on this version)" : " is not defined in potions.yml)"));
                                continue;
                            }
                            if (!made.is(Brews.material(child))) {
                                wrong.add(row.name() + ": " + child + " is built as " + made.getItem()
                                        + ", its row says " + Brews.material(child));
                            }
                            brew = tier == 0
                                    ? new Brew(row.name(), pos, List.of(input), new ItemStack(ingredient), false,
                                            List.of(input), 0.0F)
                                    : Brews.mcmmo(row.name(), pos, List.of(input), ingredient, List.of(made));
                        }
                        brews.add(brew);
                        most = Math.max(most, brew.expectedXp);
                    }
                    Brews.levelForTier(ctx, 8, most * 5.0F + 1.0F);
                    for (BlockPos pos : stands) {
                        Brews.placeStand(ctx, pos);
                    }
                    final String summary = rows.size() + " transitions, " + brews.size() + " brewed in "
                            + SWEEP_STANDS + " stands at Alchemy " + ctx.skillLevel(PrimarySkillType.ALCHEMY)
                            + "; shadowed " + shadowed.size() + ": " + shadowed + "; skipped " + skipped.size() + ": "
                            + skipped + "; tier ingredients no transition names: " + Brews.unbrewed(brewed);
                    ctx.note(summary);
                    ScenarioRunner.LOGGER.info("mcMMO scenarios: alchemy.brew.every_transition: {}", summary);
                    ctx.remember(BEFORE, new Anvils.Snapshot(ctx.skillSnapshot()));
                }),
                Step.each("claim", ctx -> stands, BlockPos::toShortString,
                        pos -> Brews.claim("claim the stand at " + pos.toShortString(), ctx -> pos)),
                Step.server("close the menu", ctx -> ctx.player().closeContainer()),
                Brews.run("every transition, 5 ticks apart", () -> brews, payments, true, SWEEP_RUN_TIMEOUT_TICKS),
                Step.server("each brewed its child and paid its stage", ctx -> {
                    final List<String> failures = new ArrayList<>(wrong);
                    failures.addAll(Brews.score(ctx, brews, payments));
                    check(failures.isEmpty(), failures.size() + " wrong of " + brews.size() + " brews: "
                            + String.join(" | ", failures));
                })));
    }

    /** A creative owner's brew completes and pays nothing (§87.A M3); in survival the same brew pays. */
    static Scenario creative() {
        final List<Brew> inCreative = new ArrayList<>();
        final List<Brew> inSurvival = new ArrayList<>();
        return new Scenario("alchemy.xp.creative", "the same brew in survival pays", TIMEOUT_TICKS, concat(List.of(
                List.of(Step.server("a stand; creative", ctx -> {
                    Brews.ready(ctx);
                    final Row row = row("POTION_OF_AWKWARD", "SUGAR");
                    requireTier("SUGAR", 1);
                    inCreative.add(mcmmoBrew(row, standAt(ctx), false));
                    inSurvival.add(mcmmoBrew(row, standAt(ctx), true));
                    Brews.levelForTier(ctx, 1, inSurvival.get(0).expectedXp);
                    Brews.placeStand(ctx, standAt(ctx));
                    ctx.player().setGameMode(GameType.CREATIVE);
                }),
                Step.untilClient("the client plays in CREATIVE", c -> c.minecraft().gameMode != null
                        && c.minecraft().gameMode.getPlayerMode() == GameType.CREATIVE, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Brews.claim("claim the stand in creative", AlchemyScenarios::standAt)),
                brewAndScore("the creative brew", inCreative, false),
                List.of(Step.server("back to survival", ctx -> ctx.player().setGameMode(GameType.SURVIVAL)),
                        Step.untilClient("the client plays in SURVIVAL", ScenarioContext::clientInSurvival, 100,
                                Verdict.Kind.INCONCLUSIVE)),
                brewAndScore("the survival brew", inSurvival, false))));
    }
}
