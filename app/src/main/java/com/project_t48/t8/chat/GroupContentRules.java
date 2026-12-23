package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelGroup;

import java.util.EnumSet;
import java.util.Map;

/**
 * The content restriction of a group as T8 applies it before sending anything (HiF APRES-TESTS.md §3): the kinds its
 * creator forbade at its creation. HiF refuses the same things; checking here first spares a round trip and says why.
 * The circle rights are checked on their own, where they always were: the stricter of the two wins.
 *
 * <p>Pure: tested alone.
 */
public final class GroupContentRules {

    private GroupContentRules() {
    }

    /** May this kind be posted in the group? A group not known yet forbids nothing: HiF still decides. */
    public static boolean allows(@Nullable modelGroup group, @NonNull enumGroupContent kind) {
        return group == null || group.allows(kind);
    }

    /**
     * What a text breaks in this group, if anything: {@link enumGroupContent#text} for any text where text is
     * forbidden, {@link enumGroupContent#link} for a text holding a link where links are; {@code null} otherwise. An
     * empty text breaks nothing: the message is a media alone.
     */
    @Nullable
    public static enumGroupContent refusedText(@Nullable modelGroup group, @Nullable CharSequence text) {
        if (group == null || text == null || text.toString().isBlank()) return null;
        if (!group.allows(enumGroupContent.text)) return enumGroupContent.text;
        if (!group.allows(enumGroupContent.link) && enumGroupContent.containsLink(text.toString())) {
            return enumGroupContent.link;
        }
        return null;
    }

    /** The kind of content of a media, {@code null} for none. */
    @Nullable
    public static enumGroupContent of(@Nullable enumRefMedia media) {
        if (media == null) return null;
        return switch (media) {
            case simpleImage -> enumGroupContent.image;
            case simpleVideo -> enumGroupContent.video;
            case simpleSound -> enumGroupContent.sound;
            case complexMap -> enumGroupContent.location;
            // the cards HiF lays in the chat (CONTENUS-CHAT.md): what the group allows for their content
            case complexSurvey, complexSurveyResult -> enumGroupContent.survey;
            case complexEvent -> enumGroupContent.event;
        };
    }

    /**
     * The sentence for a refusal of {@code insertMessage} or {@code updateMessage} that HiF gives for the content
     * restriction ({@code forbidden_text}, {@code forbidden_link}); 0 for any other reason.
     */
    @StringRes
    public static int refusalOf(@Nullable String reason) {
        if (com.projectt48.T7.api.messages.REASON_FORBIDDEN_TEXT.equals(reason)) {
            return R.string.group_content_forbidden_text;
        }
        if (com.projectt48.T7.api.messages.REASON_FORBIDDEN_LINK.equals(reason)) {
            return R.string.group_content_forbidden_link;
        }
        if (com.projectt48.T7.records.serverResponse.REASON_CONVERSATION_LOCKED.equals(reason)) {
            return R.string.conversation_locked_refused;
        }
        return 0;
    }

    /** May this media be posted in the group? */
    public static boolean allowsMedia(@Nullable modelGroup group, @Nullable enumRefMedia media) {
        final enumGroupContent kind = of(media);
        return kind == null || allows(group, kind);
    }

    /** The sentence that says the group forbids this kind. */
    @StringRes
    public static int refusal(@NonNull enumGroupContent kind) {
        return switch (kind) {
            case text -> R.string.group_content_forbidden_text;
            case link -> R.string.group_content_forbidden_link;
            case image -> R.string.group_content_forbidden_image;
            case video -> R.string.group_content_forbidden_video;
            case sound -> R.string.group_content_forbidden_sound;
            case location -> R.string.group_content_forbidden_location;
            case event, survey -> R.string.group_content_forbidden_other;
        };
    }

    /**
     * The kinds a creator forbids, from the boxes of the creation form: every kind whose box is not ticked. A kind
     * without a box is allowed.
     */
    @NonNull
    public static EnumSet<enumGroupContent> forbiddenFrom(@NonNull Map<enumGroupContent, Boolean> allowed) {
        final EnumSet<enumGroupContent> forbidden = EnumSet.noneOf(enumGroupContent.class);
        for (Map.Entry<enumGroupContent, Boolean> box : allowed.entrySet()) {
            if (!Boolean.TRUE.equals(box.getValue())) forbidden.add(box.getKey());
        }
        return forbidden;
    }

    /** A group that forbids every kind could never hold anything: HiF refuses it, the form says so first. */
    public static boolean forbidsEverything(@NonNull EnumSet<enumGroupContent> forbidden) {
        return forbidden.size() == enumGroupContent.values().length;
    }
}
