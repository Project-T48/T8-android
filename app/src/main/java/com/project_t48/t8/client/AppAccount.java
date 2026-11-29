package com.project_t48.t8.client;

import androidx.annotation.NonNull;

import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T7.account.AccountState;

/**
 * The state of the account logged in, held by T7's {@link AccountState} since phase 5 of HiF T8-VERS-T7.md: its rights
 * and its points read again on HiF (the points follow the rights, D1), and the circle rule of any account. Since phase 8
 * T7 keeps the rights, the points and the catalogue of the circles in T8's {@link PreferencesStore} (the same files as
 * before); the real-time connections follow each new circle.
 */
public final class AppAccount {

    private static final AccountState STATE = AccountState.create(PreferencesStore.get(),
            fonctionUserPreferences::getIdUserCurrent, new LogcatJournal(),
            () -> com.project_t48.t8.instances.InstanceStreams.sync(null));

    private AppAccount() {
    }

    @NonNull
    public static AccountState state() {
        return STATE;
    }
}
