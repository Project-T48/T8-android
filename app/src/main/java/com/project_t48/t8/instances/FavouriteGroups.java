package com.project_t48.t8.instances;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.T8Context;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelGroup;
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

/**
 * The groups of the favourites in the group tabs (owner, 2026-11-17: « réunir dans la vue Suivi, Public, Protected et
 * Private les groupes des serveurs master et slave (favoris) »). Each favourite that has its stream is read as the main
 * server is at startup: the groups the account follows there, and its most followed groups sorted by type. Each row
 * stays tied to its server: following, opening or leaving such a group happens on that server.
 */
public final class FavouriteGroups {

    private static final String TAG = "FavouriteGroups";
    /** As many most followed groups as the main server gives at startup. */
    private static final int MOST_FOLLOWED = 10;

    /** What one favourite gives the tabs. */
    public record Lists(@NonNull String server, @NonNull List<modelGroup> followed, @NonNull List<modelGroup> publics,
                        @NonNull List<modelGroup> protecteds, @NonNull List<modelGroup> privates) {
    }

    private static final Set<BiConsumer<String, modelGroup>> JOINED = new CopyOnWriteArraySet<>();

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

    @WorkerThread
    @NonNull
    private static result<Lists> read(@NonNull String server, @NonNull clientT7 client, @NonNull String idUser) {
        final result<List<modelGroup>> most = client.groups().mostFollowed(MOST_FOLLOWED);
        final result<followedGroups> followed = client.groups().followedBy(idUser);
        if (!most.successful() && !followed.successful()) return result.failure(most.reason());
        final Lists lists = split(server, idUser,
                followed.successful() && followed.value() != null ? followed.value().groups() : null,
                most.successful() ? most.value() : null);
        // the creators' profiles and the account's own there, before the rows show
        final Set<String> people = new LinkedHashSet<>();
        people.add(idUser);
        for (List<modelGroup> list : List.of(lists.followed(), lists.publics(), lists.protecteds(), lists.privates())) {
            for (modelGroup group : list) if (group.getIdUser() != null) people.add(group.getIdUser());
        }
        InstanceSessions.learn(server, client, people);
        return result.success(lists);
    }

    /**
     * The groups the account follows there (its status « suivi », or no status said), and the most followed ones by
     * type, as the main server's are sorted (no type said: public).
     */
    @NonNull
    static Lists split(@NonNull String server, @NonNull String idUser, @Nullable List<modelGroup> followed,
                       @Nullable List<modelGroup> most) {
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
        if (most != null) {
            for (modelGroup group : most) {
                if (group == null || group.getIdGroup() == null) continue;
                final enumTypeGroup type = group.getTypeGroup();
                if (type == enumTypeGroup.Private) privates.add(group);
                else if (type == enumTypeGroup.Protected) protecteds.add(group);
                else publics.add(group);
            }
        }
        return new Lists(InstanceKey.server(server), Collections.unmodifiableList(follows),
                Collections.unmodifiableList(publics), Collections.unmodifiableList(protecteds),
                Collections.unmodifiableList(privates));
    }

    /** Told on the main thread when the account joined a group of a favourite (the « Suivi » tab adds it). */
    public static void listen(@NonNull BiConsumer<String, modelGroup> joined) {
        JOINED.add(joined);
    }

    public static void unlisten(@NonNull BiConsumer<String, modelGroup> joined) {
        JOINED.remove(joined);
    }

    /** The account joined {@code group} on {@code server}: its stream connects it, the tabs show it as followed. */
    public static void joined(@NonNull String server, @NonNull modelGroup group) {
        InstanceStreams.registerGroups(server);
        final String key = InstanceKey.server(server);
        T8Context.getHandler().post(() -> {
            for (BiConsumer<String, modelGroup> listener : JOINED) listener.accept(key, group);
        });
    }
}
