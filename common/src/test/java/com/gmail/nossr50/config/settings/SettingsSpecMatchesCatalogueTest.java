package com.gmail.nossr50.config.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.mc.client.settings.ConfigSetting;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * <b>settings.toml is the catalogue, entry for entry</b> (TODO.md 85.R-am). Every row has an entry in its category's
 * section, under its own id, with the row's type, default and range. A row the spec lost is a setting the menu stops
 * offering; a wrong default or range changes a player's game without anyone deciding it.
 */
class SettingsSpecMatchesCatalogueTest {

    @Test
    void everyRowIsAnEntryInItsSectionAtItsDefault(@TempDir Path dir) throws IOException {
        final Path toml = dir.resolve("mcmmo/settings.toml");
        final McMMOSettingsSpec settings = SettingsFixture.loaded(toml);
        final String text = Files.readString(toml, StandardCharsets.UTF_8);

        assertEquals(McMMOSettings.all().size(), settings.catalogue().size(), "the spec's catalogue is not the game's");
        assertTrue(McMMOSettings.all().size() > 100, "the catalogue shrank below its floor: " + McMMOSettings.all().size());
        for (ConfigSetting setting : McMMOSettings.all()) {
            assertEquals(setting.def(), settings.value(setting), setting.id() + ": a new TOML must hold the row's default");
            final String section = "[" + McMMOSettings.sectionId(setting.category()) + "]";
            final int at = text.indexOf("\n\t" + setting.id() + " = ");
            assertTrue(at > 0, setting.id() + " is not a key in the written TOML");
            assertTrue(text.lastIndexOf("\n[", at) == text.lastIndexOf("\n" + section, at),
                    setting.id() + " is not in its category's section " + section);
        }
    }

    @Test
    void anOutOfRangeNumberIsClampedAndAMistypedValueReset(@TempDir Path dir) throws IOException {
        // Measured (M25 C3): NeoForge's ModConfigSpec CLAMPS an out-of-range number to the bound and resets a
        // mistyped value to the default. A clamp to the row's max is what proves the spec's range is the row's.
        final Path toml = dir.resolve("mcmmo/settings.toml");
        final List<String> lines = new ArrayList<>();
        String section = null;
        for (ConfigSetting setting : McMMOSettings.all()) {
            final String s = McMMOSettings.sectionId(setting.category());
            if (!s.equals(section)) {
                lines.add("[" + s + "]");
                section = s;
            }
            lines.add(setting.id() + " = " + switch (setting.kind()) {
                case BOOLEAN -> "\"yes\"";
                case INT -> String.valueOf((long) (double) setting.max() + 1);
                case DOUBLE -> String.valueOf(setting.max() + 1.0);
            });
        }
        Files.createDirectories(toml.getParent());
        Files.write(toml, lines, StandardCharsets.UTF_8);

        final McMMOSettingsSpec settings = SettingsFixture.loaded(toml);
        for (ConfigSetting setting : McMMOSettings.all()) {
            final Object expected = switch (setting.kind()) {
                case BOOLEAN -> setting.def();
                case INT -> (int) (double) setting.max();
                case DOUBLE -> setting.max();
            };
            assertEquals(expected, settings.value(setting),
                    setting.id() + ": the spec's range or type is not the row's (max " + setting.max() + ")");
        }
    }

    @Test
    void idsAreUniqueTomlKeys() {
        final Set<String> seen = new HashSet<>();
        for (ConfigSetting setting : McMMOSettings.all()) {
            assertTrue(setting.id().matches("[a-z0-9_]+"), setting.id());
            assertTrue(seen.add(setting.id()), "two rows share the id " + setting.id());
        }
    }
}
