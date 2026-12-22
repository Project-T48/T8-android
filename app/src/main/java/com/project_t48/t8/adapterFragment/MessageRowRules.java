package com.project_t48.t8.adapterFragment;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUserWs;

/**
 * The display rules that the message rows share.
 */
final class MessageRowRules {

    /**
     * The side, in dp, requested for a message row's avatar: the view's.
     */
    private static final int AVATAR_DP = 50;

    private MessageRowRules() {
    }

    /**
     * The avatar of a message's author, hidden when the previous message is from the same author on the same day.
     *
     * <p>The four message rows each had their copy: they read the cache and showed nothing else if the photo was not
     * there yet, the photo being downloaded by the list's adapter, which then refreshed the rows. Each row now loads
     * its own ({@link UserAvatarLoader}), and a row recycled for another author never keeps the previous one's
     * avatar.
     *
     * @param hiddenVisibility {@code INVISIBLE} (its place is kept) or {@code GONE}, depending on the row
     */
    static void showAvatar(@NonNull ChatSession session, @NonNull ImageView image, @Nullable String idUser,
                           boolean hide, int hiddenVisibility) {
        if (hide) {
            UserAvatarLoader.clear(image);
            image.setVisibility(hiddenVisibility);
            return;
        }
        // a recycled row may have hidden the avatar: it is shown again
        image.setVisibility(View.VISIBLE);
        UserAvatarLoader.load(session.avatars(), image, session.users().peek(idUser), AVATAR_DP);
    }

    /**
     * True when the previous message is from the same author, under the same day label: the row does not need to
     * repeat the avatar.
     *
     * @param day         the day label of the displayed message
     * @param previousDay the day label of the previous message, or {@code null} if there is none
     */
    static boolean sameAuthorSameDay(@Nullable String idUser, @Nullable String previousIdUser,
                                     @NonNull String day, @Nullable String previousDay) {
        return previousIdUser != null && previousIdUser.equals(idUser)
                && !day.isEmpty() && day.equals(previousDay);
    }

    /**
     * True when the message opens a new day: it has a message before it, and their day labels differ. The first
     * message of the list has no separator.
     */
    static boolean startsNewDay(int position, @NonNull String day, @Nullable String previousDay) {
        return position - 1 > -1 && previousDay != null && !day.isEmpty() && !day.equals(previousDay);
    }

    /**
     * Opens the message's sheet, when both profiles (one's own and the author's) are known.
     */
    static void openInfo(@NonNull ChatSession session, @NonNull Context context, @NonNull View anchor,
                         @Nullable fonctionT8Dialog.ListenerActionButtonChat listener,
                         @Nullable modelGroup group, @NonNull modelMessageGroup item) {
        // the account on the server of the pane (an instance has its own id for it: HiF DISCUSSION.md phase 3)
        final modelUserWs me = session.users().peek(com.project_t48.t8.chat.ChatServers.of(context).idUser());
        final modelUserWs author = session.users().peek(item.getIdUser());
        if (me == null || author == null) return;
        new fonctionT8Dialog(context, listener).dialogInfoPublic(anchor, me, author, group, item, listener);
    }
}
