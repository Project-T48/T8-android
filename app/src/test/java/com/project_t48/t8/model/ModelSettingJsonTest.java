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
 * Les réglages sont rangés en JSON dans {@code setting.json}, sur l'appareil de chaque utilisateur : les
 * noms des champs de {@link ModelSetting} sont les clés du fichier, et une mise à jour de l'application
 * doit relire à l'identique ce que la version précédente a écrit. Renommer un champ sans garder son nom
 * de fichier ferait repartir tous les réglages de zéro, sans une erreur.
 *
 * <p>Les chaînes ci-dessous sont ce que le modèle d'origine écrit (noms capitalisés {@code Design},
 * {@code Son}, {@code Reselect}, {@code CompressImage}, {@code time_Refresh}, et deux champs que rien ne
 * lit : {@code modeFriend} et {@code notificationExterne}). Les champs du modèle sont en camelCase mais
 * gardent ces clés ({@code @SerializedName}) ; {@code modeFriend}, retiré parce que personne ne le lisait,
 * se lit encore sans erreur et ne s'écrit plus ; {@code Reselect} de même (owner, 2026-12-06: the switch did nothing).
 */
public class ModelSettingJsonTest {

    /**
     * Un fichier de réglages d'une installation qui a tout changé : aucune valeur n'est celle par défaut,
     * pour qu'une clé relue sous un autre nom se voie.
     */
    private static final String STORED_ALL_CHANGED = "{\"Design\":false,\"startWebSocket\":false,"
            + "\"modeFriend\":true,\"Son\":false,\"notificationExterne\":true,\"firstRead\":true,"
            + "\"autoTime\":false,\"Reselect\":true,\"CompressImage\":false,\"time_Refresh\":60,"
            + "\"sizeImport\":20,\"colorTheme\":-16711936,\"urlBase\":\"beta\"}";

    /**
     * Ce que le modèle d'origine écrit pour un utilisateur qui n'a rien changé.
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
        // le serveur par défaut dépend de la version (alpha en débogage, release sinon)
        final JsonObject expected = withoutModeFriend(STORED_DEFAULTS);
        expected.addProperty("urlBase", enumUrlBase.byDefault().name());
        // ajouté le 2026-11-09 : les alertes faibles, reçues par défaut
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
        // une installation qui a déjà écrit « release » ne change pas de serveur à la mise à jour
        final ModelSetting setting = new Gson().fromJson("{\"urlBase\":\"release\"}", ModelSetting.class);

        assertEquals(enumUrlBase.release, setting.getUrlBase());
    }

    @Test
    public void lesCleDuFichierSontCellesDAvant() {
        // la liste complète, dans l'ordre où le modèle d'origine les écrit : un champ renommé ou ajouté se voit
        assertEquals("[Design, startWebSocket, weakAlerts, Son, notificationExterne, firstRead, autoTime,"
                        + " CompressImage, time_Refresh, sizeImport, colorTheme, urlBase]",
                json(new Gson().toJson(new ModelSetting())).keySet().toString());
    }

    @Test
    public void unFichierRelutPuisReecritResteIdentique() {
        final Gson gson = new Gson();

        // un fichier d'avant les alertes faibles les reçoit (valeur par défaut) et l'écrit désormais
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
        // une version plus ancienne n'avait pas tous les champs : les absents gardent leur valeur par défaut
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
