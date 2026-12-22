package com.project_t48.t8.webSocket;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.projectt48.T7.net.Reconnection;

/**
 * The return of the network, seen by Android, for T7's reconnection rhythm ({@link Reconnection}): the link lost then
 * back, or changed (Wi-Fi to 4G). Only watched while the stream is lost.
 *
 * <p>It is what remained of Android in T8's old {@code streamReconnector}; the delays, the number of attempts and the
 * reset are now in T7.
 */
final class androidNetworkWatch implements Reconnection.NetworkWatch {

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
                // on registration, the system reports the network already there: this is not a return. Only a network
                // that came back after being lost counts, or a network other than the known one.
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
            // already removed
        }
    }

    @Nullable
    private static ConnectivityManager manager() {
        final Context context = T8Context.getAppContext();
        return context != null ? (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE) : null;
    }
}
