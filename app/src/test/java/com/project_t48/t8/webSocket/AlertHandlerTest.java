package com.project_t48.t8.webSocket;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.session.FakeUserDirectory;
import com.projectt48.T6.model.modelCircleChange;
import com.projectt48.T6.model.modelUserWs;

import org.junit.Test;

import java.util.List;

/**
 * Ce que l'application garde d'une alerte {@code circleChange} vérifiée, et qu'une alerte ne se traite qu'une fois.
 */
public class AlertHandlerTest {

    private final FakeUserDirectory users = new FakeUserDirectory();

    @Test
    public void lesProfilsConnusPrennentLeCercleEtLaDureeDeHiF() {
        final modelUserWs ada = users.add("ada", "Ada");
        ada.setIdCircle("origin");
        ada.setTimeDisplay(7_200_000L);

        final int updated = AlertHandler.apply(new modelCircleChange(List.of(
                new modelCircleChange.Entry("ada", "esZ6eR29", 14_400_000L),
                new modelCircleChange.Entry("unknown", "esZ6eR29", 14_400_000L))), users);

        assertEquals("un compte que l'application ne connaît pas attend son profil", 1, updated);
        assertEquals("esZ6eR29", ada.getIdCircle());
        assertEquals(14_400_000L, ada.getTimeDisplay());
        assertTrue("rien n'est demandé au serveur", users.requested.isEmpty());
    }

    @Test
    public void unCorpsAbsentNeChangeRien() {
        assertEquals(0, AlertHandler.apply(null, users));
        assertEquals(0, AlertHandler.apply(new modelCircleChange(null), users));
    }

    @Test
    public void uneAlerteNeSeTraiteQuUneFois() {
        final String id = "alert-" + System.nanoTime();
        assertTrue(AlertHandler.firstTime(id));
        assertFalse(AlertHandler.firstTime(id));
        assertTrue("sans identifiant, rien à comparer", AlertHandler.firstTime(null));
    }
}
