package com.gmail.nossr50.config.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.mc.client.settings.ConfigSetting;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * <b>A shipped settings.toml key is never renamed or removed</b> (TODO.md 85.R-am). A player's saved value lives under
 * {@code [section] id}; rename either and the value is silently orphaned and the default comes back. The committed
 * list ({@code settings-ids.txt}) is the record of every key that has shipped.
 *
 * <p>An ADDED row fails too, until its key is appended to the list, so a key cannot ship without being recorded.
 * The keys the catalogue produces now are written to {@code build/settings-check/settings-ids.txt} on every run.
 */
class SettingsIdStabilityTest {

    @Test
    void theCatalogueKeysAreExactlyTheCommittedList() throws IOException {
        final Set<String> actual = new LinkedHashSet<>();
        for (ConfigSetting setting : McMMOSettings.all()) {
            actual.add(McMMOSettings.sectionId(setting.category()) + "." + setting.id());
        }
        final Path written = Path.of("build", "settings-check", "settings-ids.txt");
        Files.createDirectories(written.getParent());
        Files.write(written, actual, StandardCharsets.UTF_8);

        final Set<String> committed = committed();
        assertTrue(committed.size() > 100, "the committed list is below its floor: " + committed.size());
        final List<String> gone = new ArrayList<>(committed);
        gone.removeAll(actual);
        assertEquals(List.of(), gone, "shipped settings.toml keys were renamed or removed: players' saved values under "
                + "them would be orphaned. Keep the id (ConfigSetting#id) and the section (McMMOSettings#sectionId)");
        final List<String> added = new ArrayList<>(actual);
        added.removeAll(committed);
        assertEquals(List.of(), added, "new keys: append them to common/src/test/resources/settings-ids.txt (the "
                + "catalogue's current list is in " + written.toAbsolutePath() + ")");
    }

    static Set<String> committed() throws IOException {
        try (InputStream in = SettingsIdStabilityTest.class.getResourceAsStream("/settings-ids.txt")) {
            assertNotNull(in, "settings-ids.txt is missing from the test resources");
            final Set<String> ids = new LinkedHashSet<>();
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (!line.isBlank() && !line.startsWith("#")) {
                    ids.add(line.strip());
                }
            }
            return ids;
        }
    }
}
