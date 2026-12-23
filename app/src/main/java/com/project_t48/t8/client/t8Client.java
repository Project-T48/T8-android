package com.project_t48.t8.client;

import android.content.Context;

import androidx.annotation.NonNull;

import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.api.resources;
import com.projectt48.T7.api.restAccounts;
import com.projectt48.T7.net.Network;

/**
 * The HiF client, assembled once for the whole application.
 *
 * <p>Three lines are enough to plug T7 in: an address, a storage, and the application's network ({@link #network()}).
 * Everything the thirty-five {@code javaCall*} and {@code webSocketHiF} did — encrypting each parameter, setting the
 * headers, opening the response envelope, holding the session — now lives in T7 and is shared with the other hosts.
 *
 * <pre>{@code
 * var outcome = t8Client.get(context).accounts().login(email, password);
 * if (outcome.successful()) { ... } else { show(outcome.reason()); }
 * }</pre>
 *
 * <p><strong>The calls block</strong>: they go out on the network. They must be made off the main thread — the
 * application already has its executors for that. T7 does not take care of it, for want of knowing its host's notion
 * of a display thread.
 */
public final class t8Client {

    /**
     * The client and the address that built it, published together: two fields read separately could give the old
     * client with the new address while another thread was replacing them.
     */
    private record Holder(String url, clientT7 client, restAccounts rest) {
    }

    /** The realm of T8 accounts in T10. */
    public static final String REALM = "HiF";

    private static volatile Holder holder;

    /**
     * The one network of the application (HiF T8-VERS-T7.md, phase 1): every client of every server, the uploads,
     * the map, and the display libraries that borrow its OkHttp client share its pool of connections.
     */
    private static final Network NETWORK = Network.create(new LogcatJournal());

    /** The network of the application, for each {@code clientT7} it builds and the libraries that need a client. */
    @NonNull
    public static Network network() {
        return NETWORK;
    }

    private t8Client() {
    }

    /**
     * The shared client. Built at the first call: its connection pool is only of interest when reused.
     *
     * <p>The address comes from the settings — the application lets one choose between alpha, beta and release. It
     * was hard-coded here, which made that choice ineffective; the client is therefore rebuilt when it changes.
     * {@code https://} is mandatory: T7 refuses an address in clear, since the payload's encryption carries its own
     * key.
     */
    public static clientT7 get(@NonNull Context context) {
        return holderOf(context).client();
    }

    /** The login through T10-rest, on the same server and the same storage as {@link #get}. */
    @NonNull
    public static restAccounts rest(@NonNull Context context) {
        return holderOf(context).rest();
    }

    /** HiF's client and T10-rest's, built together for the address of the settings. */
    private static Holder holderOf(@NonNull Context context) {
        final String base = fonctionUserPreferences.getBaseUrl();

        Holder current = holder;
        if (current == null || !base.equals(current.url())) {
            synchronized (t8Client.class) {
                current = holder;
                if (current == null || !base.equals(current.url())) {
                    final sessionStorageAndroid storage = new sessionStorageAndroid(context);
                    final clientT7 client = new clientT7(base, storage, NETWORK);
                    // technical incidents (network, HTTP, decryption): log and error screen
                    client.incidents(com.project_t48.t8.fonction.CallFailureText::incident);
                    // HiF in emergency mode or under maintenance: « serveur en maintenance », seen on each answer and
                    // on the stream, with the end announced by the administration
                    client.maintenance().listener((active, retryAfter) ->
                            ServerMaintenance.changed(active, retryAfter, client.maintenance().until()));
                    // the minimum version of T8 (HiF APRES-TESTS.md §13): sent on every call, a refusal shows the
                    // update screen
                    client.obsolete().clientVersion(com.project_t48.t8.BuildConfig.VERSION_CODE);
                    client.obsolete().listener(ServerVersion::refused);
                    // the account enters or leaves the 13th circle: everything is read again on the other side
                    client.underground().listener(inside -> UndergroundMove.moved(context.getApplicationContext(), inside));
                    // the public address of the server, read on its card (HiF APRES-TESTS.md §22): sent on every call,
                    // so that another server answering at this address refuses instead of answering; read again now
                    client.origin().expect(MainOrigin.expected(base));
                    final Context app = context.getApplicationContext();
                    com.project_t48.t8.fonction.UiExecutors.io().execute(() -> {
                        try {
                            MainOrigin.refresh(app, base, client);
                        } catch (RuntimeException e) {
                            android.util.Log.w("t8Client", "adresse publique du serveur : " + e);
                        }
                    });
                    // the login through T10-rest, and the reopening of its sessions (t10r_ token) plugged in from the
                    // first call: after a restart of the application, the first 401 must already find it
                    final restAccounts rest = client.rest(REALM);
                    // each refusal of T10-rest with its HTTP status and code, in Logcat (tag T7) and for the error
                    // screen (HiF JOURNAL-CONNEXION.md, C)
                    rest.incidents(com.project_t48.t8.fonction.CallFailureText::incident);
                    current = new Holder(base, client, rest);
                    holder = current;
                }
            }
        }
        return current;
    }

    /**
     * The files of HiF's resource server, on the same base address as every other call: the one place
     * the application takes that address from. Pure, so it is safe to call on the main thread.
     */
    @NonNull
    public static resources resources(@NonNull Context context) {
        return get(context).resources();
    }
}
