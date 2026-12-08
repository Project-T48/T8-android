package com.project_t48.t8.instances;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.projectt48.T7.identity.CrossingFlow;
import com.projectt48.T7.api.origin;
import com.projectt48.T7.records.identityEntry;
import com.projectt48.T7.records.result;
import com.projectt48.T7.records.serverCard;
import com.projectt48.T7.records.serverResponse;

import java.util.List;
import java.util.function.Function;
import com.projectt48.T7.chat.TempleKey;

/**
 * The account on another instance, for its content (HiF APRES-TESTS.md §20, owner, 2026-11-17): the same identity
 * entered there, a session kept in memory while T8 runs, every call sent to that server only.
 *
 * <p>Four guards keep a call from landing elsewhere: the server's id is its public address written the canonical way;
 * its key, read at the visit, is pinned and checked at each opening; its client sends that address to HiF, which
 * answers {@code wrongServer} when it is not its own; and what comes from it is kept under (address, id)
 * ({@link TempleKey}).
 *
 * <p>When the server forgets the session (restarted, idle too long), the identity is entered again with a fresh ticket
 * of the master, and the call is tried once more. Pure: the master and the server are given.
 */
public final class InstanceLink {

    /** The server's key is not the one read at the visit: nothing is sent to it. */
    public static final String KEY_CHANGED = "keyChanged";
    /** The server says it is another one than the address meant. */
    public static final String WRONG_SERVER = serverResponse.REASON_WRONG_SERVER;

    /** The account's master, through this phone's session: it gives the tickets. */
    public interface Master {
        result<List<String>> ticket(String aud, int major);
    }

    /** The other server, through a client of its own that sends the address meant. */
    public interface Remote {
        result<serverCard> card();

        result<identityEntry> enter(List<String> bundle);

        /** Forgets the session in memory (the server refused it). */
        void forget();

        /** Closes the session there. */
        result<Boolean> close();
    }

    private final String server;
    private final Master master;
    private final Remote remote;
    private volatile String pinned;
    private volatile @Nullable String idUser;

    /**
     * @param address     the public address of the server, as the visit read it
     * @param fingerprint its key, as the visit read it; empty when unknown (pinned at the first opening)
     */
    public InstanceLink(@NonNull String address, @Nullable String fingerprint, @NonNull Master master,
                        @NonNull Remote remote) {
        this.server = TempleKey.server(address);
        this.pinned = fingerprint == null ? "" : fingerprint;
        this.master = master;
        this.remote = remote;
    }

    /** The id of the server: its address, canonical. */
    @NonNull
    public String server() {
        return server;
    }

    /** The key pinned for this server; empty before the first opening of a server visited without it. */
    @NonNull
    public String fingerprint() {
        return pinned;
    }

    /** The account's id on that server; {@code null} before an opening. */
    @Nullable
    public String idUser() {
        return idUser;
    }

    /**
     * Runs {@code call} with the account's id there, opening the session first if needed; a session the server
     * refuses is opened again once.
     */
    @WorkerThread
    @NonNull
    public synchronized <T> result<T> call(@NonNull Function<String, result<T>> call) {
        if (idUser == null) {
            final String refused = open();
            if (refused != null) return result.failure(refused);
        }
        final result<T> answer = call.apply(idUser);
        if (answer == null || !serverResponse.REASON_SESSION.equals(answer.reason())) return safe(answer);
        // the server forgot the session: a new entry, then the call once more
        remote.forget();
        idUser = null;
        final String refused = open();
        if (refused != null) return result.failure(refused);
        return safe(call.apply(idUser));
    }

    /** Opens the session there now if none is open; the reason of a refusal, {@code null} when open. */
    @WorkerThread
    @Nullable
    public synchronized String ensureOpen() {
        return idUser != null ? null : open();
    }

    /**
     * Enters again with a fresh card from the master, the session open there kept until then: the public identity
     * changed on the master (HiF owner, 2026-12-08), the instance shows the new one at once. Nothing without a session
     * (the next opening carries it anyway); a refusal keeps the session as it was.
     *
     * @return the reason of a refusal, {@code null} when entered again or nothing to do
     */
    @WorkerThread
    @Nullable
    public synchronized String refresh() {
        if (idUser == null) return null;
        final String before = idUser;
        final String refused = open();
        if (refused != null) idUser = before;
        return refused;
    }

    /** The server dropped the session (its stream said so): the next call enters again. */
    public synchronized void lost() {
        if (idUser == null) return;
        idUser = null;
        remote.forget();
    }

    /** Closes the session there, if one is open. */
    @WorkerThread
    public synchronized void close() {
        if (idUser == null) return;
        idUser = null;
        remote.close();
    }

    /** Opens a session there; the reason of a refusal, {@code null} when open. */
    @Nullable
    private String open() {
        final result<serverCard> card = remote.card();
        if (card == null || !card.successful() || card.value() == null) return reason(card);
        final serverCard read = card.value();
        if (!origin.same(read.origin(), server)) return WRONG_SERVER;
        if (!read.hasKey()) return CrossingFlow.NO_KEY;
        if (!pinned.isEmpty() && !sameKey(pinned, read.fingerprint())) return KEY_CHANGED;
        final result<List<String>> bundle = master.ticket(read.origin(), read.major());
        if (bundle == null || !bundle.successful() || bundle.value() == null) return reason(bundle);
        final result<identityEntry> entry = remote.enter(bundle.value());
        if (entry == null || !entry.successful() || entry.value() == null) return reason(entry);
        if (pinned.isEmpty()) pinned = read.fingerprint();
        idUser = entry.value().idUser();
        return null;
    }

    /** Two writings of one fingerprint: spaces and case do not count. */
    static boolean sameKey(@Nullable String a, @Nullable String b) {
        return a != null && b != null && normal(a).equals(normal(b));
    }

    @NonNull
    private static String normal(@NonNull String fingerprint) {
        return fingerprint.replaceAll("\\s+", "").toUpperCase(java.util.Locale.ROOT);
    }

    @NonNull
    private static <T> result<T> safe(@Nullable result<T> answer) {
        return answer == null ? result.failure(serverResponse.REASON_UNREADABLE) : answer;
    }

    @NonNull
    private static String reason(@Nullable result<?> answer) {
        return answer == null || answer.reason() == null ? serverResponse.REASON_UNREADABLE : answer.reason();
    }
}
