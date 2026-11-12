package com.gmail.nossr50.platform.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Tree Feller's leaf gate: a felled leaf keeps its own loot at legacy's odds. Legacy rolled
 * {@code ThreadLocalRandom.nextInt(100) > 75}: 24 of 100 values, so 0.24. The gate is now a
 * {@code Probability} (drawn through {@code RollDraw}, TODO.md §87.E0 E-M6), and this pins that the
 * move kept the number. The draw itself is proven in game: gate 15's {@code woodcutting.knock_on_wood}
 * forces it to fail and counts what the leaves dropped.
 */
class TreeFellerLeafGateTest {

    @Test
    void aFelledLeafKeepsItsLootAtLegacysTwentyFourPercent() {
        assertEquals(0.24D, TreeFellerProcessor.LEAF_KEEPS_ITS_LOOT.getValue(), 0.0D);
    }
}
