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
        assertTrue(LoadMoreScrollListener.shouldLoad(IDLE, false, 0, 15, true, false));
        assertTrue(LoadMoreScrollListener.shouldLoad(IDLE, false, 0, 200, true, false));
    }

    @Test
    public void unDefilementEnCoursNeChargePas() {
        assertFalse(LoadMoreScrollListener.shouldLoad(RecyclerView.SCROLL_STATE_DRAGGING, false, 0, 50, true, false));
        assertFalse(LoadMoreScrollListener.shouldLoad(RecyclerView.SCROLL_STATE_SETTLING, false, 0, 50, true, false));
    }

    @Test
    public void unChargementEnCoursEmpecheLeSuivant() {
        assertFalse(LoadMoreScrollListener.shouldLoad(IDLE, true, 0, 50, true, false));
    }

    @Test
    public void ilFautQueLePremierElementSoitEntierementVisible() {
        assertFalse(LoadMoreScrollListener.shouldLoad(IDLE, false, 1, 50, true, false));
        assertFalse(LoadMoreScrollListener.shouldLoad(IDLE, false, RecyclerView.NO_POSITION, 50, true, false));
    }

    @Test
    public void uneListeCourteTientALEcranEtNeChargePas() {
        assertFalse(LoadMoreScrollListener.shouldLoad(IDLE, false, 0, 14, true, false));
        assertFalse(LoadMoreScrollListener.shouldLoad(IDLE, false, 0, 0, true, false));
    }

    @Test
    public void aShortListThatScrollsAllTheSameAsksTheOlderPage() {
        // tall rows (media): fewer than MIN_ITEMS lines and still taller than the screen (owner, 2026-12-06)
        assertTrue(LoadMoreScrollListener.shouldLoad(IDLE, false, 0, 6, true, true));
        assertFalse(LoadMoreScrollListener.shouldLoad(IDLE, true, 0, 6, true, true));
        assertFalse(LoadMoreScrollListener.shouldLoad(IDLE, false, 1, 6, true, true));
    }

    @Test
    public void sansEcouteurRienNeSeCharge() {
        assertFalse(LoadMoreScrollListener.shouldLoad(IDLE, false, 0, 50, false, false));
    }
}
