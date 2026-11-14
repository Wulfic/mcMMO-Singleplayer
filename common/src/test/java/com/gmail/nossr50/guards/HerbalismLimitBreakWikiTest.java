package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.util.NodePaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * What players read about Herbalism's sub-skills and the eight Limit Breaks, held to the code (TODO.md §87.E9). The
 * Herbalism table had a rank count and no unlock, no chance for Green Thumb, Hylian Luck or Shroom Thumb, and said
 * nothing of Green Thumb's block half; owner ruling 36 locks Green Thumb's replant until its unlock, and owner ruling 37
 * grades Hylian Luck's treasures, whose shares a player can only work out from the file walk. The Limit Break rows
 * never said the bonus is added last or scaled by a melee swing's charge. Every number is read from the shipped
 * advanced.yml / skillranks.yml / treasures.yml, so a retune moves the docs with it or fails here.
 */
class HerbalismLimitBreakWikiTest {

    private static final Path SKILLS = NodePaths.repo("wiki", "Skills.md");
    private static final Path DIFFERENCES = NodePaths.repo("wiki", "Differences-from-mcMMO.md");
    private static final Path ADVANCED = NodePaths.mainResources().resolve("advanced.yml");
    private static final Path RANKS = NodePaths.mainResources().resolve("skillranks.yml");
    private static final Path TREASURES = NodePaths.mainResources().resolve("treasures.yml");

    /** Herbalism's rows, in order, keyed to their skillranks.yml entry (null: no ladder, the row says "—"). */
    private static final Map<String, String> HERBALISM = new LinkedHashMap<>();

    /** The eight Limit Break rows, keyed to the Skills.md section holding each. */
    private static final Map<String, String> LIMIT_BREAKS = new LinkedHashMap<>();

    static {
        HERBALISM.put("Green Terra", "GreenTerra");
        HERBALISM.put("Green Thumb", "GreenThumb");
        HERBALISM.put("Double Drops", "DoubleDrops");
        HERBALISM.put("Verdant Bounty", "VerdantBounty");
        HERBALISM.put("Farmer's Diet", "FarmersDiet");
        HERBALISM.put("Hylian Luck", null);
        HERBALISM.put("Shroom Thumb", null);
        for (String skill : List.of("Swords", "Axes", "Unarmed", "Archery", "Crossbows", "Tridents", "Maces",
                "Spears")) {
            LIMIT_BREAKS.put(skill, skill + "LimitBreak");
        }
    }

    private static String number(double value) {
        final double rounded = Math.round(value * 1000.0D) / 1000.0D;
        return rounded == Math.rint(rounded) ? Long.toString((long) rounded) : Double.toString(rounded);
    }

    /** The cells of Skills.md's {@code ## <skill>} table, keyed by sub-skill. */
    private static Map<String, String[]> rows(String skill) throws IOException {
        final Map<String, String[]> rows = new LinkedHashMap<>();
        boolean inSkill = false;
        String header = null;
        for (String line : Files.readAllLines(SKILLS)) {
            if (line.startsWith("## ")) {
                inSkill = line.equals("## " + skill);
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

    private static String effect(String skill, String subSkill) throws IOException {
        final String[] cells = rows(skill).get(subSkill);
        assertTrue(cells != null, SKILLS + "'s " + skill + " table has no " + subSkill + " row");
        return cells[3];
    }

    private static int unlock(YamlConfiguration ranks, String key, int rank) {
        final int level = ranks.getInt(key + ".RetroMode.Rank_" + rank, -1);
        assertTrue(level > 0, RANKS + " has no " + key + ".RetroMode.Rank_" + rank);
        return level;
    }

    /** {@code ChanceMax / MaxBonusLevel} as the row states it: "**x %** per Herbalism level up to **y %** at z". */
    private static String chanceLadder(String key) throws IOException {
        final YamlConfiguration advanced = YamlConfiguration.loadConfiguration(ADVANCED);
        final double max = advanced.getDouble("Skills.Herbalism." + key + ".ChanceMax", -1);
        final int level = advanced.getInt("Skills.Herbalism." + key + ".MaxBonusLevel.RetroMode", -1);
        assertTrue(max > 0 && level > 0, ADVANCED + " has no Herbalism." + key + " ChanceMax / MaxBonusLevel");
        return "**" + number(max / level) + " %** per Herbalism level up to **" + number(max) + " %** at " + level;
    }

    @Test
    void theHerbalismTableStatesEachRowsUnlockLevel() throws IOException {
        final YamlConfiguration ranks = YamlConfiguration.loadConfiguration(RANKS);
        final Map<String, String[]> rows = rows("Herbalism");
        assertEquals(HERBALISM.keySet(), rows.keySet(), SKILLS + "'s Herbalism table must have exactly these rows");
        for (Map.Entry<String, String> entry : HERBALISM.entrySet()) {
            final String want = entry.getValue() == null ? "—"
                    : Integer.toString(unlock(ranks, "Herbalism." + entry.getValue(), 1));
            assertEquals(want, rows.get(entry.getKey())[2].trim(), SKILLS + "'s " + entry.getKey()
                    + " row must unlock at " + want + " (skillranks.yml)");
        }
    }

    @Test
    void greenThumbStatesItsChanceRanksBothHalvesAndTheLock() throws IOException {
        final YamlConfiguration ranks = YamlConfiguration.loadConfiguration(RANKS);
        final String row = effect("Herbalism", "Green Thumb");
        assertTrue(row.contains(chanceLadder("GreenThumb")), "Green Thumb must state " + chanceLadder("GreenThumb")
                + ": " + row);
        final List<String> levels = new ArrayList<>();
        for (int rank = 1; rank <= 4; rank++) {
            levels.add(Integer.toString(unlock(ranks, "Herbalism.GreenThumb", rank)));
        }
        assertTrue(row.contains(String.join(" / ", levels)), "Green Thumb must list its ranks " + levels + ": " + row);
        assertTrue(row.contains("**Replant:**") && row.contains("**Block:**"), "Green Thumb has two halves, the crop"
                + " replant and the wheat-seed block conversion: " + row);
        assertTrue(row.contains("Nothing below Herbalism " + levels.get(0) + ", Green Terra included"),
                "Green Thumb must say it is locked below its unlock, Green Terra included (ruling 36): " + row);
    }

    @Test
    void hylianLuckAndShroomThumbStateTheirChances() throws IOException {
        assertTrue(effect("Herbalism", "Hylian Luck").contains(chanceLadder("HylianLuck")),
                "Hylian Luck must state " + chanceLadder("HylianLuck"));
        assertTrue(effect("Herbalism", "Shroom Thumb").contains(chanceLadder("ShroomThumb")),
                "Shroom Thumb must state " + chanceLadder("ShroomThumb"));
        assertTrue(effect("Herbalism", "Shroom Thumb").contains("spent even when it fails"),
                "Shroom Thumb must say the mushrooms are spent on a lost roll");
    }

    @Test
    void theHylianTreasureTableStatesEachRowsShareOfAWonRoll() throws IOException {
        // Each row's share is what the first-match walk gives it: its own chance times the chance every row above it
        // in its group missed (owner ruling 37).
        final YamlConfiguration yml = YamlConfiguration.loadConfiguration(TREASURES);
        final YamlConfiguration rows = yml.getConfigurationSection("Hylian_Luck");
        assertTrue(rows != null, TREASURES + " has no Hylian_Luck section");
        final Map<String, Double> missedSoFar = new LinkedHashMap<>();
        final String page = Files.readString(SKILLS);
        int checked = 0;
        for (String name : rows.getKeys(false)) {
            final double chance = rows.getDouble(name + ".Drop_Chance") / 100.0D;
            for (String group : rows.getStringList(name + ".Drops_From")) {
                final double missed = missedSoFar.getOrDefault(group, 1.0D);
                final String want = name.toLowerCase(Locale.ROOT).replace('_', ' ') + " "
                        + number(100.0D * missed * Math.min(chance, 1.0D)) + " %";
                assertTrue(page.contains(want), SKILLS + " must give Hylian Luck's " + group + " row \"" + want + "\"");
                missedSoFar.put(group, missed * (1.0D - Math.min(chance, 1.0D)));
                checked++;
            }
        }
        assertEquals(10, checked, "treasures.yml ships ten Hylian Luck rows");
    }

    @Test
    void everyLimitBreakRowSaysWhereTheBonusLandsAndHowCharged() throws IOException {
        final YamlConfiguration ranks = YamlConfiguration.loadConfiguration(RANKS);
        for (Map.Entry<String, String> entry : LIMIT_BREAKS.entrySet()) {
            final String key = entry.getKey() + "." + entry.getValue();
            final String row = effect(entry.getKey(), entry.getKey() + " Limit Break");
            final String ladder = "rank 1 at level " + unlock(ranks, key, 1) + ", rising to +10 at level "
                    + unlock(ranks, key, 10);
            assertTrue(row.contains(ladder), entry.getKey() + " Limit Break must state " + ladder + ": " + row);
            assertTrue(row.contains("added after every other bonus"), entry.getKey() + " Limit Break must say it "
                    + "lands last: " + row);
            assertTrue(row.contains("not fully charged") && row.contains("thrown trident always gets all of it"),
                    entry.getKey() + " Limit Break must say a melee swing scales it and a projectile does not: " + row);
        }
    }

    @Test
    void theDifferencesPageListsRulings36And37() throws IOException {
        final String page = Files.readString(DIFFERENCES);
        assertTrue(page.contains("**Green Thumb waits for its unlock**"), DIFFERENCES + " must list ruling 36");
        assertTrue(page.contains("**Every Hylian Luck treasure can drop**"), DIFFERENCES + " must list ruling 37");
    }
}
