package com.project_t48.t8.instances;

import com.project_t48.t8.client.AppAccount;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.chat.ChatServer;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.UiExecutors;
import com.projectt48.T7.chat.Limbo;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.resourceLocation;
import com.projectt48.T7.records.result;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import com.projectt48.T7.chat.TempleKey;

/**
 * The server of a favourite's pane in the bubble (HiF DISCUSSION.md phase 3, owner, 2026-11-17): the account's id
 * there, the keys its stream received, its stream, its calls, its send queue and its files. Nothing of the main server
 * is used: two servers may give one id to two different things.
 */
final class FavouriteChatServer implements ChatServer {

    @NonNull
    private final String server;
    /** Told on the main thread once files were sent there: the pane reads its group again. */
    @NonNull
    private final Runnable afterFiles;

    FavouriteChatServer(@NonNull String server, @NonNull Runnable afterFiles) {
        this.server = TempleKey.server(server);
        this.afterFiles = afterFiles;
    }

    @NonNull
    @Override
    public String address() {
        return server;
    }

    @Nullable
    @Override
    public String idUser() {
        final AppInstances.Entry entry = AppInstances.existing(server);
        return entry == null ? null : entry.link().idUser();
    }

    @Nullable
    @Override
    public modelKeyGroupUser groupKey(@NonNull String idGroup) {
        return InstanceStreams.groupKey(server, idGroup);
    }

    @Override
    public boolean relay(@NonNull modelMessageGroup message) {
        return InstanceStreams.relayMessage(server, message);
    }

    @Override
    public <T> void call(@NonNull Function<clientT7, result<T>> call, @NonNull t8Call.onResult<T> answer) {
        AppInstances.call(server, (client, idUser) -> call.apply(client), outcome -> {
            if (outcome.successful()) answer.onSuccess(outcome.value());
            else answer.onFailure(outcome.reason());
        });
    }

    @Override
    public <T> void callAs(@NonNull BiFunction<clientT7, String, result<T>> call, @NonNull t8Call.onResult<T> answer) {
        AppInstances.call(server, call::apply, outcome -> {
            if (outcome.successful()) answer.onSuccess(outcome.value());
            else answer.onFailure(outcome.reason());
        });
    }

    /** That favourite's own rights; the main server's until it told them (read with its groups and at its stream). */
    @Nullable
    @Override
    public com.projectt48.T6.model.modelCircleRights rights() {
        final com.projectt48.T6.model.modelCircleRights own = InstanceSessions.rights(server);
        return own != null ? own : AppAccount.state().rights();
    }

    @Override
    public boolean announceGroups(@NonNull List<com.projectt48.T6.model.modelGroup> groups) {
        return InstanceStreams.announce(server, groups);
    }

    @NonNull
    @Override
    public Limbo outbox() {
        return InstanceOutboxes.of(server);
    }

    @NonNull
    @Override
    public resourceLocation locate(@Nullable String path) {
        final AppInstances.Entry entry = AppInstances.existing(server);
        // no link to that instance (yet): the public « missing » image, without any token
        if (entry == null) return t8Client.resources(T8Context.getAppContext()).locate(null);
        return entry.client().resources().locate(path);
    }

    @Nullable
    @Override
    public String fileToken() {
        final AppInstances.Entry entry = AppInstances.existing(server);
        return entry == null ? null : entry.session().sessionToken();
    }

    /** Each file in a message of its own, uploaded to that instance's resource server ({@link InstanceUpload}). */
    @Override
    public boolean sendFiles(@NonNull String idGroup, @NonNull List<File> files, @NonNull List<String> names,
                             @NonNull Consumer<String> failed) {
        final List<File> chosen = new ArrayList<>(files);
        final List<String> named = new ArrayList<>(names);
        if (chosen.isEmpty()) return true;
        UiExecutors.io().execute(() -> {
            for (int i = 0; i < chosen.size(); i++) {
                result<String> sent;
                try {
                    sent = InstanceUpload.send(server, idGroup, chosen.get(i), named.get(i));
                } catch (RuntimeException e) {
                    sent = result.failure(InstanceUpload.REFUSED);
                }
                if (!sent.successful()) {
                    final String reason = sent.reason();
                    T8Context.getHandler().post(() -> failed.accept(reason));
                }
            }
            T8Context.getHandler().post(afterFiles);
        });
        return true;
    }
}
