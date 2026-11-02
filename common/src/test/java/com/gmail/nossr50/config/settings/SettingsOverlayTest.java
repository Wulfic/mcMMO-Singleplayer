package com.gmail.nossr50.config.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.CoreSkillsConfig;
import com.gmail.nossr50.config.GeneralConfig;
import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.skills.PrimarySkillType;
import com.gmail.nossr50.mc.client.settings.ConfigSetting;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * <b>The TOML decides the menu settings, in memory, and no YAML byte changes</b> (TODO.md 85.R-am, M4 point 2).
 *
 * <p>Each test builds the production configs over a temp folder with an overlay installed, as
 * {@code ConfigBootstrap.loadAll} does, and asks the getter gameplay asks.
 */
class SettingsOverlayTest {

    @AfterEach
    void uninstall() {
        SettingsOverlay.clear();
    }

    private static ConfigSetting row(String id) {
        return McMMOSettings.all().stream().filter(s -> s.id().equals(id)).findFirst()
                .orElseThrow(() -> new AssertionError("no catalogue row " + id));
    }

    private static McMMOSettingsSpec loadedWith(Path dir, ConfigSetting setting, Object value) {
        final McMMOSettingsSpec settings = SettingsFixture.loaded(dir.resolve("toml/mcmmo/settings.toml"));
        settings.set(setting, value);
        return settings;
    }

    @Test
    void aTomlValueBeatsTheYamlAndTheYamlFileIsNotWritten(@TempDir Path dir) {
        final Path data = dir.resolve("mcmmo");
        // The YAML files exist first, as on any world after the first.
        new CoreSkillsConfig(data);
        new ExperienceConfig(data);
        final String coreSha = SettingsFixture.sha256(data.resolve("coreskills.yml"));
        final String xpSha = SettingsFixture.sha256(data.resolve("experience.yml"));

        final McMMOSettingsSpec settings = loadedWith(dir, row("mining_enabled"), false);
        settings.set(row("experience_formula_multiplier_global"), 2.5);
        SettingsOverlay.install(settings.snapshot());

        final CoreSkillsConfig core = new CoreSkillsConfig(data);
        assertFalse(core.isPrimarySkillEnabled(PrimarySkillType.MINING), "settings.toml turned Mining off, the game did not");
        assertTrue(core.isPrimarySkillEnabled(PrimarySkillType.WOODCUTTING), "an untouched skill came back disabled");
        assertEquals(2.5, new ExperienceConfig(data).getExperienceGainsGlobalMultiplier(), 1e-9);

        assertEquals(coreSha, SettingsFixture.sha256(data.resolve("coreskills.yml")), "coreskills.yml was written");
        assertEquals(xpSha, SettingsFixture.sha256(data.resolve("experience.yml")), "experience.yml was written");
    }

    /**
     * The overlay is the constructor's LAST step. A YAML missing a key (any upgrade that adds one) makes the
     * constructor save the merged file; an overlay applied before that save would write the TOML's value into the
     * player's YAML.
     */
    @Test
    void aConstructorThatSavesTheYamlNeverWritesTheTomlValueIntoIt(@TempDir Path dir) throws java.io.IOException {
        final Path data = dir.resolve("mcmmo");
        new CoreSkillsConfig(data);
        final Path file = data.resolve("coreskills.yml");
        final YamlConfiguration onDisk = YamlConfiguration.loadConfiguration(file);
        onDisk.set(row("woodcutting_enabled").path(), null);
        onDisk.save(file);
        final String before = SettingsFixture.sha256(file);

        SettingsOverlay.install(loadedWith(dir, row("mining_enabled"), false).snapshot());
        assertFalse(new CoreSkillsConfig(data).isPrimarySkillEnabled(PrimarySkillType.MINING));

        assertFalse(before.equals(SettingsFixture.sha256(file)), "the fixture must make the constructor save");
        assertEquals(true, YamlConfiguration.loadConfiguration(file).get(row("mining_enabled").path()),
                "the TOML's value was saved into coreskills.yml");
    }

    @Test
    void oneRowSetsEveryKeyItMirrors(@TempDir Path dir) {
        final ConfigSetting fireworks = row("particles_ability_activation");
        assertFalse(fireworks.mirrors().isEmpty(), "the fixture row lost its mirror; pick another mirrored row");
        SettingsOverlay.install(loadedWith(dir, fireworks, true).snapshot());

        final GeneralConfig general = new GeneralConfig(dir.resolve("mcmmo"));
        assertTrue(general.getAbilityActivationEffectEnabled(), fireworks.path());
        assertTrue(general.getAbilityDeactivationEffectEnabled(), "the mirrored key " + fireworks.mirrors() + " was not set");
    }

    @Test
    void aYamlValueThatDiffersIsReportedEveryLoad(@TempDir Path dir) {
        final YamlConfiguration yaml = YamlConfiguration.empty();
        yaml.set("General.Save_Interval", 10);
        yaml.set("General.Power_Level_Cap", 0);
        final McMMOSettingsSpec settings = loadedWith(dir, row("general_save_interval"), 30);
        final SettingsOverlay overlay = settings.snapshot();
        assertNotNull(overlay);

        assertEquals(List.of("General.Save_Interval"), overlay.applyTo(McMMOSettings.CONFIG_YML, yaml),
                "only the differing key is reported (the WARN line)");
        assertEquals(30, yaml.getInt("General.Save_Interval"));
        assertEquals(List.of(), overlay.applyTo(McMMOSettings.CONFIG_YML, yaml), "equal values are not reported");
    }

    @Test
    void aNumberIsComparedByValueNotByBox(@TempDir Path dir) {
        final YamlConfiguration yaml = YamlConfiguration.empty();
        yaml.set("Experience_Formula.Multiplier.Global", 1);
        final SettingsOverlay overlay = loadedWith(dir, row("experience_formula_multiplier_global"), 1.0).snapshot();
        assertNotNull(overlay);
        assertEquals(List.of(), overlay.applyTo(McMMOSettings.EXPERIENCE_YML, yaml), "YAML 1 and TOML 1.0 are equal");
    }

    @Test
    void aSpecThatNeverLoadedGivesNoOverlay() {
        final McMMOSettingsSpec settings = new McMMOSettingsSpec(McMMOSettings.all());
        assertNull(settings.snapshot(), "an unloaded spec must not hand its defaults to the game as if they were the TOML");
    }

    @Test
    void withNoOverlayInstalledTheYamlDecides(@TempDir Path dir) {
        final McMMOSettingsSpec settings = loadedWith(dir, row("mining_enabled"), false);
        assertNotNull(settings.snapshot());
        assertTrue(new CoreSkillsConfig(dir.resolve("mcmmo")).isPrimarySkillEnabled(PrimarySkillType.MINING),
                "a config built outside loadAll applied an overlay nobody installed");
    }
}
