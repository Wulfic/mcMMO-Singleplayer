package com.gmail.nossr50.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.nodes.CollectionNode;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;
import org.yaml.snakeyaml.representer.Representer;

/**
 * A minimal, snakeyaml-backed re-implementation of the slice of Bukkit's
 * {@code YamlConfiguration}/{@code ConfigurationSection} API that mcMMO's config classes use.
 *
 * <p>The Fabric port keeps mcMMO's {@code .yml} config files and their dotted key addresses
 * (e.g. {@code "Skills.Mining.DoubleDrops.ChanceMax"}) essentially unchanged, so instead of
 * rewriting every config getter we reproduce the accessor surface those getters call. Paths are
 * dot-delimited; nested maps are sections.
 *
 * <p>This type doubles as both the root document and a section view: {@link #getConfigurationSection}
 * returns another {@code YamlConfiguration} sharing the same backing map with a base-path prefix,
 * so {@link #set} through a section writes back to the root document.
 *
 * <p><b>Saving keeps comments</b> (TODO.md §90.C, ruling 10). A document loaded from text also keeps the node tree
 * it was composed from, comments included. {@link #save} represents the current data, copies each key's comments
 * from that tree (or from a second document's, so a back-filled key arrives with the shipped file's comment), and
 * writes with the loaded text's indent. Every save replaces the file whole, through {@link AtomicWrite}.
 *
 * <p>Deliberately Minecraft-free so it is fully unit-testable without a game bootstrap.
 */
public final class YamlConfiguration {

    private static final Logger LOGGER = LoggerFactory.getLogger("mcMMO/Config");

    /** The indent of a document not loaded from text, and of text with no indented line. */
    static final int DEFAULT_INDENT = 2;

    /**
     * The serializer writes a blank comment line as the current indent; a whitespace-only line is just blank. Safe for
     * data too: snakeyaml writes a string holding a whitespace-only line double-quoted, never as a block
     * ({@code ConfigWriterTest.aMultiLineValueKeepsItsWhitespaceOnlyLine} pins it).
     */
    private static final Pattern WHITESPACE_ONLY_LINE = Pattern.compile("(?m)^[ \\t]+$");

    /** The backing document, shared by all section views of the same config. */
    private final @NotNull Map<String, Object> root;
    /** Dotted prefix this view is rooted at; empty for the document root. */
    private final @NotNull String basePath;
    /** The tree the document was composed from, comments included; {@code null} when it was not loaded from text. */
    private final @Nullable Node source;
    /** The loaded text's indent, reused on save. */
    private final int indent;

    private YamlConfiguration(@NotNull Map<String, Object> root, @NotNull String basePath, @Nullable Node source,
            int indent) {
        this.root = root;
        this.basePath = basePath;
        this.source = source;
        this.indent = indent;
    }

    /** Creates an empty configuration. */
    public static @NotNull YamlConfiguration empty() {
        return new YamlConfiguration(new LinkedHashMap<>(), "", null, DEFAULT_INDENT);
    }

    /** Loads a configuration from a YAML file, or an empty one if the file is missing/blank. */
    public static @NotNull YamlConfiguration loadConfiguration(@NotNull Path file)
            throws IOException {
        if (!Files.exists(file)) {
            return empty();
        }
        return load(Files.readString(file, StandardCharsets.UTF_8), file.toString());
    }

    /** Loads a configuration from a stream (e.g. a bundled jar resource). Closes the stream. */
    public static @NotNull YamlConfiguration loadConfiguration(@NotNull InputStream in)
            throws IOException {
        try (InputStream stream = in) {
            return load(new String(stream.readAllBytes(), StandardCharsets.UTF_8), "a bundled resource");
        }
    }

    private static @NotNull YamlConfiguration load(@NotNull String text, @NotNull String origin) {
        // A fresh Yaml per load: snakeyaml's Yaml is not thread-safe to share.
        final Object data = new Yaml().load(text);
        return new YamlConfiguration(asMap(data), "", compose(text, origin), indentOf(text));
    }

    /**
     * The comment-bearing tree of {@code text}, or {@code null}. The data was already read without comments, so a
     * failure here costs only the comments of the next save; it is logged, not thrown.
     */
    private static @Nullable Node compose(@NotNull String text, @NotNull String origin) {
        try {
            final LoaderOptions options = new LoaderOptions();
            options.setProcessComments(true);
            return new Yaml(options).compose(new StringReader(text));
        } catch (RuntimeException e) {
            LOGGER.warn("Could not read the comments of {}; its next save keeps the data but not the comments",
                    origin, e);
            return null;
        }
    }

    /** The smallest indent of a line that is not blank and not a comment, clamped to what the emitter accepts. */
    static int indentOf(@NotNull String text) {
        int smallest = Integer.MAX_VALUE;
        for (String line : text.split("\\R")) {
            int spaces = 0;
            while (spaces < line.length() && line.charAt(spaces) == ' ') {
                spaces++;
            }
            if (spaces > 0 && spaces < line.length() && line.charAt(spaces) != '#') {
                smallest = Math.min(smallest, spaces);
            }
        }
        return smallest == Integer.MAX_VALUE ? DEFAULT_INDENT : Math.max(2, Math.min(10, smallest));
    }

    @SuppressWarnings("unchecked")
    private static @NotNull Map<String, Object> asMap(@Nullable Object o) {
        if (o instanceof Map<?, ?> map) {
            // snakeyaml yields String keys for mappings; copy into a stable-ordered map.
            final Map<String, Object> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> e : map.entrySet()) {
                result.put(String.valueOf(e.getKey()), e.getValue());
            }
            return result;
        }
        return new LinkedHashMap<>();
    }

    // ------------------------------------------------------------------ raw access

    private @NotNull String fullPath(@NotNull String path) {
        return basePath.isEmpty() ? path : basePath + "." + path;
    }

    /** Resolves an absolute (already prefixed) dotted path to its raw value, or {@code null}. */
    private @Nullable Object resolve(@NotNull String absolutePath) {
        if (absolutePath.isEmpty()) {
            return root;
        }
        Object current = root;
        for (String part : absolutePath.split("\\.")) {
            if (!(current instanceof Map<?, ?> map)) {
                return null;
            }
            current = map.get(part);
        }
        return current;
    }

    /** Returns the raw value at {@code path} relative to this view, or {@code null}. */
    public @Nullable Object get(@NotNull String path) {
        return resolve(fullPath(path));
    }

    // ------------------------------------------------------------------ typed getters

    public boolean getBoolean(@NotNull String path) {
        return getBoolean(path, false);
    }

    public boolean getBoolean(@NotNull String path, boolean def) {
        final Object o = get(path);
        if (o instanceof Boolean b) {
            return b;
        }
        if (o instanceof String s) {
            return Boolean.parseBoolean(s);
        }
        return def;
    }

    public int getInt(@NotNull String path) {
        return getInt(path, 0);
    }

    public int getInt(@NotNull String path, int def) {
        final Object o = get(path);
        if (o instanceof Number n) {
            return n.intValue();
        }
        if (o instanceof String s) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException ignored) {
                // fall through to default
            }
        }
        return def;
    }

    public long getLong(@NotNull String path) {
        return getLong(path, 0L);
    }

    public long getLong(@NotNull String path, long def) {
        final Object o = get(path);
        if (o instanceof Number n) {
            return n.longValue();
        }
        if (o instanceof String s) {
            try {
                return Long.parseLong(s.trim());
            } catch (NumberFormatException ignored) {
                // fall through to default
            }
        }
        return def;
    }

    public double getDouble(@NotNull String path) {
        return getDouble(path, 0.0D);
    }

    public double getDouble(@NotNull String path, double def) {
        final Object o = get(path);
        if (o instanceof Number n) {
            return n.doubleValue();
        }
        if (o instanceof String s) {
            try {
                return Double.parseDouble(s.trim());
            } catch (NumberFormatException ignored) {
                // fall through to default
            }
        }
        return def;
    }

    public @Nullable String getString(@NotNull String path) {
        return getString(path, null);
    }

    public @Nullable String getString(@NotNull String path, @Nullable String def) {
        final Object o = get(path);
        return o != null ? String.valueOf(o) : def;
    }

    /** Returns the list at {@code path} with every element stringified; empty if absent/not a list. */
    public @NotNull List<String> getStringList(@NotNull String path) {
        final List<String> result = new ArrayList<>();
        if (get(path) instanceof List<?> list) {
            for (Object element : list) {
                result.add(String.valueOf(element));
            }
        }
        return result;
    }

    public @Nullable List<?> getList(@NotNull String path) {
        return get(path) instanceof List<?> list ? list : null;
    }

    // ------------------------------------------------------------------ structure

    /** True if the path exists as a key (even if its value is {@code null}). */
    public boolean contains(@NotNull String path) {
        final String full = fullPath(path);
        final int lastDot = full.lastIndexOf('.');
        final String parentPath = lastDot < 0 ? "" : full.substring(0, lastDot);
        final String leaf = lastDot < 0 ? full : full.substring(lastDot + 1);
        return resolve(parentPath) instanceof Map<?, ?> map && map.containsKey(leaf);
    }

    public boolean isConfigurationSection(@NotNull String path) {
        return get(path) instanceof Map<?, ?>;
    }

    /** Returns a section view rooted at {@code path}, or {@code null} if it is not a section. */
    public @Nullable YamlConfiguration getConfigurationSection(@NotNull String path) {
        return get(path) instanceof Map<?, ?> ? new YamlConfiguration(root, fullPath(path), source, indent) : null;
    }

    /**
     * Returns the keys of this section. When {@code deep} is false, only immediate child keys;
     * when true, all descendant keys as dot-joined paths. Order follows the file.
     */
    public @NotNull Set<String> getKeys(boolean deep) {
        final Set<String> keys = new LinkedHashSet<>();
        if (resolve(basePath) instanceof Map<?, ?> section) {
            collectKeys(section, "", deep, keys);
        }
        return keys;
    }

    private static void collectKeys(@NotNull Map<?, ?> section, @NotNull String prefix,
            boolean deep, @NotNull Set<String> out) {
        for (Map.Entry<?, ?> entry : section.entrySet()) {
            final String key = prefix + entry.getKey();
            out.add(key);
            if (deep && entry.getValue() instanceof Map<?, ?> child) {
                collectKeys(child, key + ".", deep, out);
            }
        }
    }

    // ------------------------------------------------------------------ mutation

    /**
     * Sets (or, when {@code value} is {@code null}, removes) the value at {@code path},
     * creating intermediate sections as needed.
     */
    @SuppressWarnings("unchecked")
    public void set(@NotNull String path, @Nullable Object value) {
        final String[] parts = fullPath(path).split("\\.");
        Map<String, Object> node = root;
        for (int i = 0; i < parts.length - 1; i++) {
            final Object child = node.get(parts[i]);
            if (child instanceof Map<?, ?> childMap) {
                node = (Map<String, Object>) childMap;
            } else {
                final Map<String, Object> created = new LinkedHashMap<>();
                node.put(parts[i], created);
                node = created;
            }
        }
        final String leaf = parts[parts.length - 1];
        if (value == null) {
            node.remove(leaf);
        } else {
            node.put(leaf, value);
        }
    }

    /** {@link #save(Path, YamlConfiguration)} with no second document to take comments from. */
    public void save(@NotNull Path file) throws IOException {
        save(file, null);
    }

    /**
     * Writes this configuration (the whole document for the root view) to {@code file}, whole or not at all.
     *
     * @param commentFallback where a key this document did not load from text takes its comments: the shipped
     *        defaults, so a back-filled option arrives documented. {@code null} for none.
     */
    public void save(@NotNull Path file, @Nullable YamlConfiguration commentFallback) throws IOException {
        save(file, commentFallback, AtomicWrite.REPLACE);
    }

    /** {@link #save(Path, YamlConfiguration)} with the final move named, so a test can make it fail. */
    public void save(@NotNull Path file, @Nullable YamlConfiguration commentFallback, @NotNull AtomicWrite.Mover mover)
            throws IOException {
        final byte[] text = render(commentFallback).getBytes(StandardCharsets.UTF_8);
        AtomicWrite.write(file, out -> out.write(text), mover);
    }

    /** The YAML {@link #save} writes. */
    @NotNull String render(@Nullable YamlConfiguration commentFallback) {
        final DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setProcessComments(true);
        options.setIndent(indent);
        options.setIndicatorIndent(indent);
        options.setIndentWithIndicator(true);
        options.setWidth(4096);
        options.setSplitLines(false);
        final Yaml yaml = new Yaml(new SafeConstructor(new LoaderOptions()), new Representer(options), options);
        final Node tree = yaml.represent(resolve(basePath));
        transferComments(tree, at(source, basePath),
                commentFallback == null ? null : at(commentFallback.source, basePath));
        final StringWriter out = new StringWriter();
        yaml.serialize(tree, out);
        return WHITESPACE_ONLY_LINE.matcher(out.toString()).replaceAll("");
    }

    /** The node at a dotted path in a composed tree, or {@code null}. */
    private static @Nullable Node at(@Nullable Node tree, @NotNull String path) {
        Node current = tree;
        if (path.isEmpty()) {
            return current;
        }
        for (String part : path.split("\\.")) {
            final NodeTuple tuple = current instanceof MappingNode mapping ? tuples(mapping).get(part) : null;
            if (tuple == null) {
                return null;
            }
            current = tuple.getValueNode();
        }
        return current;
    }

    /**
     * Give {@code target} (freshly represented, so comment-free) the comments of the node at the same place in
     * {@code loaded}, or in {@code fallback} where {@code loaded} has nothing there. A key the file already had keeps
     * that file's comments, even none: a comment the player deleted stays deleted.
     */
    private static void transferComments(@NotNull Node target, @Nullable Node loaded, @Nullable Node fallback) {
        final Node from = loaded != null ? loaded : fallback;
        copyComments(from, target);
        // A list written inline ([a, b]) stays inline: the emitter's default is block style for every collection.
        if (target instanceof CollectionNode<?> collection && from instanceof CollectionNode<?> original) {
            collection.setFlowStyle(original.getFlowStyle());
        }
        if (target instanceof MappingNode mapping) {
            final Map<String, NodeTuple> fromLoaded = loaded instanceof MappingNode m ? tuples(m) : Map.of();
            final Map<String, NodeTuple> fromFallback = fallback instanceof MappingNode m ? tuples(m) : Map.of();
            for (NodeTuple tuple : mapping.getValue()) {
                final String key = keyOf(tuple);
                final NodeTuple kept = fromLoaded.get(key);
                final NodeTuple shipped = fromFallback.get(key);
                copyComments(kept != null ? kept.getKeyNode() : shipped != null ? shipped.getKeyNode() : null,
                        tuple.getKeyNode());
                transferComments(tuple.getValueNode(), kept == null ? null : kept.getValueNode(),
                        shipped == null ? null : shipped.getValueNode());
            }
        } else if (target instanceof SequenceNode sequence) {
            final List<Node> items = sequence.getValue();
            for (int i = 0; i < items.size(); i++) {
                transferComments(items.get(i), item(loaded, i), item(fallback, i));
            }
        }
    }

    private static @Nullable Node item(@Nullable Node sequence, int index) {
        return sequence instanceof SequenceNode s && index < s.getValue().size() ? s.getValue().get(index) : null;
    }

    private static void copyComments(@Nullable Node from, @NotNull Node to) {
        if (from != null) {
            to.setBlockComments(from.getBlockComments());
            to.setInLineComments(from.getInLineComments());
            to.setEndComments(from.getEndComments());
        }
    }

    private static @NotNull Map<String, NodeTuple> tuples(@NotNull MappingNode mapping) {
        final Map<String, NodeTuple> byKey = new HashMap<>();
        for (NodeTuple tuple : mapping.getValue()) {
            byKey.putIfAbsent(keyOf(tuple), tuple);
        }
        return byKey;
    }

    private static @NotNull String keyOf(@NotNull NodeTuple tuple) {
        return tuple.getKeyNode() instanceof ScalarNode scalar ? scalar.getValue() : String.valueOf(tuple.getKeyNode());
    }
}
