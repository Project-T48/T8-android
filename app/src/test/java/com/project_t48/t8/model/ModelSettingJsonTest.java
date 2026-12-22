package com.project_t48.t8.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.project_t48.t8.enumClass.enumUrlBase;

import org.junit.Test;

/**
 * The settings are stored as JSON in {@code setting.json}, on each user's device: the names of {@link ModelSetting}'s
 * fields are the file's keys, and an update of the application must read back identically what the previous version
 * wrote. Renaming a field without keeping its file name would make all the settings start again from scratch, without
 * an error.
 *
 * <p>The strings below are what the original model writes (capitalised names {@code Design}, {@code Son}, {@code
 * Reselect}, {@code CompressImage}, {@code time_Refresh}, and two fields that nothing reads: {@code modeFriend} and
 * {@code notificationExterne}). The model's fields are in camelCase but keep these keys ({@code @SerializedName});
 * {@code modeFriend}, removed because no one read it, is still read without an error and is no longer written; {@code
 * Reselect} likewise (owner, 2026-12-06: the switch did nothing).
 */
public class ModelSettingJsonTest {

    /**
     * A settings file of an installation that has changed everything: no value is the default one, so that a key read
     * back under another name shows.
     */
    private static final String STORED_ALL_CHANGED = "{\"Design\":false,\"startWebSocket\":false,"
            + "\"modeFriend\":true,\"Son\":false,\"notificationExterne\":true,\"firstRead\":true,"
            + "\"autoTime\":false,\"Reselect\":true,\"CompressImage\":false,\"time_Refresh\":60,"
            + "\"sizeImport\":20,\"colorTheme\":-16711936,\"urlBase\":\"beta\"}";

    /**
     * What the original model writes for a user who has changed nothing.
     */
    private static final String STORED_DEFAULTS = "{\"Design\":true,\"startWebSocket\":true,"
            + "\"modeFriend\":false,\"Son\":true,\"notificationExterne\":false,\"firstRead\":false,"
            + "\"autoTime\":true,\"Reselect\":false,\"CompressImage\":true,\"time_Refresh\":300,"
            + "\"sizeImport\":45,\"colorTheme\":0,\"urlBase\":\"release\"}";

    @Test
    public void unFichierDeLAncienFormatSeRelitValeurParValeur() {
        final ModelSetting setting = new Gson().fromJson(STORED_ALL_CHANGED, ModelSetting.class);

        assertFalse(setting.isDesign());
        assertFalse(setting.isStartWebSocket());
        assertFalse(setting.isSon());
        assertTrue(setting.isNotificationExterne());
        assertTrue(setting.isFirstRead());
        assertFalse(setting.isAutoTime());
        assertFalse(setting.isCompressImage());
        assertEquals(60, setting.getTimeRefresh());
        assertEquals(20, setting.getSizeImport());
        assertEquals(-16711936, setting.getColorTheme());
        assertEquals(enumUrlBase.beta, setting.getUrlBase());
    }

    @Test
    public void unFichierSansRienDeChangeSeRelitAvecLesValeursParDefaut() {
        final ModelSetting setting = new Gson().fromJson(STORED_DEFAULTS, ModelSetting.class);

        assertTrue(setting.isDesign());
        assertTrue(setting.isStartWebSocket());
        assertTrue(setting.isSon());
        assertFalse(setting.isNotificationExterne());
        assertFalse(setting.isFirstRead());
        assertTrue(setting.isAutoTime());
        assertTrue(setting.isCompressImage());
        assertEquals(300, setting.getTimeRefresh());
        assertEquals(45, setting.getSizeImport());
        assertEquals(0, setting.getColorTheme());
        assertEquals(enumUrlBase.release, setting.getUrlBase());
    }

    @Test
    public void lesReglagesParDefautSecriventSousLesClesDuFichier() {
        // the default server depends on the version (alpha in debug, release otherwise)
        final JsonObject expected = withoutModeFriend(STORED_DEFAULTS);
        expected.addProperty("urlBase", enumUrlBase.byDefault().name());
        // added on 2026-11-09: the weak alerts, received by default
        expected.addProperty("weakAlerts", true);

        assertEquals(expected, json(new Gson().toJson(new ModelSetting())));
    }

    @Test
    public void leServeurParDefautSuitLaVersionConstruite() {
        assertEquals(enumUrlBase.valueOf(com.project_t48.t8.BuildConfig.DEFAULT_SERVER), enumUrlBase.byDefault());
        assertEquals(enumUrlBase.byDefault(), new ModelSetting().getUrlBase());
    }

    @Test
    public void unFichierDeReglagesDejaEcritGardeSonServeur() {
        // an installation that has already written « release » does not change server on update
        final ModelSetting setting = new Gson().fromJson("{\"urlBase\":\"release\"}", ModelSetting.class);

        assertEquals(enumUrlBase.release, setting.getUrlBase());
    }

    @Test
    public void lesCleDuFichierSontCellesDAvant() {
        // the complete list, in the order in which the original model writes them: a renamed or added field shows
        assertEquals("[Design, startWebSocket, weakAlerts, Son, notificationExterne, firstRead, autoTime,"
                        + " CompressImage, time_Refresh, sizeImport, colorTheme, urlBase]",
                json(new Gson().toJson(new ModelSetting())).keySet().toString());
    }

    @Test
    public void unFichierRelutPuisReecritResteIdentique() {
        final Gson gson = new Gson();

        // a file from before the weak alerts receives them (default value) and writes it from now on
        final JsonObject allChanged = withoutModeFriend(STORED_ALL_CHANGED);
        allChanged.addProperty("weakAlerts", true);
        final JsonObject defaults = withoutModeFriend(STORED_DEFAULTS);
        defaults.addProperty("weakAlerts", true);
        assertEquals(allChanged, json(gson.toJson(gson.fromJson(STORED_ALL_CHANGED, ModelSetting.class))));
        assertEquals(defaults, json(gson.toJson(gson.fromJson(STORED_DEFAULTS, ModelSetting.class))));
    }

    @Test
    public void leChampModeFriendDeLAncienFichierEstIgnorePuisNEstPlusEcrit() {
        final Gson gson = new Gson();

        final ModelSetting setting = gson.fromJson(STORED_ALL_CHANGED, ModelSetting.class);

        assertFalse(json(gson.toJson(setting)).has("modeFriend"));
        assertFalse("the switch that did nothing is gone (2026-12-06)", json(gson.toJson(setting)).has("Reselect"));
    }

    @Test
    public void unFichierIncompletLaisseLesValeursParDefaut() {
        // an older version did not have all the fields: the missing ones keep their default value
        final ModelSetting setting = new Gson().fromJson("{\"Son\":false,\"sizeImport\":30}", ModelSetting.class);

        assertFalse(setting.isSon());
        assertEquals(30, setting.getSizeImport());
        assertTrue(setting.isDesign());
        assertTrue(setting.isCompressImage());
        assertTrue(setting.isAutoTime());
        assertEquals(300, setting.getTimeRefresh());
        assertEquals(enumUrlBase.byDefault(), setting.getUrlBase());
    }

    @Test
    public void unServeurPersonnaliseSeRelitEtSeReecritIdentique() {
        final String stored = "{\"urlBase\":\"custom\",\"customServer\":\"https://hif.exemple.org:8443/\"}";
        final Gson gson = new Gson();

        final ModelSetting setting = gson.fromJson(stored, ModelSetting.class);

        assertEquals(enumUrlBase.custom, setting.getUrlBase());
        assertEquals("https://hif.exemple.org:8443/", setting.getCustomServer());
        assertEquals(json(stored).get("customServer"), json(gson.toJson(setting)).get("customServer"));
        assertEquals(json(stored).get("urlBase"), json(gson.toJson(setting)).get("urlBase"));
    }

    @Test
    public void unFichierSansAdresseSaisieNeLaPortePas() {
        assertNull(new Gson().fromJson("{\"urlBase\":\"release\"}", ModelSetting.class).getCustomServer());
    }

    private static JsonObject json(String text) {
        return new Gson().fromJson(text, JsonObject.class);
    }

    private static JsonObject withoutModeFriend(String text) {
        final JsonObject object = json(text);
        object.remove("modeFriend");
        object.remove("Reselect");
        return object;
    }
}
