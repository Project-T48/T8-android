package com.project_t48.t8.position;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.text.format.DateFormat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.event.PreciseLocation;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumPositionSharing;
import com.projectt48.T6.model.modelSharedPosition;
import com.projectt48.T7.records.result;

import java.util.Date;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Follows this phone's position for a group (HiF APRES-TESTS.md §1: followed for 15 minutes, 1 hour or 8 hours): a
 * foreground service, its notification always shown with « Arrêter », sends where the phone moved until the end, then
 * stops by itself. One group at a time: following another one stops the first. Nothing is written on the phone.
 */
public class PositionShareService extends Service {

    private static final String ACTION_START = "start";
    private static final String ACTION_STOP = "stop";
    private static final String EXTRA_GROUP = "idGroup";
    private static final String EXTRA_NAME = "groupName";
    private static final String EXTRA_MODE = "mode";
    private static final String CHANNEL = "positionShare";
    private static final int NOTIFICATION_ID = 0x7051;
    /** How often the phone may send where it is, and how far it must have moved. */
    static final long INTERVAL_MS = 30_000L;
    static final float DISTANCE_M = 20f;

    /** The group followed now, or {@code null}. */
    private static volatile String followed;
    private static volatile long followedUntil;

    private final ExecutorService sender = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable end = this::stopSharing;
    private LocationManager manager;
    private String idGroup;
    private enumPositionSharing mode;
    private long until;

    private final LocationListener moved = this::send;

    /** Starts following this phone's position for a group. */
    public static void start(@NonNull Context context, @NonNull String idGroup, @NonNull String groupName,
                             @NonNull enumPositionSharing mode) {
        ContextCompat.startForegroundService(context, new Intent(context, PositionShareService.class)
                .setAction(ACTION_START).putExtra(EXTRA_GROUP, idGroup).putExtra(EXTRA_NAME, groupName)
                .putExtra(EXTRA_MODE, mode.name()));
    }

    /** Stops following (the members are told). */
    public static void stop(@NonNull Context context) {
        context.startService(new Intent(context, PositionShareService.class).setAction(ACTION_STOP));
    }

    /** Is this group followed now? */
    public static boolean follows(@Nullable String idGroup) {
        return idGroup != null && idGroup.equals(followed) && followedUntil > System.currentTimeMillis();
    }

    @Override
    public int onStartCommand(@Nullable Intent intent, int flags, int startId) {
        final String action = intent == null ? null : intent.getAction();
        if (ACTION_START.equals(action)) {
            final enumPositionSharing wanted = enumPositionSharing.of(intent.getStringExtra(EXTRA_MODE));
            final String group = intent.getStringExtra(EXTRA_GROUP);
            if (wanted == null || !wanted.followed() || group == null || !PreciseLocation.granted(this)) {
                // startForegroundService needs startForeground() even when nothing follows
                foreground(group == null ? "" : group, System.currentTimeMillis());
                finish();
                return START_NOT_STICKY;
            }
            if (idGroup != null && !idGroup.equals(group)) stopOnHiF(idGroup);
            idGroup = group;
            mode = wanted;
            until = System.currentTimeMillis() + wanted.durationMs();
            followed = group;
            followedUntil = until;
            final String name = intent.getStringExtra(EXTRA_NAME);
            foreground(name == null ? "" : name, until);
            listen();
            main.removeCallbacks(end);
            main.postDelayed(end, wanted.durationMs());
            return START_NOT_STICKY;
        }
        // « Arrêter », from the notification or the dialog; anything else has nothing to follow
        stopSharing();
        return START_NOT_STICKY;
    }

    @SuppressLint("MissingPermission")
    private void listen() {
        manager = getSystemService(LocationManager.class);
        if (manager == null) {
            stopSharing();
            return;
        }
        manager.removeUpdates(moved);
        boolean any = false;
        for (String provider : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
            if (manager.isProviderEnabled(provider)) {
                manager.requestLocationUpdates(provider, INTERVAL_MS, DISTANCE_M, moved, Looper.getMainLooper());
                any = true;
            }
        }
        if (!any) stopSharing();
        // the first place at once, without waiting for the phone to move
        PreciseLocation.current(this, location -> {
            if (location != null) send(location);
        });
    }

    private void send(@NonNull Location location) {
        final String group = idGroup;
        final enumPositionSharing sharing = mode;
        if (group == null || sharing == null) return;
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final double latitude = location.getLatitude();
        final double longitude = location.getLongitude();
        final float accuracy = location.hasAccuracy() ? location.getAccuracy() : 0f;
        final Context app = getApplicationContext();
        sender.execute(() -> {
            final result<modelSharedPosition> kept = t8Client.get(app).positions().share(idUser, group, latitude,
                    longitude, accuracy, sharing);
            if (kept.successful()) {
                SharedPositionsCache.apply(kept.value());
            } else if (PositionRules.endsTheSharing(kept.reason())) {
                // refused for good (the map switched off, the group forbids it, no longer a member): nothing to follow
                main.post(this::finishWithoutTelling);
            }
        });
    }

    /** The end, chosen or reached: HiF and the members are told, the service goes. */
    private void stopSharing() {
        if (idGroup != null) stopOnHiF(idGroup);
        finishWithoutTelling();
    }

    private void finishWithoutTelling() {
        idGroup = null;
        mode = null;
        followed = null;
        followedUntil = 0;
        finish();
    }

    private void stopOnHiF(@NonNull String group) {
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final Context app = getApplicationContext();
        sender.execute(() -> {
            final result<Boolean> stopped = t8Client.get(app).positions().stop(idUser, group);
            if (stopped.successful()) {
                SharedPositionsCache.apply(new modelSharedPosition(group, idUser, 0, 0, 0f, System.currentTimeMillis(),
                        System.currentTimeMillis(), "", true));
            }
        });
    }

    private void finish() {
        main.removeCallbacks(end);
        if (manager != null) manager.removeUpdates(moved);
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void foreground(@NonNull String groupName, long end) {
        final NotificationManager system = getSystemService(NotificationManager.class);
        if (system != null && system.getNotificationChannel(CHANNEL) == null) {
            system.createNotificationChannel(new NotificationChannel(CHANNEL,
                    getString(R.string.position_notification_channel), NotificationManager.IMPORTANCE_LOW));
        }
        final PendingIntent stopIntent = PendingIntent.getService(this, 1,
                new Intent(this, PositionShareService.class).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE);
        final String time = DateFormat.getTimeFormat(this).format(new Date(end));
        final Notification notification = new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.question_answer)
                .setContentTitle(getString(R.string.position_notification_title))
                .setContentText(getString(R.string.position_notification_text, groupName, time))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .addAction(0, getString(R.string.position_notification_stop), stopIntent)
                .build();
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
    }

    @Override
    public void onDestroy() {
        main.removeCallbacks(end);
        if (manager != null) manager.removeUpdates(moved);
        sender.shutdown();
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
