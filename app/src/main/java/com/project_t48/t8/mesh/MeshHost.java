package com.project_t48.t8.mesh;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.LogcatJournal;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionSecretCipher;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.instances.AppInstances;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.host.Clock;
import com.projectt48.T7.host.Journal;
import com.projectt48.T7.interfaces.rtcEngine;
import com.projectt48.T7.vigil.Vigil;
import com.projectt48.T7.vigil.VigilFiles;
import com.projectt48.T7.vigil.VigilPlace;
import com.projectt48.T7.vigil.Vigils;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * The Vigils (serverless groups) of the account signed in, held by T7's {@link Vigils} since phase 9 of HiF
 * T8-VERS-T7.md: one ephemeral Vigil for the whole account, on the main server or on one favourite, started when a
 * stream gives its keys, stopped at sign out. This class only gives T7 what Android has — the clients, the WebRTC
 * engine ({@link MeshEngines}), the Keystore that seals the device seed, the private folder, the settings
 * ({@code t8_mesh}, unchanged) and the display thread — and keeps the static calls the screens already made.
 */
public final class MeshHost {

    private static final String PREFS = "t8_mesh";
    private static final String DIRECT = "allow_direct";
    /** With the direct allowed, the relay when the direct cannot be made (owner, 2026-12-08); off by default. */
    private static final String RELAY_FALLBACK = "relay_fallback";
    /** « Qui peut m'inviter » (owner, 2026-12-08): everyone ({@code true}, the default) or no one. */
    private static final String INVITABLE = "accept_invitations";
    /** The texts of the ephemeral group are told in the notification bar (page « Réglages », 2026-12-08). */
    public static final String NOTIFY_TEXTS = "notify_texts";
    /** The invitations received are told in the notification bar (page « Réglages », 2026-12-08). */
    public static final String NOTIFY_INVITATIONS = "notify_invitations";
    /** The server the Vigil lives on: {@code ""} for the main server, else a favourite's address. */
    private static final String SERVER = "server";
    /** The account held a Vigil there when last seen (the stream of that server may not be open yet). */
    private static final String HELD = "held";

    /** What a screen does when something changed: read again. Called on the main thread. */
    public interface Observer {
        void meshChanged();
    }

    private static final ExecutorService BACKGROUND = Executors.newSingleThreadExecutor(task -> {
        final Thread thread = new Thread(task, "t8Mesh");
        thread.setDaemon(true);
        return thread;
    });
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Set<Observer> OBSERVERS = new CopyOnWriteArraySet<>();
    private static final Journal JOURNAL = new LogcatJournal();
    private static volatile @Nullable Vigils vigils;

    private MeshHost() {
    }

    /** The Vigils of this process, built once with the application's context. */
    @NonNull
    private static Vigils vigils(@NonNull Context context) {
        Vigils built = vigils;
        if (built != null) return built;
        synchronized (MeshHost.class) {
            if (vigils == null) {
                final Context app = context.getApplicationContext();
                vigils = Vigils.create(new Host(app), new Keeper(app), BACKGROUND, MAIN::post,
                        MeshHost::notifyObservers, JOURNAL);
            }
            return vigils;
        }
    }

    @NonNull
    private static Vigils vigils() {
        return vigils(T8Context.getAppContext());
    }

    // ------------------------------------------------------------------ life

    /** Starts the Vigils of this account, once; the main stream calls it when it has its keys. Never blocks. */
    public static void start(@NonNull Context context, @Nullable String idUser) {
        vigils(context).start(idUser);
    }

    /** The same from a favourite's stream: starts the Vigils only when they live on that favourite. */
    public static void startFavourite(@NonNull Context context, @NonNull String server, @NonNull clientT7 client,
                                      @Nullable String idUser) {
        vigils(context).startFavourite(server, client, idUser);
    }

    /** The account asks for its ephemeral Vigil on {@code target}; {@code answer} on the main thread. */
    public static void moveTo(@NonNull Context context, @NonNull String target, @NonNull Consumer<VigilPlace> answer) {
        vigils(context).moveTo(target, answer);
    }

    /** Before a server leaves the favourites or the list; {@code answer} on the main thread. */
    public static void release(@NonNull Context context, @NonNull String server, @NonNull Consumer<Boolean> answer) {
        vigils(context).release(server, answer);
    }

    /** The server the Vigil lives on, as kept: {@code ""} for the main server. */
    @NonNull
    public static String chosen(@NonNull Context context) {
        return vigils(context).chosen();
    }

    /** Does the account hold its ephemeral Vigil on {@code server} ({@code ""} for the main server)? */
    public static boolean holds(@NonNull Context context, @NonNull String server) {
        return vigils(context).holds(server);
    }

    /** The invitations to an ephemeral group waiting for an answer (owner, 2026-12-07: a count on the tab). */
    public static int invitations() {
        final Vigil running = get();
        return running == null ? 0 : running.invitations().size();
    }

    /**
     * Does the account hold its ephemeral Vigil where it lives? Read from the network when it runs, else from what was
     * kept, so a reconnection does not hide it: the tab of the bottom bar follows it (owner, 2026-12-06).
     */
    public static boolean held(@NonNull Context context) {
        final Vigils built = vigils(context);
        return built.holds(built.chosen());
    }

    /** Stops the Vigils (sign out): the links close and every Vigil of the phone is erased (owner, 2026-11-15). */
    public static void stop(@NonNull Context context) {
        vigils(context).stop();
    }

    /** Erases the Vigils of every account of this phone: the logout purge calls it too. */
    public static void erase(@NonNull Context context) {
        VigilFiles.eraseAll(context.getApplicationContext().getFilesDir(), JOURNAL);
    }

    /** The Vigils running, or {@code null} before the stream opened. */
    public static @Nullable Vigil get() {
        final Vigils built = vigils;
        return built == null ? null : built.current();
    }

    /** Runs a call that reaches HiF away from the main thread. */
    public static void background(@NonNull Runnable task) {
        vigils().background(task);
    }

    /** Runs on the main thread. */
    public static void main(@NonNull Runnable task) {
        MAIN.post(task);
    }

    public static void observe(@NonNull Observer observer) {
        OBSERVERS.add(observer);
    }

    public static void forget(@NonNull Observer observer) {
        OBSERVERS.remove(observer);
    }

    /** Something the screens show changed outside T7 (the path of a link, 2026-12-08): they read again. */
    static void changed() {
        MAIN.post(MeshHost::notifyObservers);
    }

    /** Called by T7 on the main thread. */
    private static void notifyObservers() {
        for (Observer observer : OBSERVERS) observer.meshChanged();
    }

    // ------------------------------------------------------------------ the setting « direct »

    /** Lets links go direct (this phone's address shown to the member), when the member allows it too. */
    public static boolean allowDirect(@NonNull Context context) {
        return vigils(context).allowDirect();
    }

    public static void allowDirect(@NonNull Context context, boolean allow) {
        vigils(context).allowDirect(allow);
    }

    // ------------------------------------------------------------------ the page « Réglages » (owner, 2026-12-08)

    /** With the direct allowed: the relay of HiF when the direct cannot be made; otherwise never the relay. */
    public static boolean relayFallback(@NonNull Context context) {
        return vigils(context).relayFallback();
    }

    public static void relayFallback(@NonNull Context context, boolean fallback) {
        vigils(context).relayFallback(fallback);
    }

    /** « Qui peut m'inviter » : {@code true} for everyone, {@code false} for no one (new invitations declined). */
    public static boolean acceptInvitations(@NonNull Context context) {
        return vigils(context).acceptInvitations();
    }

    public static void acceptInvitations(@NonNull Context context, boolean accept) {
        vigils(context).acceptInvitations(accept);
    }

    /** Is {@code what} ({@link #NOTIFY_TEXTS} or {@link #NOTIFY_INVITATIONS}) told in the notification bar? */
    public static boolean notifies(@NonNull Context context, @NonNull String what) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(what, true);
    }

    public static void notifies(@NonNull Context context, @NonNull String what, boolean tell) {
        context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(what, tell)
                .apply();
    }

    // ------------------------------------------------------------------ what T7 asks of Android

    /** The clients, the engine, the files and the account. */
    private static final class Host implements Vigils.Host {

        private final Context app;
        private final Clock clock;

        Host(@NonNull Context app) {
            this.app = app;
            this.clock = Clock.system(JOURNAL);
        }

        @NonNull
        @Override
        public clientT7 main() {
            return t8Client.get(app);
        }

        @Nullable
        @Override
        public Vigils.Opened opened(@NonNull String server) {
            final AppInstances.Opened opened = AppInstances.opened(server);
            return opened == null ? null : new Vigils.Opened(opened.client(), opened.idUser());
        }

        @NonNull
        @Override
        public List<String> live() {
            return AppInstances.live();
        }

        @Nullable
        @Override
        public String account() {
            return fonctionUserPreferences.getIdUserCurrent();
        }

        @Nullable
        @Override
        public String installation() {
            return fonctionUserPreferences.getIdGenerate();
        }

        @NonNull
        @Override
        public rtcEngine engine() {
            return MeshEngines.engine(app);
        }

        @NonNull
        @Override
        public VigilFiles files(@NonNull String idUser) {
            return VigilFiles.create(app.getFilesDir(), idUser, SEALER, clock, JOURNAL);
        }

        @Override
        public void eraseFiles() {
            erase(app);
        }

        @Override
        public void heard(@NonNull String server, @NonNull com.projectt48.T6.model.mesh.modelMeshMessage message) {
            MeshNotice.heard(app, server, message);
        }

        @Override
        public void invited(@NonNull String server, @NonNull com.projectt48.T6.model.mesh.modelMeshCharter charter) {
            MeshNotice.invited(app, server, charter);
        }
    }

    /** The device seed is sealed by the Keystore. */
    private static final VigilFiles.Sealer SEALER = new VigilFiles.Sealer() {
        @Nullable
        @Override
        public String seal(@NonNull String plain, @NonNull String label) {
            return fonctionSecretCipher.seal(plain, label);
        }

        @Nullable
        @Override
        public String open(@NonNull String sealed, @NonNull String label) {
            return fonctionSecretCipher.open(sealed, label);
        }
    };

    /** The choices of this phone, in the same preferences as before phase 9. */
    private static final class Keeper implements Vigils.Keeper {

        private final Context app;

        Keeper(@NonNull Context app) {
            this.app = app;
        }

        private SharedPreferences prefs() {
            return app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        }

        @NonNull
        @Override
        public String server() {
            final String server = prefs().getString(SERVER, "");
            return server == null ? "" : server;
        }

        @Override
        public void server(@NonNull String server) {
            prefs().edit().putString(SERVER, server).apply();
        }

        @Override
        public boolean held() {
            return prefs().getBoolean(HELD, false);
        }

        @Override
        public void held(boolean held) {
            prefs().edit().putBoolean(HELD, held).apply();
        }

        @Override
        public boolean direct() {
            return prefs().getBoolean(DIRECT, false);
        }

        @Override
        public void direct(boolean direct) {
            prefs().edit().putBoolean(DIRECT, direct).apply();
        }

        @Override
        public boolean relayFallback() {
            return prefs().getBoolean(RELAY_FALLBACK, false);
        }

        @Override
        public void relayFallback(boolean fallback) {
            prefs().edit().putBoolean(RELAY_FALLBACK, fallback).apply();
        }

        @Override
        public boolean invitable() {
            return prefs().getBoolean(INVITABLE, true);
        }

        @Override
        public void invitable(boolean invitable) {
            prefs().edit().putBoolean(INVITABLE, invitable).apply();
        }
    }
}
