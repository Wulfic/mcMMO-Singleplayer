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
 * What players read about Taming's sub-skills, held to the code (TODO.md §87.E6a, E6-M7).
 *
 * <p>The wiki's Taming table said Gore is "a critical strike that applies Rupture" (it never applied Rupture), that
 * Beast Lore inspects "wolves and ocelots" (an ocelot cannot be tamed), that Thick Fur gives fire resistance (it puts
 * out burning; fire and lava still hurt) and that Holy Hound heals "instead of harmed" (a full-health wolf still takes
 * the hit), and it stated no number and no unlock level. Owner rulings 24 (Holy Hound unlocks at its own rank) and 25
 * (Gore rolls) change two of the rows. Every number here is read from the shipped advanced.yml and skillranks.yml, so a
 * retune moves the docs with it or fails here.
 */
class TamingWikiTest {

    private static final Path SKILLS = NodePaths.repo("wiki", "Skills.md");
    private static final Path DIFFERENCES = NodePaths.repo("wiki", "Differences-from-mcMMO.md");
    private static final Path LOCALE = NodePaths.mainResources().resolve("com/gmail/nossr50/locale/locale_en_US.properties");
    private static final Path ADVANCED = NodePaths.mainResources().resolve("advanced.yml");
    private static final Path RANKS = NodePaths.mainResources().resolve("skillranks.yml");
    private static final Path CONFIG = NodePaths.mainResources().resolve("config.yml");

    /** Each row's first cell → its skillranks.yml key under {@code Taming}. All ten, so a dropped row fails. */
    private static final Map<String, String> RANK_KEYS = new LinkedHashMap<>();

    static {
        RANK_KEYS.put("Call of the Wild", "CallOfTheWild");
        RANK_KEYS.put("Beast Lore", "BeastLore");
        RANK_KEYS.put("Environmentally Aware", "EnvironmentallyAware");
        RANK_KEYS.put("Gore", "Gore");
        RANK_KEYS.put("Fast Food Service", "FastFoodService");
        RANK_KEYS.put("Pummel", "Pummel");
        RANK_KEYS.put("Thick Fur", "ThickFur");
        RANK_KEYS.put("Holy Hound", "HolyHound");
        RANK_KEYS.put("Shock Proof", "ShockProof");
        RANK_KEYS.put("Sharpened Claws", "SharpenedClaws");
    }

    private static YamlConfiguration advanced() throws IOException {
        return YamlConfiguration.loadConfiguration(ADVANCED);
    }

    private static String number(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
    }

    /** The cells of Skills.md's Taming table (between {@code ## Taming} and the next {@code ## }), keyed by sub-skill. */
    private static Map<String, String[]> tamingRows() throws IOException {
        final Map<String, String[]> rows = new LinkedHashMap<>();
        boolean inTaming = false;
        String header = null;
        for (String line : Files.readAllLines(SKILLS)) {
            if (line.startsWith("## ")) {
                inTaming = line.equals("## Taming");
                continue;
            }
            if (!inTaming || !line.startsWith("|")) {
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
        final String[] cells = tamingRows().get(subSkill);
        assertTrue(cells != null, SKILLS + "'s Taming table has no " + subSkill + " row");
        return cells[3];
    }

    @Test
    void everyRowStatesItsOwnUnlockLevel() throws IOException {
        final YamlConfiguration ranks = YamlConfiguration.loadConfiguration(RANKS);
        final Map<String, String[]> rows = tamingRows();
        assertEquals(RANK_KEYS.keySet(), rows.keySet(), SKILLS + "'s Taming table must have exactly Taming's ten "
                + "sub-skills");
        for (Map.Entry<String, String> entry : RANK_KEYS.entrySet()) {
            final int unlock = ranks.getInt("Taming." + entry.getValue() + ".RetroMode.Rank_1", -1);
            assertTrue(unlock > 0, RANKS + " has no Taming." + entry.getValue() + " RetroMode rank 1");
            assertEquals(Integer.toString(unlock), rows.get(entry.getKey())[2].trim(), SKILLS + "'s " + entry.getKey()
                    + " row must unlock at " + unlock + " (skillranks.yml; Holy Hound at its own rank, ruling 24)");
        }
    }

    @Test
    void goreIsAChanceToMultiplyTheBiteAndNeverRupture() throws IOException {
        final YamlConfiguration advanced = advanced();
        final String row = effect("Gore");
        final String max = number(advanced.getDouble("Skills.Taming.Gore.ChanceMax")) + " %";
        final String level = Integer.toString(advanced.getInt("Skills.Taming.Gore.MaxBonusLevel.RetroMode"));
        final String modifier = number(advanced.getDouble("Skills.Taming.Gore.Modifier")) + "×";
        assertTrue(row.toLowerCase(Locale.ROOT).contains("chance") && row.contains(max) && row.contains(level),
                SKILLS + "'s Gore row must say it is a chance, up to " + max + " at Taming " + level + " (ruling 25): "
                        + row);
        assertTrue(row.contains(modifier), SKILLS + "'s Gore row must state the " + modifier + " bite: " + row);
        assertFalse(row.toLowerCase(Locale.ROOT).contains("rupture"), SKILLS + "'s Gore row says it applies Rupture; "
                + "it never did: " + row);
    }

    @Test
    void theBiteBonusesStateTheirNumbers() throws IOException {
        final YamlConfiguration advanced = advanced();
        final String claws = "+" + number(advanced.getDouble("Skills.Taming.SharpenedClaws.Bonus"));
        assertTrue(effect("Sharpened Claws").contains(claws), "Sharpened Claws must state " + claws);
        final String food = number(advanced.getDouble("Skills.Taming.FastFoodService.Chance")) + " %";
        assertTrue(effect("Fast Food Service").contains(food), "Fast Food Service must state its " + food + " chance");
        final String pummel = number(advanced.getDouble("Skills.Taming.Pummel.Chance")) + " %";
        assertTrue(effect("Pummel").contains(pummel), "Pummel must state its " + pummel + " chance");
    }

    @Test
    void theDefencesStateTheirDivisorsAndWhatTheyDoNot() throws IOException {
        final YamlConfiguration advanced = advanced();
        final String fur = effect("Thick Fur");
        final String furShare = "1/" + number(advanced.getDouble("Skills.Taming.ThickFur.Modifier"));
        assertTrue(fur.contains(furShare), "Thick Fur must state the " + furShare + " it lets through: " + fur);
        assertFalse(fur.toLowerCase(Locale.ROOT).contains("fire resistance"), "Thick Fur puts out burning; fire and "
                + "lava still hurt, so it is not fire resistance: " + fur);
        final String shock = "1/" + number(advanced.getDouble("Skills.Taming.ShockProof.Modifier"));
        assertTrue(effect("Shock Proof").contains(shock), "Shock Proof must state the " + shock + " it lets through");
        final String hound = effect("Holy Hound");
        assertFalse(hound.toLowerCase(Locale.ROOT).contains("instead of"), "Holy Hound heals the hit back, then it "
                + "lands; it is never 'instead of harmed': " + hound);
        assertTrue(hound.contains("full health"), "Holy Hound must say a full-health wolf still takes the hit: "
                + hound);
    }

    @Test
    void beastLoreReadsATameableAnimalTamedOrWildNotAnOcelot() throws IOException {
        final String lore = effect("Beast Lore").toLowerCase(Locale.ROOT);
        assertFalse(lore.contains("ocelot"), "an ocelot cannot be tamed; Beast Lore reads any tameable animal: " + lore);
        assertTrue(lore.contains("tamed or wild"), "Beast Lore reads a wild tameable animal too, with no owner line "
                + "(§87.E6b, E6b-M4): " + lore);
    }

    /**
     * §87.E6b: the Call of the Wild row states each summon's cost and cap and the lifespan from the shipped config.yml,
     * that a summon pays no Taming XP (ruling 26) and that it leaves with the world (E6b-M3).
     */
    @Test
    void callOfTheWildStatesItsCostsCapsLifespanAndNoXp() throws IOException {
        final YamlConfiguration config = YamlConfiguration.loadConfiguration(CONFIG);
        final String row = effect("Call of the Wild");
        final Map<String, String[]> summons = new LinkedHashMap<>();
        summons.put("Wolf", new String[] {"BONE", "bones for a wolf"});
        summons.put("Ocelot", new String[] {"COD", "cod for a cat"});
        summons.put("Horse", new String[] {"APPLE", "apples for a horse"});
        final List<Integer> lifespans = new ArrayList<>();
        for (Map.Entry<String, String[]> summon : summons.entrySet()) {
            final String section = "Skills.Taming.Call_Of_The_Wild." + summon.getKey() + ".";
            assertEquals(summon.getValue()[0], config.getString(section + "Item_Material"), CONFIG + "'s "
                    + summon.getKey() + " summon item moved; the row names " + summon.getValue()[1]);
            final String cost = "**" + config.getInt(section + "Item_Amount") + "** " + summon.getValue()[1];
            assertTrue(row.contains(cost), SKILLS + "'s Call of the Wild row must say " + cost + ": " + row);
            final String cap = "at most **" + config.getInt(section + "Per_Player_Limit") + "**";
            assertTrue(row.contains(cost + " (" + cap), SKILLS + "'s Call of the Wild row must give the "
                    + summon.getKey() + " cap right after its cost, " + cap + ": " + row);
            lifespans.add(config.getInt(section + "Summon_Length"));
        }
        assertEquals(1, lifespans.stream().distinct().count(), "the row states one lifespan for all three summons, "
                + "but config.yml has " + lifespans);
        assertTrue(row.contains("**" + lifespans.get(0) + "** seconds"), SKILLS + "'s Call of the Wild row must state "
                + "the " + lifespans.get(0) + " s lifespan: " + row);
        assertTrue(row.contains("pays no Taming XP"), "a summon pays no Taming XP (ruling 26): " + row);
        assertTrue(row.contains("leave the world"), "a summon leaves with the world (E6b-M3): " + row);
    }

    @Test
    void theLocaleCarriesNoneOfTheRetiredClaims() throws IOException {
        final List<String> offenders = new ArrayList<>();
        for (String line : Files.readAllLines(LOCALE)) {
            if (!line.startsWith("Taming.")) {
                continue;
            }
            final String lower = line.toLowerCase(Locale.ROOT);
            if (lower.contains("rupture") || lower.contains("ocelot") || lower.contains("fire resistance")) {
                offenders.add(line);
            }
        }
        assertTrue(offenders.isEmpty(), LOCALE + " still says Gore applies Rupture, Beast Lore reads ocelots or Thick "
                + "Fur gives fire resistance: " + offenders);
    }

    @Test
    void theDifferencesPageListsBothRulings() throws IOException {
        final String page = Files.readString(DIFFERENCES);
        assertTrue(page.contains("**Gore is a chance**"), DIFFERENCES + " must list Gore's roll (ruling 25): upstream "
                + "doubles every bite");
        assertTrue(page.contains("**Holy Hound unlocks at its own rank**"), DIFFERENCES + " must list Holy Hound's "
                + "unlock (ruling 24): upstream unlocks it with Environmentally Aware");
    }
}
