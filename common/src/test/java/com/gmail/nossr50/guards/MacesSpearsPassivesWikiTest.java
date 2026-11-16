package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.skills.spears.SpearsManager;
import com.gmail.nossr50.util.NodePaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * What players read about the E7b sub-skills, held to the code (TODO.md §87.E7b): Maces' Crush and Cripple, Spears'
 * Spear Mastery and Momentum, Parkour's Smash, Stealth's Assassin, Unarmored's Thorny Skin.
 *
 * <p>The Maces and Spears tables stated no number and no unlock level ("Bonus damage."); the Smash, Assassin and Thorny
 * Skin rows said "far greater damage" and "a small sting"; Movement-Skills.md said Smash deals "up to +2", a flat +2; and
 * Hunter.md's worked example multiplied by a ×3 backstab the shipped Assassin cannot reach (it tops out at ×2). Every
 * number here is read from the shipped advanced.yml / skillranks.yml, or from the code where the code hard-wires it, so
 * a retune moves the docs with it or fails here.
 */
class MacesSpearsPassivesWikiTest {

    private static final Path SKILLS = NodePaths.repo("wiki", "Skills.md");
    private static final Path MOVEMENT = NodePaths.repo("wiki", "Movement-Skills.md");
    private static final Path HUNTER = NodePaths.repo("wiki", "Hunter.md");
    private static final Path ADVANCED = NodePaths.mainResources().resolve("advanced.yml");
    private static final Path RANKS = NodePaths.mainResources().resolve("skillranks.yml");

    private static final Map<String, Map<String, String>> RANK_KEYS = new LinkedHashMap<>();

    static {
        final Map<String, String> maces = new LinkedHashMap<>();
        maces.put("Crush", "Crush");
        maces.put("Cripple", "Cripple");
        maces.put("Maces Limit Break", "MacesLimitBreak");
        maces.put("Shockwave", "Shockwave");
        RANK_KEYS.put("Maces", maces);
        final Map<String, String> spears = new LinkedHashMap<>();
        spears.put("Spear Mastery", "SpearMastery");
        spears.put("Momentum", "Momentum");
        spears.put("Skewer", "Skewer");
        spears.put("Spears Limit Break", "SpearsLimitBreak");
        RANK_KEYS.put("Spears", spears);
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

    private static YamlConfiguration advanced() throws IOException {
        return YamlConfiguration.loadConfiguration(ADVANCED);
    }

    private static YamlConfiguration ranks() throws IOException {
        return YamlConfiguration.loadConfiguration(RANKS);
    }

    private static int unlock(YamlConfiguration ranks, String key, int rank) {
        final int level = ranks.getInt(key + ".RetroMode.Rank_" + rank, -1);
        assertTrue(level > 0, RANKS + " has no " + key + ".RetroMode.Rank_" + rank);
        return level;
    }

    private static String roman(int level) {
        return List.of("I", "II", "III", "IV", "V").get(level - 1);
    }

    @Test
    void macesAndSpearsRowsStateTheirOwnUnlockLevel() throws IOException {
        final YamlConfiguration ranks = ranks();
        for (Map.Entry<String, Map<String, String>> skill : RANK_KEYS.entrySet()) {
            final Map<String, String[]> rows = rows(skill.getKey());
            assertEquals(skill.getValue().keySet(), rows.keySet(), SKILLS + "'s " + skill.getKey() + " table must "
                    + "have exactly these sub-skills");
            for (Map.Entry<String, String> entry : skill.getValue().entrySet()) {
                final int level = unlock(ranks, skill.getKey() + "." + entry.getValue(), 1);
                assertEquals(Integer.toString(level), rows.get(entry.getKey())[2].trim(), SKILLS + "'s "
                        + entry.getKey() + " row must unlock at " + level + " (skillranks.yml)");
            }
        }
    }

    /** Crush is {@code 0.5 + rank} in {@code MacesManager#getCrushDamage} (no config key). */
    @Test
    void crushStatesEachRanksBonus() throws IOException {
        final YamlConfiguration ranks = ranks();
        final String row = effect("Maces", "Crush");
        assertTrue(row.contains("**+" + number(0.5D + 1) + "** damage on every mace hit"), "Crush rank 1: " + row);
        for (int rank = 2; rank <= 4; rank++) {
            final String want = "**+" + number(0.5D + rank) + "** at " + (rank == 2 ? "Maces " : "")
                    + unlock(ranks, "Maces.Crush", rank);
            assertTrue(row.contains(want), "Crush must state " + want + ": " + row);
        }
        assertTrue(row.contains("not fully charged"), "Crush scales with the swing's charge: " + row);
    }

    /** Shockwave (TODO.md 88.E E.1): its reach, its smash reach and its share of the hit, read from advanced.yml. */
    @Test
    void shockwaveStatesItsRadiusAndItsShare() throws IOException {
        final YamlConfiguration advanced = advanced();
        final String section = "Skills.Maces.Shockwave.";
        final double radius = advanced.getDouble(section + "Radius");
        final double smash = radius * advanced.getDouble(section + "Smash_Radius_Multiplier");
        final String share = "**" + number(advanced.getDouble(section + "Damage_Fraction") * 100.0D) + " %** of your hit";
        final String row = effect("Maces", "Shockwave");
        assertTrue(row.contains("within **" + number(radius) + "** blocks"), "Shockwave's radius " + radius + ": " + row);
        assertTrue(row.contains("(**" + number(smash) + "** on a falling smash attack)"), "Shockwave's smash radius "
                + smash + ": " + row);
        assertTrue(row.contains(share), "Shockwave must state " + share + ": " + row);
        assertTrue(row.contains("Never you, your pets, passive animals or villagers"), "who Shockwave spares: " + row);
    }

    /** Skewer (TODO.md 88.E E.5): its gesture, its line, its cap and who it spares, read from advanced.yml. */
    @Test
    void skewerStatesItsLineItsCapAndWhoItSpares() throws IOException {
        final YamlConfiguration advanced = advanced();
        final String section = "Skills.Spears.Skewer.";
        final String range = "runs on **" + number(advanced.getDouble(section + "Range")) + "** blocks past the farthest mob";
        final String cap = "up to **" + number(advanced.getInt(section + "Max_Targets")) + "** more hostile mobs";
        final String row = effect("Spears", "Skewer");
        assertTrue(row.contains(range), "Skewer must state " + range + ": " + row);
        assertTrue(row.contains(cap), "Skewer must state " + cap + ": " + row);
        assertTrue(row.contains("**sneaking while you right-click it**"), "Skewer's gesture: " + row);
        assertTrue(row.contains("a jab or a charge"), "Skewer fires from both spear hits (owner, session 113): " + row);
        assertTrue(row.contains("Never you, your pets, passive animals or villagers"), "who Skewer spares: " + row);
    }

    @Test
    void crippleStatesItsChancesAndItsSlowness() throws IOException {
        final YamlConfiguration advanced = advanced();
        final YamlConfiguration ranks = ranks();
        final String row = effect("Maces", "Cripple");
        final String section = "Skills.Maces.Cripple.";
        for (int rank = 1; rank <= 4; rank++) {
            final String chance = "**" + number(advanced.getDouble(section + "Chance_To_Apply_On_Hit.Rank_" + rank))
                    + " %** at rank " + rank;
            final String want = rank == 1 ? chance
                    : chance + " (" + (rank == 2 ? "Maces " : "") + unlock(ranks, "Maces.Cripple", rank) + ")";
            assertTrue(row.contains(want), "Cripple must state " + want + ": " + row);
        }
        final String slowness = "**Slowness " + roman(advanced.getInt(section + "Slowness_Level") + 1) + "** for **"
                + number(advanced.getInt(section + "Duration_Ticks") / 20.0D) + "** seconds";
        assertTrue(row.contains(slowness), "Cripple must state " + slowness + ": " + row);
        assertTrue(row.contains("leaves the creature alive") && row.contains("already slowed"), "Cripple fires only on "
                + "a hit the creature survives, and never on a slowed one: " + row);
    }

    @Test
    void spearMasteryStatesItsPerRankBonusAndLadder() throws IOException {
        final YamlConfiguration ranks = ranks();
        final double perRank = advanced().getDouble("Skills.Spears.SpearMastery.Rank_Damage_Multiplier");
        final String row = effect("Spears", "Spear Mastery");
        final StringBuilder ladder = new StringBuilder();
        for (int rank = 1; rank <= 8; rank++) {
            ladder.append(rank == 1 ? "" : rank == 8 ? " and " : ", ").append(unlock(ranks, "Spears.SpearMastery", rank));
        }
        assertTrue(row.contains("**+" + number(perRank) + "** damage per rank"), "Spear Mastery per rank: " + row);
        assertTrue(row.contains("8 ranks, at Spears " + ladder), "Spear Mastery's ladder " + ladder + ": " + row);
        assertTrue(row.contains("**+" + number(8 * perRank) + "** from Spears " + unlock(ranks, "Spears.SpearMastery",
                8)), "Spear Mastery's top bonus: " + row);
    }

    @Test
    void momentumStatesItsChancesAndItsSpeed() throws IOException {
        final YamlConfiguration advanced = advanced();
        final YamlConfiguration ranks = ranks();
        final String row = effect("Spears", "Momentum");
        final String section = "Skills.Spears.Momentum.Chance_To_Apply_On_Hit.Rank_";
        assertTrue(row.contains("**Speed " + roman(SpearsManager.getMomentumStrength() + 1) + "** for **"
                + number(SpearsManager.getMomentumTickDuration(1) / 20.0D) + "** seconds per rank"), "Momentum's "
                + "effect and length (SpearsManager): " + row);
        assertTrue(row.contains("**" + number(advanced.getDouble(section + "1")) + " %** at rank 1 up to **"
                + number(advanced.getDouble(section + "10")) + " %** at rank 10 (Spears " + unlock(ranks,
                "Spears.Momentum", 10) + "), which lasts **" + number(SpearsManager.getMomentumTickDuration(10) / 20.0D)
                + "** seconds"), "Momentum's chances and top length: " + row);
    }

    @Test
    void smashStatesItsChanceDamageAndKnockbackInBothPages() throws IOException {
        final YamlConfiguration advanced = advanced();
        final String section = "Skills.Parkour.Smash.";
        final int at = unlock(ranks(), "Parkour.Smash", 1);
        final int maxLevel = advanced.getInt(section + "MaxBonusLevel.RetroMode");
        final String chance = "**" + number(advanced.getDouble(section + "ChanceMax") * Math.min(at, maxLevel)
                / maxLevel) + " %** chance";
        final String damage = "**+" + number(advanced.getDouble(section + "BonusDamage")) + "**";
        final String knockback = number(advanced.getDouble(section + "KnockbackStrength"));
        final String row = effect("Parkour", "Smash");
        assertTrue(row.contains(chance) && row.contains(damage + " damage") && row.contains("**" + knockback
                + "** extra knockback") && row.contains("Parkour " + at), "Smash must state " + chance + ", " + damage
                + ", " + knockback + " and its unlock " + at + ": " + row);
        final String movement = Files.readString(MOVEMENT);
        assertTrue(movement.contains("A " + chance + " that a sprinting melee hit deals **+"
                + number(advanced.getDouble(section + "BonusDamage")) + " damage** and **" + knockback
                + " extra knockback**"), MOVEMENT + "'s Smash row must state the same figures");
        assertFalse(movement.contains("up to **+2 damage**"), MOVEMENT + ": Smash's damage is flat, not \"up to\"");
    }

    @Test
    void assassinStatesItsWindowAndItsMultipliers() throws IOException {
        final YamlConfiguration advanced = advanced();
        final String section = "Skills.Stealth.Assassin.";
        final int at = unlock(ranks(), "Stealth.Assassin", 1);
        final int maxLevel = advanced.getInt(section + "MaxBonusLevel.RetroMode");
        final double bonus = advanced.getDouble(section + "MaxDamageBonus");
        final String row = effect("Stealth", "Assassin");
        final String want = "for **" + number(advanced.getInt(section + "NoDamageWindowTicks") / 20.0D)
                + "** seconds, deals **×" + number(1 + bonus * Math.min(at, maxLevel) / maxLevel) + "** its damage at "
                + "Stealth " + at + ", rising to **×" + number(1 + bonus) + "** at Stealth " + maxLevel;
        assertTrue(row.contains(want), "Assassin must state " + want + ": " + row);
        final String hunter = Files.readString(HUNTER);
        assertTrue(hunter.contains("A ×" + number(1 + bonus) + " backstab"), HUNTER + "'s worked example must use the "
                + "top backstab the shipped Assassin deals, ×" + number(1 + bonus));
    }

    @Test
    void thornySkinStatesItsSting() throws IOException {
        final YamlConfiguration advanced = advanced();
        final String section = "Skills.Unarmored.ThornySkin.";
        final int at = unlock(ranks(), "Unarmored.ThornySkin", 1);
        final int maxLevel = advanced.getInt(section + "MaxBonusLevel.RetroMode");
        final double max = advanced.getDouble(section + "MaxReflectDamage");
        final String row = effect("Unarmored", "Thorny Skin");
        final String want = "**" + number(max * Math.min(at, maxLevel) / maxLevel) + "** damage back at Unarmored " + at
                + ", rising to **" + number(max) + "** at Unarmored " + maxLevel;
        assertTrue(row.contains(want), "Thorny Skin must state " + want + ": " + row);
        assertTrue(row.contains("Arrows, fire and falls reflect nothing"), "Thorny Skin is melee only: " + row);
    }
}
