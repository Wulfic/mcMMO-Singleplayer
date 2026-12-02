package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import com.gmail.nossr50.util.NodePaths;

/**
 * <b>Holds {@code wiki/Installation.md}'s per-loader minimums table to {@code gradle.properties}</b>,
 * cell by cell, for every Stonecutter node (TODO.md §99 M5).
 *
 * <h2>The defect this exists for</h2>
 * The table tells a player which loader build each jar needs. Its numbers are copies of pins that
 * move at every band change (the pre-release pins are re-checked each time, TODO.md *Open rows*).
 * {@link BandDocsMatchRealityTest} reads only the support-floor sentence, so before this test a
 * moved pin left the table stating the old minimum with every test green: a doc fact recorded once
 * and never re-read, the GitHub #7 shape.
 *
 * <h2>What a cell must say</h2>
 * Per node, the row labelled with that node's {@code supported_minecraft_versions} ({@code 26.3}, or
 * {@code 26.1 – 26.1.2} for a range):
 * <ul>
 *   <li>Fabric Loader {@code ≥ loader_floor.<node>}; Fabric API {@code `fabric_version.<node>`};
 *       Forge Config API Port {@code ≥ fcap_version.<node>}.</li>
 *   <li>NeoForge and Forge from the <b>lower bounds of {@code neoforge_range} / {@code forge_range}</b>,
 *       because the range is what the loader enforces, not the dev pin. One interval reads
 *       {@code ≥ lo}; several read {@code <mc>: ≥ lo} per supported version, joined by {@code  · }.</li>
 * </ul>
 * Also: the Quilt line names {@code quilt_loader_version}, and the Mod Menu line names each node's
 * {@code modmenu_version} as {@code `v` on <label>}.
 */
class InstallationMinimumsMatchPinsTest {

    private static final Path INSTALLATION = NodePaths.repo("wiki", "Installation.md");
    private static final Path GRADLE_PROPERTIES = NodePaths.repo("gradle.properties");
    private static final Path SETTINGS = NodePaths.repo("settings.gradle");

    private static final String GE = "≥ ";
    private static final String EN_DASH = " – ";
    private static final String DOT_SEP = " · ";

    private static final String HEADER =
            "| Minecraft | Fabric Loader | Fabric API | Forge Config API Port | NeoForge | Forge |";
    private static final String[] COLUMNS =
            {"Fabric Loader", "Fabric API", "Forge Config API Port", "NeoForge", "Forge"};

    /** {@code versions '26.1.2', '26.2', '26.3'}: the first branch's node list. */
    private static final Pattern VERSIONS = Pattern.compile("versions\\s+((?:'[^']+'\\s*,?\\s*)+)");
    private static final Pattern QUOTED = Pattern.compile("'([^']+)'");
    /** One interval's lower bound in a Maven range: {@code [62.0.9,63)} gives {@code 62.0.9}. */
    private static final Pattern LOWER_BOUND = Pattern.compile("\\[([^,\\]]+),");

    // --- 1. The real docs against the real pins -------------------------------------------------

    @Test
    void theMinimumsTableStatesEveryNodesPins() {
        final List<String> found = mismatches(read(INSTALLATION), pins(), nodes());
        assertTrue(found.isEmpty(), () -> INSTALLATION + " disagrees with gradle.properties:\n  "
                + String.join("\n  ", found) + "\nA player reads this table to pick a loader build. "
                + "Update the doc in the commit that moves the pin.");
    }

    // --- 2. The detector must be able to fail ---------------------------------------------------

    @Test
    void aChangedCellIsReported() {
        final List<String> nodes = nodes();
        final String node = nodes.get(nodes.size() - 1);
        final String doc = read(INSTALLATION);
        final String row = rowFor(doc, label(pins(), node));
        assertFalse(row == null, () -> "no row for node " + node + "; the real check would say so too");

        final String mutated = doc.replace(row, row.replaceFirst("\\|[^|]*\\|\\s*$", "| ≥ 0.0.1 |"));
        assertFalse(mutated.equals(doc), "the mutation changed nothing; this test proves nothing");
        // Against the unmutated doc's own findings, so this proves the detector whether or not the
        // real doc is right today (the real check above says that).
        final List<String> found = new ArrayList<>(mismatches(mutated, pins(), nodes));
        found.removeAll(mismatches(doc, pins(), nodes));
        assertEquals(1, found.size(), () -> "one wrong Forge cell must be exactly one new finding: " + found);
        assertTrue(found.get(0).startsWith("node " + node + ", Forge:"),
                () -> "the finding names the wrong node or column: " + found);
    }

    @Test
    void aMissingRowIsReported() {
        final List<String> nodes = nodes();
        final String doc = read(INSTALLATION);
        final String row = rowFor(doc, label(pins(), nodes.get(0)));
        assertFalse(row == null, "no row for the first node; the real check would say so too");

        final List<String> found = new ArrayList<>(mismatches(doc.replace(row + "\n", ""), pins(), nodes));
        found.removeAll(mismatches(doc, pins(), nodes));
        assertFalse(found.isEmpty(), "a dropped row went unreported: a node's minimums can vanish");
    }

    @Test
    void aWrongQuiltOrModMenuVersionIsReported() {
        final Properties pins = pins();
        final String doc = read(INSTALLATION);
        final String quilt = "Quilt Loader " + pins.getProperty("quilt_loader_version");
        assertTrue(doc.contains(quilt), "the Quilt line moved; re-point this self-test");
        assertTrue(newFindings(doc.replace(quilt, "Quilt Loader 0.0.1"), doc) > 0,
                "a wrong Quilt Loader version went unreported");

        final String node = nodes().get(0);
        final String menu = "`" + pins.getProperty("modmenu_version." + node) + "` on " + label(pins, node);
        assertTrue(doc.contains(menu), "the Mod Menu line moved; re-point this self-test");
        assertTrue(newFindings(doc.replace(menu, "`0.0.1` on " + label(pins, node)), doc) > 0,
                "a wrong Mod Menu version went unreported");
    }

    /** Findings in {@code mutated} that {@code baseline} does not already have. */
    private static int newFindings(String mutated, String baseline) {
        final List<String> found = new ArrayList<>(mismatches(mutated, pins(), nodes()));
        found.removeAll(mismatches(baseline, pins(), nodes()));
        return found.size();
    }

    @Test
    void aDocWithNoTableIsRefusedNotPassed() {
        final List<String> found = mismatches("# Installation\n\nNothing here.\n", pins(), nodes());
        assertFalse(found.isEmpty(), "an empty doc passed: the guard checks nothing when the table is gone");
    }

    // --- The check ------------------------------------------------------------------------------

    /** Every disagreement between the doc and the pins; empty means the doc is right. */
    static List<String> mismatches(String doc, Properties pins, List<String> nodes) {
        final List<String> out = new ArrayList<>();
        final String text = doc.replace("\r", "");
        if (!text.contains(HEADER)) {
            out.add("no minimums table (header `" + HEADER + "` not found)");
            return out;
        }
        final Map<String, String> rows = tableRows(text);
        if (rows.size() != nodes.size()) {
            out.add("the table has " + rows.size() + " rows " + rows.keySet() + ", the build has "
                    + nodes.size() + " nodes " + nodes);
        }
        for (String node : nodes) {
            final String label = label(pins, node);
            final String row = rows.get(label);
            if (row == null) {
                out.add("node " + node + ": no row labelled `" + label + "`");
                continue;
            }
            final List<String> versions = supported(pins, node);
            final String[] want = {
                GE + need(pins, "loader_floor." + node),
                "`" + need(pins, "fabric_version." + node) + "`",
                GE + need(pins, "fcap_version." + node),
                fromRange(need(pins, "neoforge_range." + node), versions),
                fromRange(need(pins, "forge_range." + node), versions),
            };
            final List<String> cells = cells(row);
            for (int i = 0; i < COLUMNS.length; i++) {
                final String have = i + 1 < cells.size() ? cells.get(i + 1) : "<missing>";
                if (!want[i].equals(have)) {
                    out.add("node " + node + ", " + COLUMNS[i] + ": doc `" + have + "`, pins say `" + want[i] + "`");
                }
            }
            final String menu = "`" + need(pins, "modmenu_version." + node) + "` on " + label;
            if (!modMenuLine(text).contains(menu)) {
                out.add("node " + node + ", Mod Menu line: missing `" + menu + "`");
            }
        }
        final String quilt = "tested on Quilt Loader " + need(pins, "quilt_loader_version");
        if (!text.contains(quilt)) {
            out.add("the Quilt line does not say `" + quilt + "`");
        }
        return out;
    }

    /** {@code [62.0.9,63),[63.0.2,64)} for {@code 26.1, 26.1.1} → {@code 26.1: ≥ 62.0.9 · 26.1.1: ≥ 63.0.2}. */
    private static String fromRange(String range, List<String> versions) {
        final List<String> lows = new ArrayList<>();
        final Matcher m = LOWER_BOUND.matcher(range);
        while (m.find()) {
            lows.add(m.group(1));
        }
        if (lows.size() == 1) {
            return GE + lows.get(0);
        }
        if (lows.size() != versions.size()) {
            return "<range " + range + " has " + lows.size() + " intervals for " + versions.size() + " versions>";
        }
        final List<String> parts = new ArrayList<>();
        for (int i = 0; i < lows.size(); i++) {
            parts.add(versions.get(i) + ": " + GE + lows.get(i));
        }
        return String.join(DOT_SEP, parts);
    }

    /** The table under {@link #HEADER}, keyed by its de-bolded Minecraft label. */
    private static Map<String, String> tableRows(String text) {
        final Map<String, String> rows = new LinkedHashMap<>();
        final String[] lines = text.substring(text.indexOf(HEADER)).split("\n");
        for (int i = 1; i < lines.length && lines[i].startsWith("|"); i++) {
            final List<String> cells = cells(lines[i]);
            if (!cells.isEmpty() && !cells.get(0).startsWith("---")) {
                rows.put(cells.get(0).replace("**", ""), lines[i]);
            }
        }
        return rows;
    }

    private static List<String> cells(String row) {
        final List<String> out = new ArrayList<>();
        final String[] parts = row.trim().split("\\|", -1);
        for (int i = 1; i < parts.length - 1; i++) {
            out.add(parts[i].trim());
        }
        return out;
    }

    private static String modMenuLine(String text) {
        for (String line : text.split("\n")) {
            if (line.contains("**Mod Menu**")) {
                return line;
            }
        }
        return "";
    }

    private static String rowFor(String doc, String label) {
        return tableRows(doc.replace("\r", "")).get(label);
    }

    /** {@code 26.3}, or {@code 26.1 – 26.1.2} for a node shipping several versions. */
    private static String label(Properties pins, String node) {
        final List<String> v = supported(pins, node);
        return v.size() == 1 ? v.get(0) : v.get(0) + EN_DASH + v.get(v.size() - 1);
    }

    private static List<String> supported(Properties pins, String node) {
        final List<String> out = new ArrayList<>();
        for (String v : need(pins, "supported_minecraft_versions." + node).split(",")) {
            if (!v.isBlank()) {
                out.add(v.trim());
            }
        }
        return out;
    }

    private static String need(Properties pins, String key) {
        final String v = pins.getProperty(key);
        if (v == null || v.isBlank()) {
            throw new AssertionError(GRADLE_PROPERTIES + " has no `" + key + "`; this guard cannot know "
                    + "what the doc should say");
        }
        return v.trim();
    }

    // --- Plumbing ---------------------------------------------------------------------------------

    private static List<String> nodes() {
        final Matcher m = VERSIONS.matcher(read(SETTINGS));
        assertTrue(m.find(), () -> SETTINGS + " declares no `versions '…'`: this guard cannot list the nodes");
        final List<String> nodes = new ArrayList<>();
        final Matcher q = QUOTED.matcher(m.group(1));
        while (q.find()) {
            nodes.add(q.group(1));
        }
        assertFalse(nodes.isEmpty(), "zero nodes parsed; every check above would pass on nothing");
        return nodes;
    }

    private static Properties pins() {
        final Properties p = new Properties();
        try {
            p.load(new StringReader(read(GRADLE_PROPERTIES)));
        } catch (IOException e) {
            throw new UncheckedIOException("could not parse " + GRADLE_PROPERTIES, e);
        }
        return p;
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("could not read " + file.toAbsolutePath()
                    + " -- this guard reads the shipped docs and pins, so their absence is a finding", e);
        }
    }
}
