package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.client.t8Call;
import com.projectt48.T7.chat.Limbo;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.resourceLocation;
import com.projectt48.T7.records.result;

import java.io.File;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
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

    /**
     * Runs a call that names the account, off the main thread: {@code call} gets that server's client and the
     * account's id there (each server knows the account by an id of its own); {@code answer} is called on the main
     * thread. Every screen asks every server this way (HiF DISCUSSION.md, one path for every server).
     */
    <T> void callAs(@NonNull BiFunction<clientT7, String, result<T>> call, @NonNull t8Call.onResult<T> answer);

    /**
     * The account's circle rights as that server gives them (each HiF sets its circles: limits, costs in places, what
     * may be created); {@code null} when none are known yet.
     */
    @Nullable
    com.projectt48.T6.model.modelCircleRights rights();

    /**
     * The rights in this group: in the account's own personal space those of the Masters, whatever its circle (owner,
     * 2026-12-23); those of its circle everywhere else.
     */
    @Nullable
    default com.projectt48.T6.model.modelCircleRights rightsIn(@Nullable com.projectt48.T6.model.modelGroup group) {
        return com.projectt48.T7.account.SpaceRights.in(rights(), idUser(), group);
    }

    /** The same for a screen that only knows whether the group is the account's own space. */
    @Nullable
    default com.projectt48.T6.model.modelCircleRights rightsIn(boolean ownSpace) {
        final com.projectt48.T6.model.modelCircleRights rights = rights();
        return ownSpace && rights != null && rights.space() != null ? rights.space() : rights;
    }

    /** Announces groups on its stream (« inviter » on a group's card); {@code false} when no stream is open there. */
    boolean announceGroups(@NonNull List<com.projectt48.T6.model.modelGroup> groups);

    /** Its offline send queue: a text waits there until that server records it. */
    @NonNull
    Limbo outbox();

    /** Where a recorded path of that server is read: on its own resource server, whatever the path says. */
    @NonNull
    resourceLocation locate(@Nullable String path);

    /** The account's session token there, sent with its user files only; {@code null} before a session is open. */
    @Nullable
    String fileToken();

    /**
     * Sends files as messages of their own there, when that server does not take the main server's upload (an
     * instance: HiF DISCUSSION.md phase 3). {@code false} for the main server, whose upload stays
     * {@code fonction.fonctionAttachMedia}. {@code failed} hears on the main thread the reason of a file not sent.
     */
    default boolean sendFiles(@NonNull String idGroup, @NonNull List<File> files, @NonNull List<String> names,
                              @NonNull Consumer<String> failed) {
        return false;
    }
}
