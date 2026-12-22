package com.project_t48.t8.fonction;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.appelReseau.callDownloadImageUserWs;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.List;

/**
 * Loads the profiles of a list of users, caches them, then hands back to the screen with what it was waiting for.
 *
 * <p>What the screen is waiting for varies — a group and its display key, a list of groups, a list of requests — but
 * the network call is the same. This is why the return context is carried by the instance and returned as is: this
 * class does not interpret it.
 *
 * <p>It replaces {@code javaCallSelectUserWs}, of which only the transport changed.
 */
public final class fonctionLoadUsers {

    private final Context context;
    /**
     * The chat session: the profiles received are filed in it, and their avatars preloaded in its cache.
     */
    private final ChatSession session;
    private final listener finishedListener;
    private final ArrayList<String> idUsers;

    @Nullable
    private final String idGroup;
    @Nullable
    private final enumRefKeyCommon keyCommon;
    @Nullable
    private final ArrayList<modelGroup> groups;
    @Nullable
    private final ArrayList<modelRequestGroup> requestGroupUsers;

    /**
     * For a group designated by its identifier.
     */
    public fonctionLoadUsers(Context context, ChatSession session, listener finishedListener,
                             ArrayList<String> idUsers, @Nullable String idGroup) {
        this(context, session, finishedListener, idUsers, idGroup, null, null, null);
    }

    /**
     * For a list of groups filed under a display key.
     */
    public fonctionLoadUsers(Context context, ChatSession session, listener finishedListener,
                             ArrayList<String> idUsers, @Nullable enumRefKeyCommon keyCommon,
                             @Nullable ArrayList<modelGroup> groups) {
        this(context, session, finishedListener, idUsers, null, keyCommon, groups, null);
    }

    /**
     * For a list of membership requests.
     */
    public fonctionLoadUsers(Context context, ChatSession session, listener finishedListener,
                             ArrayList<String> idUsers,
                             @Nullable ArrayList<modelRequestGroup> requestGroupUsers) {
        this(context, session, finishedListener, idUsers, null, null, null, requestGroupUsers);
    }

    private fonctionLoadUsers(Context context, ChatSession session, listener finishedListener,
                              ArrayList<String> idUsers,
                              @Nullable String idGroup, @Nullable enumRefKeyCommon keyCommon,
                              @Nullable ArrayList<modelGroup> groups,
                              @Nullable ArrayList<modelRequestGroup> requestGroupUsers) {
        this.context = context;
        this.session = session;
        this.finishedListener = finishedListener;
        this.idUsers = idUsers;
        this.idGroup = idGroup;
        this.keyCommon = keyCommon;
        this.groups = groups;
        this.requestGroupUsers = requestGroupUsers;
    }

    /**
     * What the screen does once the profiles are known.
     */
    public interface listener {

        void FinishedUserForGroup(@Nullable String idGroup, @Nullable enumRefKeyCommon keyCommon,
                                  @Nullable ArrayList<modelGroup> groups);

        void FinishedUserForRequestGroup(@Nullable ArrayList<modelRequestGroup> requestGroupUsers);
    }

    /**
     * Starts the loading. Returns immediately.
     */
    public void send() {
        t8Call.run(() -> t8Client.get(context).users().profiles(idUsers),
                new t8Call.onResult<List<modelUserWs>>() {

                    @Override
                    public void onSuccess(List<modelUserWs> profiles) {
                        cache(profiles);
                        finish();
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        // the screen expects its callback even without a profile: otherwise it would stay
                        // indefinitely on its loading indicator
                        finish();
                    }
                });
    }

    private void cache(@NonNull List<modelUserWs> profiles) {
        final ArrayList<modelUserWs> loaded = new ArrayList<>(profiles);
        for (modelUserWs profile : loaded) {
            session.users().put(profile.getIdUser(), profile);
        }
        if (loaded.isEmpty()) return;

        new callDownloadImageUserWs(context, session.avatars(),
                fonctionModificationInterface.convertDpToPx(context, 50),
                fonctionModificationInterface.convertDpToPx(context, 50))
                .executeOrder(loaded);
    }

    private void finish() {
        if (requestGroupUsers != null) finishedListener.FinishedUserForRequestGroup(requestGroupUsers);
        else finishedListener.FinishedUserForGroup(idGroup, keyCommon, groups);
    }
}
