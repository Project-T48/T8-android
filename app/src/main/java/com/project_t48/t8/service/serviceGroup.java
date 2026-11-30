package com.project_t48.t8.service;

import static android.app.PendingIntent.FLAG_IMMUTABLE;
import static com.projectt48.T6.enums.enumRefActionGroupSuivi.suivi;
import static com.project_t48.t8.webSocket.webSocketHiF.interfaceMessageGroup;

import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.os.IBinder;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.adapter.adapterNotificationWs;
import com.project_t48.t8.adapter.MessageListAdapter;
import com.project_t48.t8.adapter.adapterViewPagerGroupMessage;
import com.project_t48.t8.fragment.fragmentGroup;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.fonction.fonctionLoadMessages;
import com.project_t48.t8.fonction.fonctionLoadUsers;
import com.project_t48.t8.bubble.bubbleMainChat;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.bubble.bubbleRemoveChat;
import com.project_t48.t8.chat.ChatController;
import com.project_t48.t8.chat.ChatServers;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelReportedUser;
import com.project_t48.t8.fonction.NightMode;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.fonction.fonctionRounted;
import com.project_t48.t8.fonction.fonctionSecureDataForSQL;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceNotificationWsGroup;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelExtraGroupMessage;
import com.projectt48.T6.model.modelExtraGroupUser;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.project_t48.t8.model.modelNotificationWs;
import com.projectt48.T6.model.modelReportedWsResponse;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelUserUpdate;
import com.projectt48.T6.model.modelUserWs;
import com.project_t48.t8.webSocket.webSocketHiF;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicReference;
import com.projectt48.T7.chat.MurmurFrames;
import com.project_t48.t8.chat.ChatState;

/**
 * The type Service group.
 */
public class serviceGroup extends Service implements fonctionSecureDataForSQL.CancelForProtected, adapterViewPagerGroupMessage.clickListenerServiceMessageGroup, interfaceNotificationWsGroup {

    public static final String ACTION_Display = "ACTION_Display";
    /**
     * The favourite whose pane the bubble opens on (a notification of its messages, HiF DISCUSSION.md phase 3), with
     * {@link fragmentGroup#EXTRA_ID_GROUP} naming a group of that server.
     */
    public static final String EXTRA_SERVER = "EXTRA_SERVER";
    private static final String Service_Running_Notification_ID = "t8_003";
    private static final String TAG = "serviceGroup";
    private final int FINAL_ID_Service = 33;

    /**
     * La session de chat du processus : les groupes connectés et leurs messages, les profils, les
     * avatars. Le service survit à l'activité et la lit sans écran.
     */
    private final ChatSession session = T8Context.session();

    /**
     * Les événements du flux, traités un par un dans l'ordre d'arrivée.
     */
    private final ExecutorService wsEvents = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8GroupEvents");
        thread.setDaemon(true);
        return thread;
    });
    private volatile boolean destroyed = false;

    /**
     * Le groupe qui était affiché quand le flux est revenu après une perte : rendu à l'écran, et relu, quand
     * la réponse à l'inscription des groupes arrive. Vide hors reprise.
     */
    private final AtomicReference<String> resumeIdGroup = new AtomicReference<>();

    /**
     * True once the bubble showed the connection of the current stream (notices, sound, first group). A later
     * registration answer on that stream is a group joined, shown quietly (defect D10). Cleared at each loss.
     */
    private volatile boolean connectionShown = false;

    @Nullable
    private volatile bubbleMainChat bubbleMainChat;
    private boolean firstLaunch = true;
    private int nbMessage = 1;
    private LayoutInflater inflater;
    @Nullable
    private bubbleRemoveChat bubbleRemoveChat;
    private NotificationManagerCompat manager;
    private NotificationCompat.Builder notificationPresLaunch;

    public serviceGroup() {
    }

    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, T8Context.getAppContext())) {
            T8Context.getAppContext().stopService(new Intent(T8Context.getAppContext(), serviceGroup.class));
            return START_NOT_STICKY;
        }
        // un clic dans la liste des groupes arrive ici avec l'identifiant à ouvrir dans la bulle
        final String idGroup = intent != null ? intent.getStringExtra(fragmentGroup.EXTRA_ID_GROUP) : null;
        // a group of a favourite: the bubble opens on that server's pane, never on a main group of the same id
        final String server = intent != null ? intent.getStringExtra(EXTRA_SERVER) : null;
        if (server != null) {
            final bubbleMainChat bubble = bubbleMainChat;
            if (!destroyed && bubble != null) bubble.showServer(server, idGroup);
            return START_NOT_STICKY;
        }
        if (idGroup != null && !destroyed && bubbleMainChat != null) displayServiceGroup(idGroup);
        return START_NOT_STICKY;
    }

    public void displayServiceGroup(String idGroup) {

        if (fonctionUserPreferences.getCommonKey(idGroup) != null) {
            // si inflater est null cela signifie que le service n'est pas fonctionnel  alors on redemare le service
            final bubbleMainChat bubble = bubbleMainChat;
            if (inflater == null || bubble == null) {
                Intent display = new Intent(T8Context.getAppContext(), serviceGroup.class);
                T8Context.getAppContext().stopService(display);
                try {
                    // le service prend le premier plan dans onCreate : startService lève une exception
                    // dès que l'application n'est plus au premier plan
                    ContextCompat.startForegroundService(T8Context.getAppContext(), display);
                } catch (RuntimeException e) {
                    Log.w(TAG, "redémarrage du service de groupe refusé : " + e);
                }
            } else {
                // a group of the main server: its pane comes in front (HiF DISCUSSION.md phase 3)
                bubble.showMain();
                if (!isDisplayedGroup(bubble, idGroup)) {
                    final modelGroup group = session.groups().get(idGroup);
                    if (group != null) bubble.getChat().displayGroup(group);
                } else {
                    if (session.groups().isConnected(idGroup) && session.groups().get(idGroup) != null) {
                        InsertNewGroupSuivi(Objects.requireNonNull(session.groups().get(idGroup)));
                    }
                }
            }
        } else newGroup();

    }

    public void InsertNewGroupSuivi(@NonNull final modelGroup groupSuivi) {

        if (groupSuivi.getIdGroup() != null && !groupSuivi.getIdGroup().isEmpty()) {
            final bubbleMainChat bubble = bubbleMainChat;
            if (bubble != null) bubble.getAdapterViewPagerGroupMessage().refresh();
        }
        getFirstSelectMessage(groupSuivi.getIdGroup());
    }

    private void getFirstSelectMessage(String id_group) {

        ArrayList<String> idGroups = new ArrayList<>();
        idGroups.add(id_group);
        new fonctionLoadMessages(T8Context.getAppContext(), idGroups, hashMapForMessage -> {
            ArrayList<String> idUserArrayList = new ArrayList<>();

            for (Entry<String, ArrayList<modelMessageGroup>> entry : hashMapForMessage.entrySet()) {
                for (modelMessageGroup messageGroup : entry.getValue()) {
                    if (!idUserArrayList.contains(messageGroup.getIdUser())) {
                        idUserArrayList.add(messageGroup.getIdUser());
                    }
                }
                if (entry.getKey() != null) {
                    try {
                        new fonctionLoadUsers(T8Context.getAppContext(), session, new fonctionLoadUsers.listener() {
                            @Override
                            public void FinishedUserForGroup(String idGroup, enumRefKeyCommon keyCommon, ArrayList<modelGroup> groups) {

                            }

                            @Override
                            public void FinishedUserForRequestGroup(ArrayList<modelRequestGroup> requestGroupUsers) {

                            }
                        }, idUserArrayList, entry.getKey()).send();
                    } catch (RuntimeException e) {
                        Log.w(TAG, "chargement des profils : " + e);
                    }
                    PopulatedArrayList(entry.getValue(), entry.getKey());

                }

            }
        }, (raison) -> {
            // les messages d'un groupe n'ont pas pu être lus (réseau, serveur) : cela se dit, mais la bulle et les
            // autres groupes restent. Le groupe se relira à sa prochaine ouverture ; la bulle entière se fermait,
            // désinscrite de tous les groupes, pour un seul chargement manqué.
            Log.w(TAG, "messages du groupe " + id_group + " non chargés : " + raison);
            fonctionSnackBarService.make(T8Context.getAppContext(), T8Context.getAppContext().getResources().getString(R.string.error_text_url_server), Snackbar.LENGTH_LONG).show();
        }).send();
    }

    private void PopulatedArrayList(@Nullable ArrayList<modelMessageGroup> modelMessageGroups, @Nullable String id_group) {
        if (id_group != null && !id_group.isEmpty() && session.groups().messages(id_group) != null) {

            ArrayList<modelMessageGroup> finalList = new ArrayList<>(session.groups().messages(id_group));
            // sur l'exécuteur des événements : le travail touche aux mêmes listes qu'eux
            try {
                wsEvents.execute(() -> {
                    try {
                        mergeMessages(modelMessageGroups, finalList, id_group);
                    } catch (Exception e) {
                        Log.e(TAG, "fusion des messages : " + e, e);
                    }
                });
            } catch (RejectedExecutionException ignored) {
                // le service est arrêté
            }
        }
    }

    private void mergeMessages(@Nullable ArrayList<modelMessageGroup> modelMessageGroups,
                               @NonNull ArrayList<modelMessageGroup> finalList, @NonNull String id_group) {
        if (modelMessageGroups != null && !modelMessageGroups.isEmpty()) {
            // on verifie que l'id n'est pas contenue dans finalList
            final Set<String> knownIds = new HashSet<>();
            for (modelMessageGroup known : finalList) {
                if (known != null && known.getIdMessage() != null) knownIds.add(known.getIdMessage());
            }
            modelMessageGroups.removeIf(received -> knownIds.contains(received.getIdMessage()));
            // seuls les messages nouveaux s'ajoutent : finalList est une copie de la liste déjà en
            // place, la lui rajouter dupliquait tous les messages à chaque rechargement
            if (!modelMessageGroups.isEmpty() && session.groups().get(id_group) != null) {
                session.groups().addMessages(id_group, false, modelMessageGroups);
            }
        }
    }

    /**
     * Cancel.
     */
    @Override
    public void cancelProtect() {
    }

    void registerForegroundService() {
        createNotificationChannel();
        NotificationCompat.BigTextStyle bigTextStyle = new NotificationCompat.BigTextStyle();
        notificationPresLaunch = new NotificationCompat.Builder(T8Context.getAppContext(), Service_Running_Notification_ID).setContentTitle(getString(R.string.notification_title_group)).setSmallIcon(R.drawable.question_answer).setStyle(bigTextStyle).setColor(ContextCompat.getColor(T8Context.getAppContext(), R.color.color_Blue_Light)).setWhen(System.currentTimeMillis());
        // Take advantage of MediaStyle features

        startForeground(FINAL_ID_Service, notificationPresLaunch.build());
    }

    private void createNotificationChannel() {
        manager = NotificationManagerCompat.from(T8Context.getAppContext());
        if (manager.getNotificationChannel(Service_Running_Notification_ID) == null) {
            NotificationChannel serviceChannel = new NotificationChannel(Service_Running_Notification_ID, getString(R.string.notification_title_group), NotificationManager.IMPORTANCE_DEFAULT);
            manager.createNotificationChannel(serviceChannel);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        // le premier plan se prend avant toute chose : le service peut être lancé par
        // startForegroundService, qui exige startForeground() même si la suite renonce
        registerForegroundService();
        if (!Settings.canDrawOverlays(this)) {
            // sans la permission de superposition, addView lève BadTokenException et fait tomber le processus
            Log.w(TAG, "permission de superposition absente : pas de bulle");
            stopSelf();
            return;
        }
        fonctionCallHandlerSecure.runOnUiThread(() -> displayNotification(getString(R.string.notification_group_connected)));
        WindowManager mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        //Init LayoutInflater : au thème choisi par l'utilisateur, pas à celui du système (un service
        // n'a pas l'AppCompat d'une activité)
        inflater = LayoutInflater.from(NightMode.themed(this));
        try {
            bubbleRemoveChat = new bubbleRemoveChat(inflater, mWindowManager);
            bubbleMainChat = new bubbleMainChat(T8Context.getAppContext(), session, inflater, mWindowManager, bubbleRemoveChat, serviceGroup.this);
        } catch (RuntimeException e) {
            // onDestroy n'est pas appelé après une exception d'onCreate : la première fenêtre posée
            // resterait à l'écran jusqu'à la mort du processus
            Log.e(TAG, "bulle impossible : " + e, e);
            if (bubbleRemoveChat != null) {
                bubbleRemoveChat.remove();
                bubbleRemoveChat = null;
            }
            stopSelf();
            return;
        }
        // l'écouteur ne s'attache qu'une fois la bulle posée : un événement reçu avant elle était perdu,
        // et c'est « groupes inscrits », celui qui affiche la bulle, qui arrive dans cet intervalle
        webSocketHiF.attachListenerWsGroup(this);

        start();
        newGroup();

    }

    /**
     * The screen turned or changed size (C5 of HiF BULLE-V2.md): the closed bubble goes back to its edge. It was only
     * read again at the next gesture before, and could stay off the screen meanwhile.
     */
    @Override
    public void onConfigurationChanged(@NonNull android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        final bubbleMainChat bubble = bubbleMainChat;
        if (bubble != null) bubble.onScreenChanged();
    }

    /**
     * On destroy.
     */
    @Override
    public void onDestroy() {
        super.onDestroy();
        destroyed = true;
        webSocketHiF.detachListenerWsGroup(this);
        wsEvents.shutdownNow();
        if (bubbleMainChat != null) {
            bubbleMainChat.remove();
            bubbleMainChat = null;
        }
        if (bubbleRemoveChat != null) {
            bubbleRemoveChat.remove();
            bubbleRemoveChat = null;
        }
        if (manager != null) manager.cancel(FINAL_ID_Service);
    }

    /**
     * Start.
     */
    protected void start() {
        t8Call.run(() -> t8Client.get(T8Context.getAppContext()).reports().all(),
                new t8Call.onResult<List<modelReportedUser>>() {

                    @Override
                    public void onSuccess(List<modelReportedUser> userReported) {
                        session.reports().replaceAll(userReported);
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        fonctionSnackBarService.make(T8Context.getAppContext(),
                                T8Context.getAppContext().getString(R.string.error_chat_other),
                                Snackbar.LENGTH_SHORT).show();
                    }
                });

    }

    @SuppressLint({"RestrictedApi", "UnspecifiedImmutableFlag", "MissingPermission"})
    private synchronized void displayNotification(String message) {
        // appelée depuis le fil d'affichage et depuis celui des événements : le Builder n'est pas
        // fait pour deux fils à la fois. Une notification arrivée après onDestroy réapparaissait,
        // orpheline, et personne ne la retirait.
        if (destroyed || manager == null || notificationPresLaunch == null) return;
        if (firstLaunch) {
            firstLaunch = false;
            Intent firstIntent = new Intent(T8Context.getAppContext(), NotificationRecever.class);
            firstIntent.setAction(ACTION_Display);
            PendingIntent firstPendingIntent;
            firstPendingIntent = PendingIntent.getBroadcast(T8Context.getAppContext(), 0, firstIntent, FLAG_IMMUTABLE);
            notificationPresLaunch.addAction(R.drawable.send, getString(R.string.notification_group_show_bubble), firstPendingIntent);
        }
        notificationPresLaunch.setContentText(message);
        manager.notify(FINAL_ID_Service, notificationPresLaunch.build());
    }

    /**
     * New group.
     */
    public void newGroup() {
        ArrayList<modelGroup> groupSuivis = fonctionUserPreferences.getListModelGroupByRequest(suivi);
        ArrayList<modelGroup> groupSuivisToSend = new ArrayList<>();
        if (!groupSuivis.isEmpty()) {
            for (com.projectt48.T6.model.modelGroup modelGroupSuivi : groupSuivis) {
                if (!session.groups().isConnected(modelGroupSuivi.getIdGroup())) {
                    groupSuivisToSend.add(modelGroupSuivi);
                }
            }
            webSocketHiF.sendMsgRegisteredGroup(groupSuivisToSend);
        }

    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    /**
     * Listener display group.
     *
     * @param group the group
     */
    @Override
    public void listenerDisplayGroup(@NonNull modelGroup group) {
        final bubbleMainChat bubble = bubbleMainChat;
        if (bubble == null) return;

        if (!isDisplayedGroup(bubble, group.getIdGroup())) {
            bubble.getChat().refreshMessages();
            bubble.getChat().displayGroup(group);
        }

    }

    /**
     * Reçoit un événement du flux.
     *
     * <p>Il est traité sur un fil unique, dans l'ordre d'arrivée : chaque événement partait avant sur
     * son propre fil, si bien qu'une mise à jour pouvait passer devant le message qu'elle modifie, et
     * que les listes et les tables partagées étaient parcourues par plusieurs fils à la fois. Une
     * exception levée par le traitement est journalisée au lieu de tuer le processus.
     */
    @Override
    public void notificationWsGroup(@NotNull enumWs wsEnum,
                                    @Nullable String idUser,
                                    @Nullable String idGroup,
                                    @Nullable modelExtraGroupMessage extraGroupMessage,
                                    @Nullable modelExtraGroupUser extraGroupUser,
                                    @Nullable modelMessageGroup message,
                                    @Nullable modelUserUpdate userUpdate,
                                    @Nullable modelReportedWsResponse report,
                                    @Nullable ArrayList<modelGroup> registeredGroups) {
        try {
            wsEvents.execute(() -> {
                try {
                    handleWsEvent(wsEnum, idUser, idGroup, extraGroupUser, message, userUpdate, report,
                            registeredGroups);
                } catch (Exception e) {
                    Log.e(TAG, "événement " + wsEnum + " : " + e, e);
                }
            });
        } catch (RejectedExecutionException e) {
            // le service est arrêté : plus personne n'attend cet événement
        }
    }

    private void handleWsEvent(@NonNull enumWs wsEnum,
                               @Nullable String idUser,
                               @Nullable String idGroup,
                               @Nullable modelExtraGroupUser extraGroupUser,
                               @Nullable modelMessageGroup message,
                               @Nullable modelUserUpdate userUpdate,
                               @Nullable modelReportedWsResponse report,
                               @Nullable ArrayList<modelGroup> registeredGroups) {
        // un groupe supprimé sort de la session même si l'écran n'est plus là : il ne doit pas être
        // réinscrit à la prochaine reconnexion. Son nom est gardé pour le dire.
        final modelGroup deletedGroup = wsEnum == enumWs.notificationDeleteGroupWs && idGroup != null
                ? session.groups().get(idGroup) : null;
        if (wsEnum == enumWs.notificationDeleteGroupWs) session.groups().remove(idGroup);

        // la bulle d'un événement en attente peut avoir disparu avec le service
        final bubbleMainChat bubble = bubbleMainChat;
        if (destroyed || bubble == null) return;

        final String current = fonctionUserPreferences.getIdUserCurrent();
        // plus de compte (déconnexion en cours) : les événements restants ne concernent plus personne
        if (current == null || current.isEmpty()) return;

        if (wsEnum == enumWs.notificationUpdateUser) {
            if (userUpdate != null && userUpdate.getRefUpdate() != null) onUserUpdated(bubble, current, userUpdate);

        } else if (wsEnum == enumWs.registeredGroupsAndKeysWs) {
            if (idUser != null) onGroupsRegistered(bubble, current, idUser, registeredGroups);

        } else if (wsEnum == enumWs.notificationPointMessageAddWs || wsEnum == enumWs.notificationUpdateMessageWs) {
            if (message != null && message.getIdUser() != null) onMessageChanged(bubble, current, wsEnum, idGroup, message);

        } else if (wsEnum == enumWs.presCallMessageWs || wsEnum == enumWs.removePresCallMessageWs) {
            if (message != null && message.getIdUser() != null) onPresCall(bubble, current, wsEnum, message);

        } else if (wsEnum == enumWs.notificationMessageWs) {
            onNewMessage(bubble, current, idGroup, message);

        } else if (wsEnum == enumWs.failureExitWs || wsEnum == enumWs.normalExitWs) {
            onExit(bubble, idUser);

        } else if (wsEnum == enumWs.notificationDisconnectToGroups) {
            // a member who leaves the group types there no more (D15)
            if (idUser != null && idGroup != null) ChatState.murmurs().ended(ChatServers.main().address(), idGroup, idUser);
            if (idUser != null && idGroup != null && extraGroupUser != null && !idUser.equals(current)) {
                final modelGroup connected = session.groups().get(idGroup);
                if (connected != null) {
                    displayNotificationToCenterPanel(bubble,
                            getString(R.string.group_event_user_left, nameOf(idUser), connected.getName()),
                            idUser, null, null, null);
                }
            }

        } else if (wsEnum == enumWs.notificationReportWs) {
            final ChatController view = bubble.getChat();
            if (report != null && view != null) view.displayMessageReport(report);

        } else if (wsEnum == enumWs.notificationDeleteMessageWs) {
            final ChatController view = bubble.getChat();
            if (idGroup != null && message != null && message.getIdMessage() != null && view != null) {
                view.removeMessage(idGroup, message.getIdMessage());
            }

        } else if (wsEnum == enumWs.notificationDeleteGroupWs) {
            if (idGroup != null) onGroupDeleted(bubble, current, idUser, idGroup, deletedGroup);
        }
    }

    /**
     * Un groupe a été supprimé par son créateur : il quitte la liste de la bulle, son brouillon est oublié,
     * et s'il était affiché un autre groupe suivi prend sa place, s'il en reste. Les autres membres en
     * sont avertis ; le créateur, qui vient de le faire, ne l'est pas.
     */
    private void onGroupDeleted(@NonNull bubbleMainChat bubble, @NonNull String current, @Nullable String idUser,
                                @NonNull String idGroup, @Nullable modelGroup removed) {
        final boolean displayed = isDisplayedGroup(bubble, idGroup);
        final ChatController view = bubble.getChat();
        if (view != null) view.groupDeleted(idGroup);
        bubble.getAdapterViewPagerGroupMessage().refresh();

        if (displayed && view != null) {
            // la session ne contient déjà plus le groupe supprimé
            for (modelGroup next : session.groups().snapshot()) {
                if (next != null && next.getIdGroup() != null && !next.getIdGroup().isEmpty()) {
                    view.displayGroup(next);
                    break;
                }
            }
        }

        if (removed != null && removed.getName() != null && idUser != null && !idUser.equals(current)) {
            displayNotificationToCenterPanel(bubble,
                    getString(R.string.group_event_group_deleted, nameOf(idUser), removed.getName()),
                    idUser, null, null, null);
        }
    }

    private void onUserUpdated(@NonNull bubbleMainChat bubble, @NonNull String current,
                               @NonNull modelUserUpdate update) {
        final String who = update.getIdUser();
        switch (update.getRefUpdate()) {
            case name -> displayNotificationToCenterPanel(bubble,
                    getString(R.string.group_event_name_changed, nameOf(who), update.getValueUpdate()), who, null, null, null);
            case signature -> displayNotificationToCenterPanel(bubble,
                    getString(R.string.group_event_signature_changed, nameOf(who)), who, null, null, null);
            case read13Circle -> {
                if (current.equals(who)) {
                    displayNotificationToCenterPanel(bubble,
                            getString(R.string.group_event_read13_applied, nameOf(who)),
                            who, null, null, null);
                }
                fonctionCallHandlerSecure.runOnUiThread(() -> {
                    final ChatController view = bubble.getChat();
                    final var adapter = view != null ? view.getAdapter(null) : null;
                    // la préférence change la façon de montrer les lignes, pas leur nombre : elles se lient de
                    // nouveau en place
                    if (adapter != null) adapter.refreshRows();
                });
            }
        }
    }

    private void onGroupsRegistered(@NonNull bubbleMainChat bubble, @NonNull String current,
                                    @NonNull String idUser, @Nullable ArrayList<modelGroup> registeredGroups) {
        if (!idUser.equals(current)) {
            displayNotificationToCenterPanel(bubble, getString(R.string.group_event_user_connected, nameOf(idUser)),
                    idUser, null, null, null);
            return;
        }

        final Resources resources = T8Context.getAppContext().getResources();
        if (connectionShown) {
            // defect D10 (tests of 2026-11-24): a group joined on a stream the bubble already showed connected (an
            // accepted request, a group followed from the list) replayed the whole connection: welcome and connected
            // notices, the sound, the list redone and the first group shown again with the circle animation. Only the
            // group joins now.
            tellStatuses(resources, idUser, registeredGroups);
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                if (registeredGroups != null) bubble.getAdapterViewPagerGroupMessage().refresh();
                final ChatController view = bubble.getChat();
                final modelGroup first = bubble.getAdapterViewPagerGroupMessage().getItemFirst();
                // a bubble that showed no group yet shows the first one
                if (view != null && view.getCurrentGroup() == null && first != null) view.displayGroup(first);
            });
            return;
        }
        connectionShown = true;
        final String nameUser = nameOf(idUser);

        displayNotification(resources.getString(R.string.notification_group_waiting));
        displayNotificationToCenterPanel(bubble,
                getString(R.string.group_event_welcome, nameUser),
                idUser, null, null, null);

        tellStatuses(resources, idUser, registeredGroups);
        displayNotificationToCenterPanel(bubble,
                getString(R.string.group_event_connected, nameUser),
                idUser, null, null, null);

        fonctionCallHandlerSecure.runOnUiThread(() -> {
            // le son « connecté » est créé à chaque fois : il ne l'était que si un lecteur existait déjà
            serviceStartWebSocket.playSound(T8Context.getAppContext(), R.raw.connexion_ws);

            if (registeredGroups != null) bubble.getAdapterViewPagerGroupMessage().refresh();
            bubble.setBlocked(false);
            if (!bubble.getMinimalView().isShown()) {
                bubble.getMinimalView().setVisibility(View.VISIBLE);
                bubble.getWidget().setVisibility(View.VISIBLE);
                bubble.setVisibilityNotificationView(false);
            }
        });

        // après une perte, l'écran revient au groupe que l'utilisateur regardait, s'il est toujours suivi
        final String resumed = resumeIdGroup.getAndSet(null);
        final modelGroup back = resumed != null ? session.groups().get(resumed) : null;
        final modelGroup first = back != null ? back : bubble.getAdapterViewPagerGroupMessage().getItemFirst();
        final ChatController view = bubble.getChat();
        if (first != null && view != null) view.displayGroup(first);
        if (back != null) reloadDisplayedGroup(resumed);
    }

    /** What HiF said of each group registered, when it is not « suivi »: banned, deleted, unknown, level, full,
     *  request; a followed group is kept. */
    private void tellStatuses(@NonNull Resources resources, @NonNull String idUser,
                              @Nullable ArrayList<modelGroup> registeredGroups) {
        if (registeredGroups != null) {
            for (modelGroup group : registeredGroups) {
                if (group == null || group.getInfoUser() == null) continue;

                final enumRefActionGroupSuivi status = group.getInfoUser().getUserStatus(idUser);
                if (status == null) continue;

                switch (status) {
                    // chaque état a le texte qui le dit : le serveur répond lawnLevel quand les niveaux de droit
                    // diffèrent et tooManyUser quand le groupe est plein
                    case banned -> displayNotification(resources.getString(R.string.group_register_banned, group.getName()));
                    case delete -> displayNotification(resources.getString(R.string.group_register_deleted, group.getName()));
                    case never -> displayNotification(resources.getString(R.string.group_register_unknown, group.getName()));
                    case lawnLevel -> displayNotification(resources.getString(R.string.group_register_law_level, group.getName()));
                    case tooManyUser -> displayNotification(resources.getString(R.string.group_register_too_many, group.getName()));
                    case request -> displayNotification(resources.getString(R.string.group_register_request, group.getName()));
                    case suivi -> fonctionUserPreferences.updateGroupByType(group);
                    default -> {
                    }
                }
            }
        }
    }

    private void onMessageChanged(@NonNull bubbleMainChat bubble, @NonNull String current,
                                  @NonNull enumWs wsEnum, @Nullable String idGroup,
                                  @NonNull modelMessageGroup message) {
        final modelGroup connected = idGroup != null ? session.groups().get(idGroup) : null;
        if (connected == null || connected.getInfoMessage() == null) return;

        final ArrayList<modelMessageGroup> messages = connected.getInfoMessage().getMessageGroups();
        if (messages == null) return;

        if (wsEnum == enumWs.notificationPointMessageAddWs) {
            synchronized (messages) {
                for (modelMessageGroup item : messages) {
                    if (item != null && message.getIdMessage() != null
                            && message.getIdMessage().equals(item.getIdMessage())) {
                        // le serveur publie les points entiers du message, que chaque vote fait valoir selon
                        // le cercle de son votant : ajouter 1 ici montrait un point là où un vote en vaut
                        // 0,2. Un vote ne retire jamais de point : la valeur ne descend pas.
                        item.setPoints(Math.max(item.getPoints(), message.getPoints()));
                        break;
                    }
                }
            }
            // le vote d'un autre se voit tout de suite sur la ligne affichée, sans attendre qu'elle se relie
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                final ChatController view = bubble.getChat();
                final var adapter = view != null && isDisplayedGroup(bubble, idGroup) ? view.getAdapter(null) : null;
                if (adapter != null) adapter.pointsChanged(message.getIdMessage());
            });
            return;
        }

        if (idGroup.isEmpty()) return;

        final String groupName = connected.getName();
        if (!isDisplayedGroup(bubble, idGroup) && !current.equals(message.getIdUser()) && groupName != null) {
            displayNotificationToCenterPanel(bubble,
                    getString(R.string.group_event_message_updated, nameOf(message.getIdUser()), groupName),
                    message.getIdUser(), getString(R.string.group_event_action_update), v -> displayServiceGroup(idGroup), null);
        }

        // on update le message pour inclure la derniere update
        synchronized (messages) {
            for (modelMessageGroup messageGroup : messages) {
                if (messageGroup != null && message.getIdMessage() != null
                        && message.getIdMessage().equals(messageGroup.getIdMessage())) {
                    messageGroup.setUpdates(message.getUpdates());
                    break;
                }
            }
        }
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final ChatController view = bubble.getChat();
            final var adapter = view != null ? view.getAdapter(null) : null;
            // seul le texte change : la ligne ne se relie pas en entier (une vidéo du message continuerait sinon
            // de s'arrêter à chaque modification) ; un message absent de la liste affichée n'a rien à rafraîchir
            if (adapter != null) adapter.textChanged(message.getIdMessage());
        });
    }

    /**
     * An announcement or an end of typing (defect D15 of the tests of 2026-11-25, HiF IL-ECRIT.md §6): the board of the
     * typists and the draft of the account's other devices take it ({@link MurmurFrames}); the notification « X écrit
     * dans G » and the avatar come once per typing that begins, never for the account itself.
     */
    private void onPresCall(@NonNull bubbleMainChat bubble, @NonNull String current,
                            @NonNull enumWs wsEnum, @NonNull modelMessageGroup message) {
        if (ChatState.frames().received(ChatServers.main().address(), current, wsEnum, message)) {
            final modelUserWs userGroup = session.users().await(message.getIdUser());
            final Bitmap image = session.avatars().get(message.getIdUser());
            if (image != null) {
                fonctionCallHandlerSecure.runOnUiThread(() -> new fonctionRounted(image,
                        R.color.color_Green_Avatar, T8Context.getAppContext(), bubble.getMinimalView()));
            }
            final String groupName = groupName(message.getIdGroup());
            if (userGroup != null && groupName != null) {
                displayNotificationToCenterPanel(bubble,
                        getString(R.string.group_event_typing, nameOf(message.getIdUser()), groupName),
                        message.getIdUser(), getString(R.string.group_event_action_open), v -> displayServiceGroup(message.getIdGroup()), null);
            }
        }
        final ChatController view = bubble.getChat();
        if (view != null) view.includeMessageGroup(message);
    }

    /**
     * La félicitation pour le nombre de messages écrits : un premier palier, puis au-delà de 100 et de 150.
     */
    @NonNull
    private static String messageCountText(@NonNull Context context, int count) {
        final Resources resources = context.getResources();
        if (count < 100) return resources.getQuantityString(R.plurals.message_count_first, count, count);
        if (count < 150) return resources.getQuantityString(R.plurals.message_count_hundred, count, count);
        return resources.getQuantityString(R.plurals.message_count_record, count, count);
    }

    private void onNewMessage(@NonNull bubbleMainChat bubble, @NonNull String current,
                              @Nullable String idGroup, @Nullable modelMessageGroup message) {
        if (message == null) return;
        // the message ends its author's typing there; the account's message from another device clears the draft (D15)
        ChatState.frames().message(ChatServers.main().address(), current, message);

        final Context context = T8Context.getAppContext();
        if (idGroup != null && !idGroup.isEmpty()) {
            final boolean mine = current.equals(message.getIdUser());

            serviceStartWebSocket.playSound(context, mine ? R.raw.sendmessage : R.raw.reception_ws);

            if (!isDisplayedGroup(bubble, idGroup)) {
                if (!mine) {
                    final String groupName = groupName(message.getIdGroup());
                    if (groupName != null) {
                        displayNotificationToCenterPanel(bubble,
                                getString(R.string.group_event_new_message, nameOf(message.getIdUser()), groupName),
                                message.getIdUser(), getString(R.string.group_event_action_message), v -> displayServiceGroup(message.getIdGroup()), null);
                    }
                } else {
                    displayNotificationToCenterPanel(bubble, messageCountText(context, nbMessage),
                            message.getIdUser(), null, null, null);
                    nbMessage++;
                }
            }
        }

        final ChatController view = bubble.getChat();
        if (view != null) view.includeMessageGroup(message);

        final modelUserWs user = session.users().await(message.getIdUser());
        if (user != null && user.getIdUser() != null) {
            final Bitmap image = session.avatars().get(user.getIdUser());
            if (image != null) {
                fonctionCallHandlerSecure.runOnUiThread(() -> new fonctionRounted(image,
                        R.color.color_Green_Avatar, T8Context.getAppContext(), bubble.getMinimalView()));
            }
        }
    }

    private void onExit(@NonNull bubbleMainChat bubble, @Nullable String idUser) {
        connectionShown = false;
        bubble.setBlocked(true);
        disconnectFromAllGroup();

        // the stream is closed: whoever was typing is not known any more (D15)
        ChatState.murmurs().clearServer(ChatServers.main().address());
    }

    /**
     * Le nom d'un utilisateur pour une notification, ou « un inconnu » si son profil n'est pas connu.
     */
    @NonNull
    private String nameOf(@Nullable String idUser) {
        final modelUserWs user = session.users().await(idUser);
        return user != null && user.getName() != null ? user.getName()
                : T8Context.getAppContext().getString(R.string.user_unknown);
    }

    /**
     * Le nom d'un groupe suivi, ou {@code null} s'il n'est pas connecté ou n'a pas de nom.
     */
    @Nullable
    private String groupName(@Nullable String idGroup) {
        final modelGroup group = idGroup != null ? session.groups().get(idGroup) : null;
        return group != null ? group.getName() : null;
    }

    /**
     * Ce groupe est-il celui que la bulle affiche en ce moment ?
     */
    private static boolean isDisplayedGroup(@NonNull bubbleMainChat bubble, @Nullable String idGroup) {
        final ChatController view = bubble.getChat();
        final modelGroup displayed = view != null ? view.getCurrentGroup() : null;
        return displayed != null && displayed.getIdGroup() != null && displayed.getIdGroup().equals(idGroup);
    }

    private void displayNotificationToCenterPanel(@NonNull bubbleMainChat bubble, @NotNull String text,
                                                  @Nullable String idUser, @Nullable String buttonTxt,
                                                  @Nullable View.OnClickListener listener, @Nullable Bitmap bitmap) {

        final modelNotificationWs notificationWs = new modelNotificationWs();
        notificationWs.setIdUser(idUser);
        notificationWs.setTextButton(buttonTxt);
        notificationWs.setListenerButton(listener);
        notificationWs.setNotificationText(text);
        notificationWs.setImageNotification(bitmap);

        // la liste et le compteur sont des vues : ils ne se modifient que sur le fil d'affichage
        // (l'adaptateur était modifié depuis un fil quelconque)
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final adapterNotificationWs notifications = bubble.getNotificationWs();
            if (notifications == null) return;

            final TextView counter = bubble.getNbNotification();
            if (counter != null) {
                int nb = 0;
                try {
                    nb = Integer.parseInt(counter.getText().toString());
                } catch (NumberFormatException ignored) {
                    // un compteur qui n'est pas un nombre repart de zéro
                }
                // « activé » : le compteur est rouge (bubble_counter_tint) dès qu'une notification est déjà comptée
                counter.setActivated(nb != 0);
                counter.setText(String.valueOf(nb + 1));
            }
            notifications.add(notificationWs);
        });
    }

    @Override
    public synchronized void disconnectFromAllGroup() {
        // la bulle n'existe pas encore, ou n'existe plus : il n'y a aucun groupe à quitter
        final bubbleMainChat bubble = bubbleMainChat;
        if (bubble == null || bubble.getAdapterViewPagerGroupMessage() == null) return;

        ArrayList<String> idList = new ArrayList<String>();
        ArrayList<modelGroup> modelGroupSuivis = bubble.getAdapterViewPagerGroupMessage().getItems();
        if (modelGroupSuivis != null && !modelGroupSuivis.isEmpty()) {
            for (int i = 0; i < modelGroupSuivis.size(); i++) {
                if (!idList.contains(modelGroupSuivis.get(i).getIdGroup()))
                    idList.add(modelGroupSuivis.get(i).getIdGroup());
            }
            if (bubble.getChat() != null) bubble.getChat().refreshMessages();
            webSocketHiF.sendMsgDisconnectGroup(idList);
        }
    }

    @Override
    public void onStreamRestored() {
        if (destroyed) return;
        // les groupes ont été oubliés avec l'ancien flux : le groupe affiché se retient ici, avant que
        // l'inscription ne le rende (la réponse remet l'écran sur le premier groupe sans cela)
        final bubbleMainChat bubble = bubbleMainChat;
        final ChatController view = bubble != null ? bubble.getChat() : null;
        final modelGroup shown = view != null ? view.getCurrentGroup() : null;
        resumeIdGroup.set(shown != null ? shown.getIdGroup() : null);
        connectionShown = false;
        start();
        newGroup();
    }

    /**
     * Relit le groupe affiché après une reprise du flux : pendant la coupure le client n'a reçu ni message
     * ni vote ni modification, et le serveur ne rejoue rien. La relecture est celle de tout chargement de
     * messages ; sa fusion ajoute ce qui manque et reprend les points et les modifications
     * ({@link com.projectt48.T7.chat.MessageList#resume}). Un échec ne coupe rien : la connexion vient de revenir, et
     * l'écran garde ce que l'inscription lui a rendu.
     */
    private void reloadDisplayedGroup(@NonNull String idGroup) {
        final ArrayList<String> idGroups = new ArrayList<>();
        idGroups.add(idGroup);
        new fonctionLoadMessages(T8Context.getAppContext(), idGroups, received -> {
            final ArrayList<modelMessageGroup> messages = received.get(idGroup);
            if (messages == null) return;
            // sur l'exécuteur des événements : la fusion touche aux mêmes listes qu'eux
            try {
                wsEvents.execute(() -> {
                    try {
                        final bubbleMainChat bubble = bubbleMainChat;
                        final ChatController view = bubble != null ? bubble.getChat() : null;
                        final MessageListAdapter adapter = view != null && isDisplayedGroup(bubble, idGroup)
                                ? view.getAdapter(null) : null;
                        if (adapter != null) {
                            adapter.resume(messages);
                        } else if (session.groups().messages(idGroup) != null) {
                            // le groupe n'est plus à l'écran : la liste se met à jour, l'écran la lira à l'ouverture
                            mergeMessages(messages, new ArrayList<>(session.groups().messages(idGroup)), idGroup);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "reprise du groupe " + idGroup + " : " + e, e);
                    }
                });
            } catch (RejectedExecutionException ignored) {
                // le service est arrêté
            }
        }, reason -> Log.w(TAG, "reprise : messages du groupe " + idGroup + " non rechargés : " + reason)).send();
    }

    @Override
    public void displayBubble() {
        if (bubbleMainChat != null && bubbleMainChat.getMinimalView() != null && !bubbleMainChat.getMinimalView().isShown()) {
            start();
            newGroup();
        }
    }
}

