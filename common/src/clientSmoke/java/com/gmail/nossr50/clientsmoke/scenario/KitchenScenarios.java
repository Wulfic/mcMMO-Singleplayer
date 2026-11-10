package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.Kitchens.Kind;
import com.gmail.nossr50.clientsmoke.scenario.Kitchens.Payment;
import com.gmail.nossr50.clientsmoke.scenario.Kitchens.Row;
import com.gmail.nossr50.clientsmoke.scenario.Kitchens.Station;
import com.gmail.nossr50.clientsmoke.scenario.mixin.CookingManagerProbeAccessor;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;

/**
 * Smelting's furnace and Cooking's three seams (TODO.md §87.C6b): every priced input through every block vanilla cooks
 * it on, every crafted row at the grid, the batch, the 2x2 grid, the Crafter, the hourly cap and creative. Smelting pays
 * no XP (GitHub #19), so its proof is that nothing moves, with Fuel Efficiency as the half that only mcMMO's owner map
 * can produce. Under the unhooked control the owner map stays empty (the {@code useBlock} forward fills it) and the grid
 * is cut by {@code ControlCookingProbeMixin}, so every scenario has a half that must FAIL there.
 */
final class KitchenScenarios {

    private static final int SWEEP_TIMEOUT_TICKS = 20 * 60 * 5;
    private static final int TIMEOUT_TICKS = 20 * 60 * 2;
    /** Every station started and cooked, with room for the slowest (a campfire's 600 ticks). */
    private static final int RUN_TIMEOUT_TICKS = 20 * 60 * 3;
    private static final String BEFORE = "kitchen.before";
    private static final String XP_BEFORE = "kitchen.xpBefore";
    private static final String PER_CRAFT = "kitchen.perCraft";
    private static final String TAKEN = "kitchen.taken";
    private static final String XP_START = "kitchen.xpStart";

    private KitchenScenarios() {
    }

    static List<Scenario> all() {
        return List.of(smeltingNoXp(), furnaceEveryInput(), campfireEveryInput(), furnaceUnowned(), craftEveryResult(),
                craftShiftClick(), craftInventoryGrid(), craftCrafter(), rateCap(), craftCreative());
    }

    // --- Smelting -----------------------------------------------------------------------------------------------------

    /**
     * Every Smelting-table row in a furnace and a blast furnace, wherever vanilla smelts it, each claimed: one result
     * each, no skill moves (GitHub #19); each owned station burns its coal for its unowned twin's time x (Fuel
     * Efficiency rank + 1), the rank's ladder in {@code SmeltingManager} restated (C6b-M7).
     */
    static Scenario smeltingNoXp() {
        final List<Station> stations = new ArrayList<>();
        final List<Payment> payments = new ArrayList<>();
        final int[] rank = new int[1];
        return new Scenario("smelting.no_xp.every_input",
                "every owned station burns its coal longer than its unowned twin (Fuel Efficiency)", SWEEP_TIMEOUT_TICKS,
                List.of(
                Step.server("stations; Mining = Repair at Fuel Efficiency's top rank", ctx -> {
                    Kitchens.ready(ctx);
                    final SubSkillType fuel = SubSkillType.SMELTING_FUEL_EFFICIENCY;
                    final int level = Anvils.unlockLevel(fuel, fuel.getNumRanks());
                    ctx.setLevel(PrimarySkillType.MINING, level);
                    ctx.setLevel(PrimarySkillType.REPAIR, level);
                    require(ctx.skillLevel(PrimarySkillType.SMELTING) == level, "Mining and Repair at " + level
                            + " put Smelting at " + ctx.skillLevel(PrimarySkillType.SMELTING));
                    rank[0] = Anvils.rankAt(fuel, level);
                    require(rank[0] >= 1, "Fuel Efficiency is not unlocked at Smelting " + level);
                    final Iterator<BlockPos> places = Kitchens.ring(ctx).iterator();
                    final List<String> skipped = new ArrayList<>();
                    for (Row row : Kitchens.rows(Kitchens.SMELTING)) {
                        boolean any = false;
                        for (Kind kind : List.of(Kind.FURNACE, Kind.BLAST_FURNACE)) {
                            final ItemStack result = Kitchens.cooked(ctx, kind, row.item());
                            if (!result.isEmpty()) {
                                require(places.hasNext(), "more stations than places within reach");
                                stations.add(Kitchens.station(ctx, kind, places.next(), row, result, 0.0F, true));
                                any = true;
                            }
                        }
                        if (!any) {
                            skipped.add(row.key());
                        }
                    }
                    for (Kind kind : List.of(Kind.FURNACE, Kind.BLAST_FURNACE)) {
                        final Station first = stations.stream().filter(s -> s.kind == kind).findFirst().orElse(null);
                        require(first != null, "no Smelting row smelts in a " + kind.label);
                        require(places.hasNext(), "more stations than places within reach");
                        stations.add(Kitchens.station(ctx, kind, places.next(), first.row, first.result, 0.0F, false));
                    }
                    ctx.note("Smelting " + level + ", Fuel Efficiency rank " + rank[0] + "; " + stations.size()
                            + " stations (2 unowned twins); rows no furnace or blast furnace smelts: " + skipped);
                    ctx.remember(BEFORE, new Anvils.Snapshot(ctx.skillSnapshot()));
                }),
                Kitchens.claimAll("claim every owned station", ctx -> stations),
                Kitchens.run("every station smelts", () -> stations, null, 1, payments, RUN_TIMEOUT_TICKS),
                Step.server("nothing moved; Fuel Efficiency against the twins", ctx -> {
                    final List<String> failures = Kitchens.scorePayments(ctx, stations, payments);
                    final List<String> moved = ctx.movedSince(ctx.recall(BEFORE, Anvils.Snapshot.class).skills());
                    if (!moved.isEmpty()) {
                        failures.add("the smelts moved " + moved + " (GitHub #19: a smelt pays nothing)");
                    }
                    for (Kind kind : List.of(Kind.FURNACE, Kind.BLAST_FURNACE)) {
                        final Station twin = stations.stream().filter(s -> s.kind == kind && !s.owned).findFirst()
                                .orElseThrow();
                        require(twin.litTotal > 0, "the unowned " + kind.label + " never lit its coal");
                        final int expected = Math.min(Short.MAX_VALUE, twin.litTotal * (rank[0] + 1));
                        for (Station station : stations) {
                            if (station.kind == kind && station.owned && station.litTotal != expected) {
                                failures.add(station.name() + ": burned its coal " + station.litTotal + " ticks, the "
                                        + "unowned twin " + twin.litTotal + ", Fuel Efficiency rank " + rank[0]
                                        + " makes it " + expected);
                            }
                        }
                    }
                    check(failures.isEmpty(), failures.size() + " wrong of " + stations.size() + " stations: "
                            + String.join(" | ", failures));
                })));
    }

    // --- Cooking: the furnace, the smoker, the campfire ----------------------------------------------------------------

    /**
     * Every Cook-table row in a furnace and a smoker, wherever vanilla cooks it, each claimed and started 20 ticks
     * after the last: each finish pays its own row (the 0 rows nothing), one result each, nothing but Cooking moves.
     */
    static Scenario furnaceEveryInput() {
        final List<Station> furnaces = new ArrayList<>();
        final List<Station> smokers = new ArrayList<>();
        final List<Payment> payments = new ArrayList<>();
        return new Scenario("cooking.furnace.every_input", "every owned furnace and smoker cook pays its row",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("a furnace and a smoker for every Cook row", ctx -> {
                    Kitchens.ready(ctx);
                    final Iterator<BlockPos> places = Kitchens.ring(ctx).iterator();
                    final List<String> skipped = new ArrayList<>();
                    float total = 0.0F;
                    for (Row row : Kitchens.rows(Kitchens.COOK)) {
                        boolean any = false;
                        for (Kind kind : List.of(Kind.FURNACE, Kind.SMOKER)) {
                            final ItemStack result = Kitchens.cooked(ctx, kind, row.item());
                            if (!result.isEmpty()) {
                                require(places.hasNext(), "more stations than places within reach");
                                final float xp = Kitchens.cookingXp(row.xp());
                                (kind == Kind.FURNACE ? furnaces : smokers).add(
                                        Kitchens.station(ctx, kind, places.next(), row, result, xp, true));
                                total += xp;
                                any = true;
                            }
                        }
                        if (!any) {
                            skipped.add(row.key());
                        }
                    }
                    require(!furnaces.isEmpty() && !smokers.isEmpty(), "no Cook row cooks in a furnace and a smoker");
                    BlockSweeps.levelThatHolds(ctx, PrimarySkillType.COOKING, total + 1.0F);
                    ctx.note(furnaces.size() + " furnace and " + smokers.size() + " smoker cooks; Cook rows neither "
                            + "cooks: " + skipped);
                    ctx.remember(BEFORE, new Anvils.Snapshot(ctx.skillSnapshot()));
                }),
                Kitchens.claimAll("claim every furnace", ctx -> furnaces),
                Kitchens.claimAll("claim every smoker", ctx -> smokers),
                Kitchens.run("the furnaces cook, 20 ticks apart", () -> furnaces, PrimarySkillType.COOKING,
                        Kitchens.STAGGER_TICKS, payments, RUN_TIMEOUT_TICKS),
                Kitchens.run("the smokers cook, 20 ticks apart", () -> smokers, PrimarySkillType.COOKING,
                        Kitchens.STAGGER_TICKS, payments, RUN_TIMEOUT_TICKS),
                Step.server("each cook paid its row", ctx -> scored(ctx, concat(furnaces, smokers), payments))));
    }

    /** Server thread: the payments, the world effects and only Cooking moved; every wrong station named. */
    private static void scored(ScenarioContext ctx, List<Station> stations, List<Payment> payments) {
        final List<String> failures = Kitchens.scorePayments(ctx, stations, payments);
        final List<String> moved = ctx.movedSince(ctx.recall(BEFORE, Anvils.Snapshot.class).skills()).stream()
                .filter(line -> !line.startsWith(PrimarySkillType.COOKING + " ")).toList();
        if (!moved.isEmpty()) {
            failures.add("a cook moved " + moved);
        }
        check(failures.isEmpty(), failures.size() + " wrong of " + stations.size() + " cooks: "
                + String.join(" | ", failures));
    }

    private static List<Station> concat(List<Station> a, List<Station> b) {
        final List<Station> all = new ArrayList<>(a);
        all.addAll(b);
        return all;
    }

    /** The campfires a scenario cooks on, at the player's feet two blocks ahead, nothing above them. */
    private static BlockPos campfire(ScenarioContext ctx, int index) {
        return ctx.at(2, 0, -2 + 2 * index);
    }

    /**
     * Every Cook row with a campfire recipe, put on a lit campfire by a use-on with the food in hand (the claim and the
     * placement are one packet), 20 ticks apart: each finish pays its row and drops one cooked item.
     */
    static Scenario campfireEveryInput() {
        final List<Station> stations = new ArrayList<>();
        final List<Payment> payments = new ArrayList<>();
        return new Scenario("cooking.campfire.every_input", "every campfire cook pays its row", SWEEP_TIMEOUT_TICKS,
                List.of(
                Step.server("a campfire slot for every Cook row a campfire cooks", ctx -> {
                    Kitchens.ready(ctx);
                    final List<String> skipped = new ArrayList<>();
                    float total = 0.0F;
                    for (Row row : Kitchens.rows(Kitchens.COOK)) {
                        final ItemStack result = Kitchens.cooked(ctx, Kind.CAMPFIRE, row.item());
                        if (result.isEmpty()) {
                            skipped.add(row.key());
                            continue;
                        }
                        final int index = stations.size() / 4;
                        final BlockPos pos = campfire(ctx, index);
                        if (stations.size() % 4 == 0) {
                            ctx.place(pos, Blocks.CAMPFIRE.defaultBlockState());
                        }
                        final float xp = Kitchens.cookingXp(row.xp());
                        stations.add(new Station(Kind.CAMPFIRE, pos, row, result, xp, true));
                        total += xp;
                    }
                    require(!stations.isEmpty(), "no Cook row cooks on a campfire");
                    BlockSweeps.levelThatHolds(ctx, PrimarySkillType.COOKING, total + 1.0F);
                    ctx.note(stations.size() + " campfire cooks; Cook rows a campfire does not cook: " + skipped);
                    ctx.remember(BEFORE, new Anvils.Snapshot(ctx.skillSnapshot()));
                }),
                Step.each("put on the campfire", ctx -> stations, Station::name, station -> Step.sequence(
                        station.name(), List.of(
                        Step.server("hold " + station.row.key(), ctx -> ctx.holdInMainHand(
                                new ItemStack(station.row.item()))),
                        Actions.useItemOn("on the campfire", ctx -> station.pos, Direction.UP),
                        Step.server("the campfire took it", ctx -> {
                            require(!station.done(ctx), "the campfire at " + station.pos + " did not take "
                                    + station.row.key());
                            station.startedAt = ctx.level().getGameTime();
                        }),
                        Step.waitTicks(Kitchens.STAGGER_TICKS)))),
                Step.server("every placement done before the first cook can finish", ctx -> require(
                        stations.stream().noneMatch(s -> s.done(ctx)), "a campfire cook finished while the others were "
                        + "still being placed: its pay cannot be told apart")),
                Kitchens.run("the campfires cook", () -> stations, PrimarySkillType.COOKING, 0, payments,
                        RUN_TIMEOUT_TICKS),
                Step.server("each cook paid its row", ctx -> scored(ctx, stations, payments))));
    }

    /**
     * A furnace nobody clicked cooks a priced row and pays nobody (the owner map is the furnace path's whole
     * attribution); the player clicks it, and the same cook pays.
     */
    static Scenario furnaceUnowned() {
        final List<Station> unowned = new ArrayList<>();
        final List<Station> owned = new ArrayList<>();
        final List<Payment> first = new ArrayList<>();
        final List<Payment> second = new ArrayList<>();
        return new Scenario("cooking.furnace.unowned", "the same furnace, clicked, pays", TIMEOUT_TICKS, List.of(
                Step.server("a furnace nobody clicked, a priced row", ctx -> {
                    Kitchens.ready(ctx);
                    for (Row row : Kitchens.rows(Kitchens.COOK)) {
                        final ItemStack result = Kitchens.cooked(ctx, Kind.FURNACE, row.item());
                        if (row.xp() > 0 && !result.isEmpty()) {
                            final BlockPos pos = ctx.at(2, 0, 0);
                            unowned.add(Kitchens.station(ctx, Kind.FURNACE, pos, row, result, 0.0F, false));
                            owned.add(new Station(Kind.FURNACE, pos, row, result, Kitchens.cookingXp(row.xp()), true));
                            BlockSweeps.levelThatHolds(ctx, PrimarySkillType.COOKING,
                                    Kitchens.cookingXp(row.xp()) + 1.0F);
                            break;
                        }
                    }
                    require(!unowned.isEmpty(), "no priced Cook row cooks in a furnace");
                    ctx.remember(BEFORE, new Anvils.Snapshot(ctx.skillSnapshot()));
                }),
                Kitchens.run("the unowned furnace cooks", () -> unowned, PrimarySkillType.COOKING, 0, first,
                        RUN_TIMEOUT_TICKS),
                Step.server("it paid nobody", ctx -> scored(ctx, unowned, first)),
                Step.server("empty the output", ctx -> unowned.get(0).furnace(ctx).setItem(2, ItemStack.EMPTY)),
                Kitchens.claimAll("click the furnace", ctx -> owned),
                Kitchens.run("the clicked furnace cooks", () -> owned, PrimarySkillType.COOKING, 0, second,
                        RUN_TIMEOUT_TICKS),
                Step.server("it paid its clicker", ctx -> scored(ctx, owned, second))));
    }

    // --- Cooking: the crafting grid -------------------------------------------------------------------------------------

    /** Server thread: the first Craft row that pays, has a placeable recipe and passes {@code fits}. */
    private static Row paidRow(ScenarioContext ctx, Predicate<RecipeHolder<?>> fits, String what) {
        Row best = null;
        for (Row row : Kitchens.rows(Kitchens.CRAFT)) {
            if (row.xp() > 0 && Kitchens.craftingRecipes(ctx, row.item()).stream().anyMatch(fits)) {
                best = row;
                break;
            }
        }
        require(best != null, "no paid Craft row has " + what);
        return best;
    }

    private static RecipeHolder<?> recipe(ScenarioContext ctx, Row row, Predicate<RecipeHolder<?>> fits) {
        return Kitchens.craftingRecipes(ctx, row.item()).stream().filter(fits).findFirst().orElseThrow(
                () -> new Verdict.Inconclusive(row.key() + " lost its recipe"));
    }

    /**
     * Server thread: the paid, stackable Craft row whose recipe makes the most per craft (the batch and the cap need
     * many items fast: a cookie craft makes 8).
     */
    private static Row batchRow(ScenarioContext ctx) {
        Row best = null;
        int bestCount = 0;
        for (Row row : Kitchens.rows(Kitchens.CRAFT)) {
            for (RecipeHolder<?> holder : Kitchens.craftingRecipes(ctx, row.item())) {
                if (row.xp() > 0 && Kitchens.stackable(holder) && Kitchens.perCraft(holder) > bestCount) {
                    best = row;
                    bestCount = Kitchens.perCraft(holder);
                }
            }
        }
        require(best != null, "no paid Craft row has a recipe of stackable ingredients");
        return best;
    }

    /** One placement of {@code holder}'s recipe in {@code menu}, the XP and skills remembered before the take. */
    private static void stageCraft(ScenarioContext ctx, AbstractCraftingMenu menu, RecipeHolder<?> holder, int times,
            boolean max) {
        Kitchens.clearGrid(ctx, menu);
        ctx.remember(PER_CRAFT, Kitchens.perCraft(holder));
        Kitchens.place(ctx, menu, holder, times, max);
        ctx.remember(XP_BEFORE, ctx.xp(PrimarySkillType.COOKING));
        ctx.remember(BEFORE, new Anvils.Snapshot(ctx.skillSnapshot()));
    }

    /** One PICKUP took exactly one craft's worth and paid it ({@code pays}) or nothing; only Cooking moved. */
    private static void tookOneCraft(ScenarioContext ctx, Row row, boolean pays) {
        final int took = Kitchens.taken(ctx, row.item());
        check(took == ctx.recallInt(PER_CRAFT), row.key() + ": one take handed over " + took + ", the recipe makes "
                + ctx.recallInt(PER_CRAFT));
        Kitchens.craftPaid(ctx, row, took, ctx.recallFloat(XP_BEFORE), pays);
        Anvils.onlyMoved(ctx, ctx.recall(BEFORE, Anvils.Snapshot.class).skills(), PrimarySkillType.COOKING, row.key());
    }

    /**
     * Every Craft row, at a crafting table, one take each: the row's price x the recipe's count (the 0 rows, the
     * dried-kelp and honey round trips among them, nothing), the result on the cursor.
     */
    static Scenario craftEveryResult() {
        return new Scenario("cooking.craft.every_result", "every paid Craft row's take pays its row", SWEEP_TIMEOUT_TICKS,
                List.of(
                Step.server("ready; Cooking holds every row's take", ctx -> {
                    Kitchens.ready(ctx);
                    float total = 0.0F;
                    for (Row row : Kitchens.rows(Kitchens.CRAFT)) {
                        final List<RecipeHolder<?>> recipes = Kitchens.craftingRecipes(ctx, row.item());
                        if (!recipes.isEmpty()) {
                            total += Kitchens.cookingXp((double) row.xp() * Kitchens.perCraft(recipes.get(0)));
                        }
                    }
                    BlockSweeps.levelThatHolds(ctx, PrimarySkillType.COOKING, total + 1.0F);
                }),
                Kitchens.openTable(),
                Step.each("Craft row", ctx -> Kitchens.rows(Kitchens.CRAFT), Row::key, row -> Step.sequence(
                        row.key(), List.of(
                        Step.server("place " + row.key(), ctx -> {
                            final List<RecipeHolder<?>> recipes = Kitchens.craftingRecipes(ctx, row.item());
                            Verdict.testableOnlyIf(!recipes.isEmpty(), "no crafting recipe makes it on this version");
                            stageCraft(ctx, Kitchens.openMenu(ctx), recipes.get(0), 1, false);
                        }),
                        Kitchens.take("take " + row.key(), row::item, ContainerInput.PICKUP),
                        Step.server("paid " + row.key(), ctx -> tookOneCraft(ctx, row, true)))))));
    }

    /** One shift-click of a full grid: the row's price x the recipe's count x every craft the click made. */
    static Scenario craftShiftClick() {
        final Row[] row = new Row[1];
        return new Scenario("cooking.craft.shift_click", "the batch pays for every item it made", TIMEOUT_TICKS,
                List.of(
                Step.server("the batch row", ctx -> {
                    Kitchens.ready(ctx);
                    row[0] = batchRow(ctx);
                    BlockSweeps.levelThatHolds(ctx, PrimarySkillType.COOKING,
                            Kitchens.cookingXp((double) row[0].xp() * 64 * 64) + 1.0F);
                }),
                Kitchens.openTable(),
                Step.server("a full grid", ctx -> stageCraft(ctx, Kitchens.openMenu(ctx),
                        recipe(ctx, row[0], Kitchens::stackable), 64, true)),
                Kitchens.take("shift-click the result", () -> row[0].item(), ContainerInput.QUICK_MOVE),
                Step.server("the batch paid for every item", ctx -> {
                    final int took = Kitchens.taken(ctx, row[0].item());
                    final int perCraft = ctx.recallInt(PER_CRAFT);
                    require(took > perCraft && took % perCraft == 0, row[0].key() + ": a shift-click handed over "
                            + took + ", not a batch of " + perCraft + "-item crafts");
                    Kitchens.craftPaid(ctx, row[0], took, ctx.recallFloat(XP_BEFORE), true);
                    ctx.note(row[0].key() + ": " + took / perCraft + " crafts, " + took + " items");
                })));
    }

    /** A paid shapeless recipe of up to 4 ingredients in the player's own 2x2 grid, no table: the take pays. */
    static Scenario craftInventoryGrid() {
        final Row[] row = new Row[1];
        final Predicate<RecipeHolder<?>> fits = holder -> Kitchens.shapelessUpTo(holder, 4);
        return new Scenario("cooking.craft.inventory_grid", "the 2x2 take pays its row", TIMEOUT_TICKS, List.of(
                Step.server("the recipe in the player's own grid", ctx -> {
                    Kitchens.ready(ctx);
                    row[0] = paidRow(ctx, fits, "a shapeless recipe of 4 ingredients or fewer");
                    final RecipeHolder<?> holder = recipe(ctx, row[0], fits);
                    BlockSweeps.levelThatHolds(ctx, PrimarySkillType.COOKING,
                            Kitchens.cookingXp((double) row[0].xp() * Kitchens.perCraft(holder)) + 1.0F);
                    require(ctx.player().containerMenu == ctx.player().inventoryMenu, "a container is open");
                    stageCraft(ctx, ctx.player().inventoryMenu, holder, 1, false);
                }),
                Step.untilClient("the client shows its own inventory", ctx -> ctx.minecraft().player != null
                        && ctx.minecraft().player.containerMenu == ctx.minecraft().player.inventoryMenu, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Kitchens.take("take from the 2x2 grid", () -> row[0].item(), ContainerInput.PICKUP),
                Step.server("paid", ctx -> tookOneCraft(ctx, row[0], true))));
    }

    /** Where the Crafter stands: beside the crafting table, its redstone block on top. */
    private static BlockPos crafter(ScenarioContext ctx) {
        return ctx.at(2, 0, 2);
    }

    /**
     * A Crafter fed a paid shapeless recipe and pulsed by a redstone block crafts it and pays nothing (C6b-M2: it never
     * touches the result slot mcMMO pays at); the same recipe taken by hand at a table pays.
     */
    static Scenario craftCrafter() {
        final Row[] row = new Row[1];
        final Predicate<RecipeHolder<?>> fits = holder -> Kitchens.shapelessUpTo(holder, 9);
        return new Scenario("cooking.craft.crafter", "the same recipe taken by hand pays", TIMEOUT_TICKS, List.of(
                Step.server("a Crafter fed the recipe, then a redstone block", ctx -> {
                    Kitchens.ready(ctx);
                    row[0] = paidRow(ctx, fits, "a shapeless recipe");
                    final RecipeHolder<?> holder = recipe(ctx, row[0], fits);
                    ctx.remember(PER_CRAFT, Kitchens.perCraft(holder));
                    BlockSweeps.levelThatHolds(ctx, PrimarySkillType.COOKING,
                            Kitchens.cookingXp((double) row[0].xp() * Kitchens.perCraft(holder)) + 1.0F);
                    ctx.place(crafter(ctx), Blocks.CRAFTER.defaultBlockState());
                    require(ctx.level().getBlockEntity(crafter(ctx)) instanceof CrafterBlockEntity,
                            "the Crafter has no block entity");
                    final CrafterBlockEntity crafter = (CrafterBlockEntity) ctx.level().getBlockEntity(crafter(ctx));
                    final List<Item> items = Kitchens.ingredients(holder);
                    for (int slot = 0; slot < items.size(); slot++) {
                        crafter.setItem(slot, new ItemStack(items.get(slot)));
                    }
                    ctx.remember(XP_BEFORE, ctx.xp(PrimarySkillType.COOKING));
                    ctx.remember(BEFORE, new Anvils.Snapshot(ctx.skillSnapshot()));
                    ctx.place(crafter(ctx).above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                }),
                Step.untilServer("the Crafter crafted", ctx -> ctx.countItems(row[0].item(), crafter(ctx), 3.0D)
                        >= ctx.recallInt(PER_CRAFT), 100, Verdict.Kind.INCONCLUSIVE),
                Step.server("the Crafter paid nobody", ctx -> {
                    check(ctx.xp(PrimarySkillType.COOKING) == ctx.recallFloat(XP_BEFORE), row[0].key() + ": a "
                            + "Crafter's craft paid " + (ctx.xp(PrimarySkillType.COOKING) - ctx.recallFloat(XP_BEFORE))
                            + " Cooking XP");
                    Anvils.onlyMoved(ctx, ctx.recall(BEFORE, Anvils.Snapshot.class).skills(), null,
                            "the Crafter's craft");
                    // 🔴 The Crafter throws its result, and it can roll into the player's pickup reach and be picked
                    // up DURING the hand half (measured, forge-26.1.1: the table's take then counted 2). Gone first.
                    ctx.clearAround(crafter(ctx), 6.0D);
                    ctx.player().getInventory().clearContent();
                }),
                Kitchens.openTable(),
                Step.server("the same recipe at the table", ctx -> stageCraft(ctx, Kitchens.openMenu(ctx),
                        recipe(ctx, row[0], fits), 1, false)),
                Kitchens.take("take it by hand", () -> row[0].item(), ContainerInput.PICKUP),
                Step.server("the take paid", ctx -> tookOneCraft(ctx, row[0], true))));
    }

    /**
     * Shift-clicked batches past {@code Max_Cooks_Per_Hour}: exactly the cap's items are paid (the straddling batch in
     * part), a take after it pays nothing; with the window's stored start moved an hour back, the next take pays.
     */
    static Scenario rateCap() {
        final Row[] row = new Row[1];
        final int[] cap = new int[1];
        return new Scenario("cooking.rate_cap", "after the hour the same take pays again", SWEEP_TIMEOUT_TICKS,
                List.of(
                Step.server("the batch row; a fresh window", ctx -> {
                    Kitchens.ready(ctx);
                    row[0] = batchRow(ctx);
                    cap[0] = McMMOMod.getExperienceConfig().getCookingMaxCooksPerHour();
                    require(cap[0] > 0, "Max_Cooks_Per_Hour is 0 in experience.yml: the cap is off");
                    BlockSweeps.levelThatHolds(ctx, PrimarySkillType.COOKING,
                            Kitchens.cookingXp((double) row[0].xp() * (cap[0] + 64 * 64)) + 1.0F);
                    ctx.remember(TAKEN, 0);
                    ctx.remember(XP_START, ctx.xp(PrimarySkillType.COOKING));
                }),
                Kitchens.openTable(),
                Step.repeat("batches until past the cap", 64, () -> Step.sequence("a batch", List.of(
                        Step.server("a full grid", ctx -> stageCraft(ctx, Kitchens.openMenu(ctx),
                                recipe(ctx, row[0], Kitchens::stackable), 64, true)),
                        Kitchens.take("shift-click the result", () -> row[0].item(), ContainerInput.QUICK_MOVE),
                        Step.server("count the batch", ctx -> ctx.remember(TAKEN,
                                ctx.recallInt(TAKEN) + Kitchens.taken(ctx, row[0].item()))))),
                        ctx -> ctx.recallInt(TAKEN) > cap[0], "the batches never passed the cap"),
                Step.server("exactly the cap was paid", ctx -> {
                    final float gained = ctx.xp(PrimarySkillType.COOKING) - ctx.recallFloat(XP_START);
                    final float expected = Kitchens.cookingXp((double) row[0].xp() * cap[0]);
                    check(Kitchens.paidExactly(gained, expected), row[0].key() + ": " + ctx.recallInt(TAKEN)
                            + " items crafted paid " + gained + " Cooking XP; the cap of " + cap[0] + " items pays "
                            + expected);
                    ctx.note(ctx.recallInt(TAKEN) + " " + row[0].key() + " crafted, " + cap[0] + " paid");
                }),
                Step.server("one more take", ctx -> stageCraft(ctx, Kitchens.openMenu(ctx),
                        recipe(ctx, row[0], Kitchens::stackable), 1, false)),
                Kitchens.take("take past the cap", () -> row[0].item(), ContainerInput.PICKUP),
                Step.server("it paid nothing", ctx -> tookOneCraft(ctx, row[0], false)),
                Step.server("the window's start an hour back; one more take", ctx -> {
                    final long window = ctx.mmo().getCookingManager().getCookRateWindowTicks();
                    ((CookingManagerProbeAccessor) ctx.mmo().getCookingManager())
                            .mcmmoScenario$setCookWindowStartTick(ctx.level().getGameTime() - window);
                    stageCraft(ctx, Kitchens.openMenu(ctx), recipe(ctx, row[0], Kitchens::stackable), 1, false);
                }),
                Kitchens.take("take after the hour", () -> row[0].item(), ContainerInput.PICKUP),
                Step.server("it paid again", ctx -> tookOneCraft(ctx, row[0], true))));
    }

    /** A creative take pays nothing (§87.A M3); the same take in survival pays. */
    static Scenario craftCreative() {
        final Row[] row = new Row[1];
        final Predicate<RecipeHolder<?>> any = holder -> true;
        return new Scenario("cooking.xp.creative", "the same take in survival pays", TIMEOUT_TICKS, List.of(
                Step.server("a paid row; creative", ctx -> {
                    Kitchens.ready(ctx);
                    row[0] = paidRow(ctx, any, "a crafting recipe");
                    BlockSweeps.levelThatHolds(ctx, PrimarySkillType.COOKING, Kitchens.cookingXp((double) row[0].xp()
                            * Kitchens.perCraft(recipe(ctx, row[0], any))) + 1.0F);
                    ctx.player().setGameMode(GameType.CREATIVE);
                }),
                Step.untilClient("the client plays in CREATIVE", c -> c.minecraft().gameMode != null
                        && c.minecraft().gameMode.getPlayerMode() == GameType.CREATIVE, 100, Verdict.Kind.INCONCLUSIVE),
                Kitchens.openTable(),
                Step.server("place it", ctx -> stageCraft(ctx, Kitchens.openMenu(ctx), recipe(ctx, row[0], any), 1,
                        false)),
                Kitchens.take("take in creative", () -> row[0].item(), ContainerInput.PICKUP),
                Step.server("creative paid nothing", ctx -> tookOneCraft(ctx, row[0], false)),
                Step.server("back to survival", ctx -> ctx.player().setGameMode(GameType.SURVIVAL)),
                Step.untilClient("the client plays in SURVIVAL", ScenarioContext::clientInSurvival, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Step.server("place it again", ctx -> stageCraft(ctx, Kitchens.openMenu(ctx), recipe(ctx, row[0], any),
                        1, false)),
                Kitchens.take("take in survival", () -> row[0].item(), ContainerInput.PICKUP),
                Step.server("survival paid", ctx -> tookOneCraft(ctx, row[0], true))));
    }
}
