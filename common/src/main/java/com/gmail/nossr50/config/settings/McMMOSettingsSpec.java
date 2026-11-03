package com.gmail.nossr50.config.settings;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.io.ParsingException;
import com.electronwill.nightconfig.core.io.WritingException;
import com.gmail.nossr50.config.ConfigRetunes;
import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.loader.LoaderServices;
import com.gmail.nossr50.mc.client.settings.ConfigSetting;
import com.gmail.nossr50.mc.client.settings.McMMOSettings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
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
 *
 * <p><b>The seed</b> (M24 design point B): when the TOML did not exist at mod init ({@link #markFresh}), the first
 * {@link #ensureSeeded} after the spec loads copies each row's value from the player's YAML, once per game session. It
 * runs before a config screen is built and before a world's configs load, whichever comes first, so a player who
 * opens the screen at the title menu sees their own values, and a world loaded after that does not overwrite their
 * edits. A TOML that already existed is never touched by it, and no YAML is ever written.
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

    private boolean fresh;
    private boolean seedDone;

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

    /**
     * Hand the spec to the loader, once, at mod init (TODO.md 85.R-am, M24 point C). Whether settings.toml exists is
     * read FIRST: the loader creates the file with defaults as it registers it, and after that a new install could no
     * longer be told from an existing one, so the seed would never run.
     */
    public void register(@NotNull LoaderServices services) {
        markFresh(!Files.exists(services.configDir().resolve(FILE_NAME)));
        services.registerCommonConfig(spec, FILE_NAME);
        LOGGER.info("config/{} registered with {} ({})", FILE_NAME, services.name(),
                isFresh() ? "new: it will be seeded once from the YAML" : "existing: left as it is");
    }

    /**
     * Make {@code file} a correct TOML for {@code spec} before a loader opens it: create it with the defaults, or add
     * missing keys and fix wrong values, keeping every valid value. A correct file is not written at all.
     *
     * <p>Forge only (ForgeLoaderServices says why: FCAP's first-load correction races itself on Windows). It runs
     * after {@link #register} has read {@code fresh}, so a file written here is still seeded from the YAML.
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

    synchronized boolean isFresh() {
        return fresh;
    }

    /** Whether the TOML was absent when mcMMO initialised. Recorded BEFORE the loader registers (and creates) it. */
    public synchronized void markFresh(boolean fresh) {
        this.fresh = fresh;
    }

    /**
     * Seed a fresh TOML from the player's YAML, once per game session (M24 design point B).
     *
     * <p>Does nothing until the spec has loaded, so an early call is retried by the next one. After that the first
     * call decides: a TOML that existed at init is left alone; a fresh one takes each row's YAML value where that
     * YAML file and key exist and the value fits the row's type and range, then is saved once.
     *
     * @param dataFolder mcMMO's YAML directory ({@code config/mcmmo})
     * @return how many settings were copied from the YAML; 0 when nothing was seeded
     */
    public synchronized int ensureSeeded(@NotNull Path dataFolder) {
        if (seedDone || !spec.isLoaded()) {
            return 0;
        }
        seedDone = true;
        if (!fresh) {
            return 0;
        }
        final Map<String, YamlConfiguration> yamls = new HashMap<>();
        int seeded = 0;
        for (ConfigSetting setting : catalogue) {
            if (!yamls.containsKey(setting.file())) {
                yamls.put(setting.file(), readYaml(dataFolder.resolve(setting.file())));
            }
            final YamlConfiguration yaml = yamls.get(setting.file());
            final Object raw = yaml == null ? null : retuned(setting, yaml, yaml.get(setting.path()));
            if (raw == null) {
                continue;
            }
            final Object value = seedValue(setting, raw);
            if (value == null) {
                LOGGER.warn("settings.toml: {}:{} is {}, which is not a {} in [{}, {}]; {} keeps its default {}",
                        setting.file(), setting.path(), raw, setting.kind(), setting.min(), setting.max(),
                        setting.id(), setting.def());
                continue;
            }
            set(setting, value);
            seeded++;
        }
        spec.save();
        LOGGER.info("settings.toml was new: seeded {} of {} settings from the YAML in {}", seeded, catalogue.size(),
                dataFolder);
        return seeded;
    }

    private static @Nullable YamlConfiguration readYaml(@NotNull Path file) {
        if (!Files.exists(file)) {
            return null;
        }
        try {
            return YamlConfiguration.loadConfiguration(file);
        } catch (IOException e) {
            LOGGER.error("settings.toml: could not read {} to seed from it; its settings keep their defaults", file, e);
            return null;
        }
    }

    /**
     * The value the YAML would hold once its loader applied its pending {@link ConfigRetunes}: a key still at a
     * retune's old shipped default, in a file stamped older than that retune, takes the new default. The seed runs
     * before the loaders do, and without this it would copy the old default into the TOML, which then overrides the
     * retune for good (TODO.md 85.R-am M25 C3: the Stealth sneak baseline, 25 → 50, GitHub #6).
     */
    private static @Nullable Object retuned(@NotNull ConfigSetting setting, @NotNull YamlConfiguration yaml,
            @Nullable Object raw) {
        if (raw == null) {
            return null;
        }
        final int stamped = yaml.getInt(ConfigRetunes.VERSION_KEY, 0);
        Object value = raw;
        for (ConfigRetunes.Retune retune : ConfigRetunes.forFile(setting.file())) {
            if (retune.path().equals(setting.path()) && retune.version() > stamped
                    && sameValue(value, retune.oldDefault())) {
                value = retune.newDefault();
            }
        }
        return value;
    }

    private static boolean sameValue(@NotNull Object a, @NotNull Object b) {
        if (a instanceof Number x && b instanceof Number y) {
            return Double.compare(x.doubleValue(), y.doubleValue()) == 0;
        }
        return a.equals(b);
    }

    /** {@code raw} as {@code setting}'s type, or {@code null} if it is the wrong type or outside the row's range. */
    static @Nullable Object seedValue(@NotNull ConfigSetting setting, @NotNull Object raw) {
        final Object typed = switch (setting.kind()) {
            case BOOLEAN -> raw instanceof Boolean b ? b : null;
            case INT -> raw instanceof Number n && !(raw instanceof Double || raw instanceof Float)
                    && n.longValue() >= Integer.MIN_VALUE && n.longValue() <= Integer.MAX_VALUE
                    ? Integer.valueOf(n.intValue()) : null;
            case DOUBLE -> raw instanceof Number n ? Double.valueOf(n.doubleValue()) : null;
        };
        if (typed instanceof Number n) {
            final double v = n.doubleValue();
            if ((setting.min() != null && v < setting.min()) || (setting.max() != null && v > setting.max())) {
                return null;
            }
        }
        return typed;
    }
}
