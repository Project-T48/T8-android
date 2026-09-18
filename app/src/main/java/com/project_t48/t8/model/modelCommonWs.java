package com.project_t48.t8.model;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelNbMessageGroupUser;
import com.projectt48.T6.model.modelReportedUser;
import com.projectt48.T6.model.modelUserRegistered;
import com.projectt48.T6.model.modelUserWs;

import android.graphics.Bitmap;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.webSocket.webSocketHiF;

import org.jetbrains.annotations.NotNull;

import java.io.Serializable;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;


public class modelCommonWs implements Serializable {
    public static final HashMap<String, modelNbMessageGroupUser> nbMessageGroupUsers = new HashMap<>();
    private final static HashMap<String, modelUserWs> usersForServices = new HashMap<>();
    private final static ArrayList<modelReportedUser> listUserReported = new ArrayList<>();
    private static final ConcurrentHashMap<String, Bitmap> imageUser = new ConcurrentHashMap<>();
    /**
     * Vrai tant que le flux temps réel est ouvert. C'était auparavant la référence au WebSocket
     * d'OkHttp : l'état de connexion n'a pas besoin du transport pour être connu, et le garder ici
     * imposait cette bibliothèque à tout ce qui consultait isReady().
     */
    private static volatile boolean connected = false;
    @NonNull
    private static HashMap<String, modelGroup> groupConnected = new HashMap<String, modelGroup>();

    public static void setConnected(boolean connected) {
        modelCommonWs.connected = connected;
    }

    @Nullable
    public synchronized static modelUserWs getUserService(String idUser) {

        ArrayList<String> idUsers = new ArrayList<>();
        if (!usersForServices.containsKey(idUser)) {
            idUsers.add(idUser);
            setUserService(idUsers);
        }
        return modelCommonWs.usersForServices.get(idUser);
    }

    public synchronized static void setUserService(@NonNull ArrayList<String> idUsers) {
        boolean finished = false;
        if (isReady() && fonctionUserPreferences.getPrivateKeyUser().getKeyRegisteredUser() != null) {
            modelUserRegistered userRegistered = new modelUserRegistered();
            userRegistered.setIdUserRegistered(fonctionUserPreferences.getIdUserCurrent());
            userRegistered.setKeyUserRegistered(fonctionUserPreferences.getPrivateKeyUser().getKeyRegisteredUser());
            userRegistered.setIdUsersRequest(idUsers);
            webSocketHiF.sendMsgRequestRegisteredUser(userRegistered);

        }
        while (!finished) {
            for (String id : idUsers) {
                if (usersForServices.containsKey(id)) {
                    finished = true;
                } else {
                    finished = false;
                    break;
                }

            }

        }
    }

    /**
     * Sets user service.
     *
     * @param idUser      the id user
     * @param modelUserWs the model user ws
     */
    public static void addUserService(String idUser, modelUserWs modelUserWs) {
        usersForServices.remove(idUser);
        usersForServices.put(idUser, modelUserWs);
    }

    public static void addUserService(@NonNull ArrayList<modelUserWs> map) {

        for (modelUserWs userWs : map) {
            usersForServices.remove(userWs.getIdUser());
            usersForServices.put(userWs.getIdUser(), userWs);
        }
    }

    /**
     * Sets id user reported 24 h.
     */
    public static void setListUserReported(@Nullable ArrayList<modelReportedUser> modelReportedUsers) {
        if (modelReportedUsers != null) listUserReported.addAll(modelReportedUsers);

    }

    @Nullable
    public static modelReportedUser getReportModelIdUser(String idUser) {
        modelReportedUser reportedUser = null;
        for (modelReportedUser modelReportedUser : listUserReported) {
            if (modelReportedUser.getIdUserReported().equals(idUser)) {
                reportedUser = modelReportedUser;
                break;
            }
        }

        return reportedUser;
    }

    /**
     * Is user reported 24 h boolean.
     *
     * @param idUser the id user
     * @return the boolean
     */
    public static boolean isUserReported24h(String idUser) {
        boolean isReported = false;

        for (modelReportedUser modelReportedUser : listUserReported) {
            if (modelReportedUser.getIdUserReported().equals(idUser)) {

                long futureReport = modelReportedUser.getLastDateReport() + 86400000;
                long actualReport = new Timestamp(System.currentTimeMillis()).getTime();
                if (futureReport > actualReport) isReported = true;
                break;
            }
        }
        return isReported;
    }

    /**
     * Sets id user reported 24 h.
     */
    public static void addUserReported(@NonNull modelReportedUser report) {
        for (modelReportedUser modelReportedUser : listUserReported) {
            if (modelReportedUser.getIdUserReported().equals(report.getIdUserReported())) {
                listUserReported.remove(modelReportedUser);
                break;
            }
        }
        listUserReported.add(report);

    }

    @NonNull
    public static ArrayList<modelGroup> getGroupConnectedReadOnly() {
        return new ArrayList<>(groupConnected.values());
    }

    public static void setGroupConnected(@Nullable HashMap<String, modelGroup> groupConnected) {
        if (groupConnected == null) groupConnected = new HashMap<>();
        modelCommonWs.groupConnected = groupConnected;
    }

    public static HashMap<String, modelGroup> getMapGroupConnected() {
        return groupConnected;
    }

    public static void setImageUser(@NotNull String idUser, @Nullable Bitmap btm) {
        if (btm != null) {
            imageUser.remove(idUser);
            imageUser.put(idUser, btm);
        }
    }

    @Nullable
    public static Bitmap getImageUser(@NotNull String idUser) {
        return imageUser.get(idUser);
    }

    @Nullable
    public static ArrayList<modelMessageGroup> getMapMessageGroups(String idGroup) {
        if (getMapGroupConnected() == null) groupConnected = new HashMap<>();
        if (getMapGroupConnected().get(idGroup) != null
                && Objects.requireNonNull(getMapGroupConnected().get(idGroup)).getInfoMessage().getMessageGroups() != null) {

            return Objects.requireNonNull(getMapGroupConnected().get(idGroup)).getInfoMessage().getMessageGroups();
        } else {
            return null;
        }
    }

    public static void addMessageToGroup(String idGroup, boolean first, modelMessageGroup messageGroup) {
        if (getMapGroupConnected() != null && getMapGroupConnected().get(idGroup) != null
                && getMapGroupConnected().get(idGroup).getInfoMessage().getMessageGroups() != null) {
            if (first)
                getMapGroupConnected().get(idGroup).getInfoMessage().getMessageGroups().add(0, messageGroup);
            if (!first)
                getMapGroupConnected().get(idGroup).getInfoMessage().getMessageGroups().add(messageGroup);

        }
    }

    public static void addMessageToGroup(String idGroup, boolean first, @NonNull ArrayList<modelMessageGroup> messagesGroup) {
        if (getMapGroupConnected() != null && getMapGroupConnected().get(idGroup) != null
                && getMapGroupConnected().get(idGroup).getInfoMessage().getMessageGroups() != null) {
            if (first)
                getMapGroupConnected().get(idGroup).getInfoMessage().getMessageGroups().addAll(0, messagesGroup);
            if (!first)
                getMapGroupConnected().get(idGroup).getInfoMessage().getMessageGroups().addAll(messagesGroup);

        }
    }

    public static void addGroupConnected(@NonNull modelGroup groupConnect) {
        groupConnected.put(groupConnect.getIdGroup(), groupConnect);

    }

    public static boolean getGroupConnectedReadOnly(String idGroup) {
        return groupConnected.containsKey(idGroup);
    }

    public static void removeGroup(String idGroup) {
        groupConnected.remove(idGroup);
    }

    public static boolean isReady() {
        return connected;
    }

    public static boolean isGroupReady(String idGroup) {
        return groupConnected.containsKey(idGroup)
                && fonctionUserPreferences.getCommonKey(idGroup) != null;
    }

}
