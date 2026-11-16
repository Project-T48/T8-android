package com.project_t48.t8.client;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityFirst;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * HiF refuses this version of T8 (HiF APRES-TESTS.md §13, owner 2026-11-16: the minimum version only goes up). HiF
 * says it by {@code 426 obsolete} on a call, or by closing the stream with {@code 4426 obsolete}; T7 tells it once
 * ({@code obsolete.listener}).
 *
 * <p>T8 then starts again from its first screen, once: the startup sequence reads the versions of HiF (a call HiF
 * keeps open to every version), sees it is too old and shows the update screen instead of loading the rest.
 */
public final class ServerVersion {

    private static final AtomicBoolean RESTARTED = new AtomicBoolean();

    private ServerVersion() {
    }

    /** The listener plugged on T7, called from the thread of the call or of the stream. */
    static void refused(int minimum) {
        obsolete();
    }

    /** Shows the update screen, once for the life of the process. */
    public static void obsolete() {
        if (!firstTime(RESTARTED)) return;
        final Handler handler = T8Context.getHandler();
        final Context context = T8Context.getAppContext();
        if (handler == null || context == null) return;
        handler.post(() -> context.startActivity(new Intent(context, activityFirst.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)));
    }

    /** True the first time only. */
    static boolean firstTime(AtomicBoolean done) {
        return done.compareAndSet(false, true);
    }
}
