package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.mixin.HusbandryManagerProbeAccessor;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.panda.Panda;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * How vanilla lets a player breed each animal (TODO.md §87.C5b, C5b-M2, measured from the bytecode of all five 26.x
 * versions), the priced rows it never breeds (C5b-M3), and the scored steps the Husbandry scenarios share: one breeding
 * through real interact packets, the child it made raised to adulthood, a baby fed. Every price is read from
 * experience.yml at run time and scaled by Husbandry's and the global modifier, never taken from mcMMO's manager.
 */
final class Husbandry {

    /** What a species needs before a player can breed it (C5b-M2). */
    enum Setup {
        NONE,
        /** {@code TamableAnimal}: a wolf, a cat or a nautilus only breeds tamed. Tamed with {@code setTame}, which
         *  vanilla's taming paths call and mcMMO's Taming hook does not, so taming it here pays no Taming XP. */
        TAME,
        /** The horse family's {@code canParent} needs {@code isTamed} (a camel's is a constant true). */
        TAME_HORSE,
        /** A hoglin in the overworld turns into a zoglin after 15 s unless immune. */
        HOGLIN,
        /** {@code PandaBreedGoal.canFindBamboo}: a bamboo block within 8 blocks across and 3 up. */
        PANDA
    }

    /**
     * One breedable animal: {@code food} is empty for "the first item its own {@code isFood} accepts", or
     * {@code item:<id>} for the species whose love comes from {@code handleEating} with a particular item (golden
     * carrots for horses, hay for llamas); {@code laysEggs} for the three that bear no child at the breeding.
     */
    record Route(String path, String food, Setup setup, boolean laysEggs) {
    }

    static final List<Route> ROUTES = List.of(
            route("chicken"), route("cow"), route("sheep"), route("pig"), route("goat"), route("rabbit"),
            new Route("wolf", "", Setup.TAME, false), new Route("cat", "", Setup.TAME, false), route("ocelot"),
            route("mooshroom"), route("bee"), new Route("turtle", "", Setup.NONE, true),
            new Route("frog", "", Setup.NONE, true), route("armadillo"), route("fox"),
            new Route("llama", "item:hay_block", Setup.TAME_HORSE, false),
            new Route("trader_llama", "item:hay_block", Setup.TAME_HORSE, false),
            new Route("hoglin", "", Setup.HOGLIN, false), route("strider"), route("axolotl"),
            new Route("panda", "", Setup.PANDA, false), route("camel"),
            new Route("horse", "item:golden_carrot", Setup.TAME_HORSE, false),
            new Route("donkey", "item:golden_carrot", Setup.TAME_HORSE, false),
            new Route("nautilus", "", Setup.TAME, false), new Route("sniffer", "", Setup.NONE, true));

    /**
     * Priced rows vanilla never breeds, each with the measured reason (C5b-M3). Only these may be skipped: a priced
     * row with no route that is not here FAILS, so a row added later cannot be skipped silently.
     */
    static final Map<String, String> NEVER_BRED = Map.of(
            "happy_ghast", "HappyGhast.canFallInLove is a constant false on every 26.x version; its row pays the raise "
                    + "of a ghastling hatched from a placed dried ghast (husbandry.xp.raise.ghastling)",
            "mule", "AbstractHorse.canMate is a constant false and Mule does not override it; its row pays the raise "
                    + "of a horse x donkey foal (the mule foal item)");

    /** The sweep item that breeds a horse with a donkey for a mule foal. */
    static final String MULE_FOAL = "mule foal (horse x donkey)";

    /** How long a fed pair gets to breed once its AI is on. */
    private static final int BREED_TIMEOUT_TICKS = 20 * 60;
    /** How long a child set a tick from adulthood gets to grow up. */
    private static final int GROW_TIMEOUT_TICKS = 100;
    /** Where the player waits while a pair breeds: an untrusting ocelot and a fox flee a player within 16 blocks. */
    private static final int STAND_OFF = 20;
    /** Air between the player's side and a creature's near side: inside interaction range. */
    private static final double GAP = 1.0D;

    private Husbandry() {
    }

    private static Route route(String path) {
        return new Route(path, "", Setup.NONE, false);
    }

    static Route of(String path) {
        return ROUTES.stream().filter(r -> r.path().equals(path)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no measured breeding route for " + path));
    }

    static boolean hasRoute(String path) {
        return ROUTES.stream().anyMatch(r -> r.path().equals(path));
    }

    private static ExperienceConfig experience() {
        return McMMOMod.getExperienceConfig();
    }

    /** The Animal_Breeding row for {@code path}: 0 when there is none. */
    static int breedRow(String path) {
        return experience().getHusbandryBreedXp(Mobs.configKey(Mobs.type(path)));
    }

    /** What breeding a {@code path} pays, after the modifiers. */
    static float breedXp(String path) {
        return BlockSweeps.scaledXp(PrimarySkillType.HUSBANDRY, breedRow(path));
    }

    /** What raising a bred {@code path} pays: its breed row x Raise_Multiplier, after the modifiers. */
    static float raiseXp(String path) {
        return BlockSweeps.scaledXp(PrimarySkillType.HUSBANDRY,
                (float) breedRow(path) * (float) Math.max(0.0D, experience().getHusbandryRaiseMultiplier()));
    }

    /** The most any priced child's raise pays: a level bound before the child's species is known. */
    static float mostARaisePays() {
        float most = 0.0F;
        for (String path : pricedPaths()) {
            most = Math.max(most, raiseXp(path));
        }
        return most;
    }

    static float flatXp(int raw) {
        return BlockSweeps.scaledXp(PrimarySkillType.HUSBANDRY, Math.max(0, raw));
    }

    /** Every priced row's entity, in id order: the sweep's items, read from the config. */
    static List<String> pricedPaths() {
        final TreeSet<String> paths = new TreeSet<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (experience().getHusbandryBreedXp(Mobs.configKey(type)) > 0) {
                paths.add(Mobs.name(type));
            }
        }
        return List.copyOf(paths);
    }

    /** Server thread: the award window opens fresh at the next breeding (C5b-M8; the cap has its own scenario). */
    static void freshAwardWindow(ScenarioContext ctx) {
        ((HusbandryManagerProbeAccessor) ctx.mmo().getHusbandryManager()).mcmmoScenario$setBreedWindowOpen(false);
    }

    // --- creatures --------------------------------------------------------------------------------------------------

    /**
     * Server thread: a fresh {@code path} at {@code side} of the player (+1 in front, -1 behind), its near side
     * {@link #GAP} away, with no AI and kept loaded. A creature vanilla will not create in peaceful (a hoglin) raises the
     * difficulty to easy first ({@link #peaceful} puts it back). One that still cannot be created is INCONCLUSIVE, never
     * a skip: every caller sweeps priced rows, and a skipped priced row is a row nobody checked.
     */
    static AgeableMob spawn(ScenarioContext ctx, String path, int side) {
        final EntityType<?> type = Mobs.type(path);
        if (!type.isAllowedInPeaceful()) {
            ctx.server().setDifficulty(Difficulty.EASY, true);
        }
        final Entity entity = type.create(ctx.level(), EntitySpawnReason.NATURAL);
        require(entity instanceof AgeableMob, "this world creates no ageable " + path + " (difficulty "
                + ctx.level().getDifficulty() + ")");
        final AgeableMob mob = (AgeableMob) entity;
        mob.setNoAi(true);
        mob.setPersistenceRequired();
        final double x = ctx.origin().getX() + 0.5D
                + side * (ctx.player().getBbWidth() / 2.0D + GAP + mob.getBbWidth() / 2.0D);
        mob.snapTo(x, ctx.origin().getY(), ctx.origin().getZ() + 0.5D, side > 0 ? 90.0F : -90.0F, 0.0F);
        // 🔴 Finalized as every animal in a world is (TODO.md §87.C5b): vanilla's breeding reads state only
        // finalizeSpawn sets. A llama's strength stays 0 without it, and Llama.getBreedOffspring's nextInt(0) crashed
        // the server mid-sweep. Mobs.spawn skips it on purpose for combat (no armour, no jockey); here the two things it
        // may add that a breeding does not want are undone: a rider (a strider jockey), and a baby (null group data
        // makes the first of a group an adult, asserted).
        mob.finalizeSpawn(ctx.level(), ctx.level().getCurrentDifficultyAt(mob.blockPosition()),
                EntitySpawnReason.NATURAL, null);
        for (Entity rider : List.copyOf(mob.getPassengers())) {
            rider.stopRiding();
            rider.discard();
        }
        // finalizeSpawn may roll a baby (a hoglin, 1 in 5, measured on 13 of 21 grid cells): the scenario wants an adult.
        if (mob.isBaby()) {
            mob.setAge(0);
        }
        require(ctx.level().addFreshEntity(mob), "the world refused to add " + path);
        return mob;
    }

    /** Server thread: what {@code setup} needs, then full health (a hurt tamed wolf eats to heal, not to breed). */
    static void prepare(ScenarioContext ctx, AgeableMob mob, Setup setup) {
        switch (setup) {
            case TAME -> {
                require(mob instanceof TamableAnimal, "a " + Mobs.name(mob.getType()) + " is not tameable here");
                final TamableAnimal pet = (TamableAnimal) mob;
                pet.setTame(true, true);
                pet.setOwner(ctx.player());
            }
            case TAME_HORSE -> {
                require(mob instanceof AbstractHorse, "a " + Mobs.name(mob.getType()) + " is not an AbstractHorse here");
                ((AbstractHorse) mob).setTamed(true);
            }
            case HOGLIN -> {
                require(mob instanceof Hoglin, "a hoglin is not a Hoglin here");
                ((Hoglin) mob).setImmuneToZombification(true);
            }
            case PANDA -> {
                require(mob instanceof Panda, "a panda is not a Panda here");
                // finalizeSpawn rolls genes, and a lazy panda barely walks: NORMAL, as most wild pandas are.
                ((Panda) mob).setMainGene(Panda.Gene.NORMAL);
                ((Panda) mob).setHiddenGene(Panda.Gene.NORMAL);
                ctx.level().setBlockAndUpdate(bamboo(ctx), Blocks.BAMBOO.defaultBlockState());
            }
            case NONE -> {
            }
        }
        mob.setHealth(mob.getMaxHealth());
    }

    /** Server thread: back to the peaceful world every scenario starts in (§87.B: a slime killed the player). */
    static void peaceful(ScenarioContext ctx) {
        ctx.server().setDifficulty(Difficulty.PEACEFUL, true);
    }

    private static BlockPos bamboo(ScenarioContext ctx) {
        return ctx.at(0, 0, 3);
    }

    /**
     * Server thread: one stack of what {@code mob} eats: the route's item, else the first item in the registry its own
     * {@code isFood} accepts (read from the creature itself, so a nautilus tamed or not, a baby or not, gets the food
     * vanilla means for it).
     */
    static ItemStack food(String foodSpec, AgeableMob mob) {
        if (foodSpec.startsWith("item:")) {
            final Identifier id = Identifier.withDefaultNamespace(foodSpec.substring(5));
            final Item item = BuiltInRegistries.ITEM.getOptional(id)
                    .orElseThrow(() -> new Verdict.Inconclusive("this Minecraft registers no item " + id));
            return new ItemStack(item, 64);
        }
        require(mob instanceof Animal, "a " + Mobs.name(mob.getType()) + " has no isFood and no measured food");
        for (Item item : BuiltInRegistries.ITEM) {
            final ItemStack stack = new ItemStack(item, 64);
            if (((Animal) mob).isFood(stack)) {
                return stack;
            }
        }
        throw new Verdict.Inconclusive("no item is food for a " + Mobs.name(mob.getType()) + " here");
    }

    /** Server thread: off any mount, back on the arena's spot facing +x (the client confirms before the next step). */
    static void home(ScenarioContext ctx) {
        Taming.home(ctx);
    }

    // --- one scored breeding ----------------------------------------------------------------------------------------

    /**
     * One scored breeding and raise: a fresh {@code a} in front of the player and a fresh {@code b} behind, Husbandry
     * where the gains cannot complete a level, every roll OFF, the award window fresh. Both are fed through interact
     * packets with their AI off (vanilla puts each in love), the player steps {@link #STAND_OFF} blocks away and their
     * AI goes on. {@code freshWindow} opens a fresh award window first; only the cap's own scenario leaves it. When both carry vanilla's post-breeding age, Husbandry must have gained {@code a}'s row x modifiers
     * once ({@code pays}) or nothing, and nothing else may have moved. Then the child that breeding made (none for an
     * egg layer) is set one tick from adulthood: vanilla's own ageing grows it up through {@code setAge}, and Husbandry
     * gains the child's row x Raise_Multiplier when the breeding paid, else nothing; a second crossing of the same child
     * pays nothing.
     */
    static Step scoredBreeding(String name, Route a, Route b, boolean pays, boolean freshWindow) {
        final AgeableMob[] pair = new AgeableMob[2];
        final AgeableMob[] child = new AgeableMob[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final float[] expected = new float[1];
        final List<Step> steps = new ArrayList<>(List.of(
                Step.server("a fresh " + name + " pair, Husbandry levelled, rolls OFF", ctx -> {
                    home(ctx);
                    Mobs.clear(ctx);
                    require(breedRow(a.path()) == breedRow(b.path()), "the two parents price the breeding "
                            + "differently, and which one vanilla credits is its own choice");
                    expected[0] = pays ? breedXp(a.path()) : 0.0F;
                    BlockSweeps.levelThatHolds(ctx, PrimarySkillType.HUSBANDRY,
                            breedXp(a.path()) + mostARaisePays() + 1.0F);
                    pair[0] = spawn(ctx, a.path(), 1);
                    pair[1] = spawn(ctx, b.path(), -1);
                    prepare(ctx, pair[0], a.setup());
                    prepare(ctx, pair[1], b.setup());
                    Rolls.set(Rolls.Mode.OFF);
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                }),
                feed("feed the " + a.path(), a, pair, 0),
                feed("feed the " + b.path(), b, pair, 1),
                Step.server("feeding paid nothing; the player stands off; their AI on", ctx -> {
                    check(ctx.movedSince(before).isEmpty(), "feeding two adults moved " + ctx.movedSince(before));
                    if (freshWindow) {
                        freshAwardWindow(ctx);
                    }
                    // A tamed pair follows its owner (a wolf teleports to one 12 blocks off), so standing off pulled
                    // the cats, wolves and nautiluses apart until their love ran out (§87.C5b shakeout): they breed
                    // with the player at home. Only the shy, untamed ones need the distance.
                    if (a.setup() != Setup.TAME) {
                        ctx.player().connection.teleport(ctx.origin().getX() + 0.5D, ctx.origin().getY(),
                                ctx.origin().getZ() + 0.5D - STAND_OFF, -90.0F, 0.0F);
                    }
                    // Side by side, so no pair walks across the player (a nautilus barely moves on land, and a pair
                    // 3.5 blocks apart with the player between them never met, §87.C5b shakeout).
                    pair[1].snapTo(pair[0].getX(), pair[0].getY(), pair[0].getZ()
                            + (pair[0].getBbWidth() + pair[1].getBbWidth()) / 2.0D + 0.3D, 0.0F, 0.0F);
                    pair[0].setNoAi(false);
                    pair[1].setNoAi(false);
                }),
                bred(name, pair),
                Step.server("score the breeding", ctx -> {
                    final float gained = ctx.xp(PrimarySkillType.HUSBANDRY) - xpIn(before);
                    final List<String> others = othersMoved(ctx, before);
                    check(others.isEmpty(), "breeding the " + name + " moved " + others);
                    check(Math.abs(gained - expected[0]) < 0.001F, "Husbandry gained " + gained + " for breeding the "
                            + name + "; its row (" + breedRow(a.path()) + ") " + (pays ? "pays " + expected[0]
                            : "must pay nothing here"));
                    final List<AgeableMob> young = newborns(ctx, pair);
                    if (a.laysEggs()) {
                        check(young.isEmpty(), "an egg layer bore " + young.size() + " child(ren) at the breeding");
                    } else {
                        check(young.size() == 1, "the breeding made " + young.size() + " children, not one (Twins "
                                + "is OFF)");
                        child[0] = young.get(0);
                    }
                    ctx.note(name + ": bred, paid " + gained);
                })));
        if (!a.laysEggs()) {
            steps.addAll(raise(name, child, pays));
        }
        steps.add(Step.server("clear the pen", ctx -> {
            for (AgeableMob mob : new AgeableMob[] {pair[0], pair[1], child[0]}) {
                if (mob != null) {
                    mob.discard();
                }
            }
            if (a.setup() == Setup.PANDA) {
                ctx.level().setBlockAndUpdate(bamboo(ctx), Blocks.AIR.defaultBlockState());
            }
            peaceful(ctx);
            home(ctx);
            Rolls.set(Rolls.Mode.NATURAL);
        }));
        steps.add(Step.untilClient("the client is back at the arena", ScenarioContext::clientAtOrigin, 100,
                Verdict.Kind.INCONCLUSIVE));
        return Step.sequence(name, steps);
    }

    /** Hold {@code route}'s food for {@code pair[index]}, right-click it, and see vanilla put it in love. */
    private static Step feed(String what, Route route, AgeableMob[] pair, int index) {
        return Step.sequence(what, List.of(
                Step.server("hold its food", ctx -> ctx.holdInMainHand(food(route.food(), pair[index]))),
                Actions.interact(what, ctx -> pair[index]),
                Step.server("vanilla put it in love", ctx -> require(((Animal) pair[index]).isInLove(),
                        "vanilla did not put the " + route.path() + " in love with " + ctx.mainHand()))));
    }

    /** Both parents carry vanilla's post-breeding age: the breeding happened (whatever mcMMO did about it). */
    static Step bred(String name, AgeableMob[] pair) {
        final String[] seen = {"never polled"};
        return Step.untilServer("the " + name + " pair breeds", ctx -> {
            seen[0] = "ages " + pair[0].getAge() + " / " + pair[1].getAge() + ", in love "
                    + ((Animal) pair[0]).isInLove() + " / " + ((Animal) pair[1]).isInLove() + ", "
                    + String.format("%.1f", pair[0].distanceTo(pair[1])) + " blocks apart";
            return pair[0].getAge() > 0 && pair[1].getAge() > 0;
        }, BREED_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE, () -> seen[0]);
    }

    /** Server thread: the babies within 16 blocks of the pair that are neither parent. */
    static List<AgeableMob> newborns(ScenarioContext ctx, AgeableMob[] pair) {
        final AABB box = pair[0].getBoundingBox().minmax(pair[1].getBoundingBox()).inflate(16.0D);
        return ctx.level().getEntitiesOfClass(AgeableMob.class, box,
                mob -> mob.isBaby() && mob != pair[0] && mob != pair[1]);
    }

    /**
     * The child grown up twice: the first crossing pays the child's row x Raise_Multiplier when its breeding paid, the
     * second pays nothing. Vanilla's own {@code aiStep} ages it the last tick, so the crossing runs through
     * {@code setAge} as a natural one does.
     */
    static List<Step> raise(String name, AgeableMob[] child, boolean pays) {
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final float[] expected = new float[1];
        final List<Step> steps = new ArrayList<>();
        for (int round = 1; round <= 2; round++) {
            final int crossing = round;
            final boolean first = crossing == 1;
            steps.add(Step.server("the " + name + " child, a tick from adulthood (crossing " + crossing + ")", ctx -> {
                require(child[0] != null && child[0].isAlive(), "the child is gone");
                expected[0] = first && pays ? raiseXp(Mobs.name(child[0].getType())) : 0.0F;
                before.clear();
                before.putAll(ctx.skillSnapshot());
                child[0].setAge(-2);
            }));
            steps.add(Step.untilServer("the child grows up", ctx -> !child[0].isBaby(), GROW_TIMEOUT_TICKS,
                    Verdict.Kind.INCONCLUSIVE, () -> "age " + child[0].getAge()));
            steps.add(Step.server("score the raise (crossing " + crossing + ")", ctx -> {
                final float gained = ctx.xp(PrimarySkillType.HUSBANDRY) - xpIn(before);
                final List<String> others = othersMoved(ctx, before);
                check(others.isEmpty(), "raising the " + name + " child moved " + others);
                check(Math.abs(gained - expected[0]) < 0.001F, "Husbandry gained " + gained + " when the "
                        + Mobs.name(child[0].getType()) + " child grew up" + (first ? "" : " a second time")
                        + "; it must pay " + expected[0]);
                if (first) {
                    ctx.note(name + ": " + Mobs.name(child[0].getType()) + " child raised, paid " + gained);
                }
            }));
        }
        return steps;
    }

    // --- shared arithmetic ------------------------------------------------------------------------------------------

    /** Husbandry's raw XP in a snapshot ({@code "level:xp"}). */
    static float xpIn(Map<PrimarySkillType, String> snapshot) {
        final String entry = snapshot.get(PrimarySkillType.HUSBANDRY);
        return Float.parseFloat(entry.substring(entry.indexOf(':') + 1));
    }

    /** The skills other than Husbandry that moved since {@code before}. */
    static List<String> othersMoved(ScenarioContext ctx, Map<PrimarySkillType, String> before) {
        return ctx.movedSince(before).stream().filter(line -> !line.startsWith(PrimarySkillType.HUSBANDRY + " "))
                .toList();
    }

    /** Husbandry gained exactly {@code expected} since {@code before} and nothing else moved. */
    static void scoreSince(ScenarioContext ctx, Map<PrimarySkillType, String> before, float expected, String what) {
        final float gained = ctx.xp(PrimarySkillType.HUSBANDRY) - xpIn(before);
        final List<String> others = othersMoved(ctx, before);
        check(others.isEmpty(), what + " moved " + others);
        check(Math.abs(gained - expected) < 0.001F, "Husbandry gained " + gained + " for " + what + "; it must pay "
                + expected);
    }
}
