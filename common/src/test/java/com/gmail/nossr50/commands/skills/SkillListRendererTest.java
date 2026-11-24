package com.gmail.nossr50.commands.skills;

import static org.mockito.Mockito.lenient;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.locale.McLocale;
import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.CoreSkillsConfig;
import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.RankConfig;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.McMMOMod;
import com.gmail.nossr50.platform.PlatformPlayer;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.skills.SkillTools;
import com.gmail.nossr50.util.text.StringUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The bare {@code /mcstats} list (TODO.md 88.B): every skill, child skills included.
 *
 * <p>The defect was a loop over {@link SkillTools#NON_CHILD_SKILLS}: Salvage and Smelting were never
 * listed although {@code /mcstats salvage} worked. These tests walk {@link PrimarySkillType#values()},
 * never a hand-kept list, so a child skill added later cannot go missing from the list unnoticed.
 *
 * <p>A real {@link PlayerProfile} and {@link McMMOPlayer}, not mocks: a child's level is the mean of
 * its parents' levels, and that has to come from the real code for the child lines to mean anything.
 */
class SkillListRendererTest {

    private static final UUID UID = UUID.fromString("00000000-0000-0000-0000-0000000088b0");

    private Path dataFolder;
    private PlayerProfile profile;
    private McMMOPlayer mmoPlayer;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        dataFolder = tempDir;
        McMMOMod.setExperienceConfig(new ExperienceConfig(dataFolder));
        McMMOMod.setGeneralConfig(new GeneralConfig(dataFolder));
        McMMOMod.setAdvancedConfig(new AdvancedConfig(dataFolder));
        McMMOMod.setRankConfig(new RankConfig(dataFolder));
        McMMOMod.setCoreSkillsConfig(null);

        final PlatformPlayer player = mock(PlatformPlayer.class);
        lenient().when(player.locale()).thenReturn(McLocale.ENGLISH);
        when(player.getName()).thenReturn("TestPlayer");
        when(player.getUniqueId()).thenReturn(UID);

        profile = new PlayerProfile("TestPlayer", UID, 0);
        // Distinct parent levels, so each child's mean is a number no single parent has:
        // Salvage = (Repair 100 + Fishing 50) / 2 = 75, Smelting = (Mining 30 + Repair 100) / 2 = 65.
        profile.modifySkill(PrimarySkillType.REPAIR, 100);
        profile.modifySkill(PrimarySkillType.FISHING, 50);
        profile.modifySkill(PrimarySkillType.MINING, 30);
        mmoPlayer = new McMMOPlayer(player, profile);
    }

    @AfterEach
    void tearDown() {
        McMMOMod.setExperienceConfig(null);
        McMMOMod.setGeneralConfig(null);
        McMMOMod.setAdvancedConfig(null);
        McMMOMod.setRankConfig(null);
        McMMOMod.setCoreSkillsConfig(null);
        UserManager.clearAll();
    }

    /** The rendered lines with their {@code §} codes removed: what the player reads. */
    private List<String> render() {
        final List<String> lines = new ArrayList<>();
        SkillListRenderer.render(mmoPlayer, line -> lines.add(line.replaceAll("§.", "")));
        return lines;
    }

    private static String name(PrimarySkillType skill) {
        return McMMOMod.getSkillTools().getLocalizedSkillName(McLocale.ENGLISH, skill);
    }

    /** The skill lines only: every line that starts with some skill's name and a colon. */
    private static List<PrimarySkillType> listedSkills(List<String> lines) {
        final List<PrimarySkillType> listed = new ArrayList<>();
        for (String line : lines) {
            for (PrimarySkillType skill : PrimarySkillType.values()) {
                if (line.startsWith(name(skill) + ": ")) {
                    listed.add(skill);
                }
            }
        }
        return listed;
    }

    private static String lineFor(List<String> lines, PrimarySkillType skill) {
        return lines.stream().filter(line -> line.startsWith(name(skill) + ": ")).findFirst()
                .orElseThrow(() -> new AssertionError(skill + " is not listed: " + lines));
    }

    @Test
    void everySkillIsListedOnceInDeclarationOrderChildSkillsIncluded() {
        // The floor that makes the walk below able to fail for the right reason: there ARE child
        // skills, so a list of the non-child ones only is shorter than values().
        assertFalse(McMMOMod.getSkillTools().getChildSkills().isEmpty(), "no child skills to check");

        final List<String> lines = render();

        assertEquals(Arrays.asList(PrimarySkillType.values()), listedSkills(lines),
                "with every skill on, /mcstats must list each one once, in declaration order: " + lines);
        assertEquals(LocaleLoader.getString(McLocale.ENGLISH, "Stats.List.Header").replaceAll("§.", ""), lines.get(0));
    }

    @Test
    void aChildLineShowsItsDerivedLevelAndParentsAndNoXp() {
        final List<String> lines = render();

        for (PrimarySkillType child : McMMOMod.getSkillTools().getChildSkills()) {
            final String parents = McMMOMod.getSkillTools().getChildSkillParents(child).stream()
                    .map(SkillListRendererTest::name).collect(Collectors.joining(" + "));
            assertEquals(name(child) + ": Lv." + profile.getSkillLevel(child) + " (child of " + parents + ")",
                    lineFor(lines, child));
        }
        // Pinned numbers, so the line above cannot pass with a child level that is always 0.
        assertTrue(lineFor(lines, PrimarySkillType.SALVAGE).contains("Lv.75 "), lines.toString());
        assertTrue(lineFor(lines, PrimarySkillType.SMELTING).contains("Lv.65 "), lines.toString());
    }

    @Test
    void aNonChildLineKeepsItsXpFigures() {
        final String mining = lineFor(render(), PrimarySkillType.MINING);

        assertEquals(name(PrimarySkillType.MINING) + ": Lv.30 (" + profile.getSkillXpLevel(PrimarySkillType.MINING)
                + "/" + profile.getXpToLevel(PrimarySkillType.MINING) + " XP)", mining);
    }

    @Test
    void aDisabledChildIsHiddenWhileItsParentsAndTheOtherChildStayListed() throws IOException {
        Files.writeString(dataFolder.resolve("coreskills.yml"),
                StringUtils.getCapitalized(PrimarySkillType.SALVAGE.toString()) + ":\n    Enabled: false\n",
                StandardCharsets.UTF_8);
        McMMOMod.setCoreSkillsConfig(new CoreSkillsConfig(dataFolder));

        final List<PrimarySkillType> listed = listedSkills(render());

        assertFalse(listed.contains(PrimarySkillType.SALVAGE), "a switched-off child is listed: " + listed);
        assertTrue(listed.contains(PrimarySkillType.REPAIR), listed.toString());
        assertTrue(listed.contains(PrimarySkillType.FISHING), listed.toString());
        assertTrue(listed.contains(PrimarySkillType.SMELTING), listed.toString());
        assertEquals(PrimarySkillType.values().length - 1, listed.size(), listed.toString());
    }

    @Test
    void thePowerLevelCountsTheNonChildSkillsOnly() {
        int nonChild = 0;
        for (PrimarySkillType skill : SkillTools.NON_CHILD_SKILLS) {
            nonChild += profile.getSkillLevel(skill);
        }
        int children = 0;
        for (PrimarySkillType child : McMMOMod.getSkillTools().getChildSkills()) {
            children += profile.getSkillLevel(child);
        }
        // Otherwise "the children are not counted" and "they are" read the same number.
        assertNotEquals(0, children);

        final List<String> lines = render();
        assertTrue(lines.contains("Power Level: " + nonChild), lines.toString());
        assertFalse(lines.contains("Power Level: " + (nonChild + children)), lines.toString());
        assertEquals("Use /mcstats <skill> for a skill's full details.", lines.get(lines.size() - 1));
    }
}
