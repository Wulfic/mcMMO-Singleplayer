package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.levelThatHolds;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.scaledXp;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.mixin.FishingHookProbeAccessor;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.fishing.FishingManager;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One fishing catch through the client's own use key (TODO.md §87.C5a): cast into a pool dug in front of the player,
 * wait for vanilla's bite (the real wait, C5-M7, so {@code FishingWaitTimeMixin} runs on every loader), reel in. The
 * catch is pinned (call 3): {@code FishingCatchProbeMixin} hands mcMMO's catch seam the item the scenario names in
 * place of vanilla's loot, and vanilla then spawns that same list, so the player receives it.
 *
 * <p>The XP is restated from legacy's {@code CAUGHT_FISH} arm (C5-M5): with {@code Override_Vanilla_Treasures} on, a
 * catch that is not one of the four fish arrives as one salmon; the stack then pays its {@code Fishing} row, after
 * Fishing's and the global modifier.
 *
 * <p>§87.E3a adds what Fishing's sub-skills need: a catch scored by what ARRIVED ({@link #bonusCatch}), a cast that is
 * only read ({@link #castOnly}), a cast that hooks a creature ({@link #hookCreature}), an ice sheet over the pool, the
 * wait pinned at mcMMO's bounds ({@link WaitPin}), and the overfishing gate stepped around ({@link #forgetCasts}).
 */
public final class Fishing {

    /** The pool: x 2..14 ahead of the player, z -3..3, two deep, where a cast at {@link #CAST_PITCH} lands. */
    private static final int POOL_NEAR = 2;
    private static final int POOL_FAR = 14;
    private static final int POOL_HALF_WIDTH = 3;
    /** Looking this far down (Minecraft's pitch: positive is down), a cast lands a few blocks into the pool. */
    static final float CAST_PITCH = 20.0F;
    /** Vanilla's longest wait with Lure III is 300 + 80 ticks of luring, plus the flight; this is far past it. */
    private static final int BITE_TIMEOUT_TICKS = 20 * 90;
    /** A cast that has not left the rod after this long never will. */
    private static final int CAST_TIMEOUT_TICKS = 40;
    /** After the reel, how long the catch seam and the item get to show up. */
    private static final int REEL_TIMEOUT_TICKS = 40;
    private static final int ARRIVAL_TIMEOUT_TICKS = 100;
    /** Polls in a row with nothing left on the ground (items, orbs) before what arrived is read. */
    private static final int QUIET_POLLS = 5;
    /** A cast flies a second or so before it settles; one that has not by this is lost. */
    private static final int SETTLE_TIMEOUT_TICKS = 100;
    /** The client's right-click delay is 4 ticks; a reel pressed after this many is never dropped for it. */
    private static final int REEL_DELAY_TICKS = 6;
    /** Casts per catch: one that lands outside the pool, or a bite reeled too late, is cast again. */
    private static final int CASTS = 3;
    /** {@link #landed}: below this squared speed a hook is at rest (one tick of gravity alone is 0.03² = 9e-4). */
    private static final double AT_REST = 1.0E-6D;
    /** {@link #landed}: how far under the hook a block still holds it up (more than one tick's 0.03 of gravity). */
    private static final double GROUND_PROBE = 0.05D;
    private static final double ARENA_RADIUS = 24.0D;

    private static final AtomicReference<ItemStack> FORCED = new AtomicReference<>();
    private static final AtomicInteger SEAM = new AtomicInteger();

    /**
     * Where the wait mcMMO hands vanilla is drawn inside mcMMO's bounds (TODO.md §87.E3a). NATURAL is the bobber's own
     * draw; LOW and HIGH return the lower and the upper bound, so the countdown a hook stores is exact and a scenario
     * reads mcMMO's bounds off it. Read by {@code FishingListenerProbeMixin}.
     */
    public enum WaitPin { NATURAL, LOW, HIGH }

    private static volatile WaitPin waitPin = WaitPin.NATURAL;
    /** The bounds the last wait draw was given, for a verdict line. */
    private static final AtomicReference<int[]> LAST_BOUNDS = new AtomicReference<>();
    /** The last orb {@code boostVanillaXp} was handed and what it returned. */
    private static final AtomicReference<int[]> LAST_BOOST = new AtomicReference<>();

    private Fishing() {
    }

    /** Server thread, from {@code FishingCatchProbeMixin}: the catch to hand mcMMO this once, or null for vanilla's. */
    public static ItemStack takeForcedCatch() {
        return FORCED.getAndSet(null);
    }

    /** Server thread, from {@code FishingCatchProbeMixin}: mcMMO's catch seam was reached with a non-empty catch. */
    public static void seamReached() {
        SEAM.incrementAndGet();
    }

    /** Any thread: how the next waits are drawn. The runner's reset puts it back to NATURAL. */
    public static void pinWait(WaitPin pin) {
        waitPin = pin;
    }

    /** Server thread, from {@code FishingListenerProbeMixin}: the wait drawn inside {@code [min, max]} under the pin. */
    public static int waitDraw(RandomSource random, int min, int max) {
        LAST_BOUNDS.set(new int[] {min, max});
        return switch (waitPin) {
            case LOW -> min;
            case HIGH -> max;
            case NATURAL -> Mth.nextInt(random, min, max);
        };
    }

    /** Server thread, from {@code FishingListenerProbeMixin}: the orb {@code boostVanillaXp} was handed and returned. */
    public static void boosted(int experience, int returned) {
        LAST_BOOST.set(new int[] {experience, returned});
    }

    static String lastBounds() {
        final int[] bounds = LAST_BOUNDS.get();
        return bounds == null ? "no wait drawn" : "bounds [" + bounds[0] + ", " + bounds[1] + "]";
    }

    /** Legacy's config key for an item: each word of its id capitalised, joined by underscores (tropical_fish). */
    static String configKey(Item item) {
        final StringBuilder key = new StringBuilder();
        for (String word : BuiltInRegistries.ITEM.getKey(item).getPath().split("_")) {
            if (key.length() > 0) {
                key.append('_');
            }
            key.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return key.toString();
    }

    static int row(Item item) {
        return McMMOMod.getExperienceConfig().getXp(PrimarySkillType.FISHING, configKey(item));
    }

    /** What the player receives for a catch of {@code caught} (C5-M5's override, restated). */
    static Item received(Item caught) {
        return McMMOMod.getGeneralConfig().getFishingOverrideTreasures() && !isFish(caught) ? Items.SALMON : caught;
    }

    /**
     * The four fish legacy's override leaves alone ({@code PlayerListener}, {@code CAUGHT_FISH}). Read when a step
     * runs: {@code Items} cannot load while the registry test builds the list with no game bootstrapped.
     */
    private static boolean isFish(Item item) {
        return item == Items.COD || item == Items.SALMON || item == Items.TROPICAL_FISH || item == Items.PUFFERFISH;
    }

    /** Every item with a Fishing row above 0, in id order (call 1: from the config, not a list). */
    static List<Item> rowItems() {
        final List<Item> items = new ArrayList<>();
        for (Item item : Vanilla.items()) {
            if (row(item) > 0) {
                items.add(item);
            }
        }
        items.sort((a, b) -> BuiltInRegistries.ITEM.getKey(a).compareTo(BuiltInRegistries.ITEM.getKey(b)));
        return items;
    }

    /** A rod with Lure III: about 7 s a bite (C5-M7) instead of about 20. */
    static ItemStack rod(ScenarioContext ctx) {
        return rod(ctx, Enchantments.LURE, 3);
    }

    /** A rod with nothing on it. */
    static ItemStack plainRod() {
        return new ItemStack(Items.FISHING_ROD);
    }

    /** A rod carrying {@code enchantment} at {@code level}. */
    static ItemStack rod(ScenarioContext ctx, ResourceKey<Enchantment> enchantment, int level) {
        final ItemStack rod = new ItemStack(Items.FISHING_ROD);
        rod.enchant(ctx.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment), level);
        return rod;
    }

    /** What the pool replaced, so {@link #fillIn} puts the arena floor back. */
    private record Pool(Map<BlockPos, BlockState> replaced) {
    }

    /** Server thread: the pool, dug into the arena floor; what it replaced is remembered for {@link #fillIn}. */
    static void dig(ScenarioContext ctx) {
        final Map<BlockPos, BlockState> replaced = new HashMap<>();
        for (BlockPos pos : poolBlocks(ctx, -2)) {
            replaced.put(pos, ctx.level().getBlockState(pos));
        }
        for (BlockPos pos : poolBlocks(ctx, -1)) {
            replaced.put(pos, ctx.level().getBlockState(pos));
        }
        replaced.keySet().forEach(pos -> ctx.level().setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState()));
        ctx.remember("fishing.pool", new Pool(Map.copyOf(replaced)));
    }

    /** The pool's blocks at height {@code dy} (-1 the surface, -2 the bottom). */
    static List<BlockPos> poolBlocks(ScenarioContext ctx, int dy) {
        final List<BlockPos> blocks = new ArrayList<>();
        for (int dx = POOL_NEAR; dx <= POOL_FAR; dx++) {
            for (int dz = -POOL_HALF_WIDTH; dz <= POOL_HALF_WIDTH; dz++) {
                blocks.add(ctx.at(dx, dy, dz).immutable());
            }
        }
        return blocks;
    }

    /**
     * Server thread, after {@link #dig}: the pool's surface frozen to ICE, over its water ({@code overWater}) or over
     * stone (the bottom filled, so no water lies within the 1 - 4 blocks Ice Fishing scans, E3-M6). {@link #fillIn}
     * still puts the arena back.
     */
    static void iceOver(ScenarioContext ctx, boolean overWater) {
        for (BlockPos pos : poolBlocks(ctx, -2)) {
            ctx.level().setBlockAndUpdate(pos, overWater ? Blocks.WATER.defaultBlockState()
                    : Blocks.STONE.defaultBlockState());
        }
        for (BlockPos pos : poolBlocks(ctx, -1)) {
            ctx.level().setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
        }
    }

    /** Server thread: the arena floor as it was. */
    static void fillIn(ScenarioContext ctx) {
        ctx.recall("fishing.pool", Pool.class).replaced()
                .forEach((pos, state) -> ctx.level().setBlockAndUpdate(pos, state));
    }

    /**
     * Server thread: mcMMO's overfishing gate (E3-M9) forgets where the player last fished. The gate counts catches
     * inside one 3-block cast box and confiscates the tenth; a scenario fishing the same pool dozens of times would
     * trip it. Moving the remembered box far away through the public {@code processExploiting} starts the count again
     * at one; it is a reset of the harness's own trail, never an expectation.
     */
    static void forgetCasts(ScenarioContext ctx) {
        final FishingManager fishing = ctx.mmo().getFishingManager();
        require(fishing != null, "mcMMO built no Fishing manager for the player");
        fishing.processExploiting(ctx.origin().getX() + 10_000.0D, ctx.origin().getY(), ctx.origin().getZ());
    }

    private static String where(FishingHook hook) {
        return String.format("(%.1f, %.1f, %.1f)%s%s", hook.getX(), hook.getY(), hook.getZ(),
                hook.isInWater() ? " in water" : "", hook.onGround() ? " on the ground" : "");
    }

    /**
     * Server thread: the hook lies on a block. 🔴 Not {@code hook.onGround()} alone (TODO.md §96): a FLYING hook that
     * lands has its motion zeroed, so its next move is zero, and {@code Entity.move} reads a zero move as no vertical
     * collision. Gravity is skipped while it is on the ground, so {@code onGround()} is true every OTHER tick
     * ({@code FishingHook.tick}, 26.3), and a poll locked to the off tick never sees it: "no cast settled in 3 rounds".
     * At rest with a block {@link #GROUND_PROBE} under it holds on both ticks; a hook in flight is never at rest.
     */
    static boolean landed(ScenarioContext ctx, FishingHook hook) {
        return hook.onGround() || (hook.getDeltaMovement().lengthSqr() < AT_REST
                && !ctx.level().noCollision(hook, hook.getBoundingBox().move(0.0D, -GROUND_PROBE, 0.0D)));
    }

    /**
     * Server thread: what a hook that never settled was doing, relative to the arena origin (TODO.md §96). Before §96
     * the note gave only world coordinates, and a near-fixed landing point (the cast varies by about 1 %) at a block
     * centre was misread as the player's own feet. Should {@link #landed} ever miss again, this says what it missed.
     */
    private static String unsettled(ScenarioContext ctx, FishingHook hook) {
        final Vec3 origin = Vec3.atBottomCenterOf(ctx.origin());
        final Vec3 at = hook.position().subtract(origin);
        final Vec3 player = ctx.player().position().subtract(origin);
        final Vec3 motion = hook.getDeltaMovement();
        final BlockPos in = hook.blockPosition();
        final Entity hooked = hook.getHookedIn();
        return String.format("from the origin's centre %+.2f %+.2f %+.2f, the player %+.2f %+.2f %+.2f facing %.1f / %.1f,"
                        + " motion %.3f %.3f %.3f, age %d,%s%s hooked %s, in %s, on %s",
                at.x, at.y, at.z, player.x, player.y, player.z, ctx.player().getYRot(), ctx.player().getXRot(),
                motion.x, motion.y, motion.z, hook.tickCount,
                hook.horizontalCollision ? " against a wall," : "", hook.verticalCollision ? " touching up/down," : "",
                hooked == null ? "nothing" : BuiltInRegistries.ENTITY_TYPE.getKey(hooked.getType()),
                BuiltInRegistries.BLOCK.getKey(ctx.level().getBlockState(in).getBlock()),
                BuiltInRegistries.BLOCK.getKey(ctx.level().getBlockState(in.below()).getBlock()));
    }

    /** Server thread: the hook's countdown to the next fish, 0 while none is drawn (the probe's accessor). */
    static int timeUntilLured(FishingHook hook) {
        return ((FishingHookProbeAccessor) hook).mcmmoScenario$timeUntilLured();
    }

    /** Server thread: the player's hook, if one is out, gone. */
    static void discardHook(ScenarioContext ctx) {
        final FishingHook hook = ctx.player().fishing;
        if (hook != null) {
            hook.discard();
        }
    }

    /** The client is at the arena and holds a rod: a cast before the client has the rod sends no hook out. */
    private static List<Step> clientReady() {
        return List.of(
                Step.atArena("the client is at the arena"),
                clientHoldsRod());
    }

    /**
     * 🔴 The cast is the client's own key press, and the client casts only a rod it knows it holds: the first cast of a
     * scenario once came right after the server put the rod in hand, before the client had the slot, and no hook left
     * (§87.C5a grid, forge-26.2).
     */
    private static Step clientHoldsRod() {
        return Step.untilClient("the client holds the rod", ctx -> ctx.minecraft().player != null
                && ctx.minecraft().player.getMainHandItem().is(Items.FISHING_ROD), 100, Verdict.Kind.INCONCLUSIVE);
    }

    /** One press of the use key at {@code pitch}, and the hook it sent out, or a note that none left. */
    private static Step cast(String name, String key, float pitch) {
        return castAt(name, key, new float[] {pitch});
    }

    /** One press of the use key while a hook is out: the reel. */
    private static List<Step> reel(float pitch) {
        return List.of(Ranged.holdUse("reel in", ctx -> 1, ctx -> Ranged.aim(ctx, pitch)), Ranged.letGo());
    }

    /**
     * Cast, wait for vanilla's bite, reel in, until a reel reaches mcMMO's catch seam (at most {@link #CASTS} casts).
     * At the bite the probe is told to hand mcMMO {@code forced} as the catch.
     */
    private static Step castAndReel(String name, String key, Supplier<ItemStack> forced) {
        final int[] seam = new int[1];
        final int[] uses = new int[1];
        final int[] waited = new int[1];
        final int[] polls = new int[1];
        final String[] seen = {"never polled"};
        return Step.sequence("cast until a catch", List.of(
                Step.server("no catch yet", ctx -> ctx.remember(key + ".hit", false)),
                Step.repeat(key, CASTS, () -> Step.sequence("cast", List.of(
                        cast(name, key, CAST_PITCH),
                        Step.when("a hook is out", ctx -> ctx.recall(key + ".cast", Boolean.class),
                                Step.sequence("wait and reel", List.of(
                                Step.server("start the clock", ctx -> {
                                    waited[0] = 0;
                                    seen[0] = "never polled";
                                }),
                                Step.untilServer("a fish bites", ctx -> {
                                    final FishingHook hook = ctx.player().fishing;
                                    require(hook != null, "the hook is gone before a bite (" + seen[0] + ")");
                                    seen[0] = "the hook at " + where(hook) + " after " + waited[0] + " ticks";
                                    require(!landed(ctx, hook), "the cast landed outside the pool: " + seen[0]);
                                    waited[0]++;
                                    if (((FishingHookProbeAccessor) hook).mcmmoScenario$nibble() > 0) {
                                        FORCED.set(forced.get());
                                        seam[0] = SEAM.get();
                                        uses[0] = ctx.forwards("useItem");
                                        polls[0] = 0;
                                        return true;
                                    }
                                    return false;
                                }, BITE_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE, () -> seen[0]),
                                Step.sequence("reel", reel(CAST_PITCH)),
                                // A reel that missed the bite catches nothing, reaches no seam, and is cast again.
                                Step.untilServer("the reel reaches mcMMO's catch seam", ctx -> {
                                    if (SEAM.get() > seam[0] && ctx.forwards("useItem") > uses[0]) {
                                        ctx.remember(key + ".hit", true);
                                        ctx.remember(key + ".waited", waited[0]);
                                        return true;
                                    }
                                    if (++polls[0] >= REEL_TIMEOUT_TICKS) {
                                        FORCED.set(null);
                                        ctx.note(name + ": a reel caught nothing ("
                                                + (ctx.forwards("useItem") - uses[0]) + " useItem forwards); cast again");
                                        return true;
                                    }
                                    return false;
                                }, REEL_TIMEOUT_TICKS + 5, Verdict.Kind.INCONCLUSIVE)))))),
                        ctx -> ctx.recall(key + ".hit", Boolean.class),
                        "no reel reached mcMMO's catch seam")));
    }

    /**
     * One scored catch of {@code caught}: Fishing where the gain cannot complete a level, every roll OFF (so no
     * treasure, §87.E3a), cast, the real wait, reel in. mcMMO's catch seam must be reached (or the reel caught nothing
     * and is cast again); the player must receive {@link #received}; Fishing gains its row x modifiers if {@code pays},
     * else nothing, and nothing else moves.
     */
    static Step scoredCatch(String name, Supplier<Item> caught, boolean pays) {
        final String key = "catch." + name;
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final Item[] item = new Item[1];
        final float[] expected = new float[1];
        final String[] seen = {"never polled"};
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("a rod, Fishing levelled, rolls OFF", ctx -> {
            Taming.home(ctx);
            item[0] = caught.get();
            final int row = row(received(item[0]));
            expected[0] = pays ? scaledXp(PrimarySkillType.FISHING, row) : 0.0F;
            levelThatHolds(ctx, PrimarySkillType.FISHING, scaledXp(PrimarySkillType.FISHING, row) + 1.0F);
            ctx.holdInMainHand(rod(ctx));
            ctx.clearAround(ctx.origin(), ARENA_RADIUS);
            require(ctx.player().fishing == null, "a hook from an earlier cast is still out");
            forgetCasts(ctx);
            Rolls.set(Rolls.Mode.OFF);
            before.clear();
            before.putAll(ctx.skillSnapshot());
        }));
        steps.addAll(clientReady());
        steps.add(castAndReel(name, key, () -> new ItemStack(item[0])));
        steps.add(Step.untilServer("the catch arrives", ctx -> {
            final Item want = received(item[0]);
            final int got = ctx.countItems(want, ctx.origin(), ARENA_RADIUS);
            final int original = want == item[0] ? 0 : ctx.countItems(item[0], ctx.origin(), ARENA_RADIUS);
            seen[0] = got + " " + BuiltInRegistries.ITEM.getKey(want).getPath() + ", " + original + " "
                    + BuiltInRegistries.ITEM.getKey(item[0]).getPath();
            return got >= 1 && original == 0;
        }, ARRIVAL_TIMEOUT_TICKS, Verdict.Kind.FAIL, () -> "a catch of "
                + BuiltInRegistries.ITEM.getKey(item[0]).getPath() + " should arrive as "
                + BuiltInRegistries.ITEM.getKey(received(item[0])).getPath() + "; seen " + seen[0]));
        steps.add(Step.server("score the catch", ctx -> {
            Rolls.set(Rolls.Mode.NATURAL);
            final float gained = ctx.xp(PrimarySkillType.FISHING);
            final List<String> others = ctx.movedSince(before).stream()
                    .filter(line -> !line.startsWith(PrimarySkillType.FISHING + " ")).toList();
            check(others.isEmpty(), "the catch moved " + others);
            check(Math.abs(gained - expected[0]) < 0.001F, "Fishing gained " + gained + " for a catch of "
                    + BuiltInRegistries.ITEM.getKey(item[0]).getPath() + " (arrived as "
                    + BuiltInRegistries.ITEM.getKey(received(item[0])).getPath() + ", row "
                    + row(received(item[0])) + "); " + (pays ? "it pays " + expected[0] : "it must pay nothing"));
            ctx.note(name + ": bit after " + ctx.recallInt(key + ".waited") + " ticks in the water, cast "
                    + ctx.recallInt(key + ".rounds") + "x, paid " + gained);
            discardHook(ctx);
        }));
        return Step.sequence(name, steps);
    }

    /** What a {@link #bonusCatch} measured: the items that arrived, the XP, the vanilla experience, the draws. */
    record Arrival(List<ItemStack> items, Map<PrimarySkillType, String> before, float fishingXpBefore,
            int experienceBefore, int drawsBefore, int[] boost) {

        /** How many of {@code item} arrived. */
        int count(Item item) {
            return items.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
        }

        /** The one stack of {@code item} that arrived (FAIL when there is none or several). */
        ItemStack only(Item item) {
            final List<ItemStack> of = items.stream().filter(stack -> stack.is(item)).toList();
            check(of.size() == 1, "expected one stack of " + BuiltInRegistries.ITEM.getKey(item).getPath()
                    + " to arrive, saw " + describe());
            return of.get(0);
        }

        String describe() {
            return items.stream().map(stack -> stack.getCount() + " " + BuiltInRegistries.ITEM.getKey(stack.getItem())
                    .getPath()).toList().toString();
        }
    }

    /**
     * One catch whose result is scored by {@code score} from what arrived (TODO.md §87.E3a). {@code setup} runs on the
     * server once the arena is clear: it sets the Fishing level, puts the rod in hand, places the draws and pins the
     * wait. The catch handed to mcMMO is a cod, so a treasure that replaces it is told apart by the item alone.
     */
    static Step bonusCatch(String name, Consumer<ScenarioContext> setup, BiConsumer<ScenarioContext, Arrival> score) {
        final String key = "bonus." + name;
        final Start[] start = new Start[1];
        final int[] quiet = new int[1];
        final String[] seen = {"never polled"};
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.server("the arena cleared, then " + name, ctx -> {
            Taming.home(ctx);
            ctx.clearAround(ctx.origin(), ARENA_RADIUS);
            clearOrbs(ctx);
            require(ctx.player().fishing == null, "a hook from an earlier cast is still out");
            forgetCasts(ctx);
            LAST_BOOST.set(null);
            setup.accept(ctx);
            start[0] = new Start(ctx.skillSnapshot(), ctx.xp(PrimarySkillType.FISHING), ctx.player().totalExperience,
                    Rolls.forcedDraws());
            quiet[0] = 0;
        }));
        steps.addAll(clientReady());
        steps.add(castAndReel(name, key, () -> new ItemStack(Items.COD)));
        steps.add(Step.untilServer("what was caught is in the inventory, nothing left on the ground", ctx -> {
            final boolean onGround = !ctx.level().getEntitiesOfClass(ItemEntity.class, arena(ctx)).isEmpty()
                    || !ctx.level().getEntitiesOfClass(ExperienceOrb.class, arena(ctx)).isEmpty();
            quiet[0] = onGround || caughtStacks(ctx).isEmpty() ? 0 : quiet[0] + 1;
            seen[0] = describeArrival(ctx);
            return quiet[0] >= QUIET_POLLS;
        }, ARRIVAL_TIMEOUT_TICKS, Verdict.Kind.FAIL, () -> seen[0]));
        steps.add(Step.server("score " + name, ctx -> {
            final Arrival arrival = new Arrival(caughtStacks(ctx), start[0].before(), start[0].fishingXp(),
                    start[0].experience(), start[0].draws(), LAST_BOOST.getAndSet(null));
            Rolls.set(Rolls.Mode.NATURAL);
            pinWait(WaitPin.NATURAL);
            discardHook(ctx);
            score.accept(ctx, arrival);
        }));
        return Step.sequence(name, steps);
    }

    /** What a {@link #bonusCatch} read before the cast. */
    private record Start(Map<PrimarySkillType, String> before, float fishingXp, int experience, int draws) {
    }

    /**
     * Server thread: where everything a catch brought is, for a timeout's message. 2.1.1's proof had one catch that never
     * arrived, and nothing said whether an item, an orb or nothing was there (TODO.md §104 M5: cause not proven).
     */
    private static String describeArrival(ScenarioContext ctx) {
        final List<String> loose = new ArrayList<>();
        for (ItemEntity item : ctx.level().getEntitiesOfClass(ItemEntity.class, arena(ctx))) {
            loose.add(item.getItem() + " at " + item.position() + " moving " + item.getDeltaMovement() + ", age "
                    + item.tickCount + (item.isInWater() ? ", in water" : "")
                    + (item.hasPickUpDelay() ? ", no pickup yet" : ""));
        }
        for (ExperienceOrb orb : ctx.level().getEntitiesOfClass(ExperienceOrb.class, arena(ctx))) {
            loose.add("an orb of " + orb.getValue() + " at " + orb.position() + ", age " + orb.tickCount);
        }
        final FishingHook hook = ctx.player().fishing;
        return "in the inventory " + caughtStacks(ctx) + "; loose " + loose + "; the player at " + ctx.player().position()
                + "; the hook " + (hook == null ? "is in" : "at " + hook.position());
    }

    private static AABB arena(ScenarioContext ctx) {
        return new AABB(Vec3.atCenterOf(ctx.origin()), Vec3.atCenterOf(ctx.origin())).inflate(ARENA_RADIUS);
    }

    /** Server thread: no experience orb lying about from an earlier catch. */
    static void clearOrbs(ScenarioContext ctx) {
        ctx.level().getEntitiesOfClass(ExperienceOrb.class, arena(ctx)).forEach(ExperienceOrb::discard);
    }

    /** Every stack in the inventory but the rods: what the catch brought. */
    private static List<ItemStack> caughtStacks(ScenarioContext ctx) {
        final List<ItemStack> stacks = new ArrayList<>();
        final Inventory inventory = ctx.player().getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            final ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && !stack.is(Items.FISHING_ROD)) {
                stacks.add(stack.copy());
            }
        }
        return stacks;
    }

    /**
     * Cast, and once the hook has settled (in water or on ground) hand it to {@code settled} on the server thread
     * each tick until it returns true. A cast that sends no hook out, or a hook that never settles, is cast again (at
     * most {@link #CASTS}); {@code settled} decides everything after that. Where the player stands (the arena, a boat)
     * is the caller's to wait for.
     */
    static Step castOnly(String name, float pitch, Function<ScenarioContext, Boolean> settled) {
        final String key = "cast." + name;
        final int[] polls = new int[1];
        final List<Step> steps = new ArrayList<>(List.of(clientHoldsRod()));
        steps.add(Step.server("no hook yet", ctx -> ctx.remember(key + ".done", false)));
        steps.add(Step.repeat(key, CASTS, () -> Step.sequence("cast", List.of(
                Step.server("count from zero", ctx -> polls[0] = 0),
                cast(name, key, pitch),
                Step.when("a hook is out", ctx -> ctx.recall(key + ".cast", Boolean.class),
                        Step.untilServer("the hook settles", ctx -> {
                            final FishingHook hook = ctx.player().fishing;
                            if (hook == null) {
                                ctx.note(name + ": the hook vanished in flight; cast again");
                                return true;
                            }
                            if (hook.isInWater() || landed(ctx, hook)) {
                                if (settled.apply(ctx)) {
                                    ctx.remember(key + ".done", true);
                                    return true;
                                }
                                return false;
                            }
                            if (++polls[0] >= SETTLE_TIMEOUT_TICKS) {
                                ctx.note(name + ": the hook never settled (" + where(hook) + "; " + unsettled(ctx, hook)
                                        + "); cast again");
                                hook.discard();
                                return true;
                            }
                            return false;
                        }, SETTLE_TIMEOUT_TICKS * 3, Verdict.Kind.INCONCLUSIVE)))),
                ctx -> ctx.recall(key + ".done", Boolean.class), "no cast settled"));
        return Step.sequence(name, steps);
    }

    /** The pitch that sends a cast at a creature's middle {@code range} blocks ahead along +x (gravity ignored: 3 ticks). */
    static float pitchAt(LivingEntity creature, ScenarioContext ctx) {
        final double rise = ctx.player().getEyeY() - (creature.getY() + creature.getBbHeight() / 2.0D);
        final double run = creature.getX() - ctx.player().getX();
        return (float) Math.toDegrees(Math.atan2(rise, run));
    }

    /**
     * Cast at {@code creature} until the hook is in it (at most {@link #CASTS} casts; a miss is pulled back in and cast
     * again), then reel it in: mcMMO's Shake seam. {@code creature} is re-read each cast (the scenario may move it back).
     */
    static Step hookCreature(String name, Function<ScenarioContext, LivingEntity> creature) {
        final String key = "hook." + name;
        final float[] pitch = new float[1];
        final int[] polls = new int[1];
        final List<Step> steps = new ArrayList<>(clientReady());
        steps.add(Step.server("aim", ctx -> {
            pitch[0] = pitchAt(creature.apply(ctx), ctx);
            ctx.remember(key + ".in", false);
        }));
        steps.add(Step.repeat(key, CASTS, () -> Step.sequence("cast", List.of(
                Step.server("count from zero", ctx -> polls[0] = 0),
                Step.client("aimed", ctx -> Ranged.aim(ctx, pitch[0])),
                castAt(name, key, pitch),
                Step.when("a hook is out", ctx -> ctx.recall(key + ".cast", Boolean.class),
                        Step.untilServer("the hook is in the creature, or missed", ctx -> {
                            final FishingHook hook = ctx.player().fishing;
                            if (hook == null) {
                                ctx.note(name + ": the hook vanished; cast again");
                                return true;
                            }
                            if (hook.getHookedIn() == creature.apply(ctx)) {
                                ctx.remember(key + ".in", true);
                                return true;
                            }
                            if (hook.isInWater() || landed(ctx, hook) || ++polls[0] >= SETTLE_TIMEOUT_TICKS) {
                                ctx.note(name + ": the cast missed (" + where(hook) + "); cast again");
                                hook.discard();
                                return true;
                            }
                            return false;
                        }, SETTLE_TIMEOUT_TICKS + 5, Verdict.Kind.INCONCLUSIVE)))),
                ctx -> ctx.recall(key + ".in", Boolean.class), "no cast hooked the creature"));
        // 🔴 The client ignores a use press for 4 ticks after the last one (its right-click delay), and a cast reaches a
        // creature 3 blocks out in about 3: a reel pressed at once was dropped now and then (the §87.E3a grid, forge
        // 26.1.1 and 26.1.2: "the hook is back: not within 40 ticks"). Wait it out, and press again only while the
        // hook is still out, so a press can never cast a fresh hook.
        steps.add(Step.waitTicks(REEL_DELAY_TICKS));
        steps.add(Step.repeat(key + ".reel", CASTS, () -> Step.sequence("reel the creature in", List.of(
                Step.server("count from zero", ctx -> polls[0] = 0),
                Ranged.holdUse("reel in", ctx -> 1, ctx -> Ranged.aim(ctx, pitch[0])), Ranged.letGo(),
                Step.untilServer("the hook is back, or the press was dropped", ctx -> {
                    if (ctx.player().fishing == null) {
                        ctx.remember(key + ".back", true);
                        return true;
                    }
                    if (++polls[0] >= REEL_TIMEOUT_TICKS) {
                        ctx.remember(key + ".back", false);
                        ctx.note(name + ": a reel press was dropped; press again");
                        return true;
                    }
                    return false;
                }, REEL_TIMEOUT_TICKS + 5, Verdict.Kind.INCONCLUSIVE))),
                ctx -> ctx.recall(key + ".back", Boolean.class), "no reel press brought the hook back"));
        return Step.sequence(name, steps);
    }

    /** {@link #cast} at a pitch read when the step runs. */
    private static Step castAt(String name, String key, float[] pitch) {
        final int[] polls = new int[1];
        return Step.sequence("cast", List.of(
                Step.client("count from zero", ctx -> polls[0] = 0),
                Ranged.holdUse("cast", ctx -> 1, ctx -> Ranged.aim(ctx, pitch[0])),
                Ranged.letGo(),
                // A press that sent no hook out is pressed again, as a player would, and named.
                Step.untilServer("the hook leaves the rod", ctx -> {
                    if (ctx.player().fishing != null) {
                        ctx.remember(key + ".cast", true);
                        return true;
                    }
                    if (++polls[0] >= CAST_TIMEOUT_TICKS) {
                        ctx.remember(key + ".cast", false);
                        ctx.note(name + ": a cast sent no hook out; cast again");
                        return true;
                    }
                    return false;
                }, CAST_TIMEOUT_TICKS + 5, Verdict.Kind.INCONCLUSIVE)));
    }

    /** Reel whatever hook is out at {@code pitch} (the client's press), and wait until the server has no hook. */
    static Step reelIn(float pitch) {
        final List<Step> steps = new ArrayList<>(reel(pitch));
        steps.add(Step.untilServer("the hook is back", ctx -> ctx.player().fishing == null, 40,
                Verdict.Kind.INCONCLUSIVE));
        return Step.sequence("reel in", steps);
    }
}
