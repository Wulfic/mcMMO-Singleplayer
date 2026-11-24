package com.gmail.nossr50.locale;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loads mcMMO's user-facing strings, in the language of the player who reads them (TODO.md §93).
 *
 * <p><b>Every lookup names its {@link McLocale}.</b> There is no locale-less form: a message for a player passes that
 * player's locale ({@code PlatformPlayer#locale}), and console / log output passes {@link McLocale#ENGLISH}, which a
 * ratchet test allowlists per file. A key missing from the player's language reads English; a key missing from English
 * reads {@code !key!} and logs.
 *
 * <p>Files are {@code locale_<suffix>.properties} beside this class, read as <b>strict UTF-8</b>: a mis-encoded file
 * logs and reads English instead of rendering mojibake. Never through {@link ResourceBundle#getBundle}, whose fallback
 * consults the JVM's default locale. No filesystem overrides and no {@code /mcreloadlocale} (singleplayer port).
 *
 * <p><b>Colour pipeline:</b> raw strings still carry legacy colour markup — simplified codes
 * ({@code &a}), mcMMO's own {@code [[COLOR]]} tokens, and {@code &#RRGGBB} hex. {@link #addColors}
 * normalises all of these to section-sign ({@code §}) codes, and {@link #getString} returns that
 * {@code §} string.
 *
 * <p>That string <em>is</em> mcMMO's message representation, all the way to the platform boundary:
 * rendering it into a vanilla {@code Text} happens inside {@code platform/} (see
 * {@code PlatformPlayer#sendMessage} and {@code platform.text.TextUtils}). Keeping the conversion
 * out of here is what makes this class — and every renderer and skill manager feeding it —
 * Minecraft-free, so none of them can carry a version-specific bug across Minecraft bands.
 */
public final class LocaleLoader {

    private static final Logger LOGGER = LoggerFactory.getLogger("mcMMO/Locale");
    private static final String RESOURCE_DIR = "/com/gmail/nossr50/locale/";
    static final String ENGLISH_SUFFIX = "en_US";

    /** Matches the {@code &#RRGGBB} hex colour form. */
    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");

    /**
     * Loaded files by suffix; a file that failed to load is cached as an empty bundle (logged once). Package-private so
     * a test can stand a synthetic file in for a language: once a language is translated in full (§93 L4 - L7), no
     * real file is left with a key to fall back on.
     */
    static final Map<String, ResourceBundle> bundles = new ConcurrentHashMap<>();

    private LocaleLoader() {
    }

    /**
     * Gets a formatted, colour-translated string in {@code locale}.
     *
     * @param locale the reader's language; {@link McLocale#ENGLISH} for the console and the log
     * @param key the locale key
     * @param messageArguments {@link MessageFormat} arguments, or {@code null} for none
     * @return the formatted string with legacy {@code §} colour codes applied
     */
    public static @NotNull String getString(@NotNull McLocale locale, @NotNull String key,
            Object... messageArguments) {
        return formatString(getRawString(locale, key), messageArguments);
    }

    /** Drops every loaded file, so the next lookup re-reads them. */
    public static void reload() {
        bundles.clear();
    }

    /** The unformatted text of {@code key} in {@code locale}: its chain, then English, then {@code !key!}. */
    static @NotNull String getRawString(@NotNull McLocale locale, @NotNull String key) {
        for (String suffix : locale.chain()) {
            final String text = lookup(bundle(suffix), key);
            if (text != null) {
                return text;
            }
        }
        final String english = lookup(bundle(ENGLISH_SUFFIX), key);
        if (english != null) {
            return english;
        }
        if (!key.contains("Guides")) {
            LOGGER.warn("Could not find locale string: {}", key);
        }
        return '!' + key + '!';
    }

    private static @Nullable String lookup(@NotNull ResourceBundle bundle, @NotNull String key) {
        try {
            return bundle.getString(key);
        } catch (MissingResourceException e) {
            return null;
        }
    }

    private static @NotNull ResourceBundle bundle(@NotNull String suffix) {
        return bundles.computeIfAbsent(suffix, LocaleLoader::load);
    }

    private static @NotNull ResourceBundle load(@NotNull String suffix) {
        final String path = RESOURCE_DIR + "locale_" + suffix + ".properties";
        final InputStream in = LocaleLoader.class.getResourceAsStream(path);
        if (in == null) {
            LOGGER.error("Locale file {} is missing from the jar; its language reads English.", path);
            return empty();
        }
        try (Reader reader = strictUtf8(in)) {
            return new PropertyResourceBundle(reader);
        } catch (IOException | IllegalArgumentException e) {
            LOGGER.error("Locale file {} could not be read as UTF-8 properties; its language reads English.", path, e);
            return empty();
        }
    }

    /** A reader that throws on a malformed byte sequence instead of substituting U+FFFD. */
    static @NotNull Reader strictUtf8(@NotNull InputStream in) {
        return new InputStreamReader(in, StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT));
    }

    private static @NotNull ResourceBundle empty() {
        try {
            return new PropertyResourceBundle(Reader.nullReader());
        } catch (IOException e) {
            throw new IllegalStateException("an empty reader failed to read", e);
        }
    }

    /**
     * Applies {@link MessageFormat} substitution (only when there are arguments) then colour translation. With none,
     * the text is not a pattern: {@code getString(locale, key)} passes an empty array, and a translation with a stray
     * brace must read as written, not throw.
     */
    public static @NotNull String formatString(@NotNull String string, Object... messageArguments) {
        if (messageArguments != null && messageArguments.length > 0) {
            // Locale.US in every language, deliberately (TODO.md §93 L1): numbers format as they always have, and
            // agree with the stats renderers' own pre-formatted decimals.
            final MessageFormat formatter = new MessageFormat("", Locale.US);
            formatter.applyPattern(string.replace("'", "''"));
            string = formatter.format(messageArguments);
        }
        return addColors(string);
    }

    /**
     * Normalises every colour form mcMMO understands — {@code &#RRGGBB} hex, {@code [[COLOR]]}
     * tokens, and simplified {@code &} codes — into section-sign ({@code §}) codes.
     */
    public static @NotNull String addColors(@NotNull String input) {
        input = translateHexColorCodes(input);

        // mcMMO's own [[COLOR]] tokens.
        input = input.replace("[[BLACK]]", "§0");
        input = input.replace("[[DARK_BLUE]]", "§1");
        input = input.replace("[[DARK_GREEN]]", "§2");
        input = input.replace("[[DARK_AQUA]]", "§3");
        input = input.replace("[[DARK_RED]]", "§4");
        input = input.replace("[[DARK_PURPLE]]", "§5");
        input = input.replace("[[GOLD]]", "§6");
        input = input.replace("[[GRAY]]", "§7");
        input = input.replace("[[DARK_GRAY]]", "§8");
        input = input.replace("[[BLUE]]", "§9");
        input = input.replace("[[GREEN]]", "§a");
        input = input.replace("[[AQUA]]", "§b");
        input = input.replace("[[RED]]", "§c");
        input = input.replace("[[LIGHT_PURPLE]]", "§d");
        input = input.replace("[[YELLOW]]", "§e");
        input = input.replace("[[WHITE]]", "§f");
        input = input.replace("[[BOLD]]", "§l");
        input = input.replace("[[UNDERLINE]]", "§n");
        input = input.replace("[[ITALIC]]", "§o");
        input = input.replace("[[STRIKE]]", "§m");
        input = input.replace("[[MAGIC]]", "§k");
        input = input.replace("[[RESET]]", "§r");

        // Simplified &-codes. Only translate the recognised set so stray ampersands survive.
        input = input.replaceAll("&([0-9a-fk-or])", "§$1");
        // Legacy quirk: mcMMO used "&?" for the obfuscated/magic code.
        input = input.replace("&?", "§k");

        return input;
    }

    /**
     * Translates {@code &#RRGGBB} hex codes into the {@code §x§R§R§G§G§B§B} section form that
     * {@code platform.text.TextUtils} understands.
     */
    public static @NotNull String translateHexColorCodes(@NotNull String messageWithHex) {
        final Matcher matcher = HEX_PATTERN.matcher(messageWithHex);
        final StringBuilder buffer = new StringBuilder(messageWithHex.length() + 4 * 8);
        while (matcher.find()) {
            final String group = matcher.group(1);
            final String hexEquivalent = "§x"
                    + "§" + group.charAt(0) + "§" + group.charAt(1)
                    + "§" + group.charAt(2) + "§" + group.charAt(3)
                    + "§" + group.charAt(4) + "§" + group.charAt(5);
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(hexEquivalent));
        }
        return matcher.appendTail(buffer).toString();
    }
}
