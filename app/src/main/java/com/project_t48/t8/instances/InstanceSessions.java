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
import com.project_t48.t8.session.GroupRegistry;
import com.project_t48.t8.session.MemoryAvatarCache;
import com.project_t48.t8.session.ReportRegistry;
import com.project_t48.t8.session.StreamState;
import com.project_t48.t8.session.StreamUserDirectory;
import com.project_t48.t8.session.UserRequester;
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

        Held(@NonNull String server) {
            chatServer = new FavouriteChatServer(server, () -> {
            });
            session = new ChatSession(new StreamState(),
                    new StreamUserDirectory(new Profiles(server), () -> Looper.myLooper() == Looper.getMainLooper()),
                    new GroupRegistry(), new MemoryAvatarCache(), new ReportRegistry(),
                    idGroup -> InstanceStreams.groupKey(server, idGroup) != null);
        }
    }

    private static final Map<String, Held> HELD = new ConcurrentHashMap<>();

    private InstanceSessions() {
    }

    @NonNull
    private static Held held(@NonNull String server) {
        return HELD.computeIfAbsent(InstanceKey.server(server), Held::new);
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
        final Held held = HELD.get(InstanceKey.server(server));
        if (held != null) held.onProfiles.remove(listener);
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
        final Held held = HELD.get(InstanceKey.server(server));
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
    private static final class Profiles implements UserRequester {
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
