package com.gmail.nossr50.config.experience;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.YamlConfiguration;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * <b>A 2.0 player's {@code experience.yml} upgraded by 2.1 gains the new row and nothing else</b> (TODO.md §103 M4).
 *
 * <p>The 2.1.0 release notes claim it: "On its first start, 2.1 adds the one new row ({@code Frostbite}) to your
 * {@code experience.yml}, and leaves every value you changed as it is." The mechanism is
 * {@code ConfigLoader#copyMissingDefaults} ({@code ConfigLoaderTest} covers it on a fixture); this holds it to the real
 * shipped file, so the notes cannot drift from what the loader does. The 2.0 file is the shipped one less the rows 2.1
 * added, with one value the player edited.
 */
class ExperienceUpgradeBackfillTest {

    /** The keys 2.1.0 added to experience.yml over 2.0.0 (git diff v2.0.0+26.1-26.3 of the resource). */
    private static final String NEW_ROW = "Frostbite: 2.0";
    private static final String FROSTBITE = "Experience_Values.Combat.Multiplier.Frostbite";
    private static final String EDITED = "Experience_Values.Combat.Multiplier.Zombie";

    @Test
    void aTwoPointZeroFileGainsFrostbiteAndKeepsThePlayersValues(@TempDir Path dataFolder) throws IOException {
        final String shipped = shipped();
        assertTrue(shipped.contains("            " + NEW_ROW + "\n"),
                "the shipped experience.yml has no Frostbite row; re-point this test at what 2.1 added");
        assertEquals(1, shipped.split("\n            Zombie: 2.0\n", -1).length - 1, "Zombie's row is not unique");
        final String twoPointZero = shipped.replace("            " + NEW_ROW + "\n", "")
                .replace("            Zombie: 2.0\n", "            Zombie: 7.5\n");
        assertFalse(twoPointZero.contains(NEW_ROW), "the 2.0-shaped file still has the row");
        Files.writeString(dataFolder.resolve("experience.yml"), twoPointZero, StandardCharsets.UTF_8);
        final Set<String> before = keys(YamlConfiguration.loadConfiguration(dataFolder.resolve("experience.yml")));

        final ExperienceConfig upgraded = new ExperienceConfig(dataFolder);

        assertEquals(2.0, upgraded.getCombatXP("Frostbite"), "the new row was not back-filled with its default");
        assertEquals(7.5, upgraded.getCombatXP("Zombie"), "the player's own value did not survive the upgrade");
        final YamlConfiguration onDisk = YamlConfiguration.loadConfiguration(dataFolder.resolve("experience.yml"));
        assertEquals(2.0, onDisk.getDouble(FROSTBITE), "the back-filled row was not written to the player's file");
        assertEquals(7.5, onDisk.getDouble(EDITED), "the player's value was rewritten on disk");
        final Set<String> added = keys(onDisk);
        added.removeAll(before);
        assertEquals(Set.of(FROSTBITE), added, "the upgrade added more than the one new row");
    }

    private static Set<String> keys(YamlConfiguration config) {
        final Set<String> leaves = new HashSet<>();
        for (String key : config.getKeys(true)) {
            if (!(config.get(key) instanceof java.util.Map<?, ?>)) {
                leaves.add(key);
            }
        }
        return leaves;
    }

    private static String shipped() throws IOException {
        try (InputStream in = Objects.requireNonNull(ExperienceUpgradeBackfillTest.class.getClassLoader()
                .getResourceAsStream("experience.yml"), "experience.yml is not on the test classpath")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }
}
