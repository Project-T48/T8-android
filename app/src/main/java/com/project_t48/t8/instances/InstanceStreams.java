package com.project_t48.t8.instances;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.BuildConfig;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelDeletedWs;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageWs;
import com.projectt48.T7.api.obsolete;
import com.projectt48.T7.interfaces.streamListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * The streams of the favourite instances (HiF APRES-TESTS.md §20, owner, 2026-11-17): one WebSocket per favourite,
 * within what the account's circle allows (0 for every circle for now: none opens), held while the foreground service
 * runs, like the stream of the main server. A stream only tells the instances view that something changed there; the
 * view reads it again by HTTP. Every other instance has no stream at all.
 */
public final class InstanceStreams {

    /** Told on the main thread when something changed on a favourite. */
    public interface Listener {
        void changed(@NonNull String server);
    }

    /** The wait before a stream that closed is opened again. */
    private static final long RETRY_SECONDS = 60;

    private static final Set<Listener> LISTENERS = new CopyOnWriteArraySet<>();
    /** The streams wanted, by server; present from the opening until a wanted stop. */
    private static final Map<String, Boolean> WANTED = new ConcurrentHashMap<>();
    private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8-instance-streams");
        thread.setDaemon(true);
        return thread;
    });
    private static volatile @Nullable String device;

    private InstanceStreams() {
    }

    public static void listen(@NonNull Listener listener) {
        LISTENERS.add(listener);
    }

    public static void unlisten(@NonNull Listener listener) {
        LISTENERS.remove(listener);
    }

    /** Does {@code server} have its stream (wanted, open or about to reopen)? */
    public static boolean live(@NonNull String server) {
        return WANTED.containsKey(InstanceKey.server(server));
    }

    /**
     * Opens the streams of the favourites that get one, stops the others. Called by the foreground service (with the
     * id of this device) and whenever the favourites change ({@code null}: the device already known).
     */
    public static void sync(@Nullable String idMachine) {
        if (idMachine != null && !idMachine.isEmpty()) device = idMachine;
        AppInstances.worker().execute(() -> {
            final List<String> live = AppInstances.live();
            for (String server : new ArrayList<>(WANTED.keySet())) if (!live.contains(server)) stop(server);
            if (device == null) return;
            for (String server : live) if (!WANTED.containsKey(server)) open(server);
        });
    }

    /** Stops the stream of one server, for good. */
    public static void stop(@NonNull String server) {
        final String id = InstanceKey.server(server);
        WANTED.remove(id);
        final AppInstances.Entry entry = AppInstances.existing(id);
        if (entry != null) entry.client().stream().close();
    }

    /** Stops every stream (the service stops, or the account signs out). */
    public static void stopAll() {
        for (String server : new ArrayList<>(WANTED.keySet())) stop(server);
    }

    @WorkerThread
    private static void open(@NonNull String server) {
        final AppInstances.Entry entry = AppInstances.entry(server);
        final String machine = device;
        if (entry == null || machine == null) return;
        WANTED.put(server, Boolean.TRUE);
        final String refused = entry.link().ensureOpen();
        final String idUser = entry.link().idUser();
        if (refused != null || idUser == null) {
            if (finalRefusal(refused)) WANTED.remove(server);
            else retry(server);
            return;
        }
        // the versionCode first, as on the main server: HiF reads it to refuse a T8 older than its minimum
        final String version = BuildConfig.VERSION_CODE + "-" + fonctionUserPreferences.versionCodeT8();
        entry.client().stream().connect(idUser, machine, version, new streamListener() {
            @Override
            public void onMessage(enumWs flag, modelMessageWs message) {
                changed(server);
            }

            @Override
            public void onNewGroup(modelGroup group) {
                changed(server);
            }

            @Override
            public void onMessageDeleted(modelDeletedWs deleted) {
                changed(server);
            }

            @Override
            public void onGroupDeleted(modelDeletedWs deleted) {
                changed(server);
            }

            @Override
            public void onClose(int code, String reason) {
                if (obsolete.refusedStream(code, reason)) {
                    WANTED.remove(server);
                    return;
                }
                retry(server);
            }

            @Override
            public void onError(Throwable cause) {
                if (entry.client().origin().refused()) {
                    // another server answers at this address: never again from this list
                    WANTED.remove(server);
                    return;
                }
                retry(server);
            }

            @Override
            public void onSessionLost() {
                entry.link().lost();
                retry(server);
            }
        });
    }

    /** Opens the stream again after a while, if it is still wanted. */
    private static void retry(@NonNull String server) {
        TIMER.schedule(() -> {
            if (WANTED.remove(server) == null) return;
            AppInstances.worker().execute(() -> {
                if (device != null && AppInstances.live().contains(server)) open(server);
            });
        }, RETRY_SECONDS, TimeUnit.SECONDS);
    }

    /** A refusal that another try would not change. */
    static boolean finalRefusal(@Nullable String reason) {
        return InstanceLink.WRONG_SERVER.equals(reason) || InstanceLink.KEY_CHANGED.equals(reason)
                || AppInstances.NOT_VISITED.equals(reason) || "incompatible".equals(reason) || "obsolete".equals(reason)
                || com.project_t48.t8.identity.EntryFlow.NO_KEY.equals(reason);
    }

    private static void changed(@NonNull String server) {
        T8Context.getHandler().post(() -> {
            for (Listener listener : LISTENERS) listener.changed(server);
        });
    }
}
