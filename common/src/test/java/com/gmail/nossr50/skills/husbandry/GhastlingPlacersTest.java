package com.gmail.nossr50.skills.husbandry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** {@link GhastlingPlacers}: the placer a ghastling's raise is paid to (TODO.md §87.C5b, owner ruling 1). */
class GhastlingPlacersTest {

    private static final UUID ALICE = new UUID(1L, 1L);
    private static final UUID BOB = new UUID(2L, 2L);

    @Test
    void aBlockHatchesForItsPlacerOnce() {
        final GhastlingPlacers placers = new GhastlingPlacers();
        placers.record(42L, ALICE);
        assertEquals(ALICE, placers.consume(42L));
        assertNull(placers.consume(42L), "a second hatch at the same spot must find nobody");
        assertEquals(0, placers.size());
    }

    @Test
    void anUnknownSpotHatchesForNobody() {
        assertNull(new GhastlingPlacers().consume(7L));
    }

    @Test
    void aNewPlacementAtTheSameSpotReplacesTheOldPlacer() {
        final GhastlingPlacers placers = new GhastlingPlacers();
        placers.record(42L, ALICE);
        placers.record(42L, BOB);
        assertEquals(1, placers.size());
        assertEquals(BOB, placers.consume(42L));
    }

    @Test
    void removeIfForgetsOnlyWhatItNames() {
        final GhastlingPlacers placers = new GhastlingPlacers();
        placers.record(1L, ALICE);
        placers.record(2L, BOB);
        placers.record(3L, ALICE);
        assertEquals(2, placers.removeIf(position -> position != 2L));
        assertEquals(BOB, placers.consume(2L));
        assertEquals(0, placers.size());
    }

    @Test
    void theBoundDropsTheOldestFirst() {
        final GhastlingPlacers placers = new GhastlingPlacers();
        for (long position = 0; position < GhastlingPlacers.MAX_ENTRIES; position++) {
            assertEquals(0, placers.record(position, ALICE));
        }
        assertEquals(1, placers.record(-1L, BOB), "one past the bound drops exactly one");
        assertEquals(GhastlingPlacers.MAX_ENTRIES, placers.size());
        assertNull(placers.consume(0L), "the oldest went");
        assertEquals(ALICE, placers.consume(1L), "the second oldest stayed");
        assertEquals(BOB, placers.consume(-1L));
    }

    @Test
    void reRecordingASpotMakesItTheNewest() {
        final GhastlingPlacers placers = new GhastlingPlacers();
        for (long position = 0; position < GhastlingPlacers.MAX_ENTRIES; position++) {
            placers.record(position, ALICE);
        }
        placers.record(0L, BOB); // the oldest, placed again: now the newest
        placers.record(-1L, BOB);
        assertEquals(BOB, placers.consume(0L));
        assertNull(placers.consume(1L), "the oldest after the re-record went instead");
    }

    @Test
    void snapshotAndRestoreRoundTripInAgeOrder() {
        final GhastlingPlacers placers = new GhastlingPlacers();
        placers.record(9L, ALICE);
        placers.record(3L, BOB);
        placers.record(5L, ALICE);
        final Map<Long, UUID> saved = placers.snapshot();
        assertEquals(List.of(9L, 3L, 5L), new ArrayList<>(saved.keySet()));
        final GhastlingPlacers restored = GhastlingPlacers.restore(saved);
        assertEquals(saved, restored.snapshot());
    }

    @Test
    void restoreSkipsABrokenEntryAndHoldsTheBound() {
        final Map<Long, UUID> saved = new LinkedHashMap<>();
        saved.put(1L, null);
        for (long position = 2; position < GhastlingPlacers.MAX_ENTRIES + 12; position++) {
            saved.put(position, ALICE);
        }
        final GhastlingPlacers restored = GhastlingPlacers.restore(saved);
        assertEquals(GhastlingPlacers.MAX_ENTRIES, restored.size());
        assertNull(restored.consume(1L));
        assertNull(restored.consume(2L), "the oldest beyond the bound went");
    }

    @Test
    void aNullPlacerIsRefused() {
        assertThrows(NullPointerException.class, () -> new GhastlingPlacers().record(1L, null));
    }
}
