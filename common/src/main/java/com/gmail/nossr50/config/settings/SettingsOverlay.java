package com.gmail.nossr50.config.settings;

import com.gmail.nossr50.config.YamlConfiguration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The values {@code settings.toml} holds for the menu settings, keyed the way the YAML configs address them:
 * {@code file → path → value}, with every mirror path expanded (TODO.md 85.R-am, M4 design point 2).
 *
 * <p>Taken once per world session by {@code ConfigBootstrap.loadAll} and applied by each
 * {@link com.gmail.nossr50.config.ConfigLoader} as its constructor's last step, into the in-memory YAML only.
 * Nothing here is ever written to a YAML file.
 *
 * <p>It reaches the loaders through {@link #install}, not a constructor parameter, so the dozen
 * {@code ConfigLoader} subclasses keep their signatures (a stated deviation from M4, TODO.md 85.R-am M25 C3). No
 * overlay installed means none applies: every unit test that builds a config on its own, and any caller outside
 * {@code loadAll}, reads the YAML exactly as before.
 */
public final class SettingsOverlay {

    private static final Logger LOGGER = LoggerFactory.getLogger("mcMMO/Settings");

    /** Files whose TOML-owned keys were already listed this game session (the INFO line is once, not per world). */
    private static final Set<String> ANNOUNCED = ConcurrentHashMap.newKeySet();

    private static volatile @Nullable SettingsOverlay installed;

    private final Map<String, Map<String, Object>> byFile;

    SettingsOverlay(@NotNull Map<String, Map<String, Object>> byFile) {
        final Map<String, Map<String, Object>> copy = new LinkedHashMap<>();
        byFile.forEach((file, paths) -> copy.put(file, Map.copyOf(paths)));
        this.byFile = Map.copyOf(copy);
    }

    /** The overriding values for one YAML file; empty when the file has none. */
    public @NotNull Map<String, Object> forFile(@NotNull String fileName) {
        return byFile.getOrDefault(fileName, Map.of());
    }

    /** Every file this overlay touches, for the session's log line. */
    public @NotNull Map<String, Map<String, Object>> byFile() {
        return byFile;
    }

    /**
     * Write this overlay's values for {@code fileName} into {@code config}, in memory only.
     *
     * <p>Logs once per game session per file which keys {@code settings.toml} owns (INFO), and every load a key whose
     * YAML value differs (WARN), because a player who hand-edits that YAML key sees nothing change otherwise.
     *
     * @return the paths whose YAML value differed from the TOML, in the order they were applied
     */
    public @NotNull List<String> applyTo(@NotNull String fileName, @NotNull YamlConfiguration config) {
        final Map<String, Object> values = forFile(fileName);
        if (values.isEmpty()) {
            return List.of();
        }
        if (ANNOUNCED.add(fileName)) {
            LOGGER.info("{}: {} keys are set in config/{}; their values in {} are ignored: {}", fileName,
                    values.size(), McMMOSettingsSpec.FILE_NAME, fileName, values.keySet());
        }
        final List<String> differing = new ArrayList<>();
        values.forEach((path, value) -> {
            final Object yaml = config.get(path);
            if (yaml != null && !sameValue(yaml, value)) {
                differing.add(path);
                LOGGER.warn("{}: {} is {} here but {} in config/{}; the TOML value is used and {} is left as it is",
                        fileName, path, yaml, value, McMMOSettingsSpec.FILE_NAME, fileName);
            }
            config.set(path, value);
        });
        return differing;
    }

    /** YAML reads {@code 1} for a double key written as {@code 1}; a number is compared by value, not by box. */
    private static boolean sameValue(@NotNull Object yaml, @NotNull Object toml) {
        if (yaml instanceof Number a && toml instanceof Number b) {
            return Double.compare(a.doubleValue(), b.doubleValue()) == 0;
        }
        return yaml.equals(toml);
    }

    /** Make {@code overlay} the one the next configs apply. {@code ConfigBootstrap.loadAll} pairs it with {@link #clear}. */
    public static void install(@NotNull SettingsOverlay overlay) {
        installed = overlay;
    }

    public static void clear() {
        installed = null;
    }

    /** The overlay being applied right now, or {@code null} outside {@code ConfigBootstrap.loadAll}. */
    public static @Nullable SettingsOverlay installed() {
        return installed;
    }
}
