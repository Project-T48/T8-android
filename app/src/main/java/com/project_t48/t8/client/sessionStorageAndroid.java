package com.project_t48.t8.client;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.fonctionSecretCipher;
import com.projectt48.T7.interfaces.sessionStorage;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Where T8 stores the tokens the server gives it.
 *
 * <p>T7 does not decide on this place: it describes the need, the host chooses. Here, a dedicated preferences file
 * rather than the application's — a session secret has no business among display settings, and erasing a session must
 * not take the rest away.
 *
 * <h2>Encryption at rest</h2>
 * The tokens are encrypted by an Android Keystore key ({@link fonctionSecretCipher}) before being written: root
 * access or a backup of the device now only gives values unusable elsewhere. A value written in clear by an earlier
 * version is read as is, then encrypted again at once. If the Keystore refuses, the token stays in memory for the
 * lifetime of the process and is never written in clear — the user will sign in again at the next launch.
 *
 * <p>The clear value is kept in memory (shared between instances, which {@code t8Client} rebuilds when the server's
 * address changes): T7 reads the token at each call, decrypting it each time would be of no benefit.
 */
public final class sessionStorageAndroid implements sessionStorage {

    private static final String TAG = "sessionStorageAndroid";

    private static final String FILE = "t7-session";
    private static final String KEY_SESSION = "sessionToken";
    private static final String KEY_DEVICE = "deviceToken";
    /** The token that reopens a lost session without a password: the most durable of the three, encrypted like them. */
    private static final String KEY_RENEWAL = "renewalToken";

    private static final ConcurrentHashMap<String, String> memory = new ConcurrentHashMap<>();

    private final SharedPreferences preferences;

    public sessionStorageAndroid(Context context) {
        this.preferences = preferencesOf(context);
    }

    private static SharedPreferences preferencesOf(@NonNull Context context) {
        return context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /**
     * Erases the three tokens, in memory as well as on disk: the session token, the renewal token and the device
     * token. For a sign-out, T7 keeps the last one; this serves for the full reset.
     */
    public static void clear(@NonNull Context context) {
        memory.clear();
        preferencesOf(context).edit().clear().commit();
    }

    @Override
    @Nullable
    public String sessionToken() {
        return read(KEY_SESSION);
    }

    @Override
    public void sessionToken(@Nullable String token) {
        write(KEY_SESSION, token);
    }

    @Override
    @Nullable
    public String deviceToken() {
        return read(KEY_DEVICE);
    }

    @Override
    public void deviceToken(@Nullable String token) {
        write(KEY_DEVICE, token);
    }

    @Override
    @Nullable
    public String renewalToken() {
        return read(KEY_RENEWAL);
    }

    @Override
    public void renewalToken(@Nullable String token) {
        write(KEY_RENEWAL, token);
    }

    @Nullable
    private String read(@NonNull String key) {
        final String known = memory.get(key);
        if (known != null) return known;

        final String stored = preferences.getString(key, null);
        if (stored == null) return null;

        final String plain;
        final boolean legacy = !fonctionSecretCipher.isSealed(stored);
        if (legacy) {
            plain = stored;
        } else {
            // unreadable (key lost, value from another device): treated as missing. The value is not erased here — a
            // passing failure of the Keystore must not sign the user out.
            plain = fonctionSecretCipher.open(stored, key);
            if (plain == null) return null;
        }

        memory.put(key, plain);
        // a value written in clear by an earlier version is encrypted again as soon as it is read
        if (legacy) write(key, plain);
        return plain;
    }

    /**
     * Synchronous write: T7 reads the token at the next call, which may start from another thread within the
     * millisecond. {@code apply()} would not guarantee that it is already there.
     */
    private void write(@NonNull String key, @Nullable String value) {
        final SharedPreferences.Editor editor = preferences.edit();
        if (value == null) {
            memory.remove(key);
            editor.remove(key);
        } else {
            memory.put(key, value);
            final String sealed = fonctionSecretCipher.seal(value, key);
            if (sealed != null) {
                editor.putString(key, sealed);
            } else {
                // never in clear: the value will not outlive the process
                Log.w(TAG, "jeton non écrit : chiffrement indisponible");
                editor.remove(key);
            }
        }
        editor.commit();
    }
}
