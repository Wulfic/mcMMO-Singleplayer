package com.gmail.nossr50.skills.husbandry;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.LongPredicate;
import org.jetbrains.annotations.Nullable;

/**
 * Who placed each dried ghast block in one world, so the ghastling it hatches can be credited to them (TODO.md
 * §87.C5b, owner ruling 1).
 *
 * <p><b>Why this exists.</b> Vanilla never lets a happy ghast fall in love, so a ghastling never comes from a breeding
 * and never carries the bred-by marker the raise verb pays on. It hatches from a waterlogged dried ghast block twelve
 * and a half minutes after it was placed instead. The owner ruled that its growing up pays the raise verb to whoever
 * placed that block, so the placer has to be remembered for as long as the block hydrates, across a world reload.
 *
 * <p>MC-free: positions are {@code BlockPos#asLong} values, and {@code GhastlingPlacerData} carries this map in the
 * world's own saved data.
 *
 * <h2>Bounded, because nothing guarantees an entry is ever consumed</h2>
 * A hatch consumes its entry and a placement at the same spot replaces it, but a dried ghast that is broken, blown up
 * or pushed away never hatches where it was placed, and its entry would stay forever. So the map keeps the newest
 * {@link #MAX_ENTRIES} entries, and the caller prunes positions that no longer hold a dried ghast on every placement
 * ({@link #removeIf}). Each entry is a dried ghast someone crafted from eight ghast tears, so the bound is never reached
 * in play; it exists so a world can never grow this without limit.
 */
public final class GhastlingPlacers {

    /** The most entries kept; the oldest goes first. */
    public static final int MAX_ENTRIES = 1024;

    /** Insertion order is age order: {@link #record} re-inserts, so the first entry is always the oldest. */
    private final LinkedHashMap<Long, UUID> placers = new LinkedHashMap<>();

    /**
     * Remember that {@code placer} placed a dried ghast at {@code position}, replacing whoever placed one there before.
     *
     * @return the number of old entries dropped to stay within {@link #MAX_ENTRIES}
     */
    public int record(long position, UUID placer) {
        Objects.requireNonNull(placer, "placer");
        placers.remove(position);
        placers.put(position, placer);
        int dropped = 0;
        final Iterator<Long> oldest = placers.keySet().iterator();
        while (placers.size() > MAX_ENTRIES) {
            oldest.next();
            oldest.remove();
            dropped++;
        }
        return dropped;
    }

    /** Who placed the dried ghast at {@code position}, forgetting it: a block hatches once. */
    public @Nullable UUID consume(long position) {
        return placers.remove(position);
    }

    /**
     * Forget every position {@code stale} answers true for.
     *
     * @return how many were forgotten
     */
    public int removeIf(LongPredicate stale) {
        int removed = 0;
        final Iterator<Long> positions = placers.keySet().iterator();
        while (positions.hasNext()) {
            if (stale.test(positions.next())) {
                positions.remove();
                removed++;
            }
        }
        return removed;
    }

    public int size() {
        return placers.size();
    }

    /** Every entry, oldest first: what the saved data writes. */
    public Map<Long, UUID> snapshot() {
        return new LinkedHashMap<>(placers);
    }

    /**
     * The map the saved data read back, oldest first. Entries with a null placer are skipped, and the bound applies, so
     * a file written by hand cannot exceed it either.
     */
    public static GhastlingPlacers restore(Map<Long, UUID> saved) {
        final GhastlingPlacers restored = new GhastlingPlacers();
        saved.forEach((position, placer) -> {
            if (position != null && placer != null) {
                restored.record(position, placer);
            }
        });
        return restored;
    }
}
