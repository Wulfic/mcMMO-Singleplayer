package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.Travel.Key;
import com.gmail.nossr50.clientsmoke.scenario.mixin.ConfigLoaderProbeAccessor;
import com.gmail.nossr50.clientsmoke.scenario.mixin.FoodDataProbeAccessor;
import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SubSkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Fisherman's Diet, Farmer's Diet, Lake Raider and Athlete (TODO.md §87.E3b). The diet foods are legacy's lists
 * ({@code EntityListener#onFoodLevelChange}, restated here), every rank from the loaded skillranks.yml, every chance from
 * the loaded advanced.yml, Lake Raider's walk from the loaded treasures.yml, vanilla's own eat computed by a fresh
 * {@link FoodData} and vanilla's sprint cost read back from the player's own statistics (E3b-M3); nothing is asked of
 * mcMMO's managers.
 *
 * <p>Under the unhooked control the bite is cut ({@code ControlFoodProbeMixin}), the block break never reaches mcMMO and
 * the exhaustion scale is cut ({@code ControlAthleteProbeMixin}): every scenario has a half that must FAIL there.
 */
final class DietRaiderAthleteScenarios {

    private static final double E = Rolls.BOUNDARY;
    private static final double MIN = Rolls.Mode.ON.draw();
    private static final double MAX = Rolls.Mode.OFF.draw();
    /** Legacy's Farmer's Diet foods: its two switch groups and its separate glow berries arm (E3b-M1). */
    private static final List<String> FARMERS_FOODS = List.of("baked_potato", "beetroot", "bread", "carrot",
            "golden_carrot", "mushroom_stew", "pumpkin_pie", "cookie", "melon_slice", "poisonous_potato", "potato",
            "glow_berries");
    /** Legacy's Fisherman's Diet foods (pufferfish deliberately absent, E3b-M1). */
    private static final List<String> FISHERMANS_FOODS = List.of("cod", "salmon", "tropical_fish", "cooked_cod",
            "cooked_salmon");
    /** The longest vanilla eat is 32 ticks (40 for a few odd foods); a bite that has not landed by this is no bite. */
    private static final int EAT_TIMEOUT_TICKS = 100;
    private static final double ARENA_RADIUS = 24.0D;
    /** Vanilla's sprint cost a centimetre and its jump costs (E3b-M3: javap {@code ServerPlayer}, 26.1 and 26.3). */
    private static final double SPRINT_PER_CM = 0.1D * 0.01D;
    private static final double SPRINT_JUMP = 0.2D;
    private static final double STANDING_JUMP = 0.05D;
    /** Vanilla takes 4.0 off the exhaustion and a point of saturation each time it passes 4.0. */
    private static final float EXHAUSTION_ROLLOVER = 4.0F;
    private static final int SPRINT_TICKS = 40;
    private static final int SETTLE_TICKS = 20;
    private static final int TIMEOUT_TICKS = 20 * 60 * 6;

    private DietRaiderAthleteScenarios() {
    }

    static List<Scenario> all() {
        return List.of(fishermansDiet(), farmersDiet(), lakeRaider(), lakeRaiderRate(), athlete());
    }

    // --- the diets (E3b-M1) ----------------------------------------------------------------------------------------

    /** One bite: the food, every skill level that matters, the diet rank that must show (0: vanilla's eat alone). */
    private record Bite(String name, Item food, Map<PrimarySkillType, Integer> levels, int rank) {
    }

    private static Item food(String path) {
        return Anvils.item(path, "a diet food");
    }

    private static Map<PrimarySkillType, Integer> levels(int herbalism, int fishing) {
        final Map<PrimarySkillType, Integer> levels = new EnumMap<>(PrimarySkillType.class);
        levels.put(PrimarySkillType.HERBALISM, herbalism);
        levels.put(PrimarySkillType.FISHING, fishing);
        levels.put(PrimarySkillType.COOKING, 0);
        return levels;
    }

    private static int top(SubSkillType diet) {
        return Anvils.unlockLevel(diet, diet.getNumRanks());
    }

    /**
     * The diet's own foods at its top rank, its ladder on {@code ladderFood} (one below rank 1, then every rank's
     * unlock), {@code notOurs} at its top rank with the other skill at 0 (no bonus: one diet never pays for the other's
     * food), and {@code excluded} at its top rank (a food legacy left out).
     */
    private static List<Bite> dietBites(SubSkillType diet, PrimarySkillType skill, List<String> foods,
            String ladderFood, String notOurs, @Nullable String excluded) {
        final List<Bite> bites = new ArrayList<>();
        final int topLevel = top(diet);
        final int topRank = diet.getNumRanks();
        for (String path : foods) {
            bites.add(new Bite(path + " at rank " + topRank, food(path), levelsFor(skill, topLevel), topRank));
        }
        final int first = Anvils.unlockLevel(diet, 1);
        bites.add(new Bite(ladderFood + " one below rank 1", food(ladderFood), levelsFor(skill, first - 1), 0));
        for (int rank = 1; rank <= topRank; rank++) {
            bites.add(new Bite(ladderFood + " at rank " + rank, food(ladderFood),
                    levelsFor(skill, Anvils.unlockLevel(diet, rank)), rank));
        }
        bites.add(new Bite(notOurs + ", the other diet's food", food(notOurs), levelsFor(skill, topLevel), 0));
        if (excluded != null) {
            bites.add(new Bite(excluded + ", left out by legacy", food(excluded), levelsFor(skill, topLevel), 0));
        }
        return bites;
    }

    private static Map<PrimarySkillType, Integer> levelsFor(PrimarySkillType skill, int level) {
        return skill == PrimarySkillType.HERBALISM ? levels(level, 0) : levels(0, level);
    }

    /**
     * Every Fisherman's food at the top rank: food = vanilla's + the rank, saturation = vanilla's + its saturation x
     * rank / nutrition, clamped to the food. Cooked cod one below rank 1 (vanilla) and at every rank; pufferfish
     * (legacy left it out) and bread (Farmer's) at the top: vanilla.
     */
    static Scenario fishermansDiet() {
        final List<Bite> bites = new ArrayList<>();
        return new Scenario("fishing.fishermans_diet", "one level below rank 1, pufferfish and bread eat as vanilla",
                TIMEOUT_TICKS, List.of(
                Step.server("the bites the ladder implies", ctx -> bites.addAll(dietBites(
                        SubSkillType.FISHING_FISHERMANS_DIET, PrimarySkillType.FISHING, FISHERMANS_FOODS, "cooked_cod",
                        "bread", "pufferfish"))),
                Step.each("bite", ctx -> bites, Bite::name, DietRaiderAthleteScenarios::bite)));
    }

    /** As {@link #fishermansDiet} for Farmer's Diet's foods; bread's ladder; cooked cod (Fisherman's) at the top: vanilla. */
    static Scenario farmersDiet() {
        final List<Bite> bites = new ArrayList<>();
        return new Scenario("herbalism.farmers_diet", "one level below rank 1, and cooked cod, eat as vanilla",
                TIMEOUT_TICKS, List.of(
                Step.server("the bites the ladder implies", ctx -> bites.addAll(dietBites(
                        SubSkillType.HERBALISM_FARMERS_DIET, PrimarySkillType.HERBALISM, FARMERS_FOODS, "bread",
                        "cooked_cod", null))),
                Step.each("bite", ctx -> bites, Bite::name, DietRaiderAthleteScenarios::bite)));
    }

    /** One food eaten by the client's held use key from food 0, saturation 0; the hunger bar read the poll it is gone. */
    private static Step bite(Bite bite) {
        final float[] after = new float[2];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final Step eaten = Step.untilServer("the server finished the bite", ctx -> {
            // Not "the hand is empty": a stew leaves its bowl behind (measured, §87.E2a smoke 1).
            if (ctx.mainHand().is(bite.food())) {
                return false;
            }
            after[0] = ctx.player().getFoodData().getFoodLevel();
            after[1] = ctx.player().getFoodData().getSaturationLevel();
            return true;
        }, EAT_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE);
        final Step hold = Ranged.holdUse("hold the use key", ctx -> EAT_TIMEOUT_TICKS, ctx -> Ranged.aim(ctx, -90.0F));
        return Step.sequence(bite.name(), List.of(
                Step.server("starving, the levels, one " + BlockSweeps.name(bite.food()) + " in hand", ctx -> {
                    // 🔴 PEACEFUL refills the food bar every 10 ticks while this rule is on: a bite would land on a bar
                    // that grew under it (the reset turns it back on).
                    ctx.server().getGameRules().set(GameRules.NATURAL_HEALTH_REGENERATION, false, ctx.server());
                    bite.levels().forEach(ctx::setLevel);
                    ctx.player().removeAllEffects();
                    ctx.player().getFoodData().setFoodLevel(0);
                    ctx.player().getFoodData().setSaturation(0.0F);
                    ((FoodDataProbeAccessor) ctx.player().getFoodData()).mcmmoScenario$setExhaustion(0.0F);
                    ctx.player().getInventory().clearContent();
                    ctx.holdInMainHand(new ItemStack(bite.food()));
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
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
                    final FoodProperties food = new ItemStack(bite.food()).get(DataComponents.FOOD);
                    require(food != null && food.nutrition() > 0, BlockSweeps.name(bite.food()) + " is no food here");
                    // Vanilla's own eat, from the same empty bar, by vanilla's own FoodData.
                    final FoodData vanilla = new FoodData();
                    vanilla.setFoodLevel(0);
                    vanilla.setSaturation(0.0F);
                    vanilla.eat(food);
                    final int dueFood = Math.min(vanilla.getFoodLevel() + bite.rank(), 20);
                    final float dueSaturation = Math.max(0.0F, Math.min(vanilla.getSaturationLevel()
                            + food.saturation() * bite.rank() / food.nutrition(), dueFood));
                    check(after[0] == dueFood && Math.abs(after[1] - dueSaturation) < 0.001F, bite.name() + ": the bar "
                            + "reads " + (int) after[0] + " food, " + after[1] + " saturation; vanilla's eat gives "
                            + vanilla.getFoodLevel() + " / " + vanilla.getSaturationLevel() + ", and rank " + bite.rank()
                            + " makes it " + dueFood + " / " + dueSaturation);
                    check(ctx.movedSince(before).isEmpty(), bite.name() + ": the bite moved " + ctx.movedSince(before));
                })));
    }

    // --- Lake Raider (E3b-M2) --------------------------------------------------------------------------------------

    /** One {@code Excavation} entry of treasures.yml whose {@code Drops_From} names the block. */
    private record Buried(Item item, int amount, double chance, int xp) {
    }

    /** treasures.yml's Excavation entries for {@code blockKey} ("Sand"), in the order they load: Lake Raider's walk. */
    private static List<Buried> buried(String blockKey) {
        final YamlConfiguration file = ((ConfigLoaderProbeAccessor) McMMOMod.getTreasureConfig()).mcmmoScenario$config();
        final YamlConfiguration section = file.getConfigurationSection("Excavation");
        require(section != null, "treasures.yml has no Excavation section");
        final List<Buried> walk = new ArrayList<>();
        for (String key : section.getKeys(false)) {
            if (section.getStringList(key + ".Drops_From").stream().anyMatch(blockKey::equalsIgnoreCase)) {
                walk.add(new Buried(Anvils.item(key.toLowerCase(Locale.ROOT), "Excavation." + key),
                        section.getInt(key + ".Amount", 1), section.getDouble(key + ".Drop_Chance", 0.0D),
                        section.getInt(key + ".XP", 0)));
            }
        }
        require(walk.size() >= 2, "treasures.yml buries fewer than two treasures in " + blockKey);
        require(walk.size() == McMMOMod.getTreasureConfig().excavationMap.getOrDefault(blockKey, List.of()).size(),
                "mcMMO loaded " + McMMOMod.getTreasureConfig().excavationMap.getOrDefault(blockKey, List.of()).size()
                        + " " + blockKey + " treasures, the file lists " + walk.size());
        return walk;
    }

    /** One underwater break: the Swimming level, submerged or on land, the draws, the treasure due (null: none). */
    private record Dig(String name, int level, boolean submerged, Runnable draws, @Nullable Buried due, int drawCount) {
    }

    private static Runnable sequence(double tail, double... draws) {
        return () -> Rolls.sequence(tail, draws);
    }

    private static Runnable force(double draw) {
        return () -> Rolls.force(draw);
    }

    /** Where the player stands for a dig, and the sand beside them, by {@code submerged}. */
    private static BlockPos stand(ScenarioContext ctx, boolean submerged) {
        return submerged ? ctx.at(4, -2, 0) : ctx.origin();
    }

    private static BlockPos sand(ScenarioContext ctx, boolean submerged) {
        return submerged ? ctx.at(5, -2, 0) : ctx.at(1, 0, 0);
    }

    private static Step dig(Dig dig) {
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final int[] draws = new int[1];
        final float[] swimming = new float[1];
        return Step.sequence(dig.name(), List.of(
                Step.server("the player " + (dig.submerged() ? "on the pool floor" : "on land") + ", sand beside", ctx -> {
                    ctx.clearAround(ctx.origin(), ARENA_RADIUS);
                    ctx.player().getInventory().clearContent();
                    final BlockPos at = stand(ctx, dig.submerged());
                    ctx.player().connection.teleport(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, -90.0F, 0.0F);
                    ctx.place(sand(ctx, dig.submerged()), Blocks.SAND.defaultBlockState());
                    ctx.setLevel(PrimarySkillType.SWIMMING, dig.level());
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                    swimming[0] = ctx.xp(PrimarySkillType.SWIMMING);
                }),
                Step.untilServer("the player " + (dig.submerged() ? "has eyes under water" : "is dry"),
                        ctx -> ctx.player().isUnderWater() == dig.submerged() && ctx.player().onGround(), 100,
                        Verdict.Kind.INCONCLUSIVE),
                Step.server("place the draws", ctx -> {
                    dig.draws().run();
                    draws[0] = Rolls.forcedDraws();
                }),
                Actions.breakBlock("break the sand by hand", ctx -> sand(ctx, dig.submerged()), Direction.WEST),
                Step.server("score the dig", ctx -> {
                    final int drawn = Rolls.forcedDraws() - draws[0];
                    Rolls.set(Rolls.Mode.NATURAL);
                    final List<ItemStack> loose = loose(ctx);
                    final String seen = loose.stream().map(s -> s.getCount() + " "
                            + BuiltInRegistries.ITEM.getKey(s.getItem()).getPath()).toList().toString();
                    final int sand = count(loose, Items.SAND);
                    check(sand == 1, dig.name() + ": the sand itself should drop once, saw " + seen);
                    if (dig.due() == null) {
                        check(loose.size() == 1, dig.name() + ": nothing but the sand should drop, saw " + seen);
                    } else {
                        check(loose.size() == 2 && count(loose, dig.due().item()) == dig.due().amount(), dig.name()
                                + ": the sand and " + dig.due().amount() + " "
                                + BuiltInRegistries.ITEM.getKey(dig.due().item()).getPath() + " should drop, saw " + seen);
                    }
                    // 🔴 Water flows into the broken sand's hole and nudges the player: a scrap of Swimming travel XP
                    // (smoke 1, fabric 26.3: 1.0 on two of five digs). No treasure pays it: the walk's XP is far above.
                    final List<String> others = ctx.movedSince(before).stream()
                            .filter(line -> !line.startsWith(PrimarySkillType.SWIMMING + " ")).toList();
                    check(others.isEmpty(), dig.name() + ": the dig moved " + others);
                    final float swum = ctx.xp(PrimarySkillType.SWIMMING) - swimming[0];
                    check(swum >= 0.0F && swum < TRAVEL_SLACK_XP, dig.name() + ": Swimming gained " + swum
                            + ", more than a nudge in the water pays (" + TRAVEL_SLACK_XP + "); Lake Raider pays no XP");
                    check(drawn == dig.drawCount(), dig.name() + ": the dig drew " + drawn + " forced rolls, "
                            + dig.drawCount() + " are due");
                    Taming.home(ctx);
                })));
    }

    private static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** Every dropped item near the arena and every stack in the inventory. */
    private static List<ItemStack> loose(ScenarioContext ctx) {
        final List<ItemStack> loose = new ArrayList<>();
        final AABB box = new AABB(Vec3.atCenterOf(ctx.origin()), Vec3.atCenterOf(ctx.origin())).inflate(ARENA_RADIUS);
        ctx.level().getEntitiesOfClass(ItemEntity.class, box).forEach(item -> loose.add(item.getItem().copy()));
        final Inventory inventory = ctx.player().getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (!inventory.getItem(slot).isEmpty()) {
                loose.add(inventory.getItem(slot).copy());
            }
        }
        return loose;
    }

    /** The most Swimming XP a nudge from the water refilling the hole may pay; every sand treasure's XP is far above. */
    private static final float TRAVEL_SLACK_XP = 10.0F;

    private static double raiderChance(int level) {
        return BlockSweeps.configuredChance(SubSkillType.SWIMMING_LAKE_RAIDER, level);
    }

    /**
     * Sand broken by hand on the pool floor, eyes under water: one below Lake Raider, rolls ON: the sand alone. At
     * its unlock, every draw MIN: the sand and the first treasure buried in sand (the cake, whose Excavation level
     * requirement does not apply); the cake's own roll just missed: the next one (soul sand); rolls OFF: the sand
     * alone; on land, rolls ON: the sand alone.
     */
    static Scenario lakeRaider() {
        final List<Dig> digs = new ArrayList<>();
        return new Scenario("swimming.lake_raider", "one level below Lake Raider, rolls OFF, and a dig on land turn up "
                + "nothing", TIMEOUT_TICKS, List.of(
                Step.server("the arena: a pool; the digs the tables imply", ctx -> {
                    BlockSweeps.requireUnthrottledXp();
                    Fishing.dig(ctx);
                    final List<Buried> walk = buried("Sand");
                    require(walk.stream().allMatch(b -> b.xp() > TRAVEL_SLACK_XP), "a sand treasure pays no more XP than "
                            + "the water's nudge, so a paid treasure could not be told from it");
                    final int unlock = Anvils.unlockLevel(SubSkillType.SWIMMING_LAKE_RAIDER, 1);
                    final Buried first = walk.get(0);
                    require(first.chance() / 100.0D + E < 1.0D, "the first sand treasure always drops");
                    digs.add(new Dig("Swimming " + (unlock - 1) + ", rolls ON", unlock - 1, true,
                            () -> Rolls.set(Rolls.Mode.ON), null, 0));
                    digs.add(new Dig("Swimming " + unlock + ", every draw MIN", unlock, true, sequence(MAX, MIN, MIN),
                            first, 2));
                    digs.add(new Dig("Swimming " + unlock + ", the first treasure's own roll just missed", unlock, true,
                            sequence(MAX, MIN, first.chance() / 100.0D + E, MIN), walk.get(1), 3));
                    digs.add(new Dig("Swimming " + unlock + ", rolls OFF", unlock, true, () -> Rolls.set(Rolls.Mode.OFF),
                            null, 1));
                    digs.add(new Dig("Swimming " + unlock + ", on land, rolls ON", unlock, false,
                            () -> Rolls.set(Rolls.Mode.ON), null, 0));
                }),
                Step.each("dig", ctx -> digs, Dig::name, DietRaiderAthleteScenarios::dig),
                Step.server("fill the pool in", ctx -> {
                    Taming.home(ctx);
                    Fishing.fillIn(ctx);
                })));
    }

    /** At Lake Raider's unlock: a draw just below its chance turns up the cake; just above, nothing. */
    static Scenario lakeRaiderRate() {
        final List<Dig> digs = new ArrayList<>();
        return new Scenario("swimming.lake_raider.rate", "a draw just above the configured chance turns up nothing",
                TIMEOUT_TICKS, List.of(
                Step.server("the arena: a pool; the boundary advanced.yml implies", ctx -> {
                    BlockSweeps.requireUnthrottledXp();
                    Fishing.dig(ctx);
                    final Buried first = buried("Sand").get(0);
                    final int unlock = Anvils.unlockLevel(SubSkillType.SWIMMING_LAKE_RAIDER, 1);
                    final double chance = raiderChance(unlock);
                    require(chance - E > 0.0D && chance + E < 1.0D, "Lake Raider's chance " + chance + " has no room "
                            + "for a draw on both sides");
                    digs.add(new Dig("just below " + chance, unlock, true, sequence(MAX, chance - E, MIN), first, 2));
                    digs.add(new Dig("just above " + chance, unlock, true, force(chance + E), null, 1));
                }),
                Step.each("dig", ctx -> digs, Dig::name, DietRaiderAthleteScenarios::dig),
                Step.server("fill the pool in", ctx -> {
                    Taming.home(ctx);
                    Fishing.fillIn(ctx);
                })));
    }

    // --- Athlete (E3b-M3, ruling 18) -------------------------------------------------------------------------------

    /** Athlete's exhaustion factor at {@code parkour}, restated from advanced.yml and skillranks.yml. */
    private static double athleteFactor(int parkour) {
        if (parkour < Anvils.unlockLevel(SubSkillType.PARKOUR_ATHLETE, 1)) {
            return 1.0D;
        }
        final AdvancedConfig advanced = McMMOMod.getAdvancedConfig();
        final double cap = Math.min(0.95D, Math.max(0.0D, advanced.getAthleteMaxExhaustionReduction()));
        final int max = advanced.getAthleteMaxBonusLevel();
        return 1.0D - cap * Math.min(1.0D, (double) parkour / max);
    }

    /** One window on the runway: the Parkour level, the keys held, sprinting or not when it jumps. */
    private record Run(String name, int parkour, int ticks, boolean sprint, boolean jump) {
    }

    private static int stat(ScenarioContext ctx, Identifier stat) {
        return ctx.player().getStats().getValue(Stats.CUSTOM.get(stat));
    }

    private static float exhaustion(ScenarioContext ctx) {
        return ((FoodDataProbeAccessor) ctx.player().getFoodData()).mcmmoScenario$exhaustion();
    }

    private static Step run(Run run) {
        final int[] cm = new int[1];
        final int[] jumps = new int[1];
        final List<Key> keys = new ArrayList<>();
        if (run.sprint()) {
            keys.add(Key.UP);
            keys.add(Key.SPRINT);
        }
        return Step.sequence(run.name(), List.of(
                Step.server("the runway, Parkour " + run.parkour() + ", no exhaustion", ctx -> {
                    Travel.clearRunway(ctx);
                    Taming.home(ctx);
                    ctx.player().connection.teleport(ctx.origin().getX() + 0.5D, ctx.origin().getY(),
                            ctx.origin().getZ() + 0.5D, 0.0F, 0.0F);
                    ctx.setLevel(PrimarySkillType.PARKOUR, run.parkour());
                    ctx.player().getFoodData().setFoodLevel(20);
                    ctx.player().getFoodData().setSaturation(5.0F);
                }),
                Step.client("look along +z", ctx -> Travel.face(ctx.minecraft(), 0.0F)),
                Step.waitTicks(5),
                Step.server("start counting", ctx -> {
                    ((FoodDataProbeAccessor) ctx.player().getFoodData()).mcmmoScenario$setExhaustion(0.0F);
                    cm[0] = stat(ctx, Stats.SPRINT_ONE_CM);
                    jumps[0] = stat(ctx, Stats.JUMP);
                }),
                run.sprint() ? Travel.hold("sprint", run.ticks(), keys.toArray(new Key[0]))
                        : Step.waitTicks(1),
                run.jump() ? Travel.hold("jump", 2, keys.isEmpty() ? new Key[] {Key.JUMP}
                        : new Key[] {Key.UP, Key.SPRINT, Key.JUMP}) : Step.waitTicks(1),
                run.jump() && run.sprint() ? Travel.hold("land, still sprinting", 15, keys.toArray(new Key[0]))
                        : Step.waitTicks(1),
                Travel.letGo(),
                Step.waitTicks(SETTLE_TICKS),
                Step.server("score the exhaustion", ctx -> {
                    final int sprinted = stat(ctx, Stats.SPRINT_ONE_CM) - cm[0];
                    final int jumped = stat(ctx, Stats.JUMP) - jumps[0];
                    final float spent = exhaustion(ctx);
                    require(ctx.skillLevel(PrimarySkillType.PARKOUR) == run.parkour(), run.name() + ": Parkour moved to "
                            + ctx.skillLevel(PrimarySkillType.PARKOUR) + " inside the window");
                    require(spent < EXHAUSTION_ROLLOVER - 0.5F, run.name() + ": the window spent " + spent
                            + ", too near vanilla's rollover at 4.0 to read");
                    if (run.sprint()) {
                        require(sprinted > 300, run.name() + ": the player sprinted only " + sprinted + " cm");
                    } else {
                        require(sprinted == 0, run.name() + ": the player sprinted " + sprinted + " cm");
                    }
                    if (run.jump()) {
                        require(jumped >= 1, run.name() + ": the player never jumped");
                    } else {
                        require(jumped == 0, run.name() + ": the player jumped " + jumped + " times");
                    }
                    final double factor = athleteFactor(run.parkour());
                    // Ruling 18: while sprinting, the jump is discounted too; a standing jump is not.
                    final double due = factor * (SPRINT_PER_CM * sprinted + (run.sprint() ? SPRINT_JUMP * jumped : 0.0D))
                            + (run.sprint() ? 0.0D : STANDING_JUMP * jumped);
                    check(Math.abs(spent - due) < 1.0E-4D + due * 1.0E-5D, run.name() + ": " + sprinted + " cm "
                            + "sprinted and " + jumped + " jumps spent " + spent + " exhaustion; Athlete's factor "
                            + factor + " at Parkour " + run.parkour() + " makes it " + due);
                    ctx.note(run.name() + ": " + sprinted + " cm, " + jumped + " jumps, " + spent + " spent, " + due
                            + " due");
                })));
    }

    /**
     * The runway: sprint 40 ticks at Parkour one below Athlete (vanilla's cost), at its unlock and at its maximum
     * (the restated factor x vanilla's 0.001 a centimetre); a sprint jump at the maximum (its 0.2 discounted too,
     * ruling 18); a standing jump at the maximum (0.05 whole: not sprinting, no discount).
     */
    static Scenario athlete() {
        final List<Run> runs = new ArrayList<>();
        return new Scenario("parkour.athlete", "one level below Athlete, and a standing jump, cost vanilla's hunger",
                TIMEOUT_TICKS, List.of(
                Step.server("the runs the ladder implies", ctx -> {
                    BlockSweeps.requireUnthrottledXp();
                    final int unlock = Anvils.unlockLevel(SubSkillType.PARKOUR_ATHLETE, 1);
                    final int max = McMMOMod.getAdvancedConfig().getAthleteMaxBonusLevel();
                    require(max > unlock, "Athlete's MaxBonusLevel " + max + " is not above its unlock " + unlock);
                    runs.add(new Run("Parkour " + (unlock - 1) + ", a sprint", unlock - 1, SPRINT_TICKS, true, false));
                    runs.add(new Run("Parkour " + unlock + ", a sprint", unlock, SPRINT_TICKS, true, false));
                    runs.add(new Run("Parkour " + max + ", a sprint", max, SPRINT_TICKS, true, false));
                    runs.add(new Run("Parkour " + max + ", a sprint jump", max, SPRINT_TICKS / 2, true, true));
                    runs.add(new Run("Parkour " + max + ", a standing jump", max, 0, false, true));
                }),
                Step.each("run", ctx -> runs, Run::name, DietRaiderAthleteScenarios::run)));
    }
}
