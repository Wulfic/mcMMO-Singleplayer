package com.gmail.nossr50.util.text;

import java.util.Locale;
import org.jetbrains.annotations.NotNull;

/**
 * The one rule for turning a registry id into the key mcMMO's tables are keyed on (TODO.md §88.C, C-D4).
 *
 * <ul>
 *   <li>A bare id ({@code diamond_ore}) or a {@code minecraft:} id keys by its <b>path</b>: {@code diamond_ore}. Every
 *       vanilla table (MaterialMapStore, BlockRules, the repair / salvage configs, the YAML rows) was written that way.
 *   <li>Any other namespace keys by its <b>whole id</b>, lower-cased: {@code othermod:diamond_ore}.
 * </ul>
 *
 * <p>🔴 Before §88.C every lookup stripped the namespace, so {@code othermod:diamond_ore} paid vanilla Diamond_Ore's
 * Mining XP, {@code othermod:iron_sword} was an iron sword, and a player could not configure one without the other.
 * A modded key now contains a {@code ':'}, which no vanilla key does, so it can never equal a vanilla row.
 *
 * <p>Minecraft-free on purpose: the platform half ({@code platform.McKeys}) turns a block / item / entity type into
 * its id string and hands it here, so the rule itself is unit-testable without a bootstrap.
 */
public final class RegistryKeys {

    private RegistryKeys() {}

    /** The namespace a bare id belongs to. */
    public static final String VANILLA_NAMESPACE = "minecraft";

    private static final String VANILLA_PREFIX = VANILLA_NAMESPACE + ":";

    /**
     * The table key for a registry id: its path for a bare or {@code minecraft:} id, the whole lower-case id for any
     * other namespace.
     *
     * @param registryId a registry id ({@code "minecraft:oak_log"}, {@code "oak_log"}, {@code "othermod:ruby_ore"})
     */
    public static @NotNull String key(@NotNull String registryId) {
        final String id = registryId.toLowerCase(Locale.ROOT);
        if (id.startsWith(VANILLA_PREFIX)) {
            return id.substring(VANILLA_PREFIX.length());
        }
        return id;
    }

    /** Whether a key (the output of {@link #key}) names a vanilla id: it has no namespace left. */
    public static boolean isVanilla(@NotNull String key) {
        return key.indexOf(':') < 0;
    }
}
