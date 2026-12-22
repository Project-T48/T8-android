package com.project_t48.t8.fonction;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.client.t8Call;

/**
 * One Logcat tag for the whole login chain (HiF JOURNAL-CONNEXION.md): each step of the T10-rest journey, and the stage
 * where a refusal was born, with the detail T7 gave for it (tag {@code T7}). The same word « session » could come from
 * six places with no line to say which (owner, 2026-11-23). Never a token, a password, an email nor a code.
 */
public final class LoginTrace {

    public static final String TAG = "T8Login";

    /** The stages a refusal can come from. */
    public static final String STAGE_REST = "connexion T10-rest";
    public static final String STAGE_PROFILE = "profil HiF (selectUserProfile)";
    public static final String STAGE_PASSWORD = "connexion HiF par mot de passe (selectUser)";
    public static final String STAGE_LOST_PROFILE = "profil perdu par HiF, recréation (insertUserProfile)";
    public static final String STAGE_REGISTRATION_REST = "connexion T10-rest après l'inscription";
    public static final String STAGE_REGISTRATION_PROFILE = "profil HiF après l'inscription (selectUserProfile)";

    private LoginTrace() {
    }

    /** A step of the journey. */
    public static void step(@NonNull String step) {
        log(Log.INFO, "étape : " + step);
    }

    /** A refusal, with the stage it was born at and T7's last detail for this reason. */
    public static void refused(@NonNull String stage, @Nullable String reason) {
        log(Log.WARN, line(stage, reason, CallFailureText.lastDetail(reason)));
    }

    /** {@code then}, with a refusal noted under this stage first. */
    @NonNull
    public static <T> t8Call.onResult<T> failing(@NonNull String stage, @NonNull t8Call.onResult<T> then) {
        return new t8Call.onResult<T>() {
            @Override
            public void onSuccess(T value) {
                then.onSuccess(value);
            }

            @Override
            public void onFailure(@Nullable String reason) {
                refused(stage, reason);
                then.onFailure(reason);
            }
        };
    }

    /** The line of a refusal. Pure, for the tests. */
    @NonNull
    static String line(@NonNull String stage, @Nullable String reason, @Nullable String detail) {
        return "refus à l'étape « " + stage + " » : " + (reason == null ? "unknown" : reason)
                + (detail == null || detail.isBlank() ? "" : " — " + detail);
    }

    private static void log(int priority, @NonNull String line) {
        try {
            Log.println(priority, TAG, line);
        } catch (RuntimeException noAndroid) {
            // a test on the JVM has no Android journal: the journey goes on
        }
    }
}
