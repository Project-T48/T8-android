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
import com.projectt48.T7.chat.UndergroundRegistry;
import com.projectt48.T7.chat.UserDirectory;
import com.project_t48.t8.chat.ChatState;

public class T8Context extends Application {
    private static Context appContext;
    private static Handler handler;
    /**
     * The state of the conversation, for the lifetime of the process. Created on first need, from any thread: the
     * stream, the services and the bubble use it without any activity existing.
     */
    private static volatile ChatSession session;

    /**
     * The chat session of the process: directory of profiles, connected groups, avatars, reports and stream state.
     * Usable as soon as the process runs, with or without an activity.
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
     * Assembly of the production session: profile requests go out through the stream, and the display thread is the
     * one that must never wait.
     */
    @NonNull
    private static ChatSession createSession() {
        final StreamState stream = new StreamState();
        return new ChatSession(stream,
                UserDirectory.create(new StreamUserRequester(stream),
                        () -> Looper.myLooper() == Looper.getMainLooper()),
                GroupRegistry.create(), new MemoryAvatarCache(), UndergroundRegistry.create(ChatState.clock()),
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
        // the raw context first: reading the « Design » setting opens a file, which goes through getAppContext()
        appContext = getApplicationContext();
        NightMode.apply();
        // what the application, its services and the bubble inflate follows the setting, not the system theme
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
        // stream keys written in clear by an earlier version are encrypted as soon as the application starts
        fonctionUserPreferences.migrateSecrets();
        // the wait between two tries to reach the server again, chosen in the settings (owner, 2026-12-06)
        com.project_t48.t8.settings.ReconnectDelay.apply();
        // what on the phone can make a notification late or never shown (owner, 2026-12-06), Logcat T8Delivery
        com.project_t48.t8.notify.DeliveryCheck.report(this, "démarrage");
    }
}
