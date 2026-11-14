package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.clientsmoke.probe.ProbeRecorder;
import java.util.OptionalDouble;
import org.junit.jupiter.api.Test;

/**
 * The scenario harness takes a strike's "before" health from the target's own damage forward (TODO.md §87 T2: a horse
 * healed between the old reading and the hit, and a correct 24 XP read as a double payment). The lookup is the whole
 * of that fix: it must pick the target's FIRST forward after the strike's mark, never another creature's, never one
 * from before the mark.
 *
 * <p>The recorder is JVM-global, so every case works from counts read at its start and from entity ids no other test
 * uses.
 */
class ProbeRecorderDamageHealthTest {

    private static void damage(int entityId, float health) {
        ProbeRecorder.record("allowDamage");
        ProbeRecorder.recordDamage(entityId, health);
    }

    @Test
    void theTargetsFirstForwardAfterTheMarkIsTheBefore() {
        damage(-9001, 7.0F); // before the mark: a stale hit on the same creature
        final int mark = ProbeRecorder.count("allowDamage");
        damage(-9002, 20.0F); // another creature (a sweep)
        damage(-9001, 2.0F); // the strike: the horse healed 1 -> 2 before it landed
        damage(-9001, 0.0F); // a later forward on the dead creature
        final OptionalDouble before = ProbeRecorder.healthAtFirstDamageAfter(-9001, mark);
        assertTrue(before.isPresent(), "the strike's forward was not found");
        assertEquals(2.0D, before.getAsDouble(), 1e-9);
        assertEquals(20.0D, ProbeRecorder.healthAtFirstDamageAfter(-9002, mark).getAsDouble(), 1e-9);
    }

    @Test
    void noForwardAfterTheMarkIsEmpty() {
        damage(-9101, 5.0F);
        final int mark = ProbeRecorder.count("allowDamage");
        assertTrue(ProbeRecorder.healthAtFirstDamageAfter(-9101, mark).isEmpty(),
                "a forward from before the mark was taken as the strike's");
        damage(-9102, 5.0F);
        assertTrue(ProbeRecorder.healthAtFirstDamageAfter(-9101, mark).isEmpty(),
                "another creature's forward was taken as the target's");
    }

    @Test
    void theHistoryIsBoundedAndKeepsTheNewest() {
        final int mark = ProbeRecorder.count("allowDamage");
        damage(-9201, 1.0F);
        for (int i = 0; i < 300; i++) {
            damage(-9202, 3.0F);
        }
        assertTrue(ProbeRecorder.healthAtFirstDamageAfter(-9201, mark).isEmpty(),
                "a forward older than the kept history was still returned");
        damage(-9201, 4.0F);
        assertEquals(4.0D, ProbeRecorder.healthAtFirstDamageAfter(-9201, mark).getAsDouble(), 1e-9);
    }
}
