package com.project_t48.t8.instances;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.BuildConfig;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.alerts.AppAlertInbox;
import com.projectt48.T7.herald.HeraldAlert;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.outbox.AppOutbox;
import com.project_t48.t8.webSocket.AlertHandler;
import com.projectt48.T6.enums.enumAlertType;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelAlert;
import com.projectt48.T6.model.modelDeletedWs;
import com.projectt48.T6.model.modelExtraGroupUser;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelKeyPrivateUser;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelMessageWs;
import com.projectt48.T6.model.modelRegisteredGroupsWs;
import com.projectt48.T6.model.modelRemovedUserForGroupWs;
import com.projectt48.T7.api.alerts;
import com.projectt48.T7.api.obsolete;
import com.projectt48.T7.interfaces.streamListener;
import com.projectt48.T7.records.followedGroups;
import com.projectt48.T7.records.missedAlerts;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import com.projectt48.T7.chat.TempleKey;

/**
 * The streams of the favourite instances (HiF APRES-TESTS.md §20 and §21, owner, 2026-11-17: « exactement le même
 * fonctionnement que pour le maître », weak and strong alerts and the real-time exchange). One WebSocket per favourite,
 * within what the account's circle allows (0 for every circle for now: none opens), held while the foreground service
 * runs, like the stream of the main server. Each one works as the main stream does:
 *
 * <ul>
 *   <li>its private keys arrive at the opening (renewed by HiF every day), kept in memory for that server only;</li>
 *   <li>the weak alerts it receives follow the same choices as the main server (the Alerts section's pages, the
 *       setting), each subscription signed with the key of its kind; the strong ones always arrive; the alerts HiF
 *       kept while no session was open are taken back; each alert is checked with that server's keys, seen once by
 *       (address, id), notified, and filed in the Alerts section under that instance; a change of rights there reads
 *       the account's points on that instance again;</li>
 *   <li>the groups the account follows there are registered: their messages arrive live, and their keys let a text
 *       recorded there be relayed at once to the members connected ({@link #relay}).</li>
 * </ul>
 * Every other instance has no stream at all: it is read by HTTP.
 */
public final class InstanceStreams {

    private static final String TAG = "InstanceStreams";

    /** Told on the main thread of what happened on a favourite. */
    public interface Listener {
        /** Something changed there (a group, a deletion, the groups connected): read again. */
        void changed(@NonNull String server);

        /** A message of a group of that server arrived live (a new one, an edit, a vote). */
        default void message(@NonNull String server, @NonNull enumWs flag, @NonNull modelMessageGroup message) {
            changed(server);
        }

        /** HiF connected the groups the account follows there (the stream opened, or a group was followed). */
        default void registered(@NonNull String server, @NonNull List<modelGroup> groups) {
            changed(server);
        }

        /** A message of a group there was deleted by its author. */
        default void deleted(@NonNull String server, @Nullable String idGroup, @Nullable String idMessage) {
            changed(server);
        }

        /** A group there was deleted by its creator. */
        default void groupDeleted(@NonNull String server, @Nullable String idGroup) {
            changed(server);
        }
    }

    /** The wait before a stream that closed is opened again. */
    private static final long RETRY_SECONDS = 60;

    /** What one favourite's stream holds, in memory only. */
    static final class Live {
        final String server;
        volatile @Nullable modelKeyPrivateUser keys;
        /** The keys of the groups connected there, by group. */
        final Map<String, modelKeyGroupUser> groupKeys = new ConcurrentHashMap<>();
        final Set<String> connected = ConcurrentHashMap.newKeySet();
        /** The names of the groups followed there, by group. */
        final Map<String, String> groupNames = new ConcurrentHashMap<>();
        /**
         * The groups HiF connected for the account, in their order, as the stream gave them; {@code null} until the
         * first registration of this opening (the bubble's pane of that server shows them, HiF DISCUSSION.md phase 3).
         */
        volatile @Nullable Map<String, modelGroup> groups;

        Live(@NonNull String server) {
            this.server = server;
        }

        void reset() {
            keys = null;
            groupKeys.clear();
            connected.clear();
            groups = null;
        }

        /** A group the account no longer follows there. */
        void left(@NonNull String idGroup) {
            connected.remove(idGroup);
            groupKeys.remove(idGroup);
            final Map<String, modelGroup> known = groups;
            if (known != null) known.remove(idGroup);
        }

        /** Can a text of this group be relayed now? */
        @Nullable
        String messageKey(@NonNull String idGroup) {
            if (keys == null || !connected.contains(idGroup)) return null;
            final modelKeyGroupUser key = groupKeys.get(idGroup);
            return key == null ? null : key.getMessageKey();
        }
    }

    private static final Set<Listener> LISTENERS = new CopyOnWriteArraySet<>();
    /** The streams wanted, by server; present from the opening until a wanted stop. */
    private static final Map<String, Live> WANTED = new ConcurrentHashMap<>();
    private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8-instance-streams");
        thread.setDaemon(true);
        return thread;
    });
    private static volatile @Nullable String device;

    private InstanceStreams() {
    }

    public static void listen(@NonNull Listener listener) {
        LISTENERS.add(listener);
    }

    public static void unlisten(@NonNull Listener listener) {
        LISTENERS.remove(listener);
    }

    /** Does {@code server} have its stream (wanted, open or about to reopen)? */
    public static boolean live(@NonNull String server) {
        return WANTED.containsKey(TempleKey.server(server));
    }

    /**
     * Opens the streams of the favourites that get one, stops the others. Called by the foreground service (with the
     * id of this device) and whenever the favourites change ({@code null}: the device already known).
     */
    public static void sync(@Nullable String idMachine) {
        if (idMachine != null && !idMachine.isEmpty()) device = idMachine;
        AppInstances.worker().execute(() -> {
            final List<String> live = AppInstances.live();
            for (String server : new ArrayList<>(WANTED.keySet())) if (!live.contains(server)) stop(server);
            if (device == null) return;
            for (String server : live) if (!WANTED.containsKey(server)) open(server);
        });
    }

    /** Stops the stream of one server, for good. */
    public static void stop(@NonNull String server) {
        final String id = TempleKey.server(server);
        final Live live = WANTED.remove(id);
        if (live != null) live.reset();
        final AppInstances.Entry entry = AppInstances.existing(id);
        if (entry != null) entry.client().stream().close();
    }

    /** Stops every stream (the service stops, or the account signs out). */
    public static void stopAll() {
        for (String server : new ArrayList<>(WANTED.keySet())) stop(server);
    }

    // ------------------------------------------------------------------ the real-time exchange

    /**
     * Relays a text that server just recorded to the members connected there, as the main server does; {@code false}
     * without its stream, its keys, or the group connected (the members read it at their next reading).
     */
    @WorkerThread
    public static boolean relay(@NonNull String server, @NonNull String idGroup, @NonNull String idUser,
                                @NonNull String idMessage, @NonNull String text, long date) {
        final Live live = WANTED.get(TempleKey.server(server));
        final AppInstances.Entry entry = AppInstances.existing(server);
        if (live == null || entry == null) return false;
        final String key = live.messageKey(idGroup);
        if (key == null) return false;
        return entry.client().stream().send(enumWs.notificationMessageWs,
                AppOutbox.message(idGroup, idUser, idMessage, text, date, key), null);
    }

    /**
     * The keys of a group connected on that favourite, for the chat of its pane (HiF DISCUSSION.md phase 3);
     * {@code null} without its stream, its keys or the group connected.
     */
    @Nullable
    public static modelKeyGroupUser groupKey(@NonNull String server, @NonNull String idGroup) {
        final Live live = WANTED.get(TempleKey.server(server));
        if (live == null || live.keys == null || !live.connected.contains(idGroup)) return null;
        return live.groupKeys.get(idGroup);
    }

    /**
     * Relays a message of the chat of a favourite's pane on its stream, as the main server's chat does on the main
     * stream (a text just written, « écrit… », a vote, an edit): HiF reads its key to know what it is.
     * {@code false} without the stream, its keys, the group connected or the message's key.
     */
    public static boolean relayMessage(@NonNull String server, @NonNull modelMessageGroup message) {
        final Live live = WANTED.get(TempleKey.server(server));
        final AppInstances.Entry entry = AppInstances.existing(server);
        if (live == null || entry == null || live.keys == null || message.getIdGroup() == null
                || message.getKeyMessage() == null || !live.connected.contains(message.getIdGroup())) return false;
        return entry.client().stream().send(enumWs.notificationMessageWs, message, null);
    }

    /** Announces groups on that favourite's stream, as « inviter » does on the main server's; {@code false} without it. */
    public static boolean announce(@NonNull String server, @NonNull List<modelGroup> groups) {
        final Live live = WANTED.get(TempleKey.server(server));
        final AppInstances.Entry entry = AppInstances.existing(server);
        final modelKeyPrivateUser keys = live == null ? null : live.keys;
        if (entry == null || keys == null || keys.getKeyGroup() == null) return false;
        return entry.client().stream().send(enumWs.registeredGroupsAndKeysWs, new ArrayList<>(groups), keys.getKeyGroup());
    }

    /** Is that favourite's stream open, its keys received (its groups can be opened, whatever the main server's)? */
    public static boolean isOpen(@NonNull String server) {
        final Live live = WANTED.get(TempleKey.server(server));
        return live != null && live.keys != null;
    }

    /** Does the account follow {@code idGroup} on that favourite (connected by its stream)? */
    public static boolean follows(@NonNull String server, @Nullable String idGroup) {
        final Live live = WANTED.get(TempleKey.server(server));
        return live != null && idGroup != null && live.connected.contains(idGroup);
    }

    /**
     * The groups HiF connected for the account on that favourite, in their order; {@code null} before the first
     * registration of its stream (nothing known yet: the pane keeps what it shows).
     */
    @Nullable
    public static List<modelGroup> groups(@NonNull String server) {
        final Live live = WANTED.get(TempleKey.server(server));
        final Map<String, modelGroup> known = live == null ? null : live.groups;
        return known == null ? null : new ArrayList<>(known.values());
    }

    /** Registers again the groups the account follows there (after following one in the view). */
    public static void registerGroups(@NonNull String server) {
        AppInstances.worker().execute(() -> {
            final Live live = WANTED.get(TempleKey.server(server));
            if (live != null) register(live);
        });
    }

    // ------------------------------------------------------------------ the alerts

    /** The choices of weak alerts changed: every favourite's stream tells its server. */
    public static void resubscribe() {
        AppInstances.worker().execute(() -> {
            for (Live live : WANTED.values()) subscribe(live);
        });
    }

    /** A page of the Alerts section came back on: what each favourite kept of its kind comes back too. */
    public static void recover(@NonNull enumAlertType type) {
        AppInstances.worker().execute(() -> {
            for (Live live : WANTED.values()) {
                final modelKeyPrivateUser keys = live.keys;
                final AppInstances.Entry entry = AppInstances.existing(live.server);
                if (keys == null || entry == null) continue;
                final result<missedAlerts> missed = entry.client().alertHistory().missed(0, type);
                if (missed.successful() && missed.value() != null) {
                    merge(live.server, keys, missed.value(), alert -> alert.type() == type);
                }
            }
        });
    }

    @WorkerThread
    private static void subscribe(@NonNull Live live) {
        final modelKeyPrivateUser keys = live.keys;
        final AppInstances.Entry entry = AppInstances.existing(live.server);
        if (keys == null || entry == null) return;
        final Set<String> declined = fonctionUserPreferences.getDeclinedAlerts();
        final boolean weak = fonctionUserPreferences.isWeakAlerts();
        for (enumAlertType type : enumAlertType.values()) {
            if (type.level() != enumAlertType.Level.weak) continue;
            try {
                entry.client().stream().alertSubscription(type,
                        com.projectt48.T7.herald.HeraldCatalogue.receives(type, weak, declined), keys);
            } catch (RuntimeException e) {
                Log.w(TAG, "abonnement " + type + " sur " + live.server + " : " + e);
            }
        }
    }

    /** The alerts that server kept while no session of the account was open there, filed silently. */
    @WorkerThread
    private static void catchUp(@NonNull Live live) {
        AppAlertInbox.get().since(live.server, after -> AppInstances.worker().execute(() -> {
            final modelKeyPrivateUser keys = live.keys;
            final AppInstances.Entry entry = AppInstances.existing(live.server);
            if (keys == null || entry == null) return;
            final result<missedAlerts> missed = entry.client().alertHistory().missed(after);
            if (missed.successful() && missed.value() != null) {
                merge(live.server, keys, missed.value(), alert -> AppAlertInbox.receives(alert.type()));
            } else {
                Log.w(TAG, "historique des alertes de " + live.server + " : " + missed.reason());
            }
        }));
    }

    private static void merge(@NonNull String server, @NonNull modelKeyPrivateUser keys, @NonNull missedAlerts missed,
                              @NonNull java.util.function.Predicate<modelAlert> wanted) {
        final List<HeraldAlert> filed = new ArrayList<>();
        for (modelAlert alert : missed.alerts()) {
            // signed with the key of its kind for this account on that server, like a live alert
            if (!alerts.verified(alert, keys) || !wanted.test(alert)) continue;
            if (!com.projectt48.T7.herald.HeraldCatalogue.shown(alert.type())) continue;
            filed.add(HeraldAlert.of(alert, server));
        }
        AppAlertInbox.get().merge(filed, missed.keepDays(), System.currentTimeMillis());
    }

    /**
     * A live alert of a favourite: checked with that server's keys, seen once, notified, filed under that instance.
     * The circles and rights it may speak of are that instance's own, never this phone's profiles of the main server
     * (another id space): only what the Alerts section shows is told.
     */
    static void alert(@NonNull Live live, @Nullable modelAlert alert) {
        final modelKeyPrivateUser keys = live.keys;
        if (!alerts.verified(alert, keys)) {
            Log.w(TAG, "alerte de " + live.server + " ignorée : signature absente ou fausse");
            return;
        }
        if (!AlertHandler.firstTime(TempleKey.of(live.server, alert.id() == null ? "" : alert.id()))) return;
        if (alert.type() == enumAlertType.rightsChange) {
            // as on the main server, what the account holds there is read again: its points on that instance
            AppInstances.worker().execute(() -> {
                final AppInstances.Entry entry = AppInstances.existing(live.server);
                if (entry == null) return;
                final result<Double> points = entry.link().call(idUser -> entry.client().users().points(idUser));
                if (points.successful()) com.project_t48.t8.identity.AppMigration.instancePoints(live.server, points.value());
            });
        }
        if (!com.projectt48.T7.herald.HeraldCatalogue.shown(alert.type()) || !AppAlertInbox.receives(alert.type())) return;
        if (alert.type() == enumAlertType.maintenance) {
            // the same notification as the main server's, under that instance's name (owner, 2026-11-22)
            com.project_t48.t8.client.MaintenanceNotice.show(T8Context.getAppContext(), live.server,
                    alerts.maintenance(alert, keys));
        } else {
            InstanceNotice.show(T8Context.getAppContext(), live.server, alert);
        }
        AppAlertInbox.file(alert, live.server);
    }

    // ------------------------------------------------------------------ the stream

    @WorkerThread
    private static void open(@NonNull String server) {
        final AppInstances.Entry entry = AppInstances.entry(server);
        final String machine = device;
        if (entry == null || machine == null) return;
        final Live live = new Live(server);
        WANTED.put(server, live);
        final String refused = entry.link().ensureOpen();
        final String idUser = entry.link().idUser();
        if (refused != null || idUser == null) {
            if (finalRefusal(refused)) WANTED.remove(server);
            else retry(server);
            return;
        }
        // the versionCode first, as on the main server: HiF reads it to refuse a T8 older than its minimum
        final String version = BuildConfig.VERSION_CODE + "-" + fonctionUserPreferences.versionCodeT8();
        entry.client().stream().connect(idUser, machine, version, new streamListener() {
            @Override
            public void onOpen() {
                live.reset();
            }

            @Override
            public void onPrivateKey(modelKeyPrivateUser keys) {
                // a renewal (every day) replaces the keys; the groups stay connected
                final boolean renewal = live.keys != null;
                live.keys = keys;
                AppInstances.worker().execute(() -> {
                    subscribe(live);
                    if (renewal) return;
                    catchUp(live);
                    register(live);
                    // the account's ephemeral group, when it lives on this favourite (one for the whole account)
                    com.project_t48.t8.mesh.MeshHost.startFavourite(com.project_t48.t8.T8Context.getAppContext(),
                            server, entry.client(), entry.link().idUser());
                });
            }

            @Override
            public void onRegisteredGroups(modelRegisteredGroupsWs registered) {
                connected(live, entry.link().idUser(), registered);
                final List<modelGroup> groups = groups(server);
                registered(server, groups == null ? new ArrayList<>() : groups);
            }

            @Override
            public void onUserRemoved(modelRemovedUserForGroupWs removed) {
                if (removed == null || removed.getGroupsRemoved() == null) return;
                if (Objects.equals(removed.getIdUser(), entry.link().idUser())) {
                    for (String idGroup : removed.getGroupsRemoved().keySet()) {
                        if (idGroup != null) live.left(idGroup);
                    }
                }
                changed(server);
            }

            @Override
            public void onMessage(enumWs flag, modelMessageWs message) {
                if (message == null || message.getMessage() == null) return;
                final modelMessageGroup received = message.getMessage();
                received.setTagMessage(flag);
                pushed(server, flag, received);
                if (flag == enumWs.notificationMessageWs) announce(live, entry, received);
            }

            @Override
            public void onAlert(modelAlert alert) {
                try {
                    alert(live, alert);
                } catch (RuntimeException e) {
                    Log.w(TAG, "alerte de " + server + " : " + e);
                }
            }

            @Override
            public void onNewGroup(modelGroup group) {
                changed(server);
            }

            @Override
            public void onMessageDeleted(modelDeletedWs deleted) {
                if (deleted == null) changed(server);
                else deleted(server, deleted.getIdGroup(), deleted.getIdMessage());
            }

            @Override
            public void onGroupDeleted(modelDeletedWs deleted) {
                final String idGroup = deleted == null ? null : deleted.getIdGroup();
                if (idGroup != null) live.left(idGroup);
                groupDeleted(server, idGroup);
            }

            @Override
            public void onClose(int code, String reason) {
                live.reset();
                if (obsolete.refusedStream(code, reason)) {
                    WANTED.remove(server);
                    return;
                }
                // closed for that server's maintenance: back when it says, within the minute
                final com.projectt48.T7.api.maintenance doors = entry.client().maintenance();
                retry(server, doors.active()
                        ? Math.max(5, Math.min(RETRY_SECONDS, doors.retryAfterSeconds())) : RETRY_SECONDS);
            }

            @Override
            public void onError(Throwable cause) {
                live.reset();
                if (entry.client().origin().refused()) {
                    // another server answers at this address: never again from this list
                    WANTED.remove(server);
                    return;
                }
                retry(server);
            }

            @Override
            public void onSessionLost() {
                live.reset();
                entry.link().lost();
                retry(server);
            }
        });
    }

    // ------------------------------------------------------------------ what the person is shown

    /** The group the instances view shows now, as (address, group); {@code null} when none. */
    private static volatile @Nullable String showing;

    /** The instances view shows this group of this server ({@code null}: none). */
    public static void showing(@Nullable String server, @Nullable String idGroup) {
        showing = server == null || idGroup == null ? null : TempleKey.of(server, idGroup);
    }

    /** Nothing of {@code server} is shown any more (its pane in the bubble closed): what the instances view shows stays. */
    public static void hidden(@NonNull String server) {
        final String now = showing;
        if (now != null && now.startsWith(TempleKey.server(server) + TempleKey.SEPARATOR)) showing = null;
    }

    static boolean shown(@NonNull String server, @Nullable String idGroup) {
        return idGroup != null && TempleKey.of(server, idGroup).equals(showing);
    }

    /**
     * A new message of another member on a favourite, as on the main server: the sound of a message received, and,
     * when its group is not on screen, a notification « nouveau message de … sur le groupe … » that opens it.
     */
    private static void announce(@NonNull Live live, @NonNull AppInstances.Entry entry, @NonNull modelMessageGroup message) {
        final String author = message.getIdUser();
        if (author == null || author.equals(entry.link().idUser())) return;
        AppInstances.worker().execute(() -> {
            AppInstances.callNow(live.server, (client, idUser) -> {
                AppInstances.learnNames(live.server, client, List.of(author));
                return result.success(true);
            });
            final android.content.Context app = T8Context.getAppContext();
            com.project_t48.t8.service.serviceStartWebSocket.playSound(app, com.project_t48.t8.R.raw.reception_ws);
            if (shown(live.server, message.getIdGroup())) return;
            InstanceNotice.message(app, live.server, message.getIdGroup(), live.groupNames.get(message.getIdGroup()),
                    AppInstances.name(live.server, author), message.getMessage());
        });
    }

    /** Registers the groups the account follows there and that are not connected yet. */
    @WorkerThread
    private static void register(@NonNull Live live) {
        final modelKeyPrivateUser keys = live.keys;
        final AppInstances.Entry entry = AppInstances.existing(live.server);
        if (keys == null || entry == null || keys.getKeyGroup() == null) return;
        final result<followedGroups> followed = entry.link().call(idUser -> {
            // what that server's rules need, read at each registration: its reported accounts, the account's rights
            InstanceSessions.learnRules(live.server, entry.client(), idUser);
            final result<followedGroups> read = entry.client().groups().followedBy(idUser);
            if (read.successful() && read.value() != null) {
                InstanceSessions.ties(live.server, idUser, read.value().requests());
            }
            return read;
        });
        if (!followed.successful() || followed.value() == null) return;
        send(live, followed.value().groups());
    }

    /**
     * Connects on {@code server}'s stream the followed groups it has not connected yet: one accepted since the stream
     * opened (HiF DISCUSSION.md, one path for every server: the main server connects them at startup).
     */
    static void connectFollowed(@NonNull String server, @NonNull List<modelGroup> followed) {
        final List<modelGroup> copy = new ArrayList<>(followed);
        AppInstances.worker().execute(() -> {
            final Live live = WANTED.get(TempleKey.server(server));
            if (live != null) send(live, copy);
        });
    }

    /** Sends the groups of {@code followed} the stream has not connected yet, with the keys of the account there. */
    private static void send(@NonNull Live live, @Nullable List<modelGroup> followed) {
        final modelKeyPrivateUser keys = live.keys;
        final AppInstances.Entry entry = AppInstances.existing(live.server);
        if (keys == null || entry == null || keys.getKeyGroup() == null || followed == null) return;
        final ArrayList<modelGroup> toRegister = new ArrayList<>();
        for (modelGroup group : followed) {
            if (group == null || group.getIdGroup() == null) continue;
            if (group.getName() != null) live.groupNames.put(group.getIdGroup(), group.getName());
            if (!live.connected.contains(group.getIdGroup())) toRegister.add(group);
        }
        if (!toRegister.isEmpty()) {
            entry.client().stream().send(enumWs.registeredGroupsAndKeysWs, toRegister, keys.getKeyGroup());
        }
    }

    /** The groups HiF connected, and their keys. */
    static void connected(@NonNull Live live, @Nullable String idUser, @Nullable modelRegisteredGroupsWs registered) {
        if (registered == null) return;
        Map<String, modelGroup> groups = live.groups;
        if (groups == null) {
            groups = java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>());
            live.groups = groups;
        }
        if (registered.getRegisteredGroups() != null) {
            for (modelGroup group : registered.getRegisteredGroups()) {
                if (group == null || group.getIdGroup() == null) continue;
                final modelExtraGroupUser info = group.getInfoUser();
                if (info != null && idUser != null && enumRefActionGroupSuivi.suivi.equals(info.getUserStatus(idUser))) {
                    live.connected.add(group.getIdGroup());
                    if (!groups.containsKey(group.getIdGroup())) groups.put(group.getIdGroup(), group);
                }
            }
        }
        if (registered.getModelKeyUserGroup() != null) {
            for (modelKeyGroupUser key : registered.getModelKeyUserGroup()) {
                if (key != null && key.getIdGroup() != null) live.groupKeys.put(key.getIdGroup(), key);
            }
        }
    }

    /** Opens the stream again after a while, if it is still wanted. */
    private static void retry(@NonNull String server) {
        retry(server, RETRY_SECONDS);
    }

    private static void retry(@NonNull String server, long seconds) {
        TIMER.schedule(() -> {
            if (WANTED.remove(server) == null) return;
            AppInstances.worker().execute(() -> {
                if (device != null && AppInstances.live().contains(server)) open(server);
            });
        }, seconds, TimeUnit.SECONDS);
    }

    /** A refusal that another try would not change. */
    static boolean finalRefusal(@Nullable String reason) {
        return InstanceLink.WRONG_SERVER.equals(reason) || InstanceLink.KEY_CHANGED.equals(reason)
                || AppInstances.NOT_VISITED.equals(reason) || "incompatible".equals(reason) || "obsolete".equals(reason)
                || com.projectt48.T7.identity.CrossingFlow.NO_KEY.equals(reason);
    }

    private static void changed(@NonNull String server) {
        T8Context.getHandler().post(() -> {
            for (Listener listener : LISTENERS) listener.changed(server);
        });
    }

    private static void pushed(@NonNull String server, @NonNull enumWs flag, @NonNull modelMessageGroup message) {
        T8Context.getHandler().post(() -> {
            for (Listener listener : LISTENERS) listener.message(server, flag, message);
        });
    }

    private static void registered(@NonNull String server, @NonNull List<modelGroup> groups) {
        T8Context.getHandler().post(() -> {
            for (Listener listener : LISTENERS) listener.registered(server, groups);
        });
    }

    private static void deleted(@NonNull String server, @Nullable String idGroup, @Nullable String idMessage) {
        T8Context.getHandler().post(() -> {
            for (Listener listener : LISTENERS) listener.deleted(server, idGroup, idMessage);
        });
    }

    private static void groupDeleted(@NonNull String server, @Nullable String idGroup) {
        T8Context.getHandler().post(() -> {
            for (Listener listener : LISTENERS) listener.groupDeleted(server, idGroup);
        });
    }
}
