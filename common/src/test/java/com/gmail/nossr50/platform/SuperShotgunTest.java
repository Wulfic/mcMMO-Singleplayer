package com.gmail.nossr50.platform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

/**
 * Super Shotgun's fan (TODO.md 88.E E.3): the extras sit outside the crossbow's own spread, alternating sides, one
 * step apart, so the ability stacks with Multishot instead of doubling up on Multishot's bolts.
 */
class SuperShotgunTest {

    @Test
    void withoutMultishotFourExtrasFlyAtTenAndTwentyEitherSide() {
        // One bolt loaded: vanilla's outermost is the aim itself. The approved design: +-10, +-20.
        assertArrayEquals(new float[] {10.0F, -10.0F, 20.0F, -20.0F}, SuperShotgun.extraAngles(4, 0.0F, 10.0F), 1e-6F);
    }

    @Test
    void withMultishotTheFanStartsOutsideMultishotsOwnBolts() {
        // Multishot's three bolts fly at 0 and +-10, so the extras go to +-20 and +-30: seven bolts, 10 degrees apart.
        assertArrayEquals(new float[] {20.0F, -20.0F, 30.0F, -30.0F}, SuperShotgun.extraAngles(4, 10.0F, 10.0F),
                1e-6F);
    }

    @Test
    void anOddCountPutsTheLastBoltOnTheFirstSide() {
        assertArrayEquals(new float[] {5.0F, -5.0F, 10.0F}, SuperShotgun.extraAngles(3, 0.0F, 5.0F), 1e-6F);
        assertArrayEquals(new float[] {12.5F}, SuperShotgun.extraAngles(1, 0.0F, 12.5F), 1e-6F);
        assertArrayEquals(new float[0], SuperShotgun.extraAngles(0, 0.0F, 10.0F), 1e-6F);
    }
}
