package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.Kitchens.Kind;
import com.gmail.nossr50.clientsmoke.scenario.Kitchens.Row;
import com.gmail.nossr50.clientsmoke.scenario.Kitchens.Station;
import com.gmail.nossr50.clientsmoke.scenario.mixin.ConfigLoaderProbeAccessor;
import com.gmail.nossr50.config.ConfigLoader;
import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * The furnace, campfire and plate sub-skills of Smelting and Cooking (TODO.md §87.E2a): Second Smelt, Understanding the
 * Art, Kitchen Efficiency, Master Chef and Power Cook. Every chance is restated from the loaded advanced.yml, every
 * ladder from the loaded skillranks.yml, every table from the loaded config.yml and every result from vanilla's own
 * recipe lookup; none is asked of mcMMO's managers.
 *
 * <p>Under the unhooked control the furnace owner map stays empty (Second Smelt, Kitchen Efficiency, Master Chef), and
 * {@code ControlSmeltingProbeMixin} / {@code ControlFoodProbeMixin} cut the two common-mixin seams (Understanding the Art
 * on the take, Power Cook on the bite), so every scenario has a half that must FAIL there.
 */
final class KitchenBonusScenarios {

    private static final int SWEEP_TIMEOUT_TICKS = 20 * 60 * 6;
    private static final int TIMEOUT_TICKS = 20 * 60 * 3;
    /** Every station started and cooked, with room for the slowest (a campfire's 600 ticks). */
    private static final int RUN_TIMEOUT_TICKS = 20 * 60 * 3;
    private static final int MENU_TIMEOUT_TICKS = 100;
    /** Orbs at the player's feet are collected one every two ticks; a few dozen XP is gone well inside this. */
    private static final int ORB_TIMEOUT_TICKS = 200;
    /** Polls in a row with no orb left near the player before the XP is read. */
    private static final int ORB_QUIET_POLLS = 5;
    private static final double ORB_RADIUS = 8.0D;
    /** The longest vanilla eat is 32 ticks (40 for a few odd foods); a bite that has not landed by this is no bite. */
    private static final int EAT_TIMEOUT_TICKS = 100;
    /**
     * A Power Cook effect is read in the server poll that first sees the food gone: one poll per client tick, so at most
     * a couple of server ticks after the bite. This is the most the remaining duration may be below the full one.
     */
    private static final int EFFECT_READ_SLACK_TICKS = 5;
    /** Smelts per furnace in the Understanding the Art rounds: the orb XP is this x the recipe's XP x the multiplier. */
    private static final int UTA_SMELTS = 2;
    private static final String SECOND_SMELT_TABLE = "Bonus_Drops.Smelting";
    private static final String MASTER_CHEF_TABLE = "Bonus_Drops.Cooking";
    private static final String POWER_COOK_TABLE = "Skills.Cooking.Power_Cook_Effects";
    private static final String KE_LADDER = "Skills.Cooking.KitchenEfficiency.Multiplier_Per_Rank.Rank_";
    private static final String PC_LADDER = "Skills.Cooking.PowerCook.Seconds_Per_Rank.Rank_";

    private KitchenBonusScenarios() {
    }

    static List<Scenario> all() {
        return List.of(secondSmeltEveryResult(), secondSmeltRate(), understandingTheArt(), kitchenEfficiency(),
                masterChefEveryResult(), masterChefRate(), powerCook());
    }

    // --- the loaded files, read here ----------------------------------------------------------------------------------

    private static YamlConfiguration file(ConfigLoader loader) {
        return ((ConfigLoaderProbeAccessor) loader).mcmmoScenario$config();
    }

    /** Server thread: the items a {@code Bonus_Drops.<skill>} table switches on, as loaded. */
    private static List<Item> listed(String table) {
        final YamlConfiguration section = file(McMMOMod.getGeneralConfig()).getConfigurationSection(table);
        require(section != null, "config.yml has no " + table);
        final List<Item> items = new ArrayList<>();
        for (String key : section.getKeys(false)) {
            if (section.getBoolean(key)) {
                items.add(Anvils.item(key.toLowerCase(Locale.ROOT), table + "." + key));
            }
        }
        require(!items.isEmpty(), table + " switches nothing on");
        return items;
    }

    /** advanced.yml's integer at {@code path}, as loaded; a missing key cannot be restated. */
    private static int advancedInt(String path) {
        final YamlConfiguration advanced = file(McMMOMod.getAdvancedConfig());
        require(advanced.contains(path), "advanced.yml has no " + path);
        return advanced.getInt(path);
    }

    /** Kitchen Efficiency's burn-time factor at {@code rank}: advanced.yml's ladder, x1 before rank 1. */
    private static int kitchenMultiplier(int rank) {
        return rank <= 0 ? 1 : advancedInt(KE_LADDER + rank);
    }

    /** Power Cook's effect length at {@code rank}, in ticks: advanced.yml's seconds x 20, nothing before rank 1. */
    private static int powerCookTicks(int rank) {
        return rank <= 0 ? 0 : advancedInt(PC_LADDER + rank) * 20;
    }

    private static int lastRank(SubSkillType subSkill) {
        return Anvils.unlockLevel(subSkill, subSkill.getNumRanks());
    }

    /** Server thread: Mining and Repair both at {@code level}, so their child Smelting is exactly that level. */
    private static void smeltingLevel(ScenarioContext ctx, int level) {
        ctx.setLevel(PrimarySkillType.MINING, level);
        ctx.setLevel(PrimarySkillType.REPAIR, level);
        require(ctx.skillLevel(PrimarySkillType.SMELTING) == level, "Mining and Repair at " + level
                + " put Smelting at " + ctx.skillLevel(PrimarySkillType.SMELTING));
    }

    /**
     * Server thread: an item a furnace smelts into {@code result}, by vanilla's own recipes (sorted by id, the first
     * registry item each one's input accepts, confirmed by vanilla's lookup); null when no furnace recipe makes it.
     */
    private static @Nullable Item smeltsInto(ScenarioContext ctx, Item result) {
        final List<RecipeHolder<?>> holders = new ArrayList<>(ctx.server().getRecipeManager().getRecipes());
        holders.sort(Comparator.comparing(holder -> holder.id().toString()));
        for (RecipeHolder<?> holder : holders) {
            if (!(holder.value() instanceof SmeltingRecipe recipe)) {
                continue;
            }
            for (Item item : BuiltInRegistries.ITEM) {
                if (recipe.input().acceptsItem(BuiltInRegistries.ITEM.wrapAsHolder(item))) {
                    if (Kitchens.cooked(ctx, Kind.FURNACE, item).is(result)) {
                        return item;
                    }
                    break;
                }
            }
        }
        return null;
    }

    /** Server thread: the XP vanilla's furnace recipe for {@code input} hands out per item, read from the recipe. */
    private static float furnaceRecipeXp(ScenarioContext ctx, Item input) {
        final Optional<RecipeHolder<SmeltingRecipe>> holder = ctx.server().getRecipeManager().getRecipeFor(
                RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(input)), ctx.level());
        require(holder.isPresent(), "no furnace recipe smelts " + BlockSweeps.name(input));
        final AbstractCookingRecipe recipe = holder.get().value();
        return recipe.experience();
    }

    private static BlockPos next(Iterator<BlockPos> places) {
        require(places.hasNext(), "more stations than places within reach");
        return places.next();
    }

    private static Row row(Item item) {
        return new Row(BlockSweeps.name(item), item, 0);
    }

    /** Server thread: every station's output as the scenario expects it, every wrong one named. */
    private static void scoreOutputs(String what, ScenarioContext ctx, List<Station> stations) {
        final List<String> wrong = new ArrayList<>();
        for (Station station : stations) {
            final String message = station.madeWrong(ctx);
            if (message != null) {
                wrong.add(message);
            }
        }
        check(wrong.isEmpty(), what + ": " + wrong.size() + " wrong of " + stations.size() + ": "
                + String.join(" | ", wrong));
    }

    // --- Second Smelt ---------------------------------------------------------------------------------------------------

    /**
     * Rolls ON at Second Smelt's MaxBonusLevel: every {@code Bonus_Drops.Smelting} result, smelted in a furnace the
     * player clicked, comes out twice; its unowned twin's once (the owner map is the whole attribution); an unlisted
     * result once; a result whose output already held 63 tops out at 64, and one that held 62 reaches 64 (the room
     * check reads the output after vanilla's own merge, E2-M1).
     */
    static Scenario secondSmeltEveryResult() {
        final List<Station> stations = new ArrayList<>();
        final int[] rolling = new int[1];
        final int[] draws = new int[1];
        return new Scenario("smelting.second_smelt.every_result",
                "every unowned twin smelts one, an unlisted result one, and a full output never overflows",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("a furnace and an unowned twin per listed result, an unlisted one, two near-full outputs",
                        ctx -> {
                    Kitchens.ready(ctx);
                    final int level = McMMOMod.getAdvancedConfig().getMaxBonusLevel(SubSkillType.SMELTING_SECOND_SMELT);
                    smeltingLevel(ctx, level);
                    require(BlockSweeps.configuredChance(SubSkillType.SMELTING_SECOND_SMELT, level) > 0.0D,
                            "Second Smelt's configured chance at Smelting " + level + " is 0");
                    final Iterator<BlockPos> places = Kitchens.ring(ctx).iterator();
                    final List<Item> listed = listed(SECOND_SMELT_TABLE);
                    final List<String> neverSmelted = new ArrayList<>();
                    Station firstListed = null;
                    for (Item result : listed) {
                        final Item input = smeltsInto(ctx, result);
                        if (input == null) {
                            neverSmelted.add(BlockSweeps.name(result));
                            continue;
                        }
                        final ItemStack made = Kitchens.cooked(ctx, Kind.FURNACE, input);
                        final Station owned = Kitchens.station(ctx, Kind.FURNACE, next(places), row(input), made, 0.0F,
                                true);
                        owned.expectedCount = made.getCount() + 1;
                        final Station twin = Kitchens.station(ctx, Kind.FURNACE, next(places), row(input), made, 0.0F,
                                false);
                        twin.expectedCount = made.getCount();
                        stations.add(owned);
                        stations.add(twin);
                        rolling[0]++;
                        if (firstListed == null) {
                            firstListed = owned;
                        }
                    }
                    check(neverSmelted.isEmpty(), SECOND_SMELT_TABLE + " lists results no furnace recipe makes: "
                            + neverSmelted);
                    require(firstListed != null, "no listed result smelts in a furnace");
                    final ItemStack glass = Kitchens.cooked(ctx, Kind.FURNACE, Items.SAND);
                    require(glass.is(Items.GLASS) && !listed.contains(Items.GLASS), "sand must smelt into unlisted "
                            + "glass (it makes " + glass + ")");
                    final Station unlisted = Kitchens.station(ctx, Kind.FURNACE, next(places), row(Items.SAND), glass,
                            0.0F, true);
                    unlisted.expectedCount = glass.getCount();
                    stations.add(unlisted);
                    for (int before : new int[] {62, 63}) {
                        final ItemStack made = firstListed.result;
                        final int max = made.getMaxStackSize();
                        require(max == 64, BlockSweeps.name(made.getItem()) + " stacks to " + max + ", not 64");
                        final Station near = Kitchens.station(ctx, Kind.FURNACE, next(places), firstListed.row, made,
                                0.0F, true);
                        near.preload = made.copyWithCount(before);
                        near.expectedCount = max;
                        stations.add(near);
                        if (before + made.getCount() < max) {
                            rolling[0]++;
                        }
                    }
                    ctx.note("Smelting " + level + ", rolls ON; " + stations.size() + " furnaces, " + rolling[0]
                            + " of them owned with room for a bonus");
                }),
                Kitchens.claimAll("claim every owned furnace", ctx -> stations),
                Step.server("rolls ON", ctx -> {
                    draws[0] = Rolls.forcedDraws();
                    Rolls.set(Rolls.Mode.ON);
                }),
                Kitchens.run("every furnace smelts once", () -> stations, null, 1, new ArrayList<>(),
                        RUN_TIMEOUT_TICKS),
                Step.server("two of every owned listed result, one elsewhere, never past 64", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    final int rolled = Rolls.forcedDraws() - draws[0];
                    check(rolled >= rolling[0], "mcMMO rolled " + rolled + " times for " + rolling[0] + " owned "
                            + "listed smelts with room, so it did not process them all");
                    scoreOutputs("Second Smelt with rolls ON", ctx, stations);
                })));
    }

    /** One forced draw at one level, what it must give, and why. */
    private record RatePoint(int level, double draw, boolean on, int count, String why) {
        String name() {
            return "level " + level + (on ? ", rolls ON" : ", draw " + draw);
        }
    }

    /**
     * Second Smelt's chance, pinned: halfway to MaxBonusLevel a draw just below advanced.yml's chance gives two, one
     * just above gives one; at Smelting 0 the chance is 0 and rolls ON (which never fires a zero chance) give one.
     */
    static Scenario secondSmeltRate() {
        final List<RatePoint> points = new ArrayList<>();
        return new Scenario("smelting.second_smelt.rate", "a draw just above the configured chance smelts one",
                TIMEOUT_TICKS, List.of(
                Step.server("the boundaries advanced.yml implies", ctx -> {
                    Kitchens.ready(ctx);
                    final int level = McMMOMod.getAdvancedConfig().getMaxBonusLevel(SubSkillType.SMELTING_SECOND_SMELT)
                            / 2;
                    final double chance = BlockSweeps.configuredChance(SubSkillType.SMELTING_SECOND_SMELT, level);
                    require(chance > Rolls.BOUNDARY && chance + Rolls.BOUNDARY <= 1.0D, "Second Smelt's chance at "
                            + level + " is " + chance + ", with no room for a draw on both sides");
                    points.add(new RatePoint(level, chance - Rolls.BOUNDARY, false, 2, "just below the chance " + chance));
                    points.add(new RatePoint(level, chance + Rolls.BOUNDARY, false, 1, "just above the chance " + chance));
                    points.add(new RatePoint(0, Double.NaN, true, 1, "a zero chance at Smelting 0"));
                }),
                Step.each("Second Smelt chance boundaries", ctx -> points, RatePoint::name,
                        point -> ratePoint(point, Kind.FURNACE, Items.IRON_ORE, SECOND_SMELT_TABLE,
                                ctx -> smeltingLevel(ctx, point.level()), points.indexOf(point)))));
    }

    /**
     * One owned station at one forced draw: claimed, the level set, the draw forced, one cook; the output must hold
     * {@code point.count()} of the result and mcMMO must have rolled.
     */
    private static Step ratePoint(RatePoint point, Kind kind, Item input, String table,
            java.util.function.Consumer<ScenarioContext> level, int index) {
        final List<Station> station = new ArrayList<>();
        final int[] draws = new int[1];
        return Step.sequence(point.name(), List.of(
                Step.server("an owned " + kind.label, ctx -> {
                    Rolls.set(Rolls.Mode.OFF);
                    final ItemStack made = Kitchens.cooked(ctx, kind, input);
                    require(!made.isEmpty(), "a " + kind.label + " does not cook " + BlockSweeps.name(input));
                    require(listed(table).contains(made.getItem()), BlockSweeps.name(made.getItem()) + " is not in "
                            + table);
                    final Station s = Kitchens.station(ctx, kind, ctx.at(2, 0, -2 + index), row(input), made, 0.0F,
                            true);
                    s.expectedCount = point.count();
                    station.add(s);
                }),
                Kitchens.claimAll("claim it", ctx -> station),
                Step.server("the level, the draw", ctx -> {
                    level.accept(ctx);
                    draws[0] = Rolls.forcedDraws();
                    if (point.on()) {
                        Rolls.set(Rolls.Mode.ON);
                    } else {
                        Rolls.force(point.draw());
                    }
                }),
                Kitchens.run("it cooks once", () -> station, null, 1, new ArrayList<>(), RUN_TIMEOUT_TICKS),
                Step.server("score it", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    check(Rolls.forcedDraws() > draws[0], point.why() + ": mcMMO never rolled, so it never processed "
                            + "the cook");
                    scoreOutputs(point.why(), ctx, station);
                })));
    }

    // --- Understanding the Art ------------------------------------------------------------------------------------------

    /** One take: the Smelting level the taker has, the input that was smelted, and the multiplier the ladder gives. */
    private record Take(int level, Item input, int multiplier, String why) {
        String name() {
            return BlockSweeps.name(input) + " taken at Smelting " + level;
        }
    }

    /**
     * Furnaces nobody clicked smelt gold ore (and one cactus); the player then opens each and shift-clicks the output at
     * a set Smelting level. The orb XP must be vanilla's (the recipe's XP x the count) x max(1, rank): the extractor's
     * rank, not the owner's (E2-M2), only for an ore's product, rank 1 being x1 (legacy's own arithmetic).
     */
    static Scenario understandingTheArt() {
        final List<Station> stations = new ArrayList<>();
        final List<Take> takes = new ArrayList<>();
        return new Scenario("smelting.understanding_the_art",
                "rank 1 and a non-ore product get vanilla's orb XP", SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("unowned furnaces of gold ore and cactus, the levels the ladder implies", ctx -> {
                    Kitchens.ready(ctx);
                    final SubSkillType art = SubSkillType.SMELTING_UNDERSTANDING_THE_ART;
                    final int rank2 = Anvils.unlockLevel(art, 2);
                    final int top = lastRank(art);
                    require(Anvils.rankAt(art, rank2 - 1) >= 1, "Understanding the Art has no rank-1 level below "
                            + "rank 2 (" + rank2 + ")");
                    for (int level : new int[] {rank2 - 1, rank2, top}) {
                        takes.add(new Take(level, Items.GOLD_ORE, Math.max(1, Anvils.rankAt(art, level)),
                                "gold ore, rank " + Anvils.rankAt(art, level)));
                    }
                    takes.add(new Take(top, Items.CACTUS, 1, "cactus, not an ore's product"));
                    // By id: 26.3 folds the dyes into Items.DYE (a ColorCollection) where 26.1 has Items.GREEN_DYE.
                    require(Kitchens.cooked(ctx, Kind.FURNACE, Items.CACTUS).is(Anvils.item("green_dye",
                            "cactus's furnace result")), "cactus does not smelt into green dye");
                    for (Take take : takes) {
                        final float xp = furnaceRecipeXp(ctx, take.input());
                        final float total = xp * UTA_SMELTS;
                        require(total == Math.round(total) && total >= 1.0F, take.name() + ": the recipe's " + xp
                                + " XP x " + UTA_SMELTS + " is not whole, so vanilla's orb rounds by chance");
                        final Station station = Kitchens.station(ctx, Kind.FURNACE, ctx.at(2, 0, -2 + stations.size()),
                                row(take.input()), Kitchens.cooked(ctx, Kind.FURNACE, take.input()), 0.0F, false);
                        station.inputCount = UTA_SMELTS;
                        station.expectedCount = UTA_SMELTS * station.result.getCount();
                        stations.add(station);
                    }
                }),
                Kitchens.run("every furnace smelts " + UTA_SMELTS, () -> stations, null, 1, new ArrayList<>(),
                        RUN_TIMEOUT_TICKS),
                Step.server("each smelted what vanilla makes", ctx -> scoreOutputs("the smelts", ctx, stations)),
                Step.each("take each output", ctx -> takes, Take::name,
                        take -> takeOutput(take, stations.get(takes.indexOf(take))))));
    }

    /** Open {@code station}'s furnace, shift-click its output at {@code take}'s level, and weigh the orbs. */
    private static Step takeOutput(Take take, Station station) {
        final int[] before = new int[1];
        final int[] quiet = new int[1];
        final float[] expected = new float[1];
        return Step.sequence(take.name(), List.of(
                Step.server("the taker's level", ctx -> {
                    smeltingLevel(ctx, take.level());
                    expected[0] = furnaceRecipeXp(ctx, take.input()) * UTA_SMELTS * take.multiplier();
                    if (ctx.player().containerMenu != ctx.player().inventoryMenu) {
                        ctx.player().closeContainer();
                    }
                    ctx.player().getInventory().clearContent();
                    clearOrbs(ctx);
                }),
                Actions.useItemOn("open the furnace", ctx -> station.pos, Direction.UP),
                Step.untilServer("the server opened its menu",
                        ctx -> ctx.player().containerMenu instanceof AbstractFurnaceMenu, MENU_TIMEOUT_TICKS,
                        Verdict.Kind.INCONCLUSIVE),
                Step.untilClient("the client shows the output", ctx -> ctx.minecraft().player != null
                        && ctx.minecraft().player.containerMenu instanceof AbstractFurnaceMenu menu
                        && menu.getSlot(AbstractFurnaceMenu.RESULT_SLOT).getItem().is(station.result.getItem()),
                        MENU_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE),
                Step.server("the XP before", ctx -> before[0] = ctx.player().totalExperience),
                Step.client("shift-click the output", ctx -> ctx.minecraft().gameMode.handleContainerInput(
                        ctx.minecraft().player.containerMenu.containerId, AbstractFurnaceMenu.RESULT_SLOT, 0,
                        ContainerInput.QUICK_MOVE, ctx.minecraft().player)),
                Step.untilServer("the server handed the output over",
                        ctx -> station.furnace(ctx).getItem(AbstractFurnaceMenu.RESULT_SLOT).isEmpty(),
                        MENU_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE),
                Step.untilServer("every orb collected", ctx -> {
                    quiet[0] = orbsNear(ctx).isEmpty() ? quiet[0] + 1 : 0;
                    return quiet[0] >= ORB_QUIET_POLLS;
                }, ORB_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE, () -> "orbs left: " + orbValues(take, station)),
                Step.server("score it", ctx -> {
                    final int gained = ctx.player().totalExperience - before[0];
                    ctx.player().closeContainer();
                    ctx.note(take.name() + ": " + gained + " XP (x" + take.multiplier() + ")");
                    check(gained == Math.round(expected[0]), take.why() + ": the take paid " + gained + " XP, vanilla's "
                            + furnaceRecipeXp(ctx, take.input()) + " x " + UTA_SMELTS + " x " + take.multiplier()
                            + " is " + expected[0]);
                })));
    }

    private static List<ExperienceOrb> orbsNear(ScenarioContext ctx) {
        return ctx.level().getEntitiesOfClass(ExperienceOrb.class, new AABB(ctx.player().blockPosition())
                .inflate(ORB_RADIUS));
    }

    private static String orbValues(Take take, Station station) {
        return take.name() + " at " + station.pos;
    }

    private static void clearOrbs(ScenarioContext ctx) {
        orbsNear(ctx).forEach(ExperienceOrb::discard);
    }

    // --- Kitchen Efficiency ---------------------------------------------------------------------------------------------

    /**
     * An owned furnace and smoker of one priced Cook input at Cooking one below rank 1 and at each rank's unlock burn
     * their coal for the unowned twin's time x advanced.yml's multiplier; at the top rank an owned furnace of sand
     * (priced nowhere) and of chorus fruit (priced 0) burns at its own twin's time (E2-M3).
     */
    static Scenario kitchenEfficiency() {
        final SubSkillType ke = SubSkillType.COOKING_KITCHEN_EFFICIENCY;
        final List<Station> twins = new ArrayList<>();
        final Map<Integer, List<Station>> rounds = new TreeMap<>();
        final Row[] food = new Row[1];
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("a priced food; unowned twins of it, of sand and of chorus fruit", ctx -> {
            Kitchens.ready(ctx);
            for (Row row : Kitchens.rows(Kitchens.COOK)) {
                if (row.xp() > 0 && !Kitchens.cooked(ctx, Kind.FURNACE, row.item()).isEmpty()
                        && !Kitchens.cooked(ctx, Kind.SMOKER, row.item()).isEmpty()) {
                    food[0] = row;
                    break;
                }
            }
            require(food[0] != null, "no priced Cook row cooks in both a furnace and a smoker");
            final Row chorus = Kitchens.rows(Kitchens.COOK).stream().filter(row -> row.item() == Items.CHORUS_FRUIT)
                    .findFirst().orElse(null);
            require(chorus != null && chorus.xp() == 0, "experience.yml must price Chorus_Fruit at an explicit 0 "
                    + "under Cook (it is " + chorus + ")");
            require(Kitchens.rows(Kitchens.COOK).stream().noneMatch(row -> row.item() == Items.SAND)
                    && Kitchens.rows(Kitchens.SMELTING).stream().noneMatch(row -> row.item() == Items.SAND),
                    "sand is priced, so it is no control");
            final Iterator<BlockPos> places = Kitchens.ring(ctx).iterator();
            for (Kind kind : List.of(Kind.FURNACE, Kind.SMOKER)) {
                twins.add(Kitchens.station(ctx, kind, next(places), food[0],
                        Kitchens.cooked(ctx, kind, food[0].item()), 0.0F, false));
            }
            for (Item item : List.of(Items.SAND, Items.CHORUS_FRUIT)) {
                twins.add(Kitchens.station(ctx, Kind.FURNACE, next(places), row(item),
                        Kitchens.cooked(ctx, Kind.FURNACE, item), 0.0F, false));
            }
            final List<Integer> levels = new ArrayList<>();
            levels.add(Anvils.unlockLevel(ke, 1) - 1);
            for (int rank = 1; rank <= ke.getNumRanks(); rank++) {
                levels.add(Anvils.unlockLevel(ke, rank));
            }
            final int top = levels.get(levels.size() - 1);
            for (int level : levels) {
                final List<Station> owned = new ArrayList<>();
                for (Kind kind : List.of(Kind.FURNACE, Kind.SMOKER)) {
                    owned.add(Kitchens.station(ctx, kind, next(places), food[0],
                            Kitchens.cooked(ctx, kind, food[0].item()), 0.0F, true));
                }
                if (level == top) {
                    for (Item item : List.of(Items.SAND, Items.CHORUS_FRUIT)) {
                        owned.add(Kitchens.station(ctx, Kind.FURNACE, next(places), row(item),
                                Kitchens.cooked(ctx, Kind.FURNACE, item), 0.0F, true));
                    }
                }
                rounds.put(level, owned);
            }
            ctx.note(food[0].key() + "; Cooking " + rounds.keySet() + "; Kitchen Efficiency ranks "
                    + rounds.keySet().stream().map(level -> String.valueOf(Anvils.rankAt(ke, level)))
                            .collect(Collectors.joining(", ")));
        }));
        steps.add(Kitchens.run("the twins burn", () -> twins, null, 1, new ArrayList<>(), RUN_TIMEOUT_TICKS));
        steps.add(Step.server("the twins lit", ctx -> twins.forEach(twin -> require(twin.litTotal > 0,
                twin.name() + " never lit its coal"))));
        steps.add(Step.each("each level", ctx -> new ArrayList<>(rounds.keySet()), level -> "Cooking " + level,
                level -> Step.sequence("Cooking " + level, List.of(
                        Kitchens.claimAll("claim this level's stations", ctx -> rounds.get(level)),
                        Step.server("Cooking " + level, ctx -> ctx.setLevel(PrimarySkillType.COOKING, level)),
                        Kitchens.run("they burn", () -> rounds.get(level), null, 1, new ArrayList<>(),
                                RUN_TIMEOUT_TICKS),
                        Step.server("each burned its twin's time x the rank's multiplier", ctx -> {
                            final int multiplier = kitchenMultiplier(Anvils.rankAt(ke, level));
                            final List<String> wrong = new ArrayList<>();
                            for (Station station : rounds.get(level)) {
                                final Station twin = twins.stream().filter(t -> t.kind == station.kind
                                        && t.row.item() == station.row.item()).findFirst().orElseThrow();
                                final int expected = station.row.item() == food[0].item()
                                        ? Math.min(Short.MAX_VALUE, twin.litTotal * multiplier) : twin.litTotal;
                                if (station.litTotal != expected) {
                                    wrong.add(station.name() + " burned " + station.litTotal + ", its twin "
                                            + twin.litTotal + ", so " + expected);
                                }
                            }
                            ctx.note("Cooking " + level + ": " + rounds.get(level).stream().map(s -> s.name() + " "
                                    + s.litTotal).collect(Collectors.joining(", ")) + "; twins " + twins.stream()
                                    .map(t -> t.name() + " " + t.litTotal).collect(Collectors.joining(", ")));
                            check(wrong.isEmpty(), "Kitchen Efficiency at Cooking " + level + " (x" + multiplier
                                    + " for food): " + String.join(" | ", wrong));
                        })))));
        return new Scenario("cooking.kitchen_efficiency",
                "below rank 1, and for sand and chorus fruit, an owned station burns as long as its twin",
                SWEEP_TIMEOUT_TICKS, steps);
    }

    // --- Master Chef ----------------------------------------------------------------------------------------------------

    /** Campfires for a Master Chef round, next to the player and clear of the furnace ring (2 to 4 out). */
    private static BlockPos campfire(ScenarioContext ctx, int index) {
        return switch (index) {
            case 0 -> ctx.at(1, 0, -1);
            case 1 -> ctx.at(1, 0, 1);
            case 2 -> ctx.at(-1, 0, 1);
            default -> ctx.at(-1, 0, -1);
        };
    }

    /**
     * Rolls ON. Every Cook row whose result is in {@code Bonus_Drops.Cooking}, in a furnace, a smoker and on a
     * campfire, each claimed: at Cooking one below Master Chef's rank 1 one result each, at rank 1 two (ruling 17).
     */
    static Scenario masterChefEveryResult() {
        final SubSkillType chef = SubSkillType.COOKING_MASTER_CHEF;
        final List<Step> steps = new ArrayList<>();
        final List<Iterator<BlockPos>> places = new ArrayList<>();
        steps.add(Step.server("the furnace ring", ctx -> {
            Kitchens.ready(ctx);
            places.add(Kitchens.ring(ctx).iterator());
            require(Anvils.unlockLevel(chef, 1) >= 1, "Master Chef unlocks at 0: no level is below it");
        }));
        for (boolean unlocked : new boolean[] {false, true}) {
            final List<Station> stoves = new ArrayList<>();
            final List<Station> fires = new ArrayList<>();
            final int[] level = new int[1];
            final String label = unlocked ? "at rank 1" : "one below rank 1";
            steps.add(Step.server(label + ": a furnace, a smoker and a campfire slot per listed result", ctx -> {
                level[0] = Anvils.unlockLevel(chef, 1) - (unlocked ? 0 : 1);
                final List<Item> listed = listed(MASTER_CHEF_TABLE);
                final List<Item> covered = new ArrayList<>();
                for (Row row : Kitchens.rows(Kitchens.COOK)) {
                    for (Kind kind : List.of(Kind.FURNACE, Kind.SMOKER, Kind.CAMPFIRE)) {
                        final ItemStack made = Kitchens.cooked(ctx, kind, row.item());
                        if (made.isEmpty() || !listed.contains(made.getItem())) {
                            continue;
                        }
                        covered.add(made.getItem());
                        final Station station;
                        if (kind == Kind.CAMPFIRE) {
                            require(fires.size() / 4 < 4, "more campfire cooks than campfires");
                            final BlockPos pos = campfire(ctx, fires.size() / 4);
                            if (fires.size() % 4 == 0) {
                                ctx.place(pos, Blocks.CAMPFIRE.defaultBlockState());
                            }
                            station = new Station(kind, pos, row, made, 0.0F, true);
                            fires.add(station);
                        } else {
                            station = Kitchens.station(ctx, kind, next(places.get(0)), row, made, 0.0F, true);
                            stoves.add(station);
                        }
                        station.expectedCount = made.getCount() + (unlocked ? 1 : 0);
                    }
                }
                final List<String> missing = listed.stream().filter(item -> !covered.contains(item))
                        .map(BlockSweeps::name).toList();
                check(missing.isEmpty(), MASTER_CHEF_TABLE + " lists results no Cook row makes: " + missing);
                ctx.note(label + " (Cooking " + level[0] + "): " + stoves.size() + " furnace and smoker cooks, "
                        + fires.size() + " campfire cooks");
            }));
            steps.add(Kitchens.claimAll(label + ": claim every furnace and smoker", ctx -> stoves));
            steps.add(Step.server(label + ": the level, rolls ON", ctx -> {
                ctx.setLevel(PrimarySkillType.COOKING, level[0]);
                Rolls.set(Rolls.Mode.ON);
            }));
            steps.add(Kitchens.run(label + ": the furnaces and smokers cook", () -> stoves, null, 1, new ArrayList<>(),
                    RUN_TIMEOUT_TICKS));
            steps.add(Step.server(label + ": score the furnaces and smokers", ctx -> {
                require(ctx.skillLevel(PrimarySkillType.COOKING) == level[0], "the cooks levelled Cooking to "
                        + ctx.skillLevel(PrimarySkillType.COOKING) + " mid-round, so a bonus cannot be told apart");
                scoreOutputs("Master Chef " + label, ctx, stoves);
            }));
            steps.add(Step.server(label + ": the level again, nothing on the ground", ctx -> {
                ctx.setLevel(PrimarySkillType.COOKING, level[0]);
                ctx.clearAround(ctx.origin(), 6.0D);
                ctx.player().getInventory().clearContent();
            }));
            steps.add(Step.each(label + ": put on the campfires", ctx -> fires, Station::name,
                    station -> Step.sequence(station.name(), List.of(
                            Step.server("hold " + station.row.key(), ctx -> ctx.holdInMainHand(
                                    new ItemStack(station.row.item()))),
                            Actions.useItemOn("on the campfire", ctx -> station.pos, Direction.UP),
                            Step.server("the campfire took it", ctx -> {
                                require(!station.done(ctx), "the campfire at " + station.pos + " did not take "
                                        + station.row.key());
                                station.startedAt = ctx.level().getGameTime();
                            })))));
            steps.add(Kitchens.run(label + ": the campfires cook", () -> fires, null, 0, new ArrayList<>(),
                    RUN_TIMEOUT_TICKS));
            steps.add(Step.server(label + ": score the campfires", ctx -> {
                Rolls.set(Rolls.Mode.NATURAL);
                require(ctx.skillLevel(PrimarySkillType.COOKING) == level[0], "the cooks levelled Cooking to "
                        + ctx.skillLevel(PrimarySkillType.COOKING) + " mid-round, so a bonus cannot be told apart");
                scoreOutputs("Master Chef " + label + " on campfires", ctx, fires);
                ctx.clearAround(ctx.origin(), 6.0D);
                ctx.player().getInventory().clearContent();
            }));
        }
        return new Scenario("cooking.master_chef.every_result",
                "one level below Master Chef's rank 1, rolls ON give no second helping", SWEEP_TIMEOUT_TICKS, steps);
    }

    /** Master Chef's chance, pinned halfway to MaxBonusLevel: just below it a smoker cooks two, just above one. */
    static Scenario masterChefRate() {
        final List<RatePoint> points = new ArrayList<>();
        return new Scenario("cooking.master_chef.rate", "a draw just above the configured chance cooks one",
                TIMEOUT_TICKS, List.of(
                Step.server("the boundaries advanced.yml implies", ctx -> {
                    Kitchens.ready(ctx);
                    final SubSkillType chef = SubSkillType.COOKING_MASTER_CHEF;
                    final int level = McMMOMod.getAdvancedConfig().getMaxBonusLevel(chef) / 2;
                    require(level >= Anvils.unlockLevel(chef, 1), "halfway to MaxBonusLevel (" + level + ") is below "
                            + "Master Chef's rank 1");
                    final double chance = BlockSweeps.configuredChance(chef, level);
                    require(chance > Rolls.BOUNDARY && chance + Rolls.BOUNDARY <= 1.0D, "Master Chef's chance at "
                            + level + " is " + chance + ", with no room for a draw on both sides");
                    points.add(new RatePoint(level, chance - Rolls.BOUNDARY, false, 2, "just below the chance " + chance));
                    points.add(new RatePoint(level, chance + Rolls.BOUNDARY, false, 1, "just above the chance " + chance));
                }),
                Step.each("Master Chef chance boundaries", ctx -> points, RatePoint::name,
                        point -> ratePoint(point, Kind.SMOKER, Items.BEEF, MASTER_CHEF_TABLE,
                                ctx -> ctx.setLevel(PrimarySkillType.COOKING, point.level()), points.indexOf(point)))));
    }

    // --- Power Cook -----------------------------------------------------------------------------------------------------

    /** One bite: the food, the Cooking level, and the effect (null: none) and length the tables give. */
    private record Bite(Item food, int level, @Nullable Holder<MobEffect> effect, int ticks, String why) {
        String name() {
            return BlockSweeps.name(food) + " at Cooking " + level;
        }
    }

    /**
     * Server thread: the effect a Power Cook row names, restated as vanilla's registry id (the row lower-cased); a row
     * that does not resolve that way FAILS, since nothing could then say what it grants.
     */
    private static Holder<MobEffect> effectOf(String key, String value) {
        final Optional<Holder.Reference<MobEffect>> effect = BuiltInRegistries.MOB_EFFECT.get(
                Identifier.withDefaultNamespace(value.toLowerCase(Locale.ROOT)));
        check(effect.isPresent(), POWER_COOK_TABLE + "." + key + " = " + value + " is not a status effect id");
        return effect.orElseThrow();
    }

    /**
     * The player eats by holding the use key: cooked beef at Cooking one below Power Cook's rank 1 grants nothing; at
     * rank 1 Strength, amplifier 0, for the rank's seconds; at the top rank every {@code Power_Cook_Effects} row its
     * effect for the top rank's seconds; raw beef (no row) nothing.
     */
    static Scenario powerCook() {
        final SubSkillType pc = SubSkillType.COOKING_POWER_COOK;
        final List<Bite> bites = new ArrayList<>();
        return new Scenario("cooking.power_cook", "one level below rank 1, and raw beef, grant no effect",
                SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("the bites the tables imply", ctx -> {
                    Kitchens.ready(ctx);
                    final YamlConfiguration table = file(McMMOMod.getGeneralConfig())
                            .getConfigurationSection(POWER_COOK_TABLE);
                    require(table != null, "config.yml has no " + POWER_COOK_TABLE);
                    require(!table.contains("Raw_Beef") && !table.contains("Beef"), "raw beef has a row");
                    final String beefRow = table.getString("Cooked_Beef");
                    require(beefRow != null, POWER_COOK_TABLE + " has no Cooked_Beef row");
                    final int unlock = Anvils.unlockLevel(pc, 1);
                    final int top = lastRank(pc);
                    final int topTicks = powerCookTicks(Anvils.rankAt(pc, top));
                    bites.add(new Bite(Items.COOKED_BEEF, unlock - 1, null, 0, "one level below rank 1"));
                    bites.add(new Bite(Items.COOKED_BEEF, unlock, effectOf("Cooked_Beef", beefRow),
                            powerCookTicks(1), "at rank 1"));
                    for (String key : table.getKeys(false)) {
                        final String value = table.getString(key);
                        require(value != null, POWER_COOK_TABLE + "." + key + " is not a value");
                        bites.add(new Bite(Anvils.item(key.toLowerCase(Locale.ROOT), POWER_COOK_TABLE + "." + key), top,
                                effectOf(key, value), topTicks, "at the top rank"));
                    }
                    bites.add(new Bite(Items.BEEF, top, null, 0, "raw beef, no row"));
                    ctx.note(bites.size() + " bites; Power Cook " + powerCookTicks(1) + " ticks at rank 1, " + topTicks
                            + " at the top");
                }),
                Step.each("each bite", ctx -> bites, Bite::name, KitchenBonusScenarios::bite)));
    }

    /** One food eaten by the client's held use key, the effect read in the server poll that sees it gone. */
    private static Step bite(Bite bite) {
        final List<MobEffectInstance> after = new ArrayList<>();
        final Step eaten = Step.untilServer("the server finished the bite", ctx -> {
            // Not "the hand is empty": a stew leaves its bowl behind (measured, smoke 1: three stews never "finished").
            if (ctx.mainHand().is(bite.food())) {
                return false;
            }
            ctx.player().getActiveEffects().forEach(effect -> after.add(new MobEffectInstance(effect)));
            return true;
        }, EAT_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE);
        final Step hold = Ranged.holdUse("hold the use key", ctx -> EAT_TIMEOUT_TICKS, ctx -> Ranged.aim(ctx, -90.0F));
        return Step.sequence(bite.name(), List.of(
                Step.server("hungry, no effect, one " + BlockSweeps.name(bite.food()) + " in hand", ctx -> {
                    ctx.setLevel(PrimarySkillType.COOKING, bite.level());
                    ctx.player().removeAllEffects();
                    ctx.player().getFoodData().setFoodLevel(0);
                    ctx.player().getFoodData().setSaturation(0.0F);
                    ctx.player().getInventory().clearContent();
                    ctx.holdInMainHand(new ItemStack(bite.food()));
                }),
                new Step() {
                    @Override
                    public boolean tick(ScenarioContext ctx) {
                        hold.tick(ctx);
                        return eaten.tick(ctx);
                    }

                    @Override
                    public String what() {
                        return eaten.what();
                    }
                },
                Ranged.letGo(),
                Step.server("score it", ctx -> {
                    final List<String> seen = after.stream().map(effect -> effect.getEffect().getRegisteredName()
                            + " " + effect.getAmplifier() + " " + effect.getDuration() + "t").toList();
                    if (bite.effect() == null) {
                        check(after.isEmpty(), bite.why() + ": eating " + BlockSweeps.name(bite.food()) + " gave "
                                + seen);
                        return;
                    }
                    final MobEffectInstance got = after.stream().filter(effect -> effect.is(bite.effect()))
                            .findFirst().orElse(null);
                    check(got != null, bite.why() + ": eating " + BlockSweeps.name(bite.food()) + " gave " + seen
                            + ", not " + bite.effect().getRegisteredName());
                    check(got.getAmplifier() == 0, bite.why() + ": " + got.getEffect().getRegisteredName()
                            + " at amplifier " + got.getAmplifier() + ", Power Cook grants 0");
                    check(got.getDuration() <= bite.ticks() && got.getDuration() >= bite.ticks()
                            - EFFECT_READ_SLACK_TICKS, bite.why() + ": " + got.getEffect().getRegisteredName() + " has "
                            + got.getDuration() + " ticks left at the bite, advanced.yml makes it " + bite.ticks());
                })));
    }
}
