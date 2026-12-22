package com.project_t48.t8.fonction;

import android.content.Context;
import android.content.res.Configuration;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.view.ContextThemeWrapper;

import com.project_t48.t8.R;

/**
 * The user's « Design » setting, translated for Android's theme mechanism.
 *
 * <h2>Why</h2>
 * The dark theme was a second theme chosen by hand ({@code setTheme(getThemes())}) and tints applied view by view
 * ({@code ApplyThemeForView}). It now goes through the resources: {@code values/} says the light one, {@code
 * values-night/} the dark one, and the system chooses the one that matches the configuration of the context reading
 * the resource.
 *
 * <h2>The setting</h2>
 * Three choices ({@link ThemeChoice}): follow the system (the default), light, dark. They become {@code
 * MODE_NIGHT_FOLLOW_SYSTEM}, {@code MODE_NIGHT_NO} and {@code MODE_NIGHT_YES}. When following the system, AppCompat
 * recreates the activities when the system's theme changes. A settings file from before the choice keeps its old
 * boolean (true = dark) as an explicit choice: see {@link ThemeChoice}.
 *
 * <h2>Two kinds of contexts</h2>
 * <ul>
 *   <li>an activity ({@code AppCompatActivity}) receives AppCompat's night/day configuration:
 *       {@link #apply()} is enough, and {@code activityBase} calls it before the window is built;</li>
 *   <li>the application, a service, the bubble or the information bar have no AppCompat: their
 *       resources follow the theme <em>of the system</em>, not the setting. {@link #themed} gives them
 *       a context whose configuration is forced for a light or dark choice, otherwise a user with the
 *       light theme on a dark phone would see the bubble dark. For « follow the system » nothing is
 *       forced: their resources already follow the system.</li>
 * </ul>
 */
public final class NightMode {

    private NightMode() {
    }

    /**
     * The AppCompat mode that answers the choice.
     */
    public static int modeFor(@NonNull ThemeChoice choice) {
        switch (choice) {
            case DARK:
                return AppCompatDelegate.MODE_NIGHT_YES;
            case LIGHT:
                return AppCompatDelegate.MODE_NIGHT_NO;
            default:
                return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
    }

    /**
     * The « night » bits of {@code Configuration.uiMode} that answer a light or dark theme.
     */
    public static int uiModeFor(boolean dark) {
        return dark ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO;
    }

    /**
     * True if this context's screen is dark: the explicit choice, or failing that the system's theme as the context's
     * configuration tells it.
     */
    public static boolean isDark(@NonNull Context context) {
        return isDark(fonctionUserPreferences.getThemeChoice(), context.getResources().getConfiguration().uiMode);
    }

    /**
     * Like {@link #isDark(Context)}, with the choice and the system's {@code uiMode} given.
     */
    public static boolean isDark(@NonNull ThemeChoice choice, int systemUiMode) {
        if (choice == ThemeChoice.SYSTEM) {
            return (systemUiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        }
        return choice == ThemeChoice.DARK;
    }

    /**
     * Sets AppCompat's mode from the recorded setting. Called when the application starts and before each activity is
     * built: the setting is therefore taken into account from the screen that follows a change, as {@code
     * setTheme(getThemes())} did. Since 2026-12-06 a choice applies without restarting: {@code design.LookChange}
     * calls it as soon as the setting is written.
     *
     * <p>A mode that does not change does nothing. A mode that changes recreates the activities already on screen:
     * this is what AppCompat does, and what puts them back to the chosen theme.
     */
    public static void apply() {
        AppCompatDelegate.setDefaultNightMode(modeFor(fonctionUserPreferences.getThemeChoice()));
    }

    /**
     * A context with T8's theme whose night/day configuration is that of the setting (that of the system for « follow
     * the system »), to be set on what a service or the application inflates.
     */
    @NonNull
    public static Context themed(@NonNull Context base) {
        final ThemeChoice choice = fonctionUserPreferences.getThemeChoice();
        if (choice == ThemeChoice.SYSTEM) return new ContextThemeWrapper(base, R.style.Theme_T8);
        return themed(base, choice == ThemeChoice.DARK);
    }

    /**
     * A context of T8's theme whose day/night mode is the one wanted now (the user's choice, or the system's for
     * « follow the system »), frozen: unlike {@link #themed(Context)}, it is forced even for « follow the system ».
     * The bubble is drawn from it alone (bug of 2026-12-01: two contexts drew it in two modes), and a later change of
     * the system's mode can no longer reach half of its views; the bubble is built again instead.
     *
     * @param systemUiMode the {@code uiMode} of the system's configuration, read by the caller (a service reads it in
     *                     {@code onConfigurationChanged})
     */
    @NonNull
    public static Context frozen(@NonNull Context base, int systemUiMode) {
        return themed(base, isDark(fonctionUserPreferences.getThemeChoice(), systemUiMode));
    }

    /**
     * Like {@link #themed(Context)}, with the given theme instead of the setting (the information bar is always
     * dark).
     */
    @NonNull
    public static Context themed(@NonNull Context base, boolean dark) {
        final ContextThemeWrapper wrapper = new ContextThemeWrapper(base, R.style.Theme_T8);
        final Configuration override = new Configuration();
        // only the « night » bits are fixed: the rest of the configuration comes from the base context
        override.uiMode = uiModeFor(dark);
        wrapper.applyOverrideConfiguration(override);
        return wrapper;
    }
}
