package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.levelThatHolds;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.scaledXp;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * How vanilla lets a player tame each creature (TODO.md §87.C5a, C5-M1, measured from the bytecode of all five 26.x
 * versions), the rows it never can (C5-M2), and one scored tame through real interact packets. Taming XP is legacy's
 * {@code Experience_Values.Taming.Animal_Taming} row for the creature, paid once when it becomes the player's, after
 * Taming's and the global modifier.
 */
final class Taming {

    /** Vanilla's two taming methods (C5-M1): a feed with a 1-in-N roll, or a ride until the horse's temper roll. */
    enum Route { FEED, RIDE }

    /**
     * One tameable creature. {@code food} is an item tag path ({@code cat_food}) or, prefixed {@code item:}, one item
     * (the wolf's bone); {@code feeds} is how many feeds vanilla's 1-in-3 (a parrot's 1-in-10) roll gets: 40 and 150
     * leave a creature untamed with odds below 10⁻⁶, reported INCONCLUSIVE, never a verdict.
     */
    record Tameable(String path, Route route, String food, int feeds) {
    }

    /** Every creature vanilla tames to a player (C5-M1), with or without an Animal_Taming row. */
    static final List<Tameable> TAMEABLE = List.of(
            new Tameable("wolf", Route.FEED, "item:bone", 40),
            new Tameable("cat", Route.FEED, "cat_food", 40),
            new Tameable("parrot", Route.FEED, "parrot_food", 150),
            new Tameable("nautilus", Route.FEED, "nautilus_taming_items", 40),
            new Tameable("zombie_nautilus", Route.FEED, "nautilus_taming_items", 40),
            new Tameable("horse", Route.RIDE, "", 0),
            new Tameable("donkey", Route.RIDE, "", 0),
            new Tameable("mule", Route.RIDE, "", 0),
            new Tameable("zombie_horse", Route.RIDE, "", 0),
            new Tameable("llama", Route.RIDE, "", 0),
            new Tameable("trader_llama", Route.RIDE, "", 0));

    /**
     * Rows vanilla can never pay, each with the measured reason (C5-M2). Only these may be skipped: a row with no
     * route that is not here FAILS, so a row added later cannot be skipped silently.
     */
    static final Map<String, String> NEVER_TAMED = Map.ofEntries(
            Map.entry("camel", "Camel.registerGoals drops the horse family's taming goal: ridden untamed, never tamed"),
            Map.entry("camel_husk", "a Camel: ridden untamed, never tamed"),
            Map.entry("skeleton_horse", "SkeletonHorse refuses a rider while untamed; a trap's horses are created "
                    + "tamed"),
            Map.entry("sniffer", "vanilla has no taming for a sniffer"),
            Map.entry("ocelot", "an ocelot's trust is not taming (no tame call)"),
            Map.entry("fox", "a fox's trust is not taming (no tame call)"),
            Map.entry("panda", "vanilla has no taming for a panda"),
            Map.entry("bee", "vanilla has no taming for a bee"),
            Map.entry("goat", "vanilla has no taming for a goat"),
            Map.entry("axolotl", "vanilla has no taming for an axolotl"),
            Map.entry("frog", "vanilla has no taming for a frog"));

    /** The ride route waits this long for the goal's 1-in-~50 check to fire with the temper at its maximum. */
    private static final int RIDE_TIMEOUT_TICKS = 20 * 60;
    /** A thrown rider (it should not happen at the maximum temper) remounts at most this many times. */
    private static final int RIDES = 3;

    private Taming() {
    }

    /** The Animal_Taming row for {@code path}: 0 when there is none. */
    static int row(String path) {
        return McMMOMod.getExperienceConfig().getTamingXP(Mobs.configKey(Mobs.type(path)));
    }

    /** Server thread: one of the creature's taming items, from its item tag (resolved here, never a literal list). */
    static ItemStack food(Tameable tameable) {
        if (tameable.route() == Route.RIDE) {
            return ItemStack.EMPTY;
        }
        if (tameable.food().startsWith("item:")) {
            final Identifier id = Identifier.withDefaultNamespace(tameable.food().substring(5));
            final Item item = BuiltInRegistries.ITEM.getOptional(id).orElseThrow(
                    () -> new Verdict.Inconclusive("this Minecraft registers no item " + id));
            return new ItemStack(item, 64);
        }
        final TagKey<Item> tag = TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace(tameable.food()));
        for (Item item : BuiltInRegistries.ITEM) {
            final ItemStack stack = new ItemStack(item, 64);
            if (stack.is(tag)) {
                return stack;
            }
        }
        throw new Verdict.Inconclusive("the item tag #" + tameable.food() + " holds no item here");
    }

    static boolean ownedBy(LivingEntity creature, LivingEntity player) {
        return creature instanceof OwnableEntity pet && pet.getOwner() == player;
    }

    /**
     * One scored tame: {@code make} the creature in front of the player, Taming where the gain cannot complete a
     * level, every roll OFF, then tame it by {@code how}'s route through interact packets. Every failed feed (and a
     * thrown rider) must move no skill at all; when it tames, Taming gains the row x modifiers if {@code pays}, else
     * nothing, and nothing else moves. Vanilla must have tamed it to the player, or nothing was measured.
     */
    static Step scoredTame(String name, Tameable how, Function<ScenarioContext, LivingEntity> make, boolean pays) {
        final String key = "tame." + name;
        final LivingEntity[] creature = new LivingEntity[1];
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final float[] expected = new float[1];
        final Step attempts = how.route() == Route.FEED
                ? Step.repeat(key, how.feeds(), () -> Step.sequence("feed", List.of(
                        Actions.interact("feed the " + name, ctx -> creature[0]),
                        Step.server("did it tame?", ctx -> afterAttempt(ctx, key, creature[0], how, before)))),
                        ctx -> ctx.recall(key + ".tamed", Boolean.class),
                        "vanilla's taming roll never came up for the " + name)
                : Step.repeat(key, RIDES, () -> Step.sequence("ride", List.of(
                        Actions.interact("mount the " + name, ctx -> creature[0]),
                        Step.untilServer("the player rides it", ctx -> ctx.player().getVehicle() == creature[0], 40,
                                Verdict.Kind.INCONCLUSIVE),
                        Step.untilServer("it tames or throws the player", ctx -> isTamed(creature[0])
                                || ctx.player().getVehicle() != creature[0], RIDE_TIMEOUT_TICKS,
                                Verdict.Kind.INCONCLUSIVE),
                        Step.server("did it tame?", ctx -> afterAttempt(ctx, key, creature[0], how, before)))),
                        ctx -> ctx.recall(key + ".tamed", Boolean.class),
                        "the " + name + " threw the player at its maximum temper");
        return Step.sequence(name, List.of(
                Step.server("a fresh " + name + ", Taming levelled, rolls OFF", ctx -> {
                    home(ctx);
                    Mobs.clear(ctx);
                    final int row = row(how.path());
                    expected[0] = pays ? scaledXp(PrimarySkillType.TAMING, row) : 0.0F;
                    levelThatHolds(ctx, PrimarySkillType.TAMING, scaledXp(PrimarySkillType.TAMING, row) + 1.0F);
                    ctx.holdInMainHand(food(how));
                    final LivingEntity living = make.apply(ctx);
                    require(!isTamed(living), "the " + name + " was created tamed");
                    if (how.route() == Route.RIDE) {
                        require(living instanceof AbstractHorse, "a " + name + " is not an AbstractHorse here");
                        final AbstractHorse horse = (AbstractHorse) living;
                        // Its taming goal needs its AI; the temper at the maximum pins vanilla's roll (C5-M3).
                        horse.setNoAi(false);
                        horse.setTemper(horse.getMaxTemper());
                    }
                    creature[0] = living;
                    ctx.remember(key + ".tamed", false);
                    Rolls.set(Rolls.Mode.OFF);
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                }),
                attempts,
                Step.server("score the tame", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    require(ownedBy(creature[0], ctx.player()), "vanilla did not tame the " + name + " to the player");
                    final float gained = ctx.xp(PrimarySkillType.TAMING);
                    final List<String> others = ctx.movedSince(before).stream()
                            .filter(line -> !line.startsWith(PrimarySkillType.TAMING + " ")).toList();
                    check(others.isEmpty(), "taming the " + name + " moved " + others);
                    check(Math.abs(gained - expected[0]) < 0.001F, "Taming gained " + gained + " for the " + name
                            + "; its row (" + row(how.path()) + ") " + (pays ? "pays " + expected[0]
                            : "must pay nothing here"));
                    ctx.note(name + ": tamed in " + ctx.recallInt(key + ".rounds") + " "
                            + (how.route() == Route.FEED ? "feed(s)" : "ride(s)") + ", paid " + gained);
                    home(ctx);
                    creature[0].discard();
                }),
                Step.untilClient("the client is back at the arena", ScenarioContext::clientAtOrigin, 100,
                        Verdict.Kind.INCONCLUSIVE)));
    }

    /** Server thread, after a feed or a ride: tamed, or else the attempt paid nothing at all. */
    private static void afterAttempt(ScenarioContext ctx, String key, LivingEntity creature, Tameable how,
            Map<PrimarySkillType, String> before) {
        final boolean tamed = isTamed(creature);
        ctx.remember(key + ".tamed", tamed);
        if (!tamed) {
            check(ctx.movedSince(before).isEmpty(), "an attempt that did not tame moved " + ctx.movedSince(before));
            if (how.route() == Route.FEED) {
                ctx.holdInMainHand(food(how));
            }
        }
    }

    static boolean isTamed(LivingEntity creature) {
        return creature instanceof OwnableEntity pet && pet.getOwnerReference() != null;
    }

    /** Server thread: off any mount, back on the arena's spot facing +x (the client confirms before the next step). */
    static void home(ScenarioContext ctx) {
        ctx.player().stopRiding();
        ctx.player().connection.teleport(ctx.origin().getX() + 0.5D, ctx.origin().getY(), ctx.origin().getZ() + 0.5D,
                -90.0F, 0.0F);
    }

    /**
     * Server thread: a creature of {@code path} made with {@code reason} in front of the player ({@link Mobs#spawn}),
     * immune to fire, so an undead one (a zombie horse) cannot burn in daylight and panic mid-tame.
     */
    static Function<ScenarioContext, LivingEntity> spawned(String path, EntitySpawnReason reason) {
        return ctx -> {
            final LivingEntity living = Mobs.spawn(ctx, Mobs.type(path), reason);
            require(living instanceof Mob, "a " + path + " is not a Mob here");
            living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 60, 0, false, false));
            return living;
        };
    }

    /** The {@link Tameable} for {@code path}; the scenario asks only for measured ones. */
    static Tameable of(String path) {
        return TAMEABLE.stream().filter(t -> t.path().equals(path)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no measured taming route for " + path));
    }

    /** Every creature with a row or a route, in id order: the sweep's items, read from the config (call 1). */
    static List<String> sweep() {
        final java.util.TreeSet<String> paths = new java.util.TreeSet<>();
        for (var type : BuiltInRegistries.ENTITY_TYPE) {
            final String path = Mobs.name(type);
            if (McMMOMod.getExperienceConfig().getTamingXP(Mobs.configKey(type)) > 0) {
                paths.add(path);
            }
        }
        TAMEABLE.forEach(t -> paths.add(t.path()));
        return List.copyOf(paths);
    }

    static boolean hasRoute(String path) {
        return TAMEABLE.stream().anyMatch(t -> t.path().equals(path));
    }
}
