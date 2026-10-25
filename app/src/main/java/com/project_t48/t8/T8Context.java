package com.project_t48.t8;

import android.app.Application;
import android.content.Context;
import android.os.Handler;

import com.project_t48.t8.fonction.fonctionUserPreferences;

public class T8Context extends Application {
    private static Context appContext;
    private static Handler handler;

    public static Context getAppContext() {
        return appContext;
    }

    public static Handler getHandler() {
        return handler;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        appContext = getApplicationContext();
        appContext.setTheme(fonctionUserPreferences.getThemes());
        handler = new Handler(getMainLooper());
        // les clés du flux écrites en clair par une version précédente sont chiffrées dès le lancement
        fonctionUserPreferences.migrateSecrets();
    }
}
