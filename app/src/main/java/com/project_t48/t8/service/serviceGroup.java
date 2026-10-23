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
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.IBinder;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.adapter.adapterViewPagerGroupMessage;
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
import java.util.Iterator;
import java.util.List;
import java.util.Map.Entry;
import java.util.Objects;

/**
 * The type Service group.
 */
public class serviceGroup extends Service implements fonctionSecureDataForSQL.CancelForProtected, adapterViewPagerGroupMessage.clickListenerServiceMessageGroup, interfaceNotificationWsGroup {

    public static final String ACTION_Display = "ACTION_Display";
    private static final String Service_Running_Notification_ID = "t8_003";
    private final int FINAL_ID_Service = 33;
    @Nullable
    private bubbleMainChat bubbleMainChat;
    private boolean first = true;
    private int SizeImport;
    private boolean firstLaunch = true;
    private boolean displayOnly = false;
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
        modelCommonWs.nbMessageGroupUsers.remove(values);
        modelCommonWs.nbMessageGroupUsers.put(values, nbMessageGroupUser);
    }

    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, T8Context.getAppContext())) {
            T8Context.getAppContext().stopService(new Intent(T8Context.getAppContext(), serviceGroup.class));
        }
        return START_NOT_STICKY;
    }

    public void displayServiceGroup(String idGroup) {

        if (fonctionUserPreferences.getCommonKey(idGroup) != null) {
            // si inflater est null cela signifie que le service n'est pas fonctionnel  alors on redemare le service
            if (inflater == null) {
                Intent display = new Intent(T8Context.getAppContext(), serviceGroup.class);
                T8Context.getAppContext().stopService(display);
                T8Context.getAppContext().startService(display);
            } else {
                if (!bubbleMainChat.getView_service().getCurrentGroup().getIdGroup().equals(idGroup)) {
                    bubbleMainChat.getView_service().displayGroup(getMapGroupConnected().get(idGroup));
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
            bubbleMainChat.getAdapterViewPagerGroupMessage().refresh();
            if (first) {
                first = false;
            }
        }
        getFirstSelectMessage(SizeImport, groupSuivi.getIdGroup(), fonctionUserPreferences.getIdUserCurrent());
    }

    private void getFirstSelectMessage(int nbEntry, String id_group, String userId) {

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
                    } catch (Exception | Error e) {
                        e.printStackTrace();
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
            new Thread(() -> {
                if (modelMessageGroups != null && !modelMessageGroups.isEmpty()) {
                    // on verifie que l'id n'est pas contenue dans finalList

                    for (Iterator<modelMessageGroup> it = modelMessageGroups.iterator(); it.hasNext(); ) {
                        modelMessageGroup aDrugStrength = it.next();
                        for (int i = 0; i < finalList.size(); i++) {
                            if (finalList.get(i).getIdMessage().equals(aDrugStrength.getIdMessage())) {
                                it.remove();
                                break;
                            }
                        }
                    }
                    if (!modelMessageGroups.isEmpty()) finalList.addAll(modelMessageGroups);
                    if (getMapGroupConnected().containsKey(id_group) && getMapGroupConnected().get(id_group) != null) {
                        addMessageToGroup(id_group, false, finalList);
                    }
                }
            }).start();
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
        registerForegroundService();
        fonctionCallHandlerSecure.runOnUiThread(() -> displayNotification(getResources().getStringArray(R.array.value_notification_service_group)[7]));
        setTheme(fonctionUserPreferences.getThemes());
        SizeImport = fonctionUserPreferences.getSizeImport();
        WindowManager mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        //Init LayoutInflater
        inflater = (LayoutInflater) getSystemService(LAYOUT_INFLATER_SERVICE);
        webSocketHiF.attachListenerWsGroup(this);
        bubbleRemoveChat = new bubbleRemoveChat(inflater, mWindowManager);
        bubbleMainChat = new bubbleMainChat(T8Context.getAppContext(), inflater, mWindowManager, bubbleRemoveChat, serviceGroup.this);

        start();
        newGroup();

    }

    /**
     * On destroy.
     */
    @Override
    public void onDestroy() {
        super.onDestroy();
        webSocketHiF.detachListenerWsGroup();
        if (bubbleMainChat != null) {
            bubbleMainChat.remove();
            bubbleMainChat = null;
        }
        if (bubbleRemoveChat != null) {
            bubbleRemoveChat.remove();
            bubbleRemoveChat = null;
        }
        displayOnly = false;
        manager.cancel(FINAL_ID_Service);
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
                        if (!displayOnly) displayOnly = true;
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
    private void displayNotification(String message) {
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
        if (!bubbleMainChat.getView_service().getCurrentGroup().getIdGroup().equals(group.getIdGroup())) {
            bubbleMainChat.getView_service().removeAllMessage();
            bubbleMainChat.getView_service().displayGroup(group);
        }

    }

    @Override
    public synchronized void notificationWsGroup(@NotNull enumWs wsEnum,
                                                 @Nullable String idUser,
                                                 @Nullable String idGroup,
                                                 @Nullable modelExtraGroupMessage extraGroupMessage,
                                                 @Nullable modelExtraGroupUser extraGroupUser,
                                                 @Nullable modelMessageGroup message,
                                                 @Nullable modelUserUpdate userUpdate,
                                                 @Nullable modelReportedWsResponse report,
                                                 @Nullable ArrayList<modelGroup> registeredGroups) {
        new Thread(() -> {
            if (wsEnum == enumWs.notificationUpdateUser && userUpdate != null && userUpdate.getRefUpdate() != null) {
                switch (userUpdate.getRefUpdate()) {
                    case name -> displayNotificationToCenterPanel(
                            getUserService(userUpdate.getIdUser()).getName() + " a changé de nom pour " + userUpdate.getValueUpdate(),
                            userUpdate.getIdUser(), null, null, null);
                    case signature ->
                            displayNotificationToCenterPanel(getUserService(userUpdate.getIdUser()).getName() + " a changé de signature", userUpdate.getIdUser(), null, null, null);
                    case read13Circle -> {
                        if (userUpdate.getIdUser().equals(fonctionUserPreferences.getIdUserCurrent()))
                            displayNotificationToCenterPanel(getUserService(userUpdate.getIdUser()).getName() + " application de vos preference sur la lecture des contenus du 13 cercle", userUpdate.getIdUser(), null, null, null);
                        fonctionCallHandlerSecure.runOnUiThread(() -> {
                            if (bubbleMainChat != null && bubbleMainChat.getView_service() != null && bubbleMainChat.getView_service().getAdapter(null) != null) {
                                // on notifie simplement que les les preference ont changé
                                bubbleMainChat.getView_service().getAdapter(null).notifyDataSetChanged();
                            }
                        });
                    }
                }
            } else if (enumWs.registeredGroupsAndKeysWs == wsEnum && idUser != null) {
                if (idUser.equals(fonctionUserPreferences.getIdUserCurrent())) {
                    ArrayList<modelGroup> groups = new ArrayList<modelGroup>();
                    String nameUser = getUserService(idUser).getName();

                    displayNotification(T8Context.getAppContext().getResources().getStringArray(R.array.value_notification_service_group)[6]);
                    displayNotificationToCenterPanel(nameUser + " .Bienvenue nous preparons quelques elements avant de vous de connecter ", idUser, null, null, null);
                    if (registeredGroups != null) {
                        for (modelGroup group : registeredGroups) {
                            if (group.getInfoUser() != null) {
                                switch (group.getInfoUser().getUserStatus(idUser)) {
                                    case banned ->
                                            displayNotification(T8Context.getAppContext().getResources().getStringArray(R.array.registerResultGroupSuivi)[0] + group.getName());
                                    case delete ->
                                            displayNotification(T8Context.getAppContext().getResources().getStringArray(R.array.registerResultGroupSuivi)[2] + group.getName());
                                    case never ->
                                            displayNotification(T8Context.getAppContext().getResources().getStringArray(R.array.registerResultGroupSuivi)[3] + group.getName());
                                    case lawnLevel ->
                                            displayNotification(T8Context.getAppContext().getResources().getStringArray(R.array.registerResultGroupSuivi)[4] + group.getName());
                                    case tooManyUser ->
                                            displayNotification(T8Context.getAppContext().getResources().getStringArray(R.array.registerResultGroupSuivi)[5] + group.getName());
                                    case request ->
                                            displayNotification(T8Context.getAppContext().getResources().getStringArray(R.array.registerResultGroupSuivi)[1] + group.getName());
                                    case suivi -> {
                                        groups.add(group);
                                        fonctionUserPreferences.updateGroupByType(group);
                                    }
                                }
                            }
                        }
                    }
                    displayNotificationToCenterPanel(nameUser + " .Connection reussie , vous pouvez maintenant discuter en toutes tranquilité", idUser, null, null, null);
                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        if (serviceStartWebSocket.player != null) {
                            serviceStartWebSocket.player.release();

                        serviceStartWebSocket.player = new fonctionT8Dialog(Objects.requireNonNull(T8Context.getAppContext()), null).NotificationSonore(R.raw.connexion_ws);
                        }
                        if (registeredGroups != null) {
                            bubbleMainChat.getAdapterViewPagerGroupMessage().refresh();
                        }
                        bubbleMainChat.clearAndBlock = false;
                        if (!bubbleMainChat.getMinimalView().isShown()) {
                            bubbleMainChat.getMinimalView().setVisibility(View.VISIBLE);
                            bubbleMainChat.getWidget().setVisibility(View.VISIBLE);
                            bubbleMainChat.setVisibilityNotificationView(false);
                        }
                    });
                    if (bubbleMainChat.getAdapterViewPagerGroupMessage().getItemFirst() != null) {
                        bubbleMainChat.getView_service().displayGroup(bubbleMainChat.getAdapterViewPagerGroupMessage().getItemFirst());
                    }
                } else {
                    displayNotificationToCenterPanel(getUserService(idUser).getName() + " .Vient de se connecter .", idUser, null, null, null);
                }
            } else if (enumWs.notificationPointMessageAddWs == wsEnum && (message != null && message.getIdUser() != null) || enumWs.notificationUpdateMessageWs == wsEnum && (message != null && message.getIdUser() != null)) {
                if ((getMapGroupConnected().containsKey(idGroup) && (getMapGroupConnected().get(idGroup) != null)) && Objects.requireNonNull(getMapGroupConnected().get(idGroup)).getInfoMessage().getMessageGroups() != null) {
                    switch (wsEnum) {
                        case notificationPointMessageAddWs -> {
                            for (int i = 0; i < Objects.requireNonNull(getMapGroupConnected().get(idGroup)).getInfoMessage().getMessageGroups().size(); i++) {
                                if (Objects.requireNonNull(getMapGroupConnected().get(idGroup)).getInfoMessage().getMessageGroups().get(i).getIdMessage().equals(message.getIdMessage())) {
                                    Objects.requireNonNull(getMapGroupConnected().get(idGroup)).getInfoMessage().getMessageGroups().get(i).setPoints(Objects.requireNonNull(getMapGroupConnected().get(idGroup)).getInfoMessage().getMessageGroups().get(i).getPoints() + 1);
                                    break;
                                }
                            }
                        }
                        case notificationUpdateMessageWs -> {
                            if (idGroup != null && !idGroup.isEmpty()) {
                                String nameUser;
                                if (getUserService(message.getIdUser()) != null) {
                                    nameUser = getUserService(message.getIdUser()).getName();
                                } else {
                                    nameUser = "un inconnu";
                                }

                                if (!bubbleMainChat.getView_service().getCurrentGroup().getIdGroup().equals(idGroup)
                                        && !message.getIdUser().equals(fonctionUserPreferences.getIdUserCurrent())) {
                                    if (Objects.requireNonNull(getMapGroupConnected().get(message.getIdGroup())).getName() != null && Objects.requireNonNull(getMapGroupConnected().get(message.getIdGroup())).getName() != null) {
                                        displayNotificationToCenterPanel("Une update message d'" + nameUser + " sur le groupe " + Objects.requireNonNull(getMapGroupConnected().get(message.getIdGroup())).getName(), message.getIdUser(), "voir l'update", v -> displayServiceGroup(message.getIdGroup()), null);
                                    }

                                }
                                // on update le message pour inclure la derniere update
                                if (getMapMessageGroups(idGroup) != null) {
                                    for (modelMessageGroup messageGroup : getMapMessageGroups(idGroup)) {
                                        if (messageGroup.getIdMessage().equals(message.getIdMessage())) {
                                            messageGroup.setUpdates(message.getUpdates());
                                            break;
                                        }
                                    }
                                }
                                fonctionCallHandlerSecure.runOnUiThread(() -> bubbleMainChat.getView_service().getAdapter(null).notifyItemChanged(bubbleMainChat.getView_service().getAdapter(null).getItemIdPosition(message.getIdMessage())));
                            }
                        }
                    }
                }

            } else if (enumWs.presCallMessageWs == wsEnum && (message != null && message.getIdUser() != null)
                    || enumWs.removePresCallMessageWs == wsEnum && (message != null && message.getIdUser() != null)) {
                modelUserWs userGroup = getUserService(message.getIdUser());
                if (userGroup != null) {
                    if (getImageUser(userGroup.getIdUser()) != null) {
                        fonctionCallHandlerSecure.runOnUiThread(() -> new fonctionRounted(getImageUser(userGroup.getIdUser()), R.color.color_Light_Green, T8Context.getAppContext(), bubbleMainChat.getMinimalView()));
                    }
                    if (enumWs.presCallMessageWs == wsEnum) {
                        if (!message.getIdUser().equals(fonctionUserPreferences.getIdUserCurrent())) {
                            String nameUser;
                            if (getUserService(message.getIdUser()) != null && getUserService(message.getIdUser()).getName() != null) {
                                nameUser = getUserService(message.getIdUser()).getName();
                            } else {
                                nameUser = "un inconnu";
                            }
                            if (getMapGroupConnected().get(message.getIdGroup()) != null && Objects.requireNonNull(getMapGroupConnected().get(message.getIdGroup())).getName() != null) {
                                displayNotificationToCenterPanel(nameUser + " se prepare a envoyé un message sur le groupe " + getMapGroupConnected().get(message.getIdGroup()).getName(), message.getIdUser(), "acceder au group", v -> displayServiceGroup(message.getIdGroup()), null);

                            }
                        }
                    }
                }
                bubbleMainChat.getView_service().includeMessageGroup(message);
            } else if (enumWs.notificationMessageWs == wsEnum) {
                if (idGroup != null && !idGroup.isEmpty() && message != null) {
                    String nameUser;
                    if (getUserService(message.getIdUser()) != null && getUserService(message.getIdUser()) != null) {
                        nameUser = getUserService(message.getIdUser()).getName();
                    } else {
                        nameUser = "un inconnu";
                    }

                    if (serviceStartWebSocket.player != null) {
                        serviceStartWebSocket.player.release();
                    }
                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        if (message.getIdUser().equals(fonctionUserPreferences.getIdUserCurrent())) {
                            serviceStartWebSocket.player = new fonctionT8Dialog(Objects.requireNonNull(T8Context.getAppContext()), null).NotificationSonore(R.raw.sendmessage);
                        } else {
                            serviceStartWebSocket.player = new fonctionT8Dialog(Objects.requireNonNull(T8Context.getAppContext()), null).NotificationSonore(R.raw.reception_ws);

                        }
                    });
                    if (!bubbleMainChat.getView_service().getCurrentGroup().getIdGroup().equals(idGroup)
                            && !message.getIdUser().equals(fonctionUserPreferences.getIdUserCurrent())) {
                        if (Objects.requireNonNull(getMapGroupConnected().get(message.getIdGroup())).getName() != null && Objects.requireNonNull(getMapGroupConnected().get(message.getIdGroup())).getName() != null) {
                            displayNotificationToCenterPanel("Un nouveau message d'" + nameUser + " sur le groupe " + Objects.requireNonNull(getMapGroupConnected().get(message.getIdGroup())).getName(), message.getIdUser(), "voir le message", v -> displayServiceGroup(message.getIdGroup()), null);

                        }

                    } else if (!bubbleMainChat.getView_service().getCurrentGroup().getIdGroup().equals(idGroup)
                            && message.getIdUser().equals(fonctionUserPreferences.getIdUserCurrent())) {
                        if (nbMessage < 100) {
                            displayNotificationToCenterPanel(T8Context.getAppContext().getResources().getString(R.string.Count_Message_User_inf_100) + " " + nbMessage + " " + T8Context.getAppContext().getResources().getString(R.string.Count_Message_User_inf_100_fin), message.getIdUser(), null, null, null);
                        } else if (nbMessage < 150) {
                            displayNotificationToCenterPanel(T8Context.getAppContext().getResources().getString(R.string.Count_Message_User_inf_150) + " " + nbMessage, message.getIdUser(), null, null, null);
                        } else {
                            displayNotificationToCenterPanel(T8Context.getAppContext().getResources().getString(R.string.Count_Message_User_sup_150) + " " + nbMessage, message.getIdUser(), null, null, null);
                        }
                        nbMessage++;
                    }
                }

                assert message != null;
                bubbleMainChat.getView_service().includeMessageGroup(message);

                modelUserWs user = getUserService(message.getIdUser());
                assert user != null;
                if (getImageUser(user.getIdUser()) != null) {
                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        new fonctionRounted(getImageUser(user.getIdUser()), R.color.color_Light_Green, T8Context.getAppContext(), bubbleMainChat.getMinimalView());
                    });
                }

            } else if (enumWs.failureExitWs == wsEnum || enumWs.normalExitWs == wsEnum) {
                if (bubbleMainChat != null) {
                    bubbleMainChat.clearAndBlock = true;
                    bubbleMainChat.reduceLayout();
                }
                if (interfaceMessageGroup != null) interfaceMessageGroup.disconnectFromAllGroup();
                if (bubbleMainChat != null && bubbleMainChat.getView_service() != null) {
                    if (idUser == null)
                        fonctionCallHandlerSecure.runOnUiThread(() -> bubbleMainChat.getView_service().removeUserFromPreCallFromAllGroup(fonctionUserPreferences.getIdUserCurrent()));
                    else
                        fonctionCallHandlerSecure.runOnUiThread(() -> bubbleMainChat.getView_service().removeUserFromPreCallFromAllGroup(idUser));
                }
            } else if (enumWs.notificationDisconnectToGroups == wsEnum) {
                if (T8Context.getAppContext() != null && idUser != null && idGroup != null && extraGroupUser != null) {
                    if (!idUser.equals(fonctionUserPreferences.getIdUserCurrent())) {
                        if (getMapGroupConnected().containsKey(idGroup) && getGroupConnectedReadOnly(idGroup)) {
                            displayNotificationToCenterPanel(getUserService(idUser).getName() + "vient de ce deconnecter sur le group : " + getMapGroupConnected().get(idGroup).getName(), idUser, idGroup, null, null);
                        }
                    }
                }
            } else if (enumWs.notificationReportWs == wsEnum) {
                if (T8Context.getAppContext() != null && report != null) {
                    bubbleMainChat.getView_service().displayMessageReport(report);
                }
            }
        }).start();
    }

    private synchronized void displayNotificationToCenterPanel(@NotNull String text, @Nullable String idUser, @Nullable String buttonTxt, @Nullable View.OnClickListener listener, @Nullable Bitmap bitmap) {

        modelNotificationWs notificationWs = new modelNotificationWs();
        notificationWs.setIdUser(idUser);
        notificationWs.setTextButton(buttonTxt);
        notificationWs.setListenerButton(listener);
        notificationWs.setNotificationText(text);
        notificationWs.setImageNotification(bitmap);
        if (bubbleMainChat.getNotificationWs() != null) {
            if (bubbleMainChat.getNbNotification() != null) {
                int nb = Integer.parseInt(bubbleMainChat.getNbNotification().getText().toString());
                String nbText = String.valueOf(nb + 1);
                fonctionCallHandlerSecure.runOnUiThread(() -> {
                    if (nb == 0) {
                        fonctionUserPreferences.ApplyThemeForView(bubbleMainChat.getNbNotification(), -1);
                    } else {
                        fonctionUserPreferences.ApplyThemeForView(bubbleMainChat.getNbNotification(), R.color.color_Red_Light);
                    }
                    bubbleMainChat.getNbNotification().setText(nbText);
                });
            }
            bubbleMainChat.getNotificationWs().add(notificationWs);
        }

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
    public void displayBubble() {
        if (bubbleMainChat != null && bubbleMainChat.getMinimalView() != null && !bubbleMainChat.getMinimalView().isShown()) {
            start();
            newGroup();
        }
    }
}

