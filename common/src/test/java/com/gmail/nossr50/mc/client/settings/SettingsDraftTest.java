package com.gmail.nossr50.mc.client.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.config.settings.McMMOSettingsSpec;
import com.gmail.nossr50.config.settings.SettingsFixture;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * <b>Forge's settings screen writes what the player chose, and nothing when they cancel</b> (TODO.md 85.R-am.3, ruling
 * 3). The screen's Done is {@link SettingsDraft#commit} and its Cancel drops the draft, so these pin both on a real
 * {@code settings.toml}: bytes compared, values read back through a second spec loaded from the same file.
 */
class SettingsDraftTest {

    private static ConfigSetting row(String id) {
        return McMMOSettings.all().stream().filter(s -> s.id().equals(id)).findFirst()
                .orElseThrow(() -> new AssertionError("no catalogue row " + id));
    }

    private static final ConfigSetting MINING = row("mining_enabled");
    private static final ConfigSetting SAVE_INTERVAL = row("general_save_interval");
    private static final ConfigSetting VOLUME = row("sounds_master_volume");

    private static Path toml(Path dir) {
        return dir.resolve("mcmmo/settings.toml");
    }

    @Test
    void aDroppedDraftWritesNothing(@TempDir Path dir) {
        final McMMOSettingsSpec settings = SettingsFixture.loaded(toml(dir));
        final String before = SettingsFixture.sha256(toml(dir));
        final SettingsDraft draft = new SettingsDraft(settings, List.of(MINING, SAVE_INTERVAL));
        draft.setBoolean(MINING, false);
        assertTrue(draft.setText(SAVE_INTERVAL, "30"));

        assertEquals(before, SettingsFixture.sha256(toml(dir)), "Cancel (no commit) changed settings.toml");
        assertEquals(true, settings.value(MINING), "an uncommitted edit reached the spec");
        assertEquals(10, settings.value(SAVE_INTERVAL), "an uncommitted edit reached the spec");
    }

    @Test
    void commitWritesTheChangedRowsAndTheyReadBack(@TempDir Path dir) {
        final McMMOSettingsSpec settings = SettingsFixture.loaded(toml(dir));
        final SettingsDraft draft = new SettingsDraft(settings, List.of(MINING, SAVE_INTERVAL, VOLUME));
        draft.setBoolean(MINING, false);
        assertTrue(draft.setText(VOLUME, " 0.25 "));
        assertEquals(List.of(MINING, VOLUME), draft.changed());

        assertEquals(2, draft.commit());

        final McMMOSettingsSpec reread = SettingsFixture.loaded(toml(dir));
        assertEquals(false, reread.value(MINING));
        assertEquals(0.25, ((Number) reread.value(VOLUME)).doubleValue());
        assertEquals(10, reread.value(SAVE_INTERVAL), "an unchanged row was written");
        assertEquals(List.of(), draft.changed(), "after Done the committed values are the draft's new baseline");
    }

    @Test
    void nothingChangedWritesNothing(@TempDir Path dir) throws IOException {
        final McMMOSettingsSpec settings = SettingsFixture.loaded(toml(dir));
        final FileTime old = FileTime.fromMillis(1_000_000_000_000L);
        Files.setLastModifiedTime(toml(dir), old);
        final String before = SettingsFixture.sha256(toml(dir));
        final SettingsDraft draft = new SettingsDraft(settings, List.of(MINING, SAVE_INTERVAL));
        draft.setBoolean(MINING, false);
        draft.setBoolean(MINING, true);
        assertTrue(draft.setText(SAVE_INTERVAL, "10"));

        assertEquals(0, draft.commit(), "a row set back to its value is not a change");
        assertEquals(before, SettingsFixture.sha256(toml(dir)));
        assertEquals(old, Files.getLastModifiedTime(toml(dir)), "settings.toml was re-saved with nothing changed");
    }

    @Test
    void anInvalidRowBlocksDoneAndWritesNothing(@TempDir Path dir) {
        final McMMOSettingsSpec settings = SettingsFixture.loaded(toml(dir));
        final String before = SettingsFixture.sha256(toml(dir));
        final SettingsDraft draft = new SettingsDraft(settings, List.of(MINING, SAVE_INTERVAL));
        draft.setBoolean(MINING, false);
        assertFalse(draft.setText(SAVE_INTERVAL, "61"), "61 is past the save interval's max of 60");

        assertFalse(draft.isValid());
        assertEquals(java.util.Map.of(SAVE_INTERVAL, "61"), draft.invalid());
        final IllegalStateException refused = assertThrows(IllegalStateException.class, draft::commit);
        assertTrue(refused.getMessage().contains("general_save_interval='61'"), refused.getMessage());
        assertEquals(before, SettingsFixture.sha256(toml(dir)), "a refused Done changed settings.toml");
        assertEquals(true, settings.value(MINING), "a refused Done set a valid row anyway");

        assertTrue(draft.setText(SAVE_INTERVAL, "60"), "a fixed row clears the error");
        assertTrue(draft.isValid());
    }

    @Test
    void numbersParseLocaleFreeAndInRangeOnly() {
        for (String bad : List.of("", " ", "abc", "1.5", "1,5", "1e1", "0x10", "10d", "0", "61", "99999999999")) {
            assertNull(SettingsDraft.parse(SAVE_INTERVAL, bad), "save interval accepted '" + bad + "'");
        }
        for (String bad : List.of("1,5", "0,5", "1e-1", "NaN", "Infinity", ".5", "0.5f", "-0.1", "1.01", "0x1p-1")) {
            assertNull(SettingsDraft.parse(VOLUME, bad), "volume accepted '" + bad + "'");
        }
        assertEquals(1, SettingsDraft.parse(SAVE_INTERVAL, "1"));
        assertEquals(60, SettingsDraft.parse(SAVE_INTERVAL, "+60"));
        assertEquals(0.5, SettingsDraft.parse(VOLUME, "0.5"));
        assertEquals(1.0, SettingsDraft.parse(VOLUME, "1"));
        assertEquals(0.0, SettingsDraft.parse(VOLUME, "0"));
    }

    @Test
    void everyNumberDefaultFormatsToTextThatParsesBack() {
        int checked = 0;
        for (ConfigSetting setting : McMMOSettings.all()) {
            if (setting.kind() == ConfigSetting.Kind.BOOLEAN) {
                continue;
            }
            final String text = SettingsDraft.format(setting, setting.def());
            assertEquals(setting.def(), SettingsDraft.parse(setting, text),
                    setting.id() + ": its default shows as '" + text + "', which does not read back");
            checked++;
        }
        assertTrue(checked > 20, "fewer number rows than the catalogue's floor: " + checked);
    }

    @Test
    void aDraftNeedsALoadedSpec() {
        final McMMOSettingsSpec unloaded = new McMMOSettingsSpec(McMMOSettings.all());
        assertThrows(IllegalStateException.class, () -> new SettingsDraft(unloaded, List.of(MINING)));
    }

    @Test
    void forCategoryHoldsExactlyThatCategorysRows(@TempDir Path dir) {
        final McMMOSettingsSpec settings = SettingsFixture.loaded(toml(dir));
        for (String category : McMMOSettings.categories()) {
            assertEquals(McMMOSettings.byCategory(category), SettingsDraft.forCategory(settings, category).rows(),
                    category);
        }
    }
}
