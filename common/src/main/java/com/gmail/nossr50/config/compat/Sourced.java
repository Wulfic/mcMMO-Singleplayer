package com.gmail.nossr50.config.compat;

import org.jetbrains.annotations.NotNull;

/**
 * A config answer and where it came from (TODO.md §88.C C.5).
 *
 * <p>🔑 <b>One resolution, two readers.</b> The getters that gameplay calls ({@code ExperienceConfig#getXp},
 * {@code GeneralConfig#getDoubleDropsEnabled}, {@code CombatXp#baseXp}) are thin wrappers over the {@code *Sourced}
 * resolvers that build one of these, and {@code /mcmmo inspect} reads the same resolvers. So inspect cannot show a
 * value the game does not use: there is no second copy of the precedence to drift.
 *
 * @param value  the answer the game uses
 * @param origin which layer answered
 * @param detail what in that layer: a file name and key, a mod file and pack, the tags behind a default, or why
 *               nothing answered; never empty
 */
public record Sourced<T>(@NotNull T value, @NotNull Origin origin, @NotNull String detail) {

    /** The layers, in the order they are asked (C-D3), plus the two that are not config at all. */
    public enum Origin {
        /** A row in one of mcMMO's YAML files (the player's, or the shipped default they have not changed). */
        YAML,
        /** Another mod's compat file ({@code data/<ns>/mcmmo/compat/*.json}). */
        MOD_FILE,
        /** A {@code Mod_Defaults.*} value: from the id's tags, or an unlisted modded monster's multiplier. */
        MOD_DEFAULT,
        /** Repair / Salvage built from the item's repair component and recipes. */
        AUTOMATIC,
        /** A rule in mcMMO's code, not in any file. */
        BUILT_IN,
        /** Nothing answered: the value is the "off" value. */
        NONE
    }

    public Sourced {
        if (detail.isBlank()) {
            throw new IllegalArgumentException("a source needs a detail: inspect would print an empty label");
        }
    }

    public static <T> @NotNull Sourced<T> of(@NotNull T value, @NotNull Origin origin, @NotNull String detail) {
        return new Sourced<>(value, origin, detail);
    }

    /** A value from a mod file, labelled with the file, its pack, and the {@code #tag} entry it came through. */
    public static <T> @NotNull Sourced<T> modFile(@NotNull T value, @NotNull CompatTable.Entry entry) {
        return new Sourced<>(value, Origin.MOD_FILE, entry.source() + (entry.fromTag() ? " via " + entry.via() : ""));
    }

    /** Whether a layer set it; {@code false} for {@link Origin#NONE}. */
    public boolean isSet() {
        return origin != Origin.NONE;
    }

    /** The label {@code /mcmmo inspect} prints after the value. */
    public @NotNull String label() {
        return switch (origin) {
            case YAML -> detail;
            case BUILT_IN -> "built in: " + detail;
            case MOD_FILE -> "mod file " + detail;
            case MOD_DEFAULT -> "default: " + detail;
            case AUTOMATIC -> "automatic: " + detail;
            case NONE -> "none (" + detail + ")";
        };
    }
}
