package com.project_t48.t8.survey;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** The results drawn as bars and the rows of a scale (part 8, « Barres de l'ambiance », « Micro-cartes + pastilles »). */
public class ResultBarsTest {

    @Test
    public void lesPartsSontDesPourcentagesEntiers() {
        assertEquals(0, ResultBars.percent(0, 12));
        assertEquals(0, ResultBars.percent(3, 0));
        assertEquals(50, ResultBars.percent(6, 12));
        assertEquals(67, ResultBars.percent(2, 3));
        assertEquals(100, ResultBars.percent(12, 12));
    }

    @Test
    public void laTeteEstCeQuiEstLePlusChoisi() {
        assertEquals(Set.of(), ResultBars.leaders(List.of(0, 0, 0)));
        assertEquals(Set.of(1), ResultBars.leaders(List.of(2, 5, 3)));
        assertEquals("une égalité met les deux en tête", Set.of(0, 2), ResultBars.leaders(List.of(4, 1, 4)));
    }

    @Test
    public void lesColonnesSeMesurentALaPlusHaute() {
        assertEquals(List.of(0f, 0f), ResultBars.columns(List.of(0, 0)));
        assertEquals(List.of(0.5f, 1f, 0.25f), ResultBars.columns(List.of(2, 4, 1)));
    }

    @Test
    public void laMoyenneEtSaPlaceSurLaBarre() {
        assertTrue(Double.isNaN(ResultBars.mean(List.of(0, 0, 0), 1)));
        // (1 × 1 + 1 × 2 + 3 × 3) over 5 answers on a scale of 1 to 3
        assertEquals(2.4, ResultBars.mean(List.of(1, 1, 3), 1), 1e-9);
        assertEquals(0.7f, ResultBars.meanPosition(2.4, 1, 3), 1e-6f);
        assertEquals(0f, ResultBars.meanPosition(Double.NaN, 1, 5), 0f);
        assertEquals("bornée", 1f, ResultBars.meanPosition(9, 1, 5), 0f);
        // a scale that starts below zero
        assertEquals(0.0, ResultBars.mean(List.of(1, 0, 1), -1), 1e-9);
    }

    @Test
    public void leClassementVaDuPrefereAuMoinsAime() {
        assertEquals(List.of(1, 2, 0), ResultBars.rankingOrder(Arrays.asList(2.6, 1.2, 2.2)));
        assertEquals("une égalité garde l'ordre", List.of(0, 1), ResultBars.rankingOrder(List.of(1.5, 1.5)));
        assertEquals(100, ResultBars.rankProgress(1, 4));
        assertEquals(0, ResultBars.rankProgress(4, 4));
        assertEquals(50, ResultBars.rankProgress(2.5, 4));
        assertEquals(100, ResultBars.rankProgress(1, 1));
    }

    @Test
    public void lesPastillesDeLEchelleTiennentEnRangees() {
        assertEquals(List.of(), ResultBars.scaleRows(0));
        assertEquals(List.of(2), ResultBars.scaleRows(2));
        assertEquals(List.of(6), ResultBars.scaleRows(6));
        assertEquals(List.of(4, 3), ResultBars.scaleRows(7));
        assertEquals(List.of(5, 5), ResultBars.scaleRows(10));
        assertEquals(List.of(6, 5), ResultBars.scaleRows(11));
    }
}
