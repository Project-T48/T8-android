package com.project_t48.t8.client;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T7.account.AccountState;
import com.projectt48.T7.chat.Limbo;
import com.projectt48.T7.host.Store;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import com.projectt48.T7.herald.HeraldInbox;
import com.projectt48.T7.identity.ArkKeeper;
import com.projectt48.T7.identity.DeviceKey;
import com.projectt48.T7.identity.ExodusFlow;
import com.projectt48.T7.identity.NarthexBook;

/**
 * The host {@link Store} T8 gives T7 (HiF T8-VERS-T7.md, phase 2): each key of T7 is one of the files T8 already
 * kept, with the same JSON, encrypted when the file is a secret, erased at logout when the file is an account's.
 *
 * <p>Since phase 8 the format is numbered ({@link Store#FORMAT_KEY}, owner's choice M4): {@link AppStoreFormat} checks
 * it at each start on {@link #accountPart()}, and a change erases the account and asks for a new login.
 */
public final class PreferencesStore implements Store {

    private static final String TAG = "T8Store";

    /** The file of each key of T7. */
    private static final Map<String, enumRefKeyCommon> FILES = Map.of(
            Limbo.STORE_KEY, enumRefKeyCommon.outbox,
            HeraldInbox.STORE_KEY, enumRefKeyCommon.alertInbox,
            ExodusFlow.STORE_KEY, enumRefKeyCommon.identityMove,
            ArkKeeper.STORE_KEY, enumRefKeyCommon.identityKept,
            DeviceKey.STORE_KEY, enumRefKeyCommon.identityDevice,
            NarthexBook.STORE_KEY, enumRefKeyCommon.instances,
            AccountState.RIGHTS_KEY, enumRefKeyCommon.circleRights,
            AccountState.POINTS_KEY, enumRefKeyCommon.pointsUserCurrent,
            AccountState.CIRCLES_KEY, enumRefKeyCommon.Circle,
            Store.FORMAT_KEY, enumRefKeyCommon.storeFormat);

    private static final PreferencesStore INSTANCE = new PreferencesStore();

    private PreferencesStore() {
    }

    @NonNull
    public static Store get() {
        return INSTANCE;
    }

    @Nullable
    @Override
    public String read(@NonNull String key) {
        final enumRefKeyCommon file = fileOf(key);
        return file == null ? null : fonctionUserPreferences.readJson(file);
    }

    @Override
    public void write(@NonNull String key, @Nullable String value) {
        final enumRefKeyCommon file = fileOf(key);
        if (file != null) fonctionUserPreferences.writeJson(file, value);
    }

    @NonNull
    @Override
    public Set<String> keys() {
        final Set<String> present = new HashSet<>();
        for (Map.Entry<String, enumRefKeyCommon> entry : FILES.entrySet()) {
            if (fonctionUserPreferences.readJson(entry.getValue()) != null) present.add(entry.getKey());
        }
        return present;
    }

    /**
     * The account's part of the store, with the number of the format: what {@link Store#openFormat} checks (phase 8).
     * Its keys are the ones whose file is erased at logout ({@link enumRefKeyCommon.Scope#ACCOUNT} and
     * {@link enumRefKeyCommon.Scope#SECRET}); the installation's (an Exodus under way, the old master an emergency
     * replaced) and the server's (the catalogue of the circles) are not an account's and survive, as at a logout. A
     * future format that changes one of them must widen this part.
     */
    @NonNull
    public static Store accountPart() {
        return ACCOUNT_PART;
    }

    private static final Store ACCOUNT_PART = new Store() {
        @Nullable
        @Override
        public String read(@NonNull String key) {
            return INSTANCE.read(key);
        }

        @Override
        public void write(@NonNull String key, @Nullable String value) {
            INSTANCE.write(key, value);
        }

        @NonNull
        @Override
        public Set<String> keys() {
            final Set<String> present = new HashSet<>();
            for (String key : INSTANCE.keys()) {
                if (isAccounts(FILES.get(key))) present.add(key);
            }
            return present;
        }
    };

    private static boolean isAccounts(@Nullable enumRefKeyCommon file) {
        if (file == null) return false;
        return switch (file.scope()) {
            case ACCOUNT, SECRET -> true;
            case SHARED, DEVICE, LEGACY -> false;
        };
    }

    @Nullable
    private static enumRefKeyCommon fileOf(@NonNull String key) {
        final enumRefKeyCommon file = FILES.get(key);
        if (file == null) Log.w(TAG, "clé de T7 sans fichier dans T8 : " + key);
        return file;
    }
}
