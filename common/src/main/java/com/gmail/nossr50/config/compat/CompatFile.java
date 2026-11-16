package com.gmail.nossr50.config.compat;

import com.gmail.nossr50.util.text.RegistryKeys;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One mod compat file: a JSON document a mod (or a modpack's data pack) ships at
 * {@code data/<namespace>/mcmmo/compat/<any>.json}, read and checked against schema v1 (TODO.md §88.C C.3, C-D5).
 *
 * <pre>{@code
 * { "format": 1,
 *   "block_xp":    { "mining": { "examplemod:ruby_ore": 1300, "#examplemod:ruby_ores": 1300 } },
 *   "bonus_drops": { "mining": ["examplemod:ruby_ore"] },
 *   "combat_xp":   { "examplemod:goblin": 2.5 } }
 * }</pre>
 *
 * <p>Minecraft-free: ids and tags are checked through an {@link Ids} view the caller supplies, and every finding is a
 * {@link Diagnostic} in the result, never a log call, so each refusal and rejection path is unit-tested. {@code
 * mc/compat/CompatLoader} logs them.
 *
 * <p>🔑 <b>Never silent, never half-read.</b> A file this mcMMO cannot trust as a whole (not JSON, no {@code format},
 * a {@code format} newer than {@link #FORMAT}) is refused with one ERROR and contributes nothing. Inside an accepted
 * file each bad entry is a WARN naming it, skipped, and the rest kept. A {@code minecraft:} id is always rejected and a
 * tag's {@code minecraft:} members are skipped (C-D3): vanilla values are the shipped YAML's and the player's alone.
 */
public final class CompatFile {

    /** The newest schema this mcMMO reads. Bumped only for an incompatible change; every older one stays readable. */
    public static final int FORMAT = 1;

    /** WARNs logged per file before the rest are only counted (the exact count is still logged; all at DEBUG). */
    public static final int WARN_CAP = 25;

    /** The registry an entry's ids live in. */
    public enum Kind {
        BLOCK("block"),
        ENTITY("entity type");

        private final String noun;

        Kind(String noun) {
            this.noun = noun;
        }
    }

    /** The tables C.3 applies. */
    public enum Table {
        BLOCK_XP("block_xp", Kind.BLOCK, Set.of("mining", "woodcutting", "excavation", "herbalism")),
        BONUS_DROPS("bonus_drops", Kind.BLOCK, Set.of("mining", "woodcutting", "herbalism")),
        COMBAT_XP("combat_xp", Kind.ENTITY, Set.of());

        private final String jsonName;
        private final Kind kind;
        private final Set<String> skills;

        Table(String jsonName, Kind kind, Set<String> skills) {
            this.jsonName = jsonName;
            this.kind = kind;
            this.skills = skills;
        }

        public @NotNull String jsonName() {
            return jsonName;
        }

        /** Whether the table is split by skill ({@code block_xp.mining}); {@code combat_xp} is not. */
        public boolean bySkill() {
            return !skills.isEmpty();
        }
    }

    /** Schema v1 tables read and counted here but applied by repair / salvage support (C.4). */
    static final Set<String> LATER_TABLES = Set.of("repair", "salvage");

    /** Accepted silently: an editor's link to the JSON Schema (C.7). */
    static final String SCHEMA_KEY = "$schema";

    public enum Level { ERROR, WARN, INFO, DEBUG }

    public record Diagnostic(@NotNull Level level, @NotNull String message) {
    }

    /**
     * One value this file sets.
     *
     * @param skill   lower-case skill for a by-skill table, {@code null} for {@code combat_xp}
     * @param key     the table key ({@link RegistryKeys#key}): {@code examplemod:ruby_ore}
     * @param number  XP (integral) for {@code block_xp}, {@code 1} for {@code bonus_drops}, the multiplier for {@code
     *                combat_xp}
     * @param fromTag whether it came from a {@code #tag} entry (a direct id beats it, C.3 plan 2)
     * @param via     the entry that set it: the id itself, or the {@code #tag}
     */
    public record Value(@NotNull Table table, @Nullable String skill, @NotNull String key, double number,
            boolean fromTag, @NotNull String via) {
    }

    /**
     * What one file contributed.
     *
     * @param refused  the whole file was refused (an ERROR says why); {@link #values} is then empty
     * @param accepted entries kept (a {@code #tag} entry counts once, whatever it expands to)
     * @param rejected entries skipped, each with a WARN (or counted past {@link #WARN_CAP})
     * @param later    {@code repair} / {@code salvage} entries read and not applied here (C.4)
     */
    public record Result(@NotNull String source, boolean refused, @NotNull List<Value> values,
            @NotNull List<Diagnostic> diagnostics, int accepted, int rejected, int later) {
    }

    /** The live registries, as plain strings. */
    public interface Ids {
        /** Whether a {@code kind} with this full id ({@code examplemod:ruby_ore}) exists. */
        boolean exists(@NotNull Kind kind, @NotNull String id);

        /** The full ids of the tag's members, or {@code null} when no such tag exists (as opposed to an empty one). */
        @Nullable Collection<String> tag(@NotNull Kind kind, @NotNull String tagId);
    }

    /** {@code namespace:path}, Minecraft's own character rules. Upper case is not an id. */
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    /** Marks a JSON {@code null} in the tree (a Java {@code null} would read as "absent"). */
    private static final Object JSON_NULL = new Object();

    private final String source;
    private final Ids ids;
    private final List<Diagnostic> diagnostics = new ArrayList<>();
    private int warns;
    private int accepted;
    private int rejected;
    private int later;

    private CompatFile(String source, Ids ids) {
        this.source = source;
        this.ids = ids;
    }

    /**
     * Read and check one document.
     *
     * @param source names the file in every diagnostic ({@code examplemod:mcmmo/compat/ores.json (pack mod/examplemod)})
     */
    public static @NotNull Result parse(@NotNull String source, @NotNull Reader json, @NotNull Ids ids) {
        return new CompatFile(source, ids).run(json);
    }

    // --- the whole file ------------------------------------------------------

    private Result run(Reader json) {
        final Object root;
        try {
            root = readDocument(json);
        } catch (IOException | IllegalStateException | NumberFormatException e) {
            return refuse("is not valid JSON (" + e.getMessage() + ")");
        }
        if (!(root instanceof Obj rootObj)) {
            return refuse("must be a JSON object { \"format\": " + FORMAT + ", ... }, not " + describe(root));
        }
        final Map<String, Object> top = rootObj.fields();
        final Object format = top.get("format");
        if (format == null) {
            return refuse("has no \"format\"; write \"format\": " + FORMAT + " at the top");
        }
        final Integer version = format instanceof BigDecimal n ? exactInt(n) : null;
        if (version == null || version < 1) {
            return refuse("has \"format\": " + render(format) + ", which is not a format number (1, 2, ...)");
        }
        if (version > FORMAT) {
            return refuse("is written for format " + version + "; this mcMMO reads format " + FORMAT
                    + " and older. Update mcMMO to use it (the whole file is ignored, never half-read)");
        }

        final Map<String, Value> values = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : top.entrySet()) {
            final String name = e.getKey();
            if (name.equals("format") || name.equals(SCHEMA_KEY)) {
                continue;
            }
            final Table table = tableNamed(name);
            if (table != null) {
                readTable(table, e.getValue(), values);
            } else if (LATER_TABLES.contains(name)) {
                final int n = e.getValue() instanceof Obj o ? o.fields().size() : 1;
                later += n;
                info("\"" + name + "\" (" + n + " entries) is not applied by this mcMMO build yet; it is read from "
                        + "repair / salvage support on");
            } else {
                reject("\"" + name + "\" is not a table mcMMO knows (known: block_xp, bonus_drops, combat_xp, repair, "
                        + "salvage); skipped");
            }
        }
        if (warns > WARN_CAP) {
            add(Level.WARN, (warns - WARN_CAP) + " more rejected entries not shown (all of them at DEBUG)");
        }
        info(accepted + " entries accepted (" + values.size() + " values), " + rejected + " rejected"
                + (later > 0 ? ", " + later + " repair / salvage entries not applied yet" : ""));
        return new Result(source, false, List.copyOf(values.values()), List.copyOf(diagnostics), accepted, rejected,
                later);
    }

    private Result refuse(String why) {
        add(Level.ERROR, "refused: the file " + why + ".");
        return new Result(source, true, List.of(), List.copyOf(diagnostics), 0, 0, 0);
    }

    private static @Nullable Table tableNamed(String name) {
        for (Table t : Table.values()) {
            if (t.jsonName.equals(name)) {
                return t;
            }
        }
        return null;
    }

    // --- one table ------------------------------------------------------------

    private void readTable(Table table, Object body, Map<String, Value> values) {
        if (!(body instanceof Obj bodyObj)) {
            reject("\"" + table.jsonName + "\" must be a JSON object, not " + describe(body) + "; skipped");
            return;
        }
        final Map<String, Object> map = bodyObj.fields();
        if (!table.bySkill()) {
            readEntries(table, null, map, table.jsonName, values);
            return;
        }
        for (Map.Entry<String, Object> e : map.entrySet()) {
            final String skill = e.getKey();
            final String where = table.jsonName + "." + skill;
            if (!table.skills.contains(skill)) {
                reject("\"" + where + "\": \"" + skill + "\" is not a skill this table takes (" + String.join(", ",
                        table.skills.stream().sorted().toList()) + "); skipped");
                continue;
            }
            if (table == Table.BONUS_DROPS) {
                readIdList(table, skill, e.getValue(), where, values);
            } else if (e.getValue() instanceof Obj entries) {
                readEntries(table, skill, entries.fields(), where, values);
            } else {
                reject("\"" + where + "\" must be a JSON object of id: value, not " + describe(e.getValue())
                        + "; skipped");
            }
        }
    }

    /** {@code block_xp.<skill>} and {@code combat_xp}: id → number. */
    private void readEntries(Table table, @Nullable String skill, Map<String, Object> entries, String where,
            Map<String, Value> values) {
        for (Map.Entry<String, Object> e : entries.entrySet()) {
            final String entry = e.getKey();
            final Double number = table == Table.BLOCK_XP
                    ? xp(where, entry, e.getValue())
                    : multiplier(where, entry, e.getValue());
            if (number != null) {
                put(table, skill, entry, number, where, values);
            }
        }
    }

    /** {@code bonus_drops.<skill>}: a list of ids and tags, each turned on. */
    private void readIdList(Table table, String skill, Object body, String where, Map<String, Value> values) {
        if (!(body instanceof List<?> list)) {
            reject("\"" + where + "\" must be a JSON list of ids, not " + describe(body) + "; skipped");
            return;
        }
        for (Object member : list) {
            if (member instanceof String id) {
                put(table, skill, id, 1, where, values);
            } else {
                reject("\"" + where + "\": " + render(member) + " is not an id string; skipped");
            }
        }
    }

    private @Nullable Double xp(String where, String entry, Object value) {
        final Integer xp = value instanceof BigDecimal n ? exactInt(n) : null;
        if (xp == null) {
            reject("\"" + where + "\" \"" + entry + "\": " + render(value)
                    + " is not a whole number of XP (1 to " + Integer.MAX_VALUE + "); skipped");
            return null;
        }
        if (xp <= 0) {
            reject("\"" + where + "\" \"" + entry + "\": " + xp + " XP; a mod file sets positive XP only (a player "
                    + "turns an id off with a 0 row in experience.yml); skipped");
            return null;
        }
        return (double) xp;
    }

    private @Nullable Double multiplier(String where, String entry, Object value) {
        final double m = value instanceof BigDecimal n ? n.doubleValue() : Double.NaN;
        if (Double.isNaN(m) || Double.isInfinite(m) || m <= 0) {
            reject("\"" + where + "\" \"" + entry + "\": " + render(value)
                    + " is not a positive multiplier; skipped");
            return null;
        }
        return m;
    }

    // --- one id or tag ----------------------------------------------------------

    /** Check one entry's id or tag and record what it sets. */
    private void put(Table table, @Nullable String skill, String entry, double number, String where,
            Map<String, Value> values) {
        final boolean isTag = entry.startsWith("#");
        final String id = isTag ? entry.substring(1) : entry;
        final String at = "\"" + where + "\" \"" + entry + "\": ";
        if (!ID.matcher(id).matches()) {
            reject(at + (id.indexOf(':') < 0
                    ? "has no namespace; write it as <mod id>:" + id
                    : "is not a valid id (lower-case namespace:path)") + "; skipped");
            return;
        }
        if (!isTag) {
            if (RegistryKeys.isVanilla(RegistryKeys.key(id))) {
                reject(at + "a mod file cannot set a minecraft: value (that is experience.yml / config.yml's); "
                        + "skipped");
                return;
            }
            if (!ids.exists(table.kind, id)) {
                reject(at + "no " + table.kind.noun + " with this id is in the game (is the mod installed?); skipped");
                return;
            }
            accepted++;
            // A direct id beats a tag that also covers it, wherever the tag sits in the file.
            values.put(slot(table, skill, RegistryKeys.key(id)),
                    new Value(table, skill, RegistryKeys.key(id), number, false, entry));
            return;
        }
        final Collection<String> members = ids.tag(table.kind, id);
        if (members == null) {
            reject(at + "no " + table.kind.noun + " tag with this id exists; skipped");
            return;
        }
        accepted++;
        int expanded = 0;
        int vanilla = 0;
        for (String member : members) {
            final String key = RegistryKeys.key(member);
            if (RegistryKeys.isVanilla(key)) {
                vanilla++;
                continue;
            }
            expanded++;
            final String slot = slot(table, skill, key);
            final Value held = values.get(slot);
            // Two tags covering one id: the later wins. A direct id already there stays.
            if (held == null || held.fromTag()) {
                values.put(slot, new Value(table, skill, key, number, true, entry));
            }
        }
        info(at + "expands to " + expanded + " ids" + (vanilla > 0
                ? " (" + vanilla + " minecraft: members skipped: a mod file never sets vanilla values)" : ""));
    }

    static @NotNull String slot(@NotNull Table table, @Nullable String skill, @NotNull String key) {
        return table.jsonName + '|' + (skill == null ? "" : skill) + '|' + key;
    }

    // --- diagnostics ---------------------------------------------------------------

    private void reject(String message) {
        rejected++;
        warns++;
        add(warns <= WARN_CAP ? Level.WARN : Level.DEBUG, message);
    }

    private void info(String message) {
        add(Level.INFO, message);
    }

    private void add(Level level, String message) {
        diagnostics.add(new Diagnostic(level, source + ": " + message));
    }

    // --- the JSON tree -----------------------------------------------------------------

    /**
     * The whole document as {@link Obj}s (fields in document order), lists, strings, {@link BigDecimal}s and booleans. Read by hand
     * rather than through Gson's {@code JsonObject} because that keeps the last of two equal keys without a word: here
     * a duplicate key is a WARN (the later value is used).
     */
    private Object readDocument(Reader json) throws IOException {
        final JsonReader reader = new JsonReader(json);
        final Object root = readValue(reader, "");
        if (reader.peek() != JsonToken.END_DOCUMENT) {
            throw new IllegalStateException("content after the end of the JSON document");
        }
        return root;
    }

    private Object readValue(JsonReader reader, String path) throws IOException {
        switch (reader.peek()) {
            case BEGIN_OBJECT -> {
                final Map<String, Object> map = new LinkedHashMap<>();
                reader.beginObject();
                while (reader.hasNext()) {
                    final String name = reader.nextName();
                    final String at = path.isEmpty() ? name : path + "." + name;
                    final Object value = readValue(reader, at);
                    if (map.containsKey(name)) {
                        map.remove(name); // the later value takes the later position, as it is the one used
                        reject("\"" + at + "\" appears twice; the later value is used");
                    }
                    map.put(name, value);
                }
                reader.endObject();
                return new Obj(Collections.unmodifiableMap(map));
            }
            case BEGIN_ARRAY -> {
                final List<Object> list = new ArrayList<>();
                reader.beginArray();
                while (reader.hasNext()) {
                    list.add(readValue(reader, path));
                }
                reader.endArray();
                return Collections.unmodifiableList(list);
            }
            case STRING -> {
                return reader.nextString();
            }
            case NUMBER -> {
                return new BigDecimal(reader.nextString());
            }
            case BOOLEAN -> {
                return reader.nextBoolean();
            }
            case NULL -> {
                reader.nextNull();
                return JSON_NULL;
            }
            default -> throw new IllegalStateException("unexpected " + reader.peek() + " at " + reader.getPath());
        }
    }

    /** A JSON object: its fields in document order. A type of its own so the tree needs no unchecked cast. */
    private record Obj(Map<String, Object> fields) {
    }

    /** The number as an {@code int} when it is a whole number in range, else {@code null}. */
    private static @Nullable Integer exactInt(BigDecimal n) {
        try {
            return n.intValueExact();
        } catch (ArithmeticException e) {
            return null; // a fraction, or out of int range: the caller rejects it, naming the value
        }
    }

    private static String describe(Object value) {
        if (value instanceof Obj) {
            return "an object";
        }
        if (value instanceof List<?>) {
            return "a list";
        }
        if (value instanceof String) {
            return "a string";
        }
        if (value instanceof BigDecimal) {
            return "a number";
        }
        if (value instanceof Boolean) {
            return "true / false";
        }
        return "null";
    }

    private static String render(Object value) {
        if (value instanceof String s) {
            return "\"" + s + "\"";
        }
        if (value instanceof BigDecimal n) {
            return n.toString(); // 1E+400 stays short; 1.5, -3 and 3000000000 print as written
        }
        if (value == JSON_NULL) {
            return "null";
        }
        return describe(value);
    }
}
