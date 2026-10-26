package com.project_t48.t8.chat;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.recyclerview.widget.RecyclerView;

import org.junit.Test;

/**
 * Quand la liste des messages remontée jusqu'en haut va chercher les anciens messages.
 */
public class LoadMoreScrollListenerTest {

    private static final int IDLE = RecyclerView.SCROLL_STATE_IDLE;

    @Test
    public void laListeArreteeEnHautAvecAssezDeLignesCharge() {
        assertTrue(LoadMoreScrollListener.shouldLoad(IDLE, false, 0, 15, true));
        assertTrue(LoadMoreScrollListener.shouldLoad(IDLE, false, 0, 200, true));
    }

    @Test
    public void unDefilementEnCoursNeChargePas() {
        assertFalse(LoadMoreScrollListener.shouldLoad(RecyclerView.SCROLL_STATE_DRAGGING, false, 0, 50, true));
        assertFalse(LoadMoreScrollListener.shouldLoad(RecyclerView.SCROLL_STATE_SETTLING, false, 0, 50, true));
    }

    @Test
    public void unChargementEnCoursEmpecheLeSuivant() {
        assertFalse(LoadMoreScrollListener.shouldLoad(IDLE, true, 0, 50, true));
    }

    @Test
    public void ilFautQueLePremierElementSoitEntierementVisible() {
        assertFalse(LoadMoreScrollListener.shouldLoad(IDLE, false, 1, 50, true));
        assertFalse(LoadMoreScrollListener.shouldLoad(IDLE, false, RecyclerView.NO_POSITION, 50, true));
    }

    @Test
    public void uneListeCourteTientALEcranEtNeChargePas() {
        assertFalse(LoadMoreScrollListener.shouldLoad(IDLE, false, 0, 14, true));
        assertFalse(LoadMoreScrollListener.shouldLoad(IDLE, false, 0, 0, true));
    }

    @Test
    public void sansEcouteurRienNeSeCharge() {
        assertFalse(LoadMoreScrollListener.shouldLoad(IDLE, false, 0, 50, false));
    }
}
