package com.project_t48.t8.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.project_t48.t8.enumClass.enumSetting;
import com.project_t48.t8.enumClass.enumUrlBase;
import com.project_t48.t8.fonction.ThemeChoice;
import com.project_t48.t8.model.ModelSetting;

import org.junit.Test;

/**
 * Chaque réglage change le champ du modèle qui porte son nom, et lui seul : l'ancien écran enregistrait
 * le réglage « notification externe » quand on touchait à la case « son » (FR-46), une faute que le
 * {@code switch} d'origine laissait passer parce qu'aucun test ne le lisait.
 */
public class SettingChangeTest {

    private static String json(ModelSetting setting) {
        return new Gson().toJson(setting);
    }

    @Test
    public void leSonChangeLeSonEtPasLaNotificationExterne() {
        final ModelSetting setting = new ModelSetting();

        SettingChange.apply(setting, enumSetting.son, false);

        assertFalse(setting.isSon());
        assertFalse(setting.isNotificationExterne());
    }

    @Test
    public void chaqueReglageBooleenChangeSonChampEtRienDAutre() {
        final Object[][] cases = {
                {enumSetting.son, "Son"},
                {enumSetting.notificationExterne, "notificationExterne"},
                {enumSetting.autoTime, "autoTime"},
                {enumSetting.reselect, "Reselect"},
                {enumSetting.compressImage, "CompressImage"},
                {enumSetting.startAutoWebSocket, "startWebSocket"},
        };
        for (Object[] oneCase : cases) {
            final ModelSetting before = new ModelSetting();
            final ModelSetting after = new ModelSetting();
            final String fileKey = (String) oneCase[1];
            final boolean opposite = !new Gson().toJsonTree(before).getAsJsonObject().get(fileKey).getAsBoolean();

            final boolean purge = SettingChange.apply(after, (enumSetting) oneCase[0], opposite);

            assertFalse(fileKey, purge);
            final var changed = new Gson().toJsonTree(after).getAsJsonObject();
            final var original = new Gson().toJsonTree(before).getAsJsonObject();
            for (String key : original.keySet()) {
                if (key.equals(fileKey)) {
                    assertEquals(key, opposite, changed.get(key).getAsBoolean());
                } else {
                    assertEquals(key, original.get(key), changed.get(key));
                }
            }
        }
    }

    @Test
    public void leThemeChangeThemeModeEtSuitDesign() {
        final ModelSetting setting = new ModelSetting();

        assertFalse(SettingChange.apply(setting, enumSetting.themeMode, "system"));
        assertEquals(ThemeChoice.SYSTEM, setting.getThemeChoice());
        assertEquals("system", setting.getThemeMode());
        assertFalse(setting.isDesign());

        SettingChange.apply(setting, enumSetting.themeMode, "dark");
        assertEquals(ThemeChoice.DARK, setting.getThemeChoice());
        assertTrue(setting.isDesign());

        SettingChange.apply(setting, enumSetting.themeMode, "light");
        assertEquals(ThemeChoice.LIGHT, setting.getThemeChoice());
        assertFalse(setting.isDesign());
    }

    @Test
    public void lesReglagesEntiersChangentLeurChamp() {
        final ModelSetting setting = new ModelSetting();

        assertFalse(SettingChange.apply(setting, enumSetting.timeSpinner, 60));
        assertFalse(SettingChange.apply(setting, enumSetting.colorTheme, -16711936));

        assertEquals(60, setting.getTimeRefresh());
        assertEquals(-16711936, setting.getColorTheme());
        assertEquals(45, setting.getSizeImport());
    }

    @Test
    public void changerLaTailleDImportationDemandeLaPurge() {
        final ModelSetting setting = new ModelSetting();

        assertTrue(SettingChange.apply(setting, enumSetting.sizeImport, 20));

        assertEquals(20, setting.getSizeImport());
    }

    @Test
    public void unReglageInchangeNeDemandePasLaPurge() {
        final ModelSetting setting = new ModelSetting();

        assertFalse(SettingChange.apply(setting, enumSetting.sizeImport, 45));

        assertEquals(45, setting.getSizeImport());
    }

    @Test
    public void uneValeurAbsenteNeChangeRien() {
        final ModelSetting setting = new ModelSetting();
        final String before = json(setting);

        for (enumSetting key : enumSetting.values()) {
            assertFalse(key.name(), SettingChange.apply(setting, key, null));
        }

        assertEquals(before, json(setting));
    }

    @Test
    public void leServeurChoisiChangeLaBaseEtNePurgeRien() {
        final ModelSetting setting = new ModelSetting();
        setting.setUrlBase(enumUrlBase.beta);

        assertFalse(SettingChange.apply(setting, enumSetting.urlBase, enumUrlBase.alpha));
        assertEquals(enumUrlBase.alpha, setting.getUrlBase());

        assertFalse(SettingChange.apply(setting, enumSetting.urlBase, enumUrlBase.custom));
        assertEquals(enumUrlBase.custom, setting.getUrlBase());
        assertNull(setting.getCustomServer());
    }

    @Test
    public void lAdresseDuServeurPersonnaliseEstGardeeRamenee() {
        final ModelSetting setting = new ModelSetting();

        SettingChange.apply(setting, enumSetting.customServer, "  HIF.exemple.org:443 ");

        assertEquals("https://hif.exemple.org/", setting.getCustomServer());
        assertEquals(enumUrlBase.byDefault(), setting.getUrlBase());
    }

    @Test
    public void uneAdresseQuiNeSLitPasNEstJamaisGardee() {
        final ModelSetting setting = new ModelSetting();
        SettingChange.apply(setting, enumSetting.customServer, "hif.exemple.org");

        for (String refused : new String[]{"http://hif.exemple.org", "ftp://x", "hif.exemple.org/chemin", "a@b",
                "a b", "hif.exemple.org:0", "999.1.1.1"}) {
            SettingChange.apply(setting, enumSetting.customServer, refused);
            assertEquals(refused, "https://hif.exemple.org/", setting.getCustomServer());
        }
    }

    @Test
    public void uneAdresseVideEffaceLAdresse() {
        final ModelSetting setting = new ModelSetting();
        SettingChange.apply(setting, enumSetting.customServer, "hif.exemple.org");

        SettingChange.apply(setting, enumSetting.customServer, "  ");

        assertNull(setting.getCustomServer());
    }

    @Test
    public void aPageDeclinesItsKindAndTakesItBackAndTheListLeavesTheFileOnceEmpty() {
        final ModelSetting setting = new ModelSetting();
        assertFalse(json(setting).contains("declinedAlerts"));

        SettingChange.apply(setting, enumSetting.declinedAlert,
                new com.project_t48.t8.alerts.AlertChoice("eventReminder", true));
        SettingChange.apply(setting, enumSetting.declinedAlert,
                new com.project_t48.t8.alerts.AlertChoice("eventReminder", true));
        SettingChange.apply(setting, enumSetting.declinedAlert,
                new com.project_t48.t8.alerts.AlertChoice("eventRequest", true));
        assertEquals(java.util.Set.of("eventReminder", "eventRequest"), setting.getDeclinedAlerts());
        // the global setting is another thing
        assertTrue(setting.isWeakAlerts());
        // the drafts are shared by default (defect D15), until the person chooses
        assertTrue(setting.isShareDrafts());
        SettingChange.apply(setting, enumSetting.shareDrafts, false);
        org.junit.Assert.assertFalse(setting.isShareDrafts());
        SettingChange.apply(setting, enumSetting.shareDrafts, true);
        assertTrue(setting.isShareDrafts());

        SettingChange.apply(setting, enumSetting.declinedAlert,
                new com.project_t48.t8.alerts.AlertChoice("eventReminder", false));
        SettingChange.apply(setting, enumSetting.declinedAlert,
                new com.project_t48.t8.alerts.AlertChoice("eventRequest", false));
        assertTrue(setting.getDeclinedAlerts().isEmpty());
        assertFalse(json(setting).contains("declinedAlerts"));
    }

    @Test
    public void lAdresseDuServeurPersonnaliseAbsenteDuFichierNEstPasEcrite() {
        // Gson n'écrit pas un champ nul : un fichier d'avant ce réglage garde exactement ses clés
        assertFalse(json(new ModelSetting()).contains("customServer"));
    }
}
