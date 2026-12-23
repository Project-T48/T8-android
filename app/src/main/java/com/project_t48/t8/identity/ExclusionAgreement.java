package com.project_t48.t8.identity;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.client.MaintenanceNotice;
import com.project_t48.t8.design.WaveWindow;
import com.projectt48.T7.api.identity;

/**
 * What an account of the 13th circle agrees to before it moves to a server that did not open it (HiF UNDERGROUND.md
 * §6.7): its tier follows it, and it is excluded there until the end. Nothing has left its server yet.
 */
final class ExclusionAgreement {

    private ExclusionAgreement() {
    }

    /**
     * Asks when this is the reason of the refusal.
     *
     * @param again runs the change once more, with the agreement
     * @return is the question asked? The caller says any other reason itself
     */
    static boolean ask(@NonNull Context context, @Nullable String reason, @NonNull String server, @NonNull Runnable again) {
        final long until = identity.excludedUntil(reason);
        if (until == 0) return false;
        final WaveWindow window = WaveWindow.create(context).title(R.string.excluded_title)
                .message(context.getString(R.string.migration_excluded_question, server,
                        MaintenanceNotice.when(until, System.currentTimeMillis())));
        window.action(R.string.migration_excluded_accept, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
            dialog.dismiss();
            again.run();
        });
        window.action(R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("13ème cercle : exclu du nouveau serveur");
        return true;
    }
}
