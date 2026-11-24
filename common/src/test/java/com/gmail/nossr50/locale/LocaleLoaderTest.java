package com.gmail.nossr50.locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.util.PropertyResourceBundle;
import org.junit.jupiter.api.Test;

/**
 * MC-free coverage of the {@link LocaleLoader} string + colour pipeline, and its per-key language fallback
 * (TODO.md §93 L1).
 *
 * <p>{@link LocaleLoader} is Minecraft-free by design (Phase 2): it produces legacy section-coded
 * ({@code §}) strings and stops there. Rendering those to a vanilla {@code Text} belongs to
 * {@code platform.text.TextUtils}, which is covered by its own test.
 */
class LocaleLoaderTest {

    @Test
    void resolvesKnownKeyFromBundle() {
        // "JSON.Rank=Rank" is a stable, colour-free entry in locale_en_US.properties.
        assertEquals("Rank", LocaleLoader.getString(McLocale.ENGLISH, "JSON.Rank"));
    }

    @Test
    void missingKeyIsReturnedBangWrapped() {
        assertEquals("!This.Key.Does.Not.Exist!",
                LocaleLoader.getString(McLocale.ENGLISH, "This.Key.Does.Not.Exist"));
    }

    @Test
    void aGermanReaderGetsGermanFromTheShippedFile() {
        final McLocale german = McLocale.of("de_de");
        // Imported from upstream at the pinned commit (locale_de.properties).
        assertEquals("Hinweise", LocaleLoader.getString(german, "JSON.Hover.Tips"));
        assertEquals("Tips", LocaleLoader.getString(McLocale.ENGLISH, "JSON.Hover.Tips"));
        assertEquals("!This.Key.Does.Not.Exist!", LocaleLoader.getString(german, "This.Key.Does.Not.Exist"));
    }

    @Test
    void aKeyMissingFromTheReadersLanguageReadsEnglishNeverTheKey() throws IOException {
        // A synthetic German file holding one key: the shipped one is translated in full (§93 L4), so it has no key
        // left to fall back on.
        LocaleLoader.bundles.put("de", new PropertyResourceBundle(new StringReader("JSON.Hover.Tips=Hinweise\n")));
        try {
            final McLocale german = McLocale.of("de_de");
            assertEquals("Hinweise", LocaleLoader.getString(german, "JSON.Hover.Tips"));
            assertEquals("Rank", LocaleLoader.getString(german, "JSON.Rank"));
            assertEquals("!This.Key.Does.Not.Exist!", LocaleLoader.getString(german, "This.Key.Does.Not.Exist"));
        } finally {
            LocaleLoader.reload();
        }
    }

    @Test
    void aRegionWithoutItsOwnFileReadsItsLanguage() {
        assertEquals(LocaleLoader.getString(McLocale.of("de_de"), "JSON.Hover.Tips"),
                LocaleLoader.getString(McLocale.of("de_at"), "JSON.Hover.Tips"));
    }

    @Test
    void aLookupWithNoArgumentsIsNotAMessageFormatPattern() {
        // No MessageFormat pass without arguments: a stray brace reads as written (MessageFormat would throw).
        assertEquals("a { b", LocaleLoader.formatString("a { b"));
        assertEquals("Target's mcMMO data has not loaded yet.",
                LocaleLoader.getString(McLocale.ENGLISH, "Commands.mcMMO.TargetNotLoaded"));
        // With arguments, a single quote in the text still reads as one (LocaleLoader doubles it for MessageFormat).
        assertEquals("'skills.mining_enabled' in config/mcmmo/settings.toml", LocaleLoader.getString(
                McLocale.ENGLISH, "Commands.mcMMO.Setting", "skills.mining_enabled", "config/mcmmo/settings.toml"));
    }

    @Test
    void ampersandCodesBecomeSectionCodes() {
        assertEquals("§aGreen §lBold", LocaleLoader.addColors("&aGreen &lBold"));
    }

    @Test
    void doubleBracketTokensBecomeSectionCodes() {
        assertEquals("§6Gold§r", LocaleLoader.addColors("[[GOLD]]Gold[[RESET]]"));
    }

    @Test
    void strayAmpersandSurvives() {
        // Only recognised codes are translated; "Tom & Jerry" must stay intact.
        assertEquals("Tom & Jerry", LocaleLoader.addColors("Tom & Jerry"));
    }

    @Test
    void hexCodesBecomeSectionHexForm() {
        assertEquals("§x§F§F§0§0§0§0Red", LocaleLoader.addColors("&#FF0000Red"));
    }

    @Test
    void messageFormatArgumentsAreSubstituted() {
        // Deliberately colour-free so we only assert the substitution behaviour.
        assertEquals("You gained 5 levels",
                LocaleLoader.formatString("You gained {0} levels", 5));
    }

    @Test
    void nullArgumentsSkipFormattingButStillColorize() {
        assertTrue(LocaleLoader.formatString("&aHi", (Object[]) null).equals("§aHi"));
    }
}
