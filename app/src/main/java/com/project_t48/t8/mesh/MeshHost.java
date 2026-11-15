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
import com.projectt48.T6.model.mesh.modelMeshCharter;
import com.projectt48.T6.model.mesh.modelMeshMessage;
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

/**
 * The serverless groups of the account signed in (HiF SANS-SERVEUR.md): started when the stream gives its keys,
 * stopped at sign out. The screens read it and listen to {@link Observer}; what T7 reports comes here first.
 *
 * <p>The calls that reach HiF (create, invite…) block: the screens make them through {@link #background}.
 */
public final class MeshHost implements meshListener {

    private static final String TAG = "MeshHost";
    private static final String PREFS = "t8_mesh";
    private static final String DIRECT = "allow_direct";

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
    private final String me;
    private final MeshFiles files;
    private volatile @Nullable meshNetwork network;
    private final Set<String> links = Collections.synchronizedSet(new HashSet<>());
    private volatile @Nullable String lastProblem;

    private MeshHost(Context context, String me) {
        this.context = context;
        this.me = me;
        this.files = new MeshFiles(context.getFilesDir(), me);
    }

    // ------------------------------------------------------------------ life

    /** Starts the groups of this account, once; the stream calls it when it has its keys. Never blocks. */
    public static void start(@NonNull Context context, @Nullable String idUser) {
        if (idUser == null || idUser.isEmpty()) return;
        final Context app = context.getApplicationContext();
        BACKGROUND.execute(() -> {
            synchronized (MeshHost.class) {
                final MeshHost current = shared;
                if (current != null && current.me.equals(idUser)) return;
                if (current != null) current.close();
                final MeshHost host = new MeshHost(app, idUser);
                try {
                    host.network = t8Client.get(app).mesh().start(idUser, fonctionUserPreferences.getIdGenerate(),
                            host.files, MeshEngines.engine(app), host);
                    host.network.allowDirect(allowDirect(app));
                    shared = host;
                } catch (RuntimeException failed) {
                    Log.w(TAG, "start : " + failed);
                }
            }
            notifyObservers();
        });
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
                erase(app);
            }
            notifyObservers();
        });
    }

    /** Erases the serverless groups of every account of this phone: the logout purge calls it too. */
    public static void erase(@NonNull Context context) {
        MeshFiles.eraseAll(context.getApplicationContext().getFilesDir());
    }

    private void close() {
        final meshNetwork running = network;
        if (running != null) running.stop();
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
        notifyObservers();
    }

    @Override
    public void onAnswer(String group, String member, boolean accepted) {
        notifyObservers();
    }

    @Override
    public void onCharter(modelMeshCharter charter) {
        notifyObservers();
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
        notifyObservers();
    }

    @Override
    public void onProblem(String group, String member, String reason) {
        lastProblem = reason;
        notifyObservers();
    }
}
