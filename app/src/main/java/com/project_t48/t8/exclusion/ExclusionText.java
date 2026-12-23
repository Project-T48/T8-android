package com.project_t48.t8.exclusion;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.StringSource;
import com.projectt48.T6.enums.enumGroupExclusion;
import com.projectt48.T6.model.modelGroupExclusion;

/** The words of the history of the bans (HiF BANNISSEMENTS.md): what happened, then by whom. Pure. */
final class ExclusionText {

    private ExclusionText() {
    }

    /** What happened to the account itself: « Banni du groupe : Les jardins ». */
    @NonNull
    static String mine(@NonNull StringSource texts, @NonNull modelGroupExclusion line) {
        final String group = group(texts, line);
        return switch (line.kind()) {
            case banned -> texts.string(R.string.group_banned_notification_title, group);
            case removed -> texts.string(R.string.group_excluded_notification_title, group);
            case lifted -> texts.string(R.string.exclusion_lifted_title, group);
        };
    }

    /** What happened to someone else in a group the account created: « Ben a été banni de Les jardins ». */
    @NonNull
    static String others(@NonNull StringSource texts, @NonNull modelGroupExclusion line) {
        final String who = line.userName() == null || line.userName().isBlank()
                ? texts.string(R.string.exclusion_someone) : line.userName();
        final String group = group(texts, line);
        return switch (line.kind()) {
            case banned -> texts.string(R.string.exclusion_other_banned, who, group);
            case removed -> texts.string(R.string.exclusion_other_removed, who, group);
            case lifted -> texts.string(R.string.exclusion_other_lifted, who, group);
        };
    }

    /** By whom: « Par vous », « Par Ana », « Par la modération du serveur : Mona ». */
    @NonNull
    static String by(@NonNull StringSource texts, @NonNull modelGroupExclusion line, @NonNull String me) {
        final String name = line.actorName() == null ? "" : line.actorName().strip();
        if (me.equals(line.idActor())) return texts.string(R.string.exclusion_by_you);
        if (line.moderation()) {
            return name.isEmpty() ? texts.string(R.string.exclusion_by_moderation)
                    : texts.string(R.string.exclusion_by_moderator, name);
        }
        return name.isEmpty() ? texts.string(R.string.exclusion_by_creator) : texts.string(R.string.exclusion_by, name);
    }

    @NonNull
    static String group(@NonNull StringSource texts, @NonNull modelGroupExclusion line) {
        return line.groupName() == null || line.groupName().isBlank() ? texts.string(R.string.exclusion_group_unnamed)
                : line.groupName();
    }

    /** Can this line be followed by a reason? A lifted ban carries none. */
    static boolean hasReason(@NonNull modelGroupExclusion line) {
        return line.kind() != enumGroupExclusion.lifted && line.reason() != null && !line.reason().isBlank();
    }
}
