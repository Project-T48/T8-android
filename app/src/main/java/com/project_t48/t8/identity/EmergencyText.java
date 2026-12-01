package com.project_t48.t8.identity;

import androidx.annotation.ArrayRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.StringSource;
import com.projectt48.T7.identity.ExodusFlow;
import com.projectt48.T7.identity.EmergencyExodusFlow;
import com.projectt48.T7.identity.RuinFlow;

/** The sentences of the emergency screen: what each step on the old master does, and why a step failed. */
public final class EmergencyText {

    private EmergencyText() {
    }

    @NonNull
    public static String step(@NonNull StringSource texts, @NonNull RuinFlow.Step step) {
        return switch (step) {
            case LOGIN -> texts.string(R.string.former_step_login);
            case STATE -> texts.string(R.string.former_step_state);
            case RETURN -> texts.string(R.string.former_step_return);
            case COPY -> texts.string(R.string.former_step_copy);
            case RECEIPT -> texts.string(R.string.former_step_receipt);
            case DELETE -> texts.string(R.string.former_step_delete);
        };
    }

    /**
     * Where a step on the old master stands among the steps of the choice made (RuinRun's order): the login, the old
     * master learning it was replaced, then the choice's own steps (the return; the copy, then its receipt; the
     * deletion).
     */
    public static int position(@NonNull RuinFlow.Step step) {
        return switch (step) {
            case LOGIN -> 0;
            case STATE -> 1;
            case RETURN, COPY, DELETE -> 2;
            case RECEIPT -> 3;
        };
    }

    /** The names of the steps of a choice on the old master, in {@link #position} order. */
    @ArrayRes
    public static int steps(@NonNull RuinFlow.Choice choice) {
        return switch (choice) {
            case RETURN -> R.array.former_steps_return;
            case FINAL -> R.array.former_steps_final;
            case DELETE -> R.array.former_steps_delete;
        };
    }

    /** Why the emergency migration failed; the reasons it shares with the change of server read the same. */
    @NonNull
    public static String emergency(@NonNull StringSource texts, @Nullable String reason) {
        if (reason == null) return texts.string(R.string.emergency_refused_other, "?");
        return switch (reason) {
            case EmergencyExodusFlow.NO_KEPT -> texts.string(R.string.emergency_refused_no_kept);
            case "noDevice" -> texts.string(R.string.emergency_refused_no_device);
            case "email" -> texts.string(R.string.emergency_missing_email);
            case "name" -> texts.string(R.string.emergency_refused_name);
            case "selfMaster" -> texts.string(R.string.emergency_refused_self);
            // the new password the new server refuses, as at step 4 of a change of server
            default -> MigrationText.refusal(texts, ExodusFlow.Step.RECEIPT, reason);
        };
    }

    /** Why a step on the old master failed. */
    @NonNull
    public static String former(@NonNull StringSource texts, @NonNull RuinFlow.Step step, @Nullable String reason) {
        if (reason == null) return texts.string(R.string.emergency_refused_other, "?");
        if (step == RuinFlow.Step.LOGIN) {
            switch (reason) {
                case "invalid":
                    return texts.string(R.string.login_error_invalid);
                case "otp":
                    // only without T10-rest: the password login has no page for the second factor
                    return texts.string(R.string.former_refused_login_otp);
                case "erased":
                    return texts.string(R.string.rest_login_erased);
                case "keysNotNoted":
                    return texts.string(R.string.login_error_keys_not_noted);
                case "pendingExpired":
                    return texts.string(R.string.login_error_pending_expired);
                case "cancelled":
                    return texts.string(R.string.login_error_cancelled);
                case "loginDisabled":
                case "systemDisabled":
                    return texts.string(R.string.login_error_disabled);
                case "locked":
                    return texts.string(R.string.login_error_locked);
                case "blocked":
                    return texts.string(R.string.login_error_blocked);
                case "arrivalRequired":
                    return texts.string(R.string.login_error_arrival_required);
                default:
                    break;
            }
        }
        return switch (reason) {
            case RuinFlow.SECONDARY -> texts.string(R.string.former_refused_secondary);
            case "unknown" -> texts.string(R.string.former_refused_unknown);
            case "notReplaced" -> texts.string(R.string.former_refused_not_replaced);
            case "notFrozen" -> texts.string(R.string.former_refused_not_frozen);
            case "returnClosed" -> texts.string(R.string.former_refused_return_closed);
            case "noEmergency" -> texts.string(R.string.former_refused_no_emergency);
            // the password and the code typed are the old master's, as at step 3 of a change of server
            default -> MigrationText.refusal(texts, ExodusFlow.Step.EXPORT, reason);
        };
    }
}
