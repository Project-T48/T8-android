package com.project_t48.t8.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
    public void laBaseDuServeurNEstPasUnReglageDeLEcran() {
        final ModelSetting setting = new ModelSetting();
        setting.setUrlBase(enumUrlBase.beta);

        assertFalse(SettingChange.apply(setting, enumSetting.urlBase, enumUrlBase.alpha));

        assertEquals(enumUrlBase.beta, setting.getUrlBase());
    }
}
