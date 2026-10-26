package com.project_t48.t8;

import android.app.Application;
import android.content.Context;
import android.os.Handler;

import com.project_t48.t8.fonction.NightMode;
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
        // le contexte brut d'abord : lire le réglage « Design » ouvre un fichier, qui passe par getAppContext()
        appContext = getApplicationContext();
        NightMode.apply();
        // ce que l'application, ses services et la bulle gonflent suit le réglage, pas le thème du système
        appContext = NightMode.themed(appContext);
        handler = new Handler(getMainLooper());
        // les clés du flux écrites en clair par une version précédente sont chiffrées dès le lancement
        fonctionUserPreferences.migrateSecrets();
    }
}
