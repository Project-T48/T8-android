package com.project_t48.t8.fragment;

import android.app.Activity;
import android.content.Context;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.AccountDataPurge;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.design.EdgeField;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.LoginTrace;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.identity.AppMigration;
import com.projectt48.T6.model.modelUserExtra;
import com.projectt48.T7.api.accounts;

/**
 * The entry of an account on this phone, once T10 opened its session: its HiF profile is read and stored, the same way
 * after a login and after a registration.
 *
 * <p>Bug of 2026-12-18: T10's token is kept as soon as the session opens, the account of the phone only once its profile
 * is read. When that reading failed, the token stayed beside the account that was there before: the next start resumed
 * the former account with the token of another, which HiF refused in a loop. A session whose profile cannot be stored
 * is therefore left at once.
 */
final class AccountEntry {

    /** The longest name HiF's web registration takes. */
    private static final int NAME_MAX = 80;

    private AccountEntry() {
    }

    /**
     * Reads the profile of the session just opened and stores the account. A profile HiF lost is offered to be created
     * again when a screen is there to ask.
     *
     * @param screen the screen in front, or {@code null} when it left
     * @param then   told once the account is stored, or why it could not be: no session is left open then
     */
    static void enter(@Nullable Activity screen, @NonNull String password, @NonNull String stage,
                      @NonNull t8Call.onResult<modelUserExtra> then) {
        final Context app = T8Context.getAppContext();
        t8Call.run(() -> t8Client.get(app).accounts().profile(), stored(screen, password, stage, then));
    }

    /** The same through HiF's own login, which gives the session and the profile at once. */
    static void enterByPassword(@Nullable Activity screen, @NonNull String email, @NonNull String password,
                                @NonNull String stage, @NonNull t8Call.onResult<modelUserExtra> then) {
        final Context app = T8Context.getAppContext();
        t8Call.run(() -> t8Client.get(app).accounts().login(email, password), stored(screen, password, stage, then));
    }

    @NonNull
    private static t8Call.onResult<modelUserExtra> stored(@Nullable Activity screen, @NonNull String password,
                                                          @NonNull String stage,
                                                          @NonNull t8Call.onResult<modelUserExtra> then) {
        final Context app = T8Context.getAppContext();
        return new t8Call.onResult<modelUserExtra>() {
            @Override
            public void onSuccess(modelUserExtra user) {
                store(user, password);
                then.onSuccess(user);
            }

            @Override
            public void onFailure(@Nullable String reason) {
                LoginTrace.refused(stage, reason);
                if (accounts.PROFILE_MISSING.equals(reason) && screen != null && !screen.isFinishing()
                        && askLostProfile(screen, password, then)) return;
                leave(app);
                then.onFailure(reason);
            }
        };
    }

    /** Leaves the session just opened: nothing of it may meet the account that was on this phone before. */
    static void leave(@NonNull Context app) {
        t8Client.get(app).accounts().logout();
    }

    /** Stores the account signed in: the session token is already kept by T7, only the profile remains. */
    private static void store(@NonNull modelUserExtra user, @NonNull String password) {
        // An expired session leaves on disk the data of the account that was signed in there: if another account signs
        // in, it must not inherit it. The same account, for its part, finds its data again. Before storing the new
        // one's profile, which this erasure would take away. The pending sendings are left: that of the photo of a
        // brand new registration may be in progress.
        if (com.projectt48.T7.account.AccountState.shouldPurgeOnLogin(
                fonctionUserPreferences.getIdUserCurrent(), user.getIdUser())) {
            AccountDataPurge.run(T8Context.getAppContext(), false);
        }
        fonctionUserPreferences.setUsersExtra(user);
        // nothing of the previous account must stay in memory: a late callback of the old stream may have written there
        // after the sign-out
        T8Context.session().clear();
        fonctionUserPreferences.setIdUserCurrent(user.getIdUser());
        LoginTrace.step("profil rangé, application ouverte");
        // the identity kept for an emergency and this device's key registered in the card (§5.7)
        AppMigration.afterLogin(password);
    }

    /**
     * T10 knows the account, HiF has no profile for it any more (its base was recreated): the person gives their name
     * and HiF writes a new profile. Without it, the account could neither enter nor register again.
     *
     * @return false when Android refused the window
     */
    private static boolean askLostProfile(@NonNull Activity screen, @NonNull String password,
                                          @NonNull t8Call.onResult<modelUserExtra> then) {
        final Context app = T8Context.getAppContext();
        final WaveWindow window = WaveWindow.create(screen).title(R.string.lost_profile_title)
                .message(R.string.lost_profile_message).cancelable(false);
        final EditText name = window.field(R.string.lost_profile_name, null,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(NAME_MAX)});
        window.action(R.string.lost_profile_create, WaveWindow.Kind.MAIN, shown -> {
            final String typed = name.getText().toString().trim();
            if (typed.isEmpty()) {
                EdgeField.invalid(name, true);
                return;
            }
            shown.dismiss();
            LoginTrace.step("profil perdu par HiF : recréation demandée");
            t8Call.run(() -> t8Client.get(app).accounts().recreateProfile(typed, null, false),
                    new t8Call.onResult<modelUserExtra>() {
                        @Override
                        public void onSuccess(modelUserExtra user) {
                            store(user, password);
                            then.onSuccess(user);
                        }

                        @Override
                        public void onFailure(@Nullable String reason) {
                            LoginTrace.refused(LoginTrace.STAGE_LOST_PROFILE, reason);
                            leave(app);
                            then.onFailure(reason);
                        }
                    });
        });
        window.action(R.string.rest_login_cancel, WaveWindow.Kind.NEUTRAL, shown -> {
            shown.dismiss();
            leave(app);
            then.onFailure("cancelled");
        });
        return window.show("connexion : profil perdu par HiF") != null;
    }

    /** What follows an account created whose first login did not end: it exists, the login screen takes over. */
    static void tellNotSignedIn(@NonNull Context app, @NonNull String reason) {
        fonctionSnackBarService.make(app, reason, Snackbar.LENGTH_LONG).show();
    }
}
