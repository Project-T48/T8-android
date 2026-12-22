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
 * The loading that precedes the opening of the application: versions, circles, news, groups.
 *
 * <p>Since phase 7 of HiF T8-VERS-T7.md, the sequence is T7's ({@link Startup}): it reads, in order, what the server
 * gives and returns a result (ready, version too old, login, failure by step). This class gives it what only T8 has —
 * the preferences where everything is stored, the chat session, the starting of the services — and translates the
 * result into screens: loading, update, login or error window. Since phase 8, the format of what T7 keeps is checked
 * before everything ({@link AppStoreFormat}); circles and points are stored in T7.
 */
public class fonctionFirstActivityCallNetwork {

    private static final String TAG = Startup.TAG;

    /**
     * Where the start stands, for the process (bug of 2026-12-06: the steps are no longer a chain on the screen): the
     * sequence and what follows it move it, the first screen draws it.
     */
    public static final StartupFlow FLOW = new StartupFlow(fonctionCallHandlerSecure::runOnUiThread);

    /**
     * The chat session: the sequence files the reports received in it and declares the followed users there.
     */
    @NonNull
    private final ChatSession session;

    public fonctionFirstActivityCallNetwork(@NonNull ChatSession session) {
        this.session = session;
    }

    /**
     * Starts the sequence when nothing is running ({@link StartupFlow.Idle}); otherwise does nothing. Returns
     * immediately; the screen draws the state ({@link #FLOW}).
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

    /** What T8 does with the end of the sequence. */
    private void show(@NonNull StartupResult result) {
        switch (result.kind()) {
            case READY -> {
                startGroupServices();
                conclude();
            }
            // an outdated application does not have to load the rest: the server would refuse its calls
            case OBSOLETE -> display(T8Context.getAppContext().getString(R.string.old_version),
                    T8Context.getAppContext().getString(R.string.app_new_version));
            case LOGIN -> connectionScreen(result.sessionLost() ? sessionExpiry.EXTRA_SESSION_EXPIRED : null);
            case FAILED -> fail(result.failures());
        }
    }

    /** What T7's sequence asks of T8: store, notify the screen, start the stream. */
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

        /**
         * Without a profile, without a session or without what it takes to open the stream, the application goes back
         * through the login.
         */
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
     * Starts the global WebSocket.
     *
     * @return false if something needed to open it is missing — the application must then go back through the login
     */
    private boolean startGlobalWebSocket() {
        final String idT8 = fonctionUserPreferences.getIdGenerate();
        if (idT8 == null || idT8.isEmpty()) return false;

        if (!fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, T8Context.getAppContext())) {
            try {
                // the service takes the foreground in onStartCommand: startService alone is refused as soon as the
                // application leaves the screen. A refusal must not send back to the login.
                ContextCompat.startForegroundService(T8Context.getAppContext(),
                        new Intent(T8Context.getAppContext(), serviceStartWebSocket.class));
            } catch (RuntimeException e) {
                Log.w(TAG, "démarrage du flux refusé : " + e);
            }
        }
        return true;
    }

    /**
     * Declares the users whose activity the application follows, and starts the group service if the preference
     * allows it.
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
     * The error window, step by step: the sentence in plain words and, for a technical incident, its detail (message
     * of the decryption error, exception of the sequence…).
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
            // no one is signed in: the login, without erasing anything
            connectionScreen(null);
            return;
        }
        // the profile is not in memory: the stream has not returned the profiles yet (slow network). This is not a
        // reason to erase the account: the server is asked whether it knows it, and it alone can say that it no
        // longer does
        if (session.users().await(idUser) == null) {
            checkAccount(idUser);
            return;
        }
        openWhenCircles();
    }

    /**
     * Only the « unknown » answer is final and erases the account; a lost session leads back to the login, and a
     * network or server failure opens the application with what it has locally.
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
     * The circle held comes from HiF: only a missing catalogue asks for a re-read, once; still missing afterwards,
     * the error is told.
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
        // the version number of the circles drops back to zero: the sequence requests them again
        final modelActualVersionModule actual = fonctionUserPreferences.getActualVersionModule();
        actual.setVersionCircle(0);
        fonctionUserPreferences.setActualVersionModule(actual);
        run();
    }
}
