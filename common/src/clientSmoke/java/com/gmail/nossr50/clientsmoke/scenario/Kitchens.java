package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.mixin.ConfigLoaderProbeAccessor;
import com.gmail.nossr50.clientsmoke.scenario.mixin.CookingManagerProbeAccessor;
import com.gmail.nossr50.clientsmoke.scenario.mixin.FurnaceProbeAccessor;
import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * The kitchen half of Smelting and Cooking (TODO.md §87.C6b): the price tables as loaded, the stations (furnace,
 * blast furnace, smoker, campfire) a sweep runs at once, and the crafting grid's take. Every price is read from the
 * loaded experience.yml and every recipe from vanilla's own recipe manager, never asked of mcMMO's managers, so a
 * scenario holding mcMMO to them is not mcMMO grading itself.
 *
 * <p>A furnace or campfire pays its <b>owner</b>, the last player whose use-on reached the {@code useBlock} forward,
 * so every owned station is claimed by a real use-on before it starts. A station nobody clicked is an unowned twin.
 */
final class Kitchens {

    /** Server ticks between two stations' starts, so no two finishes share a poll (C6b-M6, call 1). */
    static final int STAGGER_TICKS = 20;
    static final String COOK = "Experience_Values.Cooking.Cook";
    static final String CRAFT = "Experience_Values.Cooking.Craft";
    static final String SMELTING = "Experience_Values.Smelting";
    /** The inventory slot vanilla's furnaces put a finished smelt in. */
    private static final int OUTPUT_SLOT = 2;
    /** A crafting menu's result slot, in a crafting table's menu and in the player's own 2x2 grid alike. */
    static final int RESULT_SLOT = 0;
    private static final int TAKE_TIMEOUT_TICKS = 100;

    private Kitchens() {
    }

    // --- the price tables --------------------------------------------------------------------------------------------

    /** One row of an experience.yml price table: its key as written, the item it names, the price as loaded. */
    record Row(String key, Item item, int xp) {
    }

    /**
     * Server thread: every row of {@code section} as loaded, the explicit 0 rows included (they are the anti-exploit
     * rows). A row naming no item on this version is a FAIL: its price can never be paid.
     */
    static List<Row> rows(String section) {
        final YamlConfiguration config =
                ((ConfigLoaderProbeAccessor) McMMOMod.getExperienceConfig()).mcmmoScenario$config();
        final YamlConfiguration table = config.getConfigurationSection(section);
        require(table != null, "experience.yml has no " + section);
        final List<Row> rows = new ArrayList<>();
        for (String key : table.getKeys(false)) {
            if (!table.isConfigurationSection(key)) {
                rows.add(new Row(key, Anvils.item(key.toLowerCase(Locale.ROOT), section + "." + key),
                        table.getInt(key)));
            }
        }
        require(!rows.isEmpty(), section + " has no rows");
        return rows;
    }

    /** {@code raw} Cooking XP after Cooking's own and the global multipliers. */
    static float cookingXp(double raw) {
        return BlockSweeps.scaledXp(PrimarySkillType.COOKING, raw);
    }

    /** True when {@code gained} is {@code expected}, within float rounding of a large raw XP. */
    static boolean paidExactly(float gained, float expected) {
        return Math.abs(gained - expected) <= Math.max(0.01F, Math.abs(expected) * 1e-5F);
    }

    /** Server thread: Cooking's cap window closed, so the next paid cook opens a fresh one (call 4). */
    static void freshCookWindow(ScenarioContext ctx) {
        ((CookingManagerProbeAccessor) ctx.mmo().getCookingManager()).mcmmoScenario$setCookWindowOpen(false);
    }

    /** Server thread: the scenario's common start: unthrottled XP, rolls OFF, a fresh cap window, no open menu. */
    static void ready(ScenarioContext ctx) {
        BlockSweeps.requireUnthrottledXp();
        Rolls.set(Rolls.Mode.OFF);
        freshCookWindow(ctx);
        ctx.player().getInventory().clearContent();
    }

    // --- the stations ------------------------------------------------------------------------------------------------

    /** A cooking block and the vanilla recipe type it runs. */
    enum Kind {
        FURNACE("furnace", Blocks.FURNACE, RecipeType.SMELTING),
        BLAST_FURNACE("blast furnace", Blocks.BLAST_FURNACE, RecipeType.BLASTING),
        SMOKER("smoker", Blocks.SMOKER, RecipeType.SMOKING),
        CAMPFIRE("campfire", Blocks.CAMPFIRE, RecipeType.CAMPFIRE_COOKING);

        final String label;
        final Block block;
        final RecipeType<? extends AbstractCookingRecipe> type;

        Kind(String label, Block block, RecipeType<? extends AbstractCookingRecipe> type) {
            this.label = label;
            this.block = block;
            this.type = type;
        }
    }

    /** Server thread: what one {@code input} cooks into on {@code kind}, by vanilla's own lookup; EMPTY for none. */
    static ItemStack cooked(ScenarioContext ctx, Kind kind, Item input) {
        return cooked(ctx, kind.type, input);
    }

    private static <T extends AbstractCookingRecipe> ItemStack cooked(ScenarioContext ctx, RecipeType<T> type,
            Item input) {
        final SingleRecipeInput in = new SingleRecipeInput(new ItemStack(input));
        return ctx.server().getRecipeManager().getRecipeFor(type, in, ctx.level())
                .map(holder -> holder.value().assemble(in)).orElse(ItemStack.EMPTY);
    }

    /**
     * Server thread: positions within survival reach of the player at the arena's origin, nearest ring first: the
     * rings 2 to 4 blocks out, at the feet and one up (144 places, the corners 4.95 blocks from the eye; vanilla's
     * use-on reach is 5.5).
     */
    static List<BlockPos> ring(ScenarioContext ctx) {
        final List<BlockPos> ring = new ArrayList<>();
        for (int r = 2; r <= 4; r++) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) == r) {
                            ring.add(ctx.at(dx, dy, dz));
                        }
                    }
                }
            }
        }
        return ring;
    }

    /** One cooking block with one input: what it must make, what it must pay, and what it did. */
    static final class Station {
        final Kind kind;
        final BlockPos pos;
        final Row row;
        final ItemStack result;
        final float expectedXp;
        final boolean owned;
        long startedAt = -1;
        boolean finished;
        int litTotal;
        /** Items put in the input slot at the start (§87.E2a: Understanding the Art smelts several). */
        int inputCount = 1;
        /** What the output slot holds before the start (§87.E2a: Second Smelt's room check). */
        ItemStack preload = ItemStack.EMPTY;
        /**
         * The output count a scenario expects (§87.E2a: rolls ON make two), or -1 for vanilla's own: exactly one result
         * in a furnace, at least one near a campfire.
         */
        int expectedCount = -1;
        /** A campfire's cooked item counted at the poll that saw the cook finish, and where every copy was then. */
        int droppedAtFinish = -1;
        String whereAtFinish = "";

        Station(Kind kind, BlockPos pos, Row row, ItemStack result, float expectedXp, boolean owned) {
            this.kind = kind;
            this.pos = pos;
            this.row = row;
            this.result = result;
            this.expectedXp = expectedXp;
            this.owned = owned;
        }

        String name() {
            return row.key() + " (" + kind.label + (owned ? "" : ", unowned") + ")";
        }

        /** Server thread: input and one coal in a furnace-kind block. A campfire starts at its use-on instead. */
        void start(ScenarioContext ctx, long now) {
            final AbstractFurnaceBlockEntity furnace = furnace(ctx);
            furnace.setItem(0, new ItemStack(row.item(), inputCount));
            furnace.setItem(1, new ItemStack(Items.COAL));
            if (!preload.isEmpty()) {
                furnace.setItem(OUTPUT_SLOT, preload.copy());
            }
            startedAt = now;
        }

        /**
         * Server thread: the cook is done (the output slot filled, or the campfire let go of the input). A campfire
         * throws its result on the floor, so the drop is counted here, at the poll that saw the cook finish.
         * 🔴 Not at scoring (measured, §87.C6b): vanilla drops the item at a random point of the campfire's own block,
         * often inside its 7/16-high collision box, and pushes it out; one cooked chicken spawned at (0.49, 0.41,
         * 0.65) from the campfire was lying at (0.54, 0.00, 3.17) 20 s later, outside any small count box. Counted at
         * scoring, 4 of 12 grid cells reported a drop "missing" that had only rolled away.
         */
        boolean done(ScenarioContext ctx) {
            if (kind == Kind.CAMPFIRE) {
                final boolean done = ctx.level().getBlockEntity(pos) instanceof CampfireBlockEntity campfire
                        && campfire.getItems().stream().noneMatch(stack -> stack.is(row.item()));
                if (done) {
                    droppedAtFinish = ctx.countItems(result.getItem(), pos, 2.5D);
                    whereAtFinish = where(ctx);
                }
                return done;
            }
            final AbstractFurnaceBlockEntity furnace = furnace(ctx);
            // Every input smelted: the output holds what was preloaded plus one result per input (a bonus can only
            // reach this sooner, and the scenarios that add one smelt a single input).
            if (furnace.getItem(OUTPUT_SLOT).getCount() < preload.getCount() + inputCount * result.getCount()) {
                return false;
            }
            litTotal = ((FurnaceProbeAccessor) furnace).mcmmoScenario$litTotalTime();
            return true;
        }

        /** Server thread: every dropped copy of the result within 16 blocks, by position, and the inventory's count. */
        String where(ScenarioContext ctx) {
            final List<String> copies = new ArrayList<>();
            for (ItemEntity entity : ctx.level().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(16.0D),
                    entity -> entity.getItem().is(result.getItem()))) {
                copies.add(entity.getItem().getCount() + String.format(Locale.ROOT, " at %.2f %.2f %.2f",
                        entity.getX() - pos.getX(), entity.getY() - pos.getY(), entity.getZ() - pos.getZ()));
            }
            return "on the ground relative to the campfire " + copies + ", in the inventory "
                    + Anvils.countInInventory(ctx, result.getItem());
        }

        AbstractFurnaceBlockEntity furnace(ScenarioContext ctx) {
            final AbstractFurnaceBlockEntity furnace =
                    ctx.level().getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity f ? f : null;
            require(furnace != null, "no " + kind.label + " at " + pos);
            return furnace;
        }

        /** Server thread: the world effect, a FAIL message or null: exactly one result in the output (rolls OFF). */
        @Nullable String madeWrong(ScenarioContext ctx) {
            if (kind == Kind.CAMPFIRE) {
                final boolean right = expectedCount >= 0 ? droppedAtFinish == expectedCount
                        : droppedAtFinish >= result.getCount();
                return right ? null : name() + ": " + droppedAtFinish + " " + result.getItem() + " near the campfire "
                        + "as the cook finished, " + (expectedCount >= 0 ? "the scenario expects " + expectedCount
                        : "vanilla's recipe makes " + result.getCount()) + " (then: " + whereAtFinish + "; now: "
                        + where(ctx) + ")";
            }
            final ItemStack out = furnace(ctx).getItem(OUTPUT_SLOT);
            final int expected = expectedCount >= 0 ? expectedCount : result.getCount();
            return out.is(result.getItem()) && out.getCount() == expected ? null
                    : name() + ": the output holds " + out + ", " + (expectedCount >= 0 ? "the scenario expects "
                    + expected : "vanilla's recipe makes " + result);
        }
    }

    /** Server thread: {@code kind}'s block placed at {@code pos} and a station for {@code row} on it. */
    static Station station(ScenarioContext ctx, Kind kind, BlockPos pos, Row row, ItemStack result, float expectedXp,
            boolean owned) {
        ctx.place(pos, kind.block.defaultBlockState());
        return new Station(kind, pos, row, result, expectedXp, owned);
    }

    /** XP that moved between two polls, and the stations that finished in between (call 1). */
    record Payment(List<Station> stations, float gained) {
    }

    /** A real use-on, with an empty hand, on every owned station: each becomes its clicker's. */
    static Step claimAll(String what, Function<ScenarioContext, List<Station>> stations) {
        return Step.each(what, ctx -> stations.apply(ctx).stream().filter(s -> s.owned).toList(), Station::name,
                station -> Actions.useItemOn("claim " + station.name(), ctx -> station.pos, Direction.UP));
    }

    /**
     * Server loop (call 1): starts the next unstarted station every {@code stagger} server ticks, and on every poll
     * books the XP {@code skill} gained since the last poll against the stations that finished in between (null
     * {@code skill}: nothing is watched). Ends when every station is done; a station that never finishes is
     * INCONCLUSIVE, with the stragglers named.
     */
    static Step run(String what, Supplier<List<Station>> stations, @Nullable PrimarySkillType skill, int stagger,
            List<Payment> payments, int timeoutTicks) {
        final long[] lastStart = {Long.MIN_VALUE / 2};
        final float[] lastXp = {Float.NaN};
        return Step.untilServer(what, ctx -> {
            final List<Station> all = stations.get();
            final long now = ctx.level().getGameTime();
            final float xp = skill == null ? 0.0F : ctx.xp(skill);
            if (Float.isNaN(lastXp[0])) {
                lastXp[0] = xp;
            }
            final List<Station> finished = new ArrayList<>();
            for (Station station : all) {
                if (station.startedAt >= 0 && !station.finished && station.done(ctx)) {
                    station.finished = true;
                    finished.add(station);
                }
            }
            if (!finished.isEmpty() || xp != lastXp[0]) {
                payments.add(new Payment(List.copyOf(finished), xp - lastXp[0]));
                lastXp[0] = xp;
            }
            if (now - lastStart[0] >= stagger) {
                for (Station station : all) {
                    if (station.startedAt < 0) {
                        station.start(ctx, now);
                        lastStart[0] = now;
                        break;
                    }
                }
            }
            return all.stream().allMatch(s -> s.finished);
        }, timeoutTicks, Verdict.Kind.INCONCLUSIVE, () -> "not finished: " + stations.get().stream()
                .filter(s -> !s.finished).map(Station::name).toList());
    }

    /**
     * Server thread: every payment matched to the stations it paid for (call 1), and every station's world effect.
     * Each failure is collected, so the verdict names every wrong station, not the first.
     */
    static List<String> scorePayments(ScenarioContext ctx, List<Station> stations, List<Payment> payments) {
        final List<String> failures = new ArrayList<>();
        for (Payment payment : payments) {
            final List<String> names = payment.stations().stream().map(Station::name).toList();
            final float expected = (float) payment.stations().stream().mapToDouble(s -> s.expectedXp).sum();
            if (payment.stations().isEmpty()) {
                failures.add("XP moved by " + payment.gained() + " with no station finishing");
            } else if (!paidExactly(payment.gained(), expected)) {
                failures.add(names + " paid " + payment.gained() + ", the config says " + expected);
            }
            if (payment.stations().size() > 1) {
                ctx.note("finished inside one poll, paid as a group: " + names);
            }
        }
        for (Station station : stations) {
            final String wrong = station.madeWrong(ctx);
            if (wrong != null) {
                failures.add(wrong);
            }
        }
        return failures;
    }

    // --- the crafting grid -------------------------------------------------------------------------------------------

    /** What a recipe shows as its result: vanilla's own display data, the one public reading of a crafting result. */
    static @Nullable ItemStackTemplate displayedResult(Recipe<?> recipe) {
        for (RecipeDisplay display : recipe.display()) {
            if (display.result() instanceof SlotDisplay.ItemStackSlotDisplay shown) {
                return shown.stack();
            }
        }
        return null;
    }

    /** Server thread: the placeable crafting recipes that make {@code result}, by id (call 3: never a written id). */
    static List<RecipeHolder<?>> craftingRecipes(ScenarioContext ctx, Item result) {
        final List<RecipeHolder<?>> found = new ArrayList<>();
        for (RecipeHolder<?> holder : ctx.server().getRecipeManager().getRecipes()) {
            if (holder.value() instanceof CraftingRecipe recipe && !recipe.placementInfo().isImpossibleToPlace()) {
                final ItemStackTemplate shown = displayedResult(recipe);
                if (shown != null && shown.item().value() == result) {
                    found.add(holder);
                }
            }
        }
        found.sort(Comparator.comparing(holder -> holder.id().toString()));
        return found;
    }

    /** How many of its result one craft of {@code holder} makes. */
    static int perCraft(RecipeHolder<?> holder) {
        final ItemStackTemplate shown = displayedResult(holder.value());
        require(shown != null, holder.id() + " shows no result");
        return shown.count();
    }

    /**
     * One item per ingredient slot of {@code holder}: the first item, in registry order, each ingredient accepts.
     * Asked as {@code acceptsItem}, as {@code SmeltingListener} asks it, since {@code Ingredient#items} is deprecated.
     */
    static List<Item> ingredients(RecipeHolder<?> holder) {
        final List<Item> items = new ArrayList<>();
        for (Ingredient ingredient : holder.value().placementInfo().ingredients()) {
            items.add(BuiltInRegistries.ITEM.stream()
                    .filter(item -> ingredient.acceptsItem(BuiltInRegistries.ITEM.wrapAsHolder(item))).findFirst()
                    .orElseThrow(() -> new Verdict.Inconclusive(holder.id() + " has an ingredient that accepts no "
                            + "item")));
        }
        return items;
    }

    /** Every ingredient can stack to 64, so vanilla's max placement fills the grid to 64 crafts. */
    static boolean stackable(RecipeHolder<?> holder) {
        return ingredients(holder).stream().allMatch(item -> new ItemStack(item).getMaxStackSize() == 64);
    }

    static boolean shapelessUpTo(RecipeHolder<?> holder, int slots) {
        return holder.value() instanceof ShapelessRecipe && ingredients(holder).size() <= slots;
    }

    /**
     * Server thread: {@code times} sets of the ingredients in the inventory, then vanilla's recipe-book placement into
     * {@code menu}'s grid (call 3; {@code max} is the recipe book's shift-click). The result slot must then show the
     * recipe's result, or nothing about mcMMO can be measured.
     */
    static void place(ScenarioContext ctx, AbstractCraftingMenu menu, RecipeHolder<?> holder, int times,
            boolean max) {
        for (Item item : ingredients(holder)) {
            require(ctx.player().getInventory().add(new ItemStack(item, times)), "no room for " + times + " " + item);
        }
        menu.handlePlacement(max, ctx.player().isCreative(), holder, ctx.level(), ctx.player().getInventory());
        final ItemStackTemplate shown = displayedResult(holder.value());
        require(shown != null && menu.getResultSlot().getItem().is(shown.item().value()),
                "vanilla's recipe book did not place " + holder.id() + " (result slot " + menu.getResultSlot().getItem()
                        + ")");
    }

    /** Server thread: the menu's grid, cursor and the inventory empty, so the next take is counted from zero. */
    static void clearGrid(ScenarioContext ctx, AbstractCraftingMenu menu) {
        menu.setCarried(ItemStack.EMPTY);
        menu.getInputGridSlots().forEach(slot -> slot.set(ItemStack.EMPTY));
        ctx.player().getInventory().clearContent();
    }

    /** Server thread: {@code item} on the cursor plus in the inventory: what a take handed over. */
    static int taken(ScenarioContext ctx, Item item) {
        final ItemStack carried = ctx.player().containerMenu.getCarried();
        return (carried.is(item) ? carried.getCount() : 0) + Anvils.countInInventory(ctx, item);
    }

    /**
     * The player's take of the result slot, as a real container click from the client ({@code PICKUP} or the
     * shift-click {@code QUICK_MOVE}) on whatever menu the client shows. Waits for the client to show the result first
     * (as a player sees it), and for the server to hand the result over: a take that never arrived is INCONCLUSIVE.
     * The item is read when the steps run, never when they are built: a scenario picks its row in an earlier step.
     */
    static Step take(String what, Supplier<Item> result, ContainerInput input) {
        return Step.sequence(what, List.of(
                Step.untilClient("the client shows the result", ctx -> {
                    final LocalPlayer player = ctx.minecraft().player;
                    return player != null && player.containerMenu.getCarried().isEmpty()
                            && player.containerMenu.getSlot(RESULT_SLOT).getItem().is(result.get());
                }, TAKE_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE),
                Step.client("take the result (" + input + ")", ctx -> {
                    final LocalPlayer player = ctx.minecraft().player;
                    final AbstractContainerMenu menu = player.containerMenu;
                    ctx.minecraft().gameMode.handleContainerInput(menu.containerId, RESULT_SLOT, 0, input, player);
                }),
                Step.untilServer("the server handed the result over", ctx -> taken(ctx, result.get()) > 0,
                        TAKE_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE)));
    }

    /** The crafting table a scenario uses: two blocks ahead of the player. */
    static BlockPos table(ScenarioContext ctx) {
        return ctx.at(2, 0, 0);
    }

    /** A crafting table placed and opened by a real use-on; the server and the client both show its menu. */
    static Step openTable() {
        return Step.sequence("the crafting table", List.of(
                Step.server("place the crafting table", ctx -> {
                    ctx.place(table(ctx), Blocks.CRAFTING_TABLE.defaultBlockState());
                    ctx.player().getInventory().clearContent();
                }),
                Actions.useItemOn("open the crafting table", Kitchens::table, Direction.UP),
                Step.untilServer("the server opened the crafting menu",
                        ctx -> ctx.player().containerMenu instanceof CraftingMenu,
                        TAKE_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE),
                Step.untilClient("the client shows the crafting menu", ctx -> ctx.minecraft().player != null
                        && ctx.minecraft().player.containerMenu instanceof CraftingMenu,
                        TAKE_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE)));
    }

    /** Server thread: the crafting menu the server has open for the player. */
    static AbstractCraftingMenu openMenu(ScenarioContext ctx) {
        require(ctx.player().containerMenu instanceof AbstractCraftingMenu,
                "the player has no crafting menu open (" + ctx.player().containerMenu + ")");
        return (AbstractCraftingMenu) ctx.player().containerMenu;
    }

    /** Server thread: Cooking XP gained since {@code before} must be {@code items} x {@code row}'s price. */
    static void craftPaid(ScenarioContext ctx, Row row, int items, float before, boolean pays) {
        final float gained = ctx.xp(PrimarySkillType.COOKING) - before;
        final float expected = pays ? cookingXp((double) row.xp() * items) : 0.0F;
        check(paidExactly(gained, expected), row.key() + ": a take of " + items + " paid " + gained
                + " Cooking XP, it must pay " + expected);
    }
}
