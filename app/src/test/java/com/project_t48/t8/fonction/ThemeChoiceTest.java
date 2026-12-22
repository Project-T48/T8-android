package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.project_t48.t8.model.ModelSetting;

import org.junit.Test;

/**
 * The theme: follow the system by default, and taking over the settings files from before the choice, which only had
 * a {@code Design} boolean (true = dark): an installation that has a file keeps its look.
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
        // the original model wrote « dark » for someone who had changed nothing: this is what these installations see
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
            // the old boolean is still written, dark only for « dark »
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
