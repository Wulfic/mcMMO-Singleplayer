package com.gmail.nossr50.config;

import com.gmail.nossr50.config.settings.SettingsOverlay;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Base class for mcMMO's file-backed configs, replacing the Bukkit {@code BukkitConfig} base.
 *
 * <p>Behaviour is preserved from the plugin: on construction it loads the bundled default copy
 * (from the jar, i.e. the classpath root) and the on-disk user copy, writing the defaults out if
 * the user file is missing, then back-filling any keys the user file is missing so configs stay
 * forward-compatible when new options are added.
 *
 * <p><b>Writes keep the documentation</b> (TODO.md §90.C, ruling 10). A missing file is written as the shipped
 * resource, byte for byte, so a new install gets every comment. A back-fill re-saves the player's file with the
 * player's own comments, and the new keys arrive with the shipped file's comments. Both writes replace the file
 * whole or not at all ({@link AtomicWrite}). Subclasses read their typed values by calling
 * {@link #loadKeys()} themselves (matching the legacy contract, which does not call it in the
 * constructor).
 *
 * <p>The data folder is injected rather than pulled from a global, so the whole load/merge flow is
 * unit-testable against a temp directory with no Fabric/Minecraft bootstrap.
 */
public abstract class ConfigLoader {

    protected static final Logger LOGGER = LoggerFactory.getLogger("mcMMO/Config");

    protected final @NotNull String fileName;
    protected final @NotNull Path dataFolder;
    protected @NotNull YamlConfiguration defaultConfig;
    protected @NotNull YamlConfiguration config;

    protected ConfigLoader(@NotNull String fileName, @NotNull Path dataFolder) {
        this.fileName = fileName;
        this.dataFolder = dataFolder;
        this.defaultConfig = loadDefaults();
        this.config = initConfig();
        copyMissingDefaults();
        // ⚠️ LAST, after every save above (TODO.md 85.R-am): settings.toml's values go into the in-memory config only.
        // Moved earlier, a save would write the TOML's values into the player's YAML.
        applySettingsOverlay();
    }

    /** The menu settings {@code settings.toml} owns, when {@code ConfigBootstrap.loadAll} installed them. */
    private void applySettingsOverlay() {
        final SettingsOverlay overlay = SettingsOverlay.installed();
        if (overlay != null) {
            overlay.applyTo(fileName, config);
        }
    }

    /** The bundled default config's bytes, from the jar's classpath root; {@code null} when it cannot be read. */
    private byte @Nullable [] shippedBytes() {
        final InputStream in = ConfigLoader.class.getResourceAsStream("/" + fileName);
        if (in == null) {
            LOGGER.error("Missing bundled default config resource: {}", fileName);
            return null;
        }
        try (InputStream stream = in) {
            return stream.readAllBytes();
        } catch (IOException e) {
            LOGGER.error("Failed to read bundled default config: {}", fileName, e);
            return null;
        }
    }

    /** The bundled default config shipped inside the jar at the classpath root. */
    private @NotNull YamlConfiguration loadDefaults() {
        final byte[] shipped = shippedBytes();
        if (shipped == null) {
            return YamlConfiguration.empty();
        }
        try {
            return YamlConfiguration.loadConfiguration(new ByteArrayInputStream(shipped));
        } catch (IOException e) {
            LOGGER.error("Failed to read bundled default config: {}", fileName, e);
            return YamlConfiguration.empty();
        }
    }

    /**
     * Loads the user config from disk, first writing the shipped file out if it does not exist. The shipped file is
     * copied, never re-dumped from the parsed defaults: a re-dump keeps the data and loses every comment.
     */
    private @NotNull YamlConfiguration initConfig() {
        final Path configFile = getFile();
        try {
            if (!Files.exists(configFile)) {
                final byte[] shipped = shippedBytes();
                if (shipped != null) {
                    LOGGER.info("Config {} not found, writing the shipped file to disk.", fileName);
                    AtomicWrite.write(configFile, out -> out.write(shipped));
                }
            }
            return YamlConfiguration.loadConfiguration(configFile);
        } catch (IOException e) {
            LOGGER.error("Failed to load config file: {}", fileName, e);
            return YamlConfiguration.empty();
        }
    }

    /** Back-fills any leaf keys present in the defaults but missing from the user config. */
    private void copyMissingDefaults() {
        boolean updated = false;
        for (String key : defaultConfig.getKeys(true)) {
            final Object defaultValue = defaultConfig.get(key);
            // Skip section nodes: writing a missing leaf recreates its parent sections anyway,
            // and this avoids aliasing the defaults' nested maps into the live config.
            if (defaultValue instanceof java.util.Map<?, ?>) {
                continue;
            }
            if (!config.contains(key)) {
                config.set(key, defaultValue);
                updated = true;
            }
        }
        if (updated) {
            try {
                // The defaults' tree is the comment fallback: a back-filled key arrives documented.
                config.save(getFile(), defaultConfig);
            } catch (IOException e) {
                LOGGER.error("Failed to save merged defaults into config {}; the file on disk is unchanged", fileName,
                        e);
            }
        }
    }

    /** The on-disk location of this config. */
    public @NotNull Path getFile() {
        return dataFolder.resolve(fileName);
    }

    /** Reads this config's typed values into the subclass's fields. */
    protected abstract void loadKeys();
}
