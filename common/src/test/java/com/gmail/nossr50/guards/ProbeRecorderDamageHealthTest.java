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
 * from before the mark. The "after" half (§92 M1) is the mirror: the target's LAST {@code actuallyHurt} after the mark,
 * so a heal between the hit and the scenario's poll is never read as damage not done.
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

    // --- the "after" half (TODO.md §92 M1): where the hit landed, not a tick later ---------------------------------

    @Test
    void theAfterIsTheTargetsLastHurtSinceTheMarkNotALaterHeal() {
        damage(-9301, 20.0F);
        ProbeRecorder.recordHurt(-9301, 15.0F, 100); // before the mark: an earlier hit
        final int mark = ProbeRecorder.count("allowDamage");
        damage(-9301, 20.0F); // the strike's forward
        ProbeRecorder.recordHurt(-9302, 9.0F, 140); // a sweep on another creature, same handling
        ProbeRecorder.recordHurt(-9301, 13.0F, 141); // the strike lands: 20 -> 13
        // The allay heals 1 before the poll; nothing is recorded for a heal, so the poll's 14 is never consulted.
        final OptionalDouble after = ProbeRecorder.healthAfterLastHurtAfter(-9301, mark);
        assertTrue(after.isPresent(), "the strike's hurt was not found");
        assertEquals(13.0D, after.getAsDouble(), 1e-9);
        assertEquals(9.0D, ProbeRecorder.healthAfterLastHurtAfter(-9302, mark).getAsDouble(), 1e-9);
        // The same hurt's server tick (TODO.md §104 M5): when the strike landed, however late it is read.
        assertEquals(141, ProbeRecorder.tickOfLastHurtAfter(-9301, mark).getAsInt());
        assertEquals(140, ProbeRecorder.tickOfLastHurtAfter(-9302, mark).getAsInt());
    }

    @Test
    void aSecondHurtInTheSameHandlingEndsWhereTheLastOneLeftIt() {
        final int mark = ProbeRecorder.count("allowDamage");
        damage(-9401, 20.0F);
        ProbeRecorder.recordHurt(-9401, 12.0F, 200);
        ProbeRecorder.recordHurt(-9401, 10.0F, 200); // a bonus hurt on the same creature, no new forward
        assertEquals(10.0D, ProbeRecorder.healthAfterLastHurtAfter(-9401, mark).getAsDouble(), 1e-9);
    }

    @Test
    void noHurtAfterTheMarkIsEmptySoThePollStands() {
        damage(-9501, 20.0F);
        ProbeRecorder.recordHurt(-9501, 11.0F, 300);
        final int mark = ProbeRecorder.count("allowDamage");
        assertTrue(ProbeRecorder.healthAfterLastHurtAfter(-9501, mark).isEmpty(),
                "a hurt from before the mark was taken as the strike's");
        assertTrue(ProbeRecorder.tickOfLastHurtAfter(-9501, mark).isEmpty(),
                "the tick of a hurt from before the mark was taken as the strike's");
        damage(-9502, 20.0F);
        ProbeRecorder.recordHurt(-9502, 4.0F, 301);
        assertTrue(ProbeRecorder.healthAfterLastHurtAfter(-9501, mark).isEmpty(),
                "another creature's hurt was taken as the target's");
    }
}
