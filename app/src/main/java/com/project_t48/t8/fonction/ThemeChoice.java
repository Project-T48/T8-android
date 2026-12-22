package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * The theme the user has chosen: follow the system (the default), light or dark.
 *
 * <p>The value written in {@code setting.json} (key {@code themeMode}) is {@link #value()}; it is also the value of
 * the entries of the settings list ({@code setting_theme_values}).
 *
 * <h2>Taking over earlier settings</h2>
 * Before this choice, the file only kept a boolean ({@code Design}: true = dark). A settings file that exists and has
 * no {@code themeMode} yet therefore keeps its boolean as an explicit choice (true = dark, false = light): the look
 * of an existing installation does not change. Without a file, or once {@code themeMode} is written, the choice is
 * that of {@code themeMode}, and the absence of a choice follows the system.
 */
public enum ThemeChoice {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    @NonNull
    private final String value;

    ThemeChoice(@NonNull String value) {
        this.value = value;
    }

    /**
     * The value stored in the file and in the settings list.
     */
    @NonNull
    public String value() {
        return value;
    }

    /**
     * The choice a value designates; a missing or unknown value (a damaged file) follows the system.
     */
    @NonNull
    public static ThemeChoice fromValue(@Nullable String value) {
        for (ThemeChoice choice : values()) {
            if (choice.value.equals(value)) return choice;
        }
        return SYSTEM;
    }

    /**
     * The choice of a settings file that exists.
     *
     * @param themeMode  the value of {@code themeMode}, or {@code null} if the file is from before this choice
     * @param legacyDark the old {@code Design} boolean (true = dark), read only without {@code themeMode}
     */
    @NonNull
    public static ThemeChoice stored(@Nullable String themeMode, boolean legacyDark) {
        if (themeMode == null) return legacyDark ? DARK : LIGHT;
        return fromValue(themeMode);
    }
}
