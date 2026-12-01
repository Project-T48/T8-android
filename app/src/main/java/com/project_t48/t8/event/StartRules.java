package com.project_t48.t8.event;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The calendar and the clock of the start of an event (part 7; owner, 2026-12-01: « Fenêtre à vague »), without
 * Android: the weeks of a month, the days that may be chosen, the time offered first.
 */
final class StartRules {

    /** The minutes offered, five by five: twelve chips, two rows. */
    static final int MINUTE_STEP = 5;

    private StartRules() {
    }

    /** The seven days of a week in the order of the calendar, starting on {@code firstDay}. */
    @NonNull
    static List<DayOfWeek> weekdays(@NonNull DayOfWeek firstDay) {
        final List<DayOfWeek> days = new ArrayList<>();
        for (int i = 0; i < 7; i++) days.add(firstDay.plus(i));
        return days;
    }

    /**
     * The days of {@code month} laid in whole weeks starting on {@code firstDay}: {@code null} before the first and
     * after the last, as many weeks as the month needs (four to six).
     */
    @NonNull
    static List<LocalDate> monthCells(@NonNull YearMonth month, @NonNull DayOfWeek firstDay) {
        final List<LocalDate> cells = new ArrayList<>();
        final LocalDate first = month.atDay(1);
        final int before = Math.floorMod(first.getDayOfWeek().getValue() - firstDay.getValue(), 7);
        cells.addAll(Collections.nCopies(before, null));
        for (int day = 1; day <= month.lengthOfMonth(); day++) cells.add(month.atDay(day));
        while (cells.size() % 7 != 0) cells.add(null);
        return cells;
    }

    /** May this day be chosen: from today to the last day allowed (the start is in the year, EventRules). */
    static boolean selectable(@NonNull LocalDate day, @NonNull LocalDate first, @NonNull LocalDate last) {
        return !day.isBefore(first) && !day.isAfter(last);
    }

    /** The minute shown for {@code minute}: the step at or below it. */
    static int stepped(int minute) {
        return Math.max(0, Math.min(59, minute)) / MINUTE_STEP * MINUTE_STEP;
    }

    /**
     * The time offered first: the one already chosen, on its step; otherwise the next full hour after {@code now}.
     */
    @NonNull
    static LocalTime initialTime(@Nullable Long chosen, long now, @NonNull ZoneId zone) {
        if (chosen != null) {
            final LocalTime time = Instant.ofEpochMilli(chosen).atZone(zone).toLocalTime();
            return LocalTime.of(time.getHour(), stepped(time.getMinute()));
        }
        return Instant.ofEpochMilli(now).atZone(zone).toLocalTime().withMinute(0).withSecond(0).withNano(0).plusHours(1);
    }

    /** The day offered first: the one already chosen, otherwise today. */
    @NonNull
    static LocalDate initialDay(@Nullable Long chosen, long now, @NonNull ZoneId zone) {
        return Instant.ofEpochMilli(chosen != null ? chosen : now).atZone(zone).toLocalDate();
    }

    /** The instant of this day and time in {@code zone}. */
    static long millis(@NonNull LocalDate day, int hour, int minute, @NonNull ZoneId zone) {
        return ZonedDateTime.of(day, LocalTime.of(hour, minute), zone).toInstant().toEpochMilli();
    }
}
