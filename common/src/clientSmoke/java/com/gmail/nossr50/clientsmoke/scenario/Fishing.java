package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.levelThatHolds;
import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.scaledXp;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.mixin.FishingHookProbeAccessor;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One fishing catch through the client's own use key (TODO.md §87.C5a): cast into a pool dug in front of the player,
 * wait for vanilla's bite (the real wait, C5-M7, so {@code FishingWaitTimeMixin} runs on every loader), reel in. The
 * catch is pinned (call 3): {@code FishingCatchProbeMixin} hands mcMMO's catch seam the item the scenario names in
 * place of vanilla's loot, and vanilla then spawns that same list, so the player receives it.
 *
 * <p>The XP is restated from legacy's {@code CAUGHT_FISH} arm (C5-M5): with {@code Override_Vanilla_Treasures} on, a
 * catch that is not one of the four fish arrives as one salmon; the stack then pays its {@code Fishing} row, after
 * Fishing's and the global modifier.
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
    /** Casts per catch: one that lands outside the pool, or a bite reeled too late, is cast again. */
    private static final int CASTS = 3;

    private static final AtomicReference<ItemStack> FORCED = new AtomicReference<>();
    private static final AtomicInteger SEAM = new AtomicInteger();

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
        for (Item item : BuiltInRegistries.ITEM) {
            if (row(item) > 0) {
                items.add(item);
            }
        }
        items.sort((a, b) -> BuiltInRegistries.ITEM.getKey(a).compareTo(BuiltInRegistries.ITEM.getKey(b)));
        return items;
    }

    /** A rod with Lure III: about 7 s a bite (C5-M7) instead of about 20. */
    static ItemStack rod(ScenarioContext ctx) {
        final ItemStack rod = new ItemStack(Items.FISHING_ROD);
        rod.enchant(ctx.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.LURE), 3);
        return rod;
    }

    /** What the pool replaced, so {@link #fillIn} puts the arena floor back. */
    private record Pool(Map<BlockPos, BlockState> replaced) {
    }

    /** Server thread: the pool, dug into the arena floor; what it replaced is remembered for {@link #fillIn}. */
    static void dig(ScenarioContext ctx) {
        final Map<BlockPos, BlockState> replaced = new HashMap<>();
        for (int dx = POOL_NEAR; dx <= POOL_FAR; dx++) {
            for (int dz = -POOL_HALF_WIDTH; dz <= POOL_HALF_WIDTH; dz++) {
                for (int dy = -2; dy <= -1; dy++) {
                    final BlockPos pos = ctx.at(dx, dy, dz);
                    replaced.put(pos, ctx.level().getBlockState(pos));
                    ctx.level().setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
                }
            }
        }
        ctx.remember("fishing.pool", new Pool(Map.copyOf(replaced)));
    }

    /** Server thread: the arena floor as it was. */
    static void fillIn(ScenarioContext ctx) {
        ctx.recall("fishing.pool", Pool.class).replaced()
                .forEach((pos, state) -> ctx.level().setBlockAndUpdate(pos, state));
    }

    private static String where(FishingHook hook) {
        return String.format("(%.1f, %.1f, %.1f)%s%s", hook.getX(), hook.getY(), hook.getZ(),
                hook.isInWater() ? " in water" : "", hook.onGround() ? " on the ground" : "");
    }

    /**
     * One scored catch of {@code caught}: Fishing where the gain cannot complete a level, every roll OFF (the treasure
     * roll too, call 4), cast, the real wait, reel in. mcMMO's catch seam must be reached (or the reel caught nothing
     * and is cast again); the player must receive {@link #received}; Fishing gains its row x modifiers if
     * {@code pays}, else nothing, and nothing else moves.
     */
    static Step scoredCatch(String name, Supplier<Item> caught, boolean pays) {
        final String key = "catch." + name;
        final Map<PrimarySkillType, String> before = new EnumMap<>(PrimarySkillType.class);
        final Item[] item = new Item[1];
        final float[] expected = new float[1];
        final int[] seam = new int[1];
        final int[] uses = new int[1];
        final int[] waited = new int[1];
        final int[] polls = new int[1];
        final String[] seen = {"never polled"};
        return Step.sequence(name, List.of(
                Step.server("a rod, Fishing levelled, rolls OFF", ctx -> {
                    Taming.home(ctx);
                    item[0] = caught.get();
                    final int row = row(received(item[0]));
                    expected[0] = pays ? scaledXp(PrimarySkillType.FISHING, row) : 0.0F;
                    levelThatHolds(ctx, PrimarySkillType.FISHING, scaledXp(PrimarySkillType.FISHING, row) + 1.0F);
                    ctx.holdInMainHand(rod(ctx));
                    ctx.clearAround(ctx.origin(), 24.0D);
                    require(ctx.player().fishing == null, "a hook from an earlier cast is still out");
                    Rolls.set(Rolls.Mode.OFF);
                    before.clear();
                    before.putAll(ctx.skillSnapshot());
                    ctx.remember(key + ".hit", false);
                }),
                Step.untilClient("the client is at the arena", ScenarioContext::clientAtOrigin, 100,
                        Verdict.Kind.INCONCLUSIVE),
                // 🔴 The cast is the client's own key press, and the client casts only a rod it knows it holds: the
                // first cast of a scenario once came right after the server put the rod in hand, before the client
                // had the slot, and no hook left (§87.C5a grid, forge-26.2).
                Step.untilClient("the client holds the rod", ctx -> ctx.minecraft().player != null
                        && ctx.minecraft().player.getMainHandItem().is(Items.FISHING_ROD), 100,
                        Verdict.Kind.INCONCLUSIVE),
                Step.repeat(key, CASTS, () -> Step.sequence("cast", List.of(
                        Step.client("count from zero", ctx -> polls[0] = 0),
                        Ranged.holdUse("cast", ctx -> 1, ctx -> Ranged.aim(ctx, CAST_PITCH)),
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
                        }, CAST_TIMEOUT_TICKS + 5, Verdict.Kind.INCONCLUSIVE),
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
                                    require(!hook.onGround(), "the cast landed outside the pool: " + seen[0]);
                                    waited[0]++;
                                    if (((FishingHookProbeAccessor) hook).mcmmoScenario$nibble() > 0) {
                                        FORCED.set(new ItemStack(item[0]));
                                        seam[0] = SEAM.get();
                                        uses[0] = ctx.forwards("useItem");
                                        polls[0] = 0;
                                        return true;
                                    }
                                    return false;
                                }, BITE_TIMEOUT_TICKS, Verdict.Kind.INCONCLUSIVE, () -> seen[0]),
                                Ranged.holdUse("reel in", ctx -> 1, ctx -> Ranged.aim(ctx, CAST_PITCH)),
                                Ranged.letGo(),
                                // A reel that missed the bite catches nothing, reaches no seam, and is cast again.
                                Step.untilServer("the reel reaches mcMMO's catch seam", ctx -> {
                                    if (SEAM.get() > seam[0] && ctx.forwards("useItem") > uses[0]) {
                                        ctx.remember(key + ".hit", true);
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
                        "no reel reached mcMMO's catch seam"),
                Step.untilServer("the catch arrives", ctx -> {
                    final Item want = received(item[0]);
                    final int got = ctx.countItems(want, ctx.origin(), 24.0D);
                    final int original = want == item[0] ? 0 : ctx.countItems(item[0], ctx.origin(), 24.0D);
                    seen[0] = got + " " + BuiltInRegistries.ITEM.getKey(want).getPath() + ", " + original + " "
                            + BuiltInRegistries.ITEM.getKey(item[0]).getPath();
                    return got >= 1 && original == 0;
                }, ARRIVAL_TIMEOUT_TICKS, Verdict.Kind.FAIL, () -> "a catch of "
                        + BuiltInRegistries.ITEM.getKey(item[0]).getPath() + " should arrive as "
                        + BuiltInRegistries.ITEM.getKey(received(item[0])).getPath() + "; seen " + seen[0]),
                Step.server("score the catch", ctx -> {
                    Rolls.set(Rolls.Mode.NATURAL);
                    final float gained = ctx.xp(PrimarySkillType.FISHING);
                    final List<String> others = ctx.movedSince(before).stream()
                            .filter(line -> !line.startsWith(PrimarySkillType.FISHING + " ")).toList();
                    check(others.isEmpty(), "the catch moved " + others);
                    check(Math.abs(gained - expected[0]) < 0.001F, "Fishing gained " + gained + " for a catch of "
                            + BuiltInRegistries.ITEM.getKey(item[0]).getPath() + " (arrived as "
                            + BuiltInRegistries.ITEM.getKey(received(item[0])).getPath() + ", row "
                            + row(received(item[0])) + "); " + (pays ? "it pays " + expected[0] : "it must pay nothing"));
                    ctx.note(name + ": bit after " + waited[0] + " ticks in the water, cast "
                            + ctx.recallInt(key + ".rounds") + "x, paid " + gained);
                    final FishingHook hook = ctx.player().fishing;
                    if (hook != null) {
                        hook.discard();
                    }
                })));
    }
}
