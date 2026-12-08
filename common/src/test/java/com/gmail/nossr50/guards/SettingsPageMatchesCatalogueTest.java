package com.gmail.nossr50.guards;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gmail.nossr50.mc.client.settings.ConfigSetting;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import com.gmail.nossr50.util.NodePaths;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Holds {@code wiki/Settings.md} to the settings catalogue ({@link McMMOSettings}), the one list the settings screen and
 * {@code settings.toml} are built from (TODO.md §102). A player reads that page to find a setting and its default, and
 * the CurseForge question behind §102 came from a player editing a key the 2.0 jars no longer read. So: every setting
 * is on the page; every key the page names exists; a single-setting row states the screen's label, the default and the
 * range; and the per-skill rows' shared defaults, stated once in prose, are what the catalogue holds.
 */
class SettingsPageMatchesCatalogueTest {

    private static final Path PAGE = NodePaths.repo("wiki", "Settings.md");

    /** A backticked lower-case key with at least one underscore: the shape of every {@code settings.toml} key. */
    private static final Pattern KEY = Pattern.compile("`([a-z][a-z0-9]*(?:_[a-z0-9]+)+)`");

    /** Screen sections the page lists one row per setting; the other three share the per-skill table. */
    private static final Set<String> PER_SKILL = Set.of("Skills", "XP Multipliers", "Skill Level Caps");

    @Test
    void thePageMatchesTheCatalogue() {
        final List<String> found = mismatches(read(PAGE));
        assertTrue(found.isEmpty(), () -> PAGE + " disagrees with McMMOSettings:\n  " + String.join("\n  ", found)
                + "\nThe page is what players read to change a setting; update it in the commit that changes the catalogue.");
    }

    @Test
    void aWrongDefaultIsReported() {
        final String page = read(PAGE);
        final String row = "| **Fishing: Over-Fish Limit** |";
        assertTrue(page.contains(row), "the over-fish row moved; re-point this self-test");
        final String mutated = page.replaceFirst("(\\| \\*\\*Fishing: Over-Fish Limit\\*\\* \\|[^\\n]*?\\|) 10 \\|",
                "$1 99 |");
        assertFalse(mutated.equals(page), "the mutation changed nothing; this test proves nothing");
        assertTrue(newFindings(mutated, page).stream().anyMatch(f -> f.contains("fishing_exploit_fix_options_over_fish_limit")),
                "a wrong default went unreported");
    }

    @Test
    void aMissingSettingIsReported() {
        final String page = read(PAGE);
        final String mutated = page.replace("`exploit_fix_fishing`", "`gone`");
        assertFalse(mutated.equals(page), "the mutation changed nothing; this test proves nothing");
        assertTrue(newFindings(mutated, page).stream().anyMatch(f -> f.contains("exploit_fix_fishing")),
                "a setting dropped from the page went unreported");
    }

    @Test
    void aKeyTheCatalogueDoesNotHaveIsReported() {
        final String page = read(PAGE);
        final String mutated = page + "\nSet `exploit_fix_overfishing` instead.\n";
        assertTrue(newFindings(mutated, page).stream().anyMatch(f -> f.contains("exploit_fix_overfishing")),
                "a stale key on the page went unreported");
    }

    @Test
    void aWrongSharedPerSkillDefaultIsReported() {
        final String page = read(PAGE);
        final String sentence = "(default: **0**, allowed **0 – 100000**)";
        assertTrue(page.contains(sentence), "the level-cap sentence moved; re-point this self-test");
        assertFalse(newFindings(page.replace(sentence, "(default: **50**, allowed **0 – 100000**)"), page).isEmpty(),
                "a wrong shared level-cap default went unreported");
    }

    @Test
    void anEmptyPageIsRefusedNotPassed() {
        assertFalse(mismatches("# Settings\n").isEmpty(), "an empty page passed: the guard checks nothing");
    }

    private static List<String> newFindings(String mutated, String baseline) {
        final List<String> found = new ArrayList<>(mismatches(mutated));
        found.removeAll(mismatches(baseline));
        return found;
    }

    /** Every disagreement between the page and the catalogue; empty means the page is right. */
    static List<String> mismatches(String page) {
        final List<String> out = new ArrayList<>();
        final String text = page.replace("\r", "");
        final Set<String> ids = McMMOSettings.all().stream().map(ConfigSetting::id).collect(Collectors.toSet());

        final Set<String> named = new java.util.HashSet<>();
        final Matcher m = KEY.matcher(text);
        while (m.find()) {
            named.add(m.group(1));
        }
        for (String key : named) {
            if (!ids.contains(key)) {
                out.add("the page names `" + key + "`, which is not a settings.toml key");
            }
        }
        for (ConfigSetting s : McMMOSettings.all()) {
            if (!named.contains(s.id())) {
                out.add("`" + s.id() + "` (" + s.label() + ") is not on the page");
            }
        }

        final List<String> lines = List.of(text.split("\n"));
        for (String category : McMMOSettings.categories()) {
            if (PER_SKILL.contains(category)) {
                continue;
            }
            if (!lines.contains("### " + category)) {
                out.add("no `### " + category + "` heading for that screen section");
            }
            for (ConfigSetting s : McMMOSettings.byCategory(category)) {
                final String row = rowFor(lines, s.id());
                if (row == null) {
                    continue; // reported above, unless the key sits outside a table
                }
                if (!row.contains("**" + s.label() + "**")) {
                    out.add("`" + s.id() + "`'s row does not show its on-screen name **" + s.label() + "**");
                }
                if (!row.contains("| " + value(s.kind(), s.def()) + " |")) {
                    out.add("`" + s.id() + "`'s row does not give its default " + value(s.kind(), s.def()));
                }
                if (s.kind() != ConfigSetting.Kind.BOOLEAN && !s.id().startsWith("cooldown_")
                        && !row.contains(range(s))) {
                    out.add("`" + s.id() + "`'s row does not give its range " + range(s));
                }
            }
        }
        for (ConfigSetting s : McMMOSettings.all()) {
            if (s.id().startsWith("cooldown_") && !text.contains("Allowed: " + range(s) + ".")) {
                out.add("`" + s.id() + "`'s range " + range(s) + " is not the cooldowns' stated range");
            }
        }

        perSkillDefaults(out, text, "_enabled", "**On / off** (default: **on**)");
        perSkillDefaults(out, text, "_xp_bar", "**XP bar** (default: **on**)");
        perSkillDefaults(out, text, "xp_multiplier_", null);
        perSkillDefaults(out, text, "level_cap_", null);
        return out;
    }

    /** The per-skill table's settings share one default and range, which the page states once in prose. */
    private static void perSkillDefaults(List<String> out, String text, String marker, String fixedSentence) {
        for (ConfigSetting s : McMMOSettings.all()) {
            if (!PER_SKILL.contains(s.category()) || !s.id().contains(marker)) {
                continue;
            }
            final String sentence = fixedSentence != null
                    ? (s.kind() == ConfigSetting.Kind.BOOLEAN && (Boolean) s.def() ? fixedSentence : "<default off>")
                    : "(default: **" + value(s.kind(), s.def()) + "**, allowed **" + range(s) + "**)";
            if (!text.contains(sentence)) {
                out.add("`" + s.id() + "`: the page's shared per-skill sentence `" + sentence + "` is missing or wrong");
            }
        }
    }

    /** The one table row naming {@code id}, or {@code null}. */
    private static String rowFor(List<String> lines, String id) {
        for (String line : lines) {
            if (line.startsWith("|") && line.contains("`" + id + "`")) {
                return line;
            }
        }
        return null;
    }

    /** A value as the page writes it: On / Off, a whole number, or a decimal without a trailing {@code .0}. */
    private static String value(ConfigSetting.Kind kind, Object def) {
        return switch (kind) {
            case BOOLEAN -> (Boolean) def ? "On" : "Off";
            case INT -> String.valueOf(def);
            case DOUBLE -> trim((Double) def);
        };
    }

    private static String range(ConfigSetting s) {
        if (s.kind() == ConfigSetting.Kind.INT) {
            return s.min().intValue() + " – " + s.max().intValue();
        }
        return trim(s.min()) + " – " + trim(s.max());
    }

    private static String trim(Double d) {
        final String text = String.valueOf(d);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("could not read " + file.toAbsolutePath()
                    + " -- this guard reads the shipped wiki, so its absence is a finding", e);
        }
    }
}
