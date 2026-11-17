package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.outbox.AppOutbox;
import com.project_t48.t8.outbox.Outbox;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.resourceLocation;
import com.projectt48.T7.records.result;

import java.util.function.Function;

/** The servers the chat screen talks to (HiF DISCUSSION.md); the main server first. */
public final class ChatServers {

    private static final ChatServer MAIN = new Main();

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

        @NonNull
        @Override
        public Outbox outbox() {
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
