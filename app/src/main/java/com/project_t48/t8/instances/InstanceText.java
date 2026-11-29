package com.project_t48.t8.instances;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.StringSource;
import com.projectt48.T7.identity.CrossingFlow;
import com.project_t48.t8.identity.EntryText;

/** The sentences of the instances view and of the favourites. Pure. */
public final class InstanceText {

    private InstanceText() {
    }

    /** Why the content of another instance could not be read or sent. */
    @NonNull
    public static String problem(@NonNull StringSource texts, @Nullable String reason) {
        if (InstanceLink.WRONG_SERVER.equals(reason)) return texts.string(R.string.instance_view_wrong_server);
        if (InstanceLink.KEY_CHANGED.equals(reason)) return texts.string(R.string.instance_view_key_changed);
        if (AppInstances.NOT_VISITED.equals(reason)) return texts.string(R.string.instance_view_not_visited);
        // the same refusals as a visit: the identity is entered there the same way
        return EntryText.refusal(texts, CrossingFlow.Step.ENTER, reason);
    }

    /** « Connexions en temps réel : n sur X », or why there are none. */
    @NonNull
    public static String allowance(@NonNull StringSource texts, int chosen, int allowed) {
        if (allowed <= 0) return texts.string(R.string.instances_live_none);
        return texts.string(R.string.instances_live_count, Math.min(chosen, allowed), allowed);
    }
}
