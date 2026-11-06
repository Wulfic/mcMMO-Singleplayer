package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.requireUnthrottledXp;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * Fishing's XP path (TODO.md §87.C5a): one real cast, wait and reel per Fishing row, plus a junk item and a vanilla
 * treasure that the override turns into a salmon; creative pays nothing. Every scenario asserts a payment, so none can
 * pass under the unhooked control (the control half of {@code FishingCatchProbeMixin}).
 */
final class FishingScenarios {

    /** Six casts at about 7 s a bite, each allowed up to 90 s and three casts: generous. */
    private static final int TIMEOUT_TICKS = 20 * 60 * 15;

    private FishingScenarios() {
    }

    static List<Scenario> all() {
        return List.of(everyCatch(), creativePaysNothing());
    }

    private static void arena(ScenarioContext ctx) {
        requireUnthrottledXp();
        Fishing.dig(ctx);
    }

    /**
     * Every item with a Fishing row (call 1), then a junk item (a bowl) and a vanilla treasure (a name tag): each is
     * caught, arrives as {@link Fishing#received} and pays that item's row. With the shipped override on, the last two
     * arrive as a salmon and pay Salmon's row; with it off they arrive as themselves and pay nothing.
     */
    static Scenario everyCatch() {
        return new Scenario("fishing.xp.every_catch", "the junk and treasure catches: what the override does to them",
                TIMEOUT_TICKS, List.of(
                Step.server("the arena: a pool", FishingScenarios::arena),
                Step.each("catch", ctx -> {
                    final List<Item> items = new ArrayList<>(Fishing.rowItems());
                    Verdict.require(!items.isEmpty(), "experience.yml has no Fishing row above 0");
                    items.add(Items.BOWL);
                    items.add(Items.NAME_TAG);
                    return items;
                }, item -> BuiltInRegistries.ITEM.getKey(item).getPath(),
                        item -> Fishing.scoredCatch(BuiltInRegistries.ITEM.getKey(item).getPath(), () -> item, true)),
                Step.server("fill the pool in", Fishing::fillIn)));
    }

    /** A creative catch pays nothing (§87.A M3); the same player in survival is paid, which keeps it red under the control. */
    static Scenario creativePaysNothing() {
        return new Scenario("fishing.xp.creative", "the same player, switched to survival, is paid", TIMEOUT_TICKS,
                List.of(
                Step.server("the arena: a pool; creative", ctx -> {
                    arena(ctx);
                    ctx.player().setGameMode(GameType.CREATIVE);
                }),
                Step.untilClient("the client plays in CREATIVE", c -> c.minecraft().gameMode != null
                        && c.minecraft().gameMode.getPlayerMode() == GameType.CREATIVE, 100, Verdict.Kind.INCONCLUSIVE),
                Fishing.scoredCatch("cod, in creative", () -> Items.COD, false),
                Step.server("back to survival", ctx -> ctx.player().setGameMode(GameType.SURVIVAL)),
                Step.untilClient("the client plays in SURVIVAL", ScenarioContext::clientInSurvival, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Fishing.scoredCatch("cod, in survival", () -> Items.COD, true),
                Step.server("fill the pool in", Fishing::fillIn)));
    }
}
