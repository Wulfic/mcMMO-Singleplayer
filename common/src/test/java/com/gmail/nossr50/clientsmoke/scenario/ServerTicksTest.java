package com.gmail.nossr50.clientsmoke.scenario;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Gate 15's readings on the server's own ticks (TODO.md §104 M5): a length is what the server ticked, whatever the client
 * did meanwhile, and a length that is wrong by more than the one tick of slack still fails.
 */
class ServerTicksTest {

    @AfterEach
    void reset() {
        ServerTicks.reset();
    }

    /** On for the server ticks [from, to), sampled on ticks 0 .. 200. */
    private static ServerTicks.Watch watched(int from, int to) {
        final AtomicBoolean state = new AtomicBoolean();
        final ServerTicks.Watch watch = ServerTicks.watch(state::get);
        for (int tick = 0; tick <= 200; tick++) {
            state.set(tick >= from && tick < to);
            ServerTicks.ended(tick);
        }
        return watch;
    }

    @Test
    void aWatchReadsTheTicksItTurnedOnAndOff() {
        final ServerTicks.Watch watch = watched(20, 80);
        assertTrue(watch.over());
        assertTrue(watch.wasOn());
        assertEquals(80, watch.off());
        assertEquals("60 server ticks", watch.lasted("the ability", 60));
    }

    @Test
    void aLengthOffByMoreThanTheSlackFails() {
        final ServerTicks.Watch watch = watched(20, 80);
        assertDoesNotThrow(() -> watch.lasted("the ability", 59));
        assertDoesNotThrow(() -> watch.lasted("the ability", 61));
        assertThrows(Verdict.Failed.class, () -> watch.lasted("the ability", 58));
        assertThrows(Verdict.Failed.class, () -> watch.lasted("the ability", 62));
    }

    @Test
    void aConditionThatNeverTurnsOnOrNeverEndsFails() {
        final ServerTicks.Watch never = watched(300, 400);
        assertFalse(never.wasOn());
        assertFalse(never.over());
        assertThrows(Verdict.Failed.class, () -> never.lasted("the ability", 60));
        final ServerTicks.Watch endless = watched(20, 400);
        assertFalse(endless.over());
        assertThrows(Verdict.Failed.class, () -> endless.lasted("the ability", 60));
    }

    @Test
    void aWatchThatThrowsIsOverAndFailsAndNeverReachesTheServer() {
        final ServerTicks.Watch watch = ServerTicks.watch(() -> {
            throw new IllegalStateException("the player left");
        });
        assertDoesNotThrow(() -> ServerTicks.ended(1));
        assertTrue(watch.over());
        assertThrows(Verdict.Failed.class, () -> watch.lasted("the ability", 60));
    }

    @Test
    void aFinishedReadingIsSampledNoMoreAndResetDropsTheRest() {
        final AtomicInteger once = new AtomicInteger();
        final AtomicInteger always = new AtomicInteger();
        ServerTicks.add(tick -> once.incrementAndGet() == 1);
        ServerTicks.add(tick -> always.incrementAndGet() < 0);
        ServerTicks.ended(1);
        ServerTicks.ended(2);
        assertEquals(1, once.get());
        assertEquals(2, always.get());
        ServerTicks.reset();
        ServerTicks.ended(3);
        assertEquals(2, always.get());
    }

    /** 2.1.1's proof: Speed read 11 and 19 ticks after the hit, both correct, both failed by the old "within 10". */
    @Test
    void anEffectIsJudgedByWhenItWasRead() {
        assertDoesNotThrow(() -> ServerTicks.checkLeft("Speed", 389, 400, 11));
        assertDoesNotThrow(() -> ServerTicks.checkLeft("Speed", 381, 400, 19));
        assertThrows(Verdict.Failed.class, () -> ServerTicks.checkLeft("Speed", 389, 400, 1));
        assertThrows(Verdict.Failed.class, () -> ServerTicks.checkLeft("Speed", 400, 400, 19));
    }

    @Test
    void anEffectReadPastItsEndProvesNothing() {
        assertThrows(Verdict.Inconclusive.class, () -> ServerTicks.checkLeft("Slowness", 0, 30, 30));
        assertDoesNotThrow(() -> ServerTicks.requireInTime("Slowness", 30, 29));
    }

    /** Never run against a client: the condition itself decides, on the server's ticks. */
    @Test
    void everyServerTickSeesEachTickAndTimesOutInServerTicks() {
        final AtomicInteger seen = new AtomicInteger();
        final Step step = Step.everyServerTick("the third tick", ctx -> seen.incrementAndGet() == 3, 10,
                Verdict.Kind.FAIL, () -> "");
        assertFalse(step.tick(null));
        ServerTicks.ended(1);
        ServerTicks.ended(2);
        assertFalse(step.tick(null));
        ServerTicks.ended(3);
        ServerTicks.ended(4);
        assertTrue(step.tick(null));
        assertEquals(3, seen.get(), "sampled after it was satisfied");

        final Step late = Step.everyServerTick("never", ctx -> false, 2, Verdict.Kind.FAIL, () -> "what it saw");
        assertFalse(late.tick(null));
        ServerTicks.ended(5);
        assertFalse(late.tick(null));
        ServerTicks.ended(6);
        final Verdict.Failed failed = assertThrows(Verdict.Failed.class, () -> late.tick(null));
        assertTrue(failed.getMessage().contains("what it saw"), failed.getMessage());
    }
}
