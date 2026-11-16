package com.gmail.nossr50.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;

/**
 * TODO.md §88.C C-D4: a bare YAML key means {@code minecraft:} only, so a player who wrote {@code Ruby_Ore} for
 * another mod's ore is WARNed with the spelling that works instead of getting a row that silently matches nothing.
 * The registry's answer is injected, so this runs without one.
 */
class ConfigIdSkipsBareKeyTest {

    private static final Function<String, List<String>> ONE_MOD_HAS_RUBY_ORE =
            path -> path.equals("ruby_ore") ? List.of("othermod:ruby_ore") : List.of();

    @Test
    void aBareKeyOnlyAModdedIdSpellsIsWarnedWithTheNamespacedSpelling() {
        final ConfigIdSkips skips = new ConfigIdSkips("experience.yml", ONE_MOD_HAS_RUBY_ORE);
        skips.recordMiss("Mining", "Ruby_Ore");

        assertEquals(Map.of("Mining: Ruby_Ore", List.of("othermod:ruby_ore")), skips.bareKeysNamingModdedIds());
        assertEquals(1, skips.count(), "it is still a skipped row in the summary");

        final Logger logger = mock(Logger.class);
        skips.logSummary(logger);
        verify(logger).warn(anyString(), eq("experience.yml"), eq("Mining: Ruby_Ore"), eq("\"othermod:ruby_ore\""));
    }

    @Test
    void aMissThatNoModdedIdSpellsIsOnlySummarised() {
        final ConfigIdSkips skips = new ConfigIdSkips("experience.yml", ONE_MOD_HAS_RUBY_ORE);
        skips.recordMiss("Mining", "Copper_Sword");

        assertTrue(skips.bareKeysNamingModdedIds().isEmpty());
        final Logger logger = mock(Logger.class);
        skips.logSummary(logger);
        verify(logger, never()).warn(anyString(), any(Object[].class));
        verify(logger).info(anyString(), any(Object[].class));
    }

    @Test
    void aNamespacedMissIsNotReadAsABareKey() {
        // "othermod:ruby_ore" missing is a mod not installed, not a spelling mistake: no suggestion, and the
        // matcher is never even asked (it would be asked for "othermod:ruby_ore" as a path).
        final ConfigIdSkips skips = new ConfigIdSkips("experience.yml", path -> {
            throw new AssertionError("asked about a namespaced key: " + path);
        });
        skips.recordMiss("Mining", "othermod:ruby_ore");
        assertTrue(skips.bareKeysNamingModdedIds().isEmpty());
        assertEquals(1, skips.count());
    }
}
