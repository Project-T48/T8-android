package com.project_t48.t8.service;

import static android.app.PendingIntent.FLAG_IMMUTABLE;
import static com.projectt48.T6.enums.enumRefActionGroupSuivi.suivi;
import static com.project_t48.t8.model.modelCommonWs.addMessageToGroup;
import static com.project_t48.t8.model.modelCommonWs.getGroupConnectedReadOnly;
import static com.project_t48.t8.model.modelCommonWs.getImageUser;
import static com.project_t48.t8.model.modelCommonWs.getMapGroupConnected;
import static com.project_t48.t8.model.modelCommonWs.getMapMessageGroups;
import static com.project_t48.t8.model.modelCommonWs.getUserService;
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
import com.project_t48.t8.adapter.adapterViewPagerGroupMessage;
import com.project_t48.t8.fragment.fragmentGroup;
import com.project_t48.t8.fragment.fragment_include_view_recyclerView_service;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.fonction.fonctionLoadMessages;
import com.project_t48.t8.fonction.fonctionLoadUsers;
import com.project_t48.t8.bubble.bubbleMainChat;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.bubble.bubbleRemoveChat;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelReportedUser;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.fonction.fonctionRounted;
import com.project_t48.t8.fonction.fonctionSecureDataForSQL;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceNotificationWsGroup;
import com.project_t48.t8.model.modelCommonWs;
import com.projectt48.T6.model.modelExtraGroupMessage;
import com.projectt48.T6.model.modelExtraGroupUser;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelNbMessageGroupUser;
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

/**
 * The type Service group.
 */
public class serviceGroup extends Service implements fonctionSecureDataForSQL.CancelForProtected, adapterViewPagerGroupMessage.clickListenerServiceMessageGroup, interfaceNotificationWsGroup {

    public static final String ACTION_Display = "ACTION_Display";
    private static final String Service_Running_Notification_ID = "t8_003";
    private static final String TAG = "serviceGroup";
    private static final String UNKNOWN_USER = "un inconnu";
    private final int FINAL_ID_Service = 33;

    /**
     * Les événements du flux, traités un par un dans l'ordre d'arrivée.
     */
    private final ExecutorService wsEvents = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8GroupEvents");
        thread.setDaemon(true);
        return thread;
    });
    private volatile boolean destroyed = false;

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

    public static void addUpdateNbMessageUserGroup(@NonNull modelNbMessageGroupUser nbMessageGroupUser) {
        String values = nbMessageGroupUser.getIdUser() + nbMessageGroupUser.getIdGroup();
        modelCommonWs.nbMessageGroupUsers.put(values, nbMessageGroupUser);
    }

    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, T8Context.getAppContext())) {
            T8Context.getAppContext().stopService(new Intent(T8Context.getAppContext(), serviceGroup.class));
            return START_NOT_STICKY;
        }
        // un clic dans la liste des groupes arrive ici avec l'identifiant à ouvrir dans la bulle
        final String idGroup = intent != null ? intent.getStringExtra(fragmentGroup.EXTRA_ID_GROUP) : null;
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
                if (!isDisplayedGroup(bubble, idGroup)) {
                    final modelGroup group = getMapGroupConnected().get(idGroup);
                    if (group != null) bubble.getView_service().displayGroup(group);
                } else {
                    if (getMapGroupConnected().containsKey(idGroup) && getMapGroupConnected().get(idGroup) != null) {
                        InsertNewGroupSuivi(Objects.requireNonNull(getMapGroupConnected().get(idGroup)));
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
                        new fonctionLoadUsers(T8Context.getAppContext(), new fonctionLoadUsers.listener() {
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
            if (fonctionProtectedUser.isMyServiceRunning(serviceGroup.class, T8Context.getAppContext())) {
                disconnectFromAllGroup();
                T8Context.getAppContext().stopService(new Intent(T8Context.getAppContext(), serviceGroup.class));
            }
            fonctionSnackBarService.make(T8Context.getAppContext(), T8Context.getAppContext().getResources().getString(R.string.error_text_url_server), Snackbar.LENGTH_LONG).show();
        }).send();
    }

    private void PopulatedArrayList(@Nullable ArrayList<modelMessageGroup> modelMessageGroups, @Nullable String id_group) {
        if (id_group != null && !id_group.isEmpty() && getMapMessageGroups(id_group) != null) {

            ArrayList<modelMessageGroup> finalList = new ArrayList<>(getMapMessageGroups(id_group));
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
            if (!modelMessageGroups.isEmpty() && getMapGroupConnected().get(id_group) != null) {
                addMessageToGroup(id_group, false, modelMessageGroups);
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
        notificationPresLaunch = new NotificationCompat.Builder(T8Context.getAppContext(), Service_Running_Notification_ID).setContentTitle("T8 Service group").setSmallIcon(R.drawable.question_answer).setStyle(bigTextStyle).setColor(ContextCompat.getColor(T8Context.getAppContext(), R.color.color_Blue_Light)).setWhen(System.currentTimeMillis());
        // Take advantage of MediaStyle features

        startForeground(FINAL_ID_Service, notificationPresLaunch.build());
    }

    private void createNotificationChannel() {
        manager = NotificationManagerCompat.from(T8Context.getAppContext());
        if (manager.getNotificationChannel(Service_Running_Notification_ID) == null) {
            NotificationChannel serviceChannel = new NotificationChannel(Service_Running_Notification_ID, "T8 Service group", NotificationManager.IMPORTANCE_DEFAULT);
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
        fonctionCallHandlerSecure.runOnUiThread(() -> displayNotification(getResources().getStringArray(R.array.value_notification_service_group)[7]));
        setTheme(fonctionUserPreferences.getThemes());
        WindowManager mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        //Init LayoutInflater
        inflater = (LayoutInflater) getSystemService(LAYOUT_INFLATER_SERVICE);
        try {
            bubbleRemoveChat = new bubbleRemoveChat(inflater, mWindowManager);
            bubbleMainChat = new bubbleMainChat(T8Context.getAppContext(), inflater, mWindowManager, bubbleRemoveChat, serviceGroup.this);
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
                        modelCommonWs.setListUserReported(new ArrayList<>(userReported));
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        fonctionSnackBarService.make(T8Context.getAppContext(),
                                T8Context.getAppContext().getString(R.string.Error_chat_Other),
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
            notificationPresLaunch.addAction(R.drawable.send, T8Context.getAppContext().getResources().getStringArray(R.array.value_notification_service_group)[11], firstPendingIntent);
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
                if (!getGroupConnectedReadOnly(modelGroupSuivi.getIdGroup())) {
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
            bubble.getView_service().removeAllMessage();
            bubble.getView_service().displayGroup(group);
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
        // la bulle d'un événement en attente peut avoir disparu avec le service
        final bubbleMainChat bubble = bubbleMainChat;
        if (destroyed || bubble == null) return;

        final String current = fonctionUserPreferences.getIdUserCurrent();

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
            if (idUser != null && idGroup != null && extraGroupUser != null && !idUser.equals(current)) {
                final modelGroup connected = getMapGroupConnected().get(idGroup);
                if (connected != null) {
                    displayNotificationToCenterPanel(bubble,
                            nameOf(idUser) + " vient de ce deconnecter sur le group : " + connected.getName(),
                            idUser, null, null, null);
                }
            }

        } else if (wsEnum == enumWs.notificationReportWs) {
            final fragment_include_view_recyclerView_service view = bubble.getView_service();
            if (report != null && view != null) view.displayMessageReport(report);
        }
    }

    private void onUserUpdated(@NonNull bubbleMainChat bubble, @NonNull String current,
                               @NonNull modelUserUpdate update) {
        final String who = update.getIdUser();
        switch (update.getRefUpdate()) {
            case name -> displayNotificationToCenterPanel(bubble,
                    nameOf(who) + " a changé de nom pour " + update.getValueUpdate(), who, null, null, null);
            case signature -> displayNotificationToCenterPanel(bubble,
                    nameOf(who) + " a changé de signature", who, null, null, null);
            case read13Circle -> {
                if (current.equals(who)) {
                    displayNotificationToCenterPanel(bubble,
                            nameOf(who) + " application de vos preference sur la lecture des contenus du 13 cercle",
                            who, null, null, null);
                }
                fonctionCallHandlerSecure.runOnUiThread(() -> {
                    final fragment_include_view_recyclerView_service view = bubble.getView_service();
                    final var adapter = view != null ? view.getAdapter(null) : null;
                    // on notifie simplement que les preference ont changé
                    if (adapter != null) adapter.notifyDataSetChanged();
                });
            }
        }
    }

    private void onGroupsRegistered(@NonNull bubbleMainChat bubble, @NonNull String current,
                                    @NonNull String idUser, @Nullable ArrayList<modelGroup> registeredGroups) {
        if (!idUser.equals(current)) {
            displayNotificationToCenterPanel(bubble, nameOf(idUser) + " .Vient de se connecter .",
                    idUser, null, null, null);
            return;
        }

        final Resources resources = T8Context.getAppContext().getResources();
        final String nameUser = nameOf(idUser);

        displayNotification(resources.getStringArray(R.array.value_notification_service_group)[6]);
        displayNotificationToCenterPanel(bubble,
                nameUser + " .Bienvenue nous preparons quelques elements avant de vous de connecter ",
                idUser, null, null, null);

        if (registeredGroups != null) {
            final String[] results = resources.getStringArray(R.array.registerResultGroupSuivi);
            for (modelGroup group : registeredGroups) {
                if (group == null || group.getInfoUser() == null) continue;

                final enumRefActionGroupSuivi status = group.getInfoUser().getUserStatus(idUser);
                if (status == null) continue;

                switch (status) {
                    case banned -> displayNotification(results[0] + group.getName());
                    case delete -> displayNotification(results[2] + group.getName());
                    case never -> displayNotification(results[3] + group.getName());
                    case lawnLevel -> displayNotification(results[4] + group.getName());
                    case tooManyUser -> displayNotification(results[5] + group.getName());
                    case request -> displayNotification(results[1] + group.getName());
                    case suivi -> fonctionUserPreferences.updateGroupByType(group);
                    default -> {
                    }
                }
            }
        }
        displayNotificationToCenterPanel(bubble,
                nameUser + " .Connection reussie , vous pouvez maintenant discuter en toutes tranquilité",
                idUser, null, null, null);

        fonctionCallHandlerSecure.runOnUiThread(() -> {
            // le son « connecté » est créé à chaque fois : il ne l'était que si un lecteur existait déjà
            if (serviceStartWebSocket.player != null) serviceStartWebSocket.player.release();
            serviceStartWebSocket.player = new fonctionT8Dialog(Objects.requireNonNull(T8Context.getAppContext()), null)
                    .NotificationSonore(R.raw.connexion_ws);

            if (registeredGroups != null) bubble.getAdapterViewPagerGroupMessage().refresh();
            bubble.setBlocked(false);
            if (!bubble.getMinimalView().isShown()) {
                bubble.getMinimalView().setVisibility(View.VISIBLE);
                bubble.getWidget().setVisibility(View.VISIBLE);
                bubble.setVisibilityNotificationView(false);
            }
        });

        final modelGroup first = bubble.getAdapterViewPagerGroupMessage().getItemFirst();
        final fragment_include_view_recyclerView_service view = bubble.getView_service();
        if (first != null && view != null) view.displayGroup(first);
    }

    private void onMessageChanged(@NonNull bubbleMainChat bubble, @NonNull String current,
                                  @NonNull enumWs wsEnum, @Nullable String idGroup,
                                  @NonNull modelMessageGroup message) {
        final modelGroup connected = idGroup != null ? getMapGroupConnected().get(idGroup) : null;
        if (connected == null || connected.getInfoMessage() == null) return;

        final ArrayList<modelMessageGroup> messages = connected.getInfoMessage().getMessageGroups();
        if (messages == null) return;

        if (wsEnum == enumWs.notificationPointMessageAddWs) {
            synchronized (messages) {
                for (modelMessageGroup item : messages) {
                    if (item != null && message.getIdMessage() != null
                            && message.getIdMessage().equals(item.getIdMessage())) {
                        item.setPoints(item.getPoints() + 1);
                        break;
                    }
                }
            }
            return;
        }

        if (idGroup.isEmpty()) return;

        final String groupName = connected.getName();
        if (!isDisplayedGroup(bubble, idGroup) && !current.equals(message.getIdUser()) && groupName != null) {
            displayNotificationToCenterPanel(bubble,
                    "Une update message d'" + nameOf(message.getIdUser()) + " sur le groupe " + groupName,
                    message.getIdUser(), "voir l'update", v -> displayServiceGroup(idGroup), null);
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
            final fragment_include_view_recyclerView_service view = bubble.getView_service();
            final var adapter = view != null ? view.getAdapter(null) : null;
            if (adapter == null) return;
            // -1 : le message n'est pas dans la liste affichée, il n'y a rien à rafraîchir
            final int position = adapter.getItemIdPosition(message.getIdMessage());
            if (position >= 0) adapter.notifyItemChanged(position);
        });
    }

    private void onPresCall(@NonNull bubbleMainChat bubble, @NonNull String current,
                            @NonNull enumWs wsEnum, @NonNull modelMessageGroup message) {
        final modelUserWs userGroup = getUserService(message.getIdUser());
        if (userGroup != null) {
            final Bitmap image = getImageUser(message.getIdUser());
            if (image != null) {
                fonctionCallHandlerSecure.runOnUiThread(() -> new fonctionRounted(image,
                        R.color.color_Green_Avatar, T8Context.getAppContext(), bubble.getMinimalView()));
            }
            if (wsEnum == enumWs.presCallMessageWs && !current.equals(message.getIdUser())) {
                final String groupName = groupName(message.getIdGroup());
                if (groupName != null) {
                    displayNotificationToCenterPanel(bubble,
                            nameOf(message.getIdUser()) + " se prepare a envoyé un message sur le groupe " + groupName,
                            message.getIdUser(), "acceder au group", v -> displayServiceGroup(message.getIdGroup()), null);
                }
            }
        }
        final fragment_include_view_recyclerView_service view = bubble.getView_service();
        if (view != null) view.includeMessageGroup(message);
    }

    private void onNewMessage(@NonNull bubbleMainChat bubble, @NonNull String current,
                              @Nullable String idGroup, @Nullable modelMessageGroup message) {
        if (message == null) return;

        final Context context = T8Context.getAppContext();
        if (idGroup != null && !idGroup.isEmpty()) {
            final boolean mine = current.equals(message.getIdUser());

            fonctionCallHandlerSecure.runOnUiThread(() -> {
                if (serviceStartWebSocket.player != null) serviceStartWebSocket.player.release();
                serviceStartWebSocket.player = new fonctionT8Dialog(Objects.requireNonNull(context), null)
                        .NotificationSonore(mine ? R.raw.sendmessage : R.raw.reception_ws);
            });

            if (!isDisplayedGroup(bubble, idGroup)) {
                if (!mine) {
                    final String groupName = groupName(message.getIdGroup());
                    if (groupName != null) {
                        displayNotificationToCenterPanel(bubble,
                                "Un nouveau message d'" + nameOf(message.getIdUser()) + " sur le groupe " + groupName,
                                message.getIdUser(), "voir le message", v -> displayServiceGroup(message.getIdGroup()), null);
                    }
                } else {
                    if (nbMessage < 100) {
                        displayNotificationToCenterPanel(bubble, context.getResources().getString(R.string.Count_Message_User_inf_100) + " " + nbMessage + " " + context.getResources().getString(R.string.Count_Message_User_inf_100_fin), message.getIdUser(), null, null, null);
                    } else if (nbMessage < 150) {
                        displayNotificationToCenterPanel(bubble, context.getResources().getString(R.string.Count_Message_User_inf_150) + " " + nbMessage, message.getIdUser(), null, null, null);
                    } else {
                        displayNotificationToCenterPanel(bubble, context.getResources().getString(R.string.Count_Message_User_sup_150) + " " + nbMessage, message.getIdUser(), null, null, null);
                    }
                    nbMessage++;
                }
            }
        }

        final fragment_include_view_recyclerView_service view = bubble.getView_service();
        if (view != null) view.includeMessageGroup(message);

        final modelUserWs user = getUserService(message.getIdUser());
        if (user != null && user.getIdUser() != null) {
            final Bitmap image = getImageUser(user.getIdUser());
            if (image != null) {
                fonctionCallHandlerSecure.runOnUiThread(() -> new fonctionRounted(image,
                        R.color.color_Green_Avatar, T8Context.getAppContext(), bubble.getMinimalView()));
            }
        }
    }

    private void onExit(@NonNull bubbleMainChat bubble, @Nullable String idUser) {
        bubble.setBlocked(true);
        disconnectFromAllGroup();

        final fragment_include_view_recyclerView_service view = bubble.getView_service();
        if (view != null) {
            final String who = idUser != null ? idUser : fonctionUserPreferences.getIdUserCurrent();
            fonctionCallHandlerSecure.runOnUiThread(() -> view.removeUserFromPreCallFromAllGroup(who));
        }
    }

    /**
     * Le nom d'un utilisateur pour une notification, ou « un inconnu » si son profil n'est pas connu.
     */
    @NonNull
    private static String nameOf(@Nullable String idUser) {
        final modelUserWs user = getUserService(idUser);
        return user != null && user.getName() != null ? user.getName() : UNKNOWN_USER;
    }

    /**
     * Le nom d'un groupe suivi, ou {@code null} s'il n'est pas connecté ou n'a pas de nom.
     */
    @Nullable
    private static String groupName(@Nullable String idGroup) {
        final modelGroup group = idGroup != null ? getMapGroupConnected().get(idGroup) : null;
        return group != null ? group.getName() : null;
    }

    /**
     * Ce groupe est-il celui que la bulle affiche en ce moment ?
     */
    private static boolean isDisplayedGroup(@NonNull bubbleMainChat bubble, @Nullable String idGroup) {
        final fragment_include_view_recyclerView_service view = bubble.getView_service();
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
                if (nb == 0) {
                    fonctionUserPreferences.ApplyThemeForView(counter, -1);
                } else {
                    fonctionUserPreferences.ApplyThemeForView(counter, R.color.color_Red_Light);
                }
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
            if (bubble.getView_service() != null) bubble.getView_service().removeAllMessage();
            webSocketHiF.sendMsgDisconnectGroup(idList);
        }
    }

    @Override
    public void onStreamRestored() {
        if (destroyed) return;
        start();
        newGroup();
    }

    @Override
    public void displayBubble() {
        if (bubbleMainChat != null && bubbleMainChat.getMinimalView() != null && !bubbleMainChat.getMinimalView().isShown()) {
            start();
            newGroup();
        }
    }
}

