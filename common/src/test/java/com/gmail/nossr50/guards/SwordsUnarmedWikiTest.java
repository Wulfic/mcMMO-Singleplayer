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
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * What players read about the Swords and Unarmed sub-skills, held to the code (TODO.md §87.E7a-1).
 *
 * <p>The wiki's two tables stated no number and no unlock level ("Bonus damage on hit", "Deflect incoming arrows"),
 * and promised a Rupture explosion no code dealt. Owner ruling 27 made the explosion real; ruling 28 took the "vs
 * Players" Rupture numbers off {@code /mcstats}. Every number here is read from the shipped advanced.yml and
 * skillranks.yml, so a retune moves the docs with it or fails here.
 */
class SwordsUnarmedWikiTest {

    private static final Path SKILLS = NodePaths.repo("wiki", "Skills.md");
    private static final Path DIFFERENCES = NodePaths.repo("wiki", "Differences-from-mcMMO.md");
    private static final Path LOCALE = NodePaths.mainResources().resolve("com/gmail/nossr50/locale/locale_en_US.properties");
    private static final Path ADVANCED = NodePaths.mainResources().resolve("advanced.yml");
    private static final Path RANKS = NodePaths.mainResources().resolve("skillranks.yml");

    /** Each table's rows → their skillranks.yml key. Every row, so a dropped or added one fails. */
    private static final Map<String, Map<String, String>> RANK_KEYS = new LinkedHashMap<>();

    static {
        final Map<String, String> swords = new LinkedHashMap<>();
        swords.put("Serrated Strikes", "SerratedStrikes");
        swords.put("Rupture", "Rupture");
        swords.put("Counter Attack", "CounterAttack");
        swords.put("Stab", "Stab");
        swords.put("Swords Limit Break", "SwordsLimitBreak");
        RANK_KEYS.put("Swords", swords);
        final Map<String, String> unarmed = new LinkedHashMap<>();
        unarmed.put("Berserk", "Berserk");
        unarmed.put("Steel Arm Style", "SteelArmStyle");
        unarmed.put("Arrow Deflect", "ArrowDeflect");
        unarmed.put("Block Cracker", "BlockCracker");
        unarmed.put("Unarmed Limit Break", "UnarmedLimitBreak");
        RANK_KEYS.put("Unarmed", unarmed);
    }

    private static String number(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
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

    /** A dynamic chance's figure at {@code level}: ChanceMax scaled linearly to MaxBonusLevel (RetroMode). */
    private static String chanceAt(YamlConfiguration advanced, String section, int level) {
        final double max = advanced.getDouble(section + ".ChanceMax");
        final int maxLevel = advanced.getInt(section + ".MaxBonusLevel.RetroMode");
        return number(max * Math.min(level, maxLevel) / maxLevel) + " %";
    }

    @Test
    void everyRowStatesItsOwnUnlockLevel() throws IOException {
        final YamlConfiguration ranks = YamlConfiguration.loadConfiguration(RANKS);
        for (Map.Entry<String, Map<String, String>> skill : RANK_KEYS.entrySet()) {
            final Map<String, String[]> rows = rows(skill.getKey());
            assertEquals(skill.getValue().keySet(), rows.keySet(), SKILLS + "'s " + skill.getKey() + " table must "
                    + "have exactly these sub-skills");
            for (Map.Entry<String, String> entry : skill.getValue().entrySet()) {
                final String key = skill.getKey() + "." + entry.getValue() + ".RetroMode.Rank_1";
                final int unlock = ranks.getInt(key, -1);
                assertTrue(unlock > 0, RANKS + " has no " + key);
                assertEquals(Integer.toString(unlock), rows.get(entry.getKey())[2].trim(), SKILLS + "'s "
                        + entry.getKey() + " row must unlock at " + unlock + " (skillranks.yml)");
            }
        }
    }

    @Test
    void ruptureStatesItsChancesBleedAndExplosion() throws IOException {
        final YamlConfiguration advanced = YamlConfiguration.loadConfiguration(ADVANCED);
        final YamlConfiguration ranks = YamlConfiguration.loadConfiguration(RANKS);
        final String row = effect("Swords", "Rupture");
        final String mechanics = "Skills.Swords.Rupture.Rupture_Mechanics.";
        for (int rank = 1; rank <= 4; rank++) {
            final String chance = "**" + number(advanced.getDouble(mechanics + "Chance_To_Apply_On_Hit.Rank_" + rank))
                    + " %** at rank " + rank;
            assertTrue(row.contains(chance), "Rupture must state " + chance + ": " + row);
            if (rank > 1) {
                final String level = "(" + (rank == 2 ? "Swords " : "")
                        + ranks.getInt("Swords.Rupture.RetroMode.Rank_" + rank) + ")";
                assertTrue(row.contains(chance + " " + level), "Rupture's rank " + rank + " must say where it unlocks, "
                        + level + ": " + row);
            }
        }
        final List<String> ticks = new ArrayList<>();
        final List<String> blasts = new ArrayList<>();
        for (int rank = 1; rank <= 4; rank++) {
            ticks.add("**" + number(advanced.getDouble(mechanics + "Tick_Interval_Damage.Against_Mobs.Rank_" + rank))
                    + "**");
            blasts.add("**" + number(advanced.getDouble(mechanics + "Explosion_Damage.Against_Mobs.Rank_" + rank))
                    + "**");
        }
        assertTrue(row.contains(String.join(" / ", ticks) + " health"), "Rupture must state its tick damage "
                + ticks + ": " + row);
        assertTrue(row.contains("**" + advanced.getInt(mechanics + "Duration_In_Seconds.Against_Mobs") + "** seconds"),
                "Rupture must state its duration: " + row);
        assertTrue(row.contains("explodes once for " + String.join(" / ", blasts) + " damage"), "Rupture must state "
                + "its explosion (ruling 27), " + blasts + ": " + row);
        assertTrue(row.contains("never kills") && row.contains("can kill"), "the ticks never kill, the explosion "
                + "can: " + row);
        assertTrue(row.contains("restarts"), "a new hit restarts the bleed: " + row);
    }

    @Test
    void counterAttackAndArrowDeflectStateTheirChances() throws IOException {
        final YamlConfiguration advanced = YamlConfiguration.loadConfiguration(ADVANCED);
        final YamlConfiguration ranks = YamlConfiguration.loadConfiguration(RANKS);
        final int counterAt = ranks.getInt("Swords.CounterAttack.RetroMode.Rank_1");
        final String counter = effect("Swords", "Counter Attack");
        final String section = "Skills.Swords.CounterAttack";
        final String low = "**" + chanceAt(advanced, section, counterAt) + "** at Swords " + counterAt;
        final String high = "**" + number(advanced.getDouble(section + ".ChanceMax")) + " %** at Swords "
                + advanced.getInt(section + ".MaxBonusLevel.RetroMode");
        assertTrue(counter.contains(low) && counter.contains(high), "Counter Attack must state " + low + " up to "
                + high + ": " + counter);
        final String share = "**1/" + number(advanced.getDouble(section + ".DamageModifier")) + "**";
        assertTrue(counter.contains(share), "Counter Attack must state the " + share + " it reflects: " + counter);

        final int deflectAt = ranks.getInt("Unarmed.ArrowDeflect.RetroMode.Rank_1");
        final String deflect = effect("Unarmed", "Arrow Deflect");
        final String dSection = "Skills.Unarmed.ArrowDeflect";
        final String dLow = "**" + chanceAt(advanced, dSection, deflectAt) + "** at Unarmed " + deflectAt;
        final String dHigh = "**" + number(advanced.getDouble(dSection + ".ChanceMax")) + " %** at Unarmed "
                + advanced.getInt(dSection + ".MaxBonusLevel.RetroMode");
        assertTrue(deflect.contains(dLow) && deflect.contains(dHigh), "Arrow Deflect must state " + dLow + " up to "
                + dHigh + ": " + deflect);
        assertTrue(deflect.contains("Spectral arrows and tridents are not deflected"), "only a plain Arrow is "
                + "deflected (E7a-M6): " + deflect);
    }

    @Test
    void stabAndSteelArmStyleStateTheirBonuses() throws IOException {
        final YamlConfiguration advanced = YamlConfiguration.loadConfiguration(ADVANCED);
        final double base = advanced.getDouble("Skills.Swords.Stab.Base_Damage");
        final double perRank = advanced.getDouble("Skills.Swords.Stab.Per_Rank_Multiplier");
        final String stab = effect("Swords", "Stab");
        for (String bonus : List.of("**+" + number(base + perRank) + "**", "**+" + number(base + 2 * perRank) + "**")) {
            assertTrue(stab.contains(bonus), "Stab must state " + bonus + " (Base_Damage + rank x Per_Rank_Multiplier): "
                    + stab);
        }
        // SteelArmStyle's formula: 0.5 + rank / 2, plus 1 + rank - 18 from rank 18 (UnarmedManager); the override
        // table ships off and equal to it.
        assertFalse(advanced.getBoolean("Skills.Unarmed.SteelArmStyle.Damage_Override"), "the Steel Arm Style "
                + "override ships off; the row restates the formula");
        final String arm = effect("Unarmed", "Steel Arm Style");
        assertTrue(arm.contains("**+1** at Unarmed 1") && arm.contains("**+13.5** at Unarmed 1000"), "Steel Arm Style "
                + "must state +1 at rank 1 and +13.5 at rank 20: " + arm);
    }

    @Test
    void theLocaleAndMcstatsSayNothingOfPlayersForRupture() throws IOException {
        final List<String> offenders = new ArrayList<>();
        for (String line : Files.readAllLines(LOCALE)) {
            if (line.startsWith("Swords.SubSkill.Rupture.Stat") && line.toLowerCase(Locale.ROOT).contains("player")) {
                offenders.add(line);
            }
        }
        assertTrue(offenders.isEmpty(), LOCALE + " still prints Rupture numbers vs players (ruling 28): " + offenders);
    }

    @Test
    void theDifferencesPageListsTheExplosion() throws IOException {
        assertTrue(Files.readString(DIFFERENCES).contains("**Rupture explodes**"), DIFFERENCES + " must list Rupture's "
                + "explosion (ruling 27): upstream never explodes");
    }
}
