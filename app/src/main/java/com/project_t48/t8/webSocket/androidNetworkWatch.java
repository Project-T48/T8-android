package com.project_t48.t8.webSocket;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.projectt48.T7.part.reconnection;

/**
 * Le retour du réseau, vu par Android, pour le rythme de reconnexion de T7 ({@link reconnection}) : la liaison
 * perdue puis revenue, ou changée (Wi-Fi vers 4G). Surveillé seulement pendant une perte du flux.
 *
 * <p>C'est ce qui restait d'Android dans l'ancien {@code streamReconnector} de T8 ; les délais, le nombre de
 * tentatives et la remise à zéro sont maintenant dans T7.
 */
final class androidNetworkWatch implements reconnection.networkWatch {

    private static final String TAG = "androidNetworkWatch";

    private final Object lock = new Object();
    @Nullable
    private ConnectivityManager.NetworkCallback callback;
    @Nullable
    private Network known;
    private boolean networkLost = false;

    @Override
    public void start(@NonNull Runnable networkBack) {
        final ConnectivityManager manager = manager();
        if (manager == null) return;

        final ConnectivityManager.NetworkCallback created = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                // à l'inscription, le système rappelle le réseau déjà là : ce n'est pas un retour. Seul compte un
                // réseau revenu après avoir été perdu, ou un autre réseau que celui connu.
                final boolean back;
                synchronized (lock) {
                    back = networkLost || (known != null && !network.equals(known));
                    known = network;
                    networkLost = false;
                }
                if (back) networkBack.run();
            }

            @Override
            public void onLost(@NonNull Network network) {
                synchronized (lock) {
                    networkLost = true;
                }
            }
        };
        synchronized (lock) {
            if (callback != null) return;
            known = null;
            networkLost = false;
            callback = created;
        }
        try {
            manager.registerDefaultNetworkCallback(created);
        } catch (RuntimeException e) {
            synchronized (lock) {
                callback = null;
            }
            Log.w(TAG, "surveillance du réseau impossible : " + e);
        }
    }

    @Override
    public void stop() {
        final ConnectivityManager.NetworkCallback registered;
        synchronized (lock) {
            registered = callback;
            callback = null;
        }
        if (registered == null) return;
        final ConnectivityManager manager = manager();
        if (manager == null) return;
        try {
            manager.unregisterNetworkCallback(registered);
        } catch (RuntimeException ignored) {
            // déjà retiré
        }
    }

    @Nullable
    private static ConnectivityManager manager() {
        final Context context = T8Context.getAppContext();
        return context != null ? (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE) : null;
    }
}
