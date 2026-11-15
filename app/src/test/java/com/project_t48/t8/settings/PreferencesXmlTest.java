package com.project_t48.t8.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.model.ModelSetting;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

import javax.xml.parsers.DocumentBuilderFactory;

/**
 * {@code res/xml/preferences.xml} et le magasin de données se répondent : une clé écrite d'une façon dans
 * l'un et d'une autre dans l'autre ne plante pas à la compilation, seulement à l'ouverture de l'écran des
 * réglages. Les tableaux des périodes de rafraîchissement se suivent (FR-43).
 */
public class PreferencesXmlTest {

    private static final String APP = "http://schemas.android.com/apk/res-auto";
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";

    private static Document read(String relative) throws Exception {
        Path module = new File("src/main").toPath();
        if (!Files.isDirectory(module)) module = new File("app/src/main").toPath();
        final DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        return factory.newDocumentBuilder().parse(module.resolve(relative).toFile());
    }

    /**
     * Les préférences de l'écran : clé → nom de la balise.
     */
    private static Map<String, String> preferences() throws Exception {
        final Map<String, String> tags = new TreeMap<>();
        final NodeList all = read("res/xml/preferences.xml").getElementsByTagName("*");
        for (int i = 0; i < all.getLength(); i++) {
            final Element element = (Element) all.item(i);
            final String key = element.getAttributeNS(APP, "key");
            // kept elsewhere than in the store (the city, kept by HiF: CARTE.md §3.1)
            if ("false".equals(element.getAttributeNS(ANDROID, "persistent"))) continue;
            if (!key.isEmpty()) tags.put(key, element.getTagName());
        }
        return tags;
    }

    private static List<String> items(String arrayName) throws Exception {
        final NodeList arrays = read("res/values/strings.xml").getElementsByTagName("string-array");
        for (int i = 0; i < arrays.getLength(); i++) {
            final Element array = (Element) arrays.item(i);
            if (!array.getAttribute("name").equals(arrayName)) continue;
            final List<String> items = new ArrayList<>();
            final NodeList nodes = array.getElementsByTagName("item");
            for (int j = 0; j < nodes.getLength(); j++) items.add(nodes.item(j).getTextContent().trim());
            return items;
        }
        throw new AssertionError("tableau absent : " + arrayName);
    }

    @Test
    public void lesCleDuFichierXmlSontCellesDuMagasin() throws Exception {
        assertEquals(SettingsDataStore.keys(), new TreeSet<>(preferences().keySet()));
    }

    @Test
    public void chaquePreferenceLitSonReglageAvecLeTypeQuIlLuiDonne() throws Exception {
        final SettingsDataStore store = new SettingsDataStore(new FakeSettings());

        for (Map.Entry<String, String> preference : preferences().entrySet()) {
            final String key = preference.getKey();
            switch (preference.getValue()) {
                case "SwitchPreferenceCompat":
                    store.getBoolean(key, false);
                    break;
                case "SeekBarPreference":
                case "com.project_t48.t8.settings.AccentColorPreference":
                    store.getInt(key, 0);
                    break;
                case "ListPreference":
                case "EditTextPreference":
                    store.getString(key, null);
                    break;
                default:
                    throw new AssertionError(key + " : balise inconnue " + preference.getValue());
            }
        }
    }

    @Test
    public void lesPeriodesDeRafraichissementSontDesSecondesEnOrdreAvecLeurLibelle() throws Exception {
        final List<String> labels = items("setting_refresh_entries");
        final List<String> values = items("setting_refresh_values");

        assertEquals(labels.size(), values.size());
        int previous = 0;
        for (String value : values) {
            final int seconds = Integer.parseInt(value);
            assertTrue(value, seconds > previous);
            previous = seconds;
        }
        // la période par défaut du modèle doit être l'une des valeurs proposées
        assertTrue(values.contains(String.valueOf(new ModelSetting().getTimeRefresh())));
    }

    @Test
    public void laTailleDImportationParDefautEstDansLesBornesDuCurseur() throws Exception {
        final Element seekBar = (Element) read("res/xml/preferences.xml").getElementsByTagName("SeekBarPreference").item(0);
        final int min = Integer.parseInt(seekBar.getAttributeNS(APP, "min"));
        final int max = Integer.parseInt(seekBar.getAttributeNS(ANDROID, "max"));
        final int size = new ModelSetting().getSizeImport();

        assertTrue(min + " <= " + size + " <= " + max, min <= size && size <= max);
    }
}
