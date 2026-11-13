package com.gmail.nossr50.clientsmoke.scenario;

import static com.gmail.nossr50.clientsmoke.scenario.Verdict.require;

import com.gmail.nossr50.clientsmoke.scenario.mixin.ConfigLoaderProbeAccessor;
import com.gmail.nossr50.config.ConfigLoader;
import com.gmail.nossr50.config.YamlConfiguration;
import com.gmail.nossr50.mc.McMMOMod;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.jetbrains.annotations.Nullable;

/**
 * A scenario's change to a loaded config file, in memory only (never saved), every one undone by
 * {@link ScenarioContext#reset} before the next scenario (TODO.md §87.D1). For options mcMMO reads from the loaded YAML
 * on every call (config.yml's {@code Abilities.*}); an option a manager copies once, at construction, cannot be varied
 * this way, and a scenario must not pretend it can (§87.D D-M6).
 */
final class ConfigOverrides {

    private record Change(YamlConfiguration file, String key, @Nullable Object before) {
    }

    /** Every change since the last reset, oldest first (server thread only). */
    private static final List<Change> CHANGES = new ArrayList<>();

    private ConfigOverrides() {
    }

    /** Server thread: config.yml's {@code key} set to {@code value}, and {@code reads} (mcMMO's getter) seeing it. */
    static void setGeneral(String key, Object value, BooleanSupplier reads) {
        require(McMMOMod.getGeneralConfig() != null, "config.yml is not loaded");
        set(McMMOMod.getGeneralConfig(), key, value);
        require(reads.getAsBoolean(), "mcMMO does not read " + key + " = " + value + " from the loaded config.yml");
    }

    /** Server thread: advanced.yml's {@code key} set to {@code value}, and {@code reads} (mcMMO's getter) seeing it. */
    static void setAdvanced(String key, Object value, BooleanSupplier reads) {
        require(McMMOMod.getAdvancedConfig() != null, "advanced.yml is not loaded");
        set(McMMOMod.getAdvancedConfig(), key, value);
        require(reads.getAsBoolean(), "mcMMO does not read " + key + " = " + value + " from the loaded advanced.yml");
    }

    private static void set(ConfigLoader loader, String key, Object value) {
        final YamlConfiguration file = ((ConfigLoaderProbeAccessor) loader).mcmmoScenario$config();
        CHANGES.add(new Change(file, key, file.get(key)));
        file.set(key, value);
    }

    /** Server thread: every change undone, newest first, so a key changed twice ends at its first value. */
    static void restoreAll() {
        for (int i = CHANGES.size() - 1; i >= 0; i--) {
            final Change change = CHANGES.get(i);
            change.file().set(change.key(), change.before());
        }
        CHANGES.clear();
    }
}
