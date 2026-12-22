package com.project_t48.t8.profile;

import androidx.annotation.NonNull;

/**
 * Where the profile screen reads the signed-in user from. In production it is the preferences and the profile store
 * ({@link PreferencesProfileSource}); in a test, fixed values.
 */
public interface ProfileSource {

    /**
     * The account as the preferences know it today.
     */
    @NonNull
    ProfileAccount readAccount();

    /**
     * The circle and the points as the preferences know them today.
     */
    @NonNull
    ProfileCircle readCircle();
}
