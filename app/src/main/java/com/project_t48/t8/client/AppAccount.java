package com.project_t48.t8.client;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T7.account.AccountState;

import java.util.List;

/**
 * The state of the account logged in, held by T7's {@link AccountState} since phase 5 of HiF T8-VERS-T7.md: its rights
 * and its points read again on HiF (the points follow the rights, D1), and the circle rule of any account. The values
 * stay in T8's preferences until phase 8; the real-time connections follow each new circle.
 */
public final class AppAccount {

    private static final AccountState STATE = AccountState.create(new Keeper(), new LogcatJournal(),
            () -> com.project_t48.t8.instances.InstanceStreams.sync(null));

    private AppAccount() {
    }

    @NonNull
    public static AccountState state() {
        return STATE;
    }

    /** T8's preferences, where the drawer's header and the screens read the account's values. */
    private static final class Keeper implements AccountState.Keeper {

        @Nullable
        @Override
        public String account() {
            return fonctionUserPreferences.getIdUserCurrent();
        }

        @Nullable
        @Override
        public modelCircleRights rights() {
            return fonctionUserPreferences.getCircleRights();
        }

        @Override
        public void rights(@NonNull modelCircleRights rights) {
            fonctionUserPreferences.setCircleRights(rights);
        }

        @Override
        public void points(double points) {
            fonctionUserPreferences.setPoints((float) points);
        }

        @Nullable
        @Override
        public List<modelCircle> circles() {
            return fonctionUserPreferences.getCircleAll();
        }
    }
}
