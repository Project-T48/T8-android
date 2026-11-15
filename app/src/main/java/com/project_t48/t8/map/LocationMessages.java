package com.project_t48.t8.map;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelMessageLocation;
import com.projectt48.T7.records.result;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;

/**
 * Reads the location of a message from HiF (CARTE.md §4.1) off the main thread, and keeps it: a location never
 * changes. A message announced before its location is recorded answers {@code none}: asked again after 1, 2 then 4
 * seconds. The answer comes back on the main thread, with the reason of a failure.
 */
public final class LocationMessages {

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Map<String, modelMessageLocation> KEPT = new HashMap<>();

    private LocationMessages() {
    }

    /** Remembers the location the sender just recorded: its own line shows it at once. */
    public static void keep(@NonNull modelMessageLocation location) {
        synchronized (KEPT) {
            KEPT.put(location.getIdMessage(), location);
        }
    }

    /** The location of this message, or {@code null} with the reason HiF gave. */
    public static void load(@NonNull Context context, @NonNull String idMessage,
                            @NonNull BiConsumer<modelMessageLocation, String> then) {
        synchronized (KEPT) {
            final modelMessageLocation kept = KEPT.get(idMessage);
            if (kept != null) {
                then.accept(kept, null);
                return;
            }
        }
        final Context app = context.getApplicationContext();
        WORKER.execute(() -> ask(app, idMessage, then, 0));
    }

    private static void ask(@NonNull Context app, @NonNull String idMessage,
                            @NonNull BiConsumer<modelMessageLocation, String> then, int attempt) {
        result<modelMessageLocation> answer;
        try {
            answer = t8Client.get(app).maps().messageLocation(fonctionUserPreferences.getIdUserCurrent(), idMessage);
        } catch (RuntimeException unreachable) {
            answer = result.failure(null);
        }
        if (answer.successful()) {
            final modelMessageLocation location = answer.value();
            keep(location);
            MAIN.post(() -> then.accept(location, null));
            return;
        }
        final String reason = answer.reason();
        if (MessageLocationRules.retries(reason, attempt)) {
            MAIN.postDelayed(() -> WORKER.execute(() -> ask(app, idMessage, then, attempt + 1)),
                    MessageLocationRules.RETRIES_MS[attempt]);
            return;
        }
        MAIN.post(() -> then.accept(null, reason));
    }
}
