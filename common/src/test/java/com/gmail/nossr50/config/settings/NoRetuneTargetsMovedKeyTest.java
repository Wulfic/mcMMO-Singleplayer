package com.gmail.nossr50.config.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.ConfigRetunes;
import com.gmail.nossr50.mc.client.settings.ConfigSetting;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * <b>No YAML retune targets a key settings.toml owns</b> (TODO.md 85.R-am, M4). A retune rewrites the YAML's value,
 * and the TOML now overrides that value in memory, so a retune of a moved key would silently change nothing. A
 * default change for a menu setting has to happen in the catalogue (the TOML default) instead.
 */
class NoRetuneTargetsMovedKeyTest {

    /**
     * Retunes shipped before settings.toml existed. The seed applies them to the YAML value it copies
     * ({@code McMMOSettingsSpec#retuned}, SettingsSeedTest), so they still reach a player upgrading from the YAML.
     * Nothing may join this list: a retune written after the TOML ships cannot reach a TOML that already exists.
     */
    private static final List<String> PREDATE_THE_TOML =
            List.of("experience.yml:Experience_Values.Stealth.Sneak.Baseline_Xp_Per_Second (retune v1)");

    @Test
    void noRetuneTouchesACatalogueKey() {
        final Set<String> files = new LinkedHashSet<>();
        McMMOSettings.all().forEach(setting -> files.add(setting.file()));
        assertEquals(4, files.size(), "the catalogue spans config, experience, advanced and coreskills: " + files);
        final List<ConfigRetunes.Retune> retunes = new ArrayList<>();
        files.forEach(file -> retunes.addAll(ConfigRetunes.forFile(file)));

        final List<String> found = clashes(McMMOSettings.all(), retunes);
        found.removeAll(PREDATE_THE_TOML);
        assertEquals(List.of(), found,
                "these retunes rewrite YAML keys that settings.toml overrides, so they would do nothing for a player "
                        + "whose settings.toml exists; change the catalogue's default instead");
    }

    @Test
    void theDetectorSeesAPlantedClashOnAPathAndOnAMirror() {
        final ConfigSetting mirrored = McMMOSettings.all().stream().filter(s -> !s.mirrors().isEmpty()).findFirst()
                .orElseThrow();
        final List<ConfigRetunes.Retune> planted = List.of(
                new ConfigRetunes.Retune(mirrored.file(), mirrored.path(), false, true, 1, "planted on the path"),
                new ConfigRetunes.Retune(mirrored.file(), mirrored.mirrors().get(0), false, true, 2, "planted on a mirror"),
                new ConfigRetunes.Retune("sounds.yml", mirrored.path(), false, true, 1, "same path, other file"));

        final List<String> found = clashes(McMMOSettings.all(), planted);
        assertEquals(2, found.size(), "path + mirror, and not the other file: " + found);
        assertTrue(found.get(1).contains(mirrored.mirrors().get(0)), found.toString());
    }

    static List<String> clashes(List<ConfigSetting> catalogue, List<ConfigRetunes.Retune> retunes) {
        final Set<String> moved = new LinkedHashSet<>();
        for (ConfigSetting setting : catalogue) {
            moved.add(setting.file() + ":" + setting.path());
            setting.mirrors().forEach(mirror -> moved.add(setting.file() + ":" + mirror));
        }
        final List<String> clashes = new ArrayList<>();
        for (ConfigRetunes.Retune retune : retunes) {
            if (moved.contains(retune.fileName() + ":" + retune.path())) {
                clashes.add(retune.fileName() + ":" + retune.path() + " (retune v" + retune.version() + ")");
            }
        }
        return clashes;
    }
}
