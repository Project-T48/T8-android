package com.project_t48.t8.client;

import android.content.Context;
import android.os.Handler;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;

/**
 * HiF refused the stream because the keys of the account are unavailable (the key lock, HiF 2.0.0-beta-83, owner's
 * choices of 2026-11-23): it could not read or store them, or a key presented did not match. HiF closes with
 * {@code 1013 keys}; T8 reconnects by itself and receives the stored keys. The state button shows « dysfonctionnel :
 * clés du compte indisponibles » until the keys come back, and the user reads one short message, once, not at each try.
 * The reason is in Logcat {@code T8Login}.
 */
public final class AccountKeys {

    /** The reason with which HiF closes the stream (HiF {@code KeyLock.REASON}). */
    public static final String REASON = "keys";
    /** The close code: « try again later ». */
    public static final int CLOSE_CODE = 1013;

    private static final String LOGIN_TAG = "T8Login";

    private static volatile boolean refused;
    private static volatile boolean told;

    private AccountKeys() {
    }

    /** Was this closing of the stream a refusal of the key lock? */
    public static boolean refusedStream(int code, @Nullable String reason) {
        return code == CLOSE_CODE && REASON.equals(reason);
    }

    /** Called from the stream's thread when HiF refused it for the keys; the message goes to the display thread. */
    public static void refused() {
        refused = true;
        Log.w(LOGIN_TAG, "flux refusé par HiF : clés du compte indisponibles (1013 keys), reconnexion automatique");
        if (told) return;
        told = true;
        final Handler handler = T8Context.getHandler();
        final Context context = T8Context.getAppContext();
        if (handler == null || context == null) return;
        handler.post(() -> Toast.makeText(context, R.string.account_keys_unavailable, Toast.LENGTH_LONG).show());
    }

    /** The session keys arrived: the refusal is over, a later one is told again. */
    public static void recovered() {
        if (refused) Log.i(LOGIN_TAG, "clés du compte de nouveau disponibles");
        refused = false;
        told = false;
    }

    /** Is the stream refused for the keys right now? */
    public static boolean isRefused() {
        return refused;
    }
}
