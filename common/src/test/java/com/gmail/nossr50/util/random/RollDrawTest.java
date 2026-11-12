package com.gmail.nossr50.util.random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    void anIndexIsTheDrawsShareOfTheBoundClampedToTheLastEntry() {
        assertEquals(0, RollDraw.index(14, 0.0D));
        assertEquals(0, RollDraw.index(14, Double.MIN_VALUE), "the forced ON draw picks the first entry");
        assertEquals(13, RollDraw.index(14, Math.nextDown(1.0D)));
        assertEquals(13, RollDraw.index(14, 1.0D), "the forced OFF draw picks the last entry, never one past it");
        assertEquals(0, RollDraw.index(1, 1.0D), "a one-entry table has one index, whatever the draw");
        assertEquals(1, RollDraw.index(2, 0.5D));
        assertEquals(0, RollDraw.index(2, Math.nextDown(0.5D)));
        assertEquals(99, RollDraw.index(100, 0.995D), "Shake's integer roll: 0.995 is 99");
    }

    @Test
    void aBoundBelowOneIsRefusedLikeNextInt() {
        assertThrows(IllegalArgumentException.class, () -> RollDraw.index(0, 0.5D));
        assertThrows(IllegalArgumentException.class, () -> RollDraw.index(-3, 0.5D));
    }

    @Test
    void evenlySpacedDrawsFillEveryIndexEqually() {
        final int[] hits = new int[10];
        for (int i = 0; i < 1000; i++) {
            hits[RollDraw.index(10, i / 1000.0D)]++;
        }
        for (int index = 0; index < hits.length; index++) {
            assertEquals(100, hits[index], "index " + index + " took " + hits[index] + " of 1000 even draws");
        }
    }

    @Test
    void naturalIndicesStayInBounds() {
        for (int i = 0; i < DRAWS; i++) {
            final int index = RollDraw.index(7);
            assertTrue(index >= 0 && index < 7, "index " + i + " was " + index);
        }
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
