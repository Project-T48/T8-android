package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.outbox.Outbox;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.result;

import java.util.function.Function;

/**
 * The server a conversation is held on (HiF DISCUSSION.md, owner, 2026-11-17): what the chat screen asks of it, so
 * that the same screen can talk to the main server or to a favourite instance. The main server is
 * {@link ChatServers#main()}; nothing of one server is ever used for another (two servers may give the same id to two
 * different things, which is why every key of a server's data holds its {@link #address()}).
 */
public interface ChatServer {

    /** Its canonical address; {@code ""} for the main server, whose data keeps its historical keys. */
    @NonNull
    String address();

    /** The account's id there; {@code null} when not known yet. */
    @Nullable
    String idUser();

    /** The keys of a group connected there; {@code null} before they arrive or once the group is left. */
    @Nullable
    modelKeyGroupUser groupKey(@NonNull String idGroup);

    /** Relays a message on its stream; {@code false} when no stream is open there. */
    boolean relay(@NonNull modelMessageGroup message);

    /** Runs a call to that server off the main thread; {@code answer} is called on the main thread. */
    <T> void call(@NonNull Function<clientT7, result<T>> call, @NonNull t8Call.onResult<T> answer);

    /** Its offline send queue: a text waits there until that server records it. */
    @NonNull
    Outbox outbox();
}
