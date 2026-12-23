package com.project_t48.t8.client;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.StringSource;
import com.projectt48.T7.api.exclusion;

/**
 * What an account excluded from its server reads at the login (HiF UNDERGROUND.md §6.1): the last tier, the 13th circle,
 * until when, and what is left afterwards. HiF decides and tells the end; T8 only says it.
 */
public final class ExclusionNotice {

    private ExclusionNotice() {
    }

    /** Is this the reason of a call HiF refused because the account is excluded? */
    public static boolean is(@Nullable String reason) {
        return exclusion.REASON.equals(reason);
    }

    /** The sentence for the account of the main server, or {@code null} when it is not excluded there. */
    @Nullable
    public static String text(@NonNull Context context) {
        final long until = t8Client.get(context).exclusion().until();
        return until == 0 ? null : text(StringSource.of(context), MaintenanceNotice.when(until, System.currentTimeMillis()));
    }

    @NonNull
    static String text(@NonNull StringSource texts, @NonNull String until) {
        return texts.string(R.string.excluded_message, until);
    }
}
