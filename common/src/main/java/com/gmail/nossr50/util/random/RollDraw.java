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
 */
public final class RollDraw {

    private RollDraw() {
    }

    /** A draw in {@code [0, 1)}. */
    static double next() {
        return ThreadLocalRandom.current().nextDouble(1D);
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
