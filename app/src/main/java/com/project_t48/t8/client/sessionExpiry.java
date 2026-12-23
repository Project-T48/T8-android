package com.project_t48.t8.client;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityCreateConnectionCompte;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T7.records.serverResponse;

import java.util.concurrent.atomic.AtomicLong;

/**
 * What T8 does when the server no longer recognises the session.
 *
 * <p>A token expires at the latest thirty days after it was issued, or after a week without use. T7 then erases it
 * and returns the reason {@link serverResponse#REASON_SESSION}; T8 did not handle that reason: each following call
 * failed on a generic error, and only restarting the application led back to the login screen.
 *
 * <p>Here the real-time stream is closed — it relies on the same session — then the user is brought back to the
 * login, where a popup tells them why. The local profile is kept: they only have to sign in again. The chat session,
 * for its part, is emptied: the one who signs in may be another account, which must not find the first one's profiles
 * in memory.
 */
public final class sessionExpiry {

    /** Tells the login screen that it opens on a lost session. */
    public static final String EXTRA_SESSION_EXPIRED = "sessionExpired";

    /**
     * Calls in flight fail together when the session drops: a single return to the login for the whole burst.
     */
    private static final long BURST_MS = 10_000;

    private static final AtomicLong lastHandled = new AtomicLong(-BURST_MS);

    private sessionExpiry() {
    }

    /** The Temple no longer knows the session (T7's rule since phase 7 of HiF T8-VERS-T7.md). */
    public static boolean isSessionLost(@Nullable String reason) {
        return com.projectt48.T7.startup.Startup.sessionLost(reason);
    }

    /**
     * Closes the stream and brings back to the login screen. Without effect if a return has just taken place.
     */
    public static void handle(@NonNull Context context) {
        final long now = SystemClock.elapsedRealtime();
        final long last = lastHandled.get();
        if (now - last < BURST_MS || !lastHandled.compareAndSet(last, now)) return;

        webSocketHiF.stop();
        // excluded from the server: T7 keeps the session HiF refuses, it goes here (HiF UNDERGROUND.md §6.1)
        if (ExclusionNotice.text(context) != null) t8Client.get(context).accounts().logout();
        T8Context.session().clear();
        context.startActivity(new Intent(context, activityCreateConnectionCompte.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .putExtra(EXTRA_SESSION_EXPIRED, true));
    }
}
