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
 * <h2>Le réglage reste celui de l'utilisateur</h2>
 * La clé ({@code Design}, lue par {@link fonctionUserPreferences#isDarkTheme}) et ses valeurs ne
 * changent pas : vrai = sombre, faux = clair. Elle devient {@code MODE_NIGHT_YES} ou {@code MODE_NIGHT_NO},
 * jamais {@code MODE_NIGHT_FOLLOW_SYSTEM} : suivre le thème du système serait une fonction nouvelle, qui
 * reste à décider.
 *
 * <h2>Deux sortes de contextes</h2>
 * <ul>
 *   <li>une activité ({@code AppCompatActivity}) reçoit la configuration nuit/jour d'AppCompat :
 *       {@link #apply()} suffit, et {@code activityBase} l'appelle avant que la fenêtre soit bâtie ;</li>
 *   <li>l'application, un service, la bulle ou la barre d'information n'ont pas d'AppCompat : leurs
 *       ressources suivent le thème <em>du système</em>, pas le réglage. {@link #themed} leur donne
 *       un contexte dont la configuration est forcée, sans quoi un utilisateur au thème clair sur un
 *       téléphone sombre verrait la bulle sombre.</li>
 * </ul>
 */
public final class NightMode {

    private NightMode() {
    }

    /**
     * Le mode d'AppCompat qui répond au réglage : sombre ou clair, jamais « suivre le système ».
     */
    public static int modeFor(boolean dark) {
        return dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
    }

    /**
     * Les bits « nuit » de {@code Configuration.uiMode} qui répondent au réglage.
     */
    public static int uiModeFor(boolean dark) {
        return dark ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO;
    }

    /**
     * Pose le mode d'AppCompat d'après le réglage enregistré. Appelée au lancement de l'application et
     * avant la construction de chaque activité : le réglage est donc pris en compte dès l'écran qui
     * suit un changement (le dialogue « recharger » relance l'application), comme le faisait
     * {@code setTheme(getThemes())}.
     *
     * <p>Un mode qui ne change pas ne fait rien. Un mode qui change recrée les activités déjà à
     * l'écran : c'est ce que fait AppCompat, et ce qui les remet au thème choisi.
     */
    public static void apply() {
        AppCompatDelegate.setDefaultNightMode(modeFor(fonctionUserPreferences.isDarkTheme()));
    }

    /**
     * Un contexte au thème de T8 dont la configuration nuit/jour est celle du réglage, à poser sur
     * ce que gonfle un service ou l'application.
     */
    @NonNull
    public static Context themed(@NonNull Context base) {
        return themed(base, fonctionUserPreferences.isDarkTheme());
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
