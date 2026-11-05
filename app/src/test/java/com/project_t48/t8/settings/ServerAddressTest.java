package com.project_t48.t8.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * L'adresse du serveur qu'un utilisateur saisit pour héberger lui-même HiF : ce qui est accepté est ramené à la
 * forme que T7 attend, tout le reste est refusé avec sa raison.
 */
public class ServerAddressTest {

    private static String url(String input) {
        final ServerAddress.Result result = ServerAddress.check(input);
        assertTrue(input + " -> " + result, result.valid());
        assertNull(result.problem());
        return result.url();
    }

    private static ServerAddress.Problem problem(String input) {
        final ServerAddress.Result result = ServerAddress.check(input);
        assertFalse(input + " -> " + result, result.valid());
        assertNull(result.url());
        return result.problem();
    }

    @Test
    public void unHoteSansSchemaEstEnHttps() {
        assertEquals("https://hif.exemple.org/", url("hif.exemple.org"));
        assertEquals("https://hif.exemple.org/", url("https://hif.exemple.org"));
        assertEquals("https://hif.exemple.org/", url("https://hif.exemple.org/"));
        assertEquals("https://hif.exemple.org/", url("  hif.exemple.org/  "));
        assertEquals("https://localhost/", url("localhost"));
    }

    @Test
    public void lHoteSEcritEnMinuscules() {
        assertEquals("https://hif.exemple.org/", url("HiF.Exemple.ORG"));
        assertEquals("https://hif.exemple.org/", url("HTTPS://hif.exemple.org"));
    }

    @Test
    public void lePortSeGardeSauLePortDeHttps() {
        assertEquals("https://hif.exemple.org:8443/", url("hif.exemple.org:8443"));
        assertEquals("https://hif.exemple.org:8443/", url("https://hif.exemple.org:8443/"));
        assertEquals("https://hif.exemple.org/", url("hif.exemple.org:443"));
        assertEquals("https://hif.exemple.org:1/", url("hif.exemple.org:1"));
        assertEquals("https://hif.exemple.org:65535/", url("hif.exemple.org:65535"));
    }

    @Test
    public void uneAdresseIpv4EstAcceptee() {
        assertEquals("https://192.168.1.20:8025/", url("192.168.1.20:8025"));
        assertEquals("https://10.0.0.5/", url("https://10.0.0.5"));
    }

    @Test
    public void uneAdresseIpv6DoitEtreEntreCrochets() {
        assertEquals("https://[::1]/", url("[::1]"));
        assertEquals("https://[fe80::1]:8443/", url("https://[FE80::1]:8443/"));
        assertEquals("https://[2001:db8:0:0:0:0:0:1]/", url("[2001:db8:0:0:0:0:0:1]"));

        assertEquals(ServerAddress.Problem.HOST, problem("::1"));
        assertEquals(ServerAddress.Problem.HOST, problem("fe80::1:8443"));
        assertEquals(ServerAddress.Problem.HOST, problem("[::1"));
        assertEquals(ServerAddress.Problem.HOST, problem("[:::1]"));
        assertEquals(ServerAddress.Problem.HOST, problem("[1::2::3]"));
        assertEquals(ServerAddress.Problem.HOST, problem("[12345::1]"));
        assertEquals(ServerAddress.Problem.HOST, problem("[1:2:3:4:5:6:7]"));
        assertEquals(ServerAddress.Problem.HOST, problem("[g::1]"));
        assertEquals(ServerAddress.Problem.HOST, problem("[::1]x"));
    }

    @Test
    public void unSchemaEnClairEstRefuse() {
        assertEquals(ServerAddress.Problem.NOT_HTTPS, problem("http://hif.exemple.org"));
        assertEquals(ServerAddress.Problem.NOT_HTTPS, problem("HTTP://hif.exemple.org"));
        assertEquals(ServerAddress.Problem.NOT_HTTPS, problem("ws://hif.exemple.org"));
        assertEquals(ServerAddress.Problem.NOT_HTTPS, problem("ftp://hif.exemple.org"));
        assertEquals(ServerAddress.Problem.NOT_HTTPS, problem("httpss://hif.exemple.org"));
    }

    @Test
    public void rienDeSaisiEstRefuse() {
        assertEquals(ServerAddress.Problem.EMPTY, problem(null));
        assertEquals(ServerAddress.Problem.EMPTY, problem(""));
        assertEquals(ServerAddress.Problem.EMPTY, problem("   "));
        assertEquals(ServerAddress.Problem.HOST, problem("https://"));
        assertEquals(ServerAddress.Problem.HOST, problem("/"));
    }

    @Test
    public void unCheminUneRequeteOuUnFragmentSontRefuses() {
        assertEquals(ServerAddress.Problem.PATH, problem("hif.exemple.org/api"));
        assertEquals(ServerAddress.Problem.PATH, problem("https://hif.exemple.org/api/"));
        assertEquals(ServerAddress.Problem.PATH, problem("hif.exemple.org?x=1"));
        assertEquals(ServerAddress.Problem.PATH, problem("hif.exemple.org#haut"));
        assertEquals(ServerAddress.Problem.PATH, problem("hif.exemple.org:8443/api"));
    }

    @Test
    public void unIdentifiantDevantLHoteEstRefuse() {
        // https://hif.exemple.org@pirate.net est joint à pirate.net, pas à hif.exemple.org
        assertEquals(ServerAddress.Problem.USER_INFO, problem("https://hif.exemple.org@pirate.net"));
        assertEquals(ServerAddress.Problem.USER_INFO, problem("nom:mdp@hif.exemple.org"));
    }

    @Test
    public void unHoteQuiNEnEstPasUnEstRefuse() {
        for (String bad : new String[]{"hif exemple.org", "hif..exemple.org", ".exemple.org", "exemple.org.", "-hif.org",
                "hif-.org", "hif_exemple.org", "hif.exemple.org!", "hïf.exemple.org", "1.2.3", "999.1.1.1",
                "1.2.3.4.5", "256.1.1.1", "a".repeat(64) + ".org"}) {
            assertEquals(bad, ServerAddress.Problem.HOST, problem(bad));
        }
    }

    @Test
    public void unPortQuiNEstPasUnNombreDeUnASoixanteCinqMilleEstRefuse() {
        for (String bad : new String[]{"hif.exemple.org:0", "hif.exemple.org:65536", "hif.exemple.org:-1",
                "hif.exemple.org:80.5", "hif.exemple.org:", "hif.exemple.org:http", "hif.exemple.org:1e3",
                "hif.exemple.org:123456"}) {
            assertEquals(bad, ServerAddress.Problem.PORT, problem(bad));
        }
    }

    @Test
    public void uneAdresseDejaRamenneeResteIdentique() {
        for (String input : new String[]{"hif.exemple.org", "https://[::1]:9000", "10.0.0.5:8025"}) {
            final String once = url(input);
            assertEquals(once, url(once));
        }
    }

    @Test
    public void lAutoriteSeLitSansSchemaNiBarreFinale() {
        assertEquals("hif.exemple.org:8443", ServerAddress.authority("https://hif.exemple.org:8443/"));
        assertEquals("[::1]", ServerAddress.authority("https://[::1]/"));
    }
}
