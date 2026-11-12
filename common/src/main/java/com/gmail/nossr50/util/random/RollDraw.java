package com.gmail.nossr50.util.random;

import java.util.concurrent.ThreadLocalRandom;

/**
 * The one random draw behind every {@link Probability} roll. It lives in a concrete class, not in the interface, so
 * that one method decides every chance sub-skill (TODO.md §87.A M1).
 *
 * <p>The scenario probe (never in mcMMO's jar) forces {@link #next()} to a fixed value. Its two forced draws lean on
 * {@link #succeeds(double, double)}'s {@code >=}: a draw of {@link Double#MIN_VALUE} succeeds exactly when the
 * probability is above zero, and a draw of {@code 1.0} only when it is at least one. ⚠️ A draw of {@code 0.0} would
 * pass a probability of zero, so a rank-locked sub-skill would "fire" (§87.A M1′). Change the comparison and
 * {@code RollDrawTest} fails, which is the cue to re-check the probe's draws.
 *
 * <p>{@link #draw()} and {@link #index(int)} hand the same draw to a caller that walks a table of its own rather than
 * rolling one chance: Fishing's treasure and Magic Hunter curves, a bucket pick, Shake's drop (TODO.md §87.E3a). They
 * exist so those decisions can be forced too; the distribution is the one {@code ThreadLocalRandom} gave them before.
 */
public final class RollDraw {

    private RollDraw() {
    }

    /** A draw in {@code [0, 1)}. */
    static double next() {
        return ThreadLocalRandom.current().nextDouble(1D);
    }

    /** A draw in {@code [0, 1)}, for a caller that walks its own cumulative table (scale it, never compare it raw). */
    public static double draw() {
        return next();
    }

    /**
     * An index in {@code [0, bound)}, uniform like {@code nextInt(bound)} (each index's share differs from
     * {@code 1 / bound} by at most {@code bound / 2^53}).
     *
     * @throws IllegalArgumentException when {@code bound} is not positive, as {@code nextInt} does
     */
    public static int index(int bound) {
        return index(bound, next());
    }

    /**
     * The index a draw selects: {@code floor(draw × bound)}, clamped to the last index. A natural draw never reaches 1,
     * so the clamp only ever meets the probe's forced {@code 1.0}, which therefore picks the LAST entry.
     */
    static int index(int bound, double draw) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound must be positive: " + bound);
        }
        return Math.min((int) (draw * bound), bound - 1);
    }

    /** A roll of {@code probability} against a fresh draw. */
    static boolean succeeds(double probability) {
        return succeeds(probability, next());
    }

    /** A roll of {@code probability} against {@code draw}: it succeeds when the probability reaches the draw. */
    static boolean succeeds(double probability, double draw) {
        return probability >= draw;
    }
}
