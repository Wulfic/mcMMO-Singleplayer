package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.skills.crossbows.TrickShot;
import com.gmail.nossr50.skills.tridents.TridentsManager;
import com.gmail.nossr50.util.NodePaths;
import com.gmail.nossr50.util.skills.SkillTools;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * What players read about Archery, Crossbows and Tridents, held to the code (TODO.md §87.E8): Skill Shot, Arrow
 * Retrieval, Powered Shot, Trick Shot, Impale. The tables said "Increases bow damage." with a rank count and no unlock,
 * and Trick Shot said it ricochets "off steep angles", as did its in-game description: the opposite of what bounces (a
 * steep hit sticks; a glancing one ricochets). Every number is read from the shipped advanced.yml / skillranks.yml or
 * the code's own statics, so a retune moves the docs with it or fails here. Also the skill count: Skills.md and Home.md
 * said 27 skills, 3 of them child skills, where {@link PrimarySkillType} has 26, 2 of them child skills.
 */
class RangedSubSkillsWikiTest {

    private static final Path SKILLS = NodePaths.repo("wiki", "Skills.md");
    private static final Path HOME = NodePaths.repo("wiki", "Home.md");
    private static final Path DIFFERENCES = NodePaths.repo("wiki", "Differences-from-mcMMO.md");
    private static final Path ADVANCED = NodePaths.mainResources().resolve("advanced.yml");
    private static final Path RANKS = NodePaths.mainResources().resolve("skillranks.yml");
    private static final Path LOCALE = NodePaths.mainResources()
            .resolve("com/gmail/nossr50/locale/locale_en_US.properties");

    /** Each table's rows, in order, keyed to their skillranks.yml entry (null: no ladder, the row says "—"). */
    private static final Map<String, Map<String, String>> RANK_KEYS = new LinkedHashMap<>();

    static {
        final Map<String, String> archery = new LinkedHashMap<>();
        archery.put("Skill Shot", "SkillShot");
        archery.put("Daze", null);
        archery.put("Arrow Retrieval", "ArrowRetrieval");
        archery.put("Archery Limit Break", "ArcheryLimitBreak");
        archery.put("Explosive Shot", "ExplosiveShot");
        RANK_KEYS.put("Archery", archery);
        final Map<String, String> crossbows = new LinkedHashMap<>();
        crossbows.put("Powered Shot", "PoweredShot");
        crossbows.put("Trick Shot", "TrickShot");
        crossbows.put("Crossbows Limit Break", "CrossbowsLimitBreak");
        crossbows.put("Super Shotgun", "SuperShotgun");
        RANK_KEYS.put("Crossbows", crossbows);
        final Map<String, String> tridents = new LinkedHashMap<>();
        tridents.put("Impale", "Impale");
        tridents.put("Tempest", "Tempest");
        tridents.put("Tridents Limit Break", "TridentsLimitBreak");
        RANK_KEYS.put("Tridents", tridents);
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

    @Test
    void theRangedTablesStateEachRowsUnlockLevel() throws IOException {
        final YamlConfiguration ranks = ranks();
        for (Map.Entry<String, Map<String, String>> skill : RANK_KEYS.entrySet()) {
            final Map<String, String[]> rows = rows(skill.getKey());
            assertEquals(skill.getValue().keySet(), rows.keySet(), SKILLS + "'s " + skill.getKey() + " table must "
                    + "have exactly these sub-skills");
            for (Map.Entry<String, String> entry : skill.getValue().entrySet()) {
                final String want = entry.getValue() == null ? "—"
                        : Integer.toString(unlock(ranks, skill.getKey() + "." + entry.getValue(), 1));
                assertEquals(want, rows.get(entry.getKey())[2].trim(), SKILLS + "'s " + entry.getKey()
                        + " row must unlock at " + want + " (skillranks.yml)");
            }
        }
    }

    /**
     * Explosive Shot (TODO.md 88.E E.2): its power and reach (vanilla's explosion reaches 2 x its power), its ready
     * gesture, and who it spares (owner, session 110: hostile mobs only), read from advanced.yml.
     */
    @Test
    void explosiveShotStatesItsPowerReachAndWhoItSpares() throws IOException {
        final YamlConfiguration advanced = advanced();
        final double power = advanced.getDouble("Skills.Archery.ExplosiveShot.Power");
        final String row = effect("Archery", "Explosive Shot");
        assertTrue(row.contains("power **" + number(power) + "**"), "Explosive Shot's power " + power + ": " + row);
        assertTrue(row.contains("about **" + number(2.0D * power) + "** blocks"), "Explosive Shot's reach "
                + 2.0D * power + ": " + row);
        assertTrue(row.contains("**sneaking while you draw it**"), "Explosive Shot's ready gesture: " + row);
        assertTrue(row.contains("Never you, your pets, other players, passive animals or villagers"), "who Explosive "
                + "Shot spares: " + row);
        assertTrue(!advanced.getBoolean("Skills.Archery.ExplosiveShot.Breaks_Blocks", true)
                && row.contains("no blocks broken"), "Breaks_Blocks ships false and the row must say so: " + row);
    }

    /**
     * Super Shotgun (TODO.md 88.E E.3): how many extra bolts, how far apart, the fan with and without Multishot, its
     * ready gesture, and that the extras cost nothing and cannot be picked up (owner, session 111: a loaded rocket is
     * copied too), read from advanced.yml.
     */
    @Test
    void superShotgunStatesItsBoltsSpreadAndCost() throws IOException {
        final YamlConfiguration advanced = advanced();
        final int bolts = advanced.getInt("Skills.Crossbows.SuperShotgun.Extra_Bolts");
        final double step = advanced.getDouble("Skills.Crossbows.SuperShotgun.Spread_Degrees");
        final String row = effect("Crossbows", "Super Shotgun");
        assertTrue(row.contains("**" + bolts + "** extra bolts"), "Super Shotgun's extra bolts " + bolts + ": " + row);
        assertTrue(row.contains("**" + number(step) + "\u00b0** apart"), "Super Shotgun's spread " + step + ": " + row);
        assertTrue(row.contains("\u00b1" + number(step) + "\u00b0 and \u00b1" + number(2.0D * step) + "\u00b0"),
                "Super Shotgun's fan without Multishot: " + row);
        assertTrue(row.contains("\u00b1" + number(2.0D * step) + "\u00b0 and \u00b1" + number(3.0D * step)
                + "\u00b0"), "Super Shotgun's fan with Multishot: " + row);
        assertTrue(row.contains("**sneaking while you right-click it**"), "Super Shotgun's ready gesture: " + row);
        assertTrue(row.contains("no ammo and no durability") && row.contains("cannot be picked up"), "what Super "
                + "Shotgun's extras cost: " + row);
        assertTrue(row.contains("firework rocket"), "a loaded rocket is copied (owner, session 111): " + row);
    }

    /**
     * Tempest (TODO.md 88.E E.4): its bonus (owner, session 112: a flat 5), its ready gesture, the Loyalty it returns
     * with, and that the bolt is only for show, read from advanced.yml and the code's own Loyalty constant.
     */
    @Test
    void tempestStatesItsBonusGestureAndReturn() throws IOException {
        final double bonus = advanced().getDouble("Skills.Tridents.Tempest.Bonus_Damage");
        final String row = effect("Tridents", "Tempest");
        assertTrue(row.contains("**+" + number(bonus) + "** damage"), "Tempest's bonus " + bonus + ": " + row);
        assertTrue(row.contains("**sneaking while you right-click it**"), "Tempest's ready gesture: " + row);
        assertTrue(row.contains("Loyalty " + "I".repeat(TridentsManager.TEMPEST_LOYALTY)), "Tempest's return, Loyalty "
                + TridentsManager.TEMPEST_LOYALTY + ": " + row);
        assertTrue(row.contains("only for show") && row.contains("no fire"), "the bolt harms nothing: " + row);
    }

    /** Skill Shot and Powered Shot: {@code rank x RankDamageMultiplier} percent, capped at {@code + MaxDamage}. */
    private static void assertPercentLadder(String skill, String subSkill, String key, String unit) throws IOException {
        final YamlConfiguration advanced = advanced();
        final YamlConfiguration ranks = ranks();
        final double perRank = advanced.getDouble("Skills." + skill + "." + key + ".RankDamageMultiplier", 10.0D);
        // Powered Shot's cap is Archery's key, as upstream's getter reads it (AdvancedConfig#getPoweredShotDamageMax).
        final double cap = advanced.getDouble("Skills.Archery.SkillShot.MaxDamage");
        final String row = effect(skill, subSkill);
        final String want = "**+" + number(perRank) + " %** " + unit + " damage per rank, 20 ranks: rank 2 at "
                + skill + " " + unlock(ranks, skill + "." + key, 2) + ", then every "
                + (unlock(ranks, skill + "." + key, 3) - unlock(ranks, skill + "." + key, 2)) + " levels to rank 20 at "
                + unlock(ranks, skill + "." + key, 20) + " (**+" + number(20 * perRank) + " %**)";
        assertTrue(row.contains(want), subSkill + " must state " + want + ": " + row);
        assertTrue(row.contains("never adds more than **+" + number(cap) + "** damage"), subSkill + "'s cap +" + cap
                + ": " + row);
    }

    @Test
    void skillShotStatesItsLadderAndItsCap() throws IOException {
        assertPercentLadder("Archery", "Skill Shot", "SkillShot", "bow");
    }

    @Test
    void poweredShotStatesItsLadderAndArcherysCap() throws IOException {
        assertPercentLadder("Crossbows", "Powered Shot", "PoweredShot", "crossbow");
        assertTrue(effect("Crossbows", "Powered Shot").contains("Skill Shot's cap"), "Powered Shot reads Archery's "
                + "SkillShot.MaxDamage, and the row must say so");
    }

    @Test
    void arrowRetrievalStatesItsChance() throws IOException {
        final YamlConfiguration advanced = advanced();
        final String section = "Skills.Archery.ArrowRetrieval.";
        final double max = advanced.getDouble(section + "ChanceMax");
        final int maxLevel = advanced.getInt(section + "MaxBonusLevel.RetroMode");
        final String row = effect("Archery", "Arrow Retrieval");
        final String want = "**" + number(max / maxLevel) + " %** per Archery level, up to **" + number(max)
                + " %** at Archery " + maxLevel;
        assertTrue(row.contains(want), "Arrow Retrieval must state " + want + ": " + row);
        assertTrue(row.contains("drops when that creature dies"), "where the arrow comes back: " + row);
    }

    @Test
    void trickShotSaysWhatBouncesAndHowOften() throws IOException {
        final YamlConfiguration ranks = ranks();
        final String row = effect("Crossbows", "Trick Shot");
        assertFalse(row.contains("off steep angles"), "a steep hit sticks; only a glancing one ricochets: " + row);
        assertTrue(row.contains("**glancing**") && row.contains("at least **"
                + number(Math.toDegrees(TrickShot.MIN_FIRST_ANGLE)) + "°** off head-on"), "the first-bounce angle "
                + "(TrickShot.MIN_FIRST_ANGLE): " + row);
        final String bounces = "**1** bounce at rank 1, **2** at Crossbows " + unlock(ranks, "Crossbows.TrickShot", 2)
                + ", **3** at " + unlock(ranks, "Crossbows.TrickShot", 3);
        assertTrue(row.contains(bounces), "Trick Shot must state " + bounces + ": " + row);
        assertTrue(row.contains("**" + number(TrickShot.RELAUNCH_SPEED) + "** block a tick"), "the relaunch speed "
                + "(TrickShot.RELAUNCH_SPEED, ruling 35): " + row);
        assertTrue(row.contains("Spectral arrows") && row.contains("bow"), "what never ricochets: " + row);
        final String locale = Files.readString(LOCALE);
        assertTrue(locale.contains("Crossbows.SubSkill.TrickShot.Description=Ricochet bolts that strike a block at a "
                + "glancing angle"), LOCALE + ": /mcstats' Trick Shot description must say a GLANCING hit ricochets");
    }

    /** Impale: rank 1 is +1, rank r > 1 is {@code 1 + 0.5r} ({@code TridentsManager#impaleDamageBonus}). */
    @Test
    void impaleStatesItsBonusLadder() throws IOException {
        final YamlConfiguration ranks = ranks();
        final String row = effect("Tridents", "Impale");
        final String want = "**+1** trident damage at rank 1, then **+(1 + 0.5 × rank)**: **+" + number(1 + 0.5D * 2)
                + "** at rank 2 (Tridents " + unlock(ranks, "Tridents.Impale", 2) + "), **+" + number(1 + 0.5D * 3)
                + "** at rank 3 (" + unlock(ranks, "Tridents.Impale", 3) + ") … **+" + number(1 + 0.5D * 10)
                + "** at rank 10 (" + unlock(ranks, "Tridents.Impale", 10) + ")";
        assertTrue(row.contains(want), "Impale must state " + want + ": " + row);
        assertTrue(row.contains("thrown trident") && row.contains("not fully charged"), "Impale is flat thrown and "
                + "scaled by the charge in melee: " + row);
    }

    @Test
    void trickShotsUnlockIsADifferenceFromUpstream() throws IOException {
        final String differences = Files.readString(DIFFERENCES);
        assertTrue(differences.contains("| **Trick Shot waits for its unlock** |"), DIFFERENCES + " must record "
                + "ruling 34: upstream gave a locked player one ricochet");
    }

    @Test
    void theSkillCountIsTheEnumsCount() throws IOException {
        final long children = Arrays.stream(PrimarySkillType.values()).filter(SkillTools::isChildSkill).count();
        final int all = PrimarySkillType.values().length;
        final String skills = Files.readString(SKILLS);
        assertTrue(skills.contains("**" + all + " skills** — **" + (all - children) + " primary** skills")
                && skills.contains("**" + children + " child skills**"), SKILLS + " must count " + all + " skills, "
                + children + " of them child skills (PrimarySkillType)");
        assertTrue(Files.readString(HOME).contains("All " + all + " skills"), HOME + " must count " + all + " skills");
    }
}
