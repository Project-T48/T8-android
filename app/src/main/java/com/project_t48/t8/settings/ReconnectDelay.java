package com.project_t48.t8.settings;

import android.util.Log;

import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T7.net.Reconnection;

/**
 * The wait between two tries to reach the server again once the stream is lost and the quick series of tries is over
 * (owner, 2026-12-06: « rajouter dans les settings le temps de tentative de reconnexion au websocket »). Kept in the
 * settings in seconds, handed to T7 ({@link Reconnection#slowRetry(long)}) when the application starts and each time it
 * changes; T7 reads it at each try.
 */
public final class ReconnectDelay {

    /** Logcat tag. */
    public static final String TAG = "T8Reconnect";

    /** What T7 waits until the setting is chosen: one minute. */
    public static final int DEFAULT_SECONDS = (int) (Reconnection.DEFAULT_SLOW_RETRY_MS / 1000);

    private ReconnectDelay() {
    }

    /** The wait the screen shows and T7 follows: the stored one, or one minute when nothing was chosen (0). */
    public static int effectiveSeconds(int stored) {
        return stored <= 0 ? DEFAULT_SECONDS : stored;
    }

    /** Hands the stored wait to T7. */
    public static void apply() {
        final long kept = Reconnection.slowRetry(effectiveSeconds(fonctionUserPreferences.getReconnectSeconds()) * 1000L);
        Log.i(TAG, "reconnexion au serveur : une tentative toutes les " + kept / 1000 + " s après la série rapide");
    }
}
