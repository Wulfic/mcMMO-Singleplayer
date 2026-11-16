package com.gmail.nossr50.config.compat;

import com.gmail.nossr50.config.compat.CompatFile.Diagnostic;
import com.gmail.nossr50.config.compat.CompatFile.Level;
import com.gmail.nossr50.config.compat.CompatFile.Table;
import com.gmail.nossr50.config.compat.CompatFile.Value;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Every mod compat file's values for this world session, merged (TODO.md §88.C C.3, C-D3): the middle link of
 * <b>player YAML → mod files → tag defaults</b>. Each consumer asks its YAML first and {@link TagDefaults} last.
 *
 * <p>🔑 <b>Specificity first, then pack order.</b> A value a file sets for an id by name beats any value a {@code #tag}
 * entry expanded to, from any file; between two of the same kind, the file later in data pack order wins and the
 * override is logged naming both. So a modpack's {@code "#c:ores": 500} fills the gaps without flattening each mod's
 * own explicit ore values, and two mods disagreeing about one id is never silent.
 *
 * <p>Every value keeps its {@link Source} (file and pack), for {@code /mcmmo inspect} (C.5). Keys are {@code
 * RegistryKeys.key} output and never {@code minecraft:} ones ({@link CompatFile} rejects those).
 *
 * <p>Minecraft-free; {@code mc/compat/CompatLoader} builds and installs it at server start. {@link #EMPTY} is installed
 * before, after, and whenever the read failed: fail closed, the YAML and the tag defaults answer alone.
 */
public final class CompatTable {

    /** Where a value came from. */
    public record Source(@NotNull String file, @NotNull String pack) {
        @Override
        public @NotNull String toString() {
            return file + " (pack " + pack + ")";
        }
    }

    /** One merged value. {@code gear} is set for {@code repair} / {@code salvage} only. */
    public record Entry(double number, @NotNull Source source, boolean fromTag, @NotNull String via,
            @Nullable CompatFile.Gear gear) {
    }

    /** No files: every lookup answers "not set". */
    public static final CompatTable EMPTY = new CompatTable(Map.of());

    private static volatile @NotNull CompatTable current = EMPTY;

    private final Map<String, Entry> entries;

    private CompatTable(Map<String, Entry> entries) {
        this.entries = Map.copyOf(entries);
    }

    // --- the installed instance ---------------------------------------------

    public static @NotNull CompatTable current() {
        return current;
    }

    public static void install(@NotNull CompatTable table) {
        current = table;
    }

    public static void reset() {
        current = EMPTY;
    }

    // --- queries (keys are RegistryKeys.key output) -------------------------

    /** The entry a file set, or {@code null}. {@code skill} is ignored for {@code combat_xp}. */
    public @Nullable Entry entry(@NotNull Table table, @Nullable String skill, @NotNull String key) {
        return entries.get(CompatFile.slot(table, table.bySkill() ? lower(skill) : null, key));
    }

    /** The Mining / Woodcutting / Excavation / Herbalism XP a file set for a block, or {@code null}. */
    public @Nullable Integer blockXp(@NotNull String skill, @NotNull String key) {
        final Entry e = entry(Table.BLOCK_XP, skill, key);
        return e == null ? null : (int) e.number();
    }

    /** Whether a file turned bonus drops on for a block. A file can only turn them on. */
    public boolean bonusDrops(@NotNull String skill, @NotNull String key) {
        return entry(Table.BONUS_DROPS, skill, key) != null;
    }

    /** The combat XP multiplier a file set for an entity type, or {@code null}. */
    public @Nullable Double combatXp(@NotNull String key) {
        final Entry e = entry(Table.COMBAT_XP, null, key);
        return e == null ? null : e.number();
    }

    /** The Repair entry a file set for an item, or {@code null}. */
    public @Nullable CompatFile.Gear repair(@NotNull String key) {
        final Entry e = entry(Table.REPAIR, null, key);
        return e == null ? null : e.gear();
    }

    /** The Salvage entry a file set for an item, or {@code null}. */
    public @Nullable CompatFile.Gear salvage(@NotNull String key) {
        final Entry e = entry(Table.SALVAGE, null, key);
        return e == null ? null : e.gear();
    }

    /** How many values a table holds. */
    public int size(@NotNull Table table) {
        final String prefix = table.jsonName() + '|';
        return (int) entries.keySet().stream().filter(k -> k.startsWith(prefix)).count();
    }

    private static @Nullable String lower(@Nullable String skill) {
        return skill == null ? null : skill.toLowerCase(Locale.ROOT);
    }

    // --- file order ----------------------------------------------------------

    /**
     * The order files are merged in: by their pack's place in the server's pack list (lowest priority first, as
     * {@code ResourceManager#listPacks} gives it), then by file id. A pack not in the list goes last, by id.
     */
    public static <T> @NotNull List<T> order(@NotNull List<T> files, @NotNull Function<T, String> pack,
            @NotNull Function<T, String> id, @NotNull List<String> packOrder) {
        final Comparator<T> byPack = Comparator.comparingInt(f -> {
            final int i = packOrder.indexOf(pack.apply(f));
            return i < 0 ? Integer.MAX_VALUE : i;
        });
        final List<T> sorted = new ArrayList<>(files);
        sorted.sort(byPack.thenComparing(id));
        return sorted;
    }

    // --- building -----------------------------------------------------------

    /** Merges files in the order they are added (call {@link #order} first). */
    public static final class Builder {

        private final Map<String, Entry> entries = new HashMap<>();
        private final List<Diagnostic> diagnostics = new ArrayList<>();
        private final Map<Table, Integer> yieldedToDirect = new EnumMap<>(Table.class);

        /** Add one accepted file's values. A refused file adds nothing. */
        public @NotNull Builder add(@NotNull CompatFile.Result file, @NotNull Source source) {
            for (Value v : file.values()) {
                final String slot = CompatFile.slot(v.table(), v.skill(), v.key());
                final Entry held = entries.get(slot);
                final Entry next = new Entry(v.number(), source, v.fromTag(), v.via(), v.gear());
                if (held == null) {
                    entries.put(slot, next);
                } else if (held.fromTag() != v.fromTag()) {
                    // Specificity: the direct one stays or takes over, whatever the order. Counted, not listed.
                    final Entry direct = held.fromTag() ? next : held;
                    final Entry tagged = held.fromTag() ? held : next;
                    entries.put(slot, direct);
                    yieldedToDirect.merge(v.table(), 1, Integer::sum);
                    diagnostics.add(new Diagnostic(Level.DEBUG, describe(v) + ": " + direct.source()
                            + " names it directly, so it beats " + tagged.via() + " in " + tagged.source()));
                } else {
                    entries.put(slot, next);
                    if (held.number() != next.number() || !Objects.equals(held.gear(), next.gear())) {
                        diagnostics.add(new Diagnostic(Level.INFO, describe(v) + ": " + source + " overrides "
                                + held.source() + " (" + render(v.table(), held) + " -> "
                                + render(v.table(), next) + "; the later data pack wins)"));
                    }
                }
            }
            return this;
        }

        /** What merging said: every override between files, and a count of tag values a direct entry beat. */
        public @NotNull List<Diagnostic> diagnostics() {
            final List<Diagnostic> all = new ArrayList<>(diagnostics);
            yieldedToDirect.forEach((table, n) -> all.add(new Diagnostic(Level.INFO, table.jsonName() + ": " + n
                    + " values from a #tag entry yielded to a file naming the id directly")));
            return all;
        }

        public @NotNull CompatTable build() {
            return new CompatTable(entries);
        }

        private static String describe(Value v) {
            return "\"" + v.table().jsonName() + (v.skill() == null ? "" : "." + v.skill()) + "\" " + v.key();
        }

        private static String render(Table table, Entry entry) {
            if (entry.gear() != null) {
                return entry.gear().toString();
            }
            return table == Table.COMBAT_XP ? Double.toString(entry.number()) : Long.toString((long) entry.number());
        }
    }
}
