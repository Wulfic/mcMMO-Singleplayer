package com.gmail.nossr50.clientsmoke.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalDouble;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * The scenario harness's draw pattern (TODO.md §87.E2b): Arcane Forging's and Arcane Salvage's "one level lower" are
 * reached only by a roll that succeeds followed by one that fails, so a pattern that skips, repeats or outlives its
 * scenario would make those scenarios pass or fail on the harness, not on mcMMO.
 */
class RollsTest {

    @AfterEach
    void natural() {
        Rolls.set(Rolls.Mode.NATURAL);
    }

    private static double next() {
        final OptionalDouble draw = Rolls.forcedDraw();
        assertTrue(draw.isPresent(), "a pattern is set, so every draw is forced");
        return draw.getAsDouble();
    }

    @Test
    void aCycleHandsOutItsDrawsInOrderAndWraps() {
        Rolls.cycle(0.25D, 1.0D, 0.5D);
        assertEquals(0.25D, next());
        assertEquals(1.0D, next());
        assertEquals(0.5D, next());
        assertEquals(0.25D, next(), "the fourth draw starts the pattern again");
        assertEquals(1.0D, next());
    }

    @Test
    void aNewCycleStartsFromItsFirstDraw() {
        Rolls.cycle(0.25D, 1.0D);
        next();
        Rolls.cycle(0.75D, 0.5D);
        assertEquals(0.75D, next(), "a pattern set mid-way through another starts at its own first draw");
    }

    @Test
    void everyCycledDrawIsCounted() {
        Rolls.cycle(0.25D, 1.0D);
        final int before = Rolls.forcedDraws();
        next();
        next();
        next();
        assertEquals(before + 3, Rolls.forcedDraws(), "a scenario proves its pattern stayed aligned by this count");
    }

    @Test
    void setAndForceEndACycle() {
        Rolls.cycle(0.25D, 1.0D);
        Rolls.force(0.75D);
        assertEquals(0.75D, next());
        assertEquals(0.75D, next(), "force replaces the pattern, it does not interleave with it");
        Rolls.cycle(0.25D, 1.0D);
        Rolls.set(Rolls.Mode.NATURAL);
        assertFalse(Rolls.forcedDraw().isPresent(), "NATURAL after a pattern lets the real draw through");
    }

    @Test
    void aCycleOfOffDrawsIsNotOff() {
        Rolls.cycle(Rolls.Mode.OFF.draw(), Rolls.Mode.OFF.draw());
        assertFalse(Rolls.isOff(), "isOff pins the JVM-random treasure roll; only set(OFF) means that");
        Rolls.set(Rolls.Mode.OFF);
        assertTrue(Rolls.isOff());
    }

    @Test
    void aCycleRefusesADrawOutsideZeroToOne() {
        assertThrows(IllegalArgumentException.class, Rolls::cycle, "an empty pattern");
        assertThrows(IllegalArgumentException.class, () -> Rolls.cycle(0.5D, 0.0D),
                "a draw of 0 passes a chance of 0, so a rank-locked sub-skill would fire");
        assertThrows(IllegalArgumentException.class, () -> Rolls.cycle(1.5D));
        assertThrows(IllegalArgumentException.class, () -> Rolls.cycle(Double.NaN));
    }
}
