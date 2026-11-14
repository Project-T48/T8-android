package com.project_t48.t8.event;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The precise position, asked once, only when the user chooses it (HiF APRES-TESTS.md §1: position by the IP by
 * default, precise on the user's choice, each time). Android's location services only: no outside service. The
 * position is handed to the caller and kept nowhere.
 */
public final class PreciseLocation {

    /** How long to wait for a fix before giving up. */
    static final long TIMEOUT_MS = 20_000L;

    private PreciseLocation() {
    }

    /** Receives the position, or {@code null} (no permission, location off, no fix in time). */
    public interface Callback {
        void onLocation(@Nullable Location location);
    }

    /** Has the user allowed the precise position? */
    public static boolean granted(@NonNull Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** One current position, on the main thread. */
    @SuppressLint("MissingPermission")
    public static void current(@NonNull Context context, @NonNull Callback callback) {
        final LocationManager manager = context.getSystemService(LocationManager.class);
        if (manager == null || !granted(context)) {
            callback.onLocation(null);
            return;
        }
        final String provider = manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ? LocationManager.GPS_PROVIDER
                : manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER : null;
        if (provider == null) {
            callback.onLocation(null);
            return;
        }
        final CancellationSignal cancel = new CancellationSignal();
        final AtomicBoolean done = new AtomicBoolean();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (done.compareAndSet(false, true)) {
                cancel.cancel();
                callback.onLocation(null);
            }
        }, TIMEOUT_MS);
        LocationManagerCompat.getCurrentLocation(manager, provider, cancel, ContextCompat.getMainExecutor(context),
                location -> {
                    if (done.compareAndSet(false, true)) callback.onLocation(location);
                });
    }
}
