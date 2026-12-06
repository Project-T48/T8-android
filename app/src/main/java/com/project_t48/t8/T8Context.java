package com.project_t48.t8;

import android.app.Application;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.project_t48.t8.fonction.NightMode;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.session.MemoryAvatarCache;
import com.project_t48.t8.session.StreamState;
import com.project_t48.t8.session.StreamUserRequester;
import com.projectt48.T7.chat.GroupRegistry;
import com.projectt48.T7.chat.OstracismRegistry;
import com.projectt48.T7.chat.UserDirectory;
import com.project_t48.t8.chat.ChatState;

public class T8Context extends Application {
    private static Context appContext;
    private static Handler handler;
    /**
     * L'état de la conversation, pour la durée du processus. Créé au premier besoin, de n'importe quel
     * fil : le flux, les services et la bulle s'en servent sans qu'aucune activité n'existe.
     */
    private static volatile ChatSession session;

    /**
     * La session de chat du processus : annuaire des profils, groupes connectés, avatars, signalements
     * et état du flux. Utilisable dès que le processus tourne, avec ou sans activité.
     */
    @NonNull
    public static ChatSession session() {
        ChatSession current = session;
        if (current == null) {
            synchronized (T8Context.class) {
                current = session;
                if (current == null) {
                    current = createSession();
                    session = current;
                }
            }
        }
        return current;
    }

    /**
     * Le montage de la session de production : les demandes de profils partent par le flux, et le fil
     * d'affichage est celui qui ne doit jamais attendre.
     */
    @NonNull
    private static ChatSession createSession() {
        final StreamState stream = new StreamState();
        return new ChatSession(stream,
                UserDirectory.create(new StreamUserRequester(stream),
                        () -> Looper.myLooper() == Looper.getMainLooper()),
                GroupRegistry.create(), new MemoryAvatarCache(), OstracismRegistry.create(ChatState.clock()),
                idGroup -> fonctionUserPreferences.getCommonKey(idGroup) != null);
    }

    public static Context getAppContext() {
        return appContext;
    }

    /**
     * The theme or the ambiance changed while T8 runs ({@code design.LookChange}): what the application, its services
     * and its notifications inflate from now on follows the new choice.
     */
    public static void refreshTheme() {
        final Context current = appContext;
        if (current == null) return;
        appContext = NightMode.themed(current.getApplicationContext());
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
        // the six channels of part 10, before any service shows a notification; those of earlier versions go
        com.project_t48.t8.notify.Channels.install(this);
        // the screen in front receives the short messages (part 10: a Material snackbar, never a Toast)
        com.project_t48.t8.notify.FrontActivity.install(this);
        // « Secouer pour signaler un problème »: listens only while a screen of T8 is in front
        com.project_t48.t8.report.ShakeToReport.install(this);
        // a change of server stopped after the old server let the account go: its last step is carried again
        com.project_t48.t8.identity.AppMigration.resumeAtStart();
        // les clés du flux écrites en clair par une version précédente sont chiffrées dès le lancement
        fonctionUserPreferences.migrateSecrets();
        // the wait between two tries to reach the server again, chosen in the settings (owner, 2026-12-06)
        com.project_t48.t8.settings.ReconnectDelay.apply();
        // what on the phone can make a notification late or never shown (owner, 2026-12-06), Logcat T8Delivery
        com.project_t48.t8.notify.DeliveryCheck.report(this, "démarrage");
    }
}
