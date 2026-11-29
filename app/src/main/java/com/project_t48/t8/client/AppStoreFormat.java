package com.project_t48.t8.client;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.projectt48.T7.host.Store;
import com.projectt48.T7.host.StoreOpening;

/**
 * The check of the format T7 keeps its store in, at each start (owner's choice M4 of 2026-11-26; HiF T8-VERS-T7.md,
 * phase 8).
 *
 * <p>T7 decides ({@link Store#openFormat}): the number it finds is its own, or the account's part of the store is
 * erased. T8 then does what a voluntary logout does ({@link sessionLogout#run}: the session forgotten here and on the
 * server, the secrets, the account's data, images and pending sendings erased) and the login screen says why in one
 * sentence. The device token, the settings and the catalogues stay, as at a logout. The Ark goes with the account: no
 * Emergency Exodus from this phone before the next login by password.
 *
 * <p>The first start of beta116 erases once every account logged in: its data was kept without a number.
 */
public final class AppStoreFormat {

    private static final String TAG = "T8Store";

    /** Tells the login screen that it opens on data erased by a change of format. */
    public static final String EXTRA_FORMAT_CHANGED = "storeFormatChanged";

    private AppStoreFormat() {
    }

    /**
     * Checks the format, before anything reads the store. Blocks on files: never on the display thread.
     *
     * @return true when the format changed: the account is logged out and the login screen must follow
     */
    public static boolean resetIfChanged(@NonNull Context context) {
        final StoreOpening opening = Store.openFormat(PreferencesStore.accountPart(), new LogcatJournal());
        if (!opening.erased()) return false;
        Log.w(TAG, "format " + opening.found() + " trouvé, " + opening.current()
                + " attendu : le compte est déconnecté et ses données effacées (M4)");
        sessionLogout.run(context.getApplicationContext());
        return true;
    }
}
