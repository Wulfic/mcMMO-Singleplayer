package com.gmail.nossr50.config.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.locale.ClientLangFiles;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * <b>Every key the spec names has its English text, and it is the catalogue's text</b> (TODO.md 85.R-am). The config
 * screen labels each entry and section from {@code mcmmo.configuration.<id>} (+ {@code .tooltip}); a missing key shows
 * the raw key to the player. The catalogue's label and tooltip stay the one source: {@code en_us.json} is generated
 * from it ({@link ClientLangFiles}, TODO.md §93 L3, beside the plaques' keys), and this test fails when the file says
 * anything else for a catalogue key.
 */
class SettingsTranslationsTest {

    @Test
    void enUsHoldsTheCataloguesText() throws IOException {
        final Map<String, String> expected = ClientLangFiles.screenEnglish();
        final Map<String, String> actual = new LinkedHashMap<>();
        try (InputStream in = getClass().getResourceAsStream("/assets/mcmmo/lang/en_us.json")) {
            assertNotNull(in, "assets/mcmmo/lang/en_us.json is missing");
            JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject()
                    .entrySet().forEach(e -> actual.put(e.getKey(), e.getValue().getAsString()));
        }
        assertTrue(expected.size() > 150, "fewer keys than the catalogue's floor: " + expected.size());
        final Map<String, String> screen = new LinkedHashMap<>();
        expected.keySet().forEach(key -> screen.put(key, actual.get(key)));
        assertEquals(expected, screen,
                "en_us.json differs from the catalogue: ./gradlew :common:26.3:clientLang --args=--write");
    }
}
