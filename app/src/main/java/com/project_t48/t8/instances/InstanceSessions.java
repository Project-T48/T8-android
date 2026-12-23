package com.project_t48.t8.instances;

import android.content.Context;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.chat.ChatServer;
import com.project_t48.t8.chat.ServerContext;
import com.project_t48.t8.fonction.UiExecutors;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.session.MemoryAvatarCache;
import com.project_t48.t8.session.StreamState;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelReportedUser;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelUserWs;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import com.projectt48.T7.chat.TempleKey;
import com.projectt48.T7.chat.GroupRegistry;
import com.projectt48.T7.chat.UndergroundRegistry;
import com.projectt48.T7.chat.UserDirectory;
import com.project_t48.t8.chat.ChatState;

/**
 * One chat session per favourite instance for the whole application (HiF DISCUSSION.md phase 3): the profiles, the
 * avatars and the groups of that server only, shared by its pane in the bubble and its rows in the group tabs. Its
 * members' profiles are read on that server (its ids mean nothing on the main server). Forgotten at logout.
 */
public final class InstanceSessions {

    private static final class Held {
        final FavouriteChatServer chatServer;
        final ChatSession session;
        /** Told on the main thread when profiles of that server arrived. */
        final Set<Runnable> onProfiles = new CopyOnWriteArraySet<>();
        /**
         * The account's own ties to groups there (followed, asked, refused, banned), by group: what the main server
         * keeps in its preferences, kept here in memory (a group's card shows « en attente » as on the main server).
         */
        final Map<String, enumRefActionGroupSuivi> ties = new ConcurrentHashMap<>();
        /** The account's circle rights as that server gives them (each HiF sets its circles); null until read. */
        volatile modelCircleRights rights;

        Held(@NonNull String server) {
            chatServer = new FavouriteChatServer(server, () -> {
            });
            session = new ChatSession(new StreamState(),
                    UserDirectory.create(new Profiles(server), () -> Looper.myLooper() == Looper.getMainLooper()),
                    GroupRegistry.create(), new MemoryAvatarCache(), UndergroundRegistry.create(ChatState.clock()),
                    idGroup -> InstanceStreams.groupKey(server, idGroup) != null);
        }
    }

    private static final Map<String, Held> HELD = new ConcurrentHashMap<>();

    private InstanceSessions() {
    }

    @NonNull
    private static Held held(@NonNull String server) {
        return HELD.computeIfAbsent(TempleKey.server(server), Held::new);
    }

    /** The session of {@code server}. */
    @NonNull
    public static ChatSession session(@NonNull String server) {
        return held(server).session;
    }

    /** The server of {@code server}'s chat: its account, keys, stream, calls and files. */
    @NonNull
    public static ChatServer chatServer(@NonNull String server) {
        return held(server).chatServer;
    }

    /** A context whose views read {@code server}'s files and whose dialogs act on it ({@link ServerContext}). */
    @NonNull
    public static ServerContext context(@NonNull Context base, @NonNull String server) {
        final Held held = held(server);
        return new ServerContext(base, held.chatServer, held.session);
    }

    public static void onProfiles(@NonNull String server, @NonNull Runnable listener) {
        held(server).onProfiles.add(listener);
    }

    public static void offProfiles(@NonNull String server, @NonNull Runnable listener) {
        final Held held = HELD.get(TempleKey.server(server));
        if (held != null) held.onProfiles.remove(listener);
    }

    /** The account's tie to {@code idGroup} on {@code server}; {@code null} when it has none known. */
    @androidx.annotation.Nullable
    public static enumRefActionGroupSuivi tieOf(@NonNull String server, @androidx.annotation.Nullable String idGroup) {
        if (idGroup == null) return null;
        final Held held = HELD.get(TempleKey.server(server));
        return held == null ? null : held.ties.get(idGroup);
    }

    /** The account just changed its tie to {@code idGroup} there (it followed, asked, left). */
    public static void tie(@NonNull String server, @androidx.annotation.Nullable String idGroup,
                           @androidx.annotation.Nullable enumRefActionGroupSuivi status) {
        if (idGroup == null) return;
        if (status == null) held(server).ties.remove(idGroup);
        else held(server).ties.put(idGroup, status);
    }

    /** The account's own ties there, as {@code followedBy} gave them (the others' ties are requests to its groups). */
    static void ties(@NonNull String server, @NonNull String idUser,
                     @androidx.annotation.Nullable List<modelRequestGroup> requests) {
        if (requests == null) return;
        final Map<String, enumRefActionGroupSuivi> mine = com.projectt48.T7.temple.ShrineRules.ownTies(idUser, requests);
        final Held held = held(server);
        held.ties.clear();
        held.ties.putAll(mine);
    }

    /** The account's circle rights on {@code server}; {@code null} before that server told them. */
    @androidx.annotation.Nullable
    public static modelCircleRights rights(@NonNull String server) {
        final Held held = HELD.get(TempleKey.server(server));
        return held == null ? null : held.rights;
    }

    /**
     * Reads, with that server's client, what its rules need (in a call already running there): its reported and
     * banished accounts (the thirteenth circle's tags) and the account's circle rights there.
     */
    @WorkerThread
    static void learnRules(@NonNull String server, @NonNull clientT7 client, @NonNull String idUser) {
        final result<List<modelReportedUser>> reported = client.reports().all();
        if (reported.successful() && reported.value() != null) session(server).reports().replaceAll(reported.value());
        final result<modelCircleRights> rights = client.server().rights(idUser);
        if (rights.successful() && rights.value() != null) held(server).rights = rights.value();
    }

    /**
     * The account changed sides of the Underground on {@code server} (HiF UNDERGROUND.md §6.3): its groups, messages, ties
     * and rights there are forgotten. HiF closes that stream; when it opens again, everything is read on the new side.
     */
    static void moved(@NonNull String server) {
        final Held held = HELD.get(TempleKey.server(server));
        if (held == null) return;
        held.session.clear();
        held.ties.clear();
        held.rights = null;
        InstanceStreams.changed(server);
    }

    /** At logout: nothing of another instance is kept. */
    public static void clear() {
        HELD.clear();
    }

    /** Reads, with that server's client, the profiles its session does not know yet (in a call already running there). */
    @WorkerThread
    static void learn(@NonNull String server, @NonNull clientT7 client, @NonNull Collection<String> idUsers) {
        final ChatSession session = session(server);
        final List<String> unknown = new ArrayList<>();
        for (String idUser : idUsers) {
            if (idUser != null && !idUser.isEmpty() && session.users().peek(idUser) == null && !unknown.contains(idUser)) {
                unknown.add(idUser);
            }
        }
        if (unknown.isEmpty()) return;
        final result<List<modelUserWs>> profiles = client.users().profiles(unknown);
        if (profiles.successful() && profiles.value() != null) put(server, profiles.value());
    }

    private static void put(@NonNull String server, @NonNull List<modelUserWs> profiles) {
        final Held held = HELD.get(TempleKey.server(server));
        if (held == null) return;
        final List<modelUserWs> known = new ArrayList<>();
        for (modelUserWs profile : profiles) {
            if (profile != null && profile.getIdUser() != null) known.add(profile);
        }
        if (known.isEmpty()) return;
        held.session.users().putAll(known);
        T8Context.getHandler().post(() -> {
            for (Runnable listener : held.onProfiles) listener.run();
        });
    }

    /** The profiles of that server's members, asked of it. */
    private static final class Profiles implements UserDirectory.Requester {
        private final String server;

        Profiles(@NonNull String server) {
            this.server = server;
        }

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
                if (profiles.successful() && profiles.value() != null) put(server, profiles.value());
            });
        }
    }
}
