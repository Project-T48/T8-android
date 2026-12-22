package com.project_t48.t8.client;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.service.serviceStartWebSocket;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.api.restAccounts;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The user's voluntary sign-out.
 *
 * <p>It closes the stream, erases the session and renewal tokens through T7's sign-out — which keeps the device
 * token, since it designates the device and not a session —, then erases what T8 holds as secrets: the stream's
 * private key and the groups' keys. The current identity is forgotten, so that the next launch goes through the login
 * screen.
 *
 * <p>The chat session is emptied afterwards: the profiles, avatars and reports it holds are those of the account
 * left, and must not be served to the one who then signs in within the same process. The stream is closed before
 * that, so that it no longer writes there.
 *
 * <p>Finally the account's non-secret data is erased from the disk ({@link AccountDataPurge}): the group lists, the
 * account information, the cached images, the pending sendings. The device's settings stay (see {@link AccountData}
 * for the list, and why).
 *
 * <p>A complete reset, device token included, is that of {@link
 * fonctionUserPreferences#removeAllPreferences(Context)}.
 *
 * <p>The server also forgets the session and its renewal token ({@code revokeSession}), on a separate thread: the
 * call can therefore be made from the display thread, like the heavy erasures, which also go to another thread.
 */
public final class sessionLogout {

    /** The prefix of T10-rest's session tokens. */
    private static final String T10_SESSION_PREFIX = "t10s_";

    private sessionLogout() {
    }

    /** The revocation thread: the sign-out starts from the display thread, the revocation is a network call. */
    private static final ExecutorService revoker = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8Revoke");
        thread.setDaemon(true);
        return thread;
    });

    public static void run(@NonNull Context context) {
        // the client of the server that issued the tokens, taken before everything: after a change of server, the
        // setting already designates the next one, to which these tokens must never be sent
        final clientT7 client = t8Client.get(context);
        final restAccounts rest = t8Client.rest(context);
        final sessionStorageAndroid storage = new sessionStorageAndroid(context);
        final String sessionToken = storage.sessionToken();
        final String renewalToken = storage.renewalToken();

        webSocketHiF.stop();
        // the streams and sessions on the other instances end with the account (HiF APRES-TESTS.md §20)
        com.project_t48.t8.instances.AppInstances.clear();
        // the links of the serverless groups close, and their files are erased (owner, 2026-11-15)
        com.project_t48.t8.mesh.MeshHost.stop(context);
        client.accounts().logout();
        // without this, a copy of the renewal token would stay valid until its expiry. A failure (network down) does
        // not prevent the local sign-out, already done
        revoker.execute(() -> {
            try {
                if (sessionToken != null && sessionToken.startsWith(T10_SESSION_PREFIX)) {
                    // a T10 session: T10 closes it and revokes its renewal token with it
                    rest.revoke(sessionToken);
                } else {
                    client.accounts().revoke(sessionToken, renewalToken);
                }
            } catch (RuntimeException e) {
                Log.w("sessionLogout", "révocation sur le serveur : " + e);
            }
        });
        fonctionUserPreferences.purgeSecrets();
        fonctionUserPreferences.setIdUserCurrent(null);
        T8Context.session().clear();
        // the account's non-secret data (groups, information, cached images, pending sendings): the next account on
        // this phone must find nothing of it. After emptying the session, which the stream no longer feeds.
        AccountDataPurge.run(context, true);
    }

    /**
     * After {@link #run}: stops the discussion services, hands over to the login screen (the whole stack of screens
     * is emptied) and closes the current activity. This is what the menu's sign-out does, and what follows a change
     * of server (see {@code SettingsFragment}).
     */
    public static void returnToLogin(@NonNull Activity activity) {
        activity.stopService(new Intent(activity, serviceGroup.class));
        activity.stopService(new Intent(activity, serviceStartWebSocket.class));
        activity.startActivity(new Intent(activity, activityFirst.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        activity.finish();
    }
}
