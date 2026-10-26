package com.project_t48.t8.model;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelNbMessageGroupUser;
import com.projectt48.T6.model.modelReportedUser;
import com.projectt48.T6.model.modelUserRegistered;
import com.projectt48.T6.model.modelUserWs;

import android.graphics.Bitmap;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.webSocket.webSocketHiF;


import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;


public class modelCommonWs implements Serializable {
    public static final ConcurrentHashMap<String, modelNbMessageGroupUser> nbMessageGroupUsers = new ConcurrentHashMap<>();

    /**
     * Combien de temps un appelant autorisé à attendre patiente avant de rendre la main sans le
     * profil demandé : un utilisateur inconnu du serveur ne répond jamais.
     */
    private static final long USER_WAIT_MS = 5000L;
    /**
     * En dessous de ce délai, une demande déjà partie pour un profil n'est pas renvoyée : un écran
     * qui se redessine redemanderait sinon le même profil à chaque passage.
     */
    private static final long USER_REQUEST_REPEAT_MS = 5000L;

    private final static ConcurrentHashMap<String, modelUserWs> usersForServices = new ConcurrentHashMap<>();
    private final static ConcurrentHashMap<String, Long> usersRequestedAt = new ConcurrentHashMap<>();
    private static final Object usersMonitor = new Object();
    /**
     * Vrai sur le fil qui délivre les événements du flux : il ne doit jamais attendre une réponse
     * que lui seul peut recevoir.
     */
    private static final ThreadLocal<Boolean> onSocketThread = ThreadLocal.withInitial(() -> false);
    /**
     * Lue depuis l'affichage, écrite depuis le flux et les services : une copie à chaque écriture
     * (elles sont rares) garde les parcours à l'abri des modifications concurrentes.
     */
    private final static CopyOnWriteArrayList<modelReportedUser> listUserReported = new CopyOnWriteArrayList<>();
    private static final ConcurrentHashMap<String, Bitmap> imageUser = new ConcurrentHashMap<>();
    /**
     * Vrai tant que le flux temps réel est ouvert. C'était auparavant la référence au WebSocket
     * d'OkHttp : l'état de connexion n'a pas besoin du transport pour être connu, et le garder ici
     * imposait cette bibliothèque à tout ce qui consultait isReady().
     */
    private static volatile boolean connected = false;
    /**
     * Les groupes connectés, lus et modifiés depuis le flux, les services et l'affichage. La table
     * synchronisée garde les clés nulles que les appelants lui ont toujours passées ; un parcours se
     * fait sur une copie ({@link #snapshotGroups()}). Elle garde l'ordre d'arrivée des groupes, et
     * c'est toujours la même instance : une référence obtenue plus tôt par {@link #getMapGroupConnected()}
     * ne devient jamais périmée.
     */
    @NonNull
    private static final Map<String, modelGroup> groupConnected = Collections.synchronizedMap(new LinkedHashMap<String, modelGroup>());

    public static void setConnected(boolean connected) {
        modelCommonWs.connected = connected;
    }

    /**
     * Le profil d'un utilisateur, demandé au serveur s'il n'est pas encore connu.
     *
     * <p>Sur un fil de travail, l'appel attend la réponse, au plus {@value #USER_WAIT_MS} ms. Sur le
     * fil d'affichage ou celui du flux il n'attend jamais : la demande part, et l'appel rend le profil
     * déjà connu ou {@code null} — l'appelant le trouvera au passage suivant.
     */
    @Nullable
    public static modelUserWs getUserService(@Nullable String idUser) {
        if (idUser == null) return null;

        if (!usersForServices.containsKey(idUser)) {
            final ArrayList<String> idUsers = new ArrayList<>();
            idUsers.add(idUser);
            setUserService(idUsers);
        }
        return usersForServices.get(idUser);
    }

    /**
     * Le profil s'il est déjà en mémoire, sans rien demander à personne.
     */
    @Nullable
    public static modelUserWs getKnownUser(@Nullable String idUser) {
        return idUser == null ? null : usersForServices.get(idUser);
    }

    /**
     * Demande au serveur les profils qui manquent, et les attend si le fil appelant le permet.
     *
     * <p>Une liste vide, ou des profils tous connus, rend la main aussitôt. Sans flux ouvert ou sans
     * clé de session, rien ne peut arriver : l'appel ne patiente pas pour rien.
     */
    public static void setUserService(@NonNull ArrayList<String> idUsers) {
        final ArrayList<String> missing = new ArrayList<>();
        for (String id : idUsers) {
            if (id != null && !usersForServices.containsKey(id) && !missing.contains(id)) missing.add(id);
        }
        if (missing.isEmpty()) return;

        final String key = fonctionUserPreferences.getPrivateKeyUser().getKeyRegisteredUser();
        if (!isReady() || key == null) return;

        final long now = System.nanoTime() / 1_000_000L;
        final ArrayList<String> toRequest = new ArrayList<>();
        for (String id : missing) {
            final Long previous = usersRequestedAt.get(id);
            if (previous == null || now - previous >= USER_REQUEST_REPEAT_MS) {
                usersRequestedAt.put(id, now);
                toRequest.add(id);
            }
        }
        if (!toRequest.isEmpty()) {
            final modelUserRegistered userRegistered = new modelUserRegistered();
            userRegistered.setIdUserRegistered(fonctionUserPreferences.getIdUserCurrent());
            userRegistered.setKeyUserRegistered(key);
            userRegistered.setIdUsersRequest(toRequest);
            webSocketHiF.sendMsgRequestRegisteredUser(userRegistered);
        }

        if (mustNotBlock()) return;

        final long deadline = System.nanoTime() + USER_WAIT_MS * 1_000_000L;
        synchronized (usersMonitor) {
            while (!usersForServices.keySet().containsAll(missing)) {
                final long left = (deadline - System.nanoTime()) / 1_000_000L;
                if (left <= 0) break;
                try {
                    usersMonitor.wait(left);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    /**
     * Le fil d'affichage et celui du flux ne doivent pas attendre : le premier gèlerait l'écran,
     * le second empêcherait la réponse attendue d'arriver.
     */
    private static boolean mustNotBlock() {
        return Looper.myLooper() == Looper.getMainLooper() || onSocketThread.get();
    }

    /**
     * Marque le fil courant comme celui qui délivre les événements du flux, le temps d'un rappel.
     */
    public static void setOnSocketThread(boolean on) {
        onSocketThread.set(on);
    }

    /**
     * Sets user service.
     *
     * @param idUser      the id user
     * @param modelUserWs the model user ws
     */
    public static void addUserService(@Nullable String idUser, @Nullable modelUserWs modelUserWs) {
        if (idUser == null || modelUserWs == null) return;
        usersForServices.put(idUser, modelUserWs);
        usersRequestedAt.remove(idUser);
        wakeUserWaiters();
    }

    public static void addUserService(@NonNull ArrayList<modelUserWs> map) {

        for (modelUserWs userWs : map) {
            if (userWs == null || userWs.getIdUser() == null) continue;
            usersForServices.put(userWs.getIdUser(), userWs);
            usersRequestedAt.remove(userWs.getIdUser());
        }
        wakeUserWaiters();
    }

    private static void wakeUserWaiters() {
        synchronized (usersMonitor) {
            usersMonitor.notifyAll();
        }
    }

    /**
     * Remplace la liste des utilisateurs signalés par celle du serveur. Elle s'ajoutait à la
     * précédente : chaque redémarrage du service doublait les entrées.
     */
    public static void setListUserReported(@Nullable ArrayList<modelReportedUser> modelReportedUsers) {
        if (modelReportedUsers == null) return;
        synchronized (listUserReported) {
            listUserReported.clear();
            listUserReported.addAll(modelReportedUsers);
        }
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
     * <p>Le nom date du premier signalement (24 h) : l'expulsion dure en réalité 24 h, 72 h puis
     * 168 h selon le nombre de signalements, et reste définitive au quatrième, comme dans
     * {@link fonctionUser#checkReportUserActual}.
     *
     * @param idUser the id user
     * @return the boolean
     */
    public static boolean isUserReported24h(String idUser) {
        boolean isReported = false;

        for (modelReportedUser modelReportedUser : listUserReported) {
            if (modelReportedUser.getIdUserReported().equals(idUser)) {

                final int hours = fonctionUser.timeReported(modelReportedUser);
                if (hours < 0) {
                    isReported = true; // expulsion définitive
                } else {
                    long futureReport = modelReportedUser.getLastDateReport() + hours * 3600000L;
                    long actualReport = System.currentTimeMillis();
                    if (futureReport > actualReport) isReported = true;
                }
                break;
            }
        }
        return isReported;
    }

    /**
     * Sets id user reported 24 h.
     */
    public static void addUserReported(@NonNull modelReportedUser report) {
        synchronized (listUserReported) {
            for (modelReportedUser modelReportedUser : listUserReported) {
                if (modelReportedUser.getIdUserReported().equals(report.getIdUserReported())) {
                    listUserReported.remove(modelReportedUser);
                    break;
                }
            }
            listUserReported.add(report);
        }
    }

    /**
     * Une copie des groupes connectés, dans l'ordre où ils sont arrivés. Elle se fait sous le verrou
     * de la table : un parcours concurrent d'une table modifiée lève ConcurrentModificationException.
     */
    @NonNull
    public static ArrayList<modelGroup> snapshotGroups() {
        return new ArrayList<>(groupConnected.values());
    }

    /**
     * Le groupe est-il connecté ?
     */
    public static boolean isGroupConnected(@Nullable String idGroup) {
        return groupConnected.containsKey(idGroup);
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
        if (groups == groupConnected) return;
        // la copie se fait avant de vider : si groups dérive de la table, il n'est plus vide
        final Map<String, modelGroup> copy = groups != null ? new LinkedHashMap<>(groups) : new LinkedHashMap<String, modelGroup>();
        synchronized (groupConnected) {
            groupConnected.clear();
            groupConnected.putAll(copy);
        }
    }

    @NonNull
    public static Map<String, modelGroup> getMapGroupConnected() {
        return groupConnected;
    }

    public static void setImageUser(@NonNull String idUser, @Nullable Bitmap btm) {
        if (btm != null) {
            imageUser.remove(idUser);
            imageUser.put(idUser, btm);
        }
    }

    /**
     * Oublie l'avatar en mémoire d'un utilisateur : sa photo a changé, ou était absente et l'image de
     * remplacement s'est rangée à sa place. Les écrans le retéléchargent à l'affichage suivant, depuis
     * l'adresse que porte son profil.
     */
    public static void removeImageUser(@Nullable String idUser) {
        if (idUser != null) imageUser.remove(idUser);
    }

    @Nullable
    public static Bitmap getImageUser(@Nullable String idUser) {
        // la table n'accepte pas de clé nulle : un profil partiellement chargé n'a pas encore d'avatar
        return idUser == null ? null : imageUser.get(idUser);
    }

    @Nullable
    public static ArrayList<modelMessageGroup> getMapMessageGroups(String idGroup) {
        final modelGroup group = groupConnected.get(idGroup);
        if (group != null && group.getInfoMessage() != null
                && group.getInfoMessage().getMessageGroups() != null) {

            return group.getInfoMessage().getMessageGroups();
        } else {
            return null;
        }
    }

    public static void addMessageToGroup(String idGroup, boolean first, modelMessageGroup messageGroup) {
        final ArrayList<modelMessageGroup> messages = getMapMessageGroups(idGroup);
        if (messages == null) return;

        // la liste est parcourue ailleurs sous son propre verrou (serviceGroup)
        synchronized (messages) {
            if (first) messages.add(0, messageGroup);
            else messages.add(messageGroup);
        }
    }

    public static void addMessageToGroup(String idGroup, boolean first, @NonNull ArrayList<modelMessageGroup> messagesGroup) {
        final ArrayList<modelMessageGroup> messages = getMapMessageGroups(idGroup);
        if (messages == null) return;

        synchronized (messages) {
            if (first) messages.addAll(0, messagesGroup);
            else messages.addAll(messagesGroup);
        }
    }

    public static void addGroupConnected(@NonNull modelGroup groupConnect) {
        groupConnected.put(groupConnect.getIdGroup(), groupConnect);

    }

    /**
     * L'ancien nom de {@link #isGroupConnected(String)}.
     */
    public static boolean getGroupConnectedReadOnly(String idGroup) {
        return isGroupConnected(idGroup);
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
