package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.compat.CompatFile;
import com.gmail.nossr50.config.compat.CompatFile.Kind;
import com.gmail.nossr50.config.compat.CompatFile.Level;
import com.gmail.nossr50.config.compat.CompatFile.Table;
import com.gmail.nossr50.util.NodePaths;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/**
 * <b>The mod-author docs say what the parser does</b> (TODO.md §88.C C.7). The compat file is a public contract: a mod
 * author writes against {@code wiki/Mod-Compatibility.md} and {@code wiki/mcmmo-compat.schema.json}, never against
 * {@link CompatFile}. So each is held to the code:
 *
 * <ul>
 *   <li>the schema's tables, skills, entry fields and {@code format} ceiling are exactly {@link CompatFile}'s, both
 *       directions (a table the parser gained and the schema lacks makes an editor flag a valid file; one the schema
 *       has and the parser lacks is a WARN the author was told is fine);</li>
 *   <li>every {@code json} example on the page parses with <b>no</b> WARN or ERROR, and together they show every
 *       table;</li>
 *   <li>every wiki-internal link in {@code wiki/*.md} and {@code README.md} reaches a page and heading that exist
 *       (the new page added links in four files; nothing checked a wiki link before).</li>
 * </ul>
 *
 * <p>Each check has a negative twin below, so a green run cannot come from a blind checker.
 */
class ModCompatDocsTest {

    private static final Path PAGE = NodePaths.repo("wiki", "Mod-Compatibility.md");
    private static final Path SCHEMA = NodePaths.repo("wiki", "mcmmo-compat.schema.json");
    private static final Path WIKI = NodePaths.repo("wiki");
    private static final Path README = NodePaths.repo("README.md");

    // --- the schema is the parser's ------------------------------------------------------

    @Test
    void schemaTablesAreExactlyTheParsersTables() {
        final Set<String> schemaTables = new TreeSet<>(properties(schema()).keySet());
        schemaTables.remove("$schema");
        schemaTables.remove("format");
        final Set<String> parserTables = Arrays.stream(Table.values()).map(Table::jsonName)
                .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(parserTables, schemaTables, "wiki/mcmmo-compat.schema.json's tables vs CompatFile.Table");
        assertFalse(schema().get("additionalProperties").getAsBoolean(),
                "the schema must flag an unknown table (a typo) rather than accept it");
    }

    @Test
    void schemaSkillsAreExactlyTheParsersSkills() {
        int bySkill = 0;
        for (Table table : Table.values()) {
            final JsonObject node = properties(schema()).get(table.jsonName()).getAsJsonObject();
            if (!table.bySkill()) {
                assertFalse(node.has("properties"), table.jsonName() + " is not split by skill in CompatFile");
                continue;
            }
            bySkill++;
            assertEquals(new TreeSet<>(table.skills()), new TreeSet<>(properties(node).keySet()),
                    "schema skills of " + table.jsonName());
        }
        assertEquals(2, bySkill, "block_xp and bonus_drops are the by-skill tables");
    }

    @Test
    void schemaGearFieldsAreExactlyTheParsersFields() {
        final JsonObject defs = schema().getAsJsonObject("$defs");
        int gear = 0;
        for (Table table : Table.values()) {
            if (!table.isGear()) {
                continue;
            }
            gear++;
            final JsonObject entry = defs.getAsJsonObject(table.jsonName() + "Entry");
            assertEquals(new TreeSet<>(table.gearFields()), new TreeSet<>(properties(entry).keySet()),
                    "schema fields of a " + table.jsonName() + " entry");
            assertEquals("[\"material\"]", entry.get("required").toString(), table.jsonName() + ": only material");
            assertFalse(entry.get("additionalProperties").getAsBoolean(), "an unknown field is flagged");
        }
        assertEquals(2, gear, "repair and salvage");
    }

    @Test
    void schemaFormatIsTheParsersFormat() {
        final JsonObject format = properties(schema()).get("format").getAsJsonObject();
        assertEquals(1, format.get("minimum").getAsInt());
        assertEquals(CompatFile.FORMAT, format.get("maximum").getAsInt(),
                "the schema's newest format must be the newest CompatFile reads");
        assertEquals("[\"format\"]", schema().get("required").toString());
    }

    // --- the page's examples parse clean -------------------------------------------------

    @Test
    void everyExampleOnThePageParsesWithNoWarning() {
        final List<String> examples = jsonBlocks(read(PAGE));
        assertFalse(examples.isEmpty(), "Mod-Compatibility.md has no ```json example");
        final Set<Table> shown = EnumSet.noneOf(Table.class);
        for (String example : examples) {
            final CompatFile.Result result = CompatFile.parse("Mod-Compatibility.md", new StringReader(example),
                    EXAMPLE_IDS);
            final List<String> loud = result.diagnostics().stream()
                    .filter(d -> d.level() == Level.WARN || d.level() == Level.ERROR)
                    .map(CompatFile.Diagnostic::message).toList();
            assertTrue(loud.isEmpty(), "a documented example must load clean: " + loud);
            assertFalse(result.refused());
            assertEquals(0, result.rejected());
            result.values().forEach(v -> shown.add(v.table()));
        }
        assertEquals(EnumSet.allOf(Table.class), shown, "the examples together show every table");
    }

    /** The twin: the same examples against a game with none of their ids. Every entry must be rejected. */
    @Test
    void theExampleCheckSeesAMissingId() {
        final CompatFile.Ids empty = new FakeIds(Set.of(), Map.of());
        for (String example : jsonBlocks(read(PAGE))) {
            final CompatFile.Result result = CompatFile.parse("Mod-Compatibility.md", new StringReader(example), empty);
            assertTrue(result.rejected() > 0, "an example the parser cannot fault proves nothing");
            assertEquals(0, result.accepted());
        }
    }

    // --- wiki links resolve ----------------------------------------------------------------

    @Test
    void everyWikiLinkReachesAPageAndHeading() {
        final Map<String, String> pages = wikiPages();
        final List<String> broken = new ArrayList<>();
        int checked = 0;
        for (Map.Entry<String, String> page : pages.entrySet()) {
            for (Link link : links(page.getValue())) {
                if (link.target.contains("://") || link.target.startsWith("mailto:")) {
                    continue;
                }
                checked++;
                checkWikiTarget(pages, "wiki/" + page.getKey() + ".md:" + link.line, link.target, page.getKey(),
                        broken);
            }
        }
        for (Link link : links(read(README))) {
            final String where = "README.md:" + link.line;
            if (link.target.startsWith("../../wiki/")) {
                checked++;
                checkWikiTarget(pages, where, link.target.substring("../../wiki/".length()), null, broken);
            } else if (link.target.startsWith("#")) {
                checked++;
                if (!anchors(read(README)).contains(link.target.substring(1))) {
                    broken.add(where + " no heading " + link.target);
                }
            }
        }
        assertTrue(broken.isEmpty(), "broken wiki links: " + broken);
        assertTrue(checked >= 50, "only " + checked + " wiki links checked; the link reader is missing links");
        assertTrue(pages.containsKey("Mod-Compatibility"));
    }

    /** The twin: a missing page and a missing heading are both reported. */
    @Test
    void theLinkCheckSeesABrokenLink() {
        final Map<String, String> pages = Map.of("A", "# One\n## Two `code` → three\n[x](B) [y](A#nope) [z](#two-code--three)");
        final List<String> broken = new ArrayList<>();
        for (Link link : links(pages.get("A"))) {
            checkWikiTarget(pages, "A:" + link.line, link.target, "A", broken);
        }
        assertEquals(2, broken.size(), broken.toString());
    }

    @Test
    void anchorsFollowGitHubsRule() {
        final Set<String> anchors = anchors("""
                ### `/mcmmo inspect`
                ## Per-skill commands (`/mining`, `/swords`, …)
                ### Other mods' items, blocks and mobs
                ## Same
                ## Same
                ```
                # not a heading
                ```
                """);
        assertEquals(Set.of("mcmmo-inspect", "per-skill-commands-mining-swords-", "other-mods-items-blocks-and-mobs",
                "same", "same-1"), anchors);
    }

    // --- helpers -------------------------------------------------------------------------------

    private static void checkWikiTarget(Map<String, String> pages, String where, String target, @Nullable String self,
            List<String> broken) {
        final int hash = target.indexOf('#');
        final String page = hash < 0 ? target : target.substring(0, hash);
        final String anchor = hash < 0 ? null : target.substring(hash + 1);
        final String name = page.isEmpty() ? self : page;
        if (name == null || !pages.containsKey(name)) {
            broken.add(where + " no wiki page " + target);
            return;
        }
        if (anchor != null && !anchors(pages.get(name)).contains(anchor)) {
            broken.add(where + " no heading " + target);
        }
    }

    private record Link(int line, String target) {
    }

    private static final Pattern LINK = Pattern.compile("\\]\\(([^)\\s]+)\\)");
    private static final Pattern CODE_SPAN = Pattern.compile("`[^`]*`");
    private static final Pattern HEADING = Pattern.compile("^#{1,6}\\s+(.*?)\\s*#*\\s*$");
    private static final Pattern MD_LINK = Pattern.compile("\\[([^\\]]*)\\]\\([^)]*\\)");
    private static final Pattern HTML_ANCHOR = Pattern.compile("<a\\s+(?:name|id)=\"([^\"]+)\"");

    /** Links outside code fences and code spans. */
    private static List<Link> links(String markdown) {
        final List<Link> out = new ArrayList<>();
        boolean fence = false;
        final String[] lines = markdown.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].stripLeading().startsWith("```")) {
                fence = !fence;
                continue;
            }
            if (fence) {
                continue;
            }
            final Matcher m = LINK.matcher(CODE_SPAN.matcher(lines[i]).replaceAll(""));
            while (m.find()) {
                out.add(new Link(i + 1, m.group(1)));
            }
        }
        return out;
    }

    /**
     * GitHub's heading anchors: the heading's text (a link's text, not its URL), lower case, every character that is
     * not a letter, digit, space, {@code -} or {@code _} dropped, each space a {@code -}; a repeat gets {@code -1},
     * {@code -2}. Plus explicit {@code <a name|id>} anchors.
     */
    static Set<String> anchors(String markdown) {
        final Set<String> out = new LinkedHashSet<>();
        final Map<String, Integer> seen = new HashMap<>();
        boolean fence = false;
        for (String line : markdown.split("\n", -1)) {
            if (line.stripLeading().startsWith("```")) {
                fence = !fence;
                continue;
            }
            if (fence) {
                continue;
            }
            final Matcher h = HEADING.matcher(line);
            if (h.matches()) {
                final String text = MD_LINK.matcher(h.group(1)).replaceAll("$1").toLowerCase(Locale.ROOT);
                final String slug = text.replaceAll("[^\\p{L}\\p{N}_\\- ]", "").replace(' ', '-');
                final int n = seen.merge(slug, 1, Integer::sum) - 1;
                out.add(n == 0 ? slug : slug + "-" + n);
            }
            final Matcher a = HTML_ANCHOR.matcher(line);
            while (a.find()) {
                out.add(a.group(1));
            }
        }
        return out;
    }

    private static List<String> jsonBlocks(String markdown) {
        final List<String> out = new ArrayList<>();
        StringBuilder current = null;
        for (String line : markdown.split("\n", -1)) {
            final String trimmed = line.strip();
            if (current == null && trimmed.equals("```json")) {
                current = new StringBuilder();
            } else if (current != null && trimmed.equals("```")) {
                out.add(current.toString());
                current = null;
            } else if (current != null) {
                current.append(line).append('\n');
            }
        }
        assertEquals(null, current, "an unclosed ```json block");
        return out;
    }

    private static Map<String, String> wikiPages() {
        try (Stream<Path> files = Files.list(WIKI)) {
            final Map<String, String> pages = new HashMap<>();
            files.filter(p -> p.getFileName().toString().endsWith(".md")).forEach(p -> {
                final String file = p.getFileName().toString();
                pages.put(file.substring(0, file.length() - 3), read(p));
            });
            return pages;
        } catch (IOException e) {
            throw new UncheckedIOException("listing " + WIKI, e);
        }
    }

    private static JsonObject schema() {
        return JsonParser.parseString(read(SCHEMA)).getAsJsonObject();
    }

    private static Map<String, JsonElement> properties(JsonObject node) {
        return node.getAsJsonObject("properties").asMap();
    }

    private static String read(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8).replace("\r\n", "\n");
        } catch (IOException e) {
            throw new UncheckedIOException("reading " + path, e);
        }
    }

    /** A game holding every non-minecraft id an example names, plus vanilla items used as materials. */
    private static final CompatFile.Ids EXAMPLE_IDS = new FakeIds(null, Map.of());

    /**
     * {@code known == null}: every well-formed id exists, every tag exists with one modded member, and every item takes
     * 250 damage. Otherwise only {@code known} ids exist and only {@code tags} tags.
     */
    private record FakeIds(@Nullable Set<String> known, @NotNull Map<String, Collection<String>> tags)
            implements CompatFile.Ids {

        @Override
        public boolean exists(@NotNull Kind kind, @NotNull String id) {
            return known == null || known.contains(id);
        }

        @Override
        public @Nullable Collection<String> tag(@NotNull Kind kind, @NotNull String tagId) {
            if (known == null) {
                return List.of(tagId.replace(':', '_') + ":member", "minecraft:stone");
            }
            return tags.get(tagId);
        }

        @Override
        public int maxDamage(@NotNull String itemId) {
            return exists(Kind.ITEM, itemId) ? 250 : 0;
        }
    }
}
