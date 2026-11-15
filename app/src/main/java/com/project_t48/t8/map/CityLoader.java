package com.project_t48.t8.map;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelCity;
import com.projectt48.T7.records.result;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Reads the city of a group or of an account from HiF (HiF CARTE.md §3) off the main thread, and keeps each answer a
 * few minutes: a card bound again while scrolling does not ask again. The answer comes back on the main thread; a
 * refusal or a failure gives {@code null} (nothing to show).
 */
public final class CityLoader {

    /** An answer is kept this long. */
    static final long KEPT_MS = 5 * 60_000L;

    private record Kept(@Nullable modelCity city, long at) {
    }

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Map<String, Kept> KEPT = new HashMap<>();

    private CityLoader() {
    }

    /** The city where this group was created, as this account may see it. */
    public static void group(@NonNull Context context, @NonNull String idGroup, @NonNull Consumer<modelCity> then) {
        load("g:" + idGroup, then, () -> t8Client.get(context.getApplicationContext()).maps()
                .groupCity(fonctionUserPreferences.getIdUserCurrent(), idGroup));
    }

    /** The city another account shares, as this account may see it. */
    public static void user(@NonNull Context context, @NonNull String idTarget, @NonNull Consumer<modelCity> then) {
        load("u:" + idTarget, then, () -> t8Client.get(context.getApplicationContext()).maps()
                .userCity(fonctionUserPreferences.getIdUserCurrent(), idTarget));
    }

    /** Forgets what was kept for this group (its city was removed). */
    public static void forgetGroup(@NonNull String idGroup) {
        synchronized (KEPT) {
            KEPT.remove("g:" + idGroup);
        }
    }

    private interface Call {
        result<modelCity> run();
    }

    private static void load(@NonNull String key, @NonNull Consumer<modelCity> then, @NonNull Call call) {
        final long now = System.currentTimeMillis();
        synchronized (KEPT) {
            final Kept kept = KEPT.get(key);
            if (kept != null && now - kept.at() < KEPT_MS) {
                then.accept(kept.city());
                return;
            }
        }
        WORKER.execute(() -> {
            modelCity city = null;
            try {
                final result<modelCity> answer = call.run();
                if (answer.successful()) city = answer.value();
            } catch (RuntimeException unreachable) {
                // nothing to show: the card stays without a city
            }
            final modelCity found = city;
            synchronized (KEPT) {
                KEPT.put(key, new Kept(found, System.currentTimeMillis()));
            }
            MAIN.post(() -> then.accept(found));
        });
    }
}
