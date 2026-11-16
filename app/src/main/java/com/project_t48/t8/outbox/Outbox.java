package com.project_t48.t8.outbox;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

/**
 * The offline send queue (owner, 2026-11-16): a text written while HiF cannot record it is kept, encrypted on the
 * phone, and sent again — when the groups come back on the stream, when another text leaves in the same group, or
 * when the person asks. It is lost only if HiF refuses it for good (said on screen) or the account logs out.
 *
 * <p>Each text keeps its id and date: sending it again after a lost answer records the same message once (HiF
 * {@code MessageRecord}). A group's texts leave one after the other, in the order they were written; the first that
 * must wait stops its group, not the others. Everything that reads or writes the file, or calls HiF, runs on
 * {@code worker} (one thread); listeners are called on {@code main}. Android is reached only through the
 * interfaces, wired by {@link AppOutbox}.
 */
public final class Outbox {

    /** What a screen learns: the count changed, or a text was refused for good. Called on the main thread. */
    public interface Listener {
        void onOutboxChanged();

        void onRefused(@NonNull String idGroup, @Nullable String reason);
    }

    /** The encrypted file of the account. */
    public interface Store {
        @Nullable
        List<PendingText> load();

        /** An empty list removes the file. */
        void save(@NonNull List<PendingText> texts);
    }

    /** HiF's answer to {@code insertMessage}. */
    public record Answer(boolean recorded, @Nullable String reason) {
    }

    /** Records a text on HiF; blocks (called on the worker). */
    public interface Sender {
        @NonNull
        Answer record(@NonNull PendingText text);
    }

    /** Relays a text on the stream; {@code false} when it cannot leave now. */
    public interface Relay {
        boolean relay(@NonNull PendingText text);
    }

    private final Store store;
    private final Sender sender;
    private final Relay relay;
    private final Supplier<String> currentUser;
    private final Executor worker;
    private final Executor main;
    private final Object lock = new Object();
    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
    /** The file as last read or written: what the screen counts, without touching the disk. */
    private volatile List<PendingText> snapshot = Collections.emptyList();

    public Outbox(@NonNull Store store, @NonNull Sender sender, @NonNull Relay relay,
                  @NonNull Supplier<String> currentUser, @NonNull Executor worker, @NonNull Executor main) {
        this.store = store;
        this.sender = sender;
        this.relay = relay;
        this.currentUser = currentUser;
        this.worker = worker;
        this.main = main;
    }

    public void addListener(@NonNull Listener listener) {
        listeners.addIfAbsent(listener);
    }

    public void removeListener(@NonNull Listener listener) {
        listeners.remove(listener);
    }

    /** Reads the file again (a screen opens) and tells the listeners. */
    public void refresh() {
        worker.execute(() -> {
            synchronized (lock) {
                load();
            }
            changed();
        });
    }

    /** Keeps the text, then sends the group's texts in order, this one last. */
    public void send(@NonNull PendingText text) {
        worker.execute(() -> {
            synchronized (lock) {
                final OutboxQueue queue = load();
                queue.add(text);
                save(queue);
            }
            changed();
            drain(text.idGroup());
        });
    }

    /** Sends every group's texts (the groups are back on the stream). */
    public void flushAll() {
        worker.execute(() -> {
            final String user = currentUser.get();
            if (user == null) return;
            final List<String> groups;
            synchronized (lock) {
                groups = load().groups(user);
            }
            for (String idGroup : groups) drain(idGroup);
        });
    }

    /** Sends the group's texts now (asked by the person). */
    public void retry(@NonNull String idGroup) {
        worker.execute(() -> drain(idGroup));
    }

    /** Gives up the group's texts (asked by the person). */
    public void discard(@NonNull String idGroup) {
        worker.execute(() -> {
            final String user = currentUser.get();
            if (user == null) return;
            synchronized (lock) {
                final OutboxQueue queue = load();
                if (queue.removeGroup(idGroup, user) > 0) save(queue);
            }
            changed();
        });
    }

    /** How many texts of the account wait in the group (from the last reading: no disk access). */
    public int pending(@Nullable String idGroup) {
        return OutboxQueue.count(snapshot, idGroup, currentUser.get());
    }

    /** The words of the texts of the account waiting in the group, oldest first. */
    @NonNull
    public List<String> pendingWords(@Nullable String idGroup) {
        return OutboxQueue.words(snapshot, idGroup, currentUser.get());
    }

    /** On the worker: sends the group's texts one by one until none is left or one must wait. */
    private void drain(@NonNull String idGroup) {
        final String user = currentUser.get();
        // nobody logged in: nothing can be sent, and the logout erased the file
        if (user == null) return;
        // a text whose removal could not be written comes back first: it is not sent twice in one round
        final Set<String> done = new HashSet<>();
        while (true) {
            final PendingText next;
            synchronized (lock) {
                final OutboxQueue queue = load();
                if (queue.keepOnly(user)) save(queue);
                next = queue.next(idGroup, user);
            }
            if (next == null || !done.add(next.idMessage())) return;

            final Answer answer = sender.record(next);
            final OutboxRule.Outcome outcome = OutboxRule.of(answer.recorded(), answer.reason());
            // the first that must wait stops the group: a newer text does not pass an older one
            if (outcome == OutboxRule.Outcome.WAIT) return;

            synchronized (lock) {
                final OutboxQueue queue = load();
                if (queue.remove(next.idMessage())) save(queue);
            }
            // the members connected see it now, if they did not when it was written
            if (outcome == OutboxRule.Outcome.SENT && !next.relayed()) relay.relay(next);
            changed();
            if (outcome == OutboxRule.Outcome.REFUSED) refused(next.idGroup(), answer.reason());
        }
    }

    /** Reads the file; what it holds becomes what the screen counts. */
    @NonNull
    private OutboxQueue load() {
        final OutboxQueue queue = new OutboxQueue(store.load());
        snapshot = queue.entries();
        return queue;
    }

    private void save(@NonNull OutboxQueue queue) {
        final List<PendingText> entries = queue.entries();
        store.save(entries);
        snapshot = entries;
    }

    private void changed() {
        main.execute(() -> {
            for (Listener listener : listeners) listener.onOutboxChanged();
        });
    }

    private void refused(@NonNull String idGroup, @Nullable String reason) {
        main.execute(() -> {
            for (Listener listener : listeners) listener.onRefused(idGroup, reason);
        });
    }
}
