package com.project_t48.t8.instances;

import com.projectt48.T7.temple.ShrineRules;
import com.projectt48.T7.temple.ShrineLists;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.T8Context;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.followedGroups;
import com.projectt48.T7.records.result;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import com.projectt48.T7.chat.TempleKey;

/**
 * The groups of the favourites in the group tabs (owner, 2026-11-17: « réunir dans la vue Suivi, Public, Protected et
 * Private les groupes des serveurs master et slave (favoris) »). Each favourite that has its stream is read as the main
 * server is at startup: the groups the account follows there, its most followed groups sorted by type, and the
 * requests to enter its private groups there (owner, 2026-11-17: « tous les serveurs utilisent le fonctionnement du
 * master »). Each row stays tied to its server: following, opening, leaving such a group or answering such a request
 * happens on that server.
 */
public final class FavouriteGroups {

    private static final String TAG = "FavouriteGroups";
    /** As many most followed groups as the main server gives at startup. */
    private static final int MOST_FOLLOWED = 10;

    private static final Set<BiConsumer<String, modelGroup>> JOINED = new CopyOnWriteArraySet<>();
    private static final Set<BiConsumer<String, String>> LEFT = new CopyOnWriteArraySet<>();

    private FavouriteGroups() {
    }

    /** Reads the groups of each favourite that has its stream; each favourite's lists on the main thread. */
    public static void load(@NonNull Consumer<ShrineLists> each) {
        AppInstances.worker().execute(() -> {
            for (String server : AppInstances.live()) {
                final result<ShrineLists> read = AppInstances.callNow(server, (client, idUser) -> read(server, client, idUser));
                if (read.successful() && read.value() != null) {
                    final ShrineLists lists = read.value();
                    T8Context.getHandler().post(() -> each.accept(lists));
                } else {
                    Log.w(TAG, "groups of " + server + " not read: " + read.reason());
                }
            }
        });
    }

    /** Reads the groups of one favourite again (something changed on its stream); its lists on the main thread. */
    public static void load(@NonNull String server, @NonNull Consumer<ShrineLists> each) {
        AppInstances.worker().execute(() -> {
            final result<ShrineLists> read = AppInstances.callNow(server, (client, idUser) -> read(server, client, idUser));
            if (read.successful() && read.value() != null) {
                final ShrineLists lists = read.value();
                T8Context.getHandler().post(() -> each.accept(lists));
            }
        });
    }

    @WorkerThread
    @NonNull
    private static result<ShrineLists> read(@NonNull String server, @NonNull clientT7 client, @NonNull String idUser) {
        final result<List<modelGroup>> most = client.groups().mostFollowed(MOST_FOLLOWED);
        final result<followedGroups> followed = client.groups().followedBy(idUser);
        if (!most.successful() && !followed.successful()) return result.failure(most.reason());
        final boolean tiesRead = followed.successful() && followed.value() != null;
        final ShrineLists lists = ShrineRules.split(server, idUser, tiesRead ? followed.value().groups() : null,
                tiesRead ? followed.value().requests() : null, most.successful() ? most.value() : null);
        // the creators' profiles, the requesters' and the account's own there, before the rows show
        final Set<String> people = new LinkedHashSet<>();
        people.add(idUser);
        for (List<modelGroup> list : List.of(lists.followed(), lists.publics(), lists.protecteds(), lists.privates(),
                lists.tied())) {
            for (modelGroup group : list) if (group.getIdUser() != null) people.add(group.getIdUser());
        }
        for (modelRequestGroup request : lists.requests()) {
            if (request.getIdUserRequest() != null) people.add(request.getIdUserRequest());
        }
        InstanceSessions.learn(server, client, people);
        // the account's own ties there (a card shows « en attente »), its rights and the reported accounts there
        if (tiesRead) InstanceSessions.ties(server, idUser, followed.value().requests());
        InstanceSessions.learnRules(server, client, idUser);
        // a group accepted since the stream opened is connected now, as the main server's are at startup
        if (tiesRead) InstanceStreams.connectFollowed(server, lists.followed());
        return result.success(lists);
    }

    /** Told on the main thread when the account joined a group of a favourite (the « Suivi » tab adds it). */
    public static void listen(@NonNull BiConsumer<String, modelGroup> joined) {
        JOINED.add(joined);
    }

    public static void unlisten(@NonNull BiConsumer<String, modelGroup> joined) {
        JOINED.remove(joined);
    }

    /** Told on the main thread when the account left a group of a favourite (from its pane or its row). */
    public static void listenLeft(@NonNull BiConsumer<String, String> left) {
        LEFT.add(left);
    }

    public static void unlistenLeft(@NonNull BiConsumer<String, String> left) {
        LEFT.remove(left);
    }

    /** The account left {@code idGroup} on {@code server}: the tabs forget it, its tie goes. */
    public static void left(@NonNull String server, @Nullable String idGroup) {
        if (idGroup == null) return;
        InstanceSessions.tie(server, idGroup, null);
        final String key = TempleKey.server(server);
        T8Context.getHandler().post(() -> {
            for (BiConsumer<String, String> listener : LEFT) listener.accept(key, idGroup);
        });
    }

    /** The account joined {@code group} on {@code server}: its stream connects it, the tabs show it as followed. */
    public static void joined(@NonNull String server, @NonNull modelGroup group) {
        InstanceSessions.tie(server, group.getIdGroup(), enumRefActionGroupSuivi.suivi);
        InstanceStreams.registerGroups(server);
        final String key = TempleKey.server(server);
        T8Context.getHandler().post(() -> {
            for (BiConsumer<String, modelGroup> listener : JOINED) listener.accept(key, group);
        });
    }
}
