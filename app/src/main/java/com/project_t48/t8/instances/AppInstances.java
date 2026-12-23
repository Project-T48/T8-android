package com.project_t48.t8.instances;

import com.project_t48.t8.client.AppAccount;
import com.projectt48.T7.temple.ShrineRules;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.BuildConfig;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T7.identity.NarthexVisit;
import com.project_t48.t8.identity.AppMigration;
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
import com.projectt48.T7.chat.TempleKey;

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
    /** The names of the members of every other instance, keyed by (address, id). */
    private static final InstanceDirectory DIRECTORY = new InstanceDirectory();

    /** The link to one instance, the client that calls it, and the account's session there (its files). */
    public record Entry(@NonNull InstanceLink link, @NonNull clientT7 client, @NonNull MemorySession session) {
    }

    /** The client of an instance and the account's id there, its session opened. */
    public record Opened(@NonNull clientT7 client, @NonNull String idUser) {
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

    /**
     * The client of {@code server} and the account's id there, the session opened if needed (a quick call);
     * {@code null} when it cannot be opened.
     */
    @WorkerThread
    @Nullable
    public static Opened opened(@NonNull String server) {
        final result<String> who = callNow(server, (client, idUser) -> result.success(idUser));
        final Entry entry = existing(server);
        if (!who.successful() || who.value() == null || entry == null) return null;
        return new Opened(entry.client(), who.value());
    }

    /** The thread of the calls to other instances. */
    @NonNull
    static ExecutorService worker() {
        return WORKER;
    }

    /** The link to {@code server}, built from its visit; {@code null} when it was never visited. */
    @Nullable
    static Entry entry(@NonNull String server) {
        final String id = TempleKey.server(server);
        final Entry known = ENTRIES.get(id);
        if (known != null) return known;
        final NarthexVisit instance = visited(id);
        if (instance == null) return null;
        return ENTRIES.computeIfAbsent(id, key -> build(instance));
    }

    /** The link to {@code server} if one was built. */
    @Nullable
    static Entry existing(@NonNull String server) {
        return ENTRIES.get(TempleKey.server(server));
    }

    @Nullable
    private static NarthexVisit visited(@NonNull String id) {
        for (NarthexVisit instance : AppMigration.narthexes().list()) {
            if (TempleKey.server(instance.server()).equals(id)) {
                return instance;
            }
        }
        return null;
    }

    @NonNull
    private static Entry build(@NonNull NarthexVisit instance) {
        final MemorySession memory = new MemorySession();
        final String url = instance.server().endsWith("/") ? instance.server() : instance.server() + "/";
        // the stream of a favourite wakes the radio as little as it can (owner, 2026-11-17): a light ping (HiF
        // T8-VERS-T7.md, phase 1: OkHttp no longer shows HiF's own pings to T7)
        final clientT7 client = new clientT7(url, memory, com.project_t48.t8.client.t8Client.network(),
                com.projectt48.T7.net.Network.Liveness.LIGHT);
        client.obsolete().clientVersion(BuildConfig.VERSION_CODE);
        // that server's doors (HiF APRES-TESTS.md §26): « B : serveur en maintenance », seen on its answers and stream
        client.maintenance().listener((active, retryAfter) -> com.project_t48.t8.client.ServerMaintenance.changed(
                instance.server(), active, retryAfter, client.maintenance().until()));
        // the account enters or leaves the 13th circle there: what was read of that server is forgotten
        client.underground().listener(inside -> InstanceSessions.moved(instance.server()));
        // the guard HiF checks: the address this client means (421 « wrongServer » from any other)
        client.origin().expect(instance.server());
        final InstanceLink link = new InstanceLink(instance.server(), instance.fingerprint(),
                (aud, major) -> t8Client.get(T8Context.getAppContext()).identity().ticket(aud, major),
                new InstanceLink.Remote() {
                    @Override
                    public result<serverCard> card() {
                        final result<serverCard> card = client.server().card();
                        // its identity, learned again at each opening (a new name or logo shows at once)
                        if (card.successful()) InstanceProfiles.remember(instance.server(), client, card.value());
                        return card;
                    }

                    @Override
                    public result<identityEntry> enter(List<String> bundle) {
                        final result<identityEntry> entered = client.identity().enter(bundle);
                        // the photo of the public identity, missing there: given once, after this call (HiF owner,
                        // 2026-12-08)
                        if (entered.successful() && entered.value() != null && entered.value().photoWanted()) {
                            WORKER.execute(() -> InstancePhoto.give(instance.server(), client));
                        }
                        return entered;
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
        return new Entry(link, client, memory);
    }

    // ------------------------------------------------------------------ the files there

    /**
     * Where to read {@code paths} on {@code server}, with the account's session there (opened if needed);
     * {@code answer} is called on the main thread.
     */
    public static void locate(@NonNull String server, @NonNull java.util.Collection<String> paths,
                              @NonNull Consumer<result<Map<String, InstanceMedia.Located>>> answer) {
        final List<String> asked = new ArrayList<>(paths);
        call(server, (client, idUser) -> {
            final Entry entry = existing(server);
            final String token = entry == null ? null : entry.session().sessionToken();
            return result.success(InstanceMedia.locate(client, token, asked));
        }, answer);
    }

    // ------------------------------------------------------------------ the names of the members there

    /** The name of a member of {@code server} this phone read; {@code ""} when not known. */
    @NonNull
    public static String name(@NonNull String server, @Nullable String idUser) {
        return DIRECTORY.name(server, idUser);
    }

    /** Reads, with that server's client, the names not known yet (in a call already running there). */
    @WorkerThread
    static void learnNames(@NonNull String server, @NonNull clientT7 client, @NonNull java.util.Collection<String> idUsers) {
        read(server, client, DIRECTORY.toAsk(server, idUsers, System.currentTimeMillis()));
    }

    /**
     * The same off the main thread; {@code done} on the main thread only when a name arrived (a name that cannot be
     * read is asked again after a while, never at every display).
     */
    public static void names(@NonNull String server, @NonNull java.util.Collection<String> idUsers, @NonNull Runnable done) {
        final List<String> ask = DIRECTORY.toAsk(server, idUsers, System.currentTimeMillis());
        if (ask.isEmpty()) return;
        WORKER.execute(() -> {
            final result<Boolean> read = callNow(server, (client, idUser) -> result.success(read(server, client, ask)));
            if (read.successful() && Boolean.TRUE.equals(read.value())) T8Context.getHandler().post(done);
        });
    }

    /** Reads these names on that server; whether one arrived. */
    @WorkerThread
    private static boolean read(@NonNull String server, @NonNull clientT7 client, @NonNull List<String> ask) {
        if (ask.isEmpty()) return false;
        final result<List<com.projectt48.T6.model.modelUserWs>> read = client.users().profiles(ask);
        if (!read.successful() || read.value() == null) return false;
        boolean learned = false;
        for (com.projectt48.T6.model.modelUserWs user : read.value()) {
            if (user == null || user.getName() == null || user.getName().isBlank()) continue;
            DIRECTORY.put(server, user.getIdUser(), user.getName());
            learned = true;
        }
        return learned;
    }

    /**
     * The name, the signature or the photo changed on the master: every instance with a session open enters again
     * with the new card, and shows the new public identity at once (HiF owner, 2026-12-08).
     */
    public static void publicIdentityChanged() {
        final List<Entry> entries = new ArrayList<>(ENTRIES.values());
        WORKER.execute(() -> {
            for (Entry entry : entries) {
                final String refused = entry.link().refresh();
                if (refused != null) {
                    android.util.Log.w(com.projectt48.T7.temple.Temples.TAG, "identité publique non renouvelée sur "
                            + entry.link().server() + " : " + refused);
                }
            }
        });
    }

    /** An instance left the list: its stream stops and its session there is closed. */
    public static void forget(@NonNull String server) {
        final String id = TempleKey.server(server);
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
        DIRECTORY.clear();
        InstanceSessions.clear();
        InstanceOutboxes.clear();
        // the single views opened and the veils lifted belong to the account (HiF FORMATS.md)
        com.project_t48.t8.chat.FormatViews.forget();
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
        final modelCircleRights rights = AppAccount.state().rights();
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
        for (NarthexVisit instance : AppMigration.narthexes().list()) servers.add(instance.server());
        return ShrineRules.live(favourites(), servers, allowed());
    }

    /** Chooses or drops a favourite, then gives the favourites on the main thread; the streams follow. */
    public static void toggleFavourite(@NonNull String server, @NonNull Consumer<List<String>> answer) {
        WORKER.execute(() -> {
            final List<String> next = ShrineRules.toggle(favourites(), server, allowed());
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
            next.removeIf(favourite -> TempleKey.server(favourite).equals(TempleKey.server(server)));
            if (next.size() != favourites.size()) fonctionUserPreferences.setInstanceFavourites(next);
        });
    }
}
