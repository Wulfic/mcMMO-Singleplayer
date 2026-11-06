package com.gmail.nossr50.platform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixTypes;
import org.junit.jupiter.api.Test;

/**
 * {@link GhastlingPlacerData}: what the world file carries round trips through the codec vanilla reads it with, and
 * the type names a real data-fix type (TODO.md §87.C5b; a null one loses the file at the next load on vanilla).
 */
class GhastlingPlacerDataTest {

    private static final UUID ALICE = new UUID(0x1234L, 0x5678L);
    private static final UUID BOB = new UUID(-1L, 99L);

    @Test
    void theWorldFileRoundTrips() {
        final GhastlingPlacerData data = new GhastlingPlacerData();
        data.record(1L << 40, ALICE, position -> false);
        data.record(-77L, BOB, position -> false);
        assertTrue(data.isDirty(), "a placement must reach the next world save");

        final Tag written = GhastlingPlacerData.TYPE.codec().encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        final GhastlingPlacerData read = GhastlingPlacerData.TYPE.codec().parse(NbtOps.INSTANCE, written).getOrThrow();

        assertEquals(2, read.size());
        assertEquals(ALICE, read.consume(1L << 40));
        assertEquals(BOB, read.consume(-77L));
    }

    @Test
    void anEmptyWorldFileRoundTrips() {
        final Tag written = GhastlingPlacerData.TYPE.codec().encodeStart(NbtOps.INSTANCE, new GhastlingPlacerData())
                .getOrThrow();
        assertEquals(0, GhastlingPlacerData.TYPE.codec().parse(NbtOps.INSTANCE, written).getOrThrow().size());
    }

    @Test
    void aHatchWithNobodyRememberedLeavesTheFileClean() {
        final GhastlingPlacerData data = new GhastlingPlacerData();
        assertNull(data.consume(5L));
        assertTrue(!data.isDirty(), "a consume that found nobody must not rewrite the file");
    }

    @Test
    void theTypeNamesARealDataFixType() {
        final DataFixTypes fix = GhastlingPlacerData.TYPE.dataFixType();
        assertNotNull(fix, "vanilla's SavedDataStorage updates through this on every read");
        assertEquals("mcmmo:ghastling_placers", GhastlingPlacerData.TYPE.id().toString());
    }
}
