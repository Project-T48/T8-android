package com.project_t48.t8.fonction;

import com.projectt48.T6.model.modelGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.client.AppAccount;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T7.account.CircleRule;
import com.projectt48.T7.account.MediaKind;
import com.projectt48.T7.chat.UserDirectory;

import java.util.List;

/**
 * A user's circle rights, <b>as HiF computed them</b> (owner's decision, 2026-11-09: HiF is the only source of
 * truth). Since phase 5 of HiF T8-VERS-T7.md, the rule is T7's ({@link CircleRule}, read through {@code
 * AppAccount.state()}); this class only keeps the passage through the chat session and Android's resource identifiers
 * ({@code R.integer.IMAGE}…).
 *
 * <p>As long as HiF has said nothing, the rule is not resolved ({@link #isResolved()}) and returns zero values: no
 * right is invented by the application. The server applies its own in any case.
 */
public class fonctionCompilCircleRule {

    @NonNull
    private final CircleRule rule;

    /**
     * @param session the user's profile is read in the chat session
     */
    public fonctionCompilCircleRule(@NonNull ChatSession session, @Nullable String idUser) {
        this.rule = AppAccount.state().rule(session.users(), idUser);
    }

    /** The same in this group: in its own personal space the account has the rights of the Masters. */
    public fonctionCompilCircleRule(@NonNull ChatSession session, @Nullable String idUser, @Nullable modelGroup group) {
        this.rule = AppAccount.state().ruleIn(session.users(), idUser, group);
    }

    /**
     * A user's rule from what it is given. The tests build it this way, without preferences or stream.
     *
     * @param circles the catalogue of circles, or {@code null} as long as it is not received
     * @param rights  the rights computed by HiF, for the signed-in user; {@code null} otherwise
     */
    fonctionCompilCircleRule(@NonNull UserDirectory users, @Nullable String idUser, @Nullable List<modelCircle> circles,
                             @Nullable modelCircleRights rights) {
        this.rule = CircleRule.of(users.await(idUser), circles, rights);
    }

    /** The display time of an author's messages, without reading the catalogue of circles: each chat row asks for it. */
    public static long timeDisplayOf(@NonNull ChatSession session, @Nullable String idUser) {
        return AppAccount.state().timeDisplayOf(session.users(), idUser);
    }

    /** True when HiF has told the circle held and the catalogue knows it. */
    public boolean isResolved() {
        return rule.isResolved();
    }

    /** The catalogue's circle that carries this identifier, {@code null} if it is unknown. */
    @Nullable
    public modelCircle getModelForCircle(@Nullable String idCircle) {
        return rule.circle(idCircle);
    }

    /** The circle held, computed by HiF; {@code null} as long as HiF has not told it or the catalogue is missing. */
    @Nullable
    public modelCircle getActualCircle() {
        return rule.actualCircle();
    }

    /** The law level of the circle held, 0 if it is not known. */
    public int getLawnLevel() {
        return rule.lawLevel();
    }

    /** The display time of messages, in milliseconds; 0 as long as HiF has not told it. */
    public long getTimeDisplayMessageRule() {
        return rule.timeDisplay();
    }

    /** The maximum size of a media, in MB (signed-in user). */
    public int getSizeRule() {
        return rule.sizeMegabytes();
    }

    /** An image's ceiling in bytes, to compare it with a file's real length. */
    public long getSizeRuleBytes() {
        return rule.sizeBytes();
    }

    /** The duration ceiling of a video or a sound, in minutes: the display hours read as minutes. */
    public long getMediaDurationRuleMinutes() {
        return rule.mediaDurationMinutes();
    }

    /** The forms of a message this circle opens (HiF FORMATS.md): the classic one and the text card always. */
    @NonNull
    public List<com.projectt48.T6.model.format.enumMessageFormat> openFormats() {
        return com.projectt48.T7.chat.MessageFormats.open(rule);
    }

    /** The duration ceiling of a media, in minutes, for a display time in milliseconds (hours → minutes). */
    public static long mediaDurationLimitMinutes(long displayMs) {
        return CircleRule.mediaDurationLimitMinutes(displayMs);
    }

    /** A video's duration in minutes, rounded up. */
    public static long videoDurationMinutes(long durationMs) {
        return CircleRule.videoDurationMinutes(durationMs);
    }

    /** An image's size in MB, rounded up. */
    public static long imageSizeMegabytes(long bytes) {
        return CircleRule.imageSizeMegabytes(bytes);
    }

    /** The number of media of a message (signed-in user). */
    public int getNumberRule() {
        return rule.mediaCount();
    }

    /** The number of users of a private conversation (signed-in user). */
    public int getNumberUserConversRule() {
        return rule.conversationMembers();
    }

    /**
     * True if the circle held allows sending this type of media ({@code R.integer.IMAGE}, {@code VIDEO}, {@code
     * SON}).
     *
     * @param defaultValue the answer as long as HiF has not returned the rights
     */
    public boolean infoCircleWs(int valeurRecherche, boolean defaultValue) {
        // resource identifiers are no longer compile-time constants since AGP 8: no switch
        if (valeurRecherche == R.integer.IMAGE) return rule.grants(MediaKind.IMAGE, defaultValue);
        if (valeurRecherche == R.integer.VIDEO) return rule.grants(MediaKind.VIDEO, defaultValue);
        if (valeurRecherche == R.integer.SON) return rule.grants(MediaKind.SOUND, defaultValue);
        return defaultValue;
    }
}
