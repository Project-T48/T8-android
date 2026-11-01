package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.project_t48.t8.model.ModelSetting;

import org.junit.Test;

/**
 * Le thème : suivre le système par défaut, et la reprise des fichiers de réglages d'avant le choix, qui
 * n'avaient qu'un booléen {@code Design} (vrai = sombre) : une installation qui a un fichier garde son aspect.
 */
public class ThemeChoiceTest {

    private static ModelSetting file(String json) {
        return new Gson().fromJson(json, ModelSetting.class);
    }

    @Test
    public void lesValeursSontCellesDeLaListeDesReglages() {
        assertEquals("system", ThemeChoice.SYSTEM.value());
        assertEquals("light", ThemeChoice.LIGHT.value());
        assertEquals("dark", ThemeChoice.DARK.value());
        for (ThemeChoice choice : ThemeChoice.values()) assertEquals(choice, ThemeChoice.fromValue(choice.value()));
    }

    @Test
    public void uneValeurAbsenteOuInconnueSuitLeSysteme() {
        assertEquals(ThemeChoice.SYSTEM, ThemeChoice.fromValue(null));
        assertEquals(ThemeChoice.SYSTEM, ThemeChoice.fromValue(""));
        assertEquals(ThemeChoice.SYSTEM, ThemeChoice.fromValue("sepia"));
        assertEquals(ThemeChoice.SYSTEM, ThemeChoice.stored("sepia", true));
    }

    @Test
    public void sansFichierOnSuitLeSysteme() {
        assertEquals(ThemeChoice.SYSTEM, ModelSetting.themeChoiceOf(null));
    }

    @Test
    public void unFichierDAvantLeChoixGardeSonBooleenCommeChoixExplicite() {
        assertEquals(ThemeChoice.DARK, file("{\"Design\":true,\"Son\":false}").getThemeChoice());
        assertEquals(ThemeChoice.LIGHT, file("{\"Design\":false,\"Son\":false}").getThemeChoice());
        assertEquals(ThemeChoice.DARK, ModelSetting.themeChoiceOf(file("{\"Design\":true}")));
        assertEquals(ThemeChoice.LIGHT, ModelSetting.themeChoiceOf(file("{\"Design\":false}")));
    }

    @Test
    public void unFichierSansLaCleDesignGardeLeDefautDuModele() {
        // le modèle d'origine écrivait « sombre » pour qui n'avait rien changé : c'est ce que ces installations voient
        assertEquals(ThemeChoice.DARK, file("{\"Son\":false}").getThemeChoice());
    }

    @Test
    public void unThemeModeEcritFaitFoiSurLAncienBooleen() {
        assertEquals(ThemeChoice.SYSTEM, file("{\"Design\":true,\"themeMode\":\"system\"}").getThemeChoice());
        assertEquals(ThemeChoice.LIGHT, file("{\"Design\":true,\"themeMode\":\"light\"}").getThemeChoice());
        assertEquals(ThemeChoice.DARK, file("{\"Design\":false,\"themeMode\":\"dark\"}").getThemeChoice());
    }

    @Test
    public void unNouveauFichierNeFixePasThemeModeTantQueLeChoixNEstPasFait() {
        final JsonObject written = new Gson().toJsonTree(new ModelSetting()).getAsJsonObject();

        assertFalse(written.has("themeMode"));
    }

    @Test
    public void leChoixFaitUnAllerRetourParLeJson() {
        final Gson gson = new Gson();
        for (ThemeChoice choice : ThemeChoice.values()) {
            final ModelSetting setting = new ModelSetting();
            setting.setThemeChoice(choice);

            final ModelSetting read = gson.fromJson(gson.toJson(setting), ModelSetting.class);

            assertEquals(choice, read.getThemeChoice());
            assertEquals(choice.value(), gson.toJsonTree(read).getAsJsonObject().get("themeMode").getAsString());
            // l'ancien booléen reste écrit, sombre seulement pour « sombre »
            assertEquals(choice == ThemeChoice.DARK, read.isDesign());
        }
    }

    @Test
    public void unFichierRelutPuisReecritResteIdentique() {
        final Gson gson = new Gson();
        final String stored = "{\"Design\":false,\"themeMode\":\"system\",\"startWebSocket\":true}";

        final JsonObject again = gson.toJsonTree(gson.fromJson(stored, ModelSetting.class)).getAsJsonObject();

        assertEquals("system", again.get("themeMode").getAsString());
        assertTrue(again.has("Design"));
    }
}
