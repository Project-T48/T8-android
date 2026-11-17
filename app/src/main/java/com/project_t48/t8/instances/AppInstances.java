package com.project_t48.t8.instances;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.BuildConfig;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.httpCallOkHttp;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.client.wsConnectionOkHttp;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.identity.KnownInstance;
import com.project_t48.t8.identity.MemorySession;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.identityEntry;
import com.projectt48.T7.records.result;
import com.projectt48.T7.records.serverCard;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * The other instances of the account, for their content (HiF APRES-TESTS.md §20, owner, 2026-11-17): one
 * {@link InstanceLink} and one client per instance visited, keyed by its public address, built on demand, kept while
 * T8 runs. Each client sends the address it means and calls that server only; its session lives in memory and is
 * never this phone's session on its main server. Calls run on one thread of their own, one at a time.
 */
public final class AppInstances {

    /** The server is not in the list of instances visited: a visit comes first. */
    public static final String NOT_VISITED = "notVisited";

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8-instances");
        thread.setDaemon(true);
        return thread;
    });

    private static final Map<String, Entry> ENTRIES = new ConcurrentHashMap<>();

    /** The link to one instance, and the client that calls it. */
    public record Entry(@NonNull InstanceLink link, @NonNull clientT7 client) {
    }

    /** A call to another instance, given its client and the account's id there. */
    public interface Call<T> {
        result<T> run(@NonNull clientT7 client, @NonNull String idUser);
    }

    private AppInstances() {
    }

    /** Runs {@code call} on {@code server}, off the main thread; {@code answer} is called on the main thread. */
    public static <T> void call(@NonNull String server, @NonNull Call<T> call, @NonNull Consumer<result<T>> answer) {
        WORKER.execute(() -> {
            final result<T> outcome = callNow(server, call);
            T8Context.getHandler().post(() -> answer.accept(outcome));
        });
    }

    @WorkerThread
    @NonNull
    static <T> result<T> callNow(@NonNull String server, @NonNull Call<T> call) {
        final Entry entry = entry(server);
        if (entry == null) return result.failure(NOT_VISITED);
        return entry.link().call(idUser -> call.run(entry.client(), idUser));
    }

    /** The thread of the calls to other instances. */
    @NonNull
    static ExecutorService worker() {
        return WORKER;
    }

    /** The link to {@code server}, built from its visit; {@code null} when it was never visited. */
    @Nullable
    static Entry entry(@NonNull String server) {
        final String id = InstanceKey.server(server);
        final Entry known = ENTRIES.get(id);
        if (known != null) return known;
        final KnownInstance instance = visited(id);
        if (instance == null) return null;
        return ENTRIES.computeIfAbsent(id, key -> build(instance));
    }

    /** The link to {@code server} if one was built. */
    @Nullable
    static Entry existing(@NonNull String server) {
        return ENTRIES.get(InstanceKey.server(server));
    }

    @Nullable
    private static KnownInstance visited(@NonNull String id) {
        final List<KnownInstance> instances = fonctionUserPreferences.getInstances();
        if (instances == null) return null;
        for (KnownInstance instance : instances) {
            if (instance != null && instance.server() != null && InstanceKey.server(instance.server()).equals(id)) {
                return instance;
            }
        }
        return null;
    }

    @NonNull
    private static Entry build(@NonNull KnownInstance instance) {
        final MemorySession memory = new MemorySession();
        final String url = instance.server().endsWith("/") ? instance.server() : instance.server() + "/";
        final clientT7 client = new clientT7(url, memory, new httpCallOkHttp(),
                // the stream of a favourite follows the beat of HiF: no ping of its own (owner, 2026-11-17)
                wsConnectionOkHttp.followingServerBeat());
        client.obsolete().clientVersion(BuildConfig.VERSION_CODE);
        // the guard HiF checks: the address this client means (421 « wrongServer » from any other)
        client.origin().expect(instance.server());
        final InstanceLink link = new InstanceLink(instance.server(), instance.fingerprint(),
                (aud, major) -> t8Client.get(T8Context.getAppContext()).identity().ticket(aud, major),
                new InstanceLink.Remote() {
                    @Override
                    public result<serverCard> card() {
                        return client.server().card();
                    }

                    @Override
                    public result<identityEntry> enter(List<String> bundle) {
                        return client.identity().enter(bundle);
                    }

                    @Override
                    public void forget() {
                        memory.sessionToken(null);
                    }

                    @Override
                    public result<Boolean> close() {
                        final String token = memory.sessionToken();
                        memory.sessionToken(null);
                        return client.accounts().revoke(token, null);
                    }
                });
        return new Entry(link, client);
    }

    /** An instance left the list: its stream stops and its session there is closed. */
    public static void forget(@NonNull String server) {
        final String id = InstanceKey.server(server);
        InstanceStreams.stop(id);
        final Entry entry = ENTRIES.remove(id);
        if (entry != null) WORKER.execute(() -> closeQuietly(entry));
    }

    /**
     * A visit just read {@code server} again (its key may have changed, the user saw it): the link is built anew from
     * this visit, and its stream follows.
     */
    public static void revisited(@NonNull String server) {
        forget(server);
        InstanceStreams.sync(null);
    }

    /**
     * At logout: the streams stop and every session on the other instances is closed; nothing is kept. The list of
     * instances and the favourites are account data, erased with the rest.
     */
    public static void clear() {
        InstanceStreams.stopAll();
        final List<Entry> entries = new ArrayList<>(ENTRIES.values());
        ENTRIES.clear();
        WORKER.execute(() -> {
            for (Entry entry : entries) closeQuietly(entry);
        });
    }

    private static void closeQuietly(@NonNull Entry entry) {
        try {
            entry.link().close();
        } catch (RuntimeException ignored) {
            // the session there dies by itself
        }
    }

    // ------------------------------------------------------------------ the favourites

    /** How many instances the account's circle lets T8 follow in real time; 0 when unknown. */
    public static int allowed() {
        final modelCircleRights rights = fonctionUserPreferences.getCircleRights();
        return rights == null ? 0 : Math.max(0, rights.liveConnections());
    }

    /** The favourites chosen, in their order. */
    @NonNull
    public static List<String> favourites() {
        return fonctionUserPreferences.getInstanceFavourites();
    }

    /** The favourites that get their stream now (still visited, within what the circle allows). */
    @WorkerThread
    @NonNull
    public static List<String> live() {
        final List<String> servers = new ArrayList<>();
        final List<KnownInstance> instances = fonctionUserPreferences.getInstances();
        if (instances != null) for (KnownInstance instance : instances) if (instance != null && instance.server() != null) servers.add(instance.server());
        return Favourites.live(favourites(), servers, allowed());
    }

    /** Chooses or drops a favourite, then gives the favourites on the main thread; the streams follow. */
    public static void toggleFavourite(@NonNull String server, @NonNull Consumer<List<String>> answer) {
        WORKER.execute(() -> {
            final List<String> next = Favourites.toggle(favourites(), server, allowed());
            fonctionUserPreferences.setInstanceFavourites(next);
            T8Context.getHandler().post(() -> answer.accept(next));
            InstanceStreams.sync(null);
        });
    }

    /** Drops a favourite that left the list of instances. */
    public static void dropFavourite(@NonNull String server) {
        WORKER.execute(() -> {
            final List<String> favourites = favourites();
            final List<String> next = new ArrayList<>(favourites);
            next.removeIf(favourite -> InstanceKey.server(favourite).equals(InstanceKey.server(server)));
            if (next.size() != favourites.size()) fonctionUserPreferences.setInstanceFavourites(next);
        });
    }
}
