package com.project_t48.t8.mesh;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.instances.AppInstances;
import com.projectt48.T6.model.mesh.modelMeshCharter;
import com.projectt48.T6.model.mesh.modelMeshMessage;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.interfaces.meshListener;
import com.projectt48.T7.part.meshNetwork;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * The serverless groups of the account signed in (HiF SANS-SERVEUR.md): started when the stream gives its keys,
 * stopped at sign out. The screens read it and listen to {@link Observer}; what T7 reports comes here first.
 *
 * <p>One ephemeral group for the whole account, whatever server launches it (owner, 2026-11-22): it lives on the
 * main server or on one favourite, whose stream carries its signals ({@link #moveTo}). The server chosen is kept, so
 * that the stream of that server starts it again after a restart; a favourite that lost its stream gives the group
 * back to the main server.
 *
 * <p>The calls that reach HiF (create, invite…) block: the screens make them through {@link #background}.
 */
public final class MeshHost implements meshListener {

    private static final String TAG = "MeshHost";
    private static final String PREFS = "t8_mesh";
    private static final String DIRECT = "allow_direct";
    /** The server the group lives on: {@code ""} for the main server, else a favourite's address. */
    private static final String SERVER = "server";
    /** The account held a group there when last seen (the stream of that server may not be open yet). */
    private static final String HELD = "held";

    /** Where the account's ephemeral group goes when a screen offers to create one on a server. */
    public enum Place {
        /** It lives on that server already: open it there. */
        HERE,
        /** None is held: it now lives on that server. */
        MOVED,
        /** The account holds its one group on another server: it is left or deleted there first. */
        ELSEWHERE
    }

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
    private static volatile @Nullable MeshHost shared;

    private final Context context;
    /** The server whose stream carries the signals: {@code ""} for the main server. */
    private final String server;
    /** The client of that server: its stream and its route {@code mesh}. */
    private final clientT7 client;
    private final String me;
    private final MeshFiles files;
    private volatile @Nullable meshNetwork network;
    private final Set<String> links = Collections.synchronizedSet(new HashSet<>());
    private volatile @Nullable String lastProblem;

    private MeshHost(Context context, String server, clientT7 client, String me) {
        this.context = context;
        this.server = server;
        this.client = client;
        this.me = me;
        this.files = new MeshFiles(context.getFilesDir(), me);
    }

    // ------------------------------------------------------------------ life

    /**
     * Starts the groups of this account, once; the main stream calls it when it has its keys. Never blocks. When
     * the group lives on a favourite, that favourite's stream starts it ({@link #startFavourite}); a favourite that
     * lost its stream gives it back to the main server.
     */
    public static void start(@NonNull Context context, @Nullable String idUser) {
        if (idUser == null || idUser.isEmpty()) return;
        final Context app = context.getApplicationContext();
        BACKGROUND.execute(() -> {
            final String chosen = chosen(app);
            if (!chosen.isEmpty()) {
                if (live(chosen)) return;
                prefs(app).edit().putString(SERVER, "").putBoolean(HELD, false).apply();
            }
            launch(app, "", t8Client.get(app), idUser);
            notifyObservers();
        });
    }

    /** The same from a favourite's stream: starts the groups only when they live on that favourite. */
    public static void startFavourite(@NonNull Context context, @NonNull String server, @NonNull clientT7 client,
                                      @Nullable String idUser) {
        if (idUser == null || idUser.isEmpty()) return;
        final Context app = context.getApplicationContext();
        BACKGROUND.execute(() -> {
            if (!sameServer(chosen(app), server)) return;
            launch(app, server, client, idUser);
            notifyObservers();
        });
    }

    /** Starts on {@code server} with its client, closing the network of another server or account first. */
    private static void launch(@NonNull Context app, @NonNull String server, @NonNull clientT7 client,
                               @NonNull String idUser) {
        synchronized (MeshHost.class) {
            final MeshHost current = shared;
            if (current != null && current.me.equals(idUser) && sameServer(current.server, server)) return;
            if (current != null) current.close();
            shared = null;
            final MeshHost host = new MeshHost(app, server, client, idUser);
            try {
                host.network = client.mesh().start(idUser, fonctionUserPreferences.getIdGenerate(),
                        host.files, MeshEngines.engine(app), host);
                host.network.allowDirect(allowDirect(app));
                shared = host;
                host.remember();
            } catch (RuntimeException failed) {
                Log.w(TAG, "start : " + failed);
            }
        }
    }

    /**
     * The account asks for its ephemeral group on {@code target} ({@code ""} for the main server): it stays where it
     * is when held elsewhere (one group for the whole account, owner 2026-11-22), else it moves there and starts with
     * that server's stream. {@code answer} on the main thread.
     */
    public static void moveTo(@NonNull Context context, @NonNull String target, @NonNull Consumer<Place> answer) {
        final Context app = context.getApplicationContext();
        BACKGROUND.execute(() -> {
            final Place place;
            synchronized (MeshHost.class) {
                place = place(where(app), held(app), target);
                if (place == Place.MOVED) {
                    prefs(app).edit().putString(SERVER, target).putBoolean(HELD, false).apply();
                    final MeshHost current = shared;
                    shared = null;
                    if (current != null) current.close();
                    startHere(app, target);
                } else if (place == Place.HERE && shared == null) {
                    startHere(app, target);
                }
            }
            notifyObservers();
            MAIN.post(() -> answer.accept(place));
        });
    }

    /**
     * Before a server leaves the favourites or the list: {@code false} when the account holds its group there (it is
     * left or deleted first); a group not held there goes back to the main server. {@code answer} on the main thread.
     */
    public static void release(@NonNull Context context, @NonNull String server, @NonNull Consumer<Boolean> answer) {
        final Context app = context.getApplicationContext();
        BACKGROUND.execute(() -> {
            boolean free = true;
            synchronized (MeshHost.class) {
                if (!sameServer(where(app), server) || where(app).isEmpty()) {
                    free = true;
                } else if (held(app)) {
                    free = false;
                } else {
                    prefs(app).edit().putString(SERVER, "").putBoolean(HELD, false).apply();
                    final MeshHost current = shared;
                    shared = null;
                    if (current != null) current.close();
                    startHere(app, "");
                }
            }
            notifyObservers();
            final boolean released = free;
            MAIN.post(() -> answer.accept(released));
        });
    }

    /** Starts on the main server, or on a favourite whose session is opened if needed (a quick call). */
    private static void startHere(@NonNull Context app, @NonNull String server) {
        if (server.isEmpty()) {
            final String idUser = fonctionUserPreferences.getIdUserCurrent();
            if (idUser != null && !idUser.isEmpty()) launch(app, "", t8Client.get(app), idUser);
            return;
        }
        final AppInstances.Opened opened = AppInstances.opened(server);
        if (opened != null) launch(app, server, opened.client(), opened.idUser());
    }

    /** Where the group goes when the account asks for it on {@code target} ({@link MeshPlace}). */
    @NonNull
    private static Place place(@NonNull String current, boolean held, @NonNull String target) {
        return MeshPlace.place(current, held, target);
    }

    private static boolean sameServer(@Nullable String one, @Nullable String other) {
        return MeshPlace.sameServer(one, other);
    }

    /** The server the group lives on, as kept: {@code ""} for the main server. */
    @NonNull
    public static String chosen(@NonNull Context context) {
        final String server = prefs(context).getString(SERVER, "");
        return server == null ? "" : server;
    }

    /** Does the account hold its ephemeral group on {@code server} ({@code ""} for the main server)? */
    public static boolean holds(@NonNull Context context, @NonNull String server) {
        final Context app = context.getApplicationContext();
        return sameServer(where(app), server) && held(app);
    }

    /** Where the network runs now, else where it was kept. */
    @NonNull
    private static String where(@NonNull Context app) {
        final MeshHost current = shared;
        return current != null ? current.server : chosen(app);
    }

    /** Does the account hold its group (created or joined) where it lives? Read from the network when it runs. */
    private static boolean held(@NonNull Context app) {
        final MeshHost current = shared;
        if (current != null) return !current.groups().isEmpty();
        return prefs(app).getBoolean(HELD, false);
    }

    /** Is {@code server} still a favourite with its stream? */
    private static boolean live(@NonNull String server) {
        for (String favourite : AppInstances.live()) if (sameServer(favourite, server)) return true;
        return false;
    }

    /** Keeps whether a group is held, for the time this server's stream is not open yet. */
    private void remember() {
        if (shared != this) return;
        prefs(context).edit().putBoolean(HELD, !groups().isEmpty()).apply();
    }

    /** Something changed in the network: kept, then the screens read again. */
    private void changed() {
        remember();
        notifyObservers();
    }

    /**
     * Stops the groups (sign out): the links close and every serverless group of the phone is erased (owner,
     * 2026-11-15: they are lost; HiF keeps nothing of them).
     */
    public static void stop(@NonNull Context context) {
        final Context app = context.getApplicationContext();
        BACKGROUND.execute(() -> {
            synchronized (MeshHost.class) {
                final MeshHost current = shared;
                shared = null;
                if (current != null) current.close();
                try {
                    t8Client.get(app).mesh().stop();
                } catch (RuntimeException failed) {
                    Log.w(TAG, "stop : " + failed);
                }
                // the next account starts on its main server
                prefs(app).edit().remove(SERVER).remove(HELD).apply();
                erase(app);
            }
            notifyObservers();
        });
    }

    /** Erases the serverless groups of every account of this phone: the logout purge calls it too. */
    public static void erase(@NonNull Context context) {
        MeshFiles.eraseAll(context.getApplicationContext().getFilesDir());
    }

    /** Closes the links on the client it was started on: T7 drops its network, a later start builds a new one. */
    private void close() {
        try {
            client.mesh().stop();
        } catch (RuntimeException failed) {
            Log.w(TAG, "close : " + failed);
        }
        links.clear();
    }

    /** The groups of the account signed in, or {@code null} before the stream opened. */
    public static @Nullable MeshHost get() {
        return shared;
    }

    /** Runs a call that reaches HiF away from the main thread. */
    public static void background(@NonNull Runnable task) {
        BACKGROUND.execute(task);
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

    private static void notifyObservers() {
        MAIN.post(() -> {
            for (Observer observer : OBSERVERS) observer.meshChanged();
        });
    }

    // ------------------------------------------------------------------ the setting « direct »

    /** Lets links go direct (this phone's address shown to the member), when the member allows it too. */
    public static boolean allowDirect(@NonNull Context context) {
        return prefs(context).getBoolean(DIRECT, false);
    }

    public static void allowDirect(@NonNull Context context, boolean allow) {
        prefs(context).edit().putBoolean(DIRECT, allow).apply();
        final MeshHost current = shared;
        final meshNetwork running = current == null ? null : current.network;
        if (running != null) running.allowDirect(allow);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ------------------------------------------------------------------ what the screens read

    public @NonNull String me() {
        return me;
    }

    /** The server the group lives on: {@code ""} for the main server. */
    public @NonNull String server() {
        return server;
    }

    public @Nullable meshNetwork network() {
        return network;
    }

    public @NonNull List<modelMeshCharter> groups() {
        final meshNetwork running = network;
        return running == null ? new ArrayList<>() : running.groups();
    }

    public @NonNull List<modelMeshCharter> invitations() {
        final meshNetwork running = network;
        return running == null ? new ArrayList<>() : running.invitations();
    }

    public @Nullable modelMeshCharter group(@NonNull String id) {
        for (modelMeshCharter charter : groups()) if (charter.group().equals(id)) return charter;
        return null;
    }

    /** The texts of a group, oldest first. */
    public @NonNull List<modelMeshMessage> texts(@NonNull String group) {
        final List<modelMeshMessage> texts = new ArrayList<>();
        for (modelMeshMessage message : files.timeline(group)) {
            if (modelMeshMessage.TEXT.equals(message.kind())) texts.add(message);
        }
        return texts;
    }

    /** The name the creator gave, or {@code null}. */
    public @Nullable String name(@NonNull String group) {
        String name = null;
        for (modelMeshMessage message : files.timeline(group)) {
            if (modelMeshMessage.NAME.equals(message.kind())) name = message.body();
        }
        return name;
    }

    public boolean linked(@NonNull String group, @NonNull String member) {
        return links.contains(group + "\n" + member);
    }

    /** The last problem reported, once: the screen shows it and it is gone. */
    public @Nullable String takeProblem() {
        final String problem = lastProblem;
        lastProblem = null;
        return problem;
    }

    // ------------------------------------------------------------------ what T7 reports

    @Override
    public void onInvite(modelMeshCharter charter) {
        changed();
    }

    @Override
    public void onAnswer(String group, String member, boolean accepted) {
        changed();
    }

    @Override
    public void onCharter(modelMeshCharter charter) {
        changed();
    }

    @Override
    public void onMessage(modelMeshMessage message) {
        notifyObservers();
    }

    @Override
    public void onLink(String group, String member, boolean open) {
        if (open) links.add(group + "\n" + member);
        else links.remove(group + "\n" + member);
        notifyObservers();
    }

    @Override
    public void onGone(String group, String why) {
        lastProblem = why;
        changed();
    }

    @Override
    public void onProblem(String group, String member, String reason) {
        lastProblem = reason;
        notifyObservers();
    }
}
