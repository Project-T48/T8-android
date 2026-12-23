package com.project_t48.t8.instances;

import com.projectt48.T7.api.reports;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.StringSource;

/**
 * What the view of another instance says after a vote or a report (HiF DISCUSSION.md phase 4): the instance decides,
 * by its own points and circles; T8 only reads its answer. Pure.
 */
final class InstanceActions {

    private InstanceActions() {
    }

    /**
     * The sentence of a vote on {@code instance}: HiF answers {@code ok}, {@code exist} (already voted) or
     * {@code author} (own message), or fails with {@code points} or {@code circle13}.
     */
    @NonNull
    static String vote(@NonNull StringSource strings, @NonNull String instance, boolean successful,
                       @Nullable String code, @Nullable String reason) {
        if (successful) {
            if ("exist".equals(code)) return strings.string(R.string.instance_view_vote_exists);
            if ("author".equals(code)) return strings.string(R.string.instance_view_vote_own);
            return strings.string(R.string.instance_view_voted, instance);
        }
        if ("points".equals(reason)) return strings.string(R.string.instance_view_vote_points, instance);
        if ("circle13".equals(reason)) return strings.string(R.string.instance_view_out_of_reach, instance);
        return strings.string(R.string.instance_view_vote_failed, instance);
    }

    /**
     * The sentence of a report on {@code instance}; {@code null} for a failure the view explains itself
     * ({@code InstanceText}). HiF answers {@code reportExist}, {@code interrupted}, {@code circle13} or {@code points},
     * as the main server's dialog reads them.
     */
    @Nullable
    static String report(@NonNull StringSource strings, @NonNull String instance, boolean successful,
                         @Nullable String code, @Nullable String reason) {
        final String said = successful ? code : reason;
        if ("reportExist".equals(said)) return strings.string(R.string.instance_view_report_exists);
        if (reports.INTERRUPTED.equals(said)) return strings.string(R.string.report_dialog_interrupted);
        if ("circle13".equals(said)) return strings.string(R.string.instance_view_out_of_reach, instance);
        if ("points".equals(said)) return strings.string(R.string.instance_view_report_points, instance);
        return successful ? strings.string(R.string.instance_view_reported, instance) : null;
    }
}
