package com.gmail.nossr50.locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.util.NodePaths;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * The committed {@code assets/mcmmo/lang/*.json} are exactly what {@link ClientLangFiles} derives from the locale
 * files (TODO.md §93 L3), and the rules it derives by see every defect they exist for.
 */
class ClientLangFilesTest {

    private static Path resources() {
        return NodePaths.mainResources();
    }

    @Test
    void theCommittedLangFilesAreExactlyTheGeneratedOnes() throws IOException {
        final ClientLangFiles.Result derived = ClientLangFiles.derive(resources());
        final Map<String, Path> committed = ClientLangFiles.committed(resources());
        // The floor: en_us plus one file per real client code a shipped language covers (L2's table has 33).
        assertTrue(derived.files().size() > 30, "derived only " + derived.files().keySet());
        assertEquals(new TreeSet<>(derived.files().keySet()), new TreeSet<>(committed.keySet()),
                "a lang file is missing or stale: ./gradlew :common:26.3:clientLang --args=--write (it never "
                        + "deletes; git rm a stale one)");
        final List<String> differ = new ArrayList<>();
        for (Map.Entry<String, Map<String, String>> file : derived.files().entrySet()) {
            final String text = Files.readString(committed.get(file.getKey()), StandardCharsets.UTF_8)
                    .replace("\r\n", "\n");
            if (!text.equals(ClientLangFiles.render(file.getValue()))) {
                differ.add(file.getKey());
            }
        }
        assertEquals(List.of(), differ, "regenerate: ./gradlew :common:26.3:clientLang --args=--write");
    }

    @Test
    void everyTranslatedClientStringIsUsable() throws IOException {
        // A value derived from a SERVER string (a skill or sub-skill name upstream wrote) may be left out: the server
        // file is the importer's, and that player reads English for it. A client string a translator wrote for the
        // client may not: it would vanish silently.
        final Map<String, String> derived = ClientLangFiles.derivedKeys();
        final List<String> written = new ArrayList<>();
        for (String rejection : ClientLangFiles.derive(resources()).rejected()) {
            if (!derived.containsKey(rejection.split(" ")[1])) {
                written.add(rejection);
            }
        }
        assertEquals(List.of(), written);
    }

    @Test
    void englishHasEveryNameAPlaqueUses() throws IOException {
        final Map<String, String> english = ClientLangFiles.derive(resources()).files().get(ClientLangFiles.ENGLISH_FILE);
        for (String key : ClientLangFiles.derivedKeys().keySet()) {
            assertTrue(english.containsKey(key), key);
        }
        assertEquals("Super Breaker", english.get("mcmmo.subskill.mining_super_breaker"));
        assertEquals("Mining", english.get("mcmmo.skill.mining"));
        assertEquals("mcMMO Settings", english.get("mcmmo.configuration.title"));
    }

    @Test
    void aClientReadsTheFileItsChatReads() throws IOException {
        final Map<String, Map<String, String>> files = ClientLangFiles.derive(resources()).files();
        // Minecraft reads the exact code's file: each region of a language gets its own copy.
        for (String code : List.of("de_de", "de_at", "de_ch")) {
            assertEquals(files.get("de_de"), files.get(code), code);
        }
        assertEquals(files.get("zh_tw"), files.get("zh_hk"), "the alias");
        assertEquals(files.get("pt_br"), files.get("pt_pt"), "the only Portuguese file");
        assertFalse(files.containsKey("en_gb"), "English regions read en_us.json already");
        assertFalse(files.containsKey("is_is"), "a language no file covers (gate 15's locale.unknown)");
    }

    // --- the rules, each with its negative twin -----------------------------------------------------------------------

    @Test
    void theClientStringRulesSeeEveryDefect() {
        assertEquals(List.of(), ClientLangFiles.problems("%s freigeschaltet", "%s Unlocked"));
        assertEquals(List.of(), ClientLangFiles.problems("%2$s Stufe %1$s", "Reached %s level %s"),
                "reordering arguments is a translator's right");
        assertEquals(List.of(), ClientLangFiles.problems("5 %% de plus", "5% more"), "%% is a percent sign");
        assertEquals(List.of(), ClientLangFiles.problems("5% more, 50%.", "5% more"), "a % before a space is text");
        assertEquals(1, ClientLangFiles.problems("{0} freigeschaltet", "%s Unlocked").stream()
                .filter(p -> p.contains("{n}")).count());
        assertTrue(!ClientLangFiles.problems("&aSuperbrecher", "Super Breaker").isEmpty(), "a legacy colour code");
        assertTrue(!ClientLangFiles.problems("[[GOLD]]Superbrecher", "Super Breaker").isEmpty(), "an mcMMO token");
        assertTrue(!ClientLangFiles.problems("§aSuperbrecher", "Super Breaker").isEmpty(), "a section sign");
        assertTrue(!ClientLangFiles.problems("%d Stufen", "%s ranks").isEmpty(), "%d is not substituted");
        assertTrue(!ClientLangFiles.problems("Erreicht 100%", "Reached 100%%").isEmpty(), "a lone % at the end");
        assertTrue(!ClientLangFiles.problems("freigeschaltet", "%s Unlocked").isEmpty(), "an argument dropped");
        assertTrue(!ClientLangFiles.problems("%s %s", "%s Unlocked").isEmpty(), "an argument invented");
        assertTrue(!ClientLangFiles.problems(" ", "Unlocked").isEmpty(), "blank");
    }

    @Test
    void brokenEnglishStopsTheRunAndABadTranslationIsLeftOut() throws IOException {
        final Map<String, Map<String, String>> locales = ClientLangFiles.readLocales(resources());
        final Map<String, String> english = new LinkedHashMap<>(locales.get(LocaleLoader.ENGLISH_SUFFIX));

        final Map<String, String> writesADerivedName = new LinkedHashMap<>(english);
        writesADerivedName.put("mcmmo.skill.mining", "Mining");
        assertThrows(IllegalStateException.class, () -> derive(locales, writesADerivedName, null));

        final Map<String, String> lacksAName = new LinkedHashMap<>(english);
        lacksAName.remove("Overhaul.Name.Mining");
        assertThrows(IllegalStateException.class, () -> derive(locales, lacksAName, null));

        final Map<String, String> badEnglish = new LinkedHashMap<>(english);
        badEnglish.put("mcmmo.advancement.rank.unlocked.title", "{0} Unlocked");
        assertThrows(IllegalStateException.class, () -> derive(locales, badEnglish, null));

        final Map<String, String> german = new LinkedHashMap<>(locales.get("de"));
        german.put("mcmmo.advancement.rank.unlocked.title", "{0} freigeschaltet");
        final ClientLangFiles.Result bad = derive(locales, english, german);
        assertFalse(bad.files().get("de_de").containsKey("mcmmo.advancement.rank.unlocked.title"));
        assertEquals(3, bad.rejected().stream().filter(r -> r.contains(" mcmmo.advancement.rank.unlocked.title "))
                .count(), "de_de, de_at, de_ch: " + bad.rejected());

        german.put("mcmmo.advancement.rank.unlocked.title", "%s freigeschaltet");
        final ClientLangFiles.Result good = derive(locales, english, german);
        assertEquals("%s freigeschaltet", good.files().get("de_at").get("mcmmo.advancement.rank.unlocked.title"));
    }

    private static ClientLangFiles.Result derive(Map<String, Map<String, String>> locales, Map<String, String> english,
            Map<String, String> german) throws IOException {
        return ClientLangFiles.derive(ClientLangFiles.screenEnglish(), suffix -> {
            if (suffix.equals(LocaleLoader.ENGLISH_SUFFIX)) {
                return english;
            }
            return german != null && suffix.equals("de") ? german : locales.get(suffix);
        }, ClientLangFiles.clientCodes(), McLocale.SHIPPED);
    }
}
