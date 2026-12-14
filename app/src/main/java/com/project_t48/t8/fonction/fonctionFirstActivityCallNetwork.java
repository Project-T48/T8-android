package com.project_t48.t8.fonction;

import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.AppAccount;
import com.project_t48.t8.client.AppStoreFormat;
import com.project_t48.t8.client.LogcatJournal;
import com.project_t48.t8.client.sessionExpiry;
import com.project_t48.t8.client.sessionStorageAndroid;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.model.modelActualVersionModule;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.service.serviceStartWebSocket;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.enums.enumRefModuleVersion;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelNew;
import com.projectt48.T6.model.modelReportedUser;
import com.projectt48.T6.model.modelVersionModule;
import com.projectt48.T7.startup.Startup;
import com.projectt48.T7.startup.StartupGroups;
import com.projectt48.T7.startup.StartupProgress;
import com.projectt48.T7.startup.StartupResult;
import com.projectt48.T7.startup.StartupStep;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Le chargement qui précède l'ouverture de l'application : versions, cercles, nouveautés, groupes.
 *
 * <p>Depuis la phase 7 de HiF T8-VERS-T7.md, la séquence est celle de T7 ({@link Startup}) : elle lit, dans l'ordre,
 * ce que le serveur donne et rend un résultat (prêt, version trop ancienne, connexion, échec par étape). Cette classe
 * lui donne ce que seul T8 a — les préférences où tout se range, la session de chat, le démarrage des services — et
 * traduit le résultat en écrans : chargement, mise à jour, connexion ou fenêtre d'erreur. Depuis la phase 8, le format
 * de ce que T7 garde est vérifié avant tout ({@link AppStoreFormat}) ; les cercles et les points se rangent dans T7.
 */
public class fonctionFirstActivityCallNetwork {

    private static final String TAG = Startup.TAG;

    /**
     * Where the start stands, for the process (bug of 2026-12-06: the steps are no longer a chain on the screen): the
     * sequence and what follows it move it, the first screen draws it.
     */
    public static final StartupFlow FLOW = new StartupFlow(fonctionCallHandlerSecure::runOnUiThread);

    /**
     * La session de chat : la séquence y range les signalements reçus et y déclare les utilisateurs suivis.
     */
    @NonNull
    private final ChatSession session;

    public fonctionFirstActivityCallNetwork(@NonNull ChatSession session) {
        this.session = session;
    }

    /**
     * Lance la séquence quand rien ne tourne ({@link StartupFlow.Idle}) ; sinon ne fait rien. Rend la main
     * immédiatement ; l'écran dessine l'état ({@link #FLOW}).
     */
    public void callNetwork() {
        if (!FLOW.begin()) {
            Log.i(StartupFlow.TAG, "démarrage déjà en cours ou fini (" + FLOW.state().getClass().getSimpleName()
                    + ") : pas de seconde séquence");
            return;
        }
        Log.i(StartupFlow.TAG, "séquence de démarrage lancée" + (FLOW.circlesReloaded() ? " (cercles redemandés)" : ""));
        run();
    }

    private void run() {
        t8Call.run(() -> {
            // the format of what T7 keeps (M4, phase 8), before anything reads it: a change logs the account out
            if (AppStoreFormat.resetIfChanged(T8Context.getAppContext())) {
                connectionScreen(AppStoreFormat.EXTRA_FORMAT_CHANGED);
                return;
            }
            final Startup startup = Startup.create(new Host(), AppAccount.state(), new LogcatJournal());
            show(startup.run(t8Client.get(T8Context.getAppContext())));
        });
    }

    /** Ce que T8 fait de la fin de la séquence. */
    private void show(@NonNull StartupResult result) {
        switch (result.kind()) {
            case READY -> {
                startGroupServices();
                conclude();
            }
            // une application dépassée n'a pas à charger le reste : le serveur refuserait ses appels
            case OBSOLETE -> display(T8Context.getAppContext().getString(R.string.old_version),
                    T8Context.getAppContext().getString(R.string.app_new_version));
            case LOGIN -> connectionScreen(result.sessionLost() ? sessionExpiry.EXTRA_SESSION_EXPIRED : null);
            case FAILED -> fail(result.failures());
        }
    }

    /** Ce que la séquence de T7 demande à T8 : ranger, prévenir l'écran, démarrer le flux. */
    private final class Host implements Startup.Host {

        @NonNull
        @Override
        public enumRefModuleVersion module() {
            return enumRefModuleVersion.T8android;
        }

        @Override
        public void progress(@NonNull StartupProgress progress) {
            say(switch (progress) {
                case VERSIONS -> R.string.chargement_read_version;
                case CIRCLES -> R.string.chargement_read_all_circle;
                case GROUPS -> R.string.chargement_read_group;
                case MEMBERS -> R.string.chargement_read_user_group;
            });
        }

        @Override
        public void serverVersions(@NonNull modelVersionModule versions) {
            fonctionUserPreferences.setNewVersionModule(versions);
        }

        @Override
        public int clientVersion() {
            return fonctionUserPreferences.getActualVersionModule().getVersionT8();
        }

        @Override
        public int circlesVersion() {
            return fonctionUserPreferences.getActualVersionModule().getVersionCircle();
        }

        @Override
        public int newsVersion() {
            return fonctionUserPreferences.getActualVersionModule().getVersionNew();
        }

        @Override
        public void disabledContents(@NonNull Set<enumGroupContent> off) {
            InstanceContents.remember(T8Context.getAppContext(), off);
        }

        @Override
        public void meshState(@NonNull String state) {
            InstanceContents.rememberMesh(T8Context.getAppContext(), state);
        }

        @Override
        public void conversationState(@NonNull String state) {
            InstanceContents.rememberConversations(T8Context.getAppContext(), state);
        }

        @Override
        public void voiceNoteSeconds(int seconds) {
            InstanceContents.rememberVoiceNote(T8Context.getAppContext(), seconds);
        }

        @Override
        public void mediaFormatSeconds(int shortLoopSeconds, int slideSeconds) {
            InstanceContents.rememberMediaFormatSeconds(T8Context.getAppContext(), shortLoopSeconds, slideSeconds);
        }

        @Override
        public void contentLimits(com.projectt48.T7.records.contentLimits limits) {
            ServerLimits.remember(limits);
            android.util.Log.i("T8Limits", "limites des événements et des enquêtes du serveur principal : " + limits);
        }

        @Override
        public void circlesVersion(int version) {
            final modelActualVersionModule actual = fonctionUserPreferences.getActualVersionModule();
            actual.setVersionCircle(version);
            fonctionUserPreferences.setActualVersionModule(actual);
        }

        @Override
        public void news(@NonNull List<modelNew> news, int version) {
            fonctionUserPreferences.setNews(new ArrayList<>(news));
            final modelActualVersionModule actual = fonctionUserPreferences.getActualVersionModule();
            actual.setVersionNew(version);
            fonctionUserPreferences.setActualVersionModule(actual);
        }

        @Nullable
        @Override
        public String account() {
            return fonctionUserPreferences.getIdUserCurrent();
        }

        /** Sans profil, sans session ou sans de quoi ouvrir le flux, l'application repasse par la connexion. */
        @Override
        public boolean resume(@NonNull String idUser) {
            return fonctionUserPreferences.getUsersExtra(idUser) != null
                    && new sessionStorageAndroid(T8Context.getAppContext()).sessionToken() != null
                    && startGlobalWebSocket();
        }

        @Override
        public void reported(@NonNull List<modelReportedUser> reported) {
            session.reports().replaceAll(new ArrayList<>(reported));
        }

        @Override
        public void groups(@NonNull StartupGroups groups) {
            fonctionUserPreferences.setGroupByType(new ArrayList<>(groups.all()), enumRefKeyCommon.All);
            fonctionUserPreferences.setGroupByType(new ArrayList<>(groups.publics()), enumRefKeyCommon.Public);
            fonctionUserPreferences.setGroupByType(new ArrayList<>(groups.protecteds()), enumRefKeyCommon.Protected);
            fonctionUserPreferences.setGroupByType(new ArrayList<>(groups.privates()), enumRefKeyCommon.Private);
            fonctionUserPreferences.setRequestGroup(new ArrayList<>(groups.requests()));
        }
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
                Log.w(TAG, "démarrage du flux refusé : " + e);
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
                Log.w(TAG, "démarrage du service de groupe refusé : " + e);
            }
        }
    }

    private void say(int message) {
        FLOW.progress(T8Context.getAppContext().getString(message));
    }

    private void display(@NonNull String title, @NonNull String message) {
        end("fenêtre « " + title + " »", new StartupFlow.Notice(title, message));
    }

    /** The end of the start (Logcat {@value StartupFlow#TAG}). */
    private static void end(@NonNull String what, @NonNull StartupFlow.State end) {
        Log.i(StartupFlow.TAG, "fin du démarrage : " + what);
        FLOW.end(end);
    }

    /**
     * La fenêtre d'erreur, étape par étape : la phrase en clair et, pour un incident technique, son détail (message de
     * l'erreur de déchiffrement, exception de la séquence…).
     */
    private void fail(@NonNull Map<StartupStep, StartupResult.Failure> failures) {
        final Map<String, String> errorBlocks = new java.util.LinkedHashMap<>();
        for (Map.Entry<StartupStep, StartupResult.Failure> failure : failures.entrySet()) {
            final String reason = failure.getValue().reason();
            final String detail = failure.getValue().detail() != null ? failure.getValue().detail()
                    : CallFailureText.lastDetail(reason);
            errorBlocks.put(failure.getKey().key(),
                    CallFailureText.of(T8Context.getAppContext().getResources(), reason, detail));
        }
        end("échec " + errorBlocks.keySet(), new StartupFlow.Failed(errorBlocks));
    }

    /**
     * @param why the extra that makes the login screen say why it opens (a lost session, a change of format), or
     *            {@code null} when there is nothing to say
     */
    private void connectionScreen(@Nullable String why) {
        end("connexion" + (why != null ? " (" + why + ")" : ""),
                new StartupFlow.Go(StartupFlow.Destination.LOGIN, why));
    }

    // ------------------------------------------------------------------ after the sequence (was on the first screen)

    /**
     * The sequence is ready: where the start leads. This was the end of the first screen, a chain of its own (the
     * profile, the account, the circles) that a screen away broke; it is a part of the start now, and only moves the
     * state. On a thread of t8Call.
     */
    private void conclude() {
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        if (idUser.isEmpty()) {
            // personne n'est connecté : la connexion, sans rien effacer
            connectionScreen(null);
            return;
        }
        // le profil n'est pas en mémoire : le flux n'a pas encore rendu les profils (réseau lent). Ce n'est pas une
        // raison d'effacer le compte : on demande au serveur s'il le connaît, et lui seul peut dire qu'il ne le connaît
        // plus
        if (session.users().await(idUser) == null) {
            checkAccount(idUser);
            return;
        }
        openWhenCircles();
    }

    /**
     * Seule la réponse « inconnu » est définitive et efface le compte ; une session perdue ramène à la connexion, et une
     * panne de réseau ou de serveur ouvre l'application avec ce qu'elle a en local.
     */
    private void checkAccount(@NonNull String idUser) {
        t8Call.run(() -> t8Client.get(T8Context.getAppContext()).users().exists(idUser), new t8Call.onResult<Boolean>() {
            @Override
            public void onSuccess(Boolean exists) {
                if (Boolean.FALSE.equals(exists)) {
                    end("compte inconnu du serveur", new StartupFlow.Go(StartupFlow.Destination.RESTART, null));
                } else {
                    t8Call.run(fonctionFirstActivityCallNetwork.this::openWhenCircles);
                }
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (sessionExpiry.isSessionLost(reason)) connectionScreen(sessionExpiry.EXTRA_SESSION_EXPIRED);
                else t8Call.run(fonctionFirstActivityCallNetwork.this::openWhenCircles);
            }
        });
    }

    /**
     * Le cercle tenu vient de HiF : seul le catalogue manquant demande une relecture, une fois ; manquant encore après,
     * l'erreur est dite.
     */
    private void openWhenCircles() {
        if (!AppAccount.state().circles().isEmpty()) {
            end("prêt", new StartupFlow.Go(StartupFlow.Destination.MAIN, null));
            return;
        }
        if (!FLOW.reloadCircles()) {
            final android.content.Context app = T8Context.getAppContext();
            display(app.getString(R.string.error_title), app.getString(R.string.error_circles_missing));
            return;
        }
        Log.i(StartupFlow.TAG, "aucun cercle : la séquence repart et les redemande");
        // le numéro de version des cercles retombe à zéro : la séquence les redemande
        final modelActualVersionModule actual = fonctionUserPreferences.getActualVersionModule();
        actual.setVersionCircle(0);
        fonctionUserPreferences.setActualVersionModule(actual);
        run();
    }
}
