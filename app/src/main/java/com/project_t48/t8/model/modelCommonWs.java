package com.project_t48.t8.model;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelReportedUser;
import com.projectt48.T6.model.modelUserWs;

import android.graphics.Bitmap;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.session.ChatSession;


import java.io.Serializable;
import java.util.ArrayList;
import java.util.Map;

/**
 * L'ancien magasin d'état global de la conversation, devenu une façade : chaque méthode délègue à
 * {@link ChatSession} ({@code T8Context.session()}), qui possède désormais l'état. Les appelants passent
 * un à un à la session qu'on leur injecte ; la classe disparaît quand le dernier a fini.
 *
 * <p>Où sont allés les champs :
 * <ul>
 *   <li>{@code usersForServices}, {@code usersRequestedAt}, {@code usersMonitor}, {@code onSocketThread}
 *       — {@link ChatSession#users()} ;</li>
 *   <li>{@code imageUser} — {@link ChatSession#avatars()} ;</li>
 *   <li>{@code listUserReported} — {@link ChatSession#reports()} ;</li>
 *   <li>{@code groupConnected} — {@link ChatSession#groups()} ;</li>
 *   <li>{@code connected} — {@link ChatSession#isStreamOpen()} ;</li>
 *   <li>{@code nbMessageGroupUsers} — supprimé, personne ne le lisait.</li>
 * </ul>
 *
 * @deprecated passer par la {@link ChatSession} de {@code T8Context.session()}, ou celle qu'on vous donne
 */
@Deprecated
public class modelCommonWs implements Serializable {

    @NonNull
    private static ChatSession session() {
        return T8Context.session();
    }

    public static void setConnected(boolean connected) {
        session().setStreamOpen(connected);
    }

    /**
     * Le profil d'un utilisateur, demandé au serveur s'il n'est pas encore connu.
     *
     * <p>Sur un fil de travail, l'appel attend la réponse, au plus cinq secondes. Sur le fil d'affichage
     * ou celui du flux il n'attend jamais : la demande part, et l'appel rend le profil déjà connu ou
     * {@code null} — l'appelant le trouvera au passage suivant.
     *
     * @see com.project_t48.t8.session.UserDirectory#await
     */
    @Nullable
    public static modelUserWs getUserService(@Nullable String idUser) {
        return session().users().await(idUser);
    }

    /**
     * Le profil s'il est déjà en mémoire, sans rien demander à personne.
     *
     * @see com.project_t48.t8.session.UserDirectory#peek
     */
    @Nullable
    public static modelUserWs getKnownUser(@Nullable String idUser) {
        return session().users().peek(idUser);
    }

    /**
     * Demande au serveur les profils qui manquent, et les attend si le fil appelant le permet.
     *
     * @see com.project_t48.t8.session.UserDirectory#request
     */
    public static void setUserService(@NonNull ArrayList<String> idUsers) {
        session().users().request(idUsers);
    }

    /**
     * Marque le fil courant comme celui qui délivre les événements du flux, le temps d'un rappel.
     */
    public static void setOnSocketThread(boolean on) {
        session().users().setOnSocketThread(on);
    }

    public static void addUserService(@Nullable String idUser, @Nullable modelUserWs modelUserWs) {
        session().users().put(idUser, modelUserWs);
    }

    public static void addUserService(@NonNull ArrayList<modelUserWs> map) {
        session().users().putAll(map);
    }

    /**
     * Remplace la liste des utilisateurs signalés par celle du serveur.
     */
    public static void setListUserReported(@Nullable ArrayList<modelReportedUser> modelReportedUsers) {
        session().reports().replaceAll(modelReportedUsers);
    }

    @Nullable
    public static modelReportedUser getReportModelIdUser(String idUser) {
        return session().reports().find(idUser);
    }

    /**
     * L'utilisateur est-il expulsé en ce moment ? L'ancien nom date du premier signalement (24 h).
     *
     * @see com.project_t48.t8.session.ReportRegistry#isSuspended
     */
    public static boolean isUserReported24h(String idUser) {
        return session().reports().isSuspended(idUser);
    }

    public static void addUserReported(@NonNull modelReportedUser report) {
        session().reports().put(report);
    }

    /**
     * Une copie des groupes connectés, dans l'ordre où ils sont arrivés.
     */
    @NonNull
    public static ArrayList<modelGroup> snapshotGroups() {
        return session().groups().snapshot();
    }

    /**
     * Le groupe est-il connecté ?
     */
    public static boolean isGroupConnected(@Nullable String idGroup) {
        return session().groups().isConnected(idGroup);
    }

    /**
     * L'ancien nom de {@link #snapshotGroups()}.
     */
    @NonNull
    public static ArrayList<modelGroup> getGroupConnectedReadOnly() {
        return snapshotGroups();
    }

    /**
     * Remplace le contenu de la table par celui de {@code groups}, sans changer d'instance : ceux qui
     * tiennent la table depuis {@link #getMapGroupConnected()} voient le nouveau contenu.
     */
    public static void setGroupConnected(@Nullable Map<String, modelGroup> groups) {
        session().groups().replaceAll(groups);
    }

    /**
     * La table des groupes connectés elle-même. Un parcours doit se faire sous son verrou.
     */
    @NonNull
    @SuppressWarnings("deprecation")
    public static Map<String, modelGroup> getMapGroupConnected() {
        return session().groups().live();
    }

    public static void setImageUser(@NonNull String idUser, @Nullable Bitmap btm) {
        session().avatars().put(idUser, btm);
    }

    /**
     * Oublie l'avatar en mémoire d'un utilisateur : sa photo a changé, ou était absente et l'image de
     * remplacement s'est rangée à sa place.
     */
    public static void removeImageUser(@Nullable String idUser) {
        session().avatars().remove(idUser);
    }

    @Nullable
    public static Bitmap getImageUser(@Nullable String idUser) {
        return session().avatars().get(idUser);
    }

    @Nullable
    public static ArrayList<modelMessageGroup> getMapMessageGroups(String idGroup) {
        return session().groups().messages(idGroup);
    }

    public static void addMessageToGroup(String idGroup, boolean first, modelMessageGroup messageGroup) {
        session().groups().addMessage(idGroup, first, messageGroup);
    }

    public static void addMessageToGroup(String idGroup, boolean first, @NonNull ArrayList<modelMessageGroup> messagesGroup) {
        session().groups().addMessages(idGroup, first, messagesGroup);
    }

    public static void addGroupConnected(@NonNull modelGroup groupConnect) {
        session().groups().put(groupConnect);
    }

    /**
     * L'ancien nom de {@link #isGroupConnected(String)}.
     */
    public static boolean getGroupConnectedReadOnly(String idGroup) {
        return isGroupConnected(idGroup);
    }

    public static void removeGroup(String idGroup) {
        session().groups().remove(idGroup);
    }

    public static boolean isReady() {
        return session().isStreamOpen();
    }

    public static boolean isGroupReady(String idGroup) {
        return session().isGroupReady(idGroup);
    }

}
