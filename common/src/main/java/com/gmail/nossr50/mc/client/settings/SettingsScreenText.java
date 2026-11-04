package com.gmail.nossr50.mc.client.settings;

import java.util.LinkedHashMap;
import java.util.Map;
import org.jetbrains.annotations.NotNull;

/**
 * The text of mcMMO's own settings screen (Forge, TODO.md 85.R-am.3) that is not a setting's: its translation keys and
 * their English, the one source {@code SettingsTranslationsTest} holds {@code en_us.json} to. A setting's label and
 * tooltip are the catalogue's, under {@code mcmmo.configuration.<id>}, as on every loader's screen.
 */
public final class SettingsScreenText {

    private static final String PREFIX = "mcmmo.settings_screen.";

    public static final String RESTART = PREFIX + "restart";
    /** {@code %s} = the row's min, then its max. */
    public static final String RANGE = PREFIX + "range";
    /** {@code %s} = the row's min, then its max. */
    public static final String INVALID = PREFIX + "invalid";
    public static final String NOT_LOADED = PREFIX + "not_loaded";
    public static final String SAVE_FAILED = PREFIX + "save_failed";

    private SettingsScreenText() {
    }

    /** Every key above with its English, in screen order. */
    public static @NotNull Map<String, String> english() {
        final Map<String, String> out = new LinkedHashMap<>();
        out.put(RESTART, "Changes take effect on the next world load.");
        out.put(RANGE, "Allowed: %s to %s");
        out.put(INVALID, "Not a value from %s to %s. Done saves nothing until this is fixed.");
        out.put(NOT_LOADED, "settings.toml did not load, so there is nothing to edit here. The game log says why.");
        out.put(SAVE_FAILED, "Not saved: the game log says why");
        return out;
    }
}
