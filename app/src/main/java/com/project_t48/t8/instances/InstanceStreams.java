package com.project_t48.t8.instances;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.BuildConfig;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.alerts.AppAlertInbox;
import com.project_t48.t8.chat.ChatState;
import com.project_t48.t8.client.LogcatJournal;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.outbox.AppOutbox;
import com.project_t48.t8.webSocket.AlertHandler;
import com.projectt48.T6.enums.enumAlertType;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelAlert;
import com.projectt48.T6.model.modelDeletedWs;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelKeyPrivateUser;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelMessageWs;
import com.projectt48.T6.model.modelRegisteredGroupsWs;
import com.projectt48.T6.model.modelRemovedUserForGroupWs;
import com.projectt48.T7.api.alerts;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.chat.TempleKey;
import com.projectt48.T7.herald.HeraldAlert;
import com.projectt48.T7.records.followedGroups;
import com.projectt48.T7.records.missedAlerts;
import com.projectt48.T7.records.result;
import com.projectt48.T7.temple.TempleListener;
import com.projectt48.T7.temple.TempleSession;
import com.projectt48.T7.temple.Temples;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The streams of the favourite instances, the Shrines (HiF APRES-TESTS.md §20 and §21, owner, 2026-11-17: « exactement
 * le même fonctionnement que pour le maître », weak and strong alerts and the real-time exchange). Since phase 4 of HiF
 * T8-VERS-T7.md each one runs on T7's {@link TempleSession}, the same as the main server's, held by T7's
 * {@link Temples}: the opening, the keys, the groups HiF connected there and their keys, the ends tried again. This
 * class gives T7 what only T8 has, and does what T8 does of each event:
 *
 * <ul>
 *   <li>the weak alerts it receives follow the same choices as the main server (the Alerts section's pages, the
 *       setting), each subscription signed with the key of its kind; the strong ones always arrive; the alerts HiF
 *       kept while no session was open are taken back; each alert is checked with that server's keys, seen once by
 *       (address, id), notified, and filed in the Alerts section under that instance; a change of rights there reads
 *       the account's points on that instance again;</li>
 *   <li>the groups the account follows there are registered when the keys come: their messages arrive live, and their
 *       keys let a text recorded there be relayed at once to the members connected ({@link #relay}).</li>
 * </ul>
 * Every other instance has no stream at all: it is read by HTTP.
 */
public final class InstanceStreams {

    private static final String TAG = Temples.TAG;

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

    private static final Set<Listener> LISTENERS = new CopyOnWriteArraySet<>();

    /** Where the Shrines' sends leave, one after the other. */
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8-instance-streams");
        thread.setDaemon(true);
        return thread;
    });

    private static final Temples TEMPLES = Temples.create(new Host(), Events::new, AppInstances.worker(), WRITER,
            ChatState.clock(), new LogcatJournal());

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
        return TEMPLES.live(server);
    }

    /**
     * Opens the streams of the favourites that get one, stops the others. Called by the foreground service (with the
     * id of this device) and whenever the favourites change ({@code null}: the device already known).
     */
    public static void sync(@Nullable String idMachine) {
        TEMPLES.sync(idMachine);
    }

    /** Stops the stream of one server, for good. */
    public static void stop(@NonNull String server) {
        TEMPLES.stop(server);
    }

    /** Stops every stream (the service stops, or the account signs out). */
    public static void stopAll() {
        TEMPLES.stopAll();
    }

    // ------------------------------------------------------------------ the real-time exchange

    /**
     * Relays a text that server just recorded to the members connected there, as the main server does; {@code false}
     * without its stream, its keys, or the group connected (the members read it at their next reading).
     */
    @WorkerThread
    public static boolean relay(@NonNull String server, @NonNull String idGroup, @NonNull String idUser,
                                @NonNull String idMessage, @NonNull String text, long date) {
        return relay(server, idGroup, idUser, idMessage, text, date, null);
    }

    /** The same, with the form of the text (HiF FORMATS.md: a text card). */
    public static boolean relay(@NonNull String server, @NonNull String idGroup, @NonNull String idUser,
                                @NonNull String idMessage, @NonNull String text, long date,
                                @Nullable com.projectt48.T6.model.format.modelMessageFormat format) {
        final modelKeyGroupUser key = TEMPLES.groupKey(server, idGroup);
        if (key == null || key.getMessageKey() == null) return false;
        final com.projectt48.T6.model.modelMessageGroup message =
                AppOutbox.message(idGroup, idUser, idMessage, text, date, key.getMessageKey());
        message.setFormat(format);
        return relayMessage(server, message);
    }

    /**
     * The keys of a group connected on that favourite, for the chat of its pane (HiF DISCUSSION.md phase 3);
     * {@code null} without its stream, its keys or the group connected.
     */
    @Nullable
    public static modelKeyGroupUser groupKey(@NonNull String server, @NonNull String idGroup) {
        return TEMPLES.groupKey(server, idGroup);
    }

    /**
     * Relays a message of the chat of a favourite's pane on its stream, as the main server's chat does on the main
     * stream (a text just written, « écrit… », a vote, an edit): HiF reads its key to know what it is.
     * {@code false} without the stream, its keys, the group connected or the message's key.
     */
    public static boolean relayMessage(@NonNull String server, @NonNull modelMessageGroup message) {
        final TempleSession session = TEMPLES.session(server);
        return session != null && TEMPLES.isOpen(server) && session.message(message);
    }

    /** Announces groups on that favourite's stream, as « inviter » does on the main server's; {@code false} without it. */
    public static boolean announce(@NonNull String server, @NonNull List<modelGroup> groups) {
        final TempleSession session = TEMPLES.session(server);
        final modelKeyPrivateUser keys = TEMPLES.keys(server);
        if (session == null || keys == null || keys.getKeyGroup() == null) return false;
        session.register(new ArrayList<>(groups), "InstanceStreams.announce");
        return true;
    }

    /** Is that favourite's stream open, its keys received (its groups can be opened, whatever the main server's)? */
    public static boolean isOpen(@NonNull String server) {
        return TEMPLES.isOpen(server);
    }

    /** Does the account follow {@code idGroup} on that favourite (connected by its stream)? */
    public static boolean follows(@NonNull String server, @Nullable String idGroup) {
        return TEMPLES.follows(server, idGroup);
    }

    /**
     * The groups HiF connected for the account on that favourite, in their order; {@code null} before the first
     * registration of its stream (nothing known yet: the pane keeps what it shows).
     */
    @Nullable
    public static List<modelGroup> groups(@NonNull String server) {
        return TEMPLES.groups(server);
    }

    /** Registers again the groups the account follows there (after following one in the view). */
    public static void registerGroups(@NonNull String server) {
        AppInstances.worker().execute(() -> {
            if (TEMPLES.live(server)) register(server);
        });
    }

    /**
     * Connects on {@code server}'s stream the followed groups it has not connected yet: one accepted since the stream
     * opened (HiF DISCUSSION.md, one path for every server: the main server connects them at startup).
     */
    static void connectFollowed(@NonNull String server, @NonNull List<modelGroup> followed) {
        final List<modelGroup> copy = new ArrayList<>(followed);
        AppInstances.worker().execute(() -> TEMPLES.connect(server, copy));
    }

    /** Registers the groups the account follows there and that are not connected yet. */
    @WorkerThread
    private static void register(@NonNull String server) {
        final AppInstances.Entry entry = AppInstances.existing(server);
        if (entry == null || TEMPLES.keys(server) == null) return;
        final result<followedGroups> followed = entry.link().call(idUser -> {
            // what that server's rules need, read at each registration: its reported accounts, the account's rights
            InstanceSessions.learnRules(server, entry.client(), idUser);
            final result<followedGroups> read = entry.client().groups().followedBy(idUser);
            if (read.successful() && read.value() != null) {
                InstanceSessions.ties(server, idUser, read.value().requests());
            }
            return read;
        });
        if (!followed.successful() || followed.value() == null || followed.value().groups() == null) return;
        TEMPLES.connect(server, followed.value().groups());
    }

    // ------------------------------------------------------------------ the alerts

    /** The choices of weak alerts changed: every favourite's stream tells its server. */
    public static void resubscribe() {
        AppInstances.worker().execute(() -> {
            for (String server : TEMPLES.servers()) subscribe(server);
        });
    }

    /** A page of the Alerts section came back on: what each favourite kept of its kind comes back too. */
    public static void recover(@NonNull enumAlertType type) {
        AppInstances.worker().execute(() -> {
            for (String server : TEMPLES.servers()) {
                final modelKeyPrivateUser keys = TEMPLES.keys(server);
                final AppInstances.Entry entry = AppInstances.existing(server);
                if (keys == null || entry == null) continue;
                // through the link: a session that server forgot is entered again (review of 2026-12-08)
                final result<missedAlerts> missed = entry.link().call(idUser -> entry.client().alertHistory().missed(0, type));
                if (missed.successful() && missed.value() != null) {
                    merge(server, keys, missed.value(), alert -> alert.type() == type);
                }
            }
        });
    }

    @WorkerThread
    private static void subscribe(@NonNull String server) {
        final TempleSession session = TEMPLES.session(server);
        if (session != null) {
            session.subscribeAlerts(fonctionUserPreferences.isWeakAlerts(), fonctionUserPreferences.getDeclinedAlerts());
        }
    }

    /** The alerts that server kept while no session of the account was open there, filed silently. */
    @WorkerThread
    private static void catchUp(@NonNull String server) {
        AppAlertInbox.get().since(server, after -> AppInstances.worker().execute(() -> {
            final modelKeyPrivateUser keys = TEMPLES.keys(server);
            final AppInstances.Entry entry = AppInstances.existing(server);
            if (keys == null || entry == null) return;
            final result<missedAlerts> missed = entry.link().call(idUser -> entry.client().alertHistory().missed(after));
            if (missed.successful() && missed.value() != null) {
                merge(server, keys, missed.value(), alert -> AppAlertInbox.receives(alert.type()));
            } else {
                Log.w(TAG, "historique des alertes de " + server + " : " + missed.reason());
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
    private static void alert(@NonNull String server, @Nullable modelAlert alert) {
        final modelKeyPrivateUser keys = TEMPLES.keys(server);
        if (!alerts.verified(alert, keys)) {
            Log.w(TAG, "alerte de " + server + " ignorée : signature absente ou fausse");
            return;
        }
        if (!AlertHandler.firstTime(TempleKey.of(server, alert.id() == null ? "" : alert.id()))) return;
        if (alert.type() == enumAlertType.rightsChange) {
            // as on the main server, what the account holds there is read again: its points on that instance
            AppInstances.worker().execute(() -> {
                final AppInstances.Entry entry = AppInstances.existing(server);
                if (entry == null) return;
                final result<Double> points = entry.link().call(idUser -> entry.client().users().points(idUser));
                if (points.successful()) com.project_t48.t8.identity.AppMigration.instancePoints(server, points.value());
            });
        }
        if (!com.projectt48.T7.herald.HeraldCatalogue.shown(alert.type()) || !AppAlertInbox.receives(alert.type())) return;
        if (alert.type() == enumAlertType.maintenance) {
            // the same notification as the main server's, under that instance's name (owner, 2026-11-22)
            com.project_t48.t8.client.MaintenanceNotice.show(T8Context.getAppContext(), server,
                    alerts.maintenance(alert, keys));
        } else {
            InstanceNotice.show(T8Context.getAppContext(), server, alert);
        }
        AppAlertInbox.file(alert, server);
    }

    // ------------------------------------------------------------------ what T7 asks of T8

    /** What T7's Shrines need of T8: the instances' links, the favourites, what follows the keys. */
    private static final class Host implements Temples.Host {

        @Nullable
        @Override
        public clientT7 client(@NonNull String server) {
            final AppInstances.Entry entry = AppInstances.existing(server);
            return entry == null ? null : entry.client();
        }

        @Nullable
        @Override
        public String ensureOpen(@NonNull String server) {
            final AppInstances.Entry entry = AppInstances.entry(server);
            if (entry == null) return AppInstances.NOT_VISITED;
            return entry.link().ensureOpen();
        }

        @Nullable
        @Override
        public String account(@NonNull String server) {
            final AppInstances.Entry entry = AppInstances.existing(server);
            return entry == null ? null : entry.link().idUser();
        }

        /** The versionCode first, as on the main server: HiF reads it to refuse a T8 older than its minimum. */
        @NonNull
        @Override
        public String version() {
            return BuildConfig.VERSION_CODE + "-" + fonctionUserPreferences.versionCodeT8();
        }

        @NonNull
        @Override
        public List<String> wanted() {
            return AppInstances.live();
        }

        @Override
        public boolean finalRefusal(@Nullable String reason) {
            return InstanceStreams.finalRefusal(reason);
        }

        @Override
        public void sessionLost(@NonNull String server) {
            final AppInstances.Entry entry = AppInstances.existing(server);
            if (entry != null) entry.link().lost();
        }

        @Override
        public void keysArrived(@NonNull String server, boolean renewal) {
            AppInstances.worker().execute(() -> {
                subscribe(server);
                // a renewal (every day) replaces the keys; the groups stay connected
                if (renewal) return;
                catchUp(server);
                register(server);
                // the account's ephemeral group, when it lives on this favourite (one for the whole account)
                final AppInstances.Entry entry = AppInstances.existing(server);
                if (entry != null) {
                    com.project_t48.t8.mesh.MeshHost.startFavourite(T8Context.getAppContext(), server, entry.client(),
                            entry.link().idUser());
                }
            });
        }
    }

    /** A refusal that another try would not change. */
    static boolean finalRefusal(@Nullable String reason) {
        return InstanceLink.WRONG_SERVER.equals(reason) || InstanceLink.KEY_CHANGED.equals(reason)
                || AppInstances.NOT_VISITED.equals(reason) || "incompatible".equals(reason) || "obsolete".equals(reason)
                || com.project_t48.t8.client.ExclusionNotice.is(reason)
                || com.projectt48.T7.identity.CrossingFlow.NO_KEY.equals(reason);
    }

    /** What T8 does of what one favourite's stream brings, after T7 kept the groups connected there. */
    private static final class Events implements TempleListener {
        private final String server;

        Events(@NonNull String server) {
            this.server = server;
        }

        @Override
        public void onRegisteredGroups(modelRegisteredGroupsWs registered) {
            final List<modelGroup> groups = TEMPLES.groups(server);
            registered(server, groups == null ? new ArrayList<>() : groups);
        }

        @Override
        public void onUserRemoved(modelRemovedUserForGroupWs removed) {
            if (removed == null || removed.getGroupsRemoved() == null) return;
            changed(server);
        }

        @Override
        public void onMessage(enumWs flag, modelMessageWs message) {
            if (message == null || message.getMessage() == null) return;
            final modelMessageGroup received = message.getMessage();
            received.setTagMessage(flag);
            pushed(server, flag, received);
            if (flag == enumWs.notificationMessageWs) announce(server, received);
        }

        @Override
        public void onAlert(modelAlert alert) {
            try {
                alert(server, alert);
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
            groupDeleted(server, deleted == null ? null : deleted.getIdGroup());
        }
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
    private static void announce(@NonNull String server, @NonNull modelMessageGroup message) {
        final String author = message.getIdUser();
        final AppInstances.Entry entry = AppInstances.existing(server);
        if (author == null || entry == null || author.equals(entry.link().idUser())) return;
        // the sound and the notification at once, with the name known now: they waited for a call to that server
        // (its name lookup) behind every other call of the single worker of the instances (owner, 2026-12-06:
        // « parfois les notifications Android sont très en retard »)
        final android.content.Context app = T8Context.getAppContext();
        com.project_t48.t8.notify.Sounds.play(app, com.project_t48.t8.notify.Sounds.Sound.INSTANCE_RECEIVED);
        final boolean tell = !shown(server, message.getIdGroup());
        final String before = AppInstances.name(server, author);
        if (tell) {
            InstanceNotice.message(app, server, message.getIdGroup(), TEMPLES.groupName(server, message.getIdGroup()),
                    before, message.getMessage(), false);
        }
        AppInstances.worker().execute(() -> {
            AppInstances.callNow(server, (client, idUser) -> {
                AppInstances.learnNames(server, client, List.of(author));
                return result.success(true);
            });
            final String after = AppInstances.name(server, author);
            // the name learnt since: the same notification again, without a second sound
            if (tell && !after.equals(before) && !shown(server, message.getIdGroup())) {
                InstanceNotice.message(app, server, message.getIdGroup(),
                        TEMPLES.groupName(server, message.getIdGroup()), after, message.getMessage(), true);
            }
        });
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
