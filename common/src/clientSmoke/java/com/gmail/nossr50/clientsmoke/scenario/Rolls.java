package com.gmail.nossr50.clientsmoke.scenario;

import java.util.OptionalDouble;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * What {@code RollDraw.next()} returns while a scenario runs (TODO.md §87.A decision 4), set through
 * {@code RollDrawProbeMixin}. The two fixed modes are §87.A M1′'s: ON fires every chance above zero and never a zero
 * one (a rank-locked sub-skill stays off), OFF fires only a guaranteed one. {@code RollDrawTest} pins both against the
 * comparison in {@code RollDraw.succeeds}: a roll of chance p against draw d succeeds when {@code p >= d}.
 *
 * <p>{@link #force(double)} pins a RATE (§87.B revised, point 3): a draw just below the chance the config promises
 * must fire and one just above must not, so the chance mcMMO actually compares is the configured one, exactly.
 */
public final class Rolls {

    public enum Mode {
        NATURAL(Double.NaN), ON(Double.MIN_VALUE), OFF(1.0D);

        private final double draw;

        Mode(double draw) {
            this.draw = draw;
        }
    }

    /** Either side of an expected chance: far below any real rate bug, far above double rounding. */
    public static final double BOUNDARY = 1e-9D;

    /** NaN = the natural draw. */
    private static volatile double draw = Double.NaN;
    private static final AtomicInteger FORCED = new AtomicInteger();

    private Rolls() {
    }

    public static void set(Mode mode) {
        draw = mode.draw;
    }

    /** Every roll draws exactly {@code value} until the next {@link #set} or {@code force}. */
    public static void force(double value) {
        if (!(value > 0.0D && value <= 1.0D)) {
            throw new IllegalArgumentException("a forced draw must be in (0, 1]: " + value);
        }
        draw = value;
    }

    /**
     * Whether every roll is OFF. Also read by {@code FishingTreasureProbeMixin}: the Treasure Hunter roll draws from
     * the JVM's own random, not {@code RollDraw}, so OFF pins it to "no treasure" there (TODO.md §87.C5a, call 4).
     */
    public static boolean isOff() {
        return draw == Mode.OFF.draw;
    }

    /** How many draws were forced in this JVM: a scenario that expects a roll reads it before and after. */
    public static int forcedDraws() {
        return FORCED.get();
    }

    /** The mixin's question: the forced draw, or empty to let the natural one through. */
    public static OptionalDouble forcedDraw() {
        final double current = draw;
        if (Double.isNaN(current)) {
            return OptionalDouble.empty();
        }
        FORCED.incrementAndGet();
        return OptionalDouble.of(current);
    }
}
