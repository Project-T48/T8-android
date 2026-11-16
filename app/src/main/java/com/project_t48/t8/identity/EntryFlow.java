package com.project_t48.t8.identity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.projectt48.T7.records.identityEntry;
import com.projectt48.T7.records.identityHeld;
import com.projectt48.T7.records.result;
import com.projectt48.T7.records.serverCard;

import java.util.List;
import java.util.function.Function;

/**
 * Entering a secondary server from T8 (HiF IDENTITY.md §5.2; owner, 2026-11-16): a visit, one server after the other,
 * nothing left open. The account stays on its master; T8 shows what the other server holds for it.
 *
 * <ol>
 *   <li>{@link Step#CHECK}: the account works on this server and this server is its master;</li>
 *   <li>{@link Step#CARD}: the other server answers and gives its public address and its key;</li>
 *   <li>{@link Step#TICKET}: the master gives the entry bundle for that address (one minute, one use);</li>
 *   <li>{@link Step#ENTER}: the other server checks it and opens a session, held in memory only;</li>
 *   <li>{@link Step#READ}: the account's points there (a failure leaves them unknown, the visit still counts);</li>
 *   <li>{@link Step#CLOSE}: the session there is closed (a failure leaves it to die by itself).</li>
 * </ol>
 *
 * <p>Before this, T8 would have had to keep two sessions at once (the master's, to ask for a new ticket, and the
 * secondary's); a visit needs neither: each one asks a fresh ticket and leaves nothing behind.
 */
public final class EntryFlow {

    public enum Step {CHECK, CARD, TICKET, ENTER, READ, CLOSE}

    /** Refused before any call to the master: the other server's card has no key, it cannot take an identity. */
    public static final String NO_KEY = "noKey";
    /** Refused: the other server has no public address yet (its identity setting is missing). */
    public static final String NO_ORIGIN = "identity";
    /** Refused: the other server is the one this phone is on. */
    public static final String SELF = "self";

    /** The account's master, through this phone's session. */
    public interface Master {
        result<identityHeld> held();

        /**
         * @param major the major version of the other server, read on its card: the master never shares the identity
         *              with another major version (owner, 2026-11-16)
         */
        result<List<String>> ticket(String aud, int major);

        /** The address of this server, to refuse a visit to itself. */
        @NonNull
        String address();
    }

    /** The other server, through a client of its own whose session lives in memory for this visit only. */
    public interface Secondary {
        result<serverCard> card();

        result<identityEntry> enter(List<String> bundle);

        result<Double> points(String idUser);

        /** Closes the session the entry opened. */
        result<Boolean> close();
    }

    /** What the screen follows. */
    public interface Progress {
        void step(@NonNull Step step);

        void failed(@NonNull Step step, @Nullable String reason);

        void done(@NonNull Visit visit);
    }

    /**
     * What the visit saw.
     *
     * @param server      the other server's public address
     * @param fingerprint its key, as the user reads it
     * @param entry       what it holds for the identity (circle received, master, version, unverified)
     * @param points      the account's points there; {@code null} when they could not be read
     */
    public record Visit(@NonNull String server, @NonNull String fingerprint, @NonNull identityEntry entry,
                        @Nullable Double points) {
    }

    private final Master master;
    private final Function<String, Secondary> servers;
    /** The authority of an address (« hôte[:port] »), to compare two ways of writing it. */
    private final Function<String, String> authority;

    public EntryFlow(@NonNull Master master, @NonNull Function<String, Secondary> servers,
                     @NonNull Function<String, String> authority) {
        this.master = master;
        this.servers = servers;
        this.authority = authority;
    }

    /** Visits {@code server} (an address already checked); blocks. */
    @WorkerThread
    public void run(@NonNull String server, @NonNull Progress progress) {
        progress.step(Step.CHECK);
        final result<identityHeld> held = master.held();
        if (!succeeded(held)) {
            progress.failed(Step.CHECK, held.reason());
            return;
        }

        progress.step(Step.CARD);
        final Secondary secondary = servers.apply(server);
        final result<serverCard> card = secondary.card();
        if (!succeeded(card)) {
            progress.failed(Step.CARD, card.reason());
            return;
        }
        final String origin = card.value().origin();
        if (origin == null || origin.isBlank()) {
            progress.failed(Step.CARD, NO_ORIGIN);
            return;
        }
        if (!card.value().hasKey()) {
            progress.failed(Step.CARD, NO_KEY);
            return;
        }
        // the address the other server gives itself: the ticket names it, and it refuses any other
        if (sameServer(origin, master.address()) || sameServer(server, master.address())) {
            progress.failed(Step.CARD, SELF);
            return;
        }

        progress.step(Step.TICKET);
        final result<List<String>> bundle = master.ticket(origin, card.value().major());
        if (!succeeded(bundle)) {
            progress.failed(Step.TICKET, bundle.reason());
            return;
        }

        progress.step(Step.ENTER);
        final result<identityEntry> entry = secondary.enter(bundle.value());
        if (!succeeded(entry)) {
            progress.failed(Step.ENTER, entry.reason());
            return;
        }

        progress.step(Step.READ);
        final result<Double> points = secondary.points(entry.value().idUser());
        final Double read = succeeded(points) ? points.value() : null;

        // nothing stays open: the session there ends with the visit
        progress.step(Step.CLOSE);
        secondary.close();

        progress.done(new Visit(origin, card.value().fingerprint(), entry.value(), read));
    }

    private boolean sameServer(@NonNull String a, @NonNull String b) {
        final String first = authority.apply(a);
        return first != null && !first.isEmpty() && first.equalsIgnoreCase(authority.apply(b));
    }

    private static boolean succeeded(@Nullable result<?> answer) {
        return answer != null && answer.successful() && answer.value() != null;
    }
}
