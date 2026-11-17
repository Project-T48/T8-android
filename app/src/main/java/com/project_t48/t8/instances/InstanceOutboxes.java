package com.project_t48.t8.instances;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.outbox.Outbox;
import com.project_t48.t8.outbox.PendingText;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * One offline send queue per other instance (HiF DISCUSSION.md phase 2, owner, 2026-11-17): a text that instance has
 * not recorded yet stays on the phone, encrypted and erased at logout like the main server's queue, and leaves again
 * in order, by itself. All the queues share one file, the texts filed under the instance's canonical address.
 *
 * <p>A queue sends only while the account's session there is known (the view opened it): after a restart, the texts
 * wait until the instance is shown again.
 */
public final class InstanceOutboxes {

    private static final Map<String, Outbox> QUEUES = new ConcurrentHashMap<>();
    private static final Object FILE = new Object();
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8-instance-outbox");
        thread.setDaemon(true);
        return thread;
    });

    private InstanceOutboxes() {
    }

    /** The queue of {@code server}. */
    @NonNull
    public static Outbox of(@NonNull String server) {
        final String id = InstanceKey.server(server);
        return QUEUES.computeIfAbsent(id, InstanceOutboxes::build);
    }

    /** Forgets the queues in memory (the account signs out; its file is erased with the account's data). */
    public static void clear() {
        QUEUES.clear();
    }

    @NonNull
    private static Outbox build(@NonNull String id) {
        return new Outbox(new Outbox.Store() {
            @Nullable
            @Override
            public List<PendingText> load() {
                synchronized (FILE) {
                    return textsOf(fonctionUserPreferences.getInstanceOutbox(), id);
                }
            }

            @Override
            public void save(@NonNull List<PendingText> texts) {
                synchronized (FILE) {
                    fonctionUserPreferences.setInstanceOutbox(
                            withTexts(fonctionUserPreferences.getInstanceOutbox(), id, texts));
                }
            }
        }, text -> {
            final result<String> answer = AppInstances.callNow(id, (client, idUser) ->
                    client.messages().send(text.idGroup(), text.idUser(), text.idMessage(), text.text(), false,
                            text.date()));
            return new Outbox.Answer(answer.successful() && answer.value() != null, answer.reason());
        }, text -> InstanceStreams.relay(id, text.idGroup(), text.idUser(), text.idMessage(), text.text(), text.date()),
                () -> {
                    final AppInstances.Entry entry = AppInstances.existing(id);
                    return entry == null ? null : entry.link().idUser();
                }, WORKER, command -> T8Context.getHandler().post(command));
    }

    /** The texts of {@code id} in the file; {@code null} without any. Pure. */
    @Nullable
    static List<PendingText> textsOf(@Nullable Map<String, ArrayList<PendingText>> file, @NonNull String id) {
        if (file == null) return null;
        final ArrayList<PendingText> texts = file.get(id);
        return texts == null ? null : new ArrayList<>(texts);
    }

    /** The file with the texts of {@code id} replaced; an instance without text is left out. Pure. */
    @NonNull
    static Map<String, ArrayList<PendingText>> withTexts(@Nullable Map<String, ArrayList<PendingText>> file,
                                                        @NonNull String id, @NonNull List<PendingText> texts) {
        final Map<String, ArrayList<PendingText>> next = file == null ? new HashMap<>() : new HashMap<>(file);
        if (texts.isEmpty()) next.remove(id);
        else next.put(id, new ArrayList<>(texts));
        return next;
    }
}
