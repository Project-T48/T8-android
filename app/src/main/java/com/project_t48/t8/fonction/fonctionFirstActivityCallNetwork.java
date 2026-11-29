package com.project_t48.t8.fonction;

import android.app.Activity;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityCreateConnectionCompte;
import com.project_t48.t8.client.sessionExpiry;
import com.project_t48.t8.client.sessionStorageAndroid;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.model.modelActualVersionModule;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.service.serviceStartWebSocket;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.enums.enumRefModuleVersion;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelNew;
import com.projectt48.T6.model.modelReportedUser;
import com.projectt48.T6.model.modelVersionModule;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.followedGroups;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Le chargement qui précède l'ouverture de l'application : versions, cercles, nouveautés, groupes.
 *
 * <p>La séquence tenait auparavant dans quatre méthodes qui se rappelaient l'une l'autre à travers
 * des {@code ExecutorService} et des {@code awaitTermination}. Elle tient maintenant dans une seule
 * suite d'appels, exécutée sur un thread de fond : T7 bloque, et c'est précisément ce qui permet
 * d'écrire la séquence dans l'ordre où elle se lit.
 *
 * <p>Deux étapes ont disparu. L'échange de clés ({@code prepareKeyEncrypt}) n'a plus d'objet : le
 * chiffrement n'est plus négocié par l'hôte. Et le sondage HEAD de chaque URL
 * ({@code verificationInternet}) ne servait qu'à distinguer une panne réseau d'un serveur muet —
 * ce que le premier appel dit désormais lui-même, par son motif d'échec.
 */
public class fonctionFirstActivityCallNetwork {

    private final Activity activity;
    private final AlertDialog dialog;
    /**
     * La session de chat : la séquence y range les signalements reçus et y déclare les utilisateurs suivis.
     */
    @NonNull
    private final ChatSession session;

    @NonNull
    private final ConcurrentHashMap<String, String> errorBlocks = new ConcurrentHashMap<>();

    @Nullable
    private final update u;

    /**
     * Une étape a échoué parce que le serveur ne reconnaît plus la session : la séquence mène alors à
     * la connexion plutôt qu'à l'écran d'erreur.
     */
    private volatile boolean sessionLost;

    public fonctionFirstActivityCallNetwork(@NonNull ChatSession session, update u, Activity activity, AlertDialog dialog) {
        this.session = session;
        this.u = u;
        this.activity = activity;
        this.dialog = dialog;
    }

    /**
     * Lance la séquence. Rend la main immédiatement ; l'écran est prévenu par {@link update}.
     */
    public void callNetwork() {
        t8Call.run(() -> {
            try {
                sequence();
            } catch (RuntimeException e) {
                // Une exception dans la séquence (donnée reçue inattendue, préférence illisible) n'était que
                // journalisée par t8Call : l'écran de démarrage attendait alors pour toujours. Elle s'affiche
                // maintenant comme un échec d'étape, avec son détail.
                Log.e("firstCall", "séquence de démarrage : " + e, e);
                errorBlocks.put("sequence", CallFailureText.of(T8Context.getAppContext().getResources(), null,
                        e.getClass().getSimpleName() + (e.getMessage() != null ? " : " + e.getMessage() : "")));
                fail();
            }
        });
    }

    /**
     * La séquence, du premier appel au démarrage des services.
     *
     * <p>Elle s'exécute hors du fil d'affichage : chaque passage par {@link update} repasse donc
     * par {@code runOnUiThread}.
     */
    private void sequence() {
        final clientT7 client = t8Client.get(T8Context.getAppContext());

        say(R.string.chargement_read_version);
        final modelVersionModule versions = value("versions", client.server().versions());
        if (versions == null) {
            fail();
            return;
        }
        fonctionUserPreferences.setNewVersionModule(versions);
        // une application dépassée n'a pas à charger le reste : le serveur refuserait ses appels (HiF answers 426
        // obsolete to every call of a T8 older than its minimum, APRES-TESTS.md §13; the versions stay open)
        if (fonctionUserPreferences.getActualVersionModule().getVersionT8() < versions.getVersionT8()) {
            display(T8Context.getAppContext().getString(R.string.old_version),
                    T8Context.getAppContext().getString(R.string.app_new_version));
            return;
        }
        // the contents the HiF switched off for everyone (HiF beta-32): the map first; unknown keeps the last known
        final com.projectt48.T7.records.result<java.util.Set<com.projectt48.T6.enums.enumGroupContent>> off =
                client.server().disabledContents();
        if (off.successful() && off.value() != null) InstanceContents.remember(T8Context.getAppContext(), off.value());

        say(R.string.chargement_read_all_circle);
        if (!loadCircles(client, versions) || !loadNews(client, versions)) {
            fail();
            return;
        }

        // sans session ni profil, rien de ce qui suit n'a de sens : on renvoie à la connexion
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        if (idUser.isEmpty()
                || fonctionUserPreferences.getUsersExtra(idUser) == null
                || new sessionStorageAndroid(T8Context.getAppContext()).sessionToken() == null
                || !startGlobalWebSocket()) {
            connectionScreen();
            return;
        }

        final List<modelReportedUser> reported = value("reported", client.reports().all());
        if (reported == null) {
            fail();
            return;
        }
        session.reports().replaceAll(new ArrayList<>(reported));

        say(R.string.chargement_read_group);
        if (!loadGroups(client, idUser)) {
            fail();
            return;
        }

        say(R.string.chargement_read_user_group);
        startGroupServices();
        ending();
    }

    /**
     * Les cercles, et le numéro de version qui dit quand les recharger.
     */
    private boolean loadCircles(@NonNull clientT7 client, @NonNull modelVersionModule versions) {
        if (fonctionUserPreferences.getActualVersionModule().getVersionCircle()
                >= versions.getVersionCircle()) return true;

        final List<modelCircle> circles = value("circles", client.server().circles());
        if (circles == null) return false;

        fonctionUserPreferences.setCircleAll(new ArrayList<>(circles));
        final modelActualVersionModule actual = fonctionUserPreferences.getActualVersionModule();
        actual.setVersionCircle(versions.getVersionCircle());
        fonctionUserPreferences.setActualVersionModule(actual);
        return true;
    }

    /**
     * Les nouveautés, sous la même condition de version.
     */
    private boolean loadNews(@NonNull clientT7 client, @NonNull modelVersionModule versions) {
        if (fonctionUserPreferences.getActualVersionModule().getVersionNew()
                >= versions.getVersionNews()) return true;

        final List<modelNew> news = value("news", client.server().news(enumRefModuleVersion.T8android));
        if (news == null) return false;

        fonctionUserPreferences.setNews(new ArrayList<>(news));
        final modelActualVersionModule actual = fonctionUserPreferences.getActualVersionModule();
        actual.setVersionNew(versions.getVersionNews());
        fonctionUserPreferences.setActualVersionModule(actual);
        return true;
    }

    /**
     * Les points, les groupes publics rangés par type, puis les groupes suivis.
     *
     * <p>Le serveur rend une liste unique : le classement par type est un besoin d'affichage, il se
     * fait donc ici et non dans le protocole.
     */
    private boolean loadGroups(@NonNull clientT7 client, @NonNull String idUser) {
        final Double points = value("points", client.users().points(idUser));
        if (points == null) return false;
        fonctionUserPreferences.setPoints(points.floatValue());
        // the points were just read: only the rights are left
        com.project_t48.t8.client.AppAccount.state().refreshRights(client, idUser);

        final List<modelGroup> groups = value("groups", client.groups().mostFollowed(10));
        if (groups == null) return false;

        final ArrayList<modelGroup> all = new ArrayList<>();
        final ArrayList<modelGroup> publics = new ArrayList<>();
        final ArrayList<modelGroup> protecteds = new ArrayList<>();
        final ArrayList<modelGroup> privates = new ArrayList<>();

        for (modelGroup group : groups) {
            final enumTypeGroup type = group.getTypeGroup();
            if (type == enumTypeGroup.Private) privates.add(group);
            else {
                all.add(group);
                if (type == enumTypeGroup.Protected) protecteds.add(group);
                else publics.add(group);
            }
        }

        final followedGroups followed = value("followed", client.groups().followedBy(idUser));
        if (followed == null) return false;

        all.addAll(followed.groups());
        fonctionUserPreferences.setGroupByType(all, enumRefKeyCommon.All);
        fonctionUserPreferences.setGroupByType(publics, enumRefKeyCommon.Public);
        fonctionUserPreferences.setGroupByType(protecteds, enumRefKeyCommon.Protected);
        fonctionUserPreferences.setGroupByType(privates, enumRefKeyCommon.Private);
        fonctionUserPreferences.setRequestGroup(new ArrayList<>(followed.requests()));
        return true;
    }

    /**
     * Démarre le WebSocket global.
     *
     * @return faux s'il manque de quoi l'ouvrir — l'application doit alors repasser par la connexion
     */
    private boolean startGlobalWebSocket() {
        final String idT8 = fonctionUserPreferences.getIdGenerate();
        if (idT8 == null || idT8.isEmpty()) return false;

        if (!fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, T8Context.getAppContext())) {
            try {
                // le service prend le premier plan dans onStartCommand : startService seul est refusé dès que
                // l'application quitte l'écran. Un refus ne doit pas renvoyer à la connexion.
                ContextCompat.startForegroundService(T8Context.getAppContext(),
                        new Intent(T8Context.getAppContext(), serviceStartWebSocket.class));
            } catch (RuntimeException e) {
                Log.w("firstCall", "démarrage du flux refusé : " + e);
            }
        }
        return true;
    }

    /**
     * Déclare les utilisateurs dont l'application suit l'activité, et démarre le service de groupe
     * si la préférence l'autorise.
     */
    private void startGroupServices() {
        if (!session.isStreamOpen()) return;

        final ArrayList<modelGroup> groups = new ArrayList<>();
        groups.addAll(fonctionUserPreferences.getGroupByType(enumRefKeyCommon.All));
        if (groups.isEmpty()) return;

        final ArrayList<String> idUsers = new ArrayList<>();
        idUsers.add(fonctionUserPreferences.getIdUserCurrent());
        for (modelGroup group : groups) {
            if (!idUsers.contains(group.getIdUser())) idUsers.add(group.getIdUser());
        }
        session.users().request(idUsers);

        if (fonctionUserPreferences.isStartWebSocket()
                && !fonctionProtectedUser.isMyServiceRunning(serviceGroup.class, T8Context.getAppContext())) {
            try {
                ContextCompat.startForegroundService(T8Context.getAppContext(),
                        new Intent(T8Context.getAppContext(), serviceGroup.class));
            } catch (RuntimeException e) {
                Log.w("firstCall", "démarrage du service de groupe refusé : " + e);
            }
        }
    }

    /**
     * Déballe un résultat, en notant le motif d'échec sous le nom de l'étape.
     *
     * @return la valeur, ou {@code null} si l'appel a échoué
     */
    @Nullable
    private <T> T value(@NonNull String step, @NonNull result<T> outcome) {
        if (outcome.successful() && outcome.value() != null) return outcome.value();
        // la session n'est plus reconnue : l'étape a échoué, mais c'est la connexion qu'il faut
        // proposer, pas l'écran d'erreur
        if (sessionExpiry.isSessionLost(outcome.reason())) sessionLost = true;
        // la phrase en clair et, pour un incident technique, son détail (message de l'erreur de déchiffrement…)
        errorBlocks.put(step, CallFailureText.of(T8Context.getAppContext().getResources(), outcome.reason(),
                CallFailureText.lastDetail(outcome.reason())));
        return null;
    }

    private void say(int message) {
        display(null, T8Context.getAppContext().getString(message));
    }

    private void display(@Nullable String title, String message) {
        if (u == null) return;
        activity.runOnUiThread(() -> u.updateActivity(title, message));
    }

    private void fail() {
        if (sessionLost) {
            connectionScreen();
            return;
        }
        if (u == null) return;
        activity.runOnUiThread(() -> u.displayMapError(errorBlocks));
    }

    private void ending() {
        if (u == null) return;
        activity.runOnUiThread(u::ending);
    }

    private void connectionScreen() {
        activity.runOnUiThread(() -> {
            T8Context.getAppContext().startActivity(
                    new Intent(T8Context.getAppContext(), activityCreateConnectionCompte.class)
                            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            // l'écran de connexion dit pourquoi on y revient
                            .putExtra(sessionExpiry.EXTRA_SESSION_EXPIRED, sessionLost));
            activity.finish();
        });
    }

    public interface update {
        void updateActivity(@Nullable String title, String message);

        void ending();

        void displayMapError(ConcurrentHashMap<String, String> map);
    }
}
