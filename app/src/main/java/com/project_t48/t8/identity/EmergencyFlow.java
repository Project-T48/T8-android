package com.project_t48.t8.identity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.projectt48.T7.part.meshDocument;
import com.projectt48.T7.records.emergencyOffer;
import com.projectt48.T7.records.result;

import java.util.List;
import java.util.function.Function;

/**
 * The emergency migration carried by T8 (HiF IDENTITY.md §5.7; owner, 2026-11-22: « clé d'appareil dans la fiche »):
 * the master cannot be reached, the device of this installation, listed by the last card the master gave, consents to
 * another server, which becomes the master.
 *
 * <ol>
 *   <li>{@link Step#OFFER}: the new server checks the identity file kept at the last login and gives what the device
 *       signs (its address and key);</li>
 *   <li>{@link Step#EMERGENCY}: the device consents, the account is created there with the copy of the account, the
 *       new server signs the emergency link and is the master.</li>
 * </ol>
 * What changed on the old master since the copy is lost, as are the points earned there. The old master is
 * remembered: when it answers again, T8 offers the return, the final copy or the deletion ({@link FormerFlow}).
 */
public final class EmergencyFlow {

    public enum Step {OFFER, EMERGENCY}

    /** What the phone keeps. */
    public interface Store {
        /** What the master gave at the last login by password, {@code null} if nothing. */
        @Nullable
        KeptIdentity kept();

        /** The device key of this installation, the one registered in the card. */
        @NonNull
        meshDocument.key device();

        /** The old master, to offer its choices when it answers again. */
        void former(@NonNull String server);
    }

    /** The server that will be the master, without session. */
    public interface NewServer {
        result<emergencyOffer> offer(List<String> kept);

        result<List<String>> emergency(List<String> kept, emergencyOffer offer, meshDocument.key device, @Nullable String copy,
                                       String email, String password, @Nullable String name);
    }

    public interface Progress {
        void step(@NonNull Step step);

        void failed(@NonNull Step step, @Nullable String reason);

        /** {@code server} is now the account's master. */
        void done(@NonNull String server);
    }

    /** No identity file kept: the master never gave one on this phone (or the account signed out since). */
    public static final String NO_KEPT = "noKept";

    private final Store store;
    private final Function<String, NewServer> servers;

    public EmergencyFlow(@NonNull Store store, @NonNull Function<String, NewServer> servers) {
        this.store = store;
        this.servers = servers;
    }

    /** Is an emergency possible from this phone (an identity file kept)? */
    public boolean possible() {
        final KeptIdentity kept = store.kept();
        return kept != null && kept.complete();
    }

    /** Runs the emergency towards {@code server}; blocks. */
    @WorkerThread
    public void run(@NonNull String server, @NonNull String email, @NonNull String password, @Nullable String name,
                    @NonNull Progress progress) {
        final KeptIdentity kept = store.kept();
        if (kept == null || !kept.complete()) {
            progress.failed(Step.OFFER, NO_KEPT);
            return;
        }
        final NewServer target = servers.apply(server);
        progress.step(Step.OFFER);
        final result<emergencyOffer> offer = target.offer(kept.file());
        if (!succeeded(offer)) {
            progress.failed(Step.OFFER, offer.reason());
            return;
        }
        progress.step(Step.EMERGENCY);
        final result<List<String>> file = target.emergency(kept.file(), offer.value(), store.device(), kept.copy(), email,
                password, name);
        if (!succeeded(file)) {
            progress.failed(Step.EMERGENCY, file.reason());
            return;
        }
        store.former(kept.master());
        progress.done(server);
    }

    private static boolean succeeded(@Nullable result<?> answer) {
        return answer != null && answer.successful() && answer.value() != null;
    }
}
