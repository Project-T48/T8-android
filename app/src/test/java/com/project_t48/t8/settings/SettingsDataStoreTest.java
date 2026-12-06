package com.project_t48.t8.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.project_t48.t8.enumClass.enumUrlBase;

import org.junit.Test;

/**
 * Le magasin de données de l'écran des réglages : chaque préférence lit et écrit la bonne clé de
 * {@code setting.json}, et une préférence qui relit sa valeur pour s'afficher n'écrit rien.
 */
public class SettingsDataStoreTest {

    @Test
    public void chaqueCleLitLeReglageQuiLuiCorrespond() {
        final FakeSettings settings = new FakeSettings();
        settings.model.setThemeChoice(com.project_t48.t8.fonction.ThemeChoice.LIGHT);
        settings.model.setSon(false);
        settings.model.setCompressImage(false);
        settings.model.setStartWebSocket(false);
        settings.model.setAutoTime(false);
        settings.model.setColorTheme(-16711936);
        settings.model.setTimeRefresh(90);
        settings.model.setSizeImport(20);
        // le réglage que rien ne lit ne doit pas répondre pour « son » (FR-46)
        settings.model.setNotificationExterne(true);
        final SettingsDataStore store = new SettingsDataStore(settings);

        assertEquals("light", store.getString(SettingsDataStore.THEME_MODE, null));
        assertFalse(store.getBoolean(SettingsDataStore.SOUND, true));
        assertFalse(store.getBoolean(SettingsDataStore.COMPRESS_IMAGE, true));
        assertFalse(store.getBoolean(SettingsDataStore.AUTO_START_WEB_SOCKET, true));
        assertFalse(store.getBoolean(SettingsDataStore.AUTO_TIME, true));
        assertEquals("90", store.getString(SettingsDataStore.REFRESH_PERIOD, null));
        assertEquals(20, store.getInt(SettingsDataStore.SIZE_IMPORT, 0));
    }

    @Test
    public void chaqueCleEcritLaCleDuFichierQuiLuiCorrespond() {
        final Object[][] cases = {
                {SettingsDataStore.SOUND, "Son"},
                {SettingsDataStore.COMPRESS_IMAGE, "CompressImage"},
                {SettingsDataStore.AUTO_START_WEB_SOCKET, "startWebSocket"},
                {SettingsDataStore.WEAK_ALERTS, "weakAlerts"},
                {SettingsDataStore.SHARE_DRAFTS, "shareDrafts"},
                {SettingsDataStore.SHAKE_REPORT, "shakeReport"},
                {SettingsDataStore.AUTO_TIME, "autoTime"},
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
        store.putString(SettingsDataStore.THEME_MODE, store.getString(SettingsDataStore.THEME_MODE, null));
        store.putBoolean(SettingsDataStore.SOUND, store.getBoolean(SettingsDataStore.SOUND, false));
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

    /** Owner, 2026-12-06: the wait between two tries to reach the server again is a setting; one minute until chosen. */
    @Test
    public void theReconnectDelayShowsOneMinuteUntilChosen() {
        final FakeSettings settings = new FakeSettings();
        settings.model.setReconnectSeconds(0);
        final SettingsDataStore store = new SettingsDataStore(settings);

        assertEquals("60", store.getString(SettingsDataStore.RECONNECT_DELAY, null));
        store.putString(SettingsDataStore.RECONNECT_DELAY, "60");
        assertTrue(settings.saves.isEmpty());

        store.putString(SettingsDataStore.RECONNECT_DELAY, "120");
        assertEquals(120, settings.model.getReconnectSeconds());
        assertEquals(60, ReconnectDelay.effectiveSeconds(-1));
        // the period of the refresh keeps its own default
        settings.model.setTimeRefresh(0);
        assertEquals("300", store.getString(SettingsDataStore.REFRESH_PERIOD, null));
    }

    @Test
    public void leThemeSEcritSousLaCleThemeModeEtSuitLeChoix() {
        final FakeSettings settings = new FakeSettings();
        // un fichier créé par un autre réglage, sans choix de thème fait : on suit le système
        settings.model.setThemeChoice(com.project_t48.t8.fonction.ThemeChoice.SYSTEM);
        final SettingsDataStore store = new SettingsDataStore(settings);

        store.putString(SettingsDataStore.THEME_MODE, "dark");
        assertEquals("dark", settings.file().get("themeMode").getAsString());
        assertTrue(settings.file().get("Design").getAsBoolean());

        store.putString(SettingsDataStore.THEME_MODE, "light");
        assertEquals("light", settings.file().get("themeMode").getAsString());
        assertFalse(settings.file().get("Design").getAsBoolean());

        store.putString(SettingsDataStore.THEME_MODE, "system");
        assertEquals("system", settings.file().get("themeMode").getAsString());
        assertEquals("system", store.getString(SettingsDataStore.THEME_MODE, null));
    }

    @Test
    public void lAncienChoixExpliciteSAfficheEtNEstPasReecritParSaRelecture() {
        final FakeSettings settings = new FakeSettings();
        settings.model.setDesign(true);
        final SettingsDataStore store = new SettingsDataStore(settings);

        assertEquals("dark", store.getString(SettingsDataStore.THEME_MODE, null));
        store.putString(SettingsDataStore.THEME_MODE, "dark");

        assertTrue(settings.saves.isEmpty());
        assertFalse(settings.file().has("themeMode"));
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
        assertRefused(() -> store.getString(SettingsDataStore.SOUND, null));
        assertRefused(() -> store.getBoolean(SettingsDataStore.THEME_MODE, false));
        assertRefused(() -> store.getInt(SettingsDataStore.REFRESH_PERIOD, 0));
    }

    @Test
    public void lesReglagesDeLEcranOntChacunUneCleDifferente() {
        // the accent colour of before left the store with the couple of the ambiance (part 6), written by its window
        // 2026-12-06: the switch « resélection » (it did nothing) and the list of servers (it doubled the master-server
        // screen and the migration) left the screen; the store still keeps the server for those two
        // 2026-12-06: the wait between two tries to reach the server again came in
        assertEquals(11, SettingsDataStore.keys().size());
        assertTrue(SettingsDataStore.keys().contains(SettingsDataStore.RECONNECT_DELAY));
        assertFalse(SettingsDataStore.keys().contains(SettingsDataStore.SERVER));
        assertFalse(SettingsDataStore.keys().contains(SettingsDataStore.SERVER_CUSTOM));
    }

    @Test
    public void leServeurSAfficheSousSonNomEtSEcritSousLaCleUrlBase() {
        final FakeSettings settings = new FakeSettings();
        final SettingsDataStore store = new SettingsDataStore(settings);
        assertEquals(enumUrlBase.byDefault().name(), store.getString(SettingsDataStore.SERVER, null));

        final JsonObject before = settings.file();
        store.putString(SettingsDataStore.SERVER, "custom");

        assertChangedOnly(before, settings.file(), "urlBase");
        assertEquals("custom", settings.file().get("urlBase").getAsString());
        assertEquals(enumUrlBase.custom, store.server());
    }

    @Test
    public void lAdresseDuServeurPersonnaliseEstGardeeRamenee() {
        final FakeSettings settings = new FakeSettings();
        final SettingsDataStore store = new SettingsDataStore(settings);
        assertEquals("", store.getString(SettingsDataStore.SERVER_CUSTOM, null));
        assertEquals("", store.customServer());

        store.putString(SettingsDataStore.SERVER_CUSTOM, " Hif.Exemple.ORG:8443 ");

        assertEquals("https://hif.exemple.org:8443/", settings.file().get("customServer").getAsString());
        assertEquals("https://hif.exemple.org:8443/", store.getString(SettingsDataStore.SERVER_CUSTOM, null));
    }

    @Test
    public void relireLeServeurPourLAfficherNEcritRien() {
        final FakeSettings settings = new FakeSettings();
        final SettingsDataStore store = new SettingsDataStore(settings);
        store.putString(SettingsDataStore.SERVER_CUSTOM, "hif.exemple.org");
        store.putString(SettingsDataStore.SERVER, "custom");
        settings.saves.clear();

        store.putString(SettingsDataStore.SERVER, store.getString(SettingsDataStore.SERVER, null));
        store.putString(SettingsDataStore.SERVER_CUSTOM, store.getString(SettingsDataStore.SERVER_CUSTOM, null));

        assertTrue(settings.saves.toString(), settings.saves.isEmpty());
    }

    @Test
    public void unNomQuiNEstPasCeluiDUnServeurEstUneFauteDeCablage() {
        final SettingsDataStore store = new SettingsDataStore(new FakeSettings());

        assertRefused(() -> store.putString(SettingsDataStore.SERVER, "pirate"));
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
        // a setting kept null until chosen (shakeReport) is absent before its first change
        final java.util.Set<String> expected = new java.util.TreeSet<>(before.keySet());
        expected.add(fileKey);
        assertEquals(expected, new java.util.TreeSet<>(after.keySet()));
        for (String key : after.keySet()) {
            final JsonElement was = before.get(key);
            final JsonElement is = after.get(key);
            if (key.equals(fileKey)) {
                assertFalse(key + " aurait dû changer", is.equals(was));
            } else {
                assertEquals(key + " ne devait pas changer", was, is);
            }
        }
    }
}
