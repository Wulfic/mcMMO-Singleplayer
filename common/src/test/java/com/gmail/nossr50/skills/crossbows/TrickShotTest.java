package com.gmail.nossr50.skills.crossbows;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Trick Shot's geometry (TODO.md §87.E8, E8-M1): upstream's {@code v - 2(v.n)n} reflection and its first-bounce angle,
 * the angle between the arrow's travel and the face's INWARD normal. A head-on hit is 0 and sticks; a glancing one is
 * near 90 degrees and bounces; 45 degrees is the edge.
 */
class TrickShotTest {

    private static final double EPS = 1e-12D;

    @Test
    void aFloorHitReflectsUpAndKeepsItsHorizontalTravel() {
        assertArrayEquals(new double[] {2.0D, 1.0D, -0.5D}, TrickShot.reflect(2.0D, -1.0D, -0.5D, 0, 1, 0), EPS);
    }

    @Test
    void eachFaceReflectsOnlyItsOwnAxis() {
        final double[] v = {1.0D, -2.0D, 3.0D};
        assertArrayEquals(new double[] {-1.0D, -2.0D, 3.0D}, TrickShot.reflect(v[0], v[1], v[2], -1, 0, 0), EPS,
                "west face");
        assertArrayEquals(new double[] {-1.0D, -2.0D, 3.0D}, TrickShot.reflect(v[0], v[1], v[2], 1, 0, 0), EPS,
                "east face: the sign of the normal does not matter to a reflection");
        assertArrayEquals(new double[] {1.0D, 2.0D, 3.0D}, TrickShot.reflect(v[0], v[1], v[2], 0, 1, 0), EPS, "up");
        assertArrayEquals(new double[] {1.0D, -2.0D, -3.0D}, TrickShot.reflect(v[0], v[1], v[2], 0, 0, -1), EPS,
                "north face");
    }

    @Test
    void aReflectionKeepsTheSpeed() {
        final double[] r = TrickShot.reflect(0.3D, -2.9D, 1.1D, 0, 1, 0);
        assertEquals(Math.sqrt(0.09D + 8.41D + 1.21D), Math.sqrt(r[0] * r[0] + r[1] * r[1] + r[2] * r[2]), EPS);
    }

    @Test
    void headOnIsZeroAndAGrazeIsNearlyNinety() {
        assertEquals(0.0D, TrickShot.incidenceAngle(0, -3.0D, 0, 0, 1, 0), EPS, "straight down onto a floor");
        assertEquals(Math.toRadians(89.0D), TrickShot.incidenceAngle(Math.cos(Math.toRadians(1.0D)),
                -Math.sin(Math.toRadians(1.0D)), 0, 0, 1, 0), 1e-9D, "1 degree below level");
    }

    @Test
    void theFortyFiveDegreeEdgeIsMeasuredFromTheInwardNormal() {
        final double steep = TrickShot.incidenceAngle(1.0D, -1.0001D, 0, 0, 1, 0);
        final double glancing = TrickShot.incidenceAngle(1.0001D, -1.0D, 0, 0, 1, 0);
        assertTrue(steep < TrickShot.MIN_FIRST_ANGLE, "a hair steeper than 45: " + Math.toDegrees(steep));
        assertTrue(glancing > TrickShot.MIN_FIRST_ANGLE, "a hair shallower than 45: " + Math.toDegrees(glancing));
        assertEquals(Math.PI / 4.0D, TrickShot.MIN_FIRST_ANGLE, 0.0D);
    }

    @Test
    void anAngleIsNotANumberWhenEitherVectorIsZero() {
        assertTrue(Double.isNaN(TrickShot.incidenceAngle(0, 0, 0, 0, 1, 0)), "a still arrow");
        assertTrue(Double.isNaN(TrickShot.incidenceAngle(1, 0, 0, 0, 0, 0)), "no face");
    }

    @Test
    void aReflectionOffNoFaceIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> TrickShot.reflect(1, -1, 0, 0, 0, 0));
    }

    @Test
    void theRelaunchIsUpstreamsSpeedAndSpread() {
        // Owner ruling 35: upstream's spawnArrow(origin, reflected, 1, 1).
        assertEquals(1.0F, TrickShot.RELAUNCH_SPEED, 0.0F);
        assertEquals(1.0F, TrickShot.RELAUNCH_SPREAD, 0.0F);
    }
}
