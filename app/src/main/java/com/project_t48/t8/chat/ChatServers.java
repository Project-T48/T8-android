package com.project_t48.t8.chat;

import com.project_t48.t8.client.AppAccount;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.outbox.AppOutbox;
import com.projectt48.T7.chat.Limbo;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.resourceLocation;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/** The servers the chat screen talks to (HiF DISCUSSION.md); the main server first. */
public final class ChatServers {

    private static final ChatServer MAIN = new Main();

    /**
     * The extra that carries, from one screen to the next, the server it was opened for ({@link ChatServer#address()};
     * missing or {@code ""} for the main server). Every screen of a group reads it (HiF DISCUSSION.md, owner,
     * 2026-11-17: « tous les serveurs utilisent le fonctionnement du master, parcours unique et unifié »).
     */
    public static final String EXTRA_SERVER = "EXTRA_SERVER";

    private ChatServers() {
    }

    /** The main server: the account, its keys, its stream and its send queue, as they always were. */
    @NonNull
    public static ChatServer main() {
        return MAIN;
    }

    /**
     * The server a context belongs to (HiF DISCUSSION.md phase 3): the instance of a pane of the bubble
     * ({@link ServerContext}), the main server otherwise.
     */
    @NonNull
    public static ChatServer of(@Nullable android.content.Context context) {
        final ChatServer pane = ServerContext.serverOf(context);
        return pane != null ? pane : MAIN;
    }

    /** The server of an address: the main server for {@code null} or {@code ""}, else that favourite instance. */
    @NonNull
    public static ChatServer of(@Nullable String address) {
        if (address == null || address.isEmpty()) return MAIN;
        return com.project_t48.t8.instances.InstanceSessions.chatServer(address);
    }

    /** The chat session of a server: the main one, or that instance's own (its ids mean nothing elsewhere). */
    @NonNull
    public static com.project_t48.t8.session.ChatSession session(@NonNull ChatServer server) {
        return server.address().isEmpty() ? T8Context.session()
                : com.project_t48.t8.instances.InstanceSessions.session(server.address());
    }

    /** The session of the server a context belongs to ({@link #of(android.content.Context)}). */
    @NonNull
    public static com.project_t48.t8.session.ChatSession sessionOf(@Nullable android.content.Context context) {
        final com.project_t48.t8.session.ChatSession pane = ServerContext.sessionOf(context);
        return pane != null ? pane : T8Context.session();
    }

    /** A context whose dialogs and views act on {@code server}: {@code base} itself for the main server. */
    @NonNull
    public static android.content.Context context(@NonNull android.content.Context base, @NonNull ChatServer server) {
        return server.address().isEmpty() ? base
                : com.project_t48.t8.instances.InstanceSessions.context(base, server.address());
    }

    /**
     * Every server the account uses now, on the main thread: the main server first, then each favourite that has its
     * stream, in the order chosen (owner, 2026-11-17: « tous les serveurs utilisent le fonctionnement du master »).
     */
    public static void all(@NonNull Consumer<List<ChatServer>> then) {
        com.project_t48.t8.fonction.UiExecutors.io().execute(() -> {
            final List<ChatServer> servers = new ArrayList<>();
            servers.add(MAIN);
            for (String favourite : com.project_t48.t8.instances.AppInstances.live()) servers.add(of(favourite));
            T8Context.getHandler().post(() -> then.accept(servers));
        });
    }

    /** Tags an intent with the server of the screen that opens it ({@link #EXTRA_SERVER}). */
    @NonNull
    public static android.content.Intent tag(@NonNull android.content.Intent intent,
                                             @Nullable android.content.Context from) {
        intent.putExtra(EXTRA_SERVER, of(from).address());
        // opened from the bubble (a service, no activity around it): Android asks for a task of its own
        if (!insideActivity(from)) intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }

    private static boolean insideActivity(@Nullable android.content.Context context) {
        android.content.Context current = context;
        while (current != null) {
            if (current instanceof android.app.Activity) return true;
            if (!(current instanceof android.content.ContextWrapper wrapper)) return false;
            final android.content.Context base = wrapper.getBaseContext();
            if (base == current) return false;
            current = base;
        }
        return false;
    }

    private static final class Main implements ChatServer {

        @NonNull
        @Override
        public String address() {
            return "";
        }

        @Nullable
        @Override
        public String idUser() {
            return fonctionUserPreferences.getIdUserCurrent();
        }

        @Nullable
        @Override
        public modelKeyGroupUser groupKey(@NonNull String idGroup) {
            return fonctionUserPreferences.getCommonKey(idGroup);
        }

        @Override
        public boolean relay(@NonNull modelMessageGroup message) {
            return webSocketHiF.sendMsgMessage(message);
        }

        @Override
        public <T> void call(@NonNull Function<clientT7, result<T>> call, @NonNull t8Call.onResult<T> answer) {
            t8Call.run(() -> call.apply(t8Client.get(T8Context.getAppContext())), answer);
        }

        @Override
        public <T> void callAs(@NonNull BiFunction<clientT7, String, result<T>> call,
                               @NonNull t8Call.onResult<T> answer) {
            final String idUser = idUser();
            t8Call.run(() -> call.apply(t8Client.get(T8Context.getAppContext()), idUser), answer);
        }

        @Nullable
        @Override
        public com.projectt48.T6.model.modelCircleRights rights() {
            return AppAccount.state().rights();
        }

        @Override
        public boolean announceGroups(@NonNull List<com.projectt48.T6.model.modelGroup> groups) {
            if (!T8Context.session().isStreamOpen()) return false;
            webSocketHiF.sendMsgRegisteredGroup(new ArrayList<>(groups));
            return true;
        }

        @NonNull
        @Override
        public Limbo outbox() {
            return AppOutbox.get();
        }

        @NonNull
        @Override
        public resourceLocation locate(@Nullable String path) {
            return t8Client.resources(T8Context.getAppContext()).locate(path);
        }

        @Nullable
        @Override
        public String fileToken() {
            return new com.project_t48.t8.client.sessionStorageAndroid(T8Context.getAppContext()).sessionToken();
        }
    }
}
