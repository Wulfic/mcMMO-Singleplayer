package com.gmail.nossr50.platform;

import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.skills.husbandry.GhastlingPlacers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongPredicate;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.Nullable;

/**
 * {@link GhastlingPlacers} for one dimension, saved with the world by vanilla (TODO.md §87.C5b, call 1).
 *
 * <p>Vanilla's per-level saved data rather than a file of mcMMO's own: {@code SavedDataType},
 * {@code SavedDataStorage#computeIfAbsent} and {@code ServerLevel#getDataStorage} have the same signatures on every
 * 26.x version (measured, C5b-M10), and vanilla writes the file with the world's own save, so there is no load or save
 * hook of ours to forget. A dried ghast takes 12.5 minutes to hatch, long enough for a player to quit in between, which
 * is why a transient map would not do (the same reason the bred-by marker persists).
 *
 * <h2>Why the data-fix type is a real one</h2>
 * Vanilla's {@code SavedDataStorage} passes the type's {@link DataFixTypes} to {@code DataFixTypes#update} on every
 * read, unconditionally, and its catch block logs and starts empty: a null type would lose every entry at the next
 * world load. NeoForge patches that to accept null; vanilla, Fabric and Forge do not promise it. So this names
 * {@link DataFixTypes#SAVED_DATA_RANDOM_SEQUENCES}, a vanilla saved-data type present on every 26.x version. Its fixes
 * run only when a world written by an older Minecraft is opened by a newer one, and they touch only the random-sequence
 * fields, none of which this data has.
 */
public final class GhastlingPlacerData extends SavedData {

    private record Entry(long position, UUID placer) {

        private static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("pos").forGetter(Entry::position),
                UUIDUtil.CODEC.fieldOf("placer").forGetter(Entry::placer)).apply(instance, Entry::new));
    }

    private static final Codec<GhastlingPlacerData> CODEC = Entry.CODEC.listOf().fieldOf("placers").codec()
            .xmap(GhastlingPlacerData::fromEntries, GhastlingPlacerData::entries);

    /** {@code data/mcmmo/ghastling_placers.dat} in each dimension's data folder. */
    public static final SavedDataType<GhastlingPlacerData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(McMMOMod.MOD_ID, "ghastling_placers"), GhastlingPlacerData::new, CODEC,
            DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES);

    private final GhastlingPlacers placers;

    public GhastlingPlacerData() {
        this(new GhastlingPlacers());
    }

    private GhastlingPlacerData(GhastlingPlacers placers) {
        this.placers = placers;
    }

    /** This dimension's placers, created empty the first time. */
    public static GhastlingPlacerData of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /**
     * A player placed a dried ghast at {@code position}: forget every position {@code stale} names first (the bound's
     * pruning, see {@link GhastlingPlacers}), then remember the placer.
     *
     * @return how many entries were forgotten, by the pruning and by the size bound together
     */
    public int record(long position, UUID placer, LongPredicate stale) {
        final int forgotten = placers.removeIf(stale) + placers.record(position, placer);
        setDirty();
        return forgotten;
    }

    /** Who placed the dried ghast at {@code position}, forgetting it; null when nobody is remembered there. */
    public @Nullable UUID consume(long position) {
        final UUID placer = placers.consume(position);
        if (placer != null) {
            setDirty();
        }
        return placer;
    }

    public int size() {
        return placers.size();
    }

    private static GhastlingPlacerData fromEntries(List<Entry> entries) {
        final Map<Long, UUID> saved = new LinkedHashMap<>();
        for (Entry entry : entries) {
            saved.put(entry.position(), entry.placer());
        }
        return new GhastlingPlacerData(GhastlingPlacers.restore(saved));
    }

    private List<Entry> entries() {
        return placers.snapshot().entrySet().stream().map(e -> new Entry(e.getKey(), e.getValue())).toList();
    }
}
