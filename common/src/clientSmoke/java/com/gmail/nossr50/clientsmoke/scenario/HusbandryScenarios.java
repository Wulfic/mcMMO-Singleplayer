package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.requireUnthrottledXp;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.MetadataStore;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.DriedGhastBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Husbandry's seven XP verbs (TODO.md §87.C5b): breed every priced species and raise what it bore, feed every priced
 * baby, the ghastling's raise (owner ruling 1), shear, milk, brush, hive, the breed award cap, and creative. Every
 * scenario asserts a payment, so none can pass under the unhooked control ({@code ControlHusbandryProbeMixin}); each
 * harvest verb's converse is vanilla's own automation (a dispenser), which delivers the drop and must pay nothing.
 */
final class HusbandryScenarios {

    /** Twenty-seven breedings, each up to a minute of AI. */
    private static final int SWEEP_TIMEOUT_TICKS = 20 * 60 * 30;
    private static final int TIMEOUT_TICKS = 20 * 60 * 5;
    /** The harvest cooldown's per-animal stamp, restated from {@code HusbandryListener} (renaming it reds milk). */
    private static final String HARVEST_COOLDOWN_KEY = "mcMMO_husbandryHarvestTick";
    /** A baby whose food is not the adult's breeding food: the route's item would not reach it (C5b-M5). */
    private static final Map<String, String> BABY_FOOD = Map.of(
            "dolphin", "item:cod",
            "mule", "item:golden_carrot");
    /**
     * Priced babies vanilla does not grow with any food a player can give, each with the measured reason. Empty until a
     * run shows one: a priced baby that did not grow and is not here FAILS.
     */
    private static final Map<String, String> NOT_FED = Map.of();
    /** Priced species with no baby form at all, each with the measured reason; any other one FAILS. */
    private static final Map<String, String> NO_BABY = Map.of(
            "frog", "Frog.canBeABaby is false: a frog's young is a tadpole, a separate entity with no Husbandry row");
    /** How long a dispenser gets to fire once powered (vanilla schedules it 4 ticks out). */
    private static final int DISPENSE_TIMEOUT_TICKS = 40;

    /** What vanilla hands over for a harvest, by name: wool is one item from 26.2 on and sixteen before, so a tag. */
    private record Delivery(String name, Predicate<ItemStack> test) {

        /** Items by id, resolved when a stack is tested (on the server, with Minecraft bootstrapped). */
        static Delivery of(String... ids) {
            final List<String> list = List.of(ids);
            return new Delivery(list.toString(),
                    stack -> list.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()));
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private static final Delivery WOOL = new Delivery("#wool", stack -> stack.is(ItemTags.WOOL));
    /**
     * A sheared mooshroom's red mushrooms, or copies of the shears: 🔴 Forge 62.0.9, 63.0.2 and 64.1.5 (Minecraft 26.1.x)
     * patch {@code MushroomCow.shearInternal}, whose drop collector adds the captured TOOL to the drop list instead of
     * the loot (bytecode, {@code lambda$shearInternal$2}: {@code list.add(aload_1)}), so the player gets five shears.
     * A Forge item duplication, with or without mcMMO (TODO.md §87.C5b open row); 65.1.5 and 66.1.0 have no such patch.
     * mcMMO's part, the payment, is scored either way, and {@link #noteForgeShearsDupe} names it in the PASS line.
     */
    private static final Delivery MOOSHROOM = new Delivery("[red_mushroom, or shears on Forge 26.1.x]",
            stack -> stack.is(Items.RED_MUSHROOM) || stack.is(Items.SHEARS));

    private HusbandryScenarios() {
    }

    static List<Scenario> all() {
        return List.of(breedEverySpecies(), feedBaby(), raiseGhastling(), shear(), milk(), brush(), hive(), breedCap(),
                creativePaysNothing());
    }

    private static void arena(ScenarioContext ctx) {
        requireUnthrottledXp();
        Mobs.clear(ctx);
    }

    private static ExperienceConfig experience() {
        return McMMOMod.getExperienceConfig();
    }

    // --- breed + raise ----------------------------------------------------------------------------------------------

    /**
     * Every Animal_Breeding row by its measured route (call 2): the row once per breeding, then the child it bore grown
     * up for row x Raise_Multiplier once; the mule foal of a horse and a donkey; Happy_Ghast and Mule's own breeding
     * skipped with the measured reason (C5b-M3). A priced row with neither a route nor a reason FAILS.
     */
    static Scenario breedEverySpecies() {
        return new Scenario("husbandry.xp.breed.every_species", "every feeding of an adult pays nothing; a second "
                + "crossing of the same child pays nothing", SWEEP_TIMEOUT_TICKS, List.of(
                Step.server("the arena", HusbandryScenarios::arena),
                Step.each("species", ctx -> sweep(), item -> item, item -> {
                    if (Husbandry.MULE_FOAL.equals(item)) {
                        return Husbandry.scoredBreeding(item, Husbandry.of("horse"), Husbandry.of("donkey"), true,
                                true);
                    }
                    if (!Husbandry.hasRoute(item)) {
                        final String why = Husbandry.NEVER_BRED.get(item);
                        return Step.server("no breeding route", ctx -> {
                            check(why != null, "experience.yml pays " + Husbandry.breedRow(item) + " for breeding a "
                                    + item + ", and no route to breed one was measured (TODO.md §87.C5b, C5b-M2)");
                            Verdict.testableOnlyIf(false, why);
                        });
                    }
                    return Husbandry.scoredBreeding(item, Husbandry.of(item), Husbandry.of(item), true, true);
                })));
    }

    private static List<String> sweep() {
        final List<String> items = new ArrayList<>(Husbandry.pricedPaths());
        items.add(Husbandry.MULE_FOAL);
        return items;
    }

    /**
     * Every priced species' baby, fed once by its food: vanilla grows it, and Husbandry gains Feed_Baby; a dolphin calf
     * (no row) grows and pays nothing (the feed verb is gated on the breeding table).
     */
    static Scenario feedBaby() {
        return new Scenario("husbandry.xp.feed_baby", "a dolphin calf (no breeding row) grows and pays nothing",
                TIMEOUT_TICKS, List.of(
                Step.server("the arena", HusbandryScenarios::arena),
                Step.each("baby", ctx -> {
                    final List<String> babies = new ArrayList<>(Husbandry.pricedPaths());
                    babies.add("dolphin");
                    return babies;
                }, path -> path, HusbandryScenarios::scoredFeed)));
    }

    private static Step scoredFeed(String path) {
        final AgeableMob[] baby = new AgeableMob[1];
        final int[] ageBefore = new int[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return Step.sequence("baby " + path, List.of(
                Step.server("a fresh baby " + path + ", its food in hand, rolls OFF", ctx -> {
                    Husbandry.home(ctx);
                    Mobs.clear(ctx);
                    BlockSweeps.levelThatHolds(ctx, PrimarySkillType.HUSBANDRY,
                            Husbandry.flatXp(experience().getHusbandryFeedBabyXp()) + 1.0F);
                    baby[0] = Husbandry.spawn(ctx, path, 1);
                    baby[0].setBaby(true);
                    if (!baby[0].isBaby()) {
                        baby[0].discard();
                        Husbandry.peaceful(ctx);
                        final String why = NO_BABY.get(path);
                        check(why != null, "a " + path + " here has no baby form, and no reason was measured");
                        Verdict.testableOnlyIf(false, why);
                    }
                    if (Husbandry.hasRoute(path)) {
                        Husbandry.prepare(ctx, baby[0], Husbandry.of(path).setup());
                    }
                    final String food = BABY_FOOD.getOrDefault(path,
                            Husbandry.hasRoute(path) ? Husbandry.of(path).food() : "");
                    ctx.holdInMainHand(Husbandry.food(food, baby[0]));
                    ageBefore[0] = baby[0].getAge();
                    Rolls.set(Rolls.Mode.OFF);
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                }),
                Actions.interact("feed the baby " + path, ctx -> baby[0]),
                Step.server("score the feed", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    final boolean grew = baby[0].getAge() > ageBefore[0];
                    final String held = ctx.mainHand().toString();
                    final boolean priced = Husbandry.breedRow(path) > 0;
                    baby[0].discard();
                    Husbandry.peaceful(ctx);
                    if (!grew) {
                        final String why = NOT_FED.get(path);
                        check(why != null, "vanilla did not grow a baby " + path + " fed " + held + " (age stayed "
                                + ageBefore[0] + "), and no reason was measured");
                        Verdict.testableOnlyIf(false, why);
                    }
                    final float expected = priced ? Husbandry.flatXp(experience().getHusbandryFeedBabyXp()) : 0.0F;
                    Husbandry.scoreSince(ctx, before, expected, "feeding a baby " + path);
                    ctx.note(path + ": grew, paid " + expected);
                    Husbandry.home(ctx);
                }),
                Step.untilClient("the client is back at the arena", ScenarioContext::clientAtOrigin, 100,
                        Verdict.Kind.INCONCLUSIVE)));
    }

    /**
     * Owner ruling 1 (C5b-M4): a dried ghast the player placed in water (a use-on packet), hydrated to the maximum and
     * ticked, hatches a ghastling whose growing up pays Happy_Ghast x Raise_Multiplier once; one the server placed
     * (no placer) hatches a ghastling that pays nothing.
     */
    static Scenario raiseGhastling() {
        final AgeableMob[] placed = new AgeableMob[1];
        final AgeableMob[] unplaced = new AgeableMob[1];
        return new Scenario("husbandry.xp.raise.ghastling", "a dried ghast nobody placed hatches a ghastling that pays "
                + "nothing", TIMEOUT_TICKS, concat(
                List.of(
                        Step.server("the arena; a water pit; a dried ghast in hand", ctx -> {
                            arena(ctx);
                            BlockSweeps.levelThatHolds(ctx, PrimarySkillType.HUSBANDRY,
                                    Husbandry.raiseXp("happy_ghast") + 1.0F);
                            ctx.remember("husbandry.pit.floor", ctx.level().getBlockState(pit(ctx)));
                            ctx.place(pit(ctx), Blocks.WATER.defaultBlockState());
                            ctx.holdInMainHand(new ItemStack(Items.DRIED_GHAST));
                            Rolls.set(Rolls.Mode.OFF);
                        }),
                        Actions.useItemOn("place the dried ghast in the pit", ctx -> pit(ctx).below(), Direction.UP),
                        Step.server("it hatches", ctx -> placed[0] = hatch(ctx, true))),
                Husbandry.raise("ghastling from a placed dried ghast", placed, true),
                List.of(Step.server("a dried ghast the server sets in the pit hatches", ctx -> {
                    placed[0].discard();
                    ctx.place(pit(ctx), Blocks.DRIED_GHAST.defaultBlockState().setValue(DriedGhastBlock.WATERLOGGED,
                            true));
                    unplaced[0] = hatch(ctx, false);
                })),
                Husbandry.raise("ghastling nobody placed", unplaced, false),
                List.of(Step.server("fill the pit", ctx -> {
                    unplaced[0].discard();
                    ctx.place(pit(ctx), ctx.recall("husbandry.pit.floor", BlockState.class));
                    Rolls.set(Rolls.Mode.NATURAL);
                }))));
    }

    /** The water pit: the arena floor block two ahead of the player. */
    private static BlockPos pit(ScenarioContext ctx) {
        return ctx.at(2, -1, 0);
    }

    /**
     * Server thread: the dried ghast in the pit, waterlogged ({@code byPlayer}: as the player's placement left it),
     * hydrated to the maximum and given its block tick, the one vanilla schedules every 5000 ticks: it hatches. The
     * ghastling, a baby happy ghast at the pit.
     */
    private static AgeableMob hatch(ScenarioContext ctx, boolean byPlayer) {
        final BlockState state = ctx.level().getBlockState(pit(ctx));
        require(state.getBlock() instanceof DriedGhastBlock && state.getValue(DriedGhastBlock.WATERLOGGED),
                (byPlayer ? "the player's use-on left " : "the pit holds ") + state + ", not a waterlogged dried ghast");
        final BlockState ready = state.setValue(DriedGhastBlock.HYDRATION_LEVEL, DriedGhastBlock.MAX_HYDRATION_LEVEL);
        ctx.level().setBlockAndUpdate(pit(ctx), ready);
        ready.tick(ctx.level(), pit(ctx), ctx.level().getRandom());
        final List<AgeableMob> ghastlings = ctx.level().getEntitiesOfClass(AgeableMob.class,
                new net.minecraft.world.phys.AABB(pit(ctx)).inflate(2.0D),
                mob -> mob.isBaby() && "happy_ghast".equals(Mobs.name(mob.getType())));
        require(ghastlings.size() == 1, "the hydrated dried ghast hatched " + ghastlings.size() + " ghastlings ("
                + ctx.level().getBlockState(pit(ctx)) + " is left)");
        return ghastlings.get(0);
    }

    // --- the harvest verbs ------------------------------------------------------------------------------------------

    /**
     * Shear: a sheep, a mooshroom, a snow golem and a bogged each pay Shear once and drop their loot; the bare sheep
     * sheared again, and a copper golem's poppy, pay nothing; a dispenser shearing a sheep drops the wool and pays
     * nothing.
     */
    static Scenario shear() {
        final List<Step> steps = new ArrayList<>(List.of(Step.server("the arena", HusbandryScenarios::arena)));
        steps.add(use("sheep", ctx -> spawnFront(ctx, "sheep"), "shears", WOOL, true, true,
                ExperienceConfig::getHusbandryShearXp));
        steps.add(use("the bare sheep, again", ctx -> ctx.recall("husbandry.target", LivingEntity.class),
                "shears", WOOL, false, false, ExperienceConfig::getHusbandryShearXp));
        steps.add(use("mooshroom", ctx -> spawnFront(ctx, "mooshroom"), "shears", MOOSHROOM,
                true, true, ExperienceConfig::getHusbandryShearXp));
        steps.add(Step.server("which the mooshroom dropped", HusbandryScenarios::noteForgeShearsDupe));
        steps.add(use("snow golem", ctx -> spawnFront(ctx, "snow_golem"), "shears",
                Delivery.of("carved_pumpkin"), true, true, ExperienceConfig::getHusbandryShearXp));
        steps.add(Step.server("a bogged needs a difficulty above peaceful to stay", ctx ->
                ctx.server().setDifficulty(Difficulty.EASY, true)));
        steps.add(use("bogged", ctx -> spawnFront(ctx, "bogged"), "shears",
                Delivery.of("red_mushroom", "brown_mushroom"), true, true, ExperienceConfig::getHusbandryShearXp));
        steps.add(Step.server("back to peaceful", ctx -> ctx.server().setDifficulty(Difficulty.PEACEFUL, true)));
        steps.add(use("copper golem's poppy", ctx -> {
            final LivingEntity golem = spawnFront(ctx, "copper_golem");
            golem.setItemSlot(CopperGolem.EQUIPMENT_SLOT_ANTENNA, new ItemStack(Items.POPPY));
            return golem;
        }, "shears", Delivery.of("poppy"), true, false, ExperienceConfig::getHusbandryShearXp));
        steps.add(dispensed("a dispenser's shears on a sheep", ctx -> spawnAtDispenser(ctx, "sheep"), "shears",
                WOOL));
        return new Scenario("husbandry.xp.shear", "a bare sheep, a copper golem and a dispenser's shears pay nothing",
                TIMEOUT_TICKS, steps);
    }

    /**
     * Milk: a cow pays Milk; the same cow again inside the harvest cooldown gives milk and pays nothing; with its stored
     * cooldown moved past, it pays again. A goat pays Milk; a mooshroom's stew pays Milk, and the same mooshroom's milk
     * right after pays nothing (one cooldown for both).
     */
    static Scenario milk() {
        final ToIntFunction<ExperienceConfig> price = ExperienceConfig::getHusbandryMilkXp;
        final Function<ScenarioContext, LivingEntity> same = ctx -> ctx.recall("husbandry.target", LivingEntity.class);
        return new Scenario("husbandry.xp.milk", "the same animal inside the harvest cooldown gives milk and pays "
                + "nothing", TIMEOUT_TICKS, List.of(
                Step.server("the arena; a harvest cooldown is configured", ctx -> {
                    arena(ctx);
                    require(experience().getHusbandryHarvestCooldownSeconds() > 0, "experience.yml sets no harvest "
                            + "cooldown, so there is none to check");
                }),
                use("cow", ctx -> spawnFront(ctx, "cow"), "bucket", Delivery.of("milk_bucket"), true, true, price),
                use("the same cow, inside the cooldown", same, "bucket", Delivery.of("milk_bucket"), true, false,
                        price),
                Step.server("the cow's stored cooldown moved past", ctx -> {
                    final Entity cow = same.apply(ctx);
                    check(MetadataStore.has(cow, HARVEST_COOLDOWN_KEY), "the milked cow carries no harvest stamp ("
                            + HARVEST_COOLDOWN_KEY + ")");
                    MetadataStore.set(cow, HARVEST_COOLDOWN_KEY, ctx.level().getGameTime()
                            - experience().getHusbandryHarvestCooldownSeconds() * 20L - 1L);
                }),
                use("the same cow, after the cooldown", same, "bucket", Delivery.of("milk_bucket"), true, true,
                        price),
                use("goat", ctx -> spawnFront(ctx, "goat"), "bucket", Delivery.of("milk_bucket"), true, true, price),
                use("mooshroom's stew", ctx -> spawnFront(ctx, "mooshroom"), "bowl",
                        Delivery.of("mushroom_stew"), true, true, price),
                use("the same mooshroom's milk", same, "bucket", Delivery.of("milk_bucket"), true, false, price)));
    }

    /** Brush: an armadillo pays Brush with its scute; again inside the cooldown, a scute and nothing; a dispenser's
     *  brush, a scute and nothing. */
    static Scenario brush() {
        final ToIntFunction<ExperienceConfig> price = ExperienceConfig::getHusbandryBrushXp;
        return new Scenario("husbandry.xp.brush", "the same armadillo inside the cooldown, and a dispenser's brush, "
                + "pay nothing", TIMEOUT_TICKS, List.of(
                Step.server("the arena", HusbandryScenarios::arena),
                use("armadillo", ctx -> spawnFront(ctx, "armadillo"), "brush", Delivery.of("armadillo_scute"),
                        true, true, price),
                use("the same armadillo, inside the cooldown",
                        ctx -> ctx.recall("husbandry.target", LivingEntity.class), "brush",
                        Delivery.of("armadillo_scute"), true, false, price),
                dispensed("a dispenser's brush on an armadillo", ctx -> spawnAtDispenser(ctx, "armadillo"),
                        "brush", Delivery.of("armadillo_scute"))));
    }

    /**
     * Hive: a full hive pays Hive_Harvest with shears (honeycomb) and with a bottle (honey); an empty hive gives and pays
     * nothing; a dispenser's shears on a full hive drop the honeycomb and pay nothing.
     */
    static Scenario hive() {
        final ToIntFunction<ExperienceConfig> price = ExperienceConfig::getHusbandryHiveXp;
        return new Scenario("husbandry.xp.hive", "an empty hive and a dispenser's shears pay nothing", TIMEOUT_TICKS,
                List.of(
                Step.server("the arena", HusbandryScenarios::arena),
                hiveUse("a full hive, shears", BeehiveBlock.MAX_HONEY_LEVELS, "shears",
                        Delivery.of("honeycomb"), true, price),
                hiveUse("a full hive, a bottle", BeehiveBlock.MAX_HONEY_LEVELS, "glass_bottle",
                        Delivery.of("honey_bottle"), true, price),
                hiveUse("an empty hive, shears", 0, "shears", Delivery.of("honeycomb"), false, price),
                dispensedOnHive("a dispenser's shears on a full hive"),
                Step.server("the hive goes", ctx -> ctx.level().setBlockAndUpdate(hivePos(ctx),
                        Blocks.AIR.defaultBlockState()))));
    }

    // --- the cap and creative ---------------------------------------------------------------------------------------

    /**
     * The breed award cap: one more cow pair than Breed_Xp_Awards_Per_Window, all fed and bred inside one window: only
     * the cap's number of breedings pay, and only their calves pay the raise; once the window has passed, a fresh pair
     * pays again.
     */
    static Scenario breedCap() {
        final List<AgeableMob> herd = new ArrayList<>();
        final int[] window = new int[2]; // the cap, the window in ticks
        final long[] firstBred = {-1L};
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final List<Step> steps = new ArrayList<>(List.of(Step.server("the arena; one window, one herd", ctx -> {
            arena(ctx);
            herd.clear();
            window[0] = experience().getHusbandryBreedXpAwardsPerWindow();
            window[1] = experience().getHusbandryBreedXpAwardWindowSeconds() * 20;
            require(window[0] > 0 && window[1] > 0, "experience.yml switches the breed award cap off");
            BlockSweeps.levelThatHolds(ctx, PrimarySkillType.HUSBANDRY, (window[0] + 1)
                    * (Husbandry.breedXp("cow") + Husbandry.raiseXp("cow")) + 1.0F);
            Rolls.set(Rolls.Mode.OFF);
            Husbandry.freshAwardWindow(ctx);
            before.clear();
            before.putAll(ctx.skillSnapshot());
        })));
        steps.add(Step.repeat("husbandry.cap.feed", 64, () -> {
            final AgeableMob[] cow = new AgeableMob[1];
            return Step.sequence("feed a cow", List.of(
                    Step.server("a cow in front", ctx -> {
                        cow[0] = Husbandry.spawn(ctx, "cow", 1);
                        ctx.holdInMainHand(Husbandry.food("", cow[0]));
                    }),
                    Actions.interact("feed the cow", ctx -> cow[0]),
                    Step.server("into the pen", ctx -> {
                        require(((net.minecraft.world.entity.animal.Animal) cow[0]).isInLove(), "vanilla did not put "
                                + "the cow in love");
                        final int n = herd.size();
                        cow[0].snapTo(ctx.origin().getX() + 0.5D + (n % 5) * 1.2D, ctx.origin().getY(),
                                ctx.origin().getZ() + 6.5D + (n / 5) * 1.2D, 0.0F, 0.0F);
                        herd.add(cow[0]);
                        ctx.remember("husbandry.cap.fed", herd.size() >= 2 * (window[0] + 2));
                    })));
        }, ctx -> ctx.recall("husbandry.cap.fed", Boolean.class), "the herd was never fed"));
        steps.add(Step.server("feeding paid nothing; the player stands off; the herd's AI on", ctx -> {
            check(ctx.movedSince(before).isEmpty(), "feeding the herd moved " + ctx.movedSince(before));
            ctx.player().connection.teleport(ctx.origin().getX() + 0.5D, ctx.origin().getY(),
                    ctx.origin().getZ() + 0.5D - 20.0D, -90.0F, 0.0F);
            herd.forEach(cow -> cow.setNoAi(false));
            firstBred[0] = -1L;
        }));
        final String[] seen = {"never polled"};
        // 🔴 Done when no cow is left in love, not when every cow bred: a herd can strand one cow without a mate (17 of
        // 18 bred on three 26.1.x cells). The breedings are counted by the herd's calves; two pairs over the cap leave a
        // margin, and the scenario needs only more breedings than the cap.
        steps.add(Step.untilServer("the herd breeds", ctx -> {
            final long bred = herd.stream().filter(cow -> cow.getAge() > 0).count();
            if (bred > 0 && firstBred[0] < 0L) {
                firstBred[0] = ctx.level().getGameTime();
            }
            final long courting = herd.stream()
                    .filter(cow -> ((net.minecraft.world.entity.animal.Animal) cow).isInLove()).count();
            seen[0] = bred + " of " + herd.size() + " cows bred, " + courting + " still in love";
            return bred > 0 && courting == 0;
        }, 20 * 60, Verdict.Kind.INCONCLUSIVE, () -> seen[0]));
        final List<AgeableMob> calves = new ArrayList<>();
        steps.add(Step.server("score the herd", ctx -> {
            require(ctx.level().getGameTime() - firstBred[0] < window[1], "the herd took longer than one award window "
                    + "to breed, so the cap cannot be read from it");
            calves.clear();
            final AABB pen = herd.get(0).getBoundingBox();
            AABB around = pen;
            for (AgeableMob cow : herd) {
                around = around.minmax(cow.getBoundingBox());
            }
            calves.addAll(ctx.level().getEntitiesOfClass(AgeableMob.class, around.inflate(4.0D),
                    mob -> mob.isBaby() && "cow".equals(Mobs.name(mob.getType()))));
            require(calves.size() > window[0], "only " + calves.size() + " breedings, not more than the cap ("
                    + window[0] + ")");
            Husbandry.scoreSince(ctx, before, window[0] * Husbandry.breedXp("cow"), calves.size()
                    + " breedings inside one window (cap " + window[0] + ")");
            before.clear();
            before.putAll(ctx.skillSnapshot());
            calves.forEach(calf -> calf.setAge(-2));
        }));
        steps.add(Step.untilServer("every calf grows up", ctx -> calves.stream().noneMatch(AgeableMob::isBaby), 100,
                Verdict.Kind.INCONCLUSIVE));
        steps.add(Step.server("only the paid breedings' calves pay the raise", ctx -> {
            Husbandry.scoreSince(ctx, before, window[0] * Husbandry.raiseXp("cow"), "raising " + calves.size()
                    + " calves, " + window[0] + " of them from a paid breeding");
            ctx.note("cap " + window[0] + " per " + window[1] / 20 + " s: " + calves.size() + " breedings paid "
                    + window[0] + ", their calves " + window[0]);
            herd.forEach(Entity::discard);
            calves.forEach(Entity::discard);
        }));
        steps.add(Step.untilServer("the award window has passed", ctx ->
                ctx.level().getGameTime() >= firstBred[0] + window[1] + 20L, window[1] + 20 * 60,
                Verdict.Kind.INCONCLUSIVE));
        steps.add(Husbandry.scoredBreeding("cow, after the window", Husbandry.of("cow"), Husbandry.of("cow"), true,
                false));
        return new Scenario("husbandry.xp.breed_cap", "breedings past the cap, and their calves, pay nothing",
                TIMEOUT_TICKS, steps);
    }

    /** A creative breeding pays nothing (§87.A M3); the same in survival pays, which keeps it red under the control. */
    static Scenario creativePaysNothing() {
        return new Scenario("husbandry.xp.creative", "the same breeding in survival pays", TIMEOUT_TICKS, List.of(
                Step.server("the arena; creative", ctx -> {
                    arena(ctx);
                    ctx.player().setGameMode(GameType.CREATIVE);
                }),
                Step.untilClient("the client plays in CREATIVE", c -> c.minecraft().gameMode != null
                        && c.minecraft().gameMode.getPlayerMode() == GameType.CREATIVE, 100, Verdict.Kind.INCONCLUSIVE),
                Husbandry.scoredBreeding("cow, in creative", Husbandry.of("cow"), Husbandry.of("cow"), false, true),
                Step.server("back to survival", ctx -> ctx.player().setGameMode(GameType.SURVIVAL)),
                Step.untilClient("the client plays in SURVIVAL", ScenarioContext::clientInSurvival, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Husbandry.scoredBreeding("cow, in survival", Husbandry.of("cow"), Husbandry.of("cow"), true, true)));
    }

    // --- shared steps -----------------------------------------------------------------------------------------------

    /** Server thread: a fresh {@code path} in front of the player (no AI, kept loaded), remembered as the target. */
    private static LivingEntity spawnFront(ScenarioContext ctx, String path) {
        Husbandry.home(ctx);
        Mobs.clear(ctx);
        return Mobs.spawn(ctx, Mobs.type(path), EntitySpawnReason.NATURAL);
    }

    /**
     * One right-click on a creature with {@code held}: {@code delivers} says whether vanilla must hand over one of
     * {@code delivered} (counted on the ground nearby and in the inventory), else nothing may arrive (it refused), an
     * INCONCLUSIVE either way, since that is vanilla's part; and
     * Husbandry gains {@code price} x modifiers when {@code pays}, else nothing. Nothing else may move.
     */
    private static Step use(String name, Function<ScenarioContext, LivingEntity> target, String held,
            Delivery delivered, boolean delivers, boolean pays, ToIntFunction<ExperienceConfig> price) {
        final LivingEntity[] creature = new LivingEntity[1];
        final int[] count = new int[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return Step.sequence(name, List.of(
                Step.server("the " + name + ", " + held + " in hand, rolls OFF", ctx -> {
                    creature[0] = target.apply(ctx);
                    ctx.remember("husbandry.target", creature[0]);
                    BlockSweeps.levelThatHolds(ctx, PrimarySkillType.HUSBANDRY,
                            Husbandry.flatXp(price.applyAsInt(experience())) + 1.0F);
                    ctx.holdInMainHand(new ItemStack(item(held)));
                    count[0] = delivered(ctx, delivered);
                    Rolls.set(Rolls.Mode.OFF);
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                }),
                Actions.interact("right-click the " + name, ctx -> creature[0]),
                Step.server("score the " + name, ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    final int now = delivered(ctx, delivered);
                    require(delivers == now > count[0], "vanilla " + (now > count[0] ? "handed over " : "did not hand "
                            + "over ") + delivered + " for the " + name + " [" + diagnose(ctx, creature[0], before)
                            + "]");
                    Husbandry.scoreSince(ctx, before, pays ? Husbandry.flatXp(price.applyAsInt(experience())) : 0.0F,
                            "the " + name);
                    ctx.note(name + ": paid " + (pays ? Husbandry.flatXp(price.applyAsInt(experience())) : 0.0F));
                })));
    }

    /**
     * Server thread: what the world shows after a harvest that did not deliver as expected (TODO.md §87.C5b, the Forge
     * 26.1.x mooshroom): the creature's state, every item entity near the arena, the held item, what Husbandry gained.
     */
    private static String diagnose(ScenarioContext ctx, LivingEntity creature, Map<PrimarySkillType, String> before) {
        final List<String> items = new ArrayList<>();
        for (ItemEntity entity : ctx.level().getEntitiesOfClass(ItemEntity.class,
                new AABB(Vec3.atCenterOf(ctx.origin()), Vec3.atCenterOf(ctx.origin())).inflate(24.0D))) {
            items.add(entity.getItem() + " at " + entity.blockPosition());
        }
        final List<String> near = new ArrayList<>();
        for (LivingEntity living : ctx.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(Vec3.atCenterOf(ctx.origin()), Vec3.atCenterOf(ctx.origin())).inflate(8.0D),
                living -> living != ctx.player())) {
            near.add(Mobs.name(living.getType()));
        }
        return "creature " + Mobs.name(creature.getType()) + (creature.isRemoved() ? " REMOVED " + creature.getRemovalReason()
                : " alive") + "; creatures near " + near + "; items near " + items + "; held " + ctx.mainHand()
                + "; Husbandry gained " + (ctx.xp(PrimarySkillType.HUSBANDRY) - Husbandry.xpIn(before))
                + "; moved " + ctx.movedSince(before);
    }

    /** Server thread: how many of {@code what} lie on the ground near the arena or sit in the player's inventory. */
    private static int delivered(ScenarioContext ctx, Delivery what) {
        int total = 0;
        for (ItemEntity entity : ctx.level().getEntitiesOfClass(ItemEntity.class,
                new AABB(Vec3.atCenterOf(ctx.origin()), Vec3.atCenterOf(ctx.origin())).inflate(12.0D))) {
            if (what.test().test(entity.getItem())) {
                total += entity.getItem().getCount();
            }
        }
        final Inventory inventory = ctx.player().getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (what.test().test(inventory.getItem(slot))) {
                total += inventory.getItem(slot).getCount();
            }
        }
        return total;
    }

    /** The dispenser: two blocks to the player's side, facing +x at the block where its target stands. */
    private static BlockPos dispenserPos(ScenarioContext ctx) {
        return ctx.at(2, 0, 3);
    }

    private static LivingEntity spawnAtDispenser(ScenarioContext ctx, String path) {
        Husbandry.home(ctx);
        Mobs.clear(ctx);
        final LivingEntity living = Mobs.spawn(ctx, Mobs.type(path), EntitySpawnReason.NATURAL);
        final BlockPos front = dispenserPos(ctx).east();
        living.snapTo(front.getX() + 0.5D, front.getY(), front.getZ() + 0.5D, 90.0F, 0.0F);
        return living;
    }

    /**
     * Vanilla's automation, a harvest verb's converse (call 5): a dispenser holding {@code tool}, facing {@code
     * target}'s block, powered by a redstone block above it. Vanilla must deliver one of {@code delivered}, and
     * Husbandry must gain nothing.
     */
    private static Step dispensed(String name, Function<ScenarioContext, LivingEntity> target, String tool,
            Delivery delivered) {
        final int[] count = new int[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return Step.sequence(name, List.of(
                Step.server("a dispenser with " + tool + ", its target in front", ctx -> {
                    target.apply(ctx);
                    placeDispenser(ctx, tool);
                    count[0] = delivered(ctx, delivered);
                    Rolls.set(Rolls.Mode.OFF);
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                }),
                Step.server("power it", ctx -> ctx.place(dispenserPos(ctx).above(),
                        Blocks.REDSTONE_BLOCK.defaultBlockState())),
                Step.untilServer("the dispenser delivers", ctx -> delivered(ctx, delivered) > count[0],
                        DISPENSE_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE),
                Step.server("score " + name, ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    Husbandry.scoreSince(ctx, before, 0.0F, name);
                    removeDispenser(ctx);
                    Mobs.clear(ctx);
                    ctx.note(name + ": delivered, paid 0");
                })));
    }

    private static void placeDispenser(ScenarioContext ctx, String tool) {
        ctx.place(dispenserPos(ctx), Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING,
                Direction.EAST));
        require(ctx.level().getBlockEntity(dispenserPos(ctx)) instanceof DispenserBlockEntity,
                "the dispenser has no block entity");
        ((DispenserBlockEntity) ctx.level().getBlockEntity(dispenserPos(ctx))).setItem(0, new ItemStack(item(tool)));
    }

    private static void removeDispenser(ScenarioContext ctx) {
        ctx.level().setBlockAndUpdate(dispenserPos(ctx).above(), Blocks.AIR.defaultBlockState());
        ctx.level().setBlockAndUpdate(dispenserPos(ctx), Blocks.AIR.defaultBlockState());
    }

    private static BlockPos hivePos(ScenarioContext ctx) {
        return ctx.at(2, 0, 0);
    }

    /** A hive at {@code honey} in front of the player, used with {@code held} through a use-on packet. */
    private static Step hiveUse(String name, int honey, String held, Delivery delivered, boolean pays,
            ToIntFunction<ExperienceConfig> price) {
        final int[] count = new int[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return Step.sequence(name, List.of(
                Step.server(name + ", " + held + " in hand, rolls OFF", ctx -> {
                    Husbandry.home(ctx);
                    Mobs.clear(ctx);
                    ctx.place(hivePos(ctx), Blocks.BEEHIVE.defaultBlockState()
                            .setValue(BeehiveBlock.FACING, Direction.WEST).setValue(BeehiveBlock.HONEY_LEVEL, honey));
                    BlockSweeps.levelThatHolds(ctx, PrimarySkillType.HUSBANDRY,
                            Husbandry.flatXp(price.applyAsInt(experience())) + 1.0F);
                    ctx.holdInMainHand(new ItemStack(item(held)));
                    count[0] = delivered(ctx, delivered);
                    Rolls.set(Rolls.Mode.OFF);
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                }),
                Actions.useItemOn("use " + held + " on the hive", HusbandryScenarios::hivePos, Direction.WEST),
                Step.server("score " + name, ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    final int now = delivered(ctx, delivered);
                    require(pays == now > count[0], "vanilla " + (now > count[0] ? "handed over " : "did not hand "
                            + "over ") + delivered + " for " + name);
                    final float expected = pays ? Husbandry.flatXp(price.applyAsInt(experience())) : 0.0F;
                    Husbandry.scoreSince(ctx, before, expected, name);
                    ctx.note(name + ": paid " + expected);
                })));
    }

    private static Step dispensedOnHive(String name) {
        final int[] count = new int[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        return Step.sequence(name, List.of(
                Step.server("a full hive, a dispenser with shears facing it", ctx -> {
                    Mobs.clear(ctx);
                    ctx.place(dispenserPos(ctx).east(), Blocks.BEEHIVE.defaultBlockState()
                            .setValue(BeehiveBlock.FACING, Direction.WEST)
                            .setValue(BeehiveBlock.HONEY_LEVEL, BeehiveBlock.MAX_HONEY_LEVELS));
                    placeDispenser(ctx, "shears");
                    count[0] = delivered(ctx, Delivery.of("honeycomb"));
                    Rolls.set(Rolls.Mode.OFF);
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                }),
                Step.server("power it", ctx -> ctx.place(dispenserPos(ctx).above(),
                        Blocks.REDSTONE_BLOCK.defaultBlockState())),
                Step.untilServer("the dispenser harvests the hive", ctx ->
                        delivered(ctx, Delivery.of("honeycomb")) > count[0], DISPENSE_TIMEOUT_TICKS,
                        Verdict.Kind.INCONCLUSIVE),
                Step.server("score " + name, ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    Husbandry.scoreSince(ctx, before, 0.0F, name);
                    removeDispenser(ctx);
                    ctx.level().setBlockAndUpdate(dispenserPos(ctx).east(), Blocks.AIR.defaultBlockState());
                    ctx.note(name + ": delivered, paid 0");
                })));
    }

    /** Server thread: the item with id {@code path}. */
    private static Item item(String path) {
        return BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(path))
                .orElseThrow(() -> new Verdict.Inconclusive("this Minecraft registers no item " + path));
    }

    /** Server thread: names the Forge 26.1.x shears duplication ({@link #MOOSHROOM}) when this loader showed it. */
    private static void noteForgeShearsDupe(ScenarioContext ctx) {
        int shears = 0;
        for (ItemEntity entity : ctx.level().getEntitiesOfClass(ItemEntity.class,
                new AABB(Vec3.atCenterOf(ctx.origin()), Vec3.atCenterOf(ctx.origin())).inflate(12.0D))) {
            if (entity.getItem().is(Items.SHEARS)) {
                shears += entity.getItem().getCount();
            }
        }
        if (shears > 0) {
            ctx.note("mooshroom: the loader dropped " + shears + " shears and no mushrooms (Forge 26.1.x's "
                    + "shearInternal bug)");
        }
    }

    @SafeVarargs
    private static List<Step> concat(List<Step>... parts) {
        final List<Step> all = new ArrayList<>();
        for (List<Step> part : parts) {
            all.addAll(part);
        }
        return all;
    }
}
