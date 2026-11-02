package com.gmail.nossr50.config.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.ConfigRetunes;
import com.gmail.nossr50.config.CoreSkillsConfig;
import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.mc.client.settings.ConfigSetting;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * <b>A new settings.toml starts from the player's YAML, once, and touches nothing else</b> (TODO.md 85.R-am, M4
 * point 3 + M24 design point B). The player's undo for the whole move is deleting settings.toml, so the seed must be
 * exact: their values in, out-of-range values left at the default, an existing TOML and every YAML byte untouched.
 */
class SettingsSeedTest {

    private static ConfigSetting row(String id) {
        return McMMOSettings.all().stream().filter(s -> s.id().equals(id)).findFirst()
                .orElseThrow(() -> new AssertionError("no catalogue row " + id));
    }

    /** A YAML folder as a player left it: Mining off, double XP, a 30-minute autosave. */
    private static Path playerYaml(Path dir) throws IOException {
        final Path data = dir.resolve("mcmmo");
        new CoreSkillsConfig(data);
        new ExperienceConfig(data);
        new GeneralConfig(data);
        new AdvancedConfig(data);
        edit(data.resolve("coreskills.yml"), row("mining_enabled").path(), false);
        edit(data.resolve("experience.yml"), "Experience_Formula.Multiplier.Global", 2);
        edit(data.resolve("config.yml"), "General.Save_Interval", 30);
        return data;
    }

    private static void edit(Path file, String path, Object value) throws IOException {
        final YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set(path, value);
        yaml.save(file);
    }

    private static McMMOSettingsSpec fresh(Path dir) {
        final McMMOSettingsSpec settings = SettingsFixture.loaded(dir.resolve("toml/mcmmo/settings.toml"));
        settings.markFresh(true);
        return settings;
    }

    @Test
    void aFreshTomlTakesThePlayersYamlValues(@TempDir Path dir) throws IOException {
        final Path data = playerYaml(dir);
        final McMMOSettingsSpec settings = fresh(dir);

        final int seeded = settings.ensureSeeded(data);

        assertEquals(false, settings.value(row("mining_enabled")));
        assertEquals(2.0, settings.value(row("experience_formula_multiplier_global")));
        assertEquals(30, settings.value(row("general_save_interval")));
        assertEquals(true, settings.value(row("woodcutting_enabled")), "an untouched key took a non-YAML value");
        assertEquals(McMMOSettings.all().size(), seeded, "every row's file and key exist, so every row is copied");

        final McMMOSettingsSpec reread = SettingsFixture.loaded(dir.resolve("toml/mcmmo/settings.toml"));
        assertEquals(false, reread.value(row("mining_enabled")), "the seed was not saved to the TOML file");
    }

    @Test
    void anExistingTomlIsNeverTouched(@TempDir Path dir) throws IOException {
        final Path data = playerYaml(dir);
        final McMMOSettingsSpec settings = SettingsFixture.loaded(dir.resolve("toml/mcmmo/settings.toml"));
        final String before = SettingsFixture.sha256(dir.resolve("toml/mcmmo/settings.toml"));
        settings.markFresh(false);

        assertEquals(0, settings.ensureSeeded(data));
        assertEquals(true, settings.value(row("mining_enabled")), "a TOML that existed was seeded");
        assertEquals(before, SettingsFixture.sha256(dir.resolve("toml/mcmmo/settings.toml")), "settings.toml was written");
    }

    @Test
    void noYamlByteChanges(@TempDir Path dir) throws IOException {
        final Path data = playerYaml(dir);
        final String core = SettingsFixture.sha256(data.resolve("coreskills.yml"));
        final String xp = SettingsFixture.sha256(data.resolve("experience.yml"));
        final String config = SettingsFixture.sha256(data.resolve("config.yml"));

        fresh(dir).ensureSeeded(data);

        assertEquals(core, SettingsFixture.sha256(data.resolve("coreskills.yml")));
        assertEquals(xp, SettingsFixture.sha256(data.resolve("experience.yml")));
        assertEquals(config, SettingsFixture.sha256(data.resolve("config.yml")));
    }

    @Test
    void anOutOfRangeOrMistypedYamlValueKeepsTheDefault(@TempDir Path dir) throws IOException {
        final Path data = playerYaml(dir);
        edit(data.resolve("config.yml"), "General.Save_Interval", 999);
        edit(data.resolve("config.yml"), "General.LevelUp_Sounds", "loud");
        edit(data.resolve("config.yml"), "General.Power_Level_Cap", 1.5);
        final McMMOSettingsSpec settings = fresh(dir);

        final int seeded = settings.ensureSeeded(data);

        assertEquals(10, settings.value(row("general_save_interval")), "999 is above the row's max of 60");
        assertEquals(true, settings.value(row("general_level_up_sounds")), "a string is not a boolean");
        assertEquals(0, settings.value(row("general_power_level_cap")), "1.5 is not an int");
        assertEquals(McMMOSettings.all().size() - 3, seeded);
    }

    @Test
    void theSeedRunsOncePerSessionEvenIfTheTomlIsLaterEdited(@TempDir Path dir) throws IOException {
        // M24 design point B: the screen opened at the title menu seeds first; the player's edit then survives the
        // world load's own ensureSeeded call.
        final Path data = playerYaml(dir);
        final McMMOSettingsSpec settings = fresh(dir);
        settings.ensureSeeded(data);
        assertEquals(false, settings.value(row("mining_enabled")), "the title-menu screen shows the YAML value");

        settings.set(row("mining_enabled"), true);
        settings.spec().save();
        assertEquals(0, settings.ensureSeeded(data), "the world load seeded a second time");

        assertEquals(true, settings.value(row("mining_enabled")), "the player's screen edit was overwritten from YAML");
        final SettingsOverlay overlay = settings.snapshot();
        assertNotNull(overlay);
        assertEquals(true, overlay.forFile(McMMOSettings.CORESKILLS_YML).get(row("mining_enabled").path()));
    }

    @Test
    void aCallBeforeTheSpecLoadsIsRetriedLater(@TempDir Path dir) throws IOException {
        final Path data = playerYaml(dir);
        final McMMOSettingsSpec settings = new McMMOSettingsSpec(McMMOSettings.all());
        settings.markFresh(true);

        assertEquals(0, settings.ensureSeeded(data), "nothing can be seeded into a spec with no file yet");
        SettingsFixture.load(settings, dir.resolve("toml/mcmmo/settings.toml"));
        assertEquals(McMMOSettings.all().size(), settings.ensureSeeded(data), "the early call used up the seed");
    }

    @Test
    void aYamlStillAtARetunesOldDefaultSeedsTheNewOne(@TempDir Path dir) throws IOException {
        final Path data = playerYaml(dir);
        final ConfigSetting sneak = row("experience_values_stealth_sneak_baseline_xp_per_second");
        final Path xp = data.resolve("experience.yml");
        // A file from before retune v1 (GitHub #6): unstamped, still at the old shipped default of 25.
        edit(xp, sneak.path(), 25.0);
        edit(xp, ConfigRetunes.VERSION_KEY, 0);
        final McMMOSettingsSpec settings = fresh(dir);
        settings.ensureSeeded(data);
        assertEquals(50.0, settings.value(sneak), "the seed copied the pre-retune default and defeated the retune");

        // A player who chose 25 after the retune (file stamped v1) keeps it.
        edit(xp, ConfigRetunes.VERSION_KEY, 1);
        final McMMOSettingsSpec chosen = SettingsFixture.loaded(dir.resolve("toml2/mcmmo/settings.toml"));
        chosen.markFresh(true);
        chosen.ensureSeeded(data);
        assertEquals(25.0, chosen.value(sneak), "a value the player set after the retune was replaced");
    }

    @Test
    void aSettingWithNoYamlFileKeepsTheDefault(@TempDir Path dir) {
        final McMMOSettingsSpec settings = fresh(dir);
        assertEquals(0, settings.ensureSeeded(dir.resolve("no-such-folder")), "a brand-new install has no YAML yet");
        assertEquals(true, settings.value(row("mining_enabled")));
    }
}
