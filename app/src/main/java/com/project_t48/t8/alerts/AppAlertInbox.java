package com.project_t48.t8.alerts;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.LogcatJournal;
import com.project_t48.t8.client.PreferencesStore;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumAlertType;
import com.projectt48.T6.model.modelAlert;
import com.projectt48.T6.model.modelKeyPrivateUser;
import com.projectt48.T7.api.alerts;
import com.projectt48.T7.records.missedAlerts;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import com.projectt48.T7.herald.HeraldInbox;
import com.projectt48.T7.herald.HeraldAlert;
import com.projectt48.T7.herald.HeraldCatalogue;

/**
 * The application's inbox of the Herald ({@link HeraldInbox} of T7): the account's encrypted file
 * ({@code enumRefKeyCommon.alertInbox} through {@code PreferencesStore}, erased at
 * logout), one thread of its own, the listeners on the main thread. Also what the stream does with it: file a live
 * alert, and ask HiF for the ones kept while no session was open.
 */
public final class AppAlertInbox {

    /** The Logcat tag of before, kept for the filters already in use. */
    private static final String TAG = "AlertInbox";
    private static volatile HeraldInbox instance;

    private AppAlertInbox() {
    }

    @NonNull
    public static HeraldInbox get() {
        HeraldInbox inbox = instance;
        if (inbox != null) return inbox;
        synchronized (AppAlertInbox.class) {
            if (instance == null) instance = build();
            return instance;
        }
    }

    @NonNull
    private static HeraldInbox build() {
        final ExecutorService worker = Executors.newSingleThreadExecutor(runnable -> {
            final Thread thread = new Thread(runnable, "t8-alerts");
            thread.setDaemon(true);
            return thread;
        });
        // the same encrypted file as before phase 2: PreferencesStore maps the key of T7 to enumRefKeyCommon.alertInbox
        return HeraldInbox.create(PreferencesStore.get(), new LogcatJournal(), worker,
                command -> T8Context.getHandler().post(command));
    }

    /** Files a verified alert of the stream, when its kind has a page and this session receives it. */
    public static void file(@NonNull modelAlert alert) {
        file(alert, null);
    }

    /** The same for an alert of the favourite instance {@code server} ({@code null}: the main server). */
    public static void file(@NonNull modelAlert alert, @Nullable String server) {
        if (!HeraldCatalogue.shown(alert.type()) || !received(alert.type())) return;
        get().add(HeraldAlert.of(alert, server), System.currentTimeMillis());
    }

    /** Does this session receive the alerts of this kind (a strong one always; a weak one unless declined)? */
    public static boolean receives(@NonNull enumAlertType type) {
        return received(type);
    }

    /**
     * Asks HiF for the alerts kept since the last one filed (the stream just opened), and files those this session
     * receives, silently: they are history, not news. A failure leaves the section as it is; the next opening asks
     * again from the same time.
     */
    public static void catchUp(@NonNull Context context) {
        final Context app = context.getApplicationContext();
        get().since(after -> t8Call.run(() -> {
            final result<missedAlerts> missed = t8Client.get(app).alertHistory().missed(after);
            if (!missed.successful() || missed.value() == null) {
                Log.w(TAG, "historique des alertes : " + missed.reason());
                return;
            }
            final modelKeyPrivateUser keys = fonctionUserPreferences.getPrivateKeyUser();
            final List<HeraldAlert> filed = new ArrayList<>();
            for (modelAlert alert : missed.value().alerts()) {
                // signed with the key of its kind for this account, like a live alert
                if (!alerts.verified(alert, keys)) continue;
                if (!HeraldCatalogue.shown(alert.type()) || !received(alert.type())) continue;
                filed.add(HeraldAlert.of(alert, null));
            }
            get().merge(filed, missed.value().keepDays(), System.currentTimeMillis());
        }));
    }

    /**
     * A page's switch came back on (owner, 2026-11-16): the alerts of its kind HiF kept meanwhile are taken back, the
     * whole time HiF keeps them; those the page already holds, or held before it was cleared, are not filed twice.
     */
    public static void recover(@NonNull Context context, @NonNull enumAlertType type) {
        final Context app = context.getApplicationContext();
        t8Call.run(() -> {
            final result<missedAlerts> missed = t8Client.get(app).alertHistory().missed(0, type);
            if (!missed.successful() || missed.value() == null) {
                Log.w(TAG, "historique de " + type + " : " + missed.reason());
                return;
            }
            final modelKeyPrivateUser keys = fonctionUserPreferences.getPrivateKeyUser();
            final List<HeraldAlert> filed = new ArrayList<>();
            for (modelAlert alert : missed.value().alerts()) {
                if (!alerts.verified(alert, keys) || alert.type() != type) continue;
                filed.add(HeraldAlert.of(alert, null));
            }
            get().merge(filed, missed.value().keepDays(), System.currentTimeMillis());
        });
    }

    private static boolean received(@NonNull enumAlertType type) {
        final Set<String> declined = fonctionUserPreferences.getDeclinedAlerts();
        return HeraldCatalogue.receives(type, fonctionUserPreferences.isWeakAlerts(), declined);
    }
}
