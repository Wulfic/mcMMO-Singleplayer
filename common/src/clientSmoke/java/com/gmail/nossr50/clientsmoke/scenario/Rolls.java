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
 *
 * <p>{@link #cycle(double...)} hands out a repeating PATTERN (TODO.md §87.E2b): one constant draw cannot make a roll
 * of chance a succeed and the next roll, of a larger chance b, fail, and Arcane Forging's "kept, one level lower" and
 * Arcane Salvage's "one level lower" both need exactly that (E2b-M6).
 */
public final class Rolls {

    public enum Mode {
        NATURAL(Double.NaN), ON(Double.MIN_VALUE), OFF(1.0D);

        private final double draw;

        Mode(double draw) {
            this.draw = draw;
        }

        /** The draw this mode forces, for a {@link #cycle} built from the modes. */
        double draw() {
            return draw;
        }
    }

    /** Either side of an expected chance: far below any real rate bug, far above double rounding. */
    public static final double BOUNDARY = 1e-9D;

    /** NaN = the natural draw. */
    private static volatile double draw = Double.NaN;
    private static final AtomicInteger FORCED = new AtomicInteger();
    /** Null = no pattern; otherwise every draw is the next element of it, wrapping, until the next set / force. */
    private static volatile double[] pattern;
    private static final AtomicInteger NEXT = new AtomicInteger();

    private Rolls() {
    }

    public static void set(Mode mode) {
        pattern = null;
        draw = mode.draw;
    }

    /** Every roll draws exactly {@code value} until the next {@link #set} or {@code force}. */
    public static void force(double value) {
        requireDraw(value);
        pattern = null;
        draw = value;
    }

    /**
     * Roll i draws {@code draws[i % draws.length]}, from the first roll after this call until the next {@link #set} or
     * {@link #force}. A scenario reads {@link #forcedDraws()} around the action to prove the pattern stayed aligned.
     */
    public static void cycle(double... draws) {
        if (draws.length == 0) {
            throw new IllegalArgumentException("a draw pattern needs at least one draw");
        }
        for (double value : draws) {
            requireDraw(value);
        }
        NEXT.set(0);
        pattern = draws.clone();
    }

    private static void requireDraw(double value) {
        if (!(value > 0.0D && value <= 1.0D)) {
            throw new IllegalArgumentException("a forced draw must be in (0, 1]: " + value);
        }
    }

    /**
     * Whether every roll is OFF. Also read by {@code FishingTreasureProbeMixin}: the Treasure Hunter roll draws from
     * the JVM's own random, not {@code RollDraw}, so OFF pins it to "no treasure" there (TODO.md §87.C5a, call 4).
     */
    public static boolean isOff() {
        return pattern == null && draw == Mode.OFF.draw;
    }

    /** How many draws were forced in this JVM: a scenario that expects a roll reads it before and after. */
    public static int forcedDraws() {
        return FORCED.get();
    }

    /** The mixin's question: the forced draw, or empty to let the natural one through. */
    public static OptionalDouble forcedDraw() {
        final double[] cycle = pattern;
        if (cycle != null) {
            FORCED.incrementAndGet();
            return OptionalDouble.of(cycle[Math.floorMod(NEXT.getAndIncrement(), cycle.length)]);
        }
        final double current = draw;
        if (Double.isNaN(current)) {
            return OptionalDouble.empty();
        }
        FORCED.incrementAndGet();
        return OptionalDouble.of(current);
    }
}
