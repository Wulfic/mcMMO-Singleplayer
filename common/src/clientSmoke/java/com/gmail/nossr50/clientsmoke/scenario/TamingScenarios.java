package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.BlockSweeps.requireUnthrottledXp;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;

import java.util.List;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;

/**
 * Taming's XP path (TODO.md §87.C5a): every Animal_Taming row tamed the way vanilla lets a player tame it, through
 * interact packets; the owner's spawn-origin ruling (C5-M4); creative pays nothing. Every scenario asserts a payment,
 * so none can pass under the unhooked control ({@code ControlTamingProbeMixin}).
 */
final class TamingScenarios {

    /** Twenty-odd creatures, a parrot's 1-in-10 feeds and the horses' rides: minutes. */
    private static final int TIMEOUT_TICKS = 20 * 60 * 10;

    /** A spawn origin and whether taming a creature of it pays (the ruling, restated here, not read from mcMMO). */
    private record Origin(EntitySpawnReason reason, boolean pays) {
    }

    private TamingScenarios() {
    }

    static List<Scenario> all() {
        return List.of(everyAnimal(), origin(), creativePaysNothing());
    }

    private static void arena(ScenarioContext ctx) {
        requireUnthrottledXp();
        Mobs.clear(ctx);
    }

    /**
     * Every creature with an Animal_Taming row, and every one vanilla tames (call 1): tamed through its route (C5-M1),
     * paid its row once, and nothing for a failed feed; Trader Llama (no row) pays nothing. A row vanilla can never pay
     * is skipped with the measured reason (C5-M2); a row with neither a route nor a reason FAILS.
     */
    static Scenario everyAnimal() {
        return new Scenario("taming.xp.every_animal", "every failed feed pays nothing; Trader Llama (no row) pays "
                + "nothing", TIMEOUT_TICKS, List.of(
                Step.server("the arena", TamingScenarios::arena),
                Step.each("animal", ctx -> Taming.sweep(), path -> path, path -> {
                    if (!Taming.hasRoute(path)) {
                        final String why = Taming.NEVER_TAMED.get(path);
                        return Step.server("no taming route", ctx -> {
                            check(why != null, "experience.yml pays " + Taming.row(path) + " for taming a " + path
                                    + ", and no route to tame one was measured (TODO.md §87.C5a, C5-M1)");
                            Verdict.testableOnlyIf(false, why);
                        });
                    }
                    return Taming.scoredTame(path, Taming.of(path), Taming.spawned(path, EntitySpawnReason.NATURAL),
                            true);
                })));
    }

    /**
     * The owner's ruling (C5-M4): a wolf placed by a spawn egg, /summon or a dispenser, or made by a spawner, pays
     * nothing when tamed; a bred one and a structure's pay, as in legacy; then a natural one pays.
     */
    static Scenario origin() {
        final List<Origin> origins = List.of(
                new Origin(EntitySpawnReason.SPAWN_ITEM_USE, false),
                new Origin(EntitySpawnReason.COMMAND, false),
                new Origin(EntitySpawnReason.DISPENSER, false),
                new Origin(EntitySpawnReason.SPAWNER, false),
                new Origin(EntitySpawnReason.BREEDING, true),
                new Origin(EntitySpawnReason.STRUCTURE, true),
                new Origin(EntitySpawnReason.NATURAL, true));
        return new Scenario("taming.xp.origin", "the natural wolf: the same tame pays", TIMEOUT_TICKS, List.of(
                Step.server("the arena", TamingScenarios::arena),
                Step.each("origin", ctx -> origins, o -> o.reason().name(), o -> Taming.scoredTame(
                        "wolf from " + o.reason().name(), Taming.of("wolf"), Taming.spawned("wolf", o.reason()),
                        o.pays()))));
    }

    /** A creative tame pays nothing (§87.A M3); the same player in survival is paid, which keeps it red under the control. */
    static Scenario creativePaysNothing() {
        return new Scenario("taming.xp.creative", "the same player, switched to survival, is paid", TIMEOUT_TICKS,
                List.of(
                Step.server("the arena; creative", ctx -> {
                    arena(ctx);
                    ctx.player().setGameMode(GameType.CREATIVE);
                }),
                Step.untilClient("the client plays in CREATIVE", c -> c.minecraft().gameMode != null
                        && c.minecraft().gameMode.getPlayerMode() == GameType.CREATIVE, 100, Verdict.Kind.INCONCLUSIVE),
                Taming.scoredTame("wolf, in creative", Taming.of("wolf"),
                        Taming.spawned("wolf", EntitySpawnReason.NATURAL), false),
                Step.server("back to survival", ctx -> ctx.player().setGameMode(GameType.SURVIVAL)),
                Step.untilClient("the client plays in SURVIVAL", ScenarioContext::clientInSurvival, 100,
                        Verdict.Kind.INCONCLUSIVE),
                Taming.scoredTame("wolf, in survival", Taming.of("wolf"),
                        Taming.spawned("wolf", EntitySpawnReason.NATURAL), true)));
    }
}
