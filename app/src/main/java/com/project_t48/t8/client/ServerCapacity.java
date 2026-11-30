package com.project_t48.t8.client;

import android.content.Context;
import android.os.Handler;

import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.projectt48.T7.api.capacity;

/**
 * The HiF refused the stream for its capacity (HiF 2.0.0-beta-35, owner 2026-11-14): full — one of its limits is
 * reached: accounts, connections or disk — or overloaded right now, or unable to measure itself. The user reads it in a
 * short message, at most once every few minutes: nothing is to be done, T8 tries again by itself
 * ({@code reconnection.refusedForNow}).
 */
public final class ServerCapacity {

    /** At most one message every five minutes, whatever the number of tries. */
    static final long QUIET_MILLIS = 5 * 60_000L;

    private static volatile long lastTold;

    private ServerCapacity() {
    }

    /** Called from the stream's thread: the message goes to the display thread. */
    public static void refused(@Nullable String reason) {
        final long now = System.currentTimeMillis();
        if (!tellAgain(now, lastTold)) return;
        lastTold = now;
        final Handler handler = T8Context.getHandler();
        final Context context = T8Context.getAppContext();
        if (handler == null || context == null) return;
        final boolean busy = capacity.BUSY.equals(reason);
        handler.post(() -> fonctionSnackBarService.make(context, busy
                ? context.getString(R.string.server_busy) : context.getString(R.string.server_full_stream),
                Snackbar.LENGTH_LONG).show());
    }

    /** Is it time to tell again? */
    static boolean tellAgain(long now, long last) {
        return last == 0 || now - last >= QUIET_MILLIS || now < last;
    }
}
