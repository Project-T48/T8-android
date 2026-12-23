package com.project_t48.t8.webSocket;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.StringSource;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;

/**
 * What the account banned or taken out of a group is told: by whom (owner, 2026-12-23). The creator of the group, or
 * HiF's moderator, who may act in a group it did not create (HiF ROLES.md §7).
 */
record ExclusionLine(@NonNull String title, @NonNull String text) {

    /**
     * @param action  {@code banned} or {@code delete}
     * @param group   the name of the group, to show
     * @param by      the name of who acted, empty when it is not known
     * @param creator who acted created the group; {@code null} when the application no longer knows its creator
     */
    @NonNull
    static ExclusionLine of(@NonNull StringSource texts, @NonNull enumRefActionGroupSuivi action, @NonNull String group,
                            @NonNull String by, @Nullable Boolean creator) {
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
        if (who.isEmpty()) return new ExclusionLine(title, texts.string(R.string.group_excluded_notification_text));
        return new ExclusionLine(title, texts.string(banned ? R.string.group_banned_notification_by
                : R.string.group_excluded_notification_by, who));
    }
}
