package com.project_t48.t8.identity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.StringSource;
import com.projectt48.T7.api.identity;
import com.projectt48.T7.identity.ExodusFlow;

/** The sentences of the change-of-server screen: what each step does, and why one failed. */
public final class MigrationText {

    private MigrationText() {
    }

    @NonNull
    public static String step(@NonNull StringSource texts, @NonNull ExodusFlow.Step step) {
        switch (step) {
            case IDENTITY:
                return texts.string(R.string.migration_step_identity);
            case TOKEN:
                return texts.string(R.string.migration_step_token);
            case EXPORT:
                return texts.string(R.string.migration_step_export);
            case RECEIPT:
                return texts.string(R.string.migration_step_receipt);
            case MOVE:
                return texts.string(R.string.migration_step_move);
            default:
                return texts.string(R.string.migration_step_complete);
        }
    }

    /**
     * Why a step failed. The same reason can mean another thing on each server: a refused password at step 3 is the
     * current one, at step 4 the new one.
     */
    @NonNull
    public static String refusal(@NonNull StringSource texts, @NonNull ExodusFlow.Step step, @Nullable String reason) {
        if (reason == null) return texts.string(R.string.migration_refused_other, "?");
        if (reason.startsWith(identity.DOCUMENT_REFUSED)) {
            final String why = reason.substring(identity.DOCUMENT_REFUSED.length());
            if ("INCOMPATIBLE".equals(why)) return texts.string(R.string.migration_refused_incompatible);
            return texts.string(R.string.migration_refused_document, why);
        }
        if (identity.excludedUntil(reason) > 0) return texts.string(R.string.migration_refused_excluded);
        switch (reason) {
            case "incompatible":
                return texts.string(R.string.migration_refused_incompatible);
            case "network":
                return texts.string(R.string.migration_refused_network);
            case "maintenance":
                return texts.string(R.string.migration_refused_maintenance);
            case "obsolete":
                return texts.string(R.string.migration_refused_obsolete);
            case "session":
            case "renewalRefused":
                return texts.string(R.string.migration_refused_session);
            case "password":
                return step == ExodusFlow.Step.EXPORT ? texts.string(R.string.migration_refused_password)
                        : texts.string(R.string.migration_refused_new_password);
            case "self":
            case "selfMaster":
                return texts.string(R.string.migration_refused_self);
            case "aud":
                return texts.string(R.string.migration_refused_address);
            case "server_full":
                return texts.string(R.string.migration_refused_full);
            case "server_busy":
                return texts.string(R.string.migration_refused_busy);
            case "emailTaken":
                return texts.string(R.string.migration_refused_email);
            case "registrationClosed":
            case "pending":
            case "refused":
                return texts.string(R.string.migration_refused_registration);
            case "unknown":
                return texts.string(R.string.migration_refused_not_master);
            case "expired":
                return texts.string(R.string.migration_refused_expired);
            case "none":
            case "code":
                return step == ExodusFlow.Step.COMPLETE ? texts.string(R.string.migration_refused_not_awaited)
                        : texts.string(R.string.migration_refused_restart);
            case "identity":
                return texts.string(R.string.migration_refused_identity);
            case "otp":
                return texts.string(R.string.migration_refused_otp);
            case "otpCode":
                return texts.string(R.string.migration_refused_otp_code);
            case "frozen":
                return texts.string(R.string.migration_refused_frozen);
            case "arriving":
                return texts.string(R.string.login_error_arriving);
            default:
                return texts.string(R.string.migration_refused_other, reason);
        }
    }
}
