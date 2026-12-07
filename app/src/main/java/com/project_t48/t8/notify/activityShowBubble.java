package com.project_t48.t8.notify;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.webSocket.webSocketHiF;

/**
 * « Afficher la bulle » of the permanent notification (owner, 2026-12-07: « afficher la bulle dans la notification
 * Android ne fonctionne pas »). The button sent a broadcast that only laid the head again when it was hidden: with the
 * head already on screen nothing happened, and the shade stayed down over it. An activity is what a notification
 * button may start that also folds the shade: this one has no window of its own, asks the bubble to open and ends at
 * once, in its own task, so the application under the bubble stays in front. Logcat {@value Channels#TAG}.
 */
public class activityShowBubble extends Activity {

    @NonNull
    public static Intent intent(@NonNull Context context) {
        return new Intent(context, activityShowBubble.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_NO_ANIMATION | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final Context application = T8Context.getAppContext();
        if (fonctionProtectedUser.isMyServiceRunning(serviceGroup.class, application)
                && webSocketHiF.interfaceMessageGroup != null) {
            Log.i(Channels.TAG, "« Afficher la bulle » : la bulle s'ouvre");
            webSocketHiF.interfaceMessageGroup.displayBubble();
        } else {
            // the bubble stopped between the notification and the touch: its service starts again, as « Ouvrir la bulle »
            Log.i(Channels.TAG, "« Afficher la bulle » sans bulle : son service repart");
            try {
                ContextCompat.startForegroundService(application, new Intent(application, serviceGroup.class)
                        .putExtra(PresenceNotice.EXTRA_FROM_NOTICE, true));
            } catch (RuntimeException refused) {
                Log.w(Channels.TAG, "« Afficher la bulle » : service de la bulle refusé : " + refused);
            }
        }
        finish();
    }
}
