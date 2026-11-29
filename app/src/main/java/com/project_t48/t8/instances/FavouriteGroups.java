package com.project_t48.t8.instances;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.T8Context;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.followedGroups;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.Collections;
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

    /**
     * What one favourite gives the tabs; {@code requests} are its requests waiting for an answer (as the main server's
     * « Demandes »), {@code tied} every group the account is tied to there (the groups those requests name).
     */
    public record Lists(@NonNull String server, @NonNull List<modelGroup> followed, @NonNull List<modelGroup> publics,
                        @NonNull List<modelGroup> protecteds, @NonNull List<modelGroup> privates,
                        @NonNull List<modelRequestGroup> requests, @NonNull List<modelGroup> tied) {
    }

    private static final Set<BiConsumer<String, modelGroup>> JOINED = new CopyOnWriteArraySet<>();
    private static final Set<BiConsumer<String, String>> LEFT = new CopyOnWriteArraySet<>();

    private FavouriteGroups() {
    }

    /** Reads the groups of each favourite that has its stream; each favourite's lists on the main thread. */
    public static void load(@NonNull Consumer<Lists> each) {
        AppInstances.worker().execute(() -> {
            for (String server : AppInstances.live()) {
                final result<Lists> read = AppInstances.callNow(server, (client, idUser) -> read(server, client, idUser));
                if (read.successful() && read.value() != null) {
                    final Lists lists = read.value();
                    T8Context.getHandler().post(() -> each.accept(lists));
                } else {
                    Log.w(TAG, "groups of " + server + " not read: " + read.reason());
                }
            }
        });
    }

    /** Reads the groups of one favourite again (something changed on its stream); its lists on the main thread. */
    public static void load(@NonNull String server, @NonNull Consumer<Lists> each) {
        AppInstances.worker().execute(() -> {
            final result<Lists> read = AppInstances.callNow(server, (client, idUser) -> read(server, client, idUser));
            if (read.successful() && read.value() != null) {
                final Lists lists = read.value();
                T8Context.getHandler().post(() -> each.accept(lists));
            }
        });
    }

    @WorkerThread
    @NonNull
    private static result<Lists> read(@NonNull String server, @NonNull clientT7 client, @NonNull String idUser) {
        final result<List<modelGroup>> most = client.groups().mostFollowed(MOST_FOLLOWED);
        final result<followedGroups> followed = client.groups().followedBy(idUser);
        if (!most.successful() && !followed.successful()) return result.failure(most.reason());
        final boolean tiesRead = followed.successful() && followed.value() != null;
        final Lists lists = split(server, idUser, tiesRead ? followed.value().groups() : null,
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

    /**
     * The groups the account follows there (its status « suivi », or no status said), and the most followed ones by
     * type, as the main server's are sorted (no type said: public).
     */
    @NonNull
    static Lists split(@NonNull String server, @NonNull String idUser, @Nullable List<modelGroup> followed,
                       @Nullable List<modelRequestGroup> ties, @Nullable List<modelGroup> most) {
        final List<modelGroup> follows = new ArrayList<>();
        if (followed != null) {
            for (modelGroup group : followed) {
                if (group == null || group.getIdGroup() == null) continue;
                // « never » is what the model says when HiF gave no status for the account: the group is listed as
                // followed; a request, a ban or a refusal is not
                final enumRefActionGroupSuivi status = group.getInfoUser() == null ? null
                        : group.getInfoUser().getUserStatus(idUser);
                if (status == null || status == enumRefActionGroupSuivi.suivi || status == enumRefActionGroupSuivi.never) {
                    follows.add(group);
                }
            }
        }
        final List<modelGroup> publics = new ArrayList<>();
        final List<modelGroup> protecteds = new ArrayList<>();
        final List<modelGroup> privates = new ArrayList<>();
        // G7 (tests of 2026-11-24): a followed group shows in « Suivi » only, not in its type tab as well
        final java.util.Set<String> followedIds = new java.util.HashSet<>();
        for (modelGroup group : follows) followedIds.add(group.getIdGroup());
        if (most != null) {
            for (modelGroup group : most) {
                if (group == null || group.getIdGroup() == null || followedIds.contains(group.getIdGroup())) continue;
                final enumTypeGroup type = group.getTypeGroup();
                if (type == enumTypeGroup.Private) privates.add(group);
                else if (type == enumTypeGroup.Protected) protecteds.add(group);
                else publics.add(group);
            }
        }
        // the requests waiting for an answer, as the main server's « Demandes » shows them (an answer is the creator's)
        final List<modelRequestGroup> requests = new ArrayList<>();
        if (ties != null) {
            for (modelRequestGroup tie : ties) {
                if (tie != null && tie.getIdGroup() != null && tie.getIdUserRequest() != null
                        && tie.getRefActionGroupSuivi() == enumRefActionGroupSuivi.request) {
                    requests.add(tie);
                }
            }
        }
        final List<modelGroup> tied = new ArrayList<>();
        if (followed != null) for (modelGroup group : followed) if (group != null && group.getIdGroup() != null) tied.add(group);
        return new Lists(TempleKey.server(server), Collections.unmodifiableList(follows),
                Collections.unmodifiableList(publics), Collections.unmodifiableList(protecteds),
                Collections.unmodifiableList(privates), Collections.unmodifiableList(requests),
                Collections.unmodifiableList(tied));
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
