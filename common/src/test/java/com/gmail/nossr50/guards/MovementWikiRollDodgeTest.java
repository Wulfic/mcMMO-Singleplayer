package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.util.NodePaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * What players read about Roll, Dodge and the fall domain's XP, held to the code (TODO.md §87.E5b).
 *
 * <p>Owner ruling 23: a Roll negates {@code DamageThreshold × 2} whether or not the player crouches, as legacy's
 * {@code Roll#rollCheck} did; a Graceful Roll only doubles the chance. The wiki, the locale and advanced.yml's own
 * comment all said it also doubles the damage negated. Dodge is a chance (E5-M7), and the fall domain's XP is per point of
 * damage (E5b-M3), where Movement-Skills.md called it a flat award. Every number here is read from the shipped
 * advanced.yml, so a retune moves the docs with it or fails here.
 */
class MovementWikiRollDodgeTest {

    private static final Path SKILLS = NodePaths.repo("wiki", "Skills.md");
    private static final Path MOVEMENT = NodePaths.repo("wiki", "Movement-Skills.md");
    private static final Path LOCALE = NodePaths.mainResources().resolve("com/gmail/nossr50/locale/locale_en_US.properties");
    private static final Path ADVANCED = NodePaths.mainResources().resolve("advanced.yml");
    /** "twice ... damage" inside one sentence or one table cell: the claim ruling 23 retired. */
    private static final Pattern TWICE_THE_DAMAGE = Pattern.compile("twice[^.|!]*damage|twice as effective",
            Pattern.CASE_INSENSITIVE);

    private static YamlConfiguration advanced() throws IOException {
        return YamlConfiguration.loadConfiguration(ADVANCED);
    }

    private static String number(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
    }

    /**
     * The rows of {@code page}'s sub-skill tables (header {@code | Sub-skill |}) whose first cell names {@code subSkill},
     * bold or not. Movement-Skills.md's XP table also has Dodge and Roll rows, and they say something else.
     */
    private static List<String> rows(Path page, String subSkill) throws IOException {
        final List<String> rows = new ArrayList<>();
        String header = null;
        for (String line : Files.readAllLines(page)) {
            if (!line.startsWith("|")) {
                header = null;
                continue;
            }
            if (header == null) {
                header = line;
                continue;
            }
            final String[] cells = line.split("\\|");
            if (header.startsWith("| Sub-skill |") && cells.length > 1
                    && cells[1].replace("*", "").trim().startsWith(subSkill)) {
                rows.add(line);
            }
        }
        assertFalse(rows.isEmpty(), page + " has no table row for " + subSkill);
        return rows;
    }

    @Test
    void everyRollRowStatesTheOneThresholdAndNeverTwiceTheDamage() throws IOException {
        final String negated = number(advanced().getDouble("Skills.Parkour.Roll.DamageThreshold") * 2.0D);
        int checked = 0;
        for (Path page : List.of(SKILLS, MOVEMENT)) {
            for (String row : rows(page, "Roll")) {
                assertTrue(row.contains(negated), page + "'s Roll row does not state the " + negated + " damage a roll "
                        + "negates (DamageThreshold x 2, crouched or not): " + row);
                assertFalse(TWICE_THE_DAMAGE.matcher(row).find(), page + "'s Roll row says Graceful Roll doubles the "
                        + "damage negated; it doubles the chance only (ruling 23): " + row);
                assertTrue(row.toLowerCase(Locale.ROOT).contains("twice the"), page + "'s Roll row no longer says what "
                        + "Graceful Roll does double (the chance): " + row);
                checked++;
            }
        }
        assertTrue(checked >= 2, "only " + checked + " Roll rows were checked");
    }

    @Test
    void theLocaleNeverSaysAGracefulRollNegatesMore() throws IOException {
        final List<String> offenders = new ArrayList<>();
        for (String line : Files.readAllLines(LOCALE)) {
            if ((line.contains("SubSkill.Roll.") || line.contains("SubSkill.GracefulRoll."))
                    && TWICE_THE_DAMAGE.matcher(line).find()) {
                offenders.add(line);
            }
        }
        assertTrue(offenders.isEmpty(), LOCALE + " still says a Graceful Roll negates more (ruling 23): " + offenders);
    }

    @Test
    void advancedYmlsRollCommentDoesNotSayGracefulDoublesTheThreshold() throws IOException {
        final List<String> lines = Files.readAllLines(ADVANCED);
        int roll = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).trim().equals("Roll:") && i > 0 && lines.get(i - 1).trim().equals("Parkour:")) {
                roll = i;
            }
        }
        assertTrue(roll >= 0, ADVANCED + " has no Skills.Parkour.Roll block");
        boolean threshold = false;
        for (int i = roll + 1; i < lines.size() && !lines.get(i).trim().startsWith("DamageThreshold:"); i++) {
            final String line = lines.get(i).toLowerCase(Locale.ROOT);
            assertFalse(line.contains("doubles this number"), ADVANCED + "'s Roll comment says Graceful Roll doubles "
                    + "the threshold; the code negates DamageThreshold x 2 either way (ruling 23): " + lines.get(i));
            threshold |= line.contains("damagethreshold");
        }
        assertTrue(threshold, ADVANCED + "'s Roll block no longer explains DamageThreshold");
    }

    @Test
    void everyDodgeRowSaysItIsAChanceAndStatesItsMaximum() throws IOException {
        final String max = number(advanced().getDouble("Skills.Parkour.Dodge.ChanceMax")) + " %";
        for (Path page : List.of(SKILLS, MOVEMENT)) {
            for (String row : rows(page, "Dodge")) {
                assertTrue(row.toLowerCase(Locale.ROOT).contains("chance") && row.contains(max), page + "'s Dodge row "
                        + "must say it is a chance, up to " + max + " (Skills.Parkour.Dodge.ChanceMax): " + row);
            }
        }
    }

    /**
     * Padfoot raises vanilla's {@code sneaking_speed} (0.3, clamped at 1.0) by up to {@code MaxSneakSpeedBonus}; the
     * shipped 0.7 lands on 1.0, and gate 15 measured the sneak at x1.00000 the walk (§87.E5b smoke 2). The docs said
     * "almost": they now say exactly, which holds only while 0.3 + the bonus reaches the clamp.
     */
    @Test
    void padfootIsExactlyWalkingSpeedAtTheTopAndTheDocsSaySo() throws IOException {
        final double bonus = advanced().getDouble("Skills.Stealth.Padfoot.MaxSneakSpeedBonus");
        assertTrue(0.3D + bonus >= 1.0D - 1e-9, "MaxSneakSpeedBonus " + bonus + " no longer reaches walking speed "
                + "(vanilla's sneaking_speed 0.3 + it < 1.0): the docs' \"exactly as fast as you walk\" is now false");
        final String stealth = Files.readString(NodePaths.repo("wiki", "Stealth.md"));
        final String padfoot = rows(SKILLS, "Padfoot").get(0);
        String locale = "";
        for (String line : Files.readAllLines(LOCALE)) {
            if (line.startsWith("Stealth.SubSkill.Padfoot.Description=")) {
                locale = line;
            }
        }
        assertFalse(locale.isEmpty(), LOCALE + " has no Padfoot description");
        for (String text : List.of(padfoot, locale, stealth)) {
            assertFalse(text.contains("almost as fast as you walk"), "Padfoot reaches walking speed exactly; a doc "
                    + "still says almost: " + (text.length() > 200 ? "wiki/Stealth.md" : text));
        }
        assertTrue(padfoot.contains("exactly as fast as you walk"), SKILLS + "'s Padfoot row: " + padfoot);
    }

    @Test
    void theFallDomainsXpIsPerPointOfDamageNotAFlatAward() throws IOException {
        final String page = Files.readString(MOVEMENT);
        assertFalse(page.contains("flat award"), MOVEMENT + " still calls Dodge / Roll / Fall XP a flat award; each is "
                + "paid per point of damage (MovementManager#calculateRollXP, #dodgeCheck)");
        assertTrue(page.contains("| Event | XP per point of damage |"), MOVEMENT + "'s fall-domain XP table no longer "
                + "says its figures are per point of damage");
        assertTrue(page.contains("multiplies Roll and Fall XP"), MOVEMENT + " must say Feather Falling multiplies "
                + "Roll and Fall XP only (Dodge's XP never reads the boots)");
    }
}
