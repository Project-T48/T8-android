package com.project_t48.t8.webSocket;


import com.projectt48.T6.enums.enumAlertType;
import com.projectt48.T6.model.modelAlert;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.fonction.CircleRightsSync;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.appelReseau.callDownloadImageUserWs;
import com.project_t48.t8.client.ServerCapacity;
import com.project_t48.t8.client.sessionExpiry;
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
import com.projectt48.T6.model.modelInfoWs;
import com.projectt48.T6.model.modelKeyPrivateUser;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelMessageWs;
import com.projectt48.T6.model.modelRegisteredGroupsWs;
import com.projectt48.T6.model.modelRemovedUserForGroupWs;
import com.projectt48.T6.model.modelReportedWsResponse;
import com.projectt48.T6.model.modelRequestGroupUserWs;
import com.projectt48.T6.model.modelUserRegistered;
import com.projectt48.T6.model.modelUserUpdate;
import com.projectt48.T6.model.modelUserWs;
import com.projectt48.T7.api.capacity;
import com.projectt48.T7.api.maintenance;
import com.projectt48.T7.api.obsolete;
import com.project_t48.t8.client.ServerVersion;
import com.projectt48.T7.interfaces.streamListener;
import com.projectt48.T7.part.reconnection;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Le flux temps réel, vu par T8.
 *
 * <p>Cette classe ne parle plus au réseau : elle traduit. D'un côté le flux de T7, qui remet des
 * modèles typés ; de l'autre les trois interfaces d'écoute de l'application — l'écran de
 * conversation, la liste des groupes, l'activité. Entre les deux, ce que T8 fait de chaque
 * événement : ranger une clé, ajouter un groupe, réveiller un service.
 *
 * <p>Ce qui a disparu : la construction de l'enveloppe {@code modelCompilNormalWsCall}, son
 * chiffrement, la lecture du tableau de deux éléments à la réception, et la vérification d'une clé
 * publique à l'ouverture — cette dernière n'ayant plus d'objet depuis que l'hôte ne manipule plus
 * de clés.
 */
public class webSocketHiF {

    private static final String TAG = "webSocketHiF";

    /**
     * Le nombre maximal d'envois gardés en attente de la clé privée de session. Ils sont rejoués à
     * son arrivée, et oubliés à la fermeture du flux.
     */
    private static final int PENDING_MAX = 32;

    /**
     * Le contexte de l'application, lu à l'usage : figé dans un champ statique, il restait nul pour
     * toujours si la classe était chargée avant {@code Application.onCreate}.
     */
    private static Context context() {
        return T8Context.getAppContext();
    }

    /**
     * La session de chat du processus. Le flux l'écrit, depuis son fil, pendant que les services et
     * l'écran la lisent : c'est elle qui garantit ces accès concurrents.
     */
    private static ChatSession session() {
        return T8Context.session();
    }

    /**
     * Vrai tant que le flux est ouvert.
     */
    private static boolean isReady() {
        return session().isStreamOpen();
    }

    private static void setConnected(boolean open) {
        session().setStreamOpen(open);
    }

    /**
     * Garde de réentrance de {@link #disconnect()} : fermer le flux demande aux groupes de se
     * quitter, ce qui passe par un envoi, dont l'échec fermait à son tour le flux.
     */
    private static final AtomicBoolean disconnecting = new AtomicBoolean(false);

    private static final ConcurrentLinkedQueue<Runnable> pendingSends = new ConcurrentLinkedQueue<>();

    /**
     * Un seul fil pour écrire sur le flux : les envois partent dans l'ordre où ils sont demandés,
     * et la fermeture passe après le dernier d'entre eux.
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

    /**
     * Le minuteur de la fermeture automatique : un seul exécuteur pour toute la vie du processus, et
     * une seule échéance en cours, remplacée sous verrou. Chaque appel créait avant son propre
     * exécuteur : deux appels simultanés en laissaient un, jamais arrêté, qui fermait un flux sain.
     */
    private static final ScheduledExecutorService closer = Executors.newSingleThreadScheduledExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8WsAutoClose");
        thread.setDaemon(true);
        return thread;
    });

    private static final Object autoClosingLock = new Object();

    /**
     * Le rythme des tentatives de reconnexion d'un flux qui marchait.
     */
    private static final reconnection reconnector = new reconnection(webSocketHiF::reconnectAttempt, new androidNetworkWatch());

    /**
     * True from a loss that T7 retries until the stream is established again or closed on purpose (defect D7 of the
     * tests of 2026-11-25): the state button no longer takes the announcement of such a loss for an end.
     */
    private static volatile boolean lossRetried = false;

    /** True while T7 retries a stream that was lost: the loss is not an end, nothing must close it. */
    public static boolean isRetrying() {
        return lossRetried && !isReady();
    }

    /**
     * Posé juste avant de démarrer le service pour une tentative automatique : le {@link #Connect} qui
     * suit ne remet pas à zéro le compte des tentatives, comme le fait une relance de l'utilisateur.
     */
    private static volatile boolean automaticStart = false;

    /** The immediate reopen after T7 renewed the session (defect D7), once until the stream is established. */
    private static final RenewedReopen renewedReopen = new RenewedReopen();

    @Nullable
    private static ScheduledFuture<?> autoClosing;

    /**
     * L'écouteur du flux en cours. T7 prévient l'écouteur d'une fermeture même quand un flux plus
     * récent l'a remplacé ; sans ce repère, la fermeture tardive de l'ancien flux défaisait le nouveau.
     */
    @Nullable
    private static volatile listener active;

    /**
     * Protège les écouteurs : un détachement ne doit pas défaire un attachement fait entre-temps.
     */
    private static final Object listenerLock = new Object();

    public static void attachListenerFragmentGroup(final interfaceActionFragmentGroup listener) {
        synchronized (listenerLock) {
            interfaceFragmentGroup = listener;
        }
    }

    /**
     * Retire l'écouteur, mais seulement s'il est toujours celui qui est enregistré.
     *
     * <p>Quand un fragment en remplace un autre, ou qu'une activité est recréée, la nouvelle instance
     * s'attache avant que l'ancienne soit détruite : le {@code onDestroy} de celle-ci effaçait alors
     * l'écouteur de la nouvelle, qui ne recevait plus rien. Il en va de même des trois suivants.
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
     * Retire le service qui reçoit les événements du flux, s'il est toujours celui qui est
     * enregistré : un service détruit ne doit pas rester retenu par la classe.
     */
    public static void detachMessageService(final interfaceNotificationWs listener) {
        synchronized (listenerLock) {
            if (interfaceMessageService == listener) interfaceMessageService = null;
        }
    }

    // =====================================================================
    // Ouverture et fermeture
    // =====================================================================

    /**
     * Ouvre le flux pour l'utilisateur connecté.
     *
     * <p>L'ouverture ne bloque plus l'appelant : elle partait déjà sur un exécuteur, mais on
     * l'attendait juste après, ce qui annulait le bénéfice.
     *
     * @param idMachine l'identifiant d'installation — le serveur ne garde qu'un flux par appareil
     */
    public static void Connect(String id_user, String idMachine, interfaceNotificationWs messageServer) {
        interfaceMessageService = messageServer;
        // une relance de l'utilisateur repart de zéro ; une tentative automatique garde son compte
        final boolean automatic = automaticStart;
        automaticStart = false;
        if (isReady()) return;

        if (!automatic) {
            reconnector.manualStart();
            renewedReopen.reset();
        }

        openStream(id_user, idMachine);
    }

    private static void openStream(String id_user, String idMachine) {
        scheduleAutoClosing();
        // the versionCode first: HiF reads it to refuse a T8 older than its minimum (HiF APRES-TESTS.md §13)
        final String version = com.project_t48.t8.BuildConfig.VERSION_CODE + "-" + fonctionUserPreferences.versionCodeT8();

        final listener current = new listener();
        active = current;
        // sur le fil d'écriture, comme la fermeture : une fermeture demandée juste avant ne peut pas
        // venir défaire l'ouverture qui la suit
        writer.execute(() -> {
            try {
                t8Client.get(context()).stream().connect(id_user, idMachine, version, current);
            } catch (Exception e) {
                Log.w(TAG, "ouverture du flux : " + e);
            }
        });
    }

    /**
     * Ferme le flux pour de bon : aucune reconnexion ne suivra. C'est la fermeture voulue —
     * déconnexion de l'utilisateur, session perdue, arrêt depuis la notification —, par opposition à
     * {@link #disconnect()} que l'écran appelle aussi après une perte, et qui laisse la reconnexion
     * jouer.
     */
    public static void stop() {
        lossRetried = false;
        reconnector.stop();
        automaticStart = false;
        // la fermeture voulue ne revient pas comme une perte : son onClose tardif ne rejoue ni son d'échec ni
        // annonce aux écrans d'une session que l'utilisateur vient de quitter
        active = null;
        disconnect();
    }

    /**
     * Rouvre le flux tout de suite, services et bulle en place : le bouton « Relancer le service » de la
     * notification. Les groupes se réinscrivent à l'arrivée de la nouvelle clé.
     */
    public static void restart() {
        // la fermeture tardive de l'ancien flux ne doit plus rien défaire
        active = null;
        pendingSends.clear();
        setConnected(false);
        writer.execute(() -> {
            try {
                t8Client.get(context()).stream().close();
            } catch (Exception e) {
                Log.w(TAG, "fermeture du flux : " + e);
            }
        });
        reconnector.restart(interfaceMessageGroup != null);
    }

    /**
     * Une tentative de reconnexion, appelée par le minuteur de {@link reconnection} (T7). Une session que le
     * serveur a perdue entre-temps est rouverte par T7 à l'ouverture du flux, avec le jeton de renouvellement.
     */
    private static void reconnectAttempt() {
        if (isReady()) {
            Log.i(TAG, "reconnexion : tentative " + reconnector.attempts() + " inutile, le flux est ouvert");
            return;
        }

        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final String idMachine = fonctionUserPreferences.getIdGenerate();
        if (idUser == null || idUser.isEmpty() || idMachine == null || idMachine.isEmpty()) {
            // plus d'utilisateur : la session a été quittée entre-temps
            Log.i(TAG, "reconnexion arrêtée : plus de compte sur l'appareil");
            lossRetried = false;
            reconnector.stop();
            return;
        }
        if (interfaceMessageService != null) {
            // le service du flux est toujours là : il suffit de rouvrir
            Log.i(TAG, "reconnexion : tentative " + reconnector.attempts() + "/" + reconnection.MAX_ATTEMPTS
                    + ", le flux se rouvre");
            openStream(idUser, idMachine);
            return;
        }
        Log.i(TAG, "reconnexion : tentative " + reconnector.attempts() + "/" + reconnection.MAX_ATTEMPTS
                + ", le service du flux redémarre");
        // sinon le service rouvre, comme le bouton « relancer » de l'écran
        automaticStart = true;
        try {
            ContextCompat.startForegroundService(context(), new Intent(context(), serviceStartWebSocket.class));
        } catch (RuntimeException e) {
            automaticStart = false;
            Log.w(TAG, "relance du service du flux refusée : " + e + " ; un retour du réseau réessaiera");
            // l'application n'a plus le droit de démarrer ce service : un retour du réseau réessaiera
            reconnector.giveUp();
        }
    }

    /**
     * Remet la bulle en place après une reconnexion : les groupes inscrits sur l'ancien flux ne le sont
     * pas sur le nouveau.
     */
    private static void restoreGroups(boolean bubbleWasAlive) {
        if (!bubbleWasAlive) return;

        session().groups().clear();
        final interfaceNotificationWsGroup group = interfaceMessageGroup;
        if (group != null) {
            group.onStreamRestored();
            return;
        }
        // la fermeture qui a suivi la perte a arrêté la bulle : on la relance
        if (!fonctionUserPreferences.isStartWebSocket()) return;
        try {
            ContextCompat.startForegroundService(context(), new Intent(context(), serviceGroup.class));
        } catch (RuntimeException e) {
            Log.w(TAG, "relance du service de groupe refusée : " + e);
        }
    }

    /**
     * Ferme le flux et remet à zéro ce qui n'a de sens qu'ouvert.
     *
     * <p>Sans réentrance : la fermeture demande aux groupes de se quitter, et l'envoi de cette
     * demande peut échouer et refermer le flux. Sans la garde, la boucle finissait en
     * {@code StackOverflowError} à chaque perte de connexion.
     */
    public static void disconnect() {
        if (!disconnecting.compareAndSet(false, true)) return;
        // defect D4 (2026-11-23): which path ends the stream must be readable in Logcat
        Log.i(TAG, "fermeture du flux demandée par " + caller());
        try {
            pendingSends.clear();
            if (fonctionProtectedUser.isMyServiceRunning(serviceGroup.class, context())) {
                final interfaceNotificationWsGroup group = interfaceMessageGroup;
                if (group != null) group.disconnectFromAllGroup();
                context().stopService(new Intent(context(), serviceGroup.class));
            }

            // sur le fil d'écriture : la demande de départ des groupes part avant la fermeture
            writer.execute(() -> {
                try {
                    t8Client.get(context()).stream().close();
                } catch (Exception e) {
                    Log.w(TAG, "fermeture du flux : " + e);
                }
            });
            setConnected(false);
            session().groups().clear();
            fonctionUserPreferences.setPrivateKey(null);

            if (fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, context())) {
                context().stopService(new Intent(context(), serviceStartWebSocket.class));
            }
            removeAutoClosing();
        } finally {
            disconnecting.set(false);
        }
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
     * Ferme le flux si le serveur n'a rien envoyé dans les trente secondes.
     *
     * <p>Le premier message attendu est la clé privée de session : sans elle aucun envoi n'est
     * autorisé, un flux qui ne la reçoit pas ne sert à rien.
     */
    private static void scheduleAutoClosing() {
        synchronized (autoClosingLock) {
            if (autoClosing != null) autoClosing.cancel(false);
            autoClosing = closer.schedule(() -> {
                // defect D10 (tests of 2026-11-24): the log only named the timer's executor
                Log.w(TAG, "fermeture automatique : la clé de session n'est pas arrivée en 30 s");
                disconnect();
            }, 30, TimeUnit.SECONDS);
        }
    }

    private static void removeAutoClosing() {
        synchronized (autoClosingLock) {
            if (autoClosing != null) {
                autoClosing.cancel(false);
                autoClosing = null;
            }
        }
    }

    // =====================================================================
    // Envois
    // =====================================================================

    /**
     * Demande l'inscription à des groupes.
     *
     * <p>Sans clé privée de session — flux pas encore ouvert, ou clé pas encore arrivée —, la
     * demande attend : fermer le flux pour cela le tuait au moment même où la clé arrivait.
     */
    public static void sendMsgRegisteredGroup(@Nullable ArrayList<modelGroup> groups) {
        register(groups, false, caller());
    }

    /**
     * Sends a registration of groups and watches for HiF's answer (defect D10 of the tests of 2026-11-24): it no longer
     * arms the auto-closing, which closed a working stream 30 s after a registration HiF did not answer. Without answer
     * the registration is sent again once, then only logged.
     *
     * @param retry true for the one sending again
     * @param from  who asked, for the log
     */
    private static void register(@Nullable ArrayList<modelGroup> groups, boolean retry, @NonNull String from) {
        final String key = actionKey(k -> k.getKeyGroup());
        if (!isReady() || key == null) {
            waitForKey(() -> register(groups, retry, from));
            return;
        }
        final int count = groups == null ? 0 : groups.size();
        if (count == 0) {
            // HiF answers nothing to an empty list: the wait for its answer would never end
            Log.w(TAG, "inscription vide non envoyée (" + from + ")");
            return;
        }
        Log.i(TAG, (retry ? "inscription renvoyée : " : "inscription : ") + count + " groupe(s), demandée par " + from);
        final long number = registrations.sent();
        final listener stream = active;
        send(enumWs.registeredGroupsAndKeysWs, groups, key);
        closer.schedule(() -> {
            // answered, or the stream changed meanwhile (the new one registers its groups itself)
            if (!registrations.unanswered(number) || active != stream || !isReady()) return;
            if (retry) {
                Log.w(TAG, "inscription toujours sans réponse de HiF : le flux reste ouvert (" + from + ")");
                return;
            }
            Log.w(TAG, "inscription sans réponse de HiF depuis " + RegistrationWatch.ANSWER_MS / 1000
                    + " s : renvoyée une fois (" + from + ")");
            register(groups, true, from);
        }, RegistrationWatch.ANSWER_MS, TimeUnit.MILLISECONDS);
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
        final com.projectt48.T6.model.modelRequestGroup request = new com.projectt48.T6.model.modelRequestGroup();
        request.setIdGroup(idGroup);
        request.setIdUserRequest(idUser);
        request.setRefActionGroupSuivi(enumRefActionGroupSuivi.request);
        request.setDateRequest(date);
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
    public static void groupCreated(@NonNull modelGroup group) {
        if (group.getIdGroup() == null) return;
        addGroupIfAbsent(enumRefKeyCommon.All, group);
        final enumRefKeyCommon type = typeOf(group);
        if (type != null) addGroupIfAbsent(type, group);
        final String me = fonctionUserPreferences.getIdUserCurrent();
        final com.projectt48.T6.model.modelRequestGroup followed = new com.projectt48.T6.model.modelRequestGroup();
        followed.setIdGroup(group.getIdGroup());
        followed.setIdUserRequest(me);
        followed.setRefActionGroupSuivi(enumRefActionGroupSuivi.suivi);
        followed.setDateRequest(group.getDate());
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

    /** The registrations of groups sent and whether HiF answered them (defect D10). */
    private static final RegistrationWatch registrations = new RegistrationWatch();

    /**
     * Se retire de groupes.
     *
     * <p>Sans flux ouvert il n'y a rien à quitter : le serveur retire de lui-même l'utilisateur dont
     * la connexion tombe. Rien n'est donc fermé ni mis en attente ici — c'est ce qui bouclait avec
     * {@link #disconnect()}.
     */
    public static void sendMsgDisconnectGroup(@NonNull ArrayList<String> idGroups) {
        final String key = actionKey(k -> k.getKeyDisconnectGroup());
        if (!isReady() || key == null || idGroups.isEmpty()) return;

        send(enumWs.notificationDisconnectToGroups, idGroups, key);
    }

    /**
     * Dit au serveur quelles alertes faibles cette session reçoit : toutes si {@code receiveWeak}, sauf celles qu'une page
     * de la section Alertes a refusées ; aucune sinon. Chaque demande est signée avec la clé de son type. Les alertes
     * fortes arrivent toujours.
     */
    public static void sendAlertSubscriptions(boolean receiveWeak) {
        // the favourite instances follow the same choices (HiF APRES-TESTS.md §21)
        com.project_t48.t8.instances.InstanceStreams.resubscribe();
        final modelKeyPrivateUser keys = fonctionUserPreferences.getPrivateKeyUser();
        if (!isReady() || keys == null) return;
        final java.util.Set<String> declined = fonctionUserPreferences.getDeclinedAlerts();
        writer.execute(() -> {
            for (enumAlertType type : enumAlertType.values()) {
                if (type.level() != enumAlertType.Level.weak) continue;
                final boolean receive = com.project_t48.t8.alerts.AlertCatalogue.receives(type, receiveWeak, declined);
                try {
                    t8Client.get(context()).stream().alertSubscription(type, receive, keys);
                } catch (Exception e) {
                    Log.w(TAG, "abonnement " + type + " : " + e);
                }
            }
        });
    }

    /**
     * Annonce la création d'un groupe.
     */
    public static void sendMsgInsertGroup(modelGroup group) {
        if (!isReady()) return;
        send(enumWs.notificationNewGroupWs, group, null);
    }

    /**
     * Signale un utilisateur, un groupe ou un média.
     */
    public static void sendMsgReport(@Nullable modelReportedWsRequest report) {
        if (report == null) return;
        final String key = actionKey(k -> k.getKeySignal());
        if (!isReady() || key == null) {
            waitForKey(() -> sendMsgReport(report));
            return;
        }
        send(enumWs.notificationReportWs, report, key);
    }

    /**
     * Diffuse une modification de profil aux autres sessions.
     */
    public static void sendMsgUpdateUser(@Nullable modelUserUpdate updateUser) {
        if (updateUser == null || updateUser.getKeyForUpdate() == null) return;
        final String key = actionKey(k -> k.getKeyUpdate());
        if (!isReady() || key == null) {
            waitForKey(() -> sendMsgUpdateUser(updateUser));
            return;
        }
        send(enumWs.notificationUpdateUser, updateUser, null);
    }

    /**
     * Envoie un message dans un groupe.
     *
     * <p>La clé qui autorise l'envoi voyage ici dans le modèle, et non à côté : c'est une clé de
     * groupe, pas une clé de compte.
     *
     * @return {@code false} when it cannot leave now (stream closed, group not connected, key missing): the
     * offline send queue then relays the text once HiF has recorded it
     */
    public static boolean sendMsgMessage(@Nullable modelMessageGroup message) {
        if (!isReady() || message == null || message.getIdGroup() == null
                || message.getKeyMessage() == null || !session().isGroupReady(message.getIdGroup())) return false;

        send(enumWs.notificationMessageWs, message, null);
        return true;
    }

    /**
     * Demande une action sur un groupe privé — invitation, bannissement.
     */
    public static void sendActionSpecialGroup(@Nullable modelRequestGroupUserWs requestGroupUser) {
        if (!isReady() || requestGroupUser == null || requestGroupUser.getIdGroup() == null
                || requestGroupUser.getKeyRequestGroupUserWs() == null) return;

        send(enumWs.notificationActionSpecialGroupWs, requestGroupUser, null);
    }

    /**
     * Demande les profils publics d'utilisateurs.
     */
    public static void sendMsgRequestRegisteredUser(@Nullable modelUserRegistered registered) {
        if (registered == null || registered.getKeyUserRegistered() == null) return;

        // le serveur exige que le demandeur soit l'utilisateur de la session : on ne laisse pas
        // l'appelant en décider
        final String current = fonctionUserPreferences.getIdUserCurrent();
        if (current == null || current.isEmpty()) return;
        registered.setIdUserRegistered(current);

        final String key = actionKey(k -> k.getKeyRegisteredUser());
        if (!isReady() || key == null) {
            waitForKey(() -> sendMsgRequestRegisteredUser(registered));
            return;
        }
        send(enumWs.registeredUserWs, registered, null);
    }

    /**
     * L'envoi lui-même, hors du fil d'affichage et dans l'ordre des demandes.
     */
    private static void send(@NonNull enumWs flag, @Nullable Object model, @Nullable String actionKey) {
        writer.execute(() -> {
            try {
                if (!t8Client.get(context()).stream().send(flag, model, actionKey)) disconnect();
            } catch (Exception e) {
                Log.w(TAG, "envoi " + flag + " : " + e);
            }
        });
    }

    /**
     * Garde une demande qui ne peut pas partir tout de suite, en attendant la clé privée.
     */
    private static void waitForKey(@NonNull Runnable send) {
        if (pendingSends.size() < PENDING_MAX) pendingSends.add(send);
    }

    /**
     * Rejoue les demandes en attente — au plus celles qui attendent à l'appel : une demande qui
     * trouve encore la clé absente se remet en file, elle ne doit pas faire tourner la boucle.
     */
    private static void flushPendingSends() {
        for (int remaining = pendingSends.size(); remaining > 0; remaining--) {
            final Runnable send = pendingSends.poll();
            if (send == null) break;
            try {
                send.run();
            } catch (Exception e) {
                Log.w(TAG, "envoi en attente : " + e);
            }
        }
    }

    /**
     * Lit une clé fonctionnelle dans la clé privée de session, si celle-ci est arrivée.
     */
    @Nullable
    private static String actionKey(@NonNull key reader) {
        final modelKeyPrivateUser privateKey = fonctionUserPreferences.getPrivateKeyUser();
        return privateKey != null ? reader.of(privateKey) : null;
    }

    private interface key {
        @Nullable
        String of(@NonNull modelKeyPrivateUser privateKey);
    }

    // =====================================================================
    // Réception
    // =====================================================================

    /**
     * Ce que T8 fait de chaque événement du flux.
     *
     * <p>Les méthodes sont appelées depuis le thread du transport : tout ce qui touche à l'écran
     * passe donc par les interfaces d'écoute, qui rebasculent elles-mêmes où il faut. Une exception
     * qui s'échapperait ici tuerait le fil d'OkHttp, donc le flux : chaque rappel l'attrape et la
     * journalise.
     */
    static class listener implements streamListener {

        @Override
        public void onOpen() {
            // un flux remplacé entre-temps ne dit plus rien du flux en cours
            if (active != this) return;
            safely("onOpen", () -> {
                fonctionUserPreferences.setPrivateKey(null);
                setConnected(true);
                final interfaceUpdateActivity activity = updateActivity;
                if (activity != null) activity.checkServiceGlobal(null);
            });
        }

        /**
         * HiF greeted a numbered connection (the resume, HiF 2.0.0-beta-36, T7 1.0.22). T7 already sent again what HiF
         * had not received, and the frames missed during the cut follow. T8 still rebuilds its groups after a loss
         * (re-registration, then the displayed group read again): the resume adds what that misses — alerts,
         * invitations, reports, profiles — and spares the other members a presence that blinks. Keeping the local state
         * on a resumed stream is left for later (WEBSOCKET.md « La reprise »).
         */
        @Override
        public void onResume(boolean resumed) {
            if (active != this) return;
            Log.i(TAG, resumed ? "flux repris là où il s'était arrêté" : "flux neuf : tout est relu");
            if (resumed) return;
            // a fresh stream may follow a restart of HiF, whose first computation announces no change of circle: the
            // rights and points are read again, then shown (defect D1 of the tests of 2026-11-23)
            final String idCurrent = fonctionUserPreferences.getIdUserCurrent();
            t8Call.run(() -> {
                CircleRightsSync.refresh(t8Client.get(context()), idCurrent);
                final interfaceUpdateActivity screen = updateActivity;
                if (screen != null) screen.notifyCircleChange();
            });
        }

        /**
         * La clé privée de session. Son arrivée lève la fermeture automatique : le flux est utile.
         * C'est aussi le moment où le service peut annoncer « connecté », et où partent les demandes
         * qui n'attendaient que la clé.
         */
        @Override
        public void onPrivateKey(modelKeyPrivateUser privateKey) {
            // la clé d'un flux remplacé signerait les envois du nouveau : le serveur les refuserait tous
            if (active != this) return;
            safely("onPrivateKey", () -> {
                removeAutoClosing();
                // the stream is established: a later renewal of its session may reopen it at once again (defect D7)
                renewedReopen.reset();
                // the keys came: a refusal of the key lock is over
                com.project_t48.t8.client.AccountKeys.recovered();

                // le serveur renouvelle la clé en cours de session, toutes les 24 h : la clé stockée est
                // remplacée, le flux reste ouvert, et le service n'annonce pas une seconde « connexion »
                // (notification et son). onOpen a effacé la clé : une clé déjà là est donc un renouvellement.
                final modelKeyPrivateUser previous = fonctionUserPreferences.getPrivateKeyUser();
                final boolean renewal = previous != null && previous.getKeyRegisteredUser() != null;

                fonctionUserPreferences.setPrivateKey(privateKey);
                // la session vient d'ouvrir (ou ses clés de changer) : le serveur apprend si elle veut les alertes faibles
                sendAlertSubscriptions(fonctionUserPreferences.isWeakAlerts());

                final reconnection.recovery recovery = renewal ? null : reconnector.established();
                if (!renewal && lossRetried) Log.i(TAG, "reconnexion réussie");
                if (!renewal) lossRetried = false;
                if (!renewal) {
                    final interfaceNotificationWs service = interfaceMessageService;
                    if (service != null) service.notificationWs(enumWs.registeredPrivateKeyWs, null, null);
                    // the alerts HiF kept while no session of this account was open (the Alerts section)
                    com.project_t48.t8.alerts.AppAlertInbox.catchUp(context());
                }
                flushPendingSends();
                if (recovery != null && recovery.afterLoss()) restoreGroups(recovery.restore());
                // the serverless groups start with the stream that signs their signals (once per account)
                com.project_t48.t8.mesh.MeshHost.start(context(), fonctionUserPreferences.getIdUserCurrent());
            });
        }

        @Override
        public void onAlert(modelAlert alert) {
            safely("onAlert", () -> AlertHandler.handle(alert, context(), updateActivity));
        }

        @Override
        public void onNewGroup(modelGroup group) {
            safely("onNewGroup", () -> {
                if (group == null) return;
                final interfaceActionFragmentGroup fragment = interfaceFragmentGroup;
                if (fragment != null) fragment.addGroup(group);

                if (group.getIdGroup() == null) return;
                // the creator's device that created it keeps it already (groupCreated, D11); the creator's other devices
                // did not, and a request to that group then showed an empty row there
                if (java.util.Objects.equals(fonctionUserPreferences.getIdUserCurrent(), group.getIdUser())) {
                    groupCreated(group);
                    return;
                }

                addGroupIfAbsent(enumRefKeyCommon.All, group);

                // un type inconnu n'est ajouté qu'à la liste générale
                final enumRefKeyCommon type = typeOf(group);
                if (type != null) addGroupIfAbsent(type, group);
            });
        }

        @Override
        public void onRegisteredGroups(modelRegisteredGroupsWs registered) {
            if (active != this) return;
            safely("onRegisteredGroups", () -> {
                registrations.answered();
                removeAutoClosing();
                if (registered == null) return;
                Log.i(TAG, "inscription : réponse de HiF, " + (registered.getRegisteredGroups() == null ? 0
                        : registered.getRegisteredGroups().size()) + " groupe(s)");

                final String current = fonctionUserPreferences.getIdUserCurrent();
                final ArrayList<modelGroup> groups = registered.getRegisteredGroups();
                if (groups != null) {
                    final interfaceActionFragmentGroup fragment = interfaceFragmentGroup;
                    for (modelGroup group : groups) {
                        if (group == null) continue;

                        final boolean followed = group.getIdGroup() != null && group.getInfoUser() != null
                                && enumRefActionGroupSuivi.suivi.equals(group.getInfoUser().getUserStatus(current));
                        if (followed && !session().groups().isConnected(group.getIdGroup())) {
                            session().groups().put(group);
                        }
                        if (fragment != null) {
                            fragment.updateGroup(group);
                            // G7 (tests of 2026-11-24): a followed group shows in « Suivi » only
                            if (followed) fragment.groupFollowed(group);
                        }
                    }
                }

                // defect D13: the keys of this registration join those kept, the other groups keep theirs
                final com.project_t48.t8.session.GroupKeys.Merge keys =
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
            });
        }

        /**
         * Un utilisateur a quitté des groupes — de son fait, ou parce que sa connexion est tombée.
         */
        @Override
        public void onUserRemoved(modelRemovedUserForGroupWs removed) {
            safely("onUserRemoved", () -> {
                removeAutoClosing();
                if (removed == null || removed.getGroupsRemoved() == null) return;

                // Defect D4 (2026-11-23): this device's own departure is never announced to it, it ends with onClose.
                // A departure of its own account comes from another device of the account (an older HiF announced
                // it): removing the groups here emptied this device's bubble while it still showed them.
                if (java.util.Objects.equals(fonctionUserPreferences.getIdUserCurrent(), removed.getIdUser())) {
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
            });
        }

        /**
         * Les profils publics demandés. Les photos qui ont changé sont retéléchargées.
         */
        @Override
        public void onRegisteredUsers(List<modelUserWs> users) {
            safely("onRegisteredUsers", () -> {
                if (users == null || users.isEmpty()) return;

                final ArrayList<modelUserWs> received = new ArrayList<>(users);
                received.removeIf(user -> user == null || user.getIdUser() == null);

                // comparé avant l'ajout : après, le profil reçu serait son propre témoin et la
                // photo ne paraîtrait jamais avoir changé
                final ArrayList<modelUserWs> toDownload = new ArrayList<>();
                for (modelUserWs user : received) {
                    if (user.getPhotoUser() == null || user.getPhotoUser().isEmpty()) continue;

                    final modelUserWs known = session().users().peek(user.getIdUser());
                    if (known == null || !user.getPhotoUser().equals(known.getPhotoUser())
                            || session().avatars().get(user.getIdUser()) == null) {
                        toDownload.add(user);
                    }
                }
                // the circles of the connected user, compared with the profile known before it is replaced
                final String idCurrent = fonctionUserPreferences.getIdUserCurrent();
                final modelUserWs knownSelf = idCurrent != null ? session().users().peek(idCurrent) : null;
                session().users().putAll(received);
                final interfaceUpdateActivity screen = updateActivity;
                CircleChangeWatcher.onProfilesReceived(idCurrent, knownSelf, received, screen == null ? null
                        : () -> t8Call.run(() -> {
                            // les droits sont ceux de HiF : relus avant que l'écran ne les réaffiche
                            CircleRightsSync.refresh(t8Client.get(context()), idCurrent);
                            screen.notifyCircleChange();
                        }));
                if (toDownload.isEmpty()) return;

                new callDownloadImageUserWs(context(), session().avatars(),
                        fonctionModificationInterface.convertDpToPx(context(), 100),
                        fonctionModificationInterface.convertDpToPx(context(), 100))
                        .executeOrder(toDownload);
            });
        }

        /**
         * Un message, sa modification, un point, ou un appel.
         *
         * <p>Le drapeau est reposé dans le message : c'est lui qui dit à l'écran comment l'afficher,
         * et il ne se retrouve nulle part ailleurs dans la charge.
         */
        @Override
        public void onMessage(enumWs flag, modelMessageWs messageWs) {
            safely("onMessage", () -> {
                final interfaceNotificationWsGroup group = interfaceMessageGroup;
                if (group == null || messageWs == null || messageWs.getMessage() == null) return;

                messageWs.getMessage().setTagMessage(flag);

                // un appel en cours ne porte pas de groupe : il ne concerne que la conversation ouverte
                final boolean presCall = flag == enumWs.presCallMessageWs
                        || flag == enumWs.removePresCallMessageWs;

                group.notificationWsGroup(flag, null,
                        presCall ? null : messageWs.getMessage().getIdGroup(),
                        presCall ? null : messageWs.getGroup(),
                        null, messageWs.getMessage(), null, null, null);
            });
        }

        /**
         * Un message a été supprimé par son auteur, peut-être depuis un autre appareil du compte. Sa ligne
         * disparaît, sans rien à sa place : le service la retire de la liste du groupe.
         *
         * <p>Seuls les identifiants voyagent (T6 {@code modelDeletedWs}) : le message qui accompagne
         * l'événement n'en porte que ce qu'il faut pour le retrouver. Sans service à l'écoute, il n'y a
         * pas de liste de messages à corriger, et les messages d'un groupe se rechargent du serveur.
         */
        @Override
        public void onMessageDeleted(modelDeletedWs deleted) {
            safely("onMessageDeleted", () -> {
                if (deleted == null || deleted.getIdGroup() == null || deleted.getIdMessage() == null) return;

                final interfaceNotificationWsGroup group = interfaceMessageGroup;
                if (group == null) return;

                final modelMessageGroup message = new modelMessageGroup();
                message.setIdGroup(deleted.getIdGroup());
                message.setIdMessage(deleted.getIdMessage());
                message.setIdUser(deleted.getIdUser());
                group.notificationWsGroup(enumWs.notificationDeleteMessageWs, deleted.getIdUser(),
                        deleted.getIdGroup(), null, null, message, null, null, null);
            });
        }

        /**
         * Un groupe a été supprimé par son créateur, peut-être depuis un autre appareil du compte. Il
         * disparaît avec tout ce qu'il contient : ses messages, sa clé, ses demandes, ses médias locaux,
         * sa ligne dans chaque liste. Le service retire le groupe de la session et de l'écran.
         *
         * <p>Le disque se nettoie ici, sans service : ce que le serveur ne dit plus ne doit pas revenir
         * au prochain démarrage, ni être réinscrit à la prochaine reconnexion.
         */
        @Override
        public void onGroupDeleted(modelDeletedWs deleted) {
            safely("onGroupDeleted", () -> {
                if (deleted == null || deleted.getIdGroup() == null) return;

                forgetDeletedGroup(deleted.getIdGroup(), deleted.getIdUser());
            });
        }

        @Override
        public void onUserUpdate(modelUserUpdate update) {
            safely("onUserUpdate", () -> {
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
                    // la photo d'un autre : son profil connu garde l'ancienne adresse jusqu'à la prochaine
                    // demande de fiche, qui peut ne jamais venir pendant cette session
                    fonctionUserPreferences.updateUser(session(), update.getIdUser(), update);
                }
                final interfaceUpdateActivity activity = updateActivity;
                if (activity != null) activity.updateUserInApp(update);
            });
        }

        /**
         * Un signalement. Celui d'un groupe ne le cache plus et ne le marque plus : le 13ème cercle masque le
         * contenu des comptes bannis, que HiF décide (HiF APRES-TESTS.md §11), pas un groupe signalé.
         */
        @Override
        public void onReport(modelReportedWsResponse report) {
            safely("onReport", () -> {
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
            });
        }

        /**
         * Une action sur l'appartenance à un groupe privé : une demande reçue par la créatrice, une acceptation ou un
         * bannissement reçus par le membre visé. Elle ne faisait rien (défaut D3 des tests du 2026-11-23) : la
         * créatrice ne voyait une demande qu'au chargement suivant.
         */
        @Override
        public void onPrivateGroupAction(modelRequestGroupUserWs request) {
            if (active != this) return;
            safely("onPrivateGroupAction",
                    () -> PrivateGroupActionHandler.handle(context(), request, interfaceFragmentGroup));
        }

        /**
         * Un drapeau que T7 ne sait pas typer. Rien n'est perdu en silence.
         */
        @Override
        public void onUnknownEvent(enumWs flag, modelInfoWs header, @Nullable String payload) {
            safely("onUnknownEvent", () -> {
                final interfaceNotificationWs service = interfaceMessageService;
                if (flag != null && service != null) service.notificationWs(flag, null, null);
            });
        }

        /**
         * Le serveur a refusé la session et T7 n'a pas pu la rouvrir (jeton de renouvellement absent ou refusé) :
         * plus rien à retenter, l'utilisateur doit se reconnecter.
         */
        @Override
        public void onSessionLost() {
            if (active != this) return;

            safely("onSessionLost", () -> {
                lossRetried = false;
                reconnector.stop();
                setConnected(false);
                notifyExit(enumWs.failureExitWs);
                sessionExpiry.handle(context());
            });
        }

        /**
         * Le flux s'est fermé proprement.
         *
         * <p>C'est le pendant local de {@link #onUserRemoved} : celui-ci dit qu'un <em>autre</em>
         * utilisateur est parti, celui-là que c'est nous. Les deux passaient auparavant par le même
         * drapeau, ce qui les rendait indiscernables.
         */
        @Override
        public void onClose(int code, String reason) {
            // defect D4 (2026-11-23): every end of stream is logged with HiF's code and reason
            Log.i(TAG, "fin du flux : code " + code + " « " + reason + " »" + (active != this ? " (flux remplacé)" : ""));
            // la fermeture tardive d'un flux déjà remplacé ne concerne pas le flux en cours
            if (active != this) return;

            safely("onClose", () -> {
                // T7 renewed the session HiF refused, a token from before a restart of HiF (defect D7 of the tests of
                // 2026-11-24): the stream opens again at once with the new token, nothing announced, nothing stopped
                if (reopenAfterRenewal(code, reason)) return;
                // a full or overloaded HiF (capacity, HiF beta-34): said once, then tried again on the timer, even a
                // first stream, which an ordinary loss does not retry
                if (capacity.refusedStream(code, reason)) {
                    ServerCapacity.refused(reason);
                    reconnector.refusedForNow(interfaceMessageGroup != null);
                    setConnected(false);
                    if (!reconnector.claimAnnouncement()) {
                        pendingSends.clear();
                        removeAutoClosing();
                        return;
                    }
                    notifyExit(enumWs.normalExitWs);
                    disconnect();
                    return;
                }
                // HiF refuses this version (HiF APRES-TESTS.md §13): final, the update screen takes over
                if (obsolete.refusedStream(code, reason)) {
                    lossRetried = false;
                    reconnector.stop();
                    setConnected(false);
                    notifyExit(enumWs.normalExitWs);
                    disconnect();
                    ServerVersion.obsolete();
                    return;
                }
                // HiF under maintenance (emergency mode or its administration): tried again every minute at most
                // for as long as it lasts, said once like the capacity
                if (code == 1013 && maintenance.REASON.equals(reason)) {
                    reconnector.serverAway(maintenanceRetryMillis(), interfaceMessageGroup != null);
                    setConnected(false);
                    if (!reconnector.claimAnnouncement()) {
                        pendingSends.clear();
                        removeAutoClosing();
                        return;
                    }
                    notifyExit(enumWs.normalExitWs);
                    disconnect();
                    return;
                }
                // the key lock (HiF beta-83): the keys of the account are unavailable or a key did not match; the
                // stream reopens by itself and receives the stored keys, the state button says why, once
                if (com.project_t48.t8.client.AccountKeys.refusedStream(code, reason)) {
                    com.project_t48.t8.client.AccountKeys.refused();
                    streamLost(enumWs.failureExitWs, true);
                    return;
                }
                // le serveur qui s'arrête ou redémarre dit « reviens plus tard » : le flux se rouvre
                if (isTransient(code)) {
                    streamLost(enumWs.normalExitWs, true);
                    return;
                }
                // Le serveur ferme aussi les flux ouverts avec un jeton révoqué (déconnexion depuis un
                // autre appareil) : quel qu'en soit le code, c'est une déconnexion normale, sans erreur.
                // L'écran la finissait déjà en appelant disconnect() ; le faire ici couvre aussi
                // l'absence d'écran, où la clé et les groupes d'une session morte restaient en place.
                lossRetried = false;
                reconnector.stop();
                setConnected(false);
                notifyExit(enumWs.normalExitWs);
                disconnect();
            });
        }

        @Override
        public void onError(Throwable cause) {
            if (active != this) return;

            safely("onError", () -> {
                // Un message illisible (charge mal formée, drapeau inconnu de ce T6) arrive aussi par onError, et T7
                // garde alors le flux ouvert pour écouter la suite. Le marquer fermé coupait l'application d'un flux
                // vivant : plus aucun envoi, la bulle en échec, et aucune reconnexion puisque rien n'était perdu.
                if (isStreamOpen()) {
                    Log.w(TAG, "message illisible ignoré, le flux reste ouvert : " + cause);
                    return;
                }
                Log.i(TAG, "flux perdu sur erreur : " + cause);
                streamLost(enumWs.failureExitWs, false);
            });
        }

    }

    /**
     * Exécute le corps d'un rappel du flux en attrapant ce qu'il lève : le rappel tourne sur le fil
     * d'OkHttp, qu'une exception tuerait avec le flux.
     */
    private static void safely(@NonNull String callback, @NonNull Runnable body) {
        // sur ce fil, une demande de profil ne doit pas attendre sa propre réponse
        session().users().setOnSocketThread(true);
        try {
            body.run();
        } catch (Exception e) {
            Log.e(TAG, callback + " : " + e, e);
        } finally {
            session().users().setOnSocketThread(false);
        }
    }

    /**
     * Annonce la fin du flux au service, à la bulle et à l'écran.
     */
    private static void notifyExit(@NonNull enumWs flag) {
        // les envois gardés visaient la session qui vient de tomber
        pendingSends.clear();
        try {
            final interfaceNotificationWs service = interfaceMessageService;
            if (service != null) service.notificationWs(flag, null, null);
            final interfaceNotificationWsGroup group = interfaceMessageGroup;
            if (group != null) {
                group.notificationWsGroup(flag, null, null, null, null, null, null, null, null);
            }
            final interfaceUpdateActivity activity = updateActivity;
            if (activity != null) activity.checkServiceGlobal(flag);
        } finally {
            // la fermeture automatique doit tomber même si un écouteur a échoué
            removeAutoClosing();
        }
    }

    /**
     * Les codes de fermeture qui disent « reviens plus tard » : 1001 (le serveur s'en va), 1011 (erreur
     * interne), 1012 (redémarrage), 1013 (réessayer plus tard). Les autres — dont 1000, que le serveur
     * emploie pour une session révoquée ou une déconnexion — sont définitifs.
     */
    private static boolean isTransient(int code) {
        return code == 1001 || code == 1011 || code == 1012 || code == 1013;
    }

    /**
     * Opens the stream again right away after T7 renewed its session (defect D7): no end is announced, the services,
     * the bubble and the sends waiting for the key stay in place.
     *
     * @return false when the close is not T7's renewal, when the reopen was already used since the stream was last
     * established, or when no account is open: the close then goes the ordinary way
     */
    private static boolean reopenAfterRenewal(int code, @Nullable String reason) {
        if (!RenewedReopen.isRenewal(code, reason)) return false;
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final String idMachine = fonctionUserPreferences.getIdGenerate();
        if (idUser == null || idUser.isEmpty() || idMachine == null || idMachine.isEmpty()) return false;
        if (!renewedReopen.claim(code, reason)) {
            Log.i(TAG, "session renouvelée une seconde fois avant l'ouverture : traitée comme une perte");
            return false;
        }
        Log.i(TAG, "session renouvelée par T7 : flux rouvert tout de suite, sans annonce");
        // HiF accepted the handshake before closing it: the stream was marked open
        setConnected(false);
        openStream(idUser, idMachine);
        return true;
    }

    /** When the server said to call again, from its last answer; 0 when it did not say. */
    private static long maintenanceRetryMillis() {
        try {
            return t8Client.get(context()).maintenance().retryAfterSeconds() * 1000L;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private static boolean isStreamOpen() {
        try {
            return t8Client.get(context()).stream().isOpen();
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Le flux est perdu. S'il marchait, une reconnexion se programme ; la perte n'est annoncée (son
     * d'échec, écrans d'erreur, fermeture des services par l'écran) qu'une fois par série : les
     * tentatives qui échouent ensuite restent muettes.
     *
     * @param teardown vrai pour fermer aussi les services, comme le fait une fermeture annoncée
     */
    private static void streamLost(@NonNull enumWs flag, boolean teardown) {
        setConnected(false);
        final boolean retrying = reconnector.lost(interfaceMessageGroup != null);
        lossRetried = retrying;
        // defect D7 (tests of 2026-11-25): whether T7 retries, and how far it is, must be readable in Logcat
        if (!retrying) {
            Log.i(TAG, "perte définitive : aucune reconnexion ne suivra");
        } else if (reconnector.attempts() >= reconnection.MAX_ATTEMPTS) {
            Log.w(TAG, "perte : les " + reconnection.MAX_ATTEMPTS + " tentatives sont passées, seul un retour du "
                    + "réseau ou le bouton relancera");
        } else {
            Log.i(TAG, "perte : T7 réessaie, tentative " + reconnector.attempts() + "/" + reconnection.MAX_ATTEMPTS
                    + " programmée");
        }
        if (retrying && !reconnector.claimAnnouncement()) {
            pendingSends.clear();
            removeAutoClosing();
            return;
        }
        notifyExit(flag);
        if (teardown) disconnect();
    }

    /**
     * Le type de groupe tel que l'application le range, ou {@code null} s'il est absent ou inconnu.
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
     * Ajoute le groupe à la liste conservée pour ce type, sauf s'il y est déjà : l'événement de
     * création peut arriver deux fois, et le créateur a déjà le sien.
     */
    private static void addGroupIfAbsent(@NonNull enumRefKeyCommon key, @NonNull modelGroup group) {
        // lu, modifié et réécrit d'un seul bloc : l'écran qui modifie la même liste en même temps ne
        // perd plus son écriture
        fonctionUserPreferences.modifyGroupList(key, stored -> {
            for (modelGroup known : stored) {
                if (group.getIdGroup().equals(known.getIdGroup())) return null;
            }
            stored.add(group);
            return stored;
        });
    }
}
