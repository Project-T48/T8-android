package com.project_t48.t8.webSocket;

import static com.project_t48.t8.model.modelCommonWs.addGroupConnected;
import static com.project_t48.t8.model.modelCommonWs.addUserService;
import static com.project_t48.t8.model.modelCommonWs.getImageUser;
import static com.project_t48.t8.model.modelCommonWs.getMapGroupConnected;
import static com.project_t48.t8.model.modelCommonWs.isGroupReady;
import static com.project_t48.t8.model.modelCommonWs.isReady;
import static com.project_t48.t8.model.modelCommonWs.removeGroup;
import static com.project_t48.t8.model.modelCommonWs.setConnected;
import static com.project_t48.t8.model.modelCommonWs.setGroupConnected;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.adapter.adapterGroupT8;
import com.project_t48.t8.appelReseau.callDownloadImageUserWs;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceActionFragmentGroup;
import com.project_t48.t8.interfaces.interfaceNotificationWs;
import com.project_t48.t8.interfaces.interfaceNotificationWsGroup;
import com.project_t48.t8.interfaces.interfaceUpdateActivity;
import com.project_t48.t8.model.modelCommonWs;
import com.project_t48.t8.model.modelReportedWsRequest;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.service.serviceStartWebSocket;
import com.project_t48.t8.service.serviceWait;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.enums.enumRefReport;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelExtraGroupUser;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelInfoWs;
import com.projectt48.T6.model.modelKeyPrivateUser;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelMessageWs;
import com.projectt48.T6.model.modelNbMessageGroupUser;
import com.projectt48.T6.model.modelRegisteredGroupsWs;
import com.projectt48.T6.model.modelRemovedUserForGroupWs;
import com.projectt48.T6.model.modelReportedWsResponse;
import com.projectt48.T6.model.modelRequestGroupUserWs;
import com.projectt48.T6.model.modelUserRegistered;
import com.projectt48.T6.model.modelUserUpdate;
import com.projectt48.T6.model.modelUserWs;
import com.projectt48.T7.interfaces.streamListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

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

    /**
     * Les quatre listes de groupes à parcourir quand un signalement peut toucher n'importe laquelle.
     */
    private static final enumRefKeyCommon[] GroupExtensions = {
            enumRefKeyCommon.All, enumRefKeyCommon.Public,
            enumRefKeyCommon.Protected, enumRefKeyCommon.Private};

    @SuppressLint("StaticFieldLeak")
    private static final Context context = T8Context.getAppContext();

    @Nullable
    public static interfaceNotificationWsGroup interfaceMessageGroup;

    @Nullable
    public static interfaceUpdateActivity updateActivity;

    @Nullable
    private static interfaceActionFragmentGroup interfaceFragmentGroup;

    @Nullable
    private static interfaceNotificationWs interfaceMessageService;

    @Nullable
    private static ScheduledExecutorService service;

    public static void attachListenerFragmentGroup(final interfaceActionFragmentGroup interfaceMessageGroup) {
        interfaceFragmentGroup = interfaceMessageGroup;
    }

    public static void detachListenerFragmentGroup() {
        interfaceFragmentGroup = null;
    }

    public static void attachListenerWsGroup(final interfaceNotificationWsGroup interfaceMessageGroup) {
        webSocketHiF.interfaceMessageGroup = interfaceMessageGroup;
    }

    public static void detachListenerWsGroup() {
        interfaceMessageGroup = null;
    }

    public static void attachListenerForActivity(final interfaceUpdateActivity updateActivity) {
        webSocketHiF.updateActivity = updateActivity;
    }

    public static void detachListenerForActivity() {
        updateActivity = null;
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
        if (isReady()) return;

        scheduleAutoClosing();
        final String version = fonctionUserPreferences.versionCodeT8()
                + "-" + fonctionUserPreferences.getActualVersionModule().getVersionT8();

        t8Call.run(() -> t8Client.get(context).stream()
                .connect(id_user, idMachine, version, new listener()));
    }

    /**
     * Ferme le flux et remet à zéro ce qui n'a de sens qu'ouvert.
     */
    public static void disconnect() {
        if (fonctionProtectedUser.isMyServiceRunning(serviceGroup.class, context)) {
            if (interfaceMessageGroup != null) interfaceMessageGroup.disconnectFromAllGroup();
            context.stopService(new Intent(context, serviceGroup.class));
        }

        t8Call.run(() -> t8Client.get(context).stream().close());
        setConnected(false);
        setGroupConnected(new HashMap<>());
        fonctionUserPreferences.setPrivateKey(null);

        if (fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, context)) {
            context.stopService(new Intent(context, serviceStartWebSocket.class));
        }
        removeAutoClosing();
    }

    /**
     * Ferme le flux si le serveur n'a rien envoyé dans les trente secondes.
     *
     * <p>Le premier message attendu est la clé privée de session : sans elle aucun envoi n'est
     * autorisé, un flux qui ne la reçoit pas ne sert à rien.
     */
    private static void scheduleAutoClosing() {
        if (service != null) service.shutdownNow();
        service = Executors.newScheduledThreadPool(1);

        if (!fonctionProtectedUser.isMyServiceRunning(serviceWait.class, context)) {
            context.startService(new Intent(context, serviceWait.class));
        }
        service.schedule(webSocketHiF::disconnect, 30, TimeUnit.SECONDS);
    }

    private static void removeAutoClosing() {
        if (service != null) service.shutdownNow();
        if (fonctionProtectedUser.isMyServiceRunning(serviceWait.class, context)) {
            context.stopService(new Intent(context, serviceWait.class));
        }
    }

    // =====================================================================
    // Envois
    // =====================================================================

    /**
     * Demande l'inscription à des groupes.
     */
    public static void sendMsgRegisteredGroup(@Nullable ArrayList<modelGroup> groups) {
        final String key = actionKey(k -> k.getKeyGroup());
        if (!isReady() || key == null) {
            disconnect();
            return;
        }
        scheduleAutoClosing();
        send(enumWs.registeredGroupsAndKeysWs, groups, key);
    }

    /**
     * Se retire de groupes.
     */
    public static void sendMsgDisconnectGroup(@NonNull ArrayList<String> idGroups) {
        final String key = actionKey(k -> k.getKeyDisconnectGroup());
        if (!isReady() || key == null || idGroups.isEmpty()) {
            disconnect();
            return;
        }
        if (!fonctionProtectedUser.isMyServiceRunning(serviceWait.class, context)) {
            context.startService(new Intent(context, serviceWait.class));
        }
        send(enumWs.notificationDisconnectToGroups, idGroups, key);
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
        final String key = actionKey(k -> k.getKeySignal());
        if (!isReady() || key == null || report == null) {
            disconnect();
            return;
        }
        send(enumWs.notificationReportWs, report, key);
    }

    /**
     * Diffuse une modification de profil aux autres sessions.
     */
    public static void sendMsgUpdateUser(@Nullable modelUserUpdate updateUser) {
        final String key = actionKey(k -> k.getKeyUpdate());
        if (!isReady() || key == null || updateUser == null || updateUser.getKeyForUpdate() == null) {
            disconnect();
            return;
        }
        send(enumWs.notificationUpdateUser, updateUser, null);
    }

    /**
     * Envoie un message dans un groupe.
     *
     * <p>La clé qui autorise l'envoi voyage ici dans le modèle, et non à côté : c'est une clé de
     * groupe, pas une clé de compte.
     */
    public static void sendMsgMessage(@Nullable modelMessageGroup message) {
        if (!isReady() || message == null || message.getIdGroup() == null
                || message.getKeyMessage() == null || !isGroupReady(message.getIdGroup())) return;

        send(enumWs.notificationMessageWs, message, null);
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
        final String key = actionKey(k -> k.getKeyRegisteredUser());
        if (!isReady() || key == null || registered == null
                || registered.getKeyUserRegistered() == null) {
            disconnect();
            return;
        }
        send(enumWs.registeredUserWs, registered, null);
    }

    /**
     * L'envoi lui-même, hors du fil d'affichage.
     */
    private static void send(@NonNull enumWs flag, @Nullable Object model, @Nullable String actionKey) {
        t8Call.run(() -> {
            if (!t8Client.get(context).stream().send(flag, model, actionKey)) disconnect();
        });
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
     * passe donc par les interfaces d'écoute, qui rebasculent elles-mêmes où il faut.
     */
    static class listener implements streamListener {

        @Override
        public void onOpen() {
            fonctionUserPreferences.setPrivateKey(null);
            setConnected(true);
            if (updateActivity != null) updateActivity.checkServiceGlobal(null);
        }

        /**
         * La clé privée de session. Son arrivée lève la fermeture automatique : le flux est utile.
         */
        @Override
        public void onPrivateKey(modelKeyPrivateUser privateKey) {
            removeAutoClosing();
            fonctionUserPreferences.setPrivateKey(privateKey);
        }

        @Override
        public void onNewGroup(modelGroup group) {
            if (group == null) return;
            if (interfaceFragmentGroup != null) interfaceFragmentGroup.addGroup(group);

            // le créateur a déjà son groupe en mémoire : seul un autre utilisateur l'ajoute
            if (group.getIdUser().equals(fonctionUserPreferences.getIdUserCurrent())) return;

            final enumRefKeyCommon type = enumRefKeyCommon.valueOf(group.getTypeGroup().toString());
            final ArrayList<modelGroup> all = fonctionUserPreferences.getGroupByType(enumRefKeyCommon.All);
            final ArrayList<modelGroup> byType = fonctionUserPreferences.getGroupByType(type);
            all.add(group);
            byType.add(group);
            fonctionUserPreferences.setGroupByType(all, enumRefKeyCommon.All);
            fonctionUserPreferences.setGroupByType(byType, type);
        }

        @Override
        public void onRegisteredGroups(modelRegisteredGroupsWs registered) {
            removeAutoClosing();
            if (registered == null) return;

            for (modelGroup group : registered.getRegisteredGroups()) {
                if (group.getInfoUser().getUserStatus(fonctionUserPreferences.getIdUserCurrent())
                        .equals(enumRefActionGroupSuivi.suivi)
                        && !getMapGroupConnected().containsKey(group.getIdGroup())) {
                    addGroupConnected(group);
                }
                if (interfaceFragmentGroup != null) interfaceFragmentGroup.updateGroup(group);
            }

            if (registered.getModelKeyUserGroup() != null) {
                fonctionUserPreferences.setCommonKey(registered.getModelKeyUserGroup());
            }
            if (registered.getNbMessageGroupUsers() != null) {
                for (modelNbMessageGroupUser user : registered.getNbMessageGroupUsers()) {
                    serviceGroup.addUpdateNbMessageUserGroup(user);
                }
            }
            if (interfaceMessageGroup != null) {
                interfaceMessageGroup.notificationWsGroup(enumWs.registeredGroupsAndKeysWs,
                        fonctionUserPreferences.getIdUserCurrent(), null, null, null, null, null,
                        null, registered.getRegisteredGroups());
            }
        }

        /**
         * Un utilisateur a quitté des groupes — de son fait, ou parce que sa connexion est tombée.
         */
        @Override
        public void onUserRemoved(modelRemovedUserForGroupWs removed) {
            removeAutoClosing();
            if (removed == null || removed.getGroupsRemoved() == null) return;

            for (Map.Entry<String, modelExtraGroupUser> entry : removed.getGroupsRemoved().entrySet()) {
                if (removed.getIdUser().equals(fonctionUserPreferences.getIdUserCurrent())) {
                    removeGroup(entry.getKey());
                }
                if (interfaceMessageGroup != null) {
                    interfaceMessageGroup.notificationWsGroup(enumWs.notificationDisconnectToGroups,
                            removed.getIdUser(), entry.getKey(), null, entry.getValue(), null, null,
                            null, null);
                }
            }
        }

        /**
         * Les profils publics demandés. Les photos qui ont changé sont retéléchargées.
         */
        @Override
        public void onRegisteredUsers(List<modelUserWs> users) {
            if (users == null || users.isEmpty()) return;

            final ArrayList<modelUserWs> received = new ArrayList<>(users);
            addUserService(received);

            final ArrayList<modelUserWs> toDownload = new ArrayList<>();
            for (modelUserWs user : received) {
                if (user.getPhotoUser() == null || user.getPhotoUser().isEmpty()) continue;

                final modelUserWs known = modelCommonWs.getUserService(user.getIdUser());
                if (known == null || !user.getPhotoUser().equals(known.getPhotoUser())
                        || getImageUser(user.getIdUser()) == null) {
                    toDownload.add(user);
                }
            }
            if (toDownload.isEmpty()) return;

            new callDownloadImageUserWs(context,
                    fonctionModificationInterface.convertDpToPx(context, 100),
                    fonctionModificationInterface.convertDpToPx(context, 100), false, null,
                    (adapterGroupT8) null)
                    .executeOrder(Executors.newSingleThreadExecutor(), toDownload);
        }

        /**
         * Un message, sa modification, un point, ou un appel.
         *
         * <p>Le drapeau est reposé dans le message : c'est lui qui dit à l'écran comment l'afficher,
         * et il ne se retrouve nulle part ailleurs dans la charge.
         */
        @Override
        public void onMessage(enumWs flag, modelMessageWs messageWs) {
            if (interfaceMessageGroup == null || messageWs == null
                    || messageWs.getMessage() == null) return;

            messageWs.getMessage().setTagMessage(flag);

            // un appel en cours ne porte pas de groupe : il ne concerne que la conversation ouverte
            final boolean presCall = flag == enumWs.presCallMessageWs
                    || flag == enumWs.removePresCallMessageWs;

            interfaceMessageGroup.notificationWsGroup(flag, null,
                    presCall ? null : messageWs.getMessage().getIdGroup(),
                    presCall ? null : messageWs.getGroup(),
                    null, messageWs.getMessage(), null, null, null);
        }

        @Override
        public void onUserUpdate(modelUserUpdate update) {
            if (update == null) return;

            if (interfaceMessageService != null) {
                interfaceMessageService.notificationWs(enumWs.notificationUpdateUser, null, update);
            }
            if (update.getIdUser().equals(fonctionUserPreferences.getIdUserCurrent())) {
                fonctionUserPreferences.updateUser(fonctionUserPreferences.getIdUserCurrent(), update);
                if (interfaceMessageGroup != null) {
                    interfaceMessageGroup.notificationWsGroup(enumWs.notificationUpdateUser,
                            null, null, null, null, null, update, null, null);
                }
            }
            if (updateActivity != null) updateActivity.updateUserInApp(update);
        }

        /**
         * Un signalement. Celui d'un groupe se répercute dans les listes conservées, pour que le
         * groupe s'affiche comme signalé sans attendre un rechargement.
         */
        @Override
        public void onReport(modelReportedWsResponse report) {
            if (report == null) return;

            if (report.getRefReport() == enumRefReport.group) {
                final ArrayList<enumRefKeyCommon> found = new ArrayList<>();

                for (enumRefKeyCommon extension : GroupExtensions) {
                    final ArrayList<modelGroup> groups = fonctionUserPreferences.getGroupByType(extension);
                    for (modelGroup group : groups) {
                        if (group.getIdGroup().equals(report.getIdExtra())) {
                            found.add(extension);
                            group.setReported(true);
                            fonctionUserPreferences.setGroupByType(groups, extension);
                            break;
                        }
                    }
                }
                if (report.getIdExtra() == null || found.isEmpty()) return;

                if (interfaceFragmentGroup != null) {
                    interfaceFragmentGroup.ReportedGroup(report.getIdExtra(), found);
                }
                if (interfaceMessageGroup != null) {
                    interfaceMessageGroup.notificationWsGroup(enumWs.notificationReportWs,
                            null, null, null, null, null, null, report, null);
                }

            } else if (report.getRefReport() == enumRefReport.media) {
                if (interfaceMessageGroup != null && report.getIdExtra() != null) {
                    interfaceMessageGroup.notificationWsGroup(enumWs.notificationReportWs,
                            null, null, null, null, null, null, report, null);
                }

            } else if (interfaceMessageService != null) {
                interfaceMessageService.notificationWs(enumWs.notificationReportWs, report, null);
            }
        }

        /**
         * Une demande d'action sur un groupe privé.
         *
         * <p>L'ancienne version ouvrait ici un {@code switch} dont toutes les branches étaient
         * vides. Elle ne faisait donc rien, et c'est resté : rien à faire tant que l'écran des
         * demandes n'est pas branché dessus.
         */
        @Override
        public void onPrivateGroupAction(modelRequestGroupUserWs request) {
        }

        /**
         * Un drapeau que T7 ne sait pas typer. Rien n'est perdu en silence.
         */
        @Override
        public void onUnknownEvent(enumWs flag, modelInfoWs header, @Nullable String payload) {
            if (interfaceMessageService != null) {
                interfaceMessageService.notificationWs(flag, null, null);
            }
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
            setConnected(false);
            notifyExit(enumWs.normalExitWs);
        }

        @Override
        public void onError(Throwable cause) {
            setConnected(false);
            notifyExit(enumWs.failureExitWs);
        }

        private void notifyExit(@NonNull enumWs flag) {
            if (interfaceMessageService != null) interfaceMessageService.notificationWs(flag, null, null);
            if (interfaceMessageGroup != null) {
                interfaceMessageGroup.notificationWsGroup(flag, null, null, null, null, null, null, null, null);
            }
            if (updateActivity != null) updateActivity.checkServiceGlobal(flag);
            removeAutoClosing();
        }
    }
}
