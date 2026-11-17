package com.project_t48.t8.instances;

import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.adapter.MessageListAdapter;
import com.project_t48.t8.adapter.adapterViewPagerGroupMessage;
import com.project_t48.t8.chat.ChatController;
import com.project_t48.t8.chat.ChatServer;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.fonction.UiExecutors;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.session.GroupRegistry;
import com.project_t48.t8.session.MemoryAvatarCache;
import com.project_t48.t8.session.ReportRegistry;
import com.project_t48.t8.session.StreamState;
import com.project_t48.t8.session.StreamUserDirectory;
import com.project_t48.t8.session.UserRequester;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelExtraGroupMessage;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUserWs;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The chat of a favourite in its pane of the bubble (HiF DISCUSSION.md phase 3, owner, 2026-11-17: « une seule bulle
 * lorsque c'est fermé, puis lors de l'ouverture une bulle par serveur »). It has its own session — the profiles, the
 * groups, the messages and the avatars of that server only — fed by the stream of that favourite
 * ({@link InstanceStreams}): the groups HiF connected there, the messages, « écrit… », the votes, the edits and the
 * deletions as they arrive. Their messages and the profiles of their members are read over HTTP on that server.
 *
 * <p>All on the main thread, as the listeners of {@link InstanceStreams} are told.
 */
public final class FavouriteChat implements InstanceStreams.Listener {

    @NonNull
    private final String server;
    @NonNull
    private final FavouriteChatServer chatServer;
    @NonNull
    private final ChatSession session;
    @Nullable
    private ChatController chat;
    @Nullable
    private adapterViewPagerGroupMessage tabs;
    /** The groups whose messages were read since the pane exists. */
    private final Set<String> read = new HashSet<>();
    /** The pane is the one the opened bubble shows. */
    private boolean visible;
    /** A group asked before the stream connected it (a notification touched early): shown once it is there. */
    @Nullable
    private String pending;

    public FavouriteChat(@NonNull String server) {
        this.server = InstanceKey.server(server);
        this.chatServer = new FavouriteChatServer(this.server, this::readShownAgain);
        this.session = new ChatSession(new StreamState(),
                new StreamUserDirectory(new Profiles(), () -> Looper.myLooper() == Looper.getMainLooper()),
                new GroupRegistry(), new MemoryAvatarCache(), new ReportRegistry(),
                idGroup -> chatServer.groupKey(idGroup) != null);
    }

    @NonNull
    public String server() {
        return server;
    }

    @NonNull
    public ChatServer chatServer() {
        return chatServer;
    }

    @NonNull
    public ChatSession session() {
        return session;
    }

    /** The pane shows this chat from now on: the groups already connected are taken, then followed. */
    public void attach(@NonNull ChatController chat, @NonNull adapterViewPagerGroupMessage tabs) {
        this.chat = chat;
        this.tabs = tabs;
        InstanceStreams.listen(this);
        take(InstanceStreams.groups(server));
    }

    /** The pane is gone: nothing is followed any more, and nothing of that server counts as shown. */
    public void detach() {
        InstanceStreams.unlisten(this);
        if (visible) InstanceStreams.hidden(server);
        visible = false;
        chat = null;
        tabs = null;
    }

    /** The opened bubble shows this pane, or no longer does: the notifications of its group on screen follow. */
    public void visible(boolean on) {
        visible = on;
        if (on) markShown();
        else InstanceStreams.hidden(server);
    }

    /** Shows the group {@code idGroup} of that server now, or as soon as its stream connects it. */
    public void open(@Nullable String idGroup) {
        if (idGroup == null) return;
        final modelGroup group = session.groups().get(idGroup);
        if (group != null) {
            pending = null;
            display(group);
        } else {
            pending = idGroup;
        }
    }

    /** A group was chosen in the pane's list. */
    public void display(@NonNull modelGroup group) {
        final ChatController view = chat;
        if (view == null) return;
        view.displayGroup(group);
        if (visible && group.getIdGroup() != null) InstanceStreams.showing(server, group.getIdGroup());
    }

    // ------------------------------------------------------------------ the stream of that favourite

    private boolean mine(@NonNull String other) {
        return server.equals(InstanceKey.server(other));
    }

    @Override
    public void changed(@NonNull String other) {
        if (mine(other)) take(InstanceStreams.groups(server));
    }

    @Override
    public void registered(@NonNull String other, @NonNull List<modelGroup> groups) {
        if (mine(other)) take(groups);
    }

    @Override
    public void message(@NonNull String other, @NonNull enumWs flag, @NonNull modelMessageGroup message) {
        if (!mine(other)) return;
        final ChatController view = chat;
        if (view == null) return;
        switch (flag) {
            case notificationMessageWs, presCallMessageWs, removePresCallMessageWs -> view.includeMessageGroup(message);
            case notificationPointMessageAddWs -> pointsChanged(message);
            case notificationUpdateMessageWs -> edited(message);
            default -> {
            }
        }
    }

    @Override
    public void deleted(@NonNull String other, @Nullable String idGroup, @Nullable String idMessage) {
        if (!mine(other)) return;
        final ChatController view = chat;
        if (view != null && idGroup != null && idMessage != null) view.removeMessage(idGroup, idMessage);
    }

    @Override
    public void groupDeleted(@NonNull String other, @Nullable String idGroup) {
        if (!mine(other) || idGroup == null) return;
        session.groups().remove(idGroup);
        read.remove(idGroup);
        final ChatController view = chat;
        if (view != null) view.groupDeleted(idGroup);
        final adapterViewPagerGroupMessage list = tabs;
        if (list != null) list.refresh();
        showFirstIfNone();
    }

    // ------------------------------------------------------------------ what the pane holds

    /**
     * The groups the account follows there, as the stream connected them: the pane shows those (in their order), and
     * reads the messages of each new one. {@code null}: nothing registered yet, the pane keeps what it shows.
     */
    private void take(@Nullable List<modelGroup> groups) {
        final ChatController view = chat;
        final adapterViewPagerGroupMessage list = tabs;
        if (view == null || list == null || groups == null) return;
        final Set<String> ids = new HashSet<>();
        final List<String> creators = new ArrayList<>();
        for (modelGroup group : groups) {
            if (group == null || group.getIdGroup() == null || group.getIdGroup().isEmpty()) continue;
            ids.add(group.getIdGroup());
            if (!session.groups().isConnected(group.getIdGroup())) {
                if (group.getInfoMessage() == null) group.setInfoMessage(new modelExtraGroupMessage());
                session.groups().put(group);
            }
            if (group.getIdUser() != null) creators.add(group.getIdUser());
        }
        for (modelGroup known : session.groups().snapshot()) {
            if (known == null || ids.contains(known.getIdGroup())) continue;
            // left there, or banished: it leaves the pane
            session.groups().remove(known.getIdGroup());
            read.remove(known.getIdGroup());
            view.groupDeleted(known.getIdGroup());
        }
        session.users().request(creators);
        list.refresh();
        for (String idGroup : ids) if (read.add(idGroup)) readMessages(idGroup);
        final String asked = pending;
        if (asked != null && session.groups().isConnected(asked)) open(asked);
        showFirstIfNone();
    }

    /** Reads the messages of a group on that server; those the pane lacks are added. */
    private void readMessages(@NonNull String idGroup) {
        chatServer.call(client -> client.messages().ofGroups(Collections.singletonList(idGroup)),
                new t8Call.onResult<List<modelMessageGroup>>() {
                    @Override
                    public void onSuccess(List<modelMessageGroup> messages) {
                        final ChatController view = chat;
                        if (view == null || messages == null) return;
                        final List<modelMessageGroup> ofGroup = new ArrayList<>();
                        for (modelMessageGroup message : messages) {
                            if (message != null && idGroup.equals(message.getIdGroup())) ofGroup.add(message);
                        }
                        view.mergeMessages(idGroup, ofGroup);
                    }

                    @Override
                    public void onFailure(@Nullable String reason) {
                        // read again at the next change of that server
                        read.remove(idGroup);
                    }
                });
    }

    /** Files were sent there: the group shown is read again, its new messages show. */
    private void readShownAgain() {
        final ChatController view = chat;
        final modelGroup shown = view == null ? null : view.getCurrentGroup();
        if (shown != null && shown.getIdGroup() != null) readMessages(shown.getIdGroup());
    }

    private void showFirstIfNone() {
        final ChatController view = chat;
        final adapterViewPagerGroupMessage list = tabs;
        if (view == null || list == null) return;
        final modelGroup shown = view.getCurrentGroup();
        if (shown != null && session.groups().isConnected(shown.getIdGroup())) return;
        final modelGroup first = list.getItemFirst();
        if (first != null) display(first);
    }

    private void markShown() {
        final ChatController view = chat;
        final modelGroup shown = view == null ? null : view.getCurrentGroup();
        if (shown != null && shown.getIdGroup() != null) InstanceStreams.showing(server, shown.getIdGroup());
    }

    /** The points of a message, as that server publishes them (a vote never takes any away). */
    private void pointsChanged(@NonNull modelMessageGroup message) {
        final modelMessageGroup known = find(message);
        if (known != null) known.setPoints(Math.max(known.getPoints(), message.getPoints()));
        final MessageListAdapter adapter = shownAdapter(message.getIdGroup());
        if (adapter != null) adapter.pointsChanged(message.getIdMessage());
    }

    /** The edits of a message, its latest included. */
    private void edited(@NonNull modelMessageGroup message) {
        final modelMessageGroup known = find(message);
        if (known != null) known.setUpdates(message.getUpdates());
        final MessageListAdapter adapter = shownAdapter(message.getIdGroup());
        if (adapter != null) adapter.textChanged(message.getIdMessage());
    }

    @Nullable
    private modelMessageGroup find(@NonNull modelMessageGroup message) {
        final ArrayList<modelMessageGroup> messages = session.groups().messages(message.getIdGroup());
        if (messages == null || message.getIdMessage() == null) return null;
        synchronized (messages) {
            for (modelMessageGroup item : messages) {
                if (item != null && message.getIdMessage().equals(item.getIdMessage())) return item;
            }
        }
        return null;
    }

    @Nullable
    private MessageListAdapter shownAdapter(@Nullable String idGroup) {
        final ChatController view = chat;
        final modelGroup shown = view == null ? null : view.getCurrentGroup();
        if (shown == null || idGroup == null || !idGroup.equals(shown.getIdGroup())) return null;
        return view.getAdapter(null);
    }

    private void profilesArrived() {
        final adapterViewPagerGroupMessage list = tabs;
        if (list != null) list.refresh();
        final ChatController view = chat;
        if (view != null) view.refreshMessages();
    }

    /** The profiles of that server's members, read on it (its ids mean nothing on the main server). */
    private final class Profiles implements UserRequester {
        @Override
        public boolean canRequest() {
            return true;
        }

        @Override
        public void send(@NonNull List<String> idUsers) {
            final List<String> asked = new ArrayList<>(idUsers);
            UiExecutors.io().execute(() -> {
                final result<List<modelUserWs>> profiles =
                        AppInstances.callNow(server, (client, idUser) -> client.users().profiles(asked));
                if (!profiles.successful() || profiles.value() == null) return;
                final List<modelUserWs> known = new ArrayList<>();
                for (modelUserWs profile : profiles.value()) {
                    if (profile != null && profile.getIdUser() != null) known.add(profile);
                }
                if (known.isEmpty()) return;
                session.users().putAll(known);
                T8Context.getHandler().post(FavouriteChat.this::profilesArrived);
            });
        }
    }
}
