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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * {@code wiki/Movement-Skills.md}'s sub-skill table states where each perk unlocks, and three of its rows had rotted
 * (TODO.md §87.E3, E3-M8: Athlete said 50, Smash 150, Snow Walker 100, against skillranks.yml's 150, 1000 and 450),
 * because 17.4 re-spread the ranks and nothing read the table. This holds every numbered cell to the RetroMode
 * {@code Rank_1} the shipped skillranks.yml gives (RetroMode ships on), and holds the ROSTER too: a sub-skill of
 * Parkour, Swimming or Flying with a rank ladder and no row fails, so the table cannot drift by losing a line either.
 */
class MovementSkillsWikiUnlocksTest {

    private static final Path PAGE = NodePaths.repo("wiki", "Movement-Skills.md");
    private static final List<String> SKILLS = List.of("Parkour", "Swimming", "Flying");
    private static final String EVERY_MEDIUM = "each of the three";

    /** One row: the sub-skill's skillranks.yml key, the skills it is gated on, and its Unlocks cell. */
    private record Row(String key, List<String> skills, String unlocks) {
    }

    private static List<Row> rows() throws IOException {
        final List<Row> rows = new ArrayList<>();
        boolean inTable = false;
        for (String line : Files.readAllLines(PAGE)) {
            if (line.startsWith("| Sub-skill | Gated on | Unlocks |")) {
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
            final String name = cells[1].replaceAll("\\*\\*([^*]+)\\*\\*.*", "$1").trim();
            final String gated = cells[2].replace("*", "").trim();
            rows.add(new Row(name.replace(" ", ""), EVERY_MEDIUM.equals(gated) ? SKILLS : List.of(gated),
                    cells[3].replace("*", "").trim()));
        }
        return rows;
    }

    private static YamlConfiguration ranks() throws IOException {
        return YamlConfiguration.loadConfiguration(NodePaths.mainResources().resolve("skillranks.yml"));
    }

    @Test
    void everyNumberedUnlockIsTheShippedRetroModeRankOne() throws IOException {
        final YamlConfiguration ranks = ranks();
        final List<Row> rows = rows();
        assertFalse(rows.isEmpty(), "no sub-skill table found in " + PAGE);
        int checked = 0;
        for (Row row : rows) {
            if (!row.unlocks().matches("\\d+")) {
                continue;
            }
            for (String skill : row.skills()) {
                final String path = skill + "." + row.key() + ".RetroMode.Rank_1";
                assertTrue(ranks.contains(path), PAGE + " lists " + row.key() + " under " + skill + ", and "
                        + "skillranks.yml has no " + path);
                assertEquals(ranks.getInt(path), Integer.parseInt(row.unlocks()), PAGE + " says " + row.key()
                        + " unlocks at " + skill + " " + row.unlocks() + "; skillranks.yml " + path + " ships "
                        + ranks.getInt(path));
                checked++;
            }
        }
        assertTrue(checked >= 10, "only " + checked + " unlock cells were checked: the table's shape changed");
    }

    @Test
    void everyMovementSubSkillWithARankLadderHasARow() throws IOException {
        final YamlConfiguration ranks = ranks();
        final Set<String> listed = new LinkedHashSet<>();
        for (Row row : rows()) {
            row.skills().forEach(skill -> listed.add(skill + "." + row.key()));
        }
        final List<String> missing = new ArrayList<>();
        for (String skill : SKILLS) {
            final YamlConfiguration section = ranks.getConfigurationSection(skill);
            assertTrue(section != null, "skillranks.yml has no " + skill + " section");
            for (String key : section.getKeys(false)) {
                if (!listed.contains(skill + "." + key)) {
                    missing.add(skill + "." + key);
                }
            }
        }
        assertTrue(missing.isEmpty(), PAGE + "'s sub-skill table has no row for " + missing);
    }
}
