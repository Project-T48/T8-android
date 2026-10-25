package com.project_t48.t8.service;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.fonction.fonctionUserPreferences;

public class serviceWait extends Service {
    private static final String Service_Running_Notification_ID = "t8-001";
    private static final int FINAL_ID_Service = 11;

    /**
     * Ces trois champs, dont les deux premiers statiques, retenaient la fenêtre d'attente et son
     * WebView au-delà de la vie du service.
     */
    @Nullable
    private WindowManager mWindowManager;
    @Nullable
    private LayoutInflater inflater;
    @Nullable
    private View waitRoot;
    @Nullable
    private WebView viewWait;
    private NotificationManagerCompat manager;

    private void display() {
        if (inflater == null || mWindowManager == null) return;

        WindowManager.LayoutParams paramsWait;
        paramsWait = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);

        paramsWait.gravity = Gravity.CENTER;
        waitRoot = inflater.inflate(R.layout.custom_widget_wait, null);
        waitRoot.setBackgroundColor(Color.TRANSPARENT);

        viewWait = waitRoot.findViewById(R.id.view_wait);
        viewWait.setWebViewClient(new WebViewClient());
        fonctionUserPreferences.ApplyThemeForView(viewWait, -1);

        viewWait.loadUrl("file:///android_asset/wait.html");
        waitRoot.setVisibility(View.VISIBLE);
        try {
            mWindowManager.addView(waitRoot, paramsWait);
        } catch (RuntimeException e) {
            // sans la permission de superposition la fenêtre est refusée (BadTokenException) :
            // l'attente n'a plus d'objet, et ne doit pas faire tomber le service
            Log.e("serviceWait", "fenêtre d'attente refusée : " + e);
            removeOverlay();
            stopSelf();
        }
    }

    /**
     * Retire la fenêtre d'attente, si elle a été posée, puis libère son WebView.
     */
    private void removeOverlay() {
        final View root = waitRoot;
        waitRoot = null;
        if (root != null && mWindowManager != null) {
            try {
                mWindowManager.removeViewImmediate(root);
            } catch (IllegalArgumentException ignored) {
                // jamais ajoutée, ou déjà retirée
            }
        }
        if (viewWait != null) {
            viewWait.destroy();
            viewWait = null;
        }
    }

    public void onCreate() {
        Log.e("serviceWait", "onCreate: ");
        super.onCreate();
        registerForegroundService();
        setTheme(fonctionUserPreferences.getThemes());
        mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        inflater = (LayoutInflater) getSystemService(LAYOUT_INFLATER_SERVICE);
        display();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.e("serviceWait", "onDestroy: ");
        // chacun peut manquer : onCreate a pu échouer avant de les poser
        if (manager != null) manager.cancel(FINAL_ID_Service);
        removeOverlay();
        mWindowManager = null;
        inflater = null;
    }

    void registerForegroundService() {
        createNotificationChannel();
        NotificationCompat.BigTextStyle bigTextStyle = new NotificationCompat.BigTextStyle();
        Bitmap largeIconBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.t8);
        NotificationCompat.Builder notificationPresLaunch = new NotificationCompat.Builder(this, Service_Running_Notification_ID)
                .setContentTitle("T8 Service wait")
                .setSmallIcon(R.drawable.question_answer)
                .setStyle(bigTextStyle)
                .setColor(ContextCompat.getColor(this, R.color.color_Blue_Light))
                .setWhen(System.currentTimeMillis())
                .setLargeIcon(largeIconBitmap);
        startForeground(FINAL_ID_Service, notificationPresLaunch.build());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_NOT_STICKY;
    }

    private void createNotificationChannel() {
        manager = NotificationManagerCompat.from(T8Context.getAppContext());
        if (manager.getNotificationChannel(Service_Running_Notification_ID) == null) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    Service_Running_Notification_ID,
                    "T8 Service wait",
                    NotificationManager.IMPORTANCE_LOW
            );
            manager.createNotificationChannel(serviceChannel);
        }
    }
}
