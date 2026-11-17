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
 *   "combat_xp":   { "examplemod:goblin": 2.5 },
 *   "repair":      { "examplemod:ruby_sword": { "material": "examplemod:ruby", "minimum_quantity": 2 } },
 *   "salvage":     { "examplemod:ruby_sword": { "material": "examplemod:ruby", "maximum_quantity": 2 } } }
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
        ENTITY("entity type"),
        ITEM("item");

        private final String noun;

        Kind(String noun) {
            this.noun = noun;
        }
    }

    /** The schema v1 tables. */
    public enum Table {
        BLOCK_XP("block_xp", Kind.BLOCK, Set.of("mining", "woodcutting", "excavation", "herbalism")),
        BONUS_DROPS("bonus_drops", Kind.BLOCK, Set.of("mining", "woodcutting", "herbalism")),
        COMBAT_XP("combat_xp", Kind.ENTITY, Set.of()),
        /** Item -> {@link Gear} with {@code minimum_quantity} (C.4). */
        REPAIR("repair", Kind.ITEM, Set.of()),
        /** Item -> {@link Gear} with {@code maximum_quantity} (C.4). */
        SALVAGE("salvage", Kind.ITEM, Set.of());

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

        /** The lower-case skills a by-skill table takes; empty for the others. The wiki's JSON Schema must agree. */
        public @NotNull Set<String> skills() {
            return skills;
        }

        /** Whether each entry is a {@link Gear} object ({@code repair}, {@code salvage}) rather than a number. */
        public boolean isGear() {
            return kind == Kind.ITEM;
        }

        /** The entry's quantity field: {@code minimum_quantity} for repair, {@code maximum_quantity} for salvage. */
        public @Nullable String quantityField() {
            return switch (this) {
                case REPAIR -> "minimum_quantity";
                case SALVAGE -> "maximum_quantity";
                default -> null;
            };
        }

        /** Every field a {@link Gear} entry of this table takes; empty for the number tables. The schema must agree. */
        public @NotNull Set<String> gearFields() {
            final String quantity = quantityField();
            return quantity == null ? Set.of() : Set.of("material", "minimum_level", "xp_multiplier", quantity);
        }
    }

    /**
     * The highest durability Repair and Salvage can hold: both keep it as a {@code short}, so a larger {@code
     * max_damage} would wrap negative. An item above it is refused, never clamped (a clamped value repairs wrongly).
     */
    public static final int MAX_DURABILITY = Short.MAX_VALUE;

    /**
     * One {@code repair} / {@code salvage} entry. Every field but {@code material} is optional: {@code null} means
     * "unstated", and the automatic value for this item and material fills it ({@link GearDefaults}).
     *
     * @param material     the item Repair consumes / Salvage returns, a full id ({@code minecraft:} allowed: only the
     *                     entry's own key must not be vanilla)
     * @param minimumLevel {@code minimum_level}, whole and {@code >= 0}
     * @param xpMultiplier {@code xp_multiplier}, {@code > 0}
     * @param quantity     {@code minimum_quantity} (repair) / {@code maximum_quantity} (salvage), whole and {@code >= 1}
     */
    public record Gear(@NotNull String material, @Nullable Integer minimumLevel, @Nullable Double xpMultiplier,
            @Nullable Integer quantity) {
        @Override
        public @NotNull String toString() {
            return material + (quantity == null ? "" : " x" + quantity)
                    + (minimumLevel == null ? "" : ", level " + minimumLevel)
                    + (xpMultiplier == null ? "" : ", xp " + xpMultiplier);
        }
    }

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
     * @param number  XP (integral) for {@code block_xp}, {@code 1} for {@code bonus_drops} and the gear tables, the
     *                multiplier for {@code combat_xp}
     * @param fromTag whether it came from a {@code #tag} entry (a direct id beats it, C.3 plan 2)
     * @param via     the entry that set it: the id itself, or the {@code #tag}
     * @param gear    the entry for {@code repair} / {@code salvage}; {@code null} for every other table
     */
    public record Value(@NotNull Table table, @Nullable String skill, @NotNull String key, double number,
            boolean fromTag, @NotNull String via, @Nullable Gear gear) {
    }

    /**
     * What one file contributed.
     *
     * @param refused  the whole file was refused (an ERROR says why); {@link #values} is then empty
     * @param accepted entries kept (a {@code #tag} entry counts once, whatever it expands to)
     * @param rejected entries skipped, each with a WARN (or counted past {@link #WARN_CAP})
     */
    public record Result(@NotNull String source, boolean refused, @NotNull List<Value> values,
            @NotNull List<Diagnostic> diagnostics, int accepted, int rejected) {
    }

    /** The live registries, as plain strings. */
    public interface Ids {
        /** Whether a {@code kind} with this full id ({@code examplemod:ruby_ore}) exists. */
        boolean exists(@NotNull Kind kind, @NotNull String id);

        /** The full ids of the tag's members, or {@code null} when no such tag exists (as opposed to an empty one). */
        @Nullable Collection<String> tag(@NotNull Kind kind, @NotNull String tagId);

        /** An item's {@code max_damage}: 0 when it takes no damage (or does not exist). */
        int maxDamage(@NotNull String itemId);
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
            } else {
                reject("\"" + name + "\" is not a table mcMMO knows (known: block_xp, bonus_drops, combat_xp, repair, "
                        + "salvage); skipped");
            }
        }
        if (warns > WARN_CAP) {
            add(Level.WARN, (warns - WARN_CAP) + " more rejected entries not shown (all of them at DEBUG)");
        }
        info(accepted + " entries accepted (" + values.size() + " values), " + rejected + " rejected");
        return new Result(source, false, List.copyOf(values.values()), List.copyOf(diagnostics), accepted, rejected);
    }

    private Result refuse(String why) {
        add(Level.ERROR, "refused: the file " + why + ".");
        return new Result(source, true, List.of(), List.copyOf(diagnostics), 0, 0);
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
        if (table.isGear()) {
            readGearEntries(table, map, values);
            return;
        }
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
                put(table, skill, entry, number, null, where, values);
            }
        }
    }

    /** {@code repair} / {@code salvage}: id -> {@link Gear} object. */
    private void readGearEntries(Table table, Map<String, Object> entries, Map<String, Value> values) {
        for (Map.Entry<String, Object> e : entries.entrySet()) {
            final Gear gear = gear(table, e.getKey(), e.getValue());
            if (gear != null) {
                put(table, null, e.getKey(), 1, gear, table.jsonName, values);
            }
        }
    }

    /** One gear object, or {@code null} after a WARN when it cannot be used. An unknown field is ignored, with a WARN. */
    private @Nullable Gear gear(Table table, String entry, Object body) {
        final String at = "\"" + table.jsonName + "\" \"" + entry + "\": ";
        if (!(body instanceof Obj obj)) {
            reject(at + "must be an object { \"material\": \"<mod id>:<item>\", ... }, not " + describe(body)
                    + "; skipped");
            return null;
        }
        final Map<String, Object> fields = obj.fields();
        final String quantityField = table.quantityField();
        final Set<String> known = table.gearFields();
        for (String field : fields.keySet()) {
            if (!known.contains(field)) {
                warn(at + "\"" + field + "\" is not a field of a " + table.jsonName + " entry (known: material, "
                        + "minimum_level, xp_multiplier, " + quantityField + "); that field is ignored");
            }
        }
        final Object material = fields.get("material");
        if (material == null) {
            reject(at + "has no \"material\" (the item " + (table == Table.REPAIR ? "Repair consumes"
                    : "Salvage returns") + "); skipped");
            return null;
        }
        if (!(material instanceof String m) || !ID.matcher(m).matches()) {
            reject(at + "\"material\": " + render(material) + " is not a full item id (namespace:path); skipped");
            return null;
        }
        if (!ids.exists(Kind.ITEM, m)) {
            reject(at + "\"material\": \"" + m + "\" is no item in the game (is the mod installed?); skipped");
            return null;
        }
        final Object level = fields.get("minimum_level");
        final Integer minimumLevel = level instanceof BigDecimal n ? exactInt(n) : null;
        if (level != null && (minimumLevel == null || minimumLevel < 0)) {
            reject(at + "\"minimum_level\": " + render(level) + " is not a whole number 0 or more; skipped");
            return null;
        }
        final Object xp = fields.get("xp_multiplier");
        final double multiplier = xp instanceof BigDecimal n ? n.doubleValue() : Double.NaN;
        if (xp != null && (Double.isNaN(multiplier) || Double.isInfinite(multiplier) || multiplier <= 0)) {
            reject(at + "\"xp_multiplier\": " + render(xp) + " is not a positive multiplier; skipped");
            return null;
        }
        final Object qty = fields.get(quantityField);
        final Integer quantity = qty instanceof BigDecimal n ? exactInt(n) : null;
        if (qty != null && (quantity == null || quantity < 1)) {
            reject(at + "\"" + quantityField + "\": " + render(qty) + " is not a whole number 1 or more; skipped");
            return null;
        }
        return new Gear(m, minimumLevel, xp == null ? null : multiplier, quantity);
    }

    /** {@code bonus_drops.<skill>}: a list of ids and tags, each turned on. */
    private void readIdList(Table table, String skill, Object body, String where, Map<String, Value> values) {
        if (!(body instanceof List<?> list)) {
            reject("\"" + where + "\" must be a JSON list of ids, not " + describe(body) + "; skipped");
            return;
        }
        for (Object member : list) {
            if (member instanceof String id) {
                put(table, skill, id, 1, null, where, values);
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
    private void put(Table table, @Nullable String skill, String entry, double number, @Nullable Gear gear,
            String where, Map<String, Value> values) {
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
            final String durability = table.isGear() ? durabilityProblem(id) : null;
            if (durability != null) {
                reject(at + durability + "; skipped");
                return;
            }
            accepted++;
            // A direct id beats a tag that also covers it, wherever the tag sits in the file.
            values.put(slot(table, skill, RegistryKeys.key(id)),
                    new Value(table, skill, RegistryKeys.key(id), number, false, entry, gear));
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
        int undamageable = 0;
        for (String member : members) {
            final String key = RegistryKeys.key(member);
            if (RegistryKeys.isVanilla(key)) {
                vanilla++;
                continue;
            }
            if (table.isGear() && durabilityProblem(member) != null) {
                undamageable++;
                continue;
            }
            expanded++;
            final String slot = slot(table, skill, key);
            final Value held = values.get(slot);
            // Two tags covering one id: the later wins. A direct id already there stays.
            if (held == null || held.fromTag()) {
                values.put(slot, new Value(table, skill, key, number, true, entry, gear));
            }
        }
        info(at + "expands to " + expanded + " ids" + (vanilla > 0
                ? " (" + vanilla + " minecraft: members skipped: a mod file never sets vanilla values)" : "")
                + (undamageable > 0 ? " (" + undamageable + " members skipped: no durability, or more than "
                        + MAX_DURABILITY + ")" : ""));
    }

    /** Why Repair / Salvage cannot hold this item, or {@code null} when they can. */
    private @Nullable String durabilityProblem(String itemId) {
        final int maxDamage = ids.maxDamage(itemId);
        if (maxDamage <= 0) {
            return "this item has no durability, so Repair and Salvage have nothing to act on";
        }
        if (maxDamage > MAX_DURABILITY) {
            return "this item's durability " + maxDamage + " is above " + MAX_DURABILITY
                    + ", the most Repair and Salvage can hold";
        }
        return null;
    }

    static @NotNull String slot(@NotNull Table table, @Nullable String skill, @NotNull String key) {
        return table.jsonName + '|' + (skill == null ? "" : skill) + '|' + key;
    }

    // --- diagnostics ---------------------------------------------------------------

    private void reject(String message) {
        rejected++;
        warn(message);
    }

    /** A WARN that skips no entry (an ignored field), under the same cap. */
    private void warn(String message) {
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
