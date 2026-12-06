package com.project_t48.t8.fonction;

import android.content.Context;
import android.content.res.Configuration;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.view.ContextThemeWrapper;

import com.project_t48.t8.R;

/**
 * Le réglage « Design » de l'utilisateur, traduit pour le mécanisme de thème d'Android.
 *
 * <h2>Pourquoi</h2>
 * Le thème sombre était un second thème choisi à la main ({@code setTheme(getThemes())}) et des teintes
 * posées vue par vue ({@code ApplyThemeForView}). Il passe maintenant par les ressources : {@code
 * values/} dit le clair, {@code values-night/} le sombre, et le système choisit celui qui correspond
 * à la configuration du contexte qui lit la ressource.
 *
 * <h2>Le réglage</h2>
 * Trois choix ({@link ThemeChoice}) : suivre le système (le défaut), clair, sombre. Ils deviennent
 * {@code MODE_NIGHT_FOLLOW_SYSTEM}, {@code MODE_NIGHT_NO} et {@code MODE_NIGHT_YES}. En suivant le système,
 * AppCompat recrée les activités quand le thème du système change. Un fichier de réglages d'avant le choix
 * garde son ancien booléen (vrai = sombre) comme choix explicite : voir {@link ThemeChoice}.
 *
 * <h2>Deux sortes de contextes</h2>
 * <ul>
 *   <li>une activité ({@code AppCompatActivity}) reçoit la configuration nuit/jour d'AppCompat :
 *       {@link #apply()} suffit, et {@code activityBase} l'appelle avant que la fenêtre soit bâtie ;</li>
 *   <li>l'application, un service, la bulle ou la barre d'information n'ont pas d'AppCompat : leurs
 *       ressources suivent le thème <em>du système</em>, pas le réglage. {@link #themed} leur donne
 *       un contexte dont la configuration est forcée pour un choix clair ou sombre, sans quoi un
 *       utilisateur au thème clair sur un téléphone sombre verrait la bulle sombre. Pour « suivre le
 *       système » rien n'est forcé : leurs ressources suivent déjà le système.</li>
 * </ul>
 */
public final class NightMode {

    private NightMode() {
    }

    /**
     * Le mode d'AppCompat qui répond au choix.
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
     * Les bits « nuit » de {@code Configuration.uiMode} qui répondent à un thème clair ou sombre.
     */
    public static int uiModeFor(boolean dark) {
        return dark ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO;
    }

    /**
     * Vrai si l'écran de ce contexte est sombre : le choix explicite, ou à défaut le thème du système tel que
     * la configuration du contexte le dit.
     */
    public static boolean isDark(@NonNull Context context) {
        return isDark(fonctionUserPreferences.getThemeChoice(), context.getResources().getConfiguration().uiMode);
    }

    /**
     * Comme {@link #isDark(Context)}, avec le choix et le {@code uiMode} du système donnés.
     */
    public static boolean isDark(@NonNull ThemeChoice choice, int systemUiMode) {
        if (choice == ThemeChoice.SYSTEM) {
            return (systemUiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        }
        return choice == ThemeChoice.DARK;
    }

    /**
     * Pose le mode d'AppCompat d'après le réglage enregistré. Appelée au lancement de l'application et
     * avant la construction de chaque activité : le réglage est donc pris en compte dès l'écran qui
     * suit un changement, comme le faisait {@code setTheme(getThemes())}. Depuis le 2026-12-06 un choix
     * s'applique sans relancer : {@code design.LookChange} l'appelle dès que le réglage est écrit.
     *
     * <p>Un mode qui ne change pas ne fait rien. Un mode qui change recrée les activités déjà à
     * l'écran : c'est ce que fait AppCompat, et ce qui les remet au thème choisi.
     */
    public static void apply() {
        AppCompatDelegate.setDefaultNightMode(modeFor(fonctionUserPreferences.getThemeChoice()));
    }

    /**
     * Un contexte au thème de T8 dont la configuration nuit/jour est celle du réglage (celle du système
     * pour « suivre le système »), à poser sur ce que gonfle un service ou l'application.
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
     * Comme {@link #themed(Context)}, avec le thème donné au lieu du réglage (la barre d'information
     * est toujours sombre).
     */
    @NonNull
    public static Context themed(@NonNull Context base, boolean dark) {
        final ContextThemeWrapper wrapper = new ContextThemeWrapper(base, R.style.Theme_T8);
        final Configuration override = new Configuration();
        // seuls les bits « nuit » sont fixés : le reste de la configuration vient du contexte de base
        override.uiMode = uiModeFor(dark);
        wrapper.applyOverrideConfiguration(override);
        return wrapper;
    }
}
