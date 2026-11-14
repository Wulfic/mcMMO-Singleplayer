package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.util.NodePaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * What players read about the Axes sub-skills, held to the code (TODO.md §87.E7a-2).
 *
 * <p>The wiki's table stated no number and no unlock level ("Double damage", "Bonus damage"), advanced.yml's Armor
 * Impact comment named two keys nothing reads, and {@code /mcstats axes} called durability "Bonus DMG". Owner ruling 29
 * made a turtle shell armour. Every number here is read from the shipped advanced.yml and skillranks.yml, so a retune
 * moves the docs with it or fails here.
 */
class AxesWikiTest {

    private static final Path SKILLS = NodePaths.repo("wiki", "Skills.md");
    private static final Path DIFFERENCES = NodePaths.repo("wiki", "Differences-from-mcMMO.md");
    private static final Path LOCALE = NodePaths.mainResources().resolve("com/gmail/nossr50/locale/locale_en_US.properties");
    private static final Path ADVANCED = NodePaths.mainResources().resolve("advanced.yml");
    private static final Path RANKS = NodePaths.mainResources().resolve("skillranks.yml");

    /** The table's rows → their skillranks.yml key. Every row, so a dropped or added one fails. */
    private static final Map<String, String> RANK_KEYS = new LinkedHashMap<>();

    static {
        RANK_KEYS.put("Skull Splitter", "SkullSplitter");
        RANK_KEYS.put("Critical Strikes", "CriticalStrikes");
        RANK_KEYS.put("Axe Mastery", "AxeMastery");
        RANK_KEYS.put("Armor Impact", "ArmorImpact");
        RANK_KEYS.put("Greater Impact", "GreaterImpact");
        RANK_KEYS.put("Axes Limit Break", "AxesLimitBreak");
    }

    private static String number(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
    }

    /** The cells of Skills.md's {@code ## Axes} table, keyed by sub-skill. */
    private static Map<String, String[]> rows() throws IOException {
        final Map<String, String[]> rows = new LinkedHashMap<>();
        boolean inSkill = false;
        String header = null;
        for (String line : Files.readAllLines(SKILLS)) {
            if (line.startsWith("## ")) {
                inSkill = line.equals("## Axes");
                continue;
            }
            if (!inSkill || !line.startsWith("|")) {
                header = null;
                continue;
            }
            if (header == null) {
                header = line;
                continue;
            }
            final String[] cells = line.split("\\|");
            if (header.startsWith("| Sub-skill |") && cells.length > 3 && !cells[1].trim().startsWith("---")) {
                rows.put(cells[1].replace("*", "").trim(), cells);
            }
        }
        return rows;
    }

    private static String effect(String subSkill) throws IOException {
        final String[] cells = rows().get(subSkill);
        assertTrue(cells != null, SKILLS + "'s Axes table has no " + subSkill + " row");
        return cells[3];
    }

    private static int rank(YamlConfiguration ranks, String key, int rank) {
        final String path = "Axes." + key + ".RetroMode.Rank_" + rank;
        final int level = ranks.getInt(path, -1);
        assertTrue(level > 0, RANKS + " has no " + path);
        return level;
    }

    @Test
    void everyRowStatesItsOwnUnlockLevel() throws IOException {
        final YamlConfiguration ranks = YamlConfiguration.loadConfiguration(RANKS);
        final Map<String, String[]> rows = rows();
        assertEquals(RANK_KEYS.keySet(), rows.keySet(), SKILLS + "'s Axes table must have exactly these sub-skills");
        for (Map.Entry<String, String> entry : RANK_KEYS.entrySet()) {
            final int unlock = rank(ranks, entry.getValue(), 1);
            assertEquals(Integer.toString(unlock), rows.get(entry.getKey())[2].trim(), SKILLS + "'s " + entry.getKey()
                    + " row must unlock at " + unlock + " (skillranks.yml)");
        }
    }

    @Test
    void criticalStrikesStatesItsChanceAndMultiplier() throws IOException {
        final YamlConfiguration advanced = YamlConfiguration.loadConfiguration(ADVANCED);
        final String section = "Skills.Axes.CriticalStrikes";
        final double max = advanced.getDouble(section + ".ChanceMax");
        final int maxLevel = advanced.getInt(section + ".MaxBonusLevel.RetroMode");
        final String row = effect("Critical Strikes");
        final String perLevel = "**" + number(max / maxLevel) + " %** per Axes level";
        final String top = "**" + number(max) + " %** at Axes " + maxLevel;
        assertTrue(row.contains(perLevel) && row.contains(top), "Critical Strikes must state " + perLevel + " up to "
                + top + ": " + row);
        final String times = "**" + number(advanced.getDouble(section + ".PVE_Modifier")) + "x** damage";
        assertTrue(row.contains(times), "Critical Strikes must state " + times + " (PVE_Modifier): " + row);
        assertTrue(row.contains("after armour"), "the crit doubles the hit after armour (E7a2-M1): " + row);
    }

    @Test
    void axeMasteryStatesEachRank() throws IOException {
        final YamlConfiguration advanced = YamlConfiguration.loadConfiguration(ADVANCED);
        final YamlConfiguration ranks = YamlConfiguration.loadConfiguration(RANKS);
        final double perRank = advanced.getDouble("Skills.Axes.AxeMastery.RankDamageMultiplier");
        final String row = effect("Axe Mastery");
        final String later = "Axes " + rank(ranks, "AxeMastery", 2) + ", " + rank(ranks, "AxeMastery", 3) + " and "
                + rank(ranks, "AxeMastery", 4);
        final String first = "**+" + number(perRank) + "** damage";
        final String last = "**+" + number(4 * perRank) + "** from Axes " + rank(ranks, "AxeMastery", 4);
        for (String claim : List.of(first, later, last)) {
            assertTrue(row.contains(claim), "Axe Mastery must state " + claim + ": " + row);
        }
    }

    @Test
    void armorImpactStatesItsChanceDurabilityAndTheTurtleShell() throws IOException {
        final YamlConfiguration advanced = YamlConfiguration.loadConfiguration(ADVANCED);
        final YamlConfiguration ranks = YamlConfiguration.loadConfiguration(RANKS);
        final String row = effect("Armor Impact");
        final double perRank = advanced.getDouble("Skills.Axes.ArmorImpact.DamagePerRank");
        final String chance = "**" + number(advanced.getDouble("Skills.Axes.ArmorImpact.Chance")) + " %** chance";
        final String durability = "**" + number(perRank) + "** durability per rank";
        // SkillUtils.handleArmorDurabilityChange: (int) (damage x (0.6 + 0.4 / (Unbreaking + 1))).
        final String top = "**" + (int) (perRank * 20) + "** at Axes " + rank(ranks, "ArmorImpact", 20);
        final String unbreaking = "Unbreaking III: " + number(Math.round((0.6 + 0.4 / 4) * 100)) + " %";
        final String second = "rank 2 at Axes " + rank(ranks, "ArmorImpact", 2);
        for (String claim : List.of(chance, durability, top, unbreaking, second, "never breaks",
                "A turtle shell counts as armour")) {
            assertTrue(row.contains(claim), "Armor Impact must state " + claim + ": " + row);
        }
    }

    @Test
    void greaterImpactStatesItsChanceBonusAndArmourRule() throws IOException {
        final YamlConfiguration advanced = YamlConfiguration.loadConfiguration(ADVANCED);
        final String row = effect("Greater Impact");
        final String chance = "**" + number(advanced.getDouble("Skills.Axes.GreaterImpact.Chance")) + " %** chance";
        final String bonus = "**+" + number(advanced.getDouble("Skills.Axes.GreaterImpact.BonusDamage")) + "** damage";
        for (String claim : List.of(chance, bonus, "wears **no** armour", "knockback")) {
            assertTrue(row.contains(claim), "Greater Impact must state " + claim + ": " + row);
        }
    }

    @Test
    void armorImpactsCommentNamesOnlyKeysThatExist() throws IOException {
        // Only Axes.ArmorImpact's block: IncreaseLevel is a real key under General.Ability.Length.
        final String yml = Files.readString(ADVANCED).replace("\r\n", "\n");
        final int start = yml.indexOf("        ArmorImpact:\n");
        final int end = yml.indexOf("        SkullSplitter:\n", start);
        assertTrue(start >= 0 && end > start, ADVANCED + " has no Axes ArmorImpact block before SkullSplitter");
        final String block = yml.substring(start, end);
        for (String ghost : List.of("IncreaseLevel", "MaxPercentageDurabilityDamage")) {
            assertFalse(block.contains(ghost), ADVANCED + "'s ArmorImpact block still documents " + ghost
                    + ", a key nothing reads");
        }
    }

    @Test
    void mcstatsCallsArmorImpactDurability() throws IOException {
        final String line = Files.readAllLines(LOCALE).stream().filter(l -> l.startsWith("Axes.Ability.Bonus.3="))
                .findFirst().orElse("");
        assertTrue(line.contains("durability") && !line.contains("DMG"), LOCALE + "'s Armor Impact line must say "
                + "durability, not damage: " + line);
    }

    @Test
    void theDifferencesPageListsTheTurtleShell() throws IOException {
        assertTrue(Files.readString(DIFFERENCES).contains("**A turtle shell is armour**"), DIFFERENCES + " must list "
                + "the turtle shell (ruling 29): upstream's id names no item");
    }
}
