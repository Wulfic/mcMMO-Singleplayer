package com.gmail.nossr50.config.settings;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.io.ParsingException;
import com.electronwill.nightconfig.core.io.WritingException;
import com.gmail.nossr50.loader.LoaderServices;
import com.gmail.nossr50.mc.client.settings.ConfigSetting;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * mcMMO's menu settings as one COMMON {@link ModConfigSpec}, {@code config/mcmmo/settings.toml} (TODO.md 85.R-am).
 *
 * <p>Built from {@link McMMOSettings#all()}, so the catalogue stays the one source of truth: one TOML section per
 * category ({@link McMMOSettings#sectionId}), one entry per row under its {@link ConfigSetting#id()}, the catalogue's
 * default and range, and {@code worldRestart()} on every entry, which is the old screen's "takes effect on the next
 * world load". The loader registers {@link #spec()} (NeoForge natively, Forge Config API Port elsewhere) and owns the
 * file; this class only reads and writes values through the spec's API, the same on every loader.
 */
public final class McMMOSettingsSpec {

    /** Relative to the game's config directory, beside mcMMO's YAML files. */
    public static final String FILE_NAME = "mcmmo/settings.toml";

    /** The prefix of every translation key the spec names: {@code <prefix><id>}, {@code <prefix><section>}. */
    public static final String TRANSLATION_PREFIX = "mcmmo.configuration.";

    private static final Logger LOGGER = LoggerFactory.getLogger("mcMMO/Settings");

    private final List<ConfigSetting> catalogue;
    private final ModConfigSpec spec;
    private final Map<ConfigSetting, ModConfigSpec.BooleanValue> booleans = new LinkedHashMap<>();
    private final Map<ConfigSetting, ModConfigSpec.IntValue> ints = new LinkedHashMap<>();
    private final Map<ConfigSetting, ModConfigSpec.DoubleValue> doubles = new LinkedHashMap<>();

    private static final class Holder {
        private static final McMMOSettingsSpec INSTANCE = new McMMOSettingsSpec(McMMOSettings.all());
    }

    /** The game's one spec, the one the loader registers. */
    public static @NotNull McMMOSettingsSpec get() {
        return Holder.INSTANCE;
    }

    public McMMOSettingsSpec(@NotNull List<ConfigSetting> catalogue) {
        this.catalogue = List.copyOf(catalogue);
        final Map<String, List<ConfigSetting>> byCategory = new LinkedHashMap<>();
        for (ConfigSetting setting : this.catalogue) {
            byCategory.computeIfAbsent(setting.category(), category -> new ArrayList<>()).add(setting);
        }
        final ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        byCategory.forEach((category, settings) -> {
            final String section = McMMOSettings.sectionId(category);
            builder.comment(category).translation(TRANSLATION_PREFIX + section).push(section);
            settings.forEach(setting -> define(builder, setting));
            builder.pop();
        });
        this.spec = builder.build();
    }

    private void define(@NotNull ModConfigSpec.Builder builder, @NotNull ConfigSetting setting) {
        if (setting.tooltip() == null) {
            builder.comment(setting.label());
        } else {
            builder.comment(setting.label(), setting.tooltip());
        }
        builder.translation(TRANSLATION_PREFIX + setting.id()).worldRestart();
        switch (setting.kind()) {
            case BOOLEAN -> booleans.put(setting, builder.define(setting.id(), setting.defBoolean()));
            case INT -> ints.put(setting, builder.defineInRange(setting.id(), setting.defInt(),
                    bound(setting.min(), Integer.MIN_VALUE), bound(setting.max(), Integer.MAX_VALUE)));
            case DOUBLE -> doubles.put(setting, builder.defineInRange(setting.id(), setting.defDouble(),
                    setting.min() == null ? Double.NEGATIVE_INFINITY : setting.min(),
                    setting.max() == null ? Double.POSITIVE_INFINITY : setting.max()));
        }
    }

    private static int bound(@Nullable Double value, int unbounded) {
        return value == null ? unbounded : value.intValue();
    }

    public @NotNull ModConfigSpec spec() {
        return spec;
    }

    public @NotNull List<ConfigSetting> catalogue() {
        return catalogue;
    }

    /**
     * The TOML's current value for {@code setting}, boxed to its kind. Only meaningful once the spec has loaded.
     *
     * <p>⚠️ {@code getRaw()}, never {@code get()}: {@code get()} on a {@code worldRestart()} value returns a CACHE that
     * only the loader's world-restart reset clears (measured, M25 C3: a value set after one read kept reading the old
     * one). mcMMO reads at world load, which IS that restart, so it must not depend on whether the loader's reset ran
     * before mcMMO's server-start handler.
     */
    public @NotNull Object value(@NotNull ConfigSetting setting) {
        return switch (setting.kind()) {
            case BOOLEAN -> require(booleans, setting).getRaw();
            case INT -> require(ints, setting).getRaw();
            case DOUBLE -> require(doubles, setting).getRaw();
        };
    }

    /** Stage {@code value} for {@code setting}; {@link ModConfigSpec#save()} writes it. */
    public void set(@NotNull ConfigSetting setting, @NotNull Object value) {
        switch (setting.kind()) {
            case BOOLEAN -> require(booleans, setting).set((Boolean) value);
            case INT -> require(ints, setting).set((Integer) value);
            case DOUBLE -> require(doubles, setting).set((Double) value);
        }
    }

    private static <V> @NotNull V require(@NotNull Map<ConfigSetting, V> values, @NotNull ConfigSetting setting) {
        final V value = values.get(setting);
        if (value == null) {
            throw new IllegalArgumentException(setting.id() + " is not a " + setting.kind() + " entry of this spec");
        }
        return value;
    }

    /**
     * The TOML's values as a YAML overlay, or {@code null} when the spec never loaded. The caller logs that case: the
     * game then runs on the player's YAML values, never on defaults (M4 design point 2).
     */
    public @Nullable SettingsOverlay snapshot() {
        if (!spec.isLoaded()) {
            return null;
        }
        final Map<String, Map<String, Object>> byFile = new LinkedHashMap<>();
        for (ConfigSetting setting : catalogue) {
            final Object value = value(setting);
            final Map<String, Object> paths = byFile.computeIfAbsent(setting.file(), file -> new LinkedHashMap<>());
            paths.put(setting.path(), value);
            setting.mirrors().forEach(mirror -> paths.put(mirror, value));
        }
        return new SettingsOverlay(byFile);
    }

    /** Hand the spec to the loader, once, at mod init (TODO.md 85.R-am, M24 point C). */
    public void register(@NotNull LoaderServices services) {
        services.registerCommonConfig(spec, FILE_NAME);
        LOGGER.info("config/{} registered with {}", FILE_NAME, services.name());
    }

    /**
     * Make {@code file} a correct TOML for {@code spec} before a loader opens it: create it with the defaults, or add
     * missing keys and fix wrong values, keeping every valid value. A correct file is not written at all.
     *
     * <p>Forge only (ForgeLoaderServices says why: FCAP's first-load correction races itself on Windows).
     *
     * <p>A file that is not valid TOML is copied to the next free {@code settings-N.toml.bak} and then rewritten with
     * the defaults, which is what Fabric, Quilt and NeoForge do themselves; Forge refuses to start on it instead
     * (measured, TODO.md 85.R-am ruling 12). Unlike those loaders, which rotate their backups and delete the oldest,
     * this never replaces or deletes a file. If the copy fails or does not match, nothing is written.
     *
     * @return whether the file was written
     */
    public static boolean writeCorrected(@NotNull ModConfigSpec spec, @NotNull Path file) {
        return writeCorrected(spec, file, Files::copy);
    }

    /** How a malformed file is copied to its backup: {@link Files#copy}, or a failing one in a test. */
    @FunctionalInterface
    interface BackupCopier {
        void copy(Path from, Path to) throws IOException;
    }

    static boolean writeCorrected(@NotNull ModConfigSpec spec, @NotNull Path file, @NotNull BackupCopier copier) {
        try {
            Files.createDirectories(file.getParent());
        } catch (IOException e) {
            LOGGER.error("config/{}: could not create {}; the loader will create the file itself", FILE_NAME,
                    file.getParent(), e);
            return false;
        }
        try (CommentedFileConfig config = CommentedFileConfig.builder(file).sync().build()) {
            try {
                config.load();
            } catch (ParsingException e) {
                if (!backUpMalformed(file, copier, e)) {
                    return false;
                }
                // The config is empty here: a failed load keeps nothing it read (measured on NightConfig 3.7.4, which
                // Forge ships, and 3.8.3 / 3.8.4), so every key below gets its default (ruling 13).
            }
            if (spec.isCorrect(config)) {
                return false;
            }
            spec.correct(config);
            config.save();
            LOGGER.info("config/{}: written with every key before the loader opens it", FILE_NAME);
            return true;
        } catch (WritingException e) {
            LOGGER.error("config/{}: could not write {}; the loader will open it as it is", FILE_NAME, file, e);
            return false;
        }
    }

    /** Copy a malformed {@code file} to the next free backup and check the copy. False = it must not be overwritten. */
    private static boolean backUpMalformed(Path file, BackupCopier copier, ParsingException cause) {
        final String stem = file.getFileName().toString().replaceFirst("\\.toml$", "");
        Path backup;
        int n = 1;
        do {
            backup = file.resolveSibling(stem + "-" + n++ + ".toml.bak");
        } while (Files.exists(backup));
        try {
            // Files.copy without REPLACE_EXISTING: a backup that appeared since the check above is never replaced.
            copier.copy(file, backup);
            if (Files.mismatch(file, backup) != -1L) {
                LOGGER.error("config/{}: {} is not valid TOML, and its backup {} does not match it; left as it is, so "
                        + "Forge will refuse to start until it is fixed or removed", FILE_NAME, file, backup);
                return false;
            }
        } catch (IOException e) {
            LOGGER.error("config/{}: {} is not valid TOML and could not be backed up to {}; left as it is, so Forge "
                    + "will refuse to start until it is fixed or removed", FILE_NAME, file, backup, e);
            return false;
        }
        LOGGER.warn("config/{}: {} is not valid TOML ({}); backed up to {}, now rewritten with the defaults",
                FILE_NAME, file, cause.getMessage(), backup);
        return true;
    }
}
