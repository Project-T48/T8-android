package com.project_t48.t8.adapter;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.design.StateBanner;
import com.project_t48.t8.fonction.fonctionLoadUsers;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.projectt48.T7.chat.TempleKey;
import com.projectt48.T7.chat.GroupRows;

/**
 * The list of groups of a tab: the public, protected or private groups, the followed groups, or the membership
 * requests, according to the tab's key.
 *
 * <p>The content lives in {@link GroupRows}, which is only read and modified on the display thread: the adding
 * methods prepare their work on a secondary thread (the authors' profiles may have to be requested), then deliver the
 * result in one block. After each change of a list, the adapter publishes a copy of it ({@link
 * ListAdapter#submitList}) and {@link GroupListDiff} is what tells RecyclerView what moved: no more manual
 * announcement, neither for an insertion or a removal, nor for a row to redraw.
 *
 * <p>A row whose object stays the same but whose content changed — the stream marks a reported group on the list's
 * own object — carries a revision number that the model increases ({@link #notifyGroupChanged}): the comparison sees
 * the number change and redraws the row, at the place it has in the list RecyclerView shows.
 */
public class GroupListAdapter extends ListAdapter<GroupRows.Row, RecyclerView.ViewHolder>
        implements fonctionLoadUsers.listener {

    /**
     * What the list shows, according to the tab's key. The mode's rank is the view type.
     */
    private enum Mode {
        /**
         * The public, protected or private groups of a tab.
         */
        GROUPS,
        /**
         * The followed groups: the row opens the group and offers to purge or leave it.
         */
        FOLLOWED,
        /**
         * The membership requests for a private group.
         */
        REQUESTS;

        @NonNull
        static Mode of(@NonNull enumRefKeyCommon refName) {
            if (refName.equals(enumRefKeyCommon.Suivi) || refName.equals(enumRefKeyCommon.Conversations)) {
                return FOLLOWED;
            }
            if (refName.equals(enumRefKeyCommon.RequestPrivateGroup)) return REQUESTS;
            return GROUPS;
        }
    }

    private final GroupRowActions actions;
    /** The groups a favourite's requests name, by {@code TempleKey.of(server, idGroup)}. */
    private final Map<String, modelGroup> instanceGroups = new HashMap<>();
    private final Activity activity;
    /**
     * The chat session: the authors' profiles, their avatars, the stream state.
     */
    private final ChatSession session;
    private final enumRefKeyCommon refName;
    private final Mode mode;
    /**
     * The groups or requests of the tab. Read and modified on the display thread only.
     */
    @NonNull
    private final GroupRows model = GroupRows.create();
    /**
     * The banner of hidden reported groups, decided for the whole list.
     */
    @NonNull
    private final ReportBannerController reportBanner = new ReportBannerController(GroupListAdapter::readReportedAllowed);

    /**
     * @param activity the activity that carries the list
     * @param host     the screen that opens a group and tells failures
     * @param refName  the tab's key: it says what the list shows
     * @param session  the chat session, where profiles and avatars come from
     */
    public GroupListAdapter(@NonNull Activity activity, @NonNull GroupRowActions.Host host,
                            @NonNull enumRefKeyCommon refName, @NonNull ChatSession session) {
        super(new GroupListDiff());
        this.refName = refName;
        this.mode = Mode.of(refName);
        this.activity = activity;
        this.session = session;
        this.actions = new GroupRowActions(activity, host, session);
    }

    /**
     * Always true: T8 hides no group itself any more. HiF does not give the groups of a banished account to an account
     * the thirteenth circle keeps apart from it (HiF APRES-TESTS.md §11), and a report alone no longer hides a group.
     * The banner of hidden groups has therefore nothing left to say.
     */
    private static boolean readReportedAllowed() {
        return true;
    }

    /**
     * Attaches the list to the banner of the page displaying it. To be called on the display thread.
     *
     * <p>The « lire les contenus signalés » setting may have changed since the last display: the list is then
     * redrawn.
     */
    public void attachReportBanner(@NonNull StateBanner banner) {
        reportBanner.attach(banner);
        if (reportBanner.refreshSetting()) {
            model.touchAll();
            publish();
        }
        refreshReportBanner();
    }

    /**
     * Releases the banner of a page that is no longer displayed: it retains the activity.
     */
    public void detachReportBanner() {
        reportBanner.detach();
    }

    /**
     * Decides the « contenus signalés » banner again for the whole list, after each change of it.
     */
    private void refreshReportBanner() {
        reportBanner.update(mode != Mode.REQUESTS ? model.reportedCount() : 0);
    }

    /**
     * Publishes the model's state: RecyclerView receives the difference with what it shows.
     */
    private void publish() {
        submitList(mode == Mode.REQUESTS ? model.requestRows() : model.groupRows());
    }

    /**
     * Replaces the request with its new version. Requests are recognised by their group and the user who made them:
     * the object read back from the preferences is never the list's own.
     *
     * <p>The object may have stayed the same, with another action: the model moves the row to the next revision, it
     * is redrawn in every case.
     */
    private void replaceRequest(@NonNull modelRequestGroup request) {
        activity.runOnUiThread(() -> {
            if (model.replaceRequest(request) >= 0) publish();
        });
    }

    /** A request answered elsewhere (another device of the account, defect D3): its row takes the answer. */
    public void updateRequest(@NonNull modelRequestGroup answer) {
        replaceRequest(answer);
    }

    /**
     * Replaces the group with the same identifier, if it is in the list. The row is redrawn even if the object stayed
     * the same, with other content.
     */
    public void updateItem(@NonNull modelGroup group) {
        activity.runOnUiThread(() -> {
            if (model.replaceGroup(group) < 0) return;
            publish();
            refreshReportBanner();
        });
    }

    /**
     * Redraws the group's row, if the list has one. May be called from any thread.
     *
     * <p>The stream marks a reported group on the list's object: the banner is decided again with it.
     */
    public void notifyGroupChanged(@Nullable String idGroup) {
        activity.runOnUiThread(() -> {
            if (model.touchGroup(idGroup) >= 0) publish();
            refreshReportBanner();
        });
    }

    @Override
    public int getItemViewType(int position) {
        return mode.ordinal();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        final LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        final Mode type = Mode.values()[viewType];
        if (type == Mode.REQUESTS) return UserRequestRowHolder.inflate(inflater, parent, session.avatars());
        return GroupRowHolder.inflate(inflater, parent, type == Mode.FOLLOWED, actions, session,
                reportBanner::isReadAllowed, this::removeById);
    }

    @Override
    public void onBindViewHolder(@NonNull final RecyclerView.ViewHolder holder, int position) {
        final GroupRows.Row shown = getItem(position);
        final Object item = shown.item();
        if (holder instanceof GroupRowHolder row) {
            row.bind(item instanceof modelGroup group ? group : null, shown.server());
        } else {
            bindRequest((UserRequestRowHolder) holder, item instanceof modelRequestGroup request ? request : null,
                    shown.server());
        }
    }

    /**
     * Adds a group, filed under the given key.
     *
     * @param group     the group
     * @param keyCommon the key common
     */
    public void addGroup(@Nullable modelGroup group, enumRefKeyCommon keyCommon) {
        if (group == null) return;
        final ArrayList<modelGroup> one = new ArrayList<>();
        one.add(group);
        addGroups(one, keyCommon);
    }

    /**
     * Adds groups, filed under the list's key.
     *
     * @param temposModelGroups the tempos model groups
     */
    public void addGroup(@Nullable ArrayList<modelGroup> temposModelGroups) {
        addGroups(temposModelGroups, refName);
    }

    /**
     * Groups whose author is known enter the list at once; the others wait for their author's profile, a single
     * request for all.
     *
     * <p>Nothing waits here: {@code await} used to wait up to 5 s per unknown author, which required one thread per
     * call. The sorting relies on what memory already knows ({@code peek}), and missing profiles are requested all at
     * once from {@link fonctionLoadUsers}, which has its own thread. A group whose author is unknown therefore enters
     * at the top of the list when the profile arrives, as did already the one whose author had not answered in time.
     */
    private void addGroups(@Nullable List<modelGroup> incoming, enumRefKeyCommon keyCommon) {
        if (incoming == null || incoming.isEmpty()) return;

        final ArrayList<modelGroup> known = new ArrayList<>();
        final ArrayList<modelGroup> unknown = new ArrayList<>();
        final ArrayList<String> idUsers = new ArrayList<>();
        final String me = com.project_t48.t8.fonction.fonctionUserPreferences.getIdUserCurrent();
        for (modelGroup group : incoming) {
            if (group == null || group.getIdUser() == null) continue;
            // a conversation shows the other person (owner, 2026-12-08): their profile is the one awaited
            final String face = com.project_t48.t8.conversation.ConversationLook.face(group, me);
            if (face == null) continue;
            if (session.users().peek(face) == null) {
                unknown.add(group);
                if (!idUsers.contains(face)) idUsers.add(face);
            } else {
                known.add(group);
            }
        }
        if (!known.isEmpty()) activity.runOnUiThread(() -> insertGroups(known, false));
        if (!idUsers.isEmpty()) {
            new fonctionLoadUsers(activity, session, this, idUsers, keyCommon, unknown).send();
        }
    }

    /**
     * Inserts in one block, on the display thread, the groups the list does not already contain. Groups are compared
     * by identifier: the stream sends again groups already received.
     */
    private void insertGroups(@NonNull List<modelGroup> toAdd, boolean atStart) {
        if (model.insertGroups(toAdd, atStart) == null) return;
        publish();
        refreshReportBanner();
    }

    /**
     * Adds groups of a favourite (owner, 2026-11-17: its groups share the tabs), after the main server's; their
     * creators' profiles are already in that favourite's session ({@code instances.FavouriteGroups}).
     */
    public void addInstanceGroups(@NonNull String server, @Nullable List<modelGroup> groups) {
        if (groups == null || groups.isEmpty() || mode == Mode.REQUESTS || server.isEmpty()) return;
        final List<modelGroup> copy = new ArrayList<>(groups);
        activity.runOnUiThread(() -> {
            if (model.insertGroups(server, copy, false) == null) return;
            publish();
            refreshReportBanner();
        });
    }

    /**
     * Adds the requests of a favourite (owner, 2026-11-17: « tous les serveurs utilisent le fonctionnement du
     * master »): the requests to enter the account's private groups there, answered there. {@code groups} are the
     * groups they name; the requesters' profiles are already in that favourite's session
     * ({@code instances.FavouriteGroups}).
     */
    public void addInstanceRequests(@NonNull String server, @Nullable List<modelRequestGroup> requests,
                                    @Nullable List<modelGroup> groups) {
        if (requests == null || requests.isEmpty() || mode != Mode.REQUESTS || server.isEmpty()) return;
        final List<modelRequestGroup> copy = new ArrayList<>(requests);
        final List<modelGroup> named = groups == null ? List.of() : new ArrayList<>(groups);
        activity.runOnUiThread(() -> {
            for (modelGroup group : named) {
                if (group != null && group.getIdGroup() != null) {
                    instanceGroups.put(TempleKey.of(server, group.getIdGroup()), group);
                }
            }
            if (model.insertRequests(server, copy, false) != null) publish();
        });
    }

    /** The same as {@link #replaceRequest} for a request of a favourite. */
    private void replaceRequest(@NonNull String server, @NonNull modelRequestGroup request) {
        activity.runOnUiThread(() -> {
            if (model.replaceRequest(server, request) >= 0) publish();
        });
    }

    public void addRequest(@Nullable modelRequestGroup requestGroupUser) {
        if (requestGroupUser == null) return;
        final ArrayList<modelRequestGroup> one = new ArrayList<>();
        one.add(requestGroupUser);
        addRequest(one);
    }

    /**
     * Same sorting as {@link #addGroups} for the requests: those whose requester is known enter at once, the others
     * when the profiles arrive.
     */
    public void addRequest(@Nullable ArrayList<modelRequestGroup> requestGroupUsers) {
        if (requestGroupUsers == null || requestGroupUsers.isEmpty()) return;

        final ArrayList<modelRequestGroup> known = new ArrayList<>();
        final ArrayList<modelRequestGroup> unknown = new ArrayList<>();
        final ArrayList<String> idUsers = new ArrayList<>();
        for (modelRequestGroup request : requestGroupUsers) {
            if (request == null || request.getIdUserRequest() == null) continue;
            if (session.users().peek(request.getIdUserRequest()) == null) {
                unknown.add(request);
                if (!idUsers.contains(request.getIdUserRequest())) idUsers.add(request.getIdUserRequest());
            } else {
                known.add(request);
            }
        }
        if (!known.isEmpty()) activity.runOnUiThread(() -> insertRequests(known, false));
        if (!idUsers.isEmpty()) new fonctionLoadUsers(activity, session, this, idUsers, unknown).send();
    }

    private void insertRequests(@NonNull List<modelRequestGroup> toAdd, boolean atStart) {
        if (model.insertRequests(toAdd, atStart) != null) publish();
    }

    /**
     * Removes from the list the group with this identifier, if it is there. May be called from any thread.
     *
     * <p>The row is found by its identifier at the time of removal: the position it had when « quitter » was touched
     * may have changed while the server was answering.
     */
    public void removeById(@Nullable String idGroup) {
        removeById("", idGroup);
    }

    /** The same for the group of one server ({@code ""}: the main server). */
    public void removeById(@NonNull String server, @Nullable String idGroup) {
        activity.runOnUiThread(() -> {
            if (model.removeGroup(server, idGroup) < 0) return;
            publish();
            refreshReportBanner();
        });
    }

    /** The same for a group a favourite's creator deleted: its row and the requests to it, that server's only. */
    public void removeInstanceGroup(@NonNull String server, @Nullable String idGroup) {
        activity.runOnUiThread(() -> {
            final boolean group = model.removeGroup(server, idGroup) >= 0;
            final boolean requests = model.removeRequestsOfGroup(server, idGroup) > 0;
            if (!group && !requests) return;
            publish();
            refreshReportBanner();
        });
    }

    /**
     * Removes the group that a creator deleted: its row, and the membership requests aimed at it. May be called from
     * any thread.
     */
    public void removeDeleted(@Nullable String idGroup) {
        activity.runOnUiThread(() -> {
            final boolean group = model.removeGroup(idGroup) >= 0;
            final boolean requests = model.removeRequestsOfGroup(idGroup) > 0;
            if (!group && !requests) return;
            publish();
            refreshReportBanner();
        });
    }

    /**
     * Finished user for group.
     *
     * @param idGroup   the id group
     * @param keyCommon the key common
     * @param groups    the groups
     */
    @Override
    public void FinishedUserForGroup(String idGroup, enumRefKeyCommon keyCommon, @Nullable ArrayList<modelGroup> groups) {
        if (groups == null) return;
        activity.runOnUiThread(() -> insertGroups(groups, true));
    }

    @Override
    public void FinishedUserForRequestGroup(@Nullable ArrayList<modelRequestGroup> requestGroupUsers) {
        if (requestGroupUsers == null) return;
        activity.runOnUiThread(() -> insertRequests(requestGroupUsers, true));
    }

    /**
     * Binds the row of a membership request for a private group.
     */
    private void bindRequest(@NonNull UserRequestRowHolder row, @Nullable modelRequestGroup requestGroup,
                             @NonNull String server) {
        // a favourite's request: its requester, its group, its avatar and its answer are that server's
        final boolean instance = !server.isEmpty();
        final ChatSession rowSession = instance ? com.project_t48.t8.instances.InstanceSessions.session(server) : session;
        // the requester's profile or the group may be missing: the row is then empty, instead of crashing
        final modelUserWs userRequest = requestGroup == null ? null : instance
                ? rowSession.users().peek(requestGroup.getIdUserRequest())
                : session.users().await(requestGroup.getIdUserRequest());
        final modelGroup group = requestGroup == null || requestGroup.getIdGroup() == null ? null : instance
                ? instanceGroups.get(TempleKey.of(server, requestGroup.getIdGroup()))
                : fonctionUserPreferences.getModelGroupByRequest(requestGroup.getIdGroup(), null);
        if (requestGroup == null || userRequest == null || group == null) {
            row.clear(null);
            return;
        }

        // a banished account keeps its request, with a tag (HiF APRES-TESTS.md §11)
        final String name = rowSession.reports().isSuspended(userRequest.getIdUser())
                ? activity.getString(R.string.tag_13_circle_after, userRequest.getName()) : userRequest.getName();
        final android.content.Context rowContext = instance
                ? com.project_t48.t8.instances.InstanceSessions.context(activity, server) : activity;
        final String title = activity.getString(R.string.group_request_title, group.getName());
        row.bind(userRequest, instance ? title + " · " + com.project_t48.t8.instances.InstanceIdentityView.title(server)
                        : title, name,
                v -> UserRequestRowHolder.openProfile(rowContext, rowSession.users(), v.getRootView(), userRequest),
                instance ? rowContext : null, rowSession.avatars());

        // the buttons are shown again when the recycled row becomes an owner's again
        final String me = instance ? com.project_t48.t8.instances.InstanceSessions.chatServer(server).idUser()
                : fonctionUserPreferences.getIdUserCurrent();
        final boolean owner = me != null && me.equals(group.getIdUser())
                && requestGroup.getRefActionGroupSuivi() == enumRefActionGroupSuivi.request;
        final java.util.function.Consumer<modelRequestGroup> answered = instance
                ? request -> replaceRequest(server, request) : this::replaceRequest;
        row.setActions(owner, owner,
                (progress, position) -> actions.answer(group, userRequest, enumRefActionGroupSuivi.banned,
                        progress, position, answered, server),
                (progress, position) -> actions.answer(group, userRequest, enumRefActionGroupSuivi.suivi,
                        progress, position, answered, server));
    }

}
