package com.project_t48.t8.exclusion;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.StringSource;
import com.projectt48.T6.enums.enumGroupExclusion;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.model.modelGroupExclusion;

/**
 * What the account banned or taken out of a group is told: by whom (owner, 2026-12-23). The creator of the group, or
 * HiF's moderator, who may act in a group it did not create (HiF ROLES.md §7).
 */
public record ExclusionLine(@NonNull String title, @NonNull String text) {

    /**
     * @param action  {@code banned} or {@code delete}
     * @param group   the name of the group, to show
     * @param by      the name of who acted, empty when it is not known
     * @param creator who acted created the group; {@code null} when the application no longer knows its creator
     * @param reason  why, when it was written
     */
    @NonNull
    public static ExclusionLine of(@NonNull StringSource texts, @NonNull enumRefActionGroupSuivi action, @NonNull String group,
                            @NonNull String by, @Nullable Boolean creator, @Nullable String reason) {
        final boolean banned = action == enumRefActionGroupSuivi.banned;
        final String who;
        if (Boolean.FALSE.equals(creator)) {
            who = by.isEmpty() ? texts.string(R.string.group_excluded_by_moderation)
                    : texts.string(R.string.group_excluded_by_moderator, by);
        } else {
            who = by;
        }
        final String title = texts.string(banned ? R.string.group_banned_notification_title
                : R.string.group_excluded_notification_title, group);
        final String text = who.isEmpty() ? texts.string(R.string.group_excluded_notification_text)
                : texts.string(banned ? R.string.group_banned_notification_by : R.string.group_excluded_notification_by, who);
        return new ExclusionLine(title, reason == null || reason.isBlank() ? text
                : texts.string(R.string.exclusion_with_reason, text, reason.strip()));
    }

    /** A line of the history that says so, {@code null} for a lifted ban: it is not announced. */
    @Nullable
    public static ExclusionLine of(@NonNull StringSource texts, @NonNull modelGroupExclusion line) {
        if (line.kind() == null || line.kind() == enumGroupExclusion.lifted) return null;
        return of(texts, line.kind() == enumGroupExclusion.banned ? enumRefActionGroupSuivi.banned : enumRefActionGroupSuivi.delete,
                ExclusionText.group(texts, line), line.actorName() == null ? "" : line.actorName(), !line.moderation(), line.reason());
    }
}
