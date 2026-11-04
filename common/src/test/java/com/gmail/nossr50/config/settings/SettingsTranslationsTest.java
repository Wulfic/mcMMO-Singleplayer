package com.gmail.nossr50.config.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.mc.client.settings.ConfigSetting;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import com.gmail.nossr50.mc.client.settings.SettingsScreenText;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * <b>Every key the spec names has its English text, and it is the catalogue's text</b> (TODO.md 85.R-am). The config
 * screen labels each entry and section from {@code mcmmo.configuration.<id>} (+ {@code .tooltip}); a missing key shows
 * the raw key to the player. The catalogue's label and tooltip stay the one source: this test fails when en_us.json
 * says anything else, and writes the expected file to {@code build/settings-check/en_us.json}.
 */
class SettingsTranslationsTest {

    static Map<String, String> expected() {
        final Map<String, String> keys = new LinkedHashMap<>();
        keys.put(McMMOSettingsSpec.TRANSLATION_PREFIX + "title", "mcMMO Settings");
        for (String category : McMMOSettings.categories()) {
            keys.put(McMMOSettingsSpec.TRANSLATION_PREFIX + McMMOSettings.sectionId(category), category);
        }
        for (ConfigSetting setting : McMMOSettings.all()) {
            keys.put(McMMOSettingsSpec.TRANSLATION_PREFIX + setting.id(), setting.label());
            if (setting.tooltip() != null) {
                keys.put(McMMOSettingsSpec.TRANSLATION_PREFIX + setting.id() + ".tooltip", setting.tooltip());
            }
        }
        // Forge's own screen (TODO.md 85.R-am.3): its lines that are not a setting's.
        keys.putAll(SettingsScreenText.english());
        return keys;
    }

    @Test
    void enUsHoldsExactlyTheCataloguesText() throws IOException {
        final Map<String, String> expected = expected();
        final JsonObject json = new JsonObject();
        expected.forEach(json::addProperty);
        final Path written = Path.of("build", "settings-check", "en_us.json");
        Files.createDirectories(written.getParent());
        Files.writeString(written, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(json)
                + "\n", StandardCharsets.UTF_8);

        final Map<String, String> actual = new LinkedHashMap<>();
        try (InputStream in = getClass().getResourceAsStream("/assets/mcmmo/lang/en_us.json")) {
            assertNotNull(in, "assets/mcmmo/lang/en_us.json is missing");
            JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject()
                    .entrySet().forEach(e -> actual.put(e.getKey(), e.getValue().getAsString()));
        }
        assertTrue(expected.size() > 150, "fewer keys than the catalogue's floor: " + expected.size());
        assertEquals(expected, actual, "en_us.json differs from the catalogue; the expected file is " + written.toAbsolutePath());
    }
}
