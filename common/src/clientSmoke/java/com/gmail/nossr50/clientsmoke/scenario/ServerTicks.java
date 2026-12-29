package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.check;
import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;

/**
 * Readings taken at the end of every server tick (TODO.md §104 M5). A {@link Step} reads the server once per client tick,
 * so on a slow PC it reads several server ticks late: 8 of the 12 misses in 2.1.1's release proof were such a reading,
 * never mcMMO. What happens on a server tick is read here on that tick instead, however slow the client is. Fed by
 * {@code ServerTickProbeMixin}. Probe jars only.
 */
public final class ServerTicks {

    /**
     * How far a length read here may be from the true one: whether mcMMO's scheduler has already run when a tick is
     * sampled depends on the loader, and so does whether the action that started the length was handled inside the tick.
     */
    static final int SLACK_TICKS = 1;

    /** Something to read at the end of each server tick, on the server thread. */
    interface Sampler {

        /** Returns true once it has nothing left to read. */
        boolean sample(int tick);
    }

    private static final List<Sampler> SAMPLERS = new CopyOnWriteArrayList<>();

    private ServerTicks() {
    }

    /** {@code ServerTickProbeMixin}: server tick {@code tick} is over. */
    public static void ended(int tick) {
        for (Sampler sampler : SAMPLERS) {
            if (sampler.sample(tick)) {
                SAMPLERS.remove(sampler);
            }
        }
    }

    static void add(Sampler sampler) {
        SAMPLERS.add(sampler);
    }

    /** No reading outlives the scenario that asked for it. */
    static void reset() {
        SAMPLERS.clear();
    }

    /** Watch {@code condition}, false now, until it has turned on and off again. */
    static Watch watch(BooleanSupplier condition) {
        final Watch watch = new Watch(condition);
        add(watch);
        return watch;
    }

    /**
     * An effect of {@code length} ticks, given {@code elapsed} server ticks before it was read, has {@code left} ticks
     * left. INCONCLUSIVE when it was read after its end: nothing is left to judge.
     */
    static void checkLeft(String what, int left, int length, int elapsed) {
        requireInTime(what, length, elapsed);
        check(Math.abs(left - (length - elapsed)) <= SLACK_TICKS, what + " has " + left + " ticks left " + elapsed
                + " ticks after the hit; it lasts " + length);
    }

    /** INCONCLUSIVE when an effect of {@code length} ticks was read {@code elapsed} ticks after it began, past its end. */
    static void requireInTime(String what, int length, int elapsed) {
        require(elapsed < length, what + " was read " + elapsed + " ticks after the hit, past its " + length);
    }

    /** The server ticks a condition turned on and off. Written on the server thread, read on either. */
    static final class Watch implements Sampler {

        private final BooleanSupplier condition;
        private volatile int on = -1;
        private volatile int off = -1;
        private volatile RuntimeException thrown;

        private Watch(BooleanSupplier condition) {
            this.condition = condition;
        }

        @Override
        public boolean sample(int tick) {
            final boolean now;
            try {
                now = condition.getAsBoolean();
            } catch (RuntimeException e) {
                ScenarioRunner.LOGGER.error("mcMMO scenarios: a watched condition threw on the server thread", e);
                thrown = e;
                return true;
            }
            if (now && on < 0) {
                on = tick;
            }
            if (!now && on >= 0) {
                off = tick;
                return true;
            }
            return false;
        }

        /** Whether it has turned on and off again, or can no longer be read ({@link #lasted} then says so). */
        boolean over() {
            return off >= 0 || thrown != null;
        }

        /** Whether it has been on at all, also when it is over by now. */
        boolean wasOn() {
            return on >= 0;
        }

        /** The first tick it was seen off again. */
        int off() {
            return off;
        }

        /** FAIL unless it was on for {@code ticks} server ticks, within {@link #SLACK_TICKS}. Returns the length read. */
        String lasted(String what, int ticks) {
            check(thrown == null, what + " could not be read: " + thrown);
            check(on >= 0, what + " never turned on");
            check(off >= 0, what + " never turned off");
            final int length = off - on;
            check(Math.abs(length - ticks) <= SLACK_TICKS, what + " lasted " + length + " server ticks, not " + ticks);
            return length + " server ticks";
        }
    }
}
