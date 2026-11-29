package com.project_t48.t8.client;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionUserPreferences;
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
 * kept, with the same JSON, encrypted when the file is a secret. Nothing is erased when the logic moves into T7; the
 * single change of format (M4) comes when the whole state lives in T7 (phase 8).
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
            NarthexBook.STORE_KEY, enumRefKeyCommon.instances);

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

    @Nullable
    private static enumRefKeyCommon fileOf(@NonNull String key) {
        final enumRefKeyCommon file = FILES.get(key);
        if (file == null) Log.w(TAG, "clé de T7 sans fichier dans T8 : " + key);
        return file;
    }
}
