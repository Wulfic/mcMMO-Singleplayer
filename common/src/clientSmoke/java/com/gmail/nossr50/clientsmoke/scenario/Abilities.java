package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.mixin.TickSchedulerEntryProbeAccessor;
import com.gmail.nossr50.clientsmoke.scenario.mixin.TickSchedulerProbeAccessor;
import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.datatypes.skills.SuperAbilityType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.runnables.skills.AbilityDisableTask;
import com.gmail.nossr50.runnables.skills.ToolLowerTask;
import com.gmail.nossr50.util.player.PlayerLevelUtils;
import com.gmail.nossr50.util.skills.RankUtils;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * The super-ability gesture and its clock, for the 87.D scenarios (TODO.md §87.D): a right-click that readies (or must
 * not ready) a tool, the ability's length restated from the config (D-M3), and the settle every ability scenario ends
 * with. Restated here, never called from mcMMO: a scenario that read mcMMO's own duration would grade mcMMO against
 * itself.
 */
final class Abilities {

    /** {@code ToolLowerTask}'s delay: a readied tool lowers 4 s after the ready (§87.D D-M2). */
    static final int LOWER_TICKS = 4 * 20;
    /** A bound on any ability's length here (the levels used stay under 20 s), so a FAIL, not a hang. */
    static final int END_TIMEOUT_TICKS = 20 * 60;
    /**
     * Server ticks either side of a measured bracket the true length may lie (§87.D1): a poll runs between ticks, so
     * which tick it reads is off by one at either end.
     */
    static final int BRACKET_SLACK_TICKS = 1;
    /**
     * The widest bracket a length may be judged in (§87.D1): the true length is inside it, so a length off by more than
     * the width falls outside; at 20 or wider a length one second off could hide inside, and the measurement is
     * INCONCLUSIVE, never a PASS. 15 = the widest seen (11, the first activation after the world join, when the client
     * stalls; every other read 5 – 9, run 3) plus headroom, still under 20.
     */
    static final int MAX_BRACKET_TICKS = 15;

    private Abilities() {
    }

    /** {@code ability}'s unlock level, and never below the early-game cutoff (as Super Breaker's scenario, §87.B). */
    static int unlock(SuperAbilityType ability) {
        return Math.max(RankUtils.getSuperAbilityUnlockRequirement(ability),
                Math.max(1, PlayerLevelUtils.EARLY_GAME_CUTOFF));
    }

    /**
     * {@code ability}'s length in seconds at {@code level}, restated from advanced.yml and config.yml (§87.D D-M3):
     * {@code 2 + min(CapLevel, level) / IncreaseLevel}, a CapLevel of 0 or below meaning none, then capped at
     * {@code Abilities.Max_Seconds.<ability>} unless that is 0.
     */
    static int seconds(SuperAbilityType ability, int level) {
        final AdvancedConfig advanced = McMMOMod.getAdvancedConfig();
        final int increase = advanced.getAbilityLength();
        final int cap = advanced.getAbilityLengthCap();
        final int base = 2 + (cap > 0 ? Math.min(cap, level) : level) / increase;
        final int max = McMMOMod.getGeneralConfig().getMaxLength(ability);
        return max != 0 ? Math.min(base, max) : base;
    }

    /** Server thread: the lowest level from {@code min} up where {@code gain} completes no level. */
    static int levelHolding(ScenarioContext ctx, PrimarySkillType skill, int min, float gain) {
        final PlayerProfile profile = ctx.profile();
        int level = min;
        ctx.setLevel(skill, level);
        while (profile.getXpToLevel(skill) <= gain) {
            require(level < 10_000, "no " + skill + " level below 10000 holds a gain of " + gain + " XP");
            ctx.setLevel(skill, ++level);
        }
        return level;
    }

    /** A right-click on {@code face} of the block at {@code pos}: a real use-on packet. */
    static Step rightClick(String what, Function<ScenarioContext, BlockPos> pos, Direction face) {
        return Actions.useItemOn(what, pos, face);
    }

    /**
     * Server thread: {@code ticks} is a length the server really took, judged in a bracket (§87.D1). Every server read
     * is a poll the client posts once per client tick, so neither end is read on the tick it happens: the start lies in
     * [{@code before}, {@code firstOn}] (the read just before the action, the first read that saw it), the end in
     * ({@code lastOn}, {@code firstOff}], each ±{@link #BRACKET_SLACK_TICKS}. FAIL when {@code ticks} is outside it;
     * INCONCLUSIVE when it is wider than {@link #MAX_BRACKET_TICKS}. Returns the bracket, for the note.
     */
    static String within(String what, int ticks, int before, int firstOn, int lastOn, int firstOff) {
        final int shortest = lastOn - firstOn - BRACKET_SLACK_TICKS;
        final int longest = firstOff - before + BRACKET_SLACK_TICKS;
        final String bracket = shortest + " .. " + longest + " server ticks";
        check(ticks >= shortest && ticks <= longest, what + " lasted " + bracket + ", which cannot be " + ticks);
        require(longest - shortest <= MAX_BRACKET_TICKS, what + ": the client polled too slowly to tell: " + bracket
                + " is wider than " + MAX_BRACKET_TICKS);
        return bracket;
    }

    /** {@link #rightClick}, then {@code tool} is readied (FAIL when not). */
    static Step readies(String what, Function<ScenarioContext, BlockPos> pos, Direction face, ToolType tool) {
        return Step.sequence(what, List.of(rightClick(what, pos, face),
                Step.server("the " + tool + " is ready", ctx -> check(ctx.mmo().getToolPreparationMode(tool),
                        what + " did not ready the " + tool))));
    }

    /** {@link #rightClick}, then {@code tool} is not readied (FAIL when it is). */
    static Step readiesNothing(String what, Function<ScenarioContext, BlockPos> pos, Direction face, ToolType tool) {
        return Step.sequence(what, List.of(rightClick(what, pos, face),
                Step.server("the " + tool + " is not ready", ctx -> check(!ctx.mmo().getToolPreparationMode(tool),
                        what + " readied the " + tool))));
    }

    /** Server: {@code ability} is on (FAIL when not). */
    static Step on(SuperAbilityType ability, String after) {
        return Step.server(ability + " is on", ctx -> check(ctx.mmo().getAbilityMode(ability),
                after + " did not turn " + ability + " on"));
    }

    /** Server: {@code ability} is off (FAIL when on). */
    static Step off(SuperAbilityType ability, String after) {
        return Step.server(ability + " is off", ctx -> check(!ctx.mmo().getAbilityMode(ability),
                after + " turned " + ability + " on"));
    }

    /** Wait until {@code ability} ends on its own (FAIL past {@link #END_TIMEOUT_TICKS}). */
    static Step ends(SuperAbilityType ability) {
        return Step.untilServer(ability + " ends on its own", ctx -> !ctx.mmo().getAbilityMode(ability),
                END_TIMEOUT_TICKS, Verdict.Kind.FAIL);
    }

    /**
     * Server: {@code ability}'s stored deactivation moved {@code cooldown + 2} seconds into the past, so its cooldown is
     * over (§87.A M5: the cooldown is a wall-clock stamp; no 240 s wait).
     */
    static Step cooldownPassed(SuperAbilityType ability) {
        return Step.server("move " + ability + "'s cooldown into the past", ctx -> {
            final McMMOPlayer mmoPlayer = ctx.mmo();
            mmoPlayer.setAbilityDATS(ability, System.currentTimeMillis() - (ability.getCooldown() + 2L) * 1000L);
            require(!mmoPlayer.isAbilityOnCooldown(ability), "moving " + ability + "'s stored deactivation into the "
                    + "past did not end its cooldown");
        });
    }

    /**
     * The last step of every ability scenario: no ability on, no tool ready, and no {@code ToolLowerTask} or
     * {@code AbilityDisableTask} left in mcMMO's scheduler. Either outlives the scenario that scheduled it, and would
     * lower the next scenario's tool or end its ability early. Waiting for the tasks themselves, not for a delay
     * restated here: the delay is what a mutation changes (§87.D1 run 1: a 40 s lower task, left by a strike that had
     * already cleared the ready, lowered a later scenario's shovel and passed it). A tool that never lowers, or an
     * ability that never ends, is a FAIL.
     */
    static Step settle() {
        return untilQuiet("settle: no ability on, no tool ready, no ability task scheduled", Verdict.Kind.FAIL);
    }

    /**
     * The runner's first step for every scenario, before its reset (§87.D1): {@link #settle}'s wait, for whatever the
     * previous scenario left behind when it ended early. A reset turns an ability off but cannot cancel its disable
     * task, which would end the next scenario's ability early. INCONCLUSIVE, not FAIL, past the bound: the scenario
     * about to start has done nothing yet.
     */
    static Step quiet() {
        return untilQuiet("the previous scenario's abilities and lower tasks spent", Verdict.Kind.INCONCLUSIVE);
    }

    private static Step untilQuiet(String what, Verdict.Kind onTimeout) {
        final String[] seen = {"never polled"};
        return Step.untilServer(what, ctx -> {
            final McMMOPlayer mmoPlayer = ctx.mmo();
            for (SuperAbilityType ability : SuperAbilityType.values()) {
                if (mmoPlayer.getAbilityMode(ability)) {
                    seen[0] = ability + " still on";
                    return false;
                }
            }
            for (ToolType tool : ToolType.values()) {
                if (mmoPlayer.getToolPreparationMode(tool)) {
                    seen[0] = "the " + tool + " still ready";
                    return false;
                }
            }
            final int tasks = abilityTasks();
            seen[0] = tasks + " ToolLowerTask / AbilityDisableTask still scheduled";
            return tasks == 0;
        }, END_TIMEOUT_TICKS, onTimeout, () -> seen[0]);
    }

    /** Server thread: the {@code ToolLowerTask}s and {@code AbilityDisableTask}s in mcMMO's scheduler, live or not. */
    static int abilityTasks() {
        // TickScheduler is final, so javac refuses the cast to an interface it does not declare; the mixin adds it.
        final TickSchedulerProbeAccessor scheduler = (TickSchedulerProbeAccessor) (Object) McMMOMod.getScheduler();
        int count = 0;
        for (List<?> entries : List.of(scheduler.mcmmoScenario$active(), scheduler.mcmmoScenario$pending())) {
            for (Object entry : entries) {
                final Runnable task = ((TickSchedulerEntryProbeAccessor) entry).mcmmoScenario$task();
                if (task instanceof ToolLowerTask || task instanceof AbilityDisableTask) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * {@code inner} with the sneak key held down on the client, re-asserted every tick, and the server shown to see the
     * player sneaking before {@code inner} starts (INCONCLUSIVE when it never does). The runner lets go of it at the
     * verdict ({@link Travel#releaseKeys}).
     */
    static Step withShift(String what, Step inner) {
        final Step sneaking = Step.untilServer("the server sees the player sneaking",
                ctx -> ctx.player().isShiftKeyDown(), 40, Verdict.Kind.INCONCLUSIVE);
        return new Step() {
            private boolean seen;

            @Override
            public boolean tick(ScenarioContext ctx) {
                ctx.minecraft().options.keyShift.setDown(true);
                if (!seen) {
                    seen = sneaking.tick(ctx);
                    return false;
                }
                return inner.tick(ctx);
            }

            @Override
            public String what() {
                return what + " / " + (seen ? inner.what() : sneaking.what());
            }
        };
    }

    /** Client: the sneak key up, and the server shown to see the player upright (INCONCLUSIVE when it never does). */
    static Step letGoOfShift() {
        return Step.sequence("let go of Shift", List.of(
                Step.client("Shift up", ctx -> ctx.minecraft().options.keyShift.setDown(false)),
                Step.untilServer("the server sees the player upright", ctx -> !ctx.player().isShiftKeyDown(), 40,
                        Verdict.Kind.INCONCLUSIVE)));
    }
}
