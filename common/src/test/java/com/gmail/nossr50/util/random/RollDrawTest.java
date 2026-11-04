package com.gmail.nossr50.util.random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Pins the two draws the scenario probe forces (TODO.md §87.A M1′). If one of these fails, the comparison in
 * {@link RollDraw#succeeds(double, double)} changed, and the probe's ON / OFF draws must be re-derived with it.
 */
class RollDrawTest {

    private static final int DRAWS = 100_000;

    @Test
    void theNaturalDrawStaysInTheUnitInterval() {
        for (int i = 0; i < DRAWS; i++) {
            final double draw = RollDraw.next();
            assertTrue(draw >= 0.0D && draw < 1.0D, "draw " + i + " was " + draw);
        }
    }

    @Test
    void theForcedOnDrawFiresEveryPositiveChanceAndNeverAZeroOne() {
        assertFalse(RollDraw.succeeds(0.0D, Double.MIN_VALUE), "a rank-locked (zero) chance fired under the ON draw");
        assertTrue(RollDraw.succeeds(Double.MIN_VALUE, Double.MIN_VALUE), "the smallest positive chance did not fire");
        assertTrue(RollDraw.succeeds(0.01D, Double.MIN_VALUE));
        assertTrue(RollDraw.succeeds(1.0D, Double.MIN_VALUE));
    }

    @Test
    void theForcedOffDrawFiresOnlyAGuaranteedChance() {
        assertFalse(RollDraw.succeeds(0.0D, 1.0D));
        assertFalse(RollDraw.succeeds(0.999D, 1.0D));
        assertTrue(RollDraw.succeeds(1.0D, 1.0D), "a guaranteed effect (chance 1) did not fire under the OFF draw");
        assertTrue(RollDraw.succeeds(50.0D, 1.0D));
    }

    @Test
    void aChanceThatReachesTheDrawSucceeds() {
        assertTrue(RollDraw.succeeds(0.5D, 0.5D));
        assertFalse(RollDraw.succeeds(0.5D, Math.nextUp(0.5D)));
    }

    @Test
    void probabilityKeepsItsFixedOutcomesOnNaturalDraws() {
        int fired = 0;
        for (int i = 0; i < DRAWS; i++) {
            if (Probability.ALWAYS_FAILS.evaluate()) {
                fired++;
            }
            assertTrue(Probability.ALWAYS_SUCCEEDS.evaluate(), "ALWAYS_SUCCEEDS failed on draw " + i);
        }
        assertEquals(0, fired, "a zero probability fired in " + DRAWS + " natural draws");
    }
}
