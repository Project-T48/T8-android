package com.project_t48.t8.report;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.fonctionUserPreferences;

/**
 * « Secouer pour signaler un problème »: while a screen of T8 is in front and the setting is on, a shake takes a
 * picture of that screen and opens the report with it. The accelerometer is listened to only while a screen of T8 is
 * resumed, never in the background.
 */
public final class ShakeToReport implements Application.ActivityLifecycleCallbacks, SensorEventListener {

    private final ShakeRule rule = new ShakeRule();
    @Nullable
    private final SensorManager sensors;
    @Nullable
    private Activity resumed;
    private boolean capturing;

    private ShakeToReport(@NonNull Context context) {
        this.sensors = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
    }

    /** Called once by the application. */
    public static void install(@NonNull Application application) {
        application.registerActivityLifecycleCallbacks(new ShakeToReport(application));
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        if (sensors == null || activity instanceof activityBugReport || !fonctionUserPreferences.isShakeReport()) return;
        final Sensor accelerometer = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (accelerometer == null) return;
        resumed = activity;
        sensors.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {
        if (activity != resumed || sensors == null) return;
        sensors.unregisterListener(this);
        resumed = null;
    }

    @Override
    public void onSensorChanged(@NonNull SensorEvent event) {
        final Activity activity = resumed;
        if (activity == null || capturing) return;
        if (!rule.sample(event.timestamp / 1_000_000L, event.values[0], event.values[1], event.values[2])) return;
        capturing = true;
        ScreenCapture.of(activity, ReportFiles.newScreenshot(activity), png -> {
            capturing = false;
            if (activity.isFinishing() || activity.isDestroyed()) return;
            activity.startActivity(activityBugReport.intent(activity, png));
        });
    }

    @Override
    public void onAccuracyChanged(@NonNull Sensor sensor, int accuracy) {
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
    }

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
    }
}
