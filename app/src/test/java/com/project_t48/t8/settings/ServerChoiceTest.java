package com.project_t48.t8.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.enumClass.enumUrlBase;

import org.junit.Test;

/**
 * Le serveur que T8 appelle : l'un des trois de T8, ou l'adresse saisie, et jamais une adresse que T7 refuserait.
 */
public class ServerChoiceTest {

    @Test
    public void lesServeursDeT8SontCeuxDeLEnumeration() {
        for (enumUrlBase server : new enumUrlBase[]{enumUrlBase.release, enumUrlBase.beta, enumUrlBase.alpha}) {
            assertEquals(server.getValue(), ServerChoice.baseUrl(server, null, enumUrlBase.alpha));
            // une adresse saisie ne sert à rien tant que « personnalisé » n'est pas choisi
            assertEquals(server.getValue(), ServerChoice.baseUrl(server, "https://hif.exemple.org/", enumUrlBase.alpha));
        }
    }

    @Test
    public void aServerIsChosenOnlyWithAReadableAddressForACustomOne() {
        assertFalse("nothing chosen: the default server of the build", ServerChoice.chosen(null, null));
        assertTrue(ServerChoice.chosen(enumUrlBase.alpha, null));
        assertTrue(ServerChoice.chosen(enumUrlBase.custom, "https://hif.exemple.org/"));
        assertFalse(ServerChoice.chosen(enumUrlBase.custom, ""));
        assertFalse(ServerChoice.chosen(enumUrlBase.custom, "http://hif.exemple.org"));
    }

    @Test
    public void theMasterServerIsAskedBeforeAnyCallWithoutAServerOfItsOwn() {
        // a new installation, whatever it holds
        assertTrue(ServerChoice.mustAskMaster(true, true, true));
        // kept from an older T8 or signed out, nothing chosen: no call to the default server
        assertTrue(ServerChoice.mustAskMaster(false, false, false));
        // a server chosen in the settings
        assertFalse(ServerChoice.mustAskMaster(false, true, false));
        // a signed-in account keeps the server it lives on
        assertFalse(ServerChoice.mustAskMaster(false, false, true));
    }

    @Test
    public void leServeurPersonnaliseEstSonAdresse() {
        assertEquals("https://hif.exemple.org:8443/",
                ServerChoice.baseUrl(enumUrlBase.custom, "https://hif.exemple.org:8443/", enumUrlBase.alpha));
        // même une adresse que le fichier porte mal ramenée est lue
        assertEquals("https://hif.exemple.org/", ServerChoice.baseUrl(enumUrlBase.custom, "HIF.exemple.org", enumUrlBase.alpha));
    }

    @Test
    public void unServeurPersonnaliseSansAdresseLisibleRetombeSurLeParDefaut() {
        for (String broken : new String[]{null, "", "  ", "http://hif.exemple.org", "hif.exemple.org/x", "a b"}) {
            assertEquals(String.valueOf(broken), enumUrlBase.release.getValue(),
                    ServerChoice.baseUrl(enumUrlBase.custom, broken, enumUrlBase.release));
        }
    }

    @Test
    public void unFichierSansChoixPrendLeServeurParDefaut() {
        assertEquals(enumUrlBase.alpha.getValue(), ServerChoice.baseUrl(null, null, enumUrlBase.alpha));
    }

    @Test
    public void touteAdresseRenduePasseLeControleDeT7() {
        // T7 refuse ce qui ne commence pas par https:// ; tout ce que le choix rend doit passer chez lui
        for (enumUrlBase server : enumUrlBase.values()) {
            final String url = ServerChoice.baseUrl(server, "hif.exemple.org", enumUrlBase.byDefault());
            assertTrue(server + " -> " + url, url.startsWith("https://") && url.endsWith("/"));
        }
    }
}
