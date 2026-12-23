package com.project_t48.t8.client;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.util.Log;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.alerts.AppAlertInbox;
import com.project_t48.t8.outbox.AppOutbox;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.service.serviceStartWebSocket;
import com.project_t48.t8.webSocket.webSocketHiF;

/**
 * What T8 does when the account enters or leaves the Underground, the 13th circle (HiF UNDERGROUND.md §6.3): nothing it
 * holds of one side exists on the other. The stream closes, the groups, the messages and the keys are forgotten, and the
 * start runs again, which reads everything on the new side. The account stays signed in.
 *
 * <p>T7 tells it once per change ({@code clientT7.underground()}), even to a phone that was away when it happened.
 */
public final class UndergroundMove {

    private static final String TAG = "T8Underground";

    /** The start must run again before anything is shown: a screen in the background could not be replaced. */
    private static volatile boolean pending;
    /** The account just came out, to be said once on the main screen; its entry is said by its tier. */
    private static volatile boolean cameOut;

    private UndergroundMove() {
    }

    /** The account of the main server changed sides; from any thread. */
    public static void moved(@NonNull Context context, boolean inside) {
        Log.i(TAG, inside ? "entrée dans l'Underground" : "sortie de l'Underground");
        pending = true;
        cameOut = !inside;
        // the other instances learn it now, from the new card: the tier follows the account everywhere (HiF
        // UNDERGROUND.md §6.7, owner 2026-12-23); at the exit they already know the end
        if (inside) com.project_t48.t8.instances.AppInstances.publicIdentityChanged();
        final Handler handler = T8Context.getHandler();
        final Context app = context.getApplicationContext();
        if (handler != null) handler.post(() -> start(app));
    }

    @MainThread
    private static void start(@NonNull Context app) {
        webSocketHiF.stop();
        T8Context.session().clear();
        AccountDataPurge.contents(app);
        // both keep what they last read of their file in memory: a text waiting must not leave on the other side
        AppOutbox.get().refresh();
        AppAlertInbox.get().refresh();
        app.stopService(new Intent(app, serviceGroup.class));
        app.stopService(new Intent(app, serviceStartWebSocket.class));
        open(app);
    }

    private static void open(@NonNull Context context) {
        context.startActivity(new Intent(context, activityFirst.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    /** The first screen shows: the start runs on the new side. */
    public static void started() {
        pending = false;
    }

    /** The main screen comes back in front: replaced now if the system refused it while T8 was away. */
    public static void resume(@NonNull Activity screen) {
        if (pending) open(screen);
    }

    /** Did the account just come out? True once. */
    public static boolean takeCameOut() {
        final boolean told = cameOut;
        cameOut = false;
        return told;
    }
}
