package com.gmail.nossr50.datatypes.skills.subskills.taming;

import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.locale.McLocale;
import org.jetbrains.annotations.NotNull;

/**
 * The three animals Call of the Wild can summon. Ported MC-free from legacy
 * {@code datatypes.skills.subskills.taming.CallOfTheWildType}.
 *
 * <p>Legacy derived its config key and display name from a Bukkit {@code EntityType} via
 * {@code StringUtils.getPrettyEntityTypeString}; both are pre-computed here as plain strings so the
 * enum carries no server type. Two names are needed and they differ for {@link #CAT}:
 * <ul>
 *   <li>{@link #getConfigEntityTypeEntry()} — the {@code config.yml} section key. For {@code CAT} this
 *       is {@code "Ocelot"}: the config predates the 1.14 cat/ocelot split and mcMMO never renamed the
 *       section (legacy's own comment: "Even though cats will be summoned in 1.14, we specify Ocelot
 *       here"). This port summons a real {@code CatEntity}, but still reads the {@code Ocelot} config.</li>
 *   <li>{@link #getDisplayName(McLocale)} — the animal name shown to the player, from the locale
 *       ({@code Taming.Summon.Type.*}); legacy's {@code StringUtils.getCapitalized(type.toString())} was
 *       English in every language.</li>
 * </ul>
 */
public enum CallOfTheWildType {
    WOLF("Wolf", "Taming.Summon.Type.Wolf"),
    CAT("Ocelot", "Taming.Summon.Type.Cat"),
    HORSE("Horse", "Taming.Summon.Type.Horse");

    private final String configEntityTypeEntry;
    private final String displayNameKey;

    CallOfTheWildType(String configEntityTypeEntry, String displayNameKey) {
        this.configEntityTypeEntry = configEntityTypeEntry;
        this.displayNameKey = displayNameKey;
    }

    /** The {@code Skills.Taming.Call_Of_The_Wild.<entry>} config section key for this summon. */
    public String getConfigEntityTypeEntry() {
        return configEntityTypeEntry;
    }

    /**
     * The animal's name as {@code locale} reads it (TODO.md §93; legacy printed {@code getCapitalized(name())}, English
     * in every language).
     */
    public String getDisplayName(@NotNull McLocale locale) {
        return LocaleLoader.getString(locale, displayNameKey);
    }
}
