package com.gmail.nossr50.mc.client.settings;

import com.gmail.nossr50.config.settings.McMMOSettingsSpec;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * One category's pending edits on mcMMO's own settings screen (Forge, TODO.md 85.R-am.3), kept apart from the screen so
 * they are tested with no client: the draft starts from the spec's values, {@link #commit} is the screen's Done, and a
 * draft that is simply dropped is its Cancel, because nothing reaches the spec before {@code commit}.
 *
 * <p>A number is typed as text, so a row can hold text that is not a value yet. It is parsed locale-free (a dot, never a
 * comma, and no exponent, hex or suffix that {@link Double#parseDouble} would also take) and held to the row's range;
 * a row whose text fails is {@link #invalid()}, and {@code commit} refuses while any row is.
 */
public final class SettingsDraft {

    private static final Logger LOGGER = LoggerFactory.getLogger("mcMMO/Settings");

    private static final Pattern INT_TEXT = Pattern.compile("[-+]?\\d+");
    private static final Pattern DECIMAL_TEXT = Pattern.compile("[-+]?\\d+(\\.\\d+)?");

    private final McMMOSettingsSpec settings;
    private final List<ConfigSetting> rows;
    private final Map<ConfigSetting, Object> original = new LinkedHashMap<>();
    private final Map<ConfigSetting, Object> current = new LinkedHashMap<>();
    private final Map<ConfigSetting, String> invalid = new LinkedHashMap<>();

    /** The rows of {@code category} in {@code settings}' catalogue. The spec must be loaded. */
    public static @NotNull SettingsDraft forCategory(@NotNull McMMOSettingsSpec settings, @NotNull String category) {
        return new SettingsDraft(settings,
                settings.catalogue().stream().filter(row -> row.category().equals(category)).toList());
    }

    public SettingsDraft(@NotNull McMMOSettingsSpec settings, @NotNull List<ConfigSetting> rows) {
        if (!settings.spec().isLoaded()) {
            throw new IllegalStateException("config/" + McMMOSettingsSpec.FILE_NAME + " is not loaded; there is "
                    + "nothing to edit");
        }
        this.settings = settings;
        this.rows = List.copyOf(rows);
        for (ConfigSetting row : this.rows) {
            final Object value = typed(row, settings.value(row));
            original.put(row, value);
            current.put(row, value);
        }
    }

    public @NotNull List<ConfigSetting> rows() {
        return rows;
    }

    /** The row's value as the screen shows it: the last valid one entered, or the spec's. */
    public @NotNull Object value(@NotNull ConfigSetting row) {
        return require(row);
    }

    public void setBoolean(@NotNull ConfigSetting row, boolean value) {
        require(row);
        if (row.kind() != ConfigSetting.Kind.BOOLEAN) {
            throw new IllegalArgumentException(row.id() + " is a " + row.kind() + ", not a BOOLEAN");
        }
        current.put(row, value);
    }

    /**
     * The text a player typed for a number row.
     *
     * @return whether it is a value in the row's range; when it is not, the row is {@link #invalid()} until it is
     */
    public boolean setText(@NotNull ConfigSetting row, @NotNull String text) {
        require(row);
        final Object value = parse(row, text);
        if (value == null) {
            invalid.put(row, text);
            return false;
        }
        invalid.remove(row);
        current.put(row, value);
        return true;
    }

    /** The rows whose text is not a value, with that text. */
    public @NotNull Map<ConfigSetting, String> invalid() {
        return Map.copyOf(invalid);
    }

    public boolean isValid() {
        return invalid.isEmpty();
    }

    /** The rows whose value differs from the spec's when the draft started. */
    public @NotNull List<ConfigSetting> changed() {
        final List<ConfigSetting> out = new ArrayList<>();
        for (ConfigSetting row : rows) {
            if (!original.get(row).equals(current.get(row))) {
                out.add(row);
            }
        }
        return out;
    }

    /**
     * Done: set every changed row in the spec and save it once. Nothing changed = nothing written.
     *
     * @return how many rows were written
     * @throws IllegalStateException while a row is invalid; nothing is set or saved then
     */
    public int commit() {
        if (!isValid()) {
            final List<String> bad = new ArrayList<>();
            invalid.forEach((row, text) -> bad.add(row.id() + "='" + text + "'"));
            throw new IllegalStateException("not saved: " + String.join(", ", bad) + " not a value in range");
        }
        final List<ConfigSetting> changed = changed();
        if (changed.isEmpty()) {
            return 0;
        }
        changed.forEach(row -> settings.set(row, current.get(row)));
        settings.spec().save();
        changed.forEach(row -> original.put(row, current.get(row)));
        LOGGER.info("config/{}: {} setting(s) saved from the settings screen: {}", McMMOSettingsSpec.FILE_NAME,
                changed.size(), changed.stream().map(ConfigSetting::id).toList());
        return changed.size();
    }

    /** {@code text} as {@code row}'s value, or {@code null} when it is not one in its range. */
    public static @Nullable Object parse(@NotNull ConfigSetting row, @NotNull String text) {
        final String trimmed = text.trim();
        final Object value;
        switch (row.kind()) {
            case INT -> {
                if (!INT_TEXT.matcher(trimmed).matches()) {
                    return null;
                }
                try {
                    value = Integer.parseInt(trimmed);
                } catch (NumberFormatException e) {
                    // Digits only, so the one way here is a number past int's range: not a value, as the javadoc says.
                    return null;
                }
            }
            case DOUBLE -> {
                if (!DECIMAL_TEXT.matcher(trimmed).matches()) {
                    return null;
                }
                value = Double.parseDouble(trimmed);
            }
            default -> throw new IllegalArgumentException(row.id() + " is a BOOLEAN; it has no text");
        }
        final double v = ((Number) value).doubleValue();
        if ((row.min() != null && v < row.min()) || (row.max() != null && v > row.max())) {
            return null;
        }
        return value;
    }

    /** A number row's value as the text {@link #parse} reads back to the same value. */
    public static @NotNull String format(@NotNull ConfigSetting row, @NotNull Object value) {
        return switch (row.kind()) {
            case INT -> Integer.toString(((Number) value).intValue());
            case DOUBLE -> BigDecimal.valueOf(((Number) value).doubleValue()).toPlainString();
            case BOOLEAN -> throw new IllegalArgumentException(row.id() + " is a BOOLEAN; it has no text");
        };
    }

    private @NotNull Object require(@NotNull ConfigSetting row) {
        final Object value = current.get(row);
        if (value == null) {
            throw new IllegalArgumentException(row.id() + " is not a row of this draft");
        }
        return value;
    }

    /** The spec's value boxed as the row's kind, so a TOML integer under a decimal key compares as that decimal. */
    private static @NotNull Object typed(@NotNull ConfigSetting row, @NotNull Object raw) {
        return switch (row.kind()) {
            case BOOLEAN -> (Boolean) raw;
            case INT -> ((Number) raw).intValue();
            case DOUBLE -> ((Number) raw).doubleValue();
        };
    }
}
