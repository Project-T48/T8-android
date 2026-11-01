package com.project_t48.t8.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.project_t48.t8.enumClass.enumSetting;
import com.project_t48.t8.model.ModelSetting;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Le magasin de données de l'écran des réglages : chaque préférence lit et écrit la bonne clé de
 * {@code setting.json}, et une préférence qui relit sa valeur pour s'afficher n'écrit rien.
 */
public class SettingsDataStoreTest {

    /**
     * Les réglages en mémoire : les mêmes lectures que {@code fonctionUserPreferences}, et la même écriture
     * ({@link SettingChange}), sans fichier.
     */
    private static final class FakeSettings implements SettingsDataStore.Source {
        final ModelSetting model = new ModelSetting();
        final List<String> saves = new ArrayList<>();

        @Override
        public boolean getBoolean(@NonNull enumSetting key) {
            switch (key) {
                case design:
                    return model.isDesign();
                case son:
                    return model.isSon();
                case compressImage:
                    return model.isCompressImage();
                case startAutoWebSocket:
                    return model.isStartWebSocket();
                case autoTime:
                    return model.isAutoTime();
                case reselect:
                    return model.isReselect();
                default:
                    throw new AssertionError(key);
            }
        }

        @Override
        public int getInt(@NonNull enumSetting key) {
            switch (key) {
                case colorTheme:
                    return model.getColorTheme();
                case timeSpinner:
                    return model.getTimeRefresh();
                case sizeImport:
                    return model.getSizeImport();
                default:
                    throw new AssertionError(key);
            }
        }

        @Override
        public void save(@NonNull enumSetting key, @NonNull Object value) {
            saves.add(key + "=" + value);
            SettingChange.apply(model, key, value);
        }

        JsonObject file() {
            return new Gson().toJsonTree(model).getAsJsonObject();
        }
    }

    @Test
    public void chaqueCleLitLeReglageQuiLuiCorrespond() {
        final FakeSettings settings = new FakeSettings();
        settings.model.setDesign(false);
        settings.model.setSon(false);
        settings.model.setCompressImage(false);
        settings.model.setStartWebSocket(false);
        settings.model.setAutoTime(false);
        settings.model.setReselect(true);
        settings.model.setColorTheme(-16711936);
        settings.model.setTimeRefresh(90);
        settings.model.setSizeImport(20);
        // le réglage que rien ne lit ne doit pas répondre pour « son » (FR-46)
        settings.model.setNotificationExterne(true);
        final SettingsDataStore store = new SettingsDataStore(settings);

        assertFalse(store.getBoolean(SettingsDataStore.DARK_THEME, true));
        assertFalse(store.getBoolean(SettingsDataStore.SOUND, true));
        assertFalse(store.getBoolean(SettingsDataStore.COMPRESS_IMAGE, true));
        assertFalse(store.getBoolean(SettingsDataStore.AUTO_START_WEB_SOCKET, true));
        assertFalse(store.getBoolean(SettingsDataStore.AUTO_TIME, true));
        assertTrue(store.getBoolean(SettingsDataStore.RESELECT, false));
        assertEquals(-16711936, store.getInt(SettingsDataStore.ACCENT_COLOR, 0));
        assertEquals("90", store.getString(SettingsDataStore.REFRESH_PERIOD, null));
        assertEquals(20, store.getInt(SettingsDataStore.SIZE_IMPORT, 0));
    }

    @Test
    public void chaqueCleEcritLaCleDuFichierQuiLuiCorrespond() {
        final Object[][] cases = {
                {SettingsDataStore.DARK_THEME, "Design"},
                {SettingsDataStore.SOUND, "Son"},
                {SettingsDataStore.COMPRESS_IMAGE, "CompressImage"},
                {SettingsDataStore.AUTO_START_WEB_SOCKET, "startWebSocket"},
                {SettingsDataStore.AUTO_TIME, "autoTime"},
                {SettingsDataStore.RESELECT, "Reselect"},
        };
        for (Object[] oneCase : cases) {
            final FakeSettings settings = new FakeSettings();
            final SettingsDataStore store = new SettingsDataStore(settings);
            final String key = (String) oneCase[0];
            final JsonObject before = settings.file();

            store.putBoolean(key, !store.getBoolean(key, false));

            assertChangedOnly(before, settings.file(), (String) oneCase[1]);
        }
    }

    @Test
    public void lesReglagesEntiersEtLaPeriodeEcriventLeurCle() {
        final FakeSettings settings = new FakeSettings();
        final SettingsDataStore store = new SettingsDataStore(settings);

        JsonObject before = settings.file();
        store.putInt(SettingsDataStore.ACCENT_COLOR, -16711936);
        assertChangedOnly(before, settings.file(), "colorTheme");

        before = settings.file();
        store.putInt(SettingsDataStore.SIZE_IMPORT, 20);
        assertChangedOnly(before, settings.file(), "sizeImport");

        before = settings.file();
        store.putString(SettingsDataStore.REFRESH_PERIOD, "60");
        assertChangedOnly(before, settings.file(), "time_Refresh");

        assertEquals(60, settings.file().get("time_Refresh").getAsInt());
    }

    @Test
    public void unReglageRelEtReecritIdentiqueNEcritRien() {
        final FakeSettings settings = new FakeSettings();
        final SettingsDataStore store = new SettingsDataStore(settings);

        // ce que font les préférences à l'ouverture de l'écran : relire leur valeur, puis la réécrire
        store.putBoolean(SettingsDataStore.DARK_THEME, store.getBoolean(SettingsDataStore.DARK_THEME, false));
        store.putBoolean(SettingsDataStore.SOUND, store.getBoolean(SettingsDataStore.SOUND, false));
        store.putInt(SettingsDataStore.ACCENT_COLOR, store.getInt(SettingsDataStore.ACCENT_COLOR, 0));
        store.putInt(SettingsDataStore.SIZE_IMPORT, store.getInt(SettingsDataStore.SIZE_IMPORT, 0));
        store.putString(SettingsDataStore.REFRESH_PERIOD, store.getString(SettingsDataStore.REFRESH_PERIOD, null));

        assertTrue(settings.saves.toString(), settings.saves.isEmpty());
    }

    @Test
    public void unePeriodeNulleSAfficheCinqMinutesSansEtreReecrite() {
        final FakeSettings settings = new FakeSettings();
        settings.model.setTimeRefresh(0);
        final SettingsDataStore store = new SettingsDataStore(settings);

        assertEquals("300", store.getString(SettingsDataStore.REFRESH_PERIOD, null));
        store.putString(SettingsDataStore.REFRESH_PERIOD, "300");

        assertTrue(settings.saves.isEmpty());
        assertEquals(0, settings.model.getTimeRefresh());

        store.putString(SettingsDataStore.REFRESH_PERIOD, "30");
        assertEquals(30, settings.model.getTimeRefresh());
    }

    @Test
    public void uneValeurAbsenteNEcritRien() {
        final FakeSettings settings = new FakeSettings();

        new SettingsDataStore(settings).putString(SettingsDataStore.REFRESH_PERIOD, null);

        assertTrue(settings.saves.isEmpty());
    }

    @Test
    public void uneCleInconnueOuDUnAutreTypeEstRefusee() {
        final SettingsDataStore store = new SettingsDataStore(new FakeSettings());

        assertRefused(() -> store.getBoolean("setting_inconnu", false));
        assertRefused(() -> store.putInt(SettingsDataStore.SOUND, 1));
        assertRefused(() -> store.putBoolean(SettingsDataStore.SIZE_IMPORT, true));
        assertRefused(() -> store.getString(SettingsDataStore.DARK_THEME, null));
        assertRefused(() -> store.getInt(SettingsDataStore.REFRESH_PERIOD, 0));
    }

    @Test
    public void lesNeufReglagesDeLEcranOntChacunUneCleDifferente() {
        assertEquals(9, SettingsDataStore.keys().size());
    }

    private interface Call {
        void run();
    }

    private static void assertRefused(Call call) {
        try {
            call.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        fail("la clé aurait dû être refusée");
    }

    /**
     * Le fichier a changé à la seule clé donnée.
     */
    private static void assertChangedOnly(JsonObject before, JsonObject after, String fileKey) {
        assertEquals(before.keySet(), after.keySet());
        for (String key : before.keySet()) {
            final JsonElement was = before.get(key);
            final JsonElement is = after.get(key);
            if (key.equals(fileKey)) {
                assertFalse(key + " aurait dû changer", was.equals(is));
            } else {
                assertEquals(key + " ne devait pas changer", was, is);
            }
        }
    }
}
