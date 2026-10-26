package com.project_t48.t8.profile;

import androidx.annotation.NonNull;

/**
 * D'où l'écran du profil lit l'utilisateur connecté. En production ce sont les préférences et le magasin
 * des profils ({@link PreferencesProfileSource}) ; dans un test, des valeurs fixes.
 */
public interface ProfileSource {

    /**
     * Le compte tel que les préférences le connaissent aujourd'hui.
     */
    @NonNull
    ProfileAccount readAccount();

    /**
     * Le cercle et les points tels que les préférences les connaissent aujourd'hui.
     */
    @NonNull
    ProfileCircle readCircle();
}
