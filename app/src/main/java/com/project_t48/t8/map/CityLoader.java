package com.project_t48.t8.map;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.chat.ChatServer;
import com.project_t48.t8.chat.ChatServers;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.instances.InstanceKey;
import com.projectt48.T6.model.modelCity;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.result;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Consumer;

/**
 * Reads the city of a group or of an account from HiF (HiF CARTE.md §3) off the main thread, and keeps each answer a
 * few minutes: a card bound again while scrolling does not ask again. The answer comes back on the main thread; a
 * refusal or a failure gives {@code null} (nothing to show). It is read on the server of the card
 * ({@link ChatServers#of(Context)}: a favourite's group on that favourite, HiF DISCUSSION.md), and kept under that
 * server (two servers may give one id to two groups).
 */
public final class CityLoader {

    /** An answer is kept this long. */
    static final long KEPT_MS = 5 * 60_000L;

    private record Kept(@Nullable modelCity city, long at) {
    }

    private static final Map<String, Kept> KEPT = new HashMap<>();

    private CityLoader() {
    }

    /** The city where this group was created, as this account may see it. */
    public static void group(@NonNull Context context, @NonNull String idGroup, @NonNull Consumer<modelCity> then) {
        final ChatServer server = ChatServers.of(context);
        load(server, "g:" + InstanceKey.of(server.address(), idGroup), then,
                (client, idUser) -> client.maps().groupCity(idUser, idGroup));
    }

    /** The city another account shares, as this account may see it. */
    public static void user(@NonNull Context context, @NonNull String idTarget, @NonNull Consumer<modelCity> then) {
        final ChatServer server = ChatServers.of(context);
        load(server, "u:" + InstanceKey.of(server.address(), idTarget), then,
                (client, idUser) -> client.maps().userCity(idUser, idTarget));
    }

    /** Forgets what was kept for this group of {@code server} ({@code ""}: the main server; its city was removed). */
    public static void forgetGroup(@NonNull String server, @NonNull String idGroup) {
        synchronized (KEPT) {
            KEPT.remove("g:" + InstanceKey.of(server, idGroup));
        }
    }

    private static void load(@NonNull ChatServer server, @NonNull String key, @NonNull Consumer<modelCity> then,
                             @NonNull BiFunction<clientT7, String, result<modelCity>> call) {
        final long now = System.currentTimeMillis();
        synchronized (KEPT) {
            final Kept kept = KEPT.get(key);
            if (kept != null && now - kept.at() < KEPT_MS) {
                then.accept(kept.city());
                return;
            }
        }
        server.callAs(call, new t8Call.onResult<>() {
            @Override
            public void onSuccess(modelCity city) {
                answered(city);
            }

            @Override
            public void onFailure(@Nullable String reason) {
                // nothing to show: the card stays without a city
                answered(null);
            }

            private void answered(@Nullable modelCity city) {
                synchronized (KEPT) {
                    KEPT.put(key, new Kept(city, System.currentTimeMillis()));
                }
                then.accept(city);
            }
        });
    }
}
