package com.project_t48.t8.service;

import static com.project_t48.t8.webSocket.webSocketHiF.interfaceMessageGroup;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.webSocket.webSocketHiF;

/**
 * The type Notification recever.
 */
public class NotificationRecever extends BroadcastReceiver {

    /**
     * The constant ACTION_Stop_serviceStartWebSocket.
     */
    public static final String ACTION_Stop_serviceStartWebSocket = "ACTION_Stop_serviceStartWebSocket";
    /**
     * The constant ACTION_Stop_serviceGroup.
     */
    public static final String ACTION_Stop_serviceGroup = "ACTION_Stop_serviceGroup";
    public static final String ACTION_Display = "ACTION_Display";

    /**
     * The constant ACTION_Restart_serviceStartWebSocket.
     */
    public static final String ACTION_Restart_serviceStartWebSocket = "ACTION_Restart_serviceStartWebSocket";
    /**
     * On receive.
     *
     * @param context the context
     * @param intent  the intent
     */
    public void onReceive(@NonNull Context context, @NonNull Intent intent) {

        // un intent sans action n'a rien à demander
        final String action = intent.getAction();
        if (action == null) return;

        switch (action) {

            case ACTION_Stop_serviceStartWebSocket:
                // l'arrêt est voulu : aucune reconnexion ne doit le défaire
                webSocketHiF.stop();
                if (fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, T8Context.getAppContext()))
                    context.stopService(new Intent(T8Context.getAppContext(), serviceStartWebSocket.class));
                if (fonctionProtectedUser.isMyServiceRunning(serviceGroup.class, T8Context.getAppContext())) {
                    if (interfaceMessageGroup != null) {
                        interfaceMessageGroup.disconnectFromAllGroup();
                    }
                    T8Context.getAppContext().stopService(new Intent(T8Context.getAppContext(), serviceGroup.class));
                }
                break;
            case ACTION_Stop_serviceGroup:
                if (fonctionProtectedUser.isMyServiceRunning(serviceGroup.class, T8Context.getAppContext())) {
                    if (interfaceMessageGroup != null) {
                        interfaceMessageGroup.disconnectFromAllGroup();
                    }
                    T8Context.getAppContext().stopService(new Intent(T8Context.getAppContext(), serviceGroup.class));
                }
                break;
            case ACTION_Display:
                if (fonctionProtectedUser.isMyServiceRunning(serviceGroup.class, T8Context.getAppContext())) {
                    if (interfaceMessageGroup != null) {
                        interfaceMessageGroup.displayBubble();
                    }
                }
                break;
            case ACTION_Restart_serviceStartWebSocket:
                // « Réessayer » / « Relancer » of the permanent notification: as the pill (part 10), the service
                // starts again when it stopped, else the stream opens again; the bubble stays
                com.project_t48.t8.shell.ServiceStatePill.restartService("la notification permanente");
                break;
        }
    }
}
