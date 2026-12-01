package com.project_t48.t8.event;

import org.junit.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The calendar and the clock of the start of an event (part 7, « Fenêtre à vague »). */
public class StartRulesTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    @Test
    public void laSemaineCommenceAuPremierJourDemande() {
        final List<DayOfWeek> monday = StartRules.weekdays(DayOfWeek.MONDAY);
        assertEquals(7, monday.size());
        assertEquals(DayOfWeek.MONDAY, monday.get(0));
        assertEquals(DayOfWeek.SUNDAY, monday.get(6));
        final List<DayOfWeek> sunday = StartRules.weekdays(DayOfWeek.SUNDAY);
        assertEquals(DayOfWeek.SUNDAY, sunday.get(0));
        assertEquals(DayOfWeek.SATURDAY, sunday.get(6));
    }

    @Test
    public void unMoisEstEnSemainesEntieres() {
        // December 2026 starts on a Tuesday and has 31 days
        final List<LocalDate> cells = StartRules.monthCells(YearMonth.of(2026, 12), DayOfWeek.MONDAY);
        assertEquals(0, cells.size() % 7);
        assertNull(cells.get(0));
        assertEquals(LocalDate.of(2026, 12, 1), cells.get(1));
        assertEquals(35, cells.size());
        assertEquals(LocalDate.of(2026, 12, 31), cells.get(31));
        assertNull(cells.get(34));
        // February 2027 starts on a Monday: no empty cell before, four weeks exactly
        final List<LocalDate> february = StartRules.monthCells(YearMonth.of(2027, 2), DayOfWeek.MONDAY);
        assertEquals(28, february.size());
        assertEquals(LocalDate.of(2027, 2, 1), february.get(0));
        // a week starting on Sunday shifts it by one
        assertNull(StartRules.monthCells(YearMonth.of(2027, 2), DayOfWeek.SUNDAY).get(0));
    }

    @Test
    public void seulsLesJoursDeLAnneeSeChoisissent() {
        final LocalDate today = LocalDate.of(2026, 12, 1);
        final LocalDate last = today.plusDays(365);
        assertTrue(StartRules.selectable(today, today, last));
        assertTrue(StartRules.selectable(last, today, last));
        assertFalse(StartRules.selectable(today.minusDays(1), today, last));
        assertFalse(StartRules.selectable(last.plusDays(1), today, last));
    }

    @Test
    public void lesMinutesVontDeCinqEnCinq() {
        assertEquals(0, StartRules.stepped(0));
        assertEquals(0, StartRules.stepped(4));
        assertEquals(5, StartRules.stepped(5));
        assertEquals(55, StartRules.stepped(59));
        assertEquals(0, StartRules.stepped(-3));
        assertEquals(55, StartRules.stepped(75));
    }

    @Test
    public void lHeureOfferteEstLaProchaineHeurePleine() {
        final long now = ZonedDateTime.of(2026, 12, 1, 14, 37, 12, 0, PARIS).toInstant().toEpochMilli();
        assertEquals(LocalTime.of(15, 0), StartRules.initialTime(null, now, PARIS));
        assertEquals(LocalDate.of(2026, 12, 1), StartRules.initialDay(null, now, PARIS));
        final long chosen = ZonedDateTime.of(2026, 12, 24, 19, 42, 0, 0, PARIS).toInstant().toEpochMilli();
        assertEquals("le choix déjà fait, sur son pas", LocalTime.of(19, 40), StartRules.initialTime(chosen, now, PARIS));
        assertEquals(LocalDate.of(2026, 12, 24), StartRules.initialDay(chosen, now, PARIS));
    }

    @Test
    public void lInstantEstCeluiDuJourEtDeLHeure() {
        final long expected = ZonedDateTime.of(2027, 3, 28, 10, 15, 0, 0, PARIS).toInstant().toEpochMilli();
        assertEquals(expected, StartRules.millis(LocalDate.of(2027, 3, 28), 10, 15, PARIS));
    }
}
