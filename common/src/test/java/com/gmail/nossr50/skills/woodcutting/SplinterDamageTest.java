package com.gmail.nossr50.skills.woodcutting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tree Feller's splinter damage (owner ruling 13, TODO.md §87.D): legacy's {@code nextInt((int) (health - 1))},
 * painful and never lethal, with legacy's {@code nextInt(0)} throw below 2 health guarded.
 */
class SplinterDamageTest {

    /** The draw is asked for legacy's bound, {@code (int) (health - 1)}, and its answer is the damage. */
    @Test
    void theDrawIsAskedForLegacysBound() {
        final List<Integer> asked = new ArrayList<>();
        assertEquals(7, WoodcuttingManager.splinterDamage(20.0D, bound -> {
            asked.add(bound);
            return 7;
        }));
        assertEquals(List.of(19), asked);

        asked.clear();
        WoodcuttingManager.splinterDamage(9.5D, bound -> {
            asked.add(bound);
            return 0;
        });
        assertEquals(List.of(8), asked, "a fractional health truncates as legacy's (int) cast does");
    }

    /** The worst draw at every health from 2 to 40 in half steps leaves the player at 2 health or more. */
    @Test
    void neverLethalAtAnyHealth() {
        int checked = 0;
        for (double health = 2.0D; health <= 40.0D; health += 0.5D) {
            final int damage = WoodcuttingManager.splinterDamage(health, bound -> bound - 1);
            assertTrue(damage >= 0, "negative damage at " + health);
            assertTrue(health - damage >= 2.0D, "the worst draw at " + health + " health deals " + damage
                    + ", leaving " + (health - damage));
            checked++;
        }
        assertEquals(77, checked, "the loop must cover 2.0 .. 40.0 in half steps");
    }

    /** Legacy threw for 1 <= health < 2 ({@code nextInt(0)}); below a bound of 1 there is no damage and no draw. */
    @Test
    void noDamageAndNoDrawBelowTwoHealth() {
        for (double health : new double[] {0.5D, 1.0D, 1.5D, 1.99D}) {
            assertEquals(0, WoodcuttingManager.splinterDamage(health, bound -> {
                throw new AssertionError("drew with bound " + bound + " at " + health + " health");
            }), "health " + health);
        }
        assertEquals(0, WoodcuttingManager.splinterDamage(2.0D, bound -> 0), "health 2 draws from [0, 1)");
    }

    /** A draw outside {@code [0, bound)} is refused, never dealt. */
    @Test
    void aDrawOutsideTheBoundIsRefused() {
        assertThrows(IllegalStateException.class, () -> WoodcuttingManager.splinterDamage(20.0D, bound -> bound));
        assertThrows(IllegalStateException.class, () -> WoodcuttingManager.splinterDamage(20.0D, bound -> -1));
    }
}
