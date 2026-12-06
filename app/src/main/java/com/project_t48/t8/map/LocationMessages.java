package com.project_t48.t8.map;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.InstanceContents;
import com.projectt48.T6.model.modelMessageLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import com.projectt48.T7.chat.TempleKey;

/**
 * Reads the location of a message from HiF (CARTE.md §4.1) off the main thread, and keeps it: a location never
 * changes. A message announced before its location is recorded answers {@code none}: asked again after 1, 2 then 4
 * seconds. The answer comes back on the main thread, with the reason of a failure.
 */
public final class LocationMessages {

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Map<String, modelMessageLocation> KEPT = new HashMap<>();

    private LocationMessages() {
    }

    /** Remembers the location the sender just recorded: its own line shows it at once. */
    public static void keep(@NonNull modelMessageLocation location) {
        keep("", location);
    }

    /** The same for a message of {@code server} ({@code ""}: the main server; two servers may share a message id). */
    public static void keep(@NonNull String server, @NonNull modelMessageLocation location) {
        synchronized (KEPT) {
            KEPT.put(TempleKey.of(server, location.getIdMessage()), location);
        }
    }

    /**
     * The location of this message, or {@code null} with the reason HiF gave; read on the server of the line's pane
     * ({@code chat.ChatServers.of(context)}: a favourite's message on that favourite, HiF DISCUSSION.md).
     */
    public static void load(@NonNull Context context, @NonNull String idMessage,
                            @NonNull BiConsumer<modelMessageLocation, String> then) {
        final com.project_t48.t8.chat.ChatServer server = com.project_t48.t8.chat.ChatServers.of(context);
        final String key = TempleKey.of(server.address(), idMessage);
        synchronized (KEPT) {
            final modelMessageLocation kept = KEPT.get(key);
            if (kept != null) {
                then.accept(kept, null);
                return;
            }
        }
        ask(context.getApplicationContext(), server, idMessage, then, 0);
    }

    private static void ask(@NonNull Context app, @NonNull com.project_t48.t8.chat.ChatServer server,
                            @NonNull String idMessage, @NonNull BiConsumer<modelMessageLocation, String> then,
                            int attempt) {
        server.callAs((client, idUser) -> client.maps().messageLocation(idUser, idMessage),
                new com.project_t48.t8.client.t8Call.onResult<>() {
                    @Override
                    public void onSuccess(modelMessageLocation location) {
                        if (location != null) keep(server.address(), location);
                        then.accept(location, null);
                    }

                    @Override
                    public void onFailure(@Nullable String reason) {
                        if (MessageLocationRules.retries(reason, attempt)) {
                            MAIN.postDelayed(() -> ask(app, server, idMessage, then, attempt + 1),
                                    MessageLocationRules.RETRIES_MS[attempt]);
                            return;
                        }
                        Log.w(InstanceContents.TAG, "localisation du message " + idMessage + " non lue sur "
                                + (server.address().isEmpty() ? "le serveur principal" : server.address()) + " : « "
                                + reason + " »" + (attempt > 0 ? " après " + attempt + " nouvel(s) essai(s)" : ""));
                        // the map switched off since the start: T8 stops offering it (BUGS-2026-12-01.md §2)
                        if (InstanceContents.REASON_DISABLED.equals(reason)) {
                            InstanceContents.mapRefused(app, server.address(), "selectMessageLocation");
                        }
                        then.accept(null, reason);
                    }
                });
    }
}
