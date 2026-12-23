package com.project_t48.t8.webSocket;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.projectt48.T6.enums.enumAlertType;
import com.projectt48.T6.model.modelAlert;
import com.project_t48.t8.client.t8Call;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.appelReseau.callDownloadImageUserWs;
import com.project_t48.t8.client.ServerCapacity;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.UiExecutors;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.profile.CircleChangeWatcher;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.interfaces.interfaceActionFragmentGroup;
import com.project_t48.t8.interfaces.interfaceNotificationWs;
import com.project_t48.t8.interfaces.interfaceNotificationWsGroup;
import com.project_t48.t8.interfaces.interfaceUpdateActivity;
import com.project_t48.t8.model.modelReportedWsRequest;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.service.serviceStartWebSocket;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.enums.enumRefReport;
import com.projectt48.T6.enums.enumRefUserUpdate;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelDeletedWs;
import com.projectt48.T6.model.modelExtraGroupUser;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelMessageWs;
import com.projectt48.T6.model.modelRegisteredGroupsWs;
import com.projectt48.T6.model.modelRemovedUserForGroupWs;
import com.projectt48.T6.model.modelReportedWsResponse;
import com.projectt48.T6.model.modelRequestGroupUserWs;
import com.projectt48.T6.model.modelUserRegistered;
import com.projectt48.T6.model.modelUserUpdate;
import com.projectt48.T6.model.modelUserWs;
import com.project_t48.t8.client.ServerVersion;

import com.project_t48.t8.chat.ChatState;
import com.project_t48.t8.client.LogcatJournal;
import com.projectt48.T6.model.modelKeyPrivateUser;
import com.projectt48.T7.temple.TempleListener;
import com.projectt48.T7.temple.TempleRules;
import com.projectt48.T7.temple.TempleSession;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The real-time stream of the Sanctuary, as T8 sees it.
 *
 * <p>Since phase 3 of HiF T8-VERS-T7.md the life of the stream lives in T7's {@link TempleSession}: opening it, the
 * wait for its session key and the automatic closing, the sends that wait for the key, the registration of the groups
 * and its watch (D10), the reopen after a renewal (D7), each end of the stream and the reconnection, the key lock.
 * This class keeps what touches Android: the listeners of the screens and services, the groups kept on the device,
 * the notifications and the services that start and stop.
 */
public class webSocketHiF {

    private static final String TAG = "webSocketHiF";

    /**
     * The application's context, read when used: frozen in a static field, it stayed null forever if the class was
     * loaded before {@code Application.onCreate}.
     */
    private static Context context() {
        return T8Context.getAppContext();
    }

    /**
     * The chat session of the process. The stream writes it, from its thread, while the services and the screen read
     * it: it is what guarantees these concurrent accesses.
     */
    private static ChatSession session() {
        return T8Context.session();
    }

    /**
     * A single thread to write on the stream: the sendings leave in the order in which they are requested, and the
     * closing goes after the last of them.
     */
    private static final ExecutorService writer = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8WsWriter");
        thread.setDaemon(true);
        return thread;
    });

    @Nullable
    public static volatile interfaceNotificationWsGroup interfaceMessageGroup;

    @Nullable
    public static volatile interfaceUpdateActivity updateActivity;

    @Nullable
    private static volatile interfaceActionFragmentGroup interfaceFragmentGroup;

    @Nullable
    private static volatile interfaceNotificationWs interfaceMessageService;

    /** The stream of the Sanctuary and its life (T7, phase 3 of HiF T8-VERS-T7.md). */
    private static final TempleSession temple = TempleSession.create(() -> t8Client.get(context()), new host(),
            new events(), writer, ChatState.clock(), new LogcatJournal(), new androidNetworkWatch());

    /** True while T7 retries a stream that was lost: the loss is not an end, nothing must close it. */
    public static boolean isRetrying() {
        return temple.isRetrying();
    }

    /** True while HiF refuses the stream because the keys of the account are unavailable (the key lock). */
    public static boolean keysRefused() {
        return temple.keysRefused();
    }

    /**
     * Protects the listeners: a detachment must not undo an attachment made in the meantime.
     */
    private static final Object listenerLock = new Object();

    public static void attachListenerFragmentGroup(final interfaceActionFragmentGroup listener) {
        synchronized (listenerLock) {
            interfaceFragmentGroup = listener;
        }
    }

    /**
     * Removes the listener, but only if it is still the one registered.
     *
     * <p>When a fragment replaces another, or an activity is recreated, the new instance attaches before the old one
     * is destroyed: the latter's {@code onDestroy} then erased the new one's listener, which no longer received
     * anything. The same goes for the next three.
     */
    public static void detachListenerFragmentGroup(final interfaceActionFragmentGroup listener) {
        synchronized (listenerLock) {
            if (interfaceFragmentGroup == listener) interfaceFragmentGroup = null;
        }
    }

    public static void attachListenerWsGroup(final interfaceNotificationWsGroup interfaceMessageGroup) {
        synchronized (listenerLock) {
            webSocketHiF.interfaceMessageGroup = interfaceMessageGroup;
        }
    }

    public static void detachListenerWsGroup(final interfaceNotificationWsGroup listener) {
        synchronized (listenerLock) {
            if (interfaceMessageGroup == listener) interfaceMessageGroup = null;
        }
    }

    public static void attachListenerForActivity(final interfaceUpdateActivity updateActivity) {
        synchronized (listenerLock) {
            webSocketHiF.updateActivity = updateActivity;
        }
    }

    public static void detachListenerForActivity(final interfaceUpdateActivity listener) {
        synchronized (listenerLock) {
            if (updateActivity == listener) updateActivity = null;
        }
    }

    /**
     * Removes the service that receives the stream's events, if it is still the one registered: a destroyed service
     * must not stay retained by the class.
     */
    public static void detachMessageService(final interfaceNotificationWs listener) {
        synchronized (listenerLock) {
            if (interfaceMessageService == listener) interfaceMessageService = null;
        }
    }

    // =====================================================================
    // Opening and closing
    // =====================================================================

    /**
     * Opens the stream for the signed-in user.
     *
     * @param idMachine the installation identifier — the server only keeps one stream per device
     */
    public static void Connect(String id_user, String idMachine, interfaceNotificationWs messageServer) {
        interfaceMessageService = messageServer;
        temple.connect(id_user, idMachine);
    }

    /**
     * Closes the stream for good: no reconnection will follow. It is the intended closing — user's sign-out, lost
     * session, stop from the notification —, as opposed to {@link #disconnect()}, which the screen also calls after a
     * loss, and which lets the reconnection play out.
     */
    public static void stop() {
        temple.stop();
    }

    /**
     * Reopens the stream at once, services and bubble in place: the notification's « Relancer le service » button.
     * The groups register again when the new key arrives.
     */
    public static void restart() {
        temple.restart();
    }

    /** Closes the stream and resets what only makes sense when open. */
    public static void disconnect() {
        temple.disconnect(caller());
    }

    /** The method that called {@link #disconnect()}, for the log; the auto-closing timer shows as its executor. */
    private static String caller() {
        final StackTraceElement[] stack = new Throwable().getStackTrace();
        if (stack.length < 3) return "?";
        final StackTraceElement frame = stack[2];
        return frame.getClassName().substring(frame.getClassName().lastIndexOf('.') + 1) + "." + frame.getMethodName()
                + ":" + frame.getLineNumber();
    }

    /**
     * Puts the bubble back in place after a reconnection: the groups registered on the old stream are not on the new
     * one.
     */
    private static void restoreGroups(boolean announced) {
        final interfaceNotificationWsGroup group = interfaceMessageGroup;
        final boolean waits = group != null && group.waitsForStream();
        final com.project_t48.t8.bubble.StreamReturn.Step step =
                com.project_t48.t8.bubble.StreamReturn.of(announced, group != null, waits);
        // bug of 2026-12-07: the bubble stayed blocked when T7 announced nothing; each way is told in Logcat
        Log.i(TAG, "flux établi : remise en place annoncée " + announced + ", bulle " + (group != null ? "présente"
                + (waits ? " et en attente de ses groupes" : "") : "absente") + " → " + step);
        if (step == com.project_t48.t8.bubble.StreamReturn.Step.NOTHING) return;

        session().groups().clear();
        if (step == com.project_t48.t8.bubble.StreamReturn.Step.REGISTER_AGAIN) {
            group.onStreamRestored();
            return;
        }
        // the closing that followed the loss stopped the bubble: it is started again
        if (!fonctionUserPreferences.isStartWebSocket()) return;
        try {
            ContextCompat.startForegroundService(context(), new Intent(context(), serviceGroup.class));
        } catch (RuntimeException e) {
            Log.w(TAG, "relance du service de groupe refusée : " + e);
        }
    }

    // =====================================================================
    // Sendings
    // =====================================================================

    /**
     * Requests registration to groups; without a private session key, the request waits. HiF's answer is watched by
     * the session (defect D10).
     */
    public static void sendMsgRegisteredGroup(@Nullable ArrayList<modelGroup> groups) {
        temple.register(groups, caller());
    }

    /**
     * The account's own request to enter a private group, which HiF just accepted to record (defect D10 of the tests of
     * 2026-11-24): it joins « Demandes » until the creator answers. Only the creator was told of it, the requester's tab
     * stayed empty.
     *
     * <p>Defect D12 (tests of 2026-11-25): the row of that request reads its group in the general list of the device
     * ({@code getModelGroupByRequest}), and a group someone else just created, found by the search, was in none: the
     * row stayed empty on the requester's side. The group is kept in the general list with the request.
     */
    public static void requestSent(@NonNull modelGroup group, @NonNull String idUser, long date) {
        final String idGroup = group.getIdGroup();
        if (idGroup == null) return;
        addGroupIfAbsent(enumRefKeyCommon.All, group);
        Log.i(TAG, "demande envoyée et rangée : " + idGroup);
        final com.projectt48.T6.model.modelRequestGroup request = TempleRules.ownRequest(idGroup, idUser, date);
        fonctionUserPreferences.updateRequestGroup(request);
        final interfaceActionFragmentGroup fragment = interfaceFragmentGroup;
        if (fragment != null) fragment.requestReceived(request);
    }

    /**
     * A group the account created on the main server, on this device or another of its devices (defect D11 of the tests
     * of 2026-11-24): it was kept in no list of the device and the groups screen, away behind the form, missed it; a
     * request to it then showed an empty row, without the buttons to answer. It is kept in the general list, in its type
     * and as followed, and the groups screen shows it in « Suivi ». Nothing changes when it is kept already.
     */
    /**
     * Blocking: a conversation between two accounts was accepted, here or by the other person (HiF CONVERSATIONS.md):
     * it is read again on HiF, kept, shown in « Conversations » and connected by the stream.
     *
     * @return the conversation as HiF gave it, {@code null} when it could not be read
     */
    @androidx.annotation.Nullable
    public static modelGroup conversationJoined(@NonNull android.content.Context context, @NonNull String idGroup) {
        return PrivateGroupActionHandler.joined(context.getApplicationContext(),
                fonctionUserPreferences.getIdUserCurrent(), idGroup, interfaceFragmentGroup);
    }

    public static void groupCreated(@NonNull modelGroup group) {
        if (group.getIdGroup() == null) return;
        addGroupIfAbsent(enumRefKeyCommon.All, group);
        final enumRefKeyCommon type = typeOf(group);
        if (type != null) addGroupIfAbsent(type, group);
        final String me = fonctionUserPreferences.getIdUserCurrent();
        final com.projectt48.T6.model.modelRequestGroup followed = TempleRules.followedRow(group, me);
        fonctionUserPreferences.updateRequestGroup(followed);
        final interfaceActionFragmentGroup fragment = interfaceFragmentGroup;
        if (fragment != null) fragment.addGroup(group);
        Log.i(TAG, "groupe créé et rangé : " + group.getIdGroup() + " (" + group.getTypeGroup() + ")");
    }

    /**
     * The account left a group (G7): the groups screen shows it in its type tab again. Its key goes too (defect D13:
     * the keys are no longer replaced as a whole at each registration).
     */
    public static void groupUnfollowed(@NonNull modelGroup group) {
        if (fonctionUserPreferences.forgetCommonKey(group.getIdGroup())) {
            Log.i(TAG, "groupe quitté, sa clé est oubliée : " + group.getIdGroup());
        }
        final interfaceActionFragmentGroup fragment = interfaceFragmentGroup;
        if (fragment != null) fragment.groupUnfollowed(group);
    }

    /**
     * The account left a group (defect D17 of the tests of 2026-11-25): on the device that left, once HiF accepted, and on
     * each of its other devices when HiF tells them. Owner's rule: a complete cleanup, but for the public profiles of the
     * members, kept as a cache. Everything the group held here goes: its place in the stored lists, its requests, its
     * key ({@code forgetGroup}), its media and its file ({@code purgeGroup}), its place in the session and in the bubble
     * (its messages, its draft; another group takes the pane when it was shown), its row in « Suivi ». It comes back in
     * its type tab (G7). Doing it twice changes nothing. Not on the main thread (the purge reads the disk; the bubble's
     * work is posted where it belongs).
     */
    public static void groupLeft(@NonNull String idGroup) {
        // read before it is forgotten: the type tab takes it back
        modelGroup known = session().groups().get(idGroup);
        if (known == null) {
            for (modelGroup stored : fonctionUserPreferences.getGroupByType(enumRefKeyCommon.All)) {
                if (idGroup.equals(stored.getIdGroup())) known = stored;
            }
        }
        fonctionUserPreferences.forgetGroup(idGroup);
        final Context app = context();
        if (app != null) fonctionUserPreferences.purgeGroup(app, idGroup);
        final boolean shown = takeOutOfBubble(idGroup);
        final interfaceActionFragmentGroup fragment = interfaceFragmentGroup;
        if (fragment != null) {
            if (known != null) fragment.groupUnfollowed(known);
            else fragment.groupLeft(idGroup);
        }
        Log.i(TAG, "groupe quitté : " + idGroup + ", effacé de l'appareil (listes, demandes, clé, médias"
                + (shown ? ", bulle" : "") + "), fiches publiques des membres gardées"
                + (known == null ? " ; groupe inconnu ici" : ""));
    }

    /**
     * Takes a group the account no longer follows out of the session and of the bubble: its pane leaves the list, its
     * draft is forgotten, another group takes the pane when it was shown. No notification: the account did it, or was
     * told already.
     *
     * @return true when the session held the group
     */
    public static boolean takeOutOfBubble(@NonNull String idGroup) {
        final boolean held = session().groups().get(idGroup) != null;
        final interfaceNotificationWsGroup group = interfaceMessageGroup;
        if (group != null && held) {
            // the service removes it from the session and the bubble as for a deletion; the account itself is named,
            // so no notice is shown
            group.notificationWsGroup(enumWs.notificationDeleteGroupWs, fonctionUserPreferences.getIdUserCurrent(),
                    idGroup, null, null, null, null, null, null);
        } else {
            session().groups().remove(idGroup);
        }
        return held;
    }

    /**
     * A group this account deleted (defect D18: the creator of a private group deletes it, he does not leave it): it goes
     * from the device at once, as when HiF announces it, which it does too — doing it twice changes nothing.
     */
    public static void groupDeletedHere(@NonNull String idGroup) {
        forgetDeletedGroup(idGroup, fonctionUserPreferences.getIdUserCurrent());
    }

    /** What a deletion takes from the device: the group's data, its media, its rows, its pane in the bubble. */
    private static void forgetDeletedGroup(@NonNull String idGroup, @Nullable String byWhom) {
        fonctionUserPreferences.forgetGroup(idGroup);
        final Context app = context();
        if (app != null) UiExecutors.io().execute(() -> fonctionUserPreferences.purgeGroup(app, idGroup));

        final interfaceActionFragmentGroup fragment = interfaceFragmentGroup;
        if (fragment != null) fragment.removeGroup(idGroup);

        final interfaceNotificationWsGroup group = interfaceMessageGroup;
        if (group != null) {
            group.notificationWsGroup(enumWs.notificationDeleteGroupWs, byWhom, idGroup,
                    null, null, null, null, null, null);
        } else {
            session().groups().remove(idGroup);
        }
    }

    /** Withdraws from groups; without an open stream there is nothing to leave. */
    /** The messages HiF gave with a group, for the log. */
    private static int messageCount(@NonNull modelGroup group) {
        return group.getInfoMessage() != null && group.getInfoMessage().getMessageGroups() != null
                ? group.getInfoMessage().getMessageGroups().size() : 0;
    }

    public static void sendMsgDisconnectGroup(@NonNull ArrayList<String> idGroups) {
        temple.leaveGroups(idGroups);
    }

    /**
     * Tells the server which weak alerts this session receives: all if {@code receiveWeak}, except those that a page
     * of the « Alertes » section refused; none otherwise. The strong alerts always arrive.
     */
    public static void sendAlertSubscriptions(boolean receiveWeak) {
        // the favourite instances follow the same choices (HiF APRES-TESTS.md §21)
        com.project_t48.t8.instances.InstanceStreams.resubscribe();
        temple.subscribeAlerts(receiveWeak, fonctionUserPreferences.getDeclinedAlerts());
    }

    /** Announces the creation of a group. */
    public static void sendMsgInsertGroup(modelGroup group) {
        temple.announceGroup(group);
    }

    /** Reports a user, a group or a media. */
    public static void sendMsgReport(@Nullable modelReportedWsRequest report) {
        temple.report(report);
    }

    /** Broadcasts a profile change to the other sessions. */
    public static void sendMsgUpdateUser(@Nullable modelUserUpdate updateUser) {
        temple.updateUser(updateUser);
    }

    /**
     * Sends a message in a group.
     *
     * @return {@code false} when it cannot leave now (stream closed, group not connected, key missing): the
     * offline send queue then relays the text once HiF has recorded it
     */
    public static boolean sendMsgMessage(@Nullable modelMessageGroup message) {
        return temple.message(message);
    }

    /** Requests an action on a private group — invitation, ban. */
    public static void sendActionSpecialGroup(@Nullable modelRequestGroupUserWs requestGroupUser) {
        temple.privateGroupAction(requestGroupUser);
    }

    /** Requests users' public profiles; the requester is always the session's account. */
    public static void sendMsgRequestRegisteredUser(@Nullable modelUserRegistered registered) {
        temple.requestUsers(registered);
    }

    // =====================================================================
    // What only Android does for the stream
    // =====================================================================

    /** The host of the Sanctuary's {@link TempleSession}: the services, the screens, the stored keys. */
    private static final class host implements TempleSession.Host {

        @Nullable
        @Override
        public String account() {
            return fonctionUserPreferences.getIdUserCurrent();
        }

        @Nullable
        @Override
        public String device() {
            return fonctionUserPreferences.getIdGenerate();
        }

        @NonNull
        @Override
        public String version() {
            // the versionCode first: HiF reads it to refuse a T8 older than its minimum (HiF APRES-TESTS.md §13)
            return com.project_t48.t8.BuildConfig.VERSION_CODE + "-" + fonctionUserPreferences.versionCodeT8();
        }

        @Override
        public boolean streamOpen() {
            return session().isStreamOpen();
        }

        @Override
        public void streamOpen(boolean open) {
            session().setStreamOpen(open);
        }

        @Nullable
        @Override
        public modelKeyPrivateUser keys() {
            return fonctionUserPreferences.getPrivateKeyUser();
        }

        @Override
        public void keys(@Nullable modelKeyPrivateUser keys) {
            fonctionUserPreferences.setPrivateKey(keys);
        }

        @Override
        public boolean serviceListening() {
            return interfaceMessageService != null;
        }

        @Override
        public void startService() {
            ContextCompat.startForegroundService(context(), new Intent(context(), serviceStartWebSocket.class));
        }

        @Override
        public boolean bubbleListening() {
            return interfaceMessageGroup != null;
        }

        @Override
        public void opened() {
            final interfaceUpdateActivity activity = updateActivity;
            if (activity != null) activity.checkServiceGlobal(null);
        }

        @Override
        public void keysArrived(boolean renewal) {
            // the session just opened (or its keys changed): the server learns whether it wants the weak alerts
            sendAlertSubscriptions(fonctionUserPreferences.isWeakAlerts());
            if (renewal) return;
            final interfaceNotificationWs service = interfaceMessageService;
            if (service != null) service.notificationWs(enumWs.registeredPrivateKeyWs, null, null);
            // the alerts HiF kept while no session of this account was open (the Alerts section)
            com.project_t48.t8.alerts.AppAlertInbox.catchUp(context());
            // the groups that banned the account meanwhile (HiF BANNISSEMENTS.md)
            final Context app = context().getApplicationContext();
            com.project_t48.t8.exclusion.ExclusionHistory.catchUp(app,
                    (idGroup, line) -> PrivateGroupActionHandler.tellExclusion(app, idGroup, line));
            // and the requests to talk, whose questions wait for an answer
            com.project_t48.t8.conversation.Conversations.reload(context());
        }

        @Override
        public void established(boolean restoreGroups) {
            restoreGroups(restoreGroups);
            // the serverless groups start with the stream that signs their signals (once per account)
            com.project_t48.t8.mesh.MeshHost.start(context(), fonctionUserPreferences.getIdUserCurrent());
        }

        @Override
        public void ended(@NonNull enumWs flag) {
            final interfaceNotificationWs service = interfaceMessageService;
            if (service != null) service.notificationWs(flag, null, null);
            final interfaceNotificationWsGroup group = interfaceMessageGroup;
            if (group != null) {
                group.notificationWsGroup(flag, null, null, null, null, null, null, null, null);
            }
            final interfaceUpdateActivity activity = updateActivity;
            if (activity != null) activity.checkServiceGlobal(flag);
        }

        @Override
        public void closing() {
            if (fonctionProtectedUser.isMyServiceRunning(serviceGroup.class, context())) {
                final interfaceNotificationWsGroup group = interfaceMessageGroup;
                if (group != null) group.disconnectFromAllGroup();
                context().stopService(new Intent(context(), serviceGroup.class));
            }
        }

        @Override
        public void closed() {
            session().groups().clear();
            if (fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, context())) {
                context().stopService(new Intent(context(), serviceStartWebSocket.class));
            }
        }

        @Override
        public void capacityRefused(@Nullable String reason) {
            ServerCapacity.refused(reason);
        }

        @Override
        public void obsolete() {
            ServerVersion.obsolete();
        }

        @Override
        public void sessionLost() {
            com.project_t48.t8.client.sessionExpiry.handle(context());
        }

        @Override
        public void keysRefused(boolean tell) {
            if (!tell) return;
            final android.os.Handler handler = T8Context.getHandler();
            final Context app = context();
            if (handler == null || app == null) return;
            handler.post(() -> fonctionSnackBarService.make(app, com.project_t48.t8.R.string.account_keys_unavailable,
                    Snackbar.LENGTH_LONG).show());
        }

        @Override
        public boolean groupReady(@NonNull String idGroup) {
            return session().isGroupReady(idGroup);
        }

        @Override
        public void onStreamThread(boolean entering) {
            // on this thread, a request for a profile must not wait for its own answer
            session().users().setOnSocketThread(entering);
        }
    }

    // =====================================================================
    // Reception
    // =====================================================================

    /**
     * What T8 does with each event of the stream, once the session has taken what concerns the stream itself.
     *
     * <p>The methods are called from the transport's thread, within the session's guard: everything that touches the
     * screen therefore goes through the listener interfaces, which switch thread themselves where needed.
     */
    private static final class events implements TempleListener {

        @Override
        public void onResume(boolean resumed) {
            if (resumed) return;
            // a fresh stream may follow a restart of HiF, whose first computation announces no change of circle: the
            // rights and points are read again, then shown (defect D1 of the tests of 2026-11-23)
            final String idCurrent = fonctionUserPreferences.getIdUserCurrent();
            t8Call.run(() -> {
                com.project_t48.t8.client.AppAccount.state().refresh(t8Client.get(context()), idCurrent);
                final interfaceUpdateActivity screen = updateActivity;
                if (screen != null) screen.notifyCircleChange();
            });
        }

        @Override
        public void onAlert(modelAlert alert) {
            AlertHandler.handle(alert, context(), updateActivity);
        }

        @Override
        public void onNewGroup(modelGroup group) {
            if (group == null) return;
            final interfaceActionFragmentGroup fragment = interfaceFragmentGroup;
            if (fragment != null) fragment.addGroup(group);

            if (group.getIdGroup() == null) return;
            // the creator's device that created it keeps it already (groupCreated, D11); the creator's other devices
            // did not, and a request to that group then showed an empty row there
            if (TempleRules.createdByMe(group, fonctionUserPreferences.getIdUserCurrent())) {
                groupCreated(group);
                return;
            }

            addGroupIfAbsent(enumRefKeyCommon.All, group);

            // an unknown type is only added to the general list
            final enumRefKeyCommon type = typeOf(group);
            if (type != null) addGroupIfAbsent(type, group);
        }

        /**
         * The public profiles requested. The photos that have changed are downloaded again.
         */
        @Override
        public void onRegisteredUsers(List<modelUserWs> users) {
            if (users == null || users.isEmpty()) return;

            final ArrayList<modelUserWs> received = new ArrayList<>(TempleRules.usable(users));

            // compared before the addition: afterwards, the received profile would be its own witness and the photo
            // would never seem to have changed
            final ArrayList<modelUserWs> toDownload = new ArrayList<>(TempleRules.photosToFetch(received,
                    id -> session().users().peek(id), id -> session().avatars().get(id) != null));
            // the circles of the connected user, compared with the profile known before it is replaced
            final String idCurrent = fonctionUserPreferences.getIdUserCurrent();
            final modelUserWs knownSelf = idCurrent != null ? session().users().peek(idCurrent) : null;
            session().users().putAll(received);
            final interfaceUpdateActivity screen = updateActivity;
            CircleChangeWatcher.onProfilesReceived(idCurrent, knownSelf, received, screen == null ? null
                    : () -> t8Call.run(() -> {
                        // the rights are HiF's: read again before the screen displays them again
                        com.project_t48.t8.client.AppAccount.state().refresh(t8Client.get(context()), idCurrent);
                        screen.notifyCircleChange();
                    }));
            if (toDownload.isEmpty()) return;

            new callDownloadImageUserWs(context(), session().avatars(),
                    fonctionModificationInterface.convertDpToPx(context(), 100),
                    fonctionModificationInterface.convertDpToPx(context(), 100))
                    .executeOrder(toDownload);
        }

        /**
         * A message, its edit, a point, or a call.
         *
         * <p>The flag is put back in the message: it is what tells the screen how to display it, and it is found
         * nowhere else in the payload.
         */
        @Override
        public void onMessage(enumWs flag, modelMessageWs messageWs) {
            final interfaceNotificationWsGroup group = interfaceMessageGroup;
            if (group == null || messageWs == null || messageWs.getMessage() == null) return;

            messageWs.getMessage().setTagMessage(flag);

            // a call in progress carries no group: it only concerns the open conversation
            final boolean presCall = TempleRules.murmurFrame(flag);

            group.notificationWsGroup(flag, null,
                    presCall ? null : messageWs.getMessage().getIdGroup(),
                    presCall ? null : messageWs.getGroup(),
                    null, messageWs.getMessage(), null, null, null);
        }

        /**
         * A message was deleted by its author, perhaps from another device of the account. Its row disappears, with
         * nothing in its place: the service removes it from the group's list.
         *
         * <p>Only the identifiers travel (T6 {@code modelDeletedWs}): the message that comes with the event only
         * carries what is needed to find it. Without a listening service, there is no message list to correct, and a
         * group's messages are loaded again from the server.
         */
        @Override
        public void onMessageDeleted(modelDeletedWs deleted) {
            if (deleted == null || deleted.getIdGroup() == null || deleted.getIdMessage() == null) return;

            final interfaceNotificationWsGroup group = interfaceMessageGroup;
            if (group == null) return;

            final modelMessageGroup message = new modelMessageGroup();
            message.setIdGroup(deleted.getIdGroup());
            message.setIdMessage(deleted.getIdMessage());
            message.setIdUser(deleted.getIdUser());
            group.notificationWsGroup(enumWs.notificationDeleteMessageWs, deleted.getIdUser(),
                    deleted.getIdGroup(), null, null, message, null, null, null);
        }

        /**
         * A group was deleted by its creator, perhaps from another device of the account. It disappears with
         * everything it contains: its messages, its key, its requests, its local media, its row in each list. The
         * service removes the group from the session and from the screen.
         *
         * <p>The disk is cleaned here, without a service: what the server no longer says must not come back at the
         * next start, nor be registered again at the next reconnection.
         */
        @Override
        public void onGroupDeleted(modelDeletedWs deleted) {
            if (deleted == null || deleted.getIdGroup() == null) return;

            forgetDeletedGroup(deleted.getIdGroup(), deleted.getIdUser());
        }

        @Override
        public void onUserUpdate(modelUserUpdate update) {
            if (update == null) return;

            final interfaceNotificationWs service = interfaceMessageService;
            if (service != null) {
                service.notificationWs(enumWs.notificationUpdateUser, null, update);
            }
            final String current = fonctionUserPreferences.getIdUserCurrent();
            if (current != null && !current.isEmpty() && current.equals(update.getIdUser())) {
                fonctionUserPreferences.updateUser(session(), current, update);
                final interfaceNotificationWsGroup group = interfaceMessageGroup;
                if (group != null) {
                    group.notificationWsGroup(enumWs.notificationUpdateUser,
                            null, null, null, null, null, update, null, null);
                }
            } else if (update.getRefUpdate() == enumRefUserUpdate.photo) {
                // someone else's photo: their known profile keeps the old address until the next sheet request, which
                // may never come during this session
                fonctionUserPreferences.updateUser(session(), update.getIdUser(), update);
            }
            final interfaceUpdateActivity activity = updateActivity;
            if (activity != null) activity.updateUserInApp(update);
        }

        /**
         * A report. A group's no longer hides it nor marks it: the 13th circle hides the content of banished
         * accounts, which HiF decides (HiF APRES-TESTS.md §11), not a reported group.
         */
        @Override
        public void onReport(modelReportedWsResponse report) {
            if (report == null) return;

            final interfaceNotificationWsGroup group = interfaceMessageGroup;
            if (report.getRefReport() == enumRefReport.group) {
                if (group != null && report.getIdExtra() != null) {
                    group.notificationWsGroup(enumWs.notificationReportWs,
                            null, null, null, null, null, null, report, null);
                }

            } else if (report.getRefReport() == enumRefReport.media) {
                if (group != null && report.getIdExtra() != null) {
                    group.notificationWsGroup(enumWs.notificationReportWs,
                            null, null, null, null, null, null, report, null);
                }

            } else {
                final interfaceNotificationWs service = interfaceMessageService;
                if (service != null) service.notificationWs(enumWs.notificationReportWs, report, null);
            }
        }

        @Override
        public void onRegisteredGroups(modelRegisteredGroupsWs registered) {
            if (registered == null) return;
            Log.i(TAG, "inscription : réponse de HiF, " + (registered.getRegisteredGroups() == null ? 0
                    : registered.getRegisteredGroups().size()) + " groupe(s)");

            final String current = fonctionUserPreferences.getIdUserCurrent();
            final ArrayList<modelGroup> groups = registered.getRegisteredGroups();
            if (groups != null) {
                final interfaceActionFragmentGroup fragment = interfaceFragmentGroup;
                for (modelGroup group : groups) {
                    if (group == null) continue;

                    final boolean followed = TempleRules.followed(group, current);
                    // the chain of the band of the bubble (bug of 2026-12-01, « n'affiche qu'un seul groupe »)
                    if (followed && !session().groups().isConnected(group.getIdGroup())) {
                        session().groups().put(group);
                        Log.i(com.project_t48.t8.bubble.GroupRefusals.TAG, "groupe " + group.getIdGroup()
                                + " rangé dans la session (" + messageCount(group) + " message(s))");
                    } else if (followed) {
                        Log.i(com.project_t48.t8.bubble.GroupRefusals.TAG, "groupe " + group.getIdGroup()
                                + " déjà dans la session : sa liste est gardée");
                    } else {
                        Log.i(com.project_t48.t8.bubble.GroupRefusals.TAG, "groupe " + group.getIdGroup()
                                + " non suivi pour HiF : hors de la session");
                    }
                    if (fragment != null) {
                        fragment.updateGroup(group);
                        // G7 (tests of 2026-11-24): a followed group shows in « Suivi » only
                        if (followed) fragment.groupFollowed(group);
                    }
                }
            }

            // defect D13: the keys of this registration join those kept, the other groups keep theirs
            final com.projectt48.T7.chat.GroupKeys.Merge keys =
                    fonctionUserPreferences.setCommonKey(registered.getModelKeyUserGroup());
            if (keys != null) {
                Log.i(TAG, "clés de groupes : " + keys.received() + " reçue(s), " + keys.replaced()
                        + " remplacée(s), " + keys.added() + " ajoutée(s), " + keys.keys().size() + " gardée(s)");
            }
            final interfaceNotificationWsGroup group = interfaceMessageGroup;
            if (group != null) {
                group.notificationWsGroup(enumWs.registeredGroupsAndKeysWs, current, null, null,
                        null, null, null, null, groups);
            }
            // the groups and their keys are back: the texts written meanwhile are recorded, then relayed
            com.project_t48.t8.outbox.AppOutbox.get().flushAll();
        }

        /**
         * A user left groups — of their own accord, or because their connection dropped.
         */
        @Override
        public void onUserRemoved(modelRemovedUserForGroupWs removed) {
            if (removed == null || removed.getGroupsRemoved() == null) return;

            // Defect D4 (2026-11-23): this device's own departure is never announced to it, it ends with onClose.
            // A departure of its own account comes from another device of the account (an older HiF announced
            // it): removing the groups here emptied this device's bubble while it still showed them.
            if (TempleRules.ownDeparture(removed, fonctionUserPreferences.getIdUserCurrent())) {
                Log.i(TAG, "départ de mon compte depuis un autre appareil, ignoré : "
                        + removed.getGroupsRemoved().keySet());
                return;
            }
            final interfaceNotificationWsGroup group = interfaceMessageGroup;
            for (Map.Entry<String, modelExtraGroupUser> entry : removed.getGroupsRemoved().entrySet()) {
                if (group != null) {
                    group.notificationWsGroup(enumWs.notificationDisconnectToGroups,
                            removed.getIdUser(), entry.getKey(), null, entry.getValue(), null,
                            null, null, null);
                }
            }
        }

        /**
         * An action on membership of a private group: a request received by the creator, an acceptance or a ban
         * received by the member concerned. It did nothing (defect D3 of the tests of 2026-11-23): the creator only
         * saw a request at the next loading.
         */
        @Override
        public void onPrivateGroupAction(modelRequestGroupUserWs request) {
            PrivateGroupActionHandler.handle(context(), request, interfaceFragmentGroup);
        }

        /**
         * A flag T7 cannot type. Nothing is lost silently.
         */
        @Override
        public void onUnknownEvent(enumWs flag, com.projectt48.T6.model.modelInfoWs header, @Nullable String payload) {
            final interfaceNotificationWs service = interfaceMessageService;
            if (flag != null && service != null) service.notificationWs(flag, null, null);
        }
    }

    /**
     * The group type as the application files it, or {@code null} if it is missing or unknown.
     */
    @Nullable
    private static enumRefKeyCommon typeOf(@NonNull modelGroup group) {
        if (group.getTypeGroup() == null) return null;
        try {
            return enumRefKeyCommon.valueOf(group.getTypeGroup().toString());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Adds the group to the list kept for this type, unless it is already there: the creation event may arrive twice,
     * and the creator already has their own.
     */
    private static void addGroupIfAbsent(@NonNull enumRefKeyCommon key, @NonNull modelGroup group) {
        // read, modified and written back in a single block: the screen modifying the same list at the same time no
        // longer loses its write
        fonctionUserPreferences.modifyGroupList(key, stored -> {
            for (modelGroup known : stored) {
                if (group.getIdGroup().equals(known.getIdGroup())) return null;
            }
            stored.add(group);
            return stored;
        });
    }
}
