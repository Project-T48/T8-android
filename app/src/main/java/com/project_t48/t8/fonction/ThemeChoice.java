package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Le thème que l'utilisateur a choisi : suivre le système (le défaut), clair ou sombre.
 *
 * <p>La valeur écrite dans {@code setting.json} (clé {@code themeMode}) est {@link #value()} ; c'est aussi
 * la valeur des entrées de la liste des réglages ({@code setting_theme_values}).
 *
 * <h2>Reprise des réglages d'avant</h2>
 * Avant ce choix, le fichier ne gardait qu'un booléen ({@code Design} : vrai = sombre). Un fichier de
 * réglages qui existe et n'a pas encore de {@code themeMode} garde donc son booléen comme choix
 * explicite (vrai = sombre, faux = clair) : l'aspect d'une installation existante ne change pas. Sans
 * fichier, ou une fois {@code themeMode} écrit, le choix est celui de {@code themeMode}, et l'absence
 * de choix suit le système.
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
     * La valeur rangée dans le fichier et dans la liste des réglages.
     */
    @NonNull
    public String value() {
        return value;
    }

    /**
     * Le choix qu'une valeur désigne ; une valeur absente ou inconnue (un fichier abîmé) suit le système.
     */
    @NonNull
    public static ThemeChoice fromValue(@Nullable String value) {
        for (ThemeChoice choice : values()) {
            if (choice.value.equals(value)) return choice;
        }
        return SYSTEM;
    }

    /**
     * Le choix d'un fichier de réglages qui existe.
     *
     * @param themeMode  la valeur de {@code themeMode}, ou {@code null} si le fichier est d'avant ce choix
     * @param legacyDark l'ancien booléen {@code Design} (vrai = sombre), lu seulement sans {@code themeMode}
     */
    @NonNull
    public static ThemeChoice stored(@Nullable String themeMode, boolean legacyDark) {
        if (themeMode == null) return legacyDark ? DARK : LIGHT;
        return fromValue(themeMode);
    }
}
