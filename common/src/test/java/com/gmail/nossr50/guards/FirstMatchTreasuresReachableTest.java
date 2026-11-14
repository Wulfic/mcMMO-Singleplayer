package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.util.NodePaths;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Every row of a first-match treasure table can drop (TODO.md §87.E9, owner ruling 37).
 *
 * <p>Hylian Luck and Husbandry's Hidden Bounty walk their group's treasures in file order and stop at the first whose
 * level requirement is met and whose {@code Drop_Chance} rolls ({@code HerbalismManager#rollHylianLuck},
 * {@code HusbandryListener}). So a row with {@code Drop_Chance: 100} hides every later row of the same group that it
 * also qualifies for: whenever the later row is eligible, the earlier one is too, and always wins. All ten Hylian rows
 * shipped at 100, so only melon seeds, a carrot and an emerald could ever drop; seven rows were dead. Read from the
 * shipped file, in both level modes, so a retune or a reorder that buries a row fails here.
 */
class FirstMatchTreasuresReachableTest {

    private static final Path TREASURES = NodePaths.mainResources().resolve("treasures.yml");

    /** The first-match sections of treasures.yml. Excavation is not one: it rolls every row independently. */
    private static final List<String> FIRST_MATCH_SECTIONS = List.of("Hylian_Luck", "Husbandry");

    private static final List<String> MODES = List.of("Standard_Mode", "Retro_Mode");

    private record Row(String name, double chance, int level) {
    }

    @Test
    void noRowIsShadowedByAnEarlierCertainRow() throws IOException {
        final YamlConfiguration yml = YamlConfiguration.loadConfiguration(TREASURES);
        final List<String> dead = new ArrayList<>();
        int rowsChecked = 0;
        for (String section : FIRST_MATCH_SECTIONS) {
            final YamlConfiguration rows = yml.getConfigurationSection(section);
            assertTrue(rows != null, TREASURES + " has no " + section + " section");
            for (String mode : MODES) {
                final Map<String, List<Row>> groups = new LinkedHashMap<>();
                for (String name : rows.getKeys(false)) {
                    final Row row = new Row(name, rows.getDouble(name + ".Drop_Chance"),
                            rows.getInt(name + ".Level_Requirement." + mode, -1));
                    assertTrue(row.level() >= 0, section + "." + name + " has no Level_Requirement." + mode);
                    for (String group : rows.getStringList(name + ".Drops_From")) {
                        groups.computeIfAbsent(group, g -> new ArrayList<>()).add(row);
                    }
                    rowsChecked++;
                }
                for (Map.Entry<String, List<Row>> group : groups.entrySet()) {
                    final List<Row> list = group.getValue();
                    for (int later = 1; later < list.size(); later++) {
                        for (int earlier = 0; earlier < later; earlier++) {
                            final Row e = list.get(earlier);
                            final Row l = list.get(later);
                            if (e.chance() >= 100.0 && e.level() <= l.level()) {
                                dead.add(section + " " + group.getKey() + " (" + mode + "): " + l.name()
                                        + " can never drop, " + e.name() + " above it is certain");
                                break;
                            }
                        }
                    }
                }
            }
        }
        // Floor against a vacuous pass: 10 Hylian + 5 Hidden Bounty rows, each read in two modes.
        assertTrue(rowsChecked >= 30, "only " + rowsChecked + " row reads; the sections did not load");
        assertTrue(dead.isEmpty(), dead.size() + " unreachable treasure rows:\n" + String.join("\n", dead));
    }
}
