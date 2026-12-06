package com.project_t48.t8.shell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.shell.MainNavigation.Tab;

import org.junit.Test;

/** The tabs of the main screen (owner, 2026-11-30; the ephemeral group 2026-12-06) and what the back key does. */
public class MainNavigationTest {

    @Test
    public void lesOngletsDansLOrdreDeLaBarre() {
        assertEquals(5, Tab.values().length);
        assertEquals(Tab.GROUPS, Tab.values()[0]);
        assertEquals(Tab.EPHEMERAL, Tab.values()[1]);
        assertEquals(Tab.NEWS, Tab.values()[2]);
        assertEquals(Tab.ALERTS, Tab.values()[3]);
        assertEquals(Tab.ME, Tab.values()[4]);
    }

    /** « gone = pas de groupe, visible = un groupe » (owner, 2026-12-06). */
    @Test
    public void lOngletEphemereSuitLeGroupeDuCompte() {
        final MainNavigation navigation = new MainNavigation();
        navigation.root(Tab.EPHEMERAL);
        assertFalse(navigation.leavesEphemeral(true));
        assertTrue("le groupe n'est plus là : l'onglet disparaît", navigation.leavesEphemeral(false));
        navigation.root(Tab.NEWS);
        assertFalse(navigation.leavesEphemeral(false));
    }

    @Test
    public void unGroupeEphemereCreeDepuisLePlusDevientSonOnglet() {
        final MainNavigation navigation = new MainNavigation();
        navigation.page(Tab.GROUPS);
        assertTrue(navigation.entersEphemeral(true, true));
        assertFalse("pas encore de groupe", navigation.entersEphemeral(false, true));
        assertFalse("une autre page des groupes", navigation.entersEphemeral(true, false));
        navigation.root(Tab.GROUPS);
        assertFalse("la liste des groupes reste", navigation.entersEphemeral(true, true));
        navigation.page(Tab.ME);
        assertFalse(navigation.entersEphemeral(true, true));
    }

    @Test
    public void lEcranSOuvreSurLesGroupes() {
        final MainNavigation navigation = new MainNavigation();
        assertEquals(Tab.GROUPS, navigation.tab());
        assertTrue(navigation.atRoot());
        assertFalse(navigation.backToRoot());
    }

    @Test
    public void unePageRevientALaRacineDeSonOnglet() {
        final MainNavigation navigation = new MainNavigation();
        navigation.page(Tab.ME);
        assertTrue(navigation.backToRoot());
        navigation.root(navigation.tab());
        assertEquals(Tab.ME, navigation.tab());
        assertFalse("à la racine, la règle des deux appuis", navigation.backToRoot());
    }

    @Test
    public void uneRotationGardeLOngletEtLaPage() {
        for (Tab tab : Tab.values()) {
            for (boolean page : new boolean[]{false, true}) {
                final MainNavigation before = new MainNavigation();
                if (page) before.page(tab);
                else before.root(tab);
                final MainNavigation after = new MainNavigation();
                after.restore(before.save());
                assertEquals(tab, after.tab());
                assertEquals(!page, after.atRoot());
            }
        }
        final MainNavigation unknown = new MainNavigation();
        unknown.restore(99);
        assertEquals(Tab.GROUPS, unknown.tab());
        assertTrue(unknown.atRoot());
    }
}
