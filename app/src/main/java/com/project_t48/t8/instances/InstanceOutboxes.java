package com.project_t48.t8.instances;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.project_t48.t8.client.LogcatJournal;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T7.chat.Limbo;
import com.projectt48.T7.host.Store;
import com.projectt48.T7.records.result;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import com.projectt48.T7.chat.TempleKey;

/**
 * One offline send queue per other instance (HiF DISCUSSION.md phase 2, owner, 2026-11-17): a text that instance has
 * not recorded yet stays on the phone, encrypted and erased at logout like the main server's queue, and leaves again
 * in order, by itself. All the queues share one file, the texts filed under the instance's canonical address.
 *
 * <p>A queue sends only while the account's session there is known (the view opened it): after a restart, the texts
 * wait until the instance is shown again.
 */
public final class InstanceOutboxes {

    private static final Map<String, Limbo> QUEUES = new ConcurrentHashMap<>();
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
    public static Limbo of(@NonNull String server) {
        final String id = TempleKey.server(server);
        return QUEUES.computeIfAbsent(id, InstanceOutboxes::build);
    }

    /** Forgets the queues in memory (the account signs out; its file is erased with the account's data). */
    public static void clear() {
        QUEUES.clear();
    }

    @NonNull
    private static Limbo build(@NonNull String id) {
        return Limbo.create(sliceOf(id), new LogcatJournal(), text -> {
            final result<String> answer = AppInstances.callNow(id, (client, idUser) ->
                    client.messages().send(text.idGroup(), text.idUser(), text.idMessage(), text.text(),
                            java.util.List.of(), text.format(), text.date()));
            return new Limbo.Answer(answer.successful() && answer.value() != null, answer.reason());
        }, text -> InstanceStreams.relay(id, text.idGroup(), text.idUser(), text.idMessage(), text.text(), text.date(),
                text.format()),
                () -> {
                    final AppInstances.Entry entry = AppInstances.existing(id);
                    return entry == null ? null : entry.link().idUser();
                }, WORKER, command -> T8Context.getHandler().post(command));
    }

    /** The texts of {@code id} in the file; {@code null} without any. Pure. */
    /** The store of one instance: its part of the shared file, under T7's key. */
    @NonNull
    private static Store sliceOf(@NonNull String id) {
        return new Store() {
            @Nullable
            @Override
            public String read(@NonNull String key) {
                if (!Limbo.STORE_KEY.equals(key)) return null;
                synchronized (FILE) {
                    return textsOf(fonctionUserPreferences.readJson(enumRefKeyCommon.instanceOutbox), id);
                }
            }

            @Override
            public void write(@NonNull String key, @Nullable String value) {
                if (!Limbo.STORE_KEY.equals(key)) return;
                synchronized (FILE) {
                    fonctionUserPreferences.writeJson(enumRefKeyCommon.instanceOutbox,
                            withTexts(fonctionUserPreferences.readJson(enumRefKeyCommon.instanceOutbox), id, value));
                }
            }

            @NonNull
            @Override
            public Set<String> keys() {
                return read(Limbo.STORE_KEY) == null ? Set.of() : Set.of(Limbo.STORE_KEY);
            }
        };
    }

    /** The JSON of the instance's texts in the shared file, or {@code null}. */
    @Nullable
    static String textsOf(@Nullable String file, @NonNull String id) {
        final JsonObject all = objectOf(file);
        final JsonElement texts = all == null ? null : all.get(id);
        return texts == null || texts.isJsonNull() ? null : texts.toString();
    }

    /** The shared file with the instance's texts replaced ({@code null}: removed); {@code null} when empty. */
    @Nullable
    static String withTexts(@Nullable String file, @NonNull String id, @Nullable String texts) {
        final JsonObject read = objectOf(file);
        final JsonObject next = read == null ? new JsonObject() : read.deepCopy();
        if (texts == null) next.remove(id);
        else next.add(id, JsonParser.parseString(texts));
        return next.size() == 0 ? null : next.toString();
    }

    @Nullable
    private static JsonObject objectOf(@Nullable String file) {
        if (file == null) return null;
        try {
            final JsonElement root = JsonParser.parseString(file);
            return root.isJsonObject() ? root.getAsJsonObject() : null;
        } catch (RuntimeException unreadable) {
            return null;
        }
    }
}
