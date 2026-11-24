package com.gmail.nossr50.locale;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The language one message is resolved in: an ordered chain of shipped locale files, consulted per key before English
 * (TODO.md §93). Minecraft-free.
 *
 * <p>Built from a language code by {@link #of}, which takes Minecraft's client codes ({@code de_de}, {@code pt_br}), the
 * locale files' own suffixes ({@code de}, {@code pt_BR}) and {@code config.yml}'s {@code General.Locale} alike. The code
 * comes from the client in multiplayer, so it is untrusted: anything that is not a plain language code resolves to
 * English. Resolution never consults the JVM's default locale ({@link java.util.ResourceBundle}'s own fallback does,
 * which is why this class exists).
 *
 * <p>Tiers, first match wins: the exact file (case-insensitive) → an explicit alias for a region whose language ships
 * two files → the language-only file ({@code de_at} → {@code de}) → the only file of that language ({@code pt_pt} →
 * {@code pt_BR}) → English. Instances are interned by their resolved chain, which the shipped set bounds, so a client
 * cycling through language codes cannot grow a map.
 */
public final class McLocale {

    private static final Logger LOGGER = LoggerFactory.getLogger("mcMMO/Locale");

    /**
     * Every locale file shipped besides English, by file suffix ({@code locale_<suffix>.properties}). A test asserts
     * this equals the files on the classpath, both ways: a file missing here is unreachable, an entry with no file is a
     * language that silently reads English.
     */
    static final List<String> SHIPPED = List.of("cs_CZ", "cy", "da", "de", "es", "fi", "fr", "hu_HU", "it", "ja_JP",
            "ko", "lt_LT", "nl", "pl", "pt_BR", "ru", "sv", "th_TH", "zh_CN", "zh_TW");

    /** Regions whose language ships more than one file, so tier 4 cannot choose: the file each one reads. */
    static final Map<String, String> ALIASES = Map.of("zh_hk", "zh_TW", "zh_mo", "zh_TW");

    /** {@code General.Locale}'s value for "each player's own client language". */
    public static final String AUTO = "auto";

    /**
     * Language (2 to 8 letters, BCP 47's bound), then an optional region / variant: what Minecraft sends ({@code en_us},
     * {@code lol_us}, and the region-less {@code esan} and {@code enws}).
     */
    private static final Pattern CODE = Pattern.compile("[a-z]{2,8}(_[a-z0-9]{2,8})?");

    /** At most this many distinct rejected codes are logged, so a client cannot flood the log. */
    private static final int MAX_LOGGED_REJECTIONS = 32;

    public static final McLocale ENGLISH = new McLocale(List.of());

    private static final Map<List<String>, McLocale> INTERNED = new ConcurrentHashMap<>();
    private static final Set<String> LOGGED_REJECTIONS = ConcurrentHashMap.newKeySet();

    static {
        INTERNED.put(ENGLISH.chain, ENGLISH);
    }

    private final List<String> chain;

    private McLocale(List<String> chain) {
        this.chain = List.copyOf(chain);
    }

    /** The shipped file suffixes this locale consults, in order, before English. Empty for English. */
    public @NotNull List<String> chain() {
        return chain;
    }

    /**
     * The locale for a message to a player whose client reports {@code clientLanguage}, under {@code config.yml}'s
     * {@code General.Locale} {@code setting}: {@link #AUTO} (or blank) follows the client, anything else forces that
     * language for everyone.
     */
    public static @NotNull McLocale resolve(@Nullable String clientLanguage, @Nullable String setting) {
        if (setting == null || setting.isBlank() || AUTO.equalsIgnoreCase(setting.trim())) {
            return of(clientLanguage);
        }
        return of(setting);
    }

    /** The locale a language code reads in; English for {@code null}, garbage, or a language no file covers. */
    public static @NotNull McLocale of(@Nullable String code) {
        final List<String> chain = chainFor(code, SHIPPED);
        return chain.isEmpty() ? ENGLISH : INTERNED.computeIfAbsent(chain, McLocale::new);
    }

    /**
     * The files {@code code} consults before English, against a {@code shipped} set (a parameter so a test can prove
     * the tiers a one-language build never reaches).
     */
    static @NotNull List<String> chainFor(@Nullable String code, @NotNull List<String> shipped) {
        if (code == null) {
            return List.of();
        }
        final String normalised = code.trim().toLowerCase(Locale.ROOT);
        if (!wellFormed(normalised)) {
            if (LOGGED_REJECTIONS.size() < MAX_LOGGED_REJECTIONS && LOGGED_REJECTIONS.add(normalised)) {
                LOGGER.warn("Language code \"{}\" is not a language code; messages for it read in English.",
                        code.length() > 32 ? code.substring(0, 32) + "..." : code);
            }
            return List.of();
        }
        final String file = fileFor(normalised, shipped);
        if (file == null) {
            return List.of();
        }
        // A region file falls back to its language-only file before English: pt_BR misses a key, pt has it.
        final String languageFile = shipped(language(file.toLowerCase(Locale.ROOT)), shipped);
        return languageFile == null || languageFile.equals(file) ? List.of(file) : List.of(file, languageFile);
    }

    /** Whether {@code normalised} has the shape of a language code; anything else reads English, logged once. */
    static boolean wellFormed(@NotNull String normalised) {
        return CODE.matcher(normalised).matches();
    }

    /** The shipped file a normalised code reads first, or {@code null} for English. */
    static @Nullable String fileFor(@NotNull String normalised, @NotNull List<String> shipped) {
        final String exact = shipped(normalised, shipped);
        if (exact != null) {
            return exact;
        }
        final String alias = ALIASES.get(normalised);
        if (alias != null) {
            final String aliased = shipped(alias, shipped);
            if (aliased != null) {
                return aliased;
            }
        }
        final String language = language(normalised);
        final String languageOnly = shipped(language, shipped);
        if (languageOnly != null) {
            return languageOnly;
        }
        String only = null;
        for (String suffix : shipped) {
            if (language(suffix.toLowerCase(Locale.ROOT)).equals(language)) {
                if (only != null) {
                    // Two regions of this language ship and no alias chose: English, never a guess.
                    return null;
                }
                only = suffix;
            }
        }
        return only;
    }

    private static @Nullable String shipped(@NotNull String code, @NotNull List<String> shipped) {
        for (String suffix : shipped) {
            if (suffix.equalsIgnoreCase(code)) {
                return suffix;
            }
        }
        return null;
    }

    private static @NotNull String language(@NotNull String code) {
        final int underscore = code.indexOf('_');
        return underscore < 0 ? code : code.substring(0, underscore);
    }

    @Override
    public String toString() {
        return chain.isEmpty() ? "McLocale[en_US]" : "McLocale" + chain;
    }
}
