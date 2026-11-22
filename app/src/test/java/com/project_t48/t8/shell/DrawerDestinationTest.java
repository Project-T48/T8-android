package com.project_t48.t8.shell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.R;
import com.project_t48.t8.shell.DrawerController.Destination;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

/**
 * Les dix entrées du tiroir et leur identifiant de menu : une entrée touchée se reconnaît par son
 * identifiant, jamais par sa place dans la liste.
 */
public class DrawerDestinationTest {

    @Test
    public void lesDixEntreesSontDansLOrdreDuTiroir() {
        assertEquals(10, Destination.values().length);
        assertEquals(Destination.SELECT_GROUP, Destination.values()[0]);
        assertEquals(Destination.NEW_GROUP, Destination.values()[1]);
        assertEquals(Destination.MESH, Destination.values()[2]);
        assertEquals(Destination.NEWS, Destination.values()[3]);
        // the Alerts section (T8 beta57)
        assertEquals(Destination.ALERTS, Destination.values()[4]);
        // the other instances (T8 beta62)
        assertEquals(Destination.INSTANCES, Destination.values()[5]);
        // « Serveurs » (T8 beta72)
        assertEquals(Destination.SERVERS, Destination.values()[6]);
        assertEquals(Destination.SETTINGS, Destination.values()[7]);
        assertEquals(Destination.ACCOUNT, Destination.values()[8]);
        assertEquals(Destination.LOGOUT, Destination.values()[9]);
    }

    @Test
    public void chaqueEntreeSeRetrouveParSonIdentifiant() {
        for (Destination destination : Destination.values()) {
            assertEquals(destination, Destination.ofMenuItem(destination.menuItemId));
        }
    }

    @Test
    public void deuxEntreesNePartagentJamaisUnIdentifiant() {
        final Set<Integer> ids = new HashSet<>();
        for (Destination destination : Destination.values()) {
            assertTrue(destination.name(), ids.add(destination.menuItemId));
        }
    }

    @Test
    public void lesIdentifiantsDuXmlSontLesBons() {
        assertEquals(R.id.drawer_select_group, Destination.SELECT_GROUP.menuItemId);
        assertEquals(R.id.drawer_new_group, Destination.NEW_GROUP.menuItemId);
        assertEquals(R.id.drawer_news, Destination.NEWS.menuItemId);
        assertEquals(R.id.drawer_alerts, Destination.ALERTS.menuItemId);
        assertEquals(R.id.drawer_instances, Destination.INSTANCES.menuItemId);
        assertEquals(R.id.drawer_servers, Destination.SERVERS.menuItemId);
        assertEquals(R.id.drawer_settings, Destination.SETTINGS.menuItemId);
        assertEquals(R.id.drawer_account, Destination.ACCOUNT.menuItemId);
        assertEquals(R.id.drawer_logout, Destination.LOGOUT.menuItemId);
    }

    @Test
    public void unIdentifiantInconnuNEstAucuneEntree() {
        assertNull(Destination.ofMenuItem(0));
        assertNull(Destination.ofMenuItem(-1));
        // le groupe du menu et le tiroir lui-même ne sont pas des entrées
        assertNull(Destination.ofMenuItem(R.id.drawer_group));
        assertNull(Destination.ofMenuItem(R.id.left_drawer));
    }
}
