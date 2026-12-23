package com.gmail.nossr50.clientsmoke.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Gate 15's {@code alchemy.catalysis} expectation (TODO.md §103 M5), fed the brews the release proof measured.
 *
 * <p>Both stands start in the same tick and are first seen in the same poll, so both lengths lose the same start lag.
 * The old {@code twin / speed} divided that lag by the speed as well and failed a correct Catalysis whenever the lag
 * reached 2 ticks; these are the three that did, each a correct brew. The two broken shapes, Catalysis missing on the
 * owned stand and Catalysis on the unowned twin, must still fail.
 */
class CatalysisTimingTest {

    private static final double SPEED = 2.5D;

    private static boolean passes(long owned, long twin, long widestGap) {
        return Math.abs(owned - RepairAlchemyBonusScenarios.expectedOwnedTicks(twin, SPEED))
                <= RepairAlchemyBonusScenarios.tolerance(widestGap);
    }

    @Test
    void theMeasuredCorrectBrewsPass() {
        assertEquals(158.0D, RepairAlchemyBonusScenarios.expectedOwnedTicks(398, SPEED), 1e-9, "fabric 26.1.1");
        assertTrue(passes(158, 398, 1), "fabric 26.1.1: twin 398, owned 158 (old check: 159.2 +/- 1, failed)");
        assertTrue(passes(155, 396, 1), "neoforge 26.4.1: twin 396, owned 155 (old: 158.4 +/- 1, failed)");
        assertTrue(passes(151, 391, 1), "neoforge 26.1: twin 391, owned 151 (old: 156.4 +/- 1, failed)");
        assertTrue(passes(160, 400, 1), "no lag at all");
    }

    @Test
    void atSpeedOneTheOwnedStandMatchesTheTwin() {
        assertEquals(399.0D, RepairAlchemyBonusScenarios.expectedOwnedTicks(399, 1.0D), 1e-9);
    }

    @Test
    void aBrokenCatalysisStillFails() {
        assertFalse(passes(398, 398, 1), "Catalysis missing: the owned stand brewed at vanilla speed");
        assertFalse(passes(158, 158, 1), "Catalysis on the twin too: both fast");
        assertFalse(passes(150, 398, 1), "too fast by 8 ticks");
        assertFalse(passes(398, 398, 20), "a wide poll gap never excuses a vanilla-speed owned stand");
    }

    @Test
    void theToleranceIsTheWidestPollGapAndNeverBelowOne() {
        assertEquals(1.0D, RepairAlchemyBonusScenarios.tolerance(0));
        assertEquals(1.0D, RepairAlchemyBonusScenarios.tolerance(1));
        assertEquals(4.0D, RepairAlchemyBonusScenarios.tolerance(4));
    }
}
