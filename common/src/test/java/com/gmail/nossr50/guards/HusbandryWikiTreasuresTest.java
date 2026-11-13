package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.util.NodePaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * {@code wiki/Husbandry.md}'s Hidden Bounty table is what a player reads to learn what a harvest can turn up, and it
 * had lost a row (TODO.md §87.E4b, E4b-M2): treasures.yml ships Leather from milking and the table never listed it,
 * because nothing read the table. This holds the table to treasures.yml's {@code Husbandry} section both ways: every
 * row's item, amount, drop chance, RetroMode level (RetroMode ships on) and verbs match the shipped entry, and every
 * shipped entry has a row.
 */
class HusbandryWikiTreasuresTest {

    private static final Path PAGE = NodePaths.repo("wiki", "Husbandry.md");
    private static final String HEADER = "| Treasure | Drop chance | Unlocks at | From |";
    /** "Name Tag", or "String ×2": the item's words, then an optional amount. */
    private static final Pattern ITEM = Pattern.compile("^(.+?)(?:\\s+×(\\d+))?$");
    private static final Pattern CHANCE = Pattern.compile("^(\\d+(?:\\.\\d+)?)\\s*%$");

    /** One row: the treasures.yml key its words name, its amount, chance, level, and verbs. */
    private record Row(String key, int amount, double chance, int level, List<String> verbs) {
    }

    private static Map<String, Row> rows() throws IOException {
        final Map<String, Row> rows = new LinkedHashMap<>();
        boolean inTable = false;
        for (String line : Files.readAllLines(PAGE)) {
            if (line.startsWith(HEADER)) {
                inTable = true;
                continue;
            }
            if (!inTable || line.startsWith("|---")) {
                continue;
            }
            if (!line.startsWith("|")) {
                break;
            }
            final String[] cells = line.split("\\|");
            final Matcher item = ITEM.matcher(cells[1].trim());
            final Matcher chance = CHANCE.matcher(cells[2].trim());
            assertTrue(item.matches() && chance.matches(), PAGE + ": a Hidden Bounty row does not parse: " + line);
            final String key = item.group(1).trim().toUpperCase().replace(' ', '_');
            final List<String> verbs = new ArrayList<>();
            for (String verb : cells[4].split(",")) {
                verbs.add(verb.trim());
            }
            assertFalse(rows.containsKey(key), PAGE + " lists " + key + " twice");
            rows.put(key, new Row(key, item.group(2) == null ? 1 : Integer.parseInt(item.group(2)),
                    Double.parseDouble(chance.group(1)), Integer.parseInt(cells[3].trim()), verbs));
        }
        return rows;
    }

    private static YamlConfiguration treasures() throws IOException {
        return YamlConfiguration.loadConfiguration(NodePaths.mainResources().resolve("treasures.yml"));
    }

    @Test
    void everyRowIsTheShippedTreasure() throws IOException {
        final YamlConfiguration treasures = treasures();
        final Map<String, Row> rows = rows();
        assertFalse(rows.isEmpty(), "no Hidden Bounty table (" + HEADER + ") found in " + PAGE);
        for (Row row : rows.values()) {
            final String at = "Husbandry." + row.key();
            assertTrue(treasures.contains(at), PAGE + " lists " + row.key() + ", and treasures.yml has no " + at);
            assertEquals(treasures.getInt(at + ".Amount"), row.amount(), PAGE + ": " + row.key() + "'s amount");
            assertEquals(treasures.getDouble(at + ".Drop_Chance"), row.chance(), 1e-9, PAGE + ": " + row.key()
                    + "'s drop chance");
            assertEquals(treasures.getInt(at + ".Level_Requirement.Retro_Mode"), row.level(), PAGE + ": "
                    + row.key() + "'s unlock level (RetroMode)");
            assertEquals(treasures.getStringList(at + ".Drops_From"), row.verbs(), PAGE + ": " + row.key()
                    + "'s verbs");
        }
    }

    @Test
    void everyShippedTreasureHasARow() throws IOException {
        final YamlConfiguration treasures = treasures();
        final Map<String, Row> rows = rows();
        final List<String> missing = new ArrayList<>();
        int shipped = 0;
        for (String key : treasures.getKeys(true)) {
            if (key.startsWith("Husbandry.") && key.chars().filter(c -> c == '.').count() == 1) {
                shipped++;
                if (!rows.containsKey(key.substring("Husbandry.".length()))) {
                    missing.add(key);
                }
            }
        }
        assertTrue(shipped >= 5, "treasures.yml ships only " + shipped + " Husbandry treasures: the section moved");
        assertTrue(missing.isEmpty(), PAGE + "'s Hidden Bounty table has no row for " + missing);
    }
}
