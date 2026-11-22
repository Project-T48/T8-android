package com.project_t48.t8.identity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.projectt48.T7.records.migrationExport;
import com.projectt48.T7.records.result;

import java.util.List;
import java.util.function.Function;

/**
 * The normal migration carried by T8 (HiF IDENTITY.md §5.4; owner, 2026-11-16): the six steps of the pages
 * {@code /change-server/leave} and {@code /change-server/arrive}, the documents going from one server to the other
 * through the phone instead of files, and the one-time code passed by T8 itself.
 *
 * <ol>
 *   <li>{@link Step#IDENTITY}: the old master gives the identity file;</li>
 *   <li>{@link Step#TOKEN}: the new server checks it and gives its token;</li>
 *   <li>{@link Step#EXPORT}: the old master checks the password and gives the export and its code;</li>
 *   <li>{@link Step#RECEIPT}: the new server creates the account with the new password and gives its receipt;</li>
 *   <li>{@link Step#MOVE}: the old master signs the move, becomes a secondary and closes its sessions;</li>
 *   <li>{@link Step#COMPLETE}: the new server takes the move and becomes the master.</li>
 * </ol>
 *
 * <p>Nothing is final before step 5: a failure there leaves the old master as it was, and the next attempt starts
 * again from step 1 (each server replaces its migration in progress). From step 5 the old master has let go: the move
 * is kept ({@link MoveStore}) before anything else, and only step 6 is attempted until the new server takes it.
 */
public final class MigrationFlow {

    public enum Step {IDENTITY, TOKEN, EXPORT, RECEIPT, MOVE, COMPLETE}

    /** The current master, through this phone's session. */
    public interface OldMaster {
        result<List<String>> leaveIdentity();

        /** @param otp the six-digit code of an account with a second factor, {@code null} without one */
        result<migrationExport> leave(List<String> token, String password, @Nullable String otp);

        result<List<String>> depart(List<String> receipt);

        /**
         * Step 5 asked again without a session (HiF IDENTITY.md §5.7): once it signed the move the old master erased
         * the account, so when its answer was lost on the way the same receipt gives the same move.
         */
        result<List<String>> departed(List<String> receipt);
    }

    /** The new server, without session. */
    public interface NewServer {
        result<List<String>> arrive(List<String> identityFile);

        result<List<String>> receive(List<String> export, String code, String password);

        result<String> complete(List<String> move);
    }

    /** Where the signed move waits for the new server. */
    public interface MoveStore {
        @Nullable
        PendingMove pending();

        void keep(@NonNull PendingMove move);

        void clear();
    }

    /** What the screen follows. */
    public interface Progress {
        void step(@NonNull Step step);

        void failed(@NonNull Step step, @Nullable String reason);

        /** The new server is the account's master; {@code server} is its address. */
        void done(@NonNull String server);
    }

    private final OldMaster oldMaster;
    private final Function<String, NewServer> servers;
    private final MoveStore store;

    public MigrationFlow(@NonNull OldMaster oldMaster, @NonNull Function<String, NewServer> servers,
                         @NonNull MoveStore store) {
        this.oldMaster = oldMaster;
        this.servers = servers;
        this.store = store;
    }

    /** A move kept from an earlier attempt, if any: then only the last step is left, to that server. */
    @Nullable
    public PendingMove pending() {
        final PendingMove move = store.pending();
        return move != null && move.complete() ? move : null;
    }

    /**
     * Runs the migration to {@code newServer}; blocks. With a move already kept, only finishes that one (whatever
     * {@code newServer} says: the old master already let the account go to that server).
     */
    @WorkerThread
    public void run(@NonNull String newServer, @NonNull String password, @NonNull String newPassword,
                    @NonNull Progress progress) {
        run(newServer, password, null, newPassword, progress);
    }

    /** The same, with the second-factor code of an account that has one (asked again by HiF at step 3). */
    @WorkerThread
    public void run(@NonNull String newServer, @NonNull String password, @Nullable String otp, @NonNull String newPassword,
                    @NonNull Progress progress) {
        final PendingMove kept = pending();
        if (kept != null) {
            finish(kept, progress);
            return;
        }
        final NewServer target = servers.apply(newServer);

        progress.step(Step.IDENTITY);
        final result<List<String>> identityFile = oldMaster.leaveIdentity();
        if (!succeeded(identityFile)) {
            progress.failed(Step.IDENTITY, identityFile.reason());
            return;
        }
        progress.step(Step.TOKEN);
        final result<List<String>> token = target.arrive(identityFile.value());
        if (!succeeded(token)) {
            progress.failed(Step.TOKEN, token.reason());
            return;
        }
        progress.step(Step.EXPORT);
        final result<migrationExport> export = oldMaster.leave(token.value(), password, otp);
        if (!succeeded(export)) {
            progress.failed(Step.EXPORT, export.reason());
            return;
        }
        progress.step(Step.RECEIPT);
        final result<List<String>> receipt = target.receive(export.value().documents(), export.value().code(), newPassword);
        if (!succeeded(receipt)) {
            progress.failed(Step.RECEIPT, receipt.reason());
            return;
        }
        progress.step(Step.MOVE);
        result<List<String>> move = oldMaster.depart(receipt.value());
        if (!succeeded(move)) {
            // the move may well be signed and its answer lost: the old master erased the account, the receipt asks
            final result<List<String>> again = oldMaster.departed(receipt.value());
            if (succeeded(again)) {
                move = again;
            } else {
                progress.failed(Step.MOVE, move.reason());
                return;
            }
        }
        final PendingMove signed = new PendingMove(newServer, move.value());
        // the old master let go: the move is kept before the new server is asked to take it
        store.keep(signed);
        finish(signed, progress);
    }

    /** Step 6 only: the kept move to its server. */
    @WorkerThread
    public void finish(@NonNull PendingMove move, @NonNull Progress progress) {
        progress.step(Step.COMPLETE);
        final result<String> taken = servers.apply(move.server()).complete(move.documents());
        if (!succeeded(taken)) {
            // kept: the next attempt (this screen, or the next start of T8) carries it again
            progress.failed(Step.COMPLETE, taken.reason());
            return;
        }
        store.clear();
        progress.done(move.server());
    }

    private static boolean succeeded(@Nullable result<?> answer) {
        return answer != null && answer.successful() && answer.value() != null;
    }
}
