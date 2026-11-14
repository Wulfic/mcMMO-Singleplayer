package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.util.NodePaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Three behaviours the port keeps different from upstream, said where a player reads (TODO.md §87.E9, E9-M6 / M9):
 * owner ruling 32 (a catch inside 1 s of the last keeps the fish and orb, only XP and treasure are refused), owner
 * ruling 33 (a bonus drop re-rolls the whole loot table; {@code BlockDrops}' javadoc used to call Fortune "the only
 * observable difference"), and the hopper switches refusing by slot rather than by item.
 */
class FishingDropsHopperDocsTest {

    private static final Path DIFFERENCES = NodePaths.repo("wiki", "Differences-from-mcMMO.md");
    private static final Path SKILLS = NodePaths.repo("wiki", "Skills.md");
    private static final Path CONFIGURATION = NodePaths.repo("wiki", "Configuration.md");
    private static final Path BLOCK_DROPS = NodePaths.mainJava().resolve("com/gmail/nossr50/platform/BlockDrops.java");
    private static final Path CONFIG_YML = NodePaths.mainResources().resolve("config.yml");

    @Test
    void theDifferencesPageListsAllThree() throws IOException {
        final String page = Files.readString(DIFFERENCES);
        for (String row : new String[] {"**A bonus drop repeats the whole drop**",
                "**A catch inside a second of the last keeps the fish**",
                "**Hoppers can be kept out of a brewing stand by slot**"}) {
            assertTrue(page.contains(row), DIFFERENCES + " must list " + row);
        }
    }

    @Test
    void theFastCatchRuleIsStatedOnBothPages() throws IOException {
        assertTrue(Files.readString(SKILLS).contains("within 1 second of the last"),
                SKILLS + "'s Fishing note must state the 1-second catch rule (ruling 32)");
        assertTrue(Files.readString(CONFIGURATION).contains("within 1 second of the last"),
                CONFIGURATION + "'s ExploitFix.Fishing row must state the 1-second catch rule (ruling 32)");
    }

    @Test
    void blockDropsNoLongerClaimsFortuneIsTheOnlyDifference() throws IOException {
        final String source = Files.readString(BLOCK_DROPS);
        assertFalse(source.contains("only observable difference"), BLOCK_DROPS + " still calls Fortune the only "
                + "difference from legacy; a bonus round re-rolls the whole loot table (ruling 33)");
        assertTrue(source.contains("ruling 33"), BLOCK_DROPS + " must name ruling 33");
    }

    @Test
    void configYmlNoLongerCallsTheHopperSwitchesUnhonoured() throws IOException {
        assertFalse(Files.readString(CONFIG_YML).contains("not honoured by this port yet"),
                CONFIG_YML + " still says the Prevent_Hopper_Transfer switches do nothing");
    }
}
