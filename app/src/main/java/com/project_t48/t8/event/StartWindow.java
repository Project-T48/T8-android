package com.project_t48.t8.event;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.widget.TextViewCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.format.TextStyle;
import java.time.temporal.WeekFields;
import java.util.List;
import java.util.Locale;

/**
 * The start of an event in a wave window (part 7; owner, 2026-12-01: « Fenêtre à vague »): the calendar of a month,
 * then the time, in the same window and in the colours of the ambiance; « Valider » main at each step. The chosen day,
 * hour and minute are chips of the ambiance, today a ringed pill; the days out of the year allowed are pale.
 */
final class StartWindow {

    /** What the window gives back. */
    interface Chosen {
        void at(long millis);
    }

    /** A cell that cannot be chosen, as the zoom of the map at its bounds. */
    private static final float DISABLED_ALPHA = 0.35f;
    /** The height of a cell of the calendar or the clock. */
    private static final int CELL_DP = 40;

    private final Context context;
    private final Look look;
    private final ZoneId zone = ZoneId.systemDefault();
    private final Locale locale;
    private final LocalDate first;
    private final LocalDate last;
    private final DayOfWeek firstDay;

    private LocalDate day;
    private YearMonth month;
    private int hour;
    private int minute;
    private boolean onClock;

    private LinearLayout calendar;
    private LinearLayout weeks;
    private TextView monthName;
    private Button previous;
    private Button next;
    private LinearLayout clock;
    private TextView dayChosen;
    private LinearLayout hours;
    private LinearLayout minutes;

    private StartWindow(@NonNull Context context, @Nullable Long chosen, long now) {
        this.context = context;
        this.look = Look.of(context);
        this.locale = context.getResources().getConfiguration().getLocales().get(0);
        this.firstDay = WeekFields.of(locale).getFirstDayOfWeek();
        this.first = Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
        this.last = Instant.ofEpochMilli(now + EventRules.maxAheadMs()).atZone(zone).toLocalDate();
        final LocalDate offered = StartRules.initialDay(chosen, now, zone);
        this.day = StartRules.selectable(offered, first, last) ? offered : first;
        this.month = YearMonth.from(day);
        final LocalTime time = StartRules.initialTime(chosen, now, zone);
        this.hour = time.getHour();
        this.minute = time.getMinute();
    }

    /** Opens the window; {@code chosen} is the start chosen before, or {@code null}. */
    static void show(@NonNull Context context, @Nullable Long chosen, long now, @NonNull Chosen onChosen) {
        final WaveWindow window = WaveWindow.create(context).title(R.string.event_field_start);
        new StartWindow(window.inflater().getContext(), chosen, now).fill(window, onChosen);
    }

    private void fill(@NonNull WaveWindow window, @NonNull Chosen onChosen) {
        calendar = column();
        final LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        previous = arrow("‹", R.string.event_start_previous_month, -1);
        header.addView(previous);
        monthName = text(R.style.TextAppearance_T8_V2_Action, "");
        monthName.setGravity(Gravity.CENTER);
        monthName.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        header.addView(monthName, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        next = arrow("›", R.string.event_start_next_month, 1);
        header.addView(next);
        calendar.addView(header);
        final LinearLayout names = row();
        for (DayOfWeek weekday : StartRules.weekdays(firstDay)) {
            final TextView name = text(R.style.TextAppearance_T8_V2_Small, weekday.getDisplayName(TextStyle.SHORT, locale));
            name.setGravity(Gravity.CENTER);
            name.setTextColor(look.color(R.color.v2_text_secondary));
            name.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            names.addView(name, weight());
        }
        calendar.addView(names, wide(R.dimen.v2_space_s));
        weeks = column();
        calendar.addView(weeks, wide(R.dimen.v2_space_xs));
        window.add(calendar);

        clock = column();
        dayChosen = text(R.style.TextAppearance_T8_V2_Body, "");
        clock.addView(dayChosen);
        clock.addView(label(R.string.event_start_hour), wide(R.dimen.v2_space_m));
        hours = column();
        clock.addView(hours, wide(R.dimen.v2_space_xs));
        clock.addView(label(R.string.event_start_minutes), wide(R.dimen.v2_space_m));
        minutes = column();
        clock.addView(minutes, wide(R.dimen.v2_space_xs));
        clock.setVisibility(View.GONE);
        window.add(clock);

        drawMonth();
        window.action(R.string.event_start_validate, WaveWindow.Kind.MAIN, shown -> {
            if (!onClock) {
                // the day is kept: the same window now asks the time
                onClock = true;
                calendar.setVisibility(View.GONE);
                drawClock();
                clock.setVisibility(View.VISIBLE);
                return;
            }
            shown.dismiss();
            onChosen.at(StartRules.millis(day, hour, minute, zone));
        });
        window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("événement : début");
    }

    // ------------------------------------------------------------------ the calendar

    private void drawMonth() {
        final String name = DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(month);
        monthName.setText(name.isEmpty() ? name : name.substring(0, 1).toUpperCase(locale) + name.substring(1));
        enable(previous, !month.minusMonths(1).isBefore(YearMonth.from(first)));
        enable(next, !month.plusMonths(1).isAfter(YearMonth.from(last)));
        weeks.removeAllViews();
        final DateTimeFormatter spoken = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale);
        final List<LocalDate> cells = StartRules.monthCells(month, firstDay);
        LinearLayout week = null;
        for (int i = 0; i < cells.size(); i++) {
            if (i % 7 == 0) {
                week = row();
                weeks.addView(week, wide(R.dimen.v2_space_xs));
            }
            final LocalDate date = cells.get(i);
            if (date == null) {
                week.addView(new View(context), weight());
                continue;
            }
            final TextView cell = cell(String.valueOf(date.getDayOfMonth()), date.equals(day), date.equals(first),
                    StartRules.selectable(date, first, last), () -> {
                        day = date;
                        drawMonth();
                    });
            cell.setContentDescription(spoken.format(date));
            week.addView(cell, weight());
        }
    }

    private void moveMonth(int by) {
        month = month.plusMonths(by);
        drawMonth();
    }

    // ------------------------------------------------------------------ the clock

    private void drawClock() {
        dayChosen.setText(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(day));
        grid(hours, 24, 1, hour, value -> {
            hour = value;
            drawClock();
        });
        grid(minutes, 60 / StartRules.MINUTE_STEP, StartRules.MINUTE_STEP, minute, value -> {
            minute = value;
            drawClock();
        });
    }

    private interface Pick {
        void value(int value);
    }

    /** {@code count} values, {@code step} apart from 0, six to a row; {@code chosen} as a chip. */
    private void grid(@NonNull LinearLayout target, int count, int step, int chosen, @NonNull Pick pick) {
        target.removeAllViews();
        LinearLayout line = null;
        for (int i = 0; i < count; i++) {
            if (i % 6 == 0) {
                line = row();
                target.addView(line, wide(i == 0 ? 0 : R.dimen.v2_space_xs));
            }
            final int value = i * step;
            line.addView(cell(String.format(Locale.ROOT, "%02d", value), value == chosen, false, true,
                    () -> pick.value(value)), weight());
        }
    }

    // ------------------------------------------------------------------ pieces

    /**
     * A day, an hour or a minute: the chosen one a chip of the ambiance (and said selected), today a ringed pill, the
     * others bare; pale and inert when it cannot be chosen.
     */
    @NonNull
    private TextView cell(@NonNull String value, boolean chosen, boolean today, boolean enabled,
                          @NonNull Runnable onPick) {
        final TextView cell = text(R.style.TextAppearance_T8_V2_Body, value);
        cell.setGravity(Gravity.CENTER);
        cell.setMinHeight(Math.round(CELL_DP * context.getResources().getDisplayMetrics().density));
        final Drawable surface = chosen ? look.chip() : today ? look.micro(true) : new ColorDrawable(Color.TRANSPARENT);
        cell.setBackground(enabled ? look.pressable(surface) : surface);
        cell.setSelected(chosen);
        cell.setEnabled(enabled);
        cell.setAlpha(enabled ? 1f : DISABLED_ALPHA);
        if (enabled) {
            cell.setClickable(true);
            cell.setFocusable(true);
            cell.setOnClickListener(v -> onPick.run());
        }
        return cell;
    }

    @NonNull
    private Button arrow(@NonNull String sign, @StringRes int description, int by) {
        // no style: the theme's button style would tint the glass with the primary colour and add its own sizes
        final Button button = new AppCompatButton(context, null, 0);
        button.setText(sign);
        button.setContentDescription(context.getString(description));
        TextViewCompat.setTextAppearance(button, R.style.TextAppearance_T8_V2_Title);
        button.setTextColor(look.color(R.color.v2_text));
        button.setStateListAnimator(null);
        button.setBackground(look.pressable(new ColorDrawable(Color.TRANSPARENT)));
        final int side = context.getResources().getDimensionPixelSize(R.dimen.v2_touch);
        button.setMinWidth(side);
        button.setMinimumWidth(side);
        button.setMinHeight(side);
        button.setMinimumHeight(side);
        button.setOnClickListener(v -> moveMonth(by));
        return button;
    }

    private static void enable(@NonNull Button button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : DISABLED_ALPHA);
    }

    @NonNull
    private TextView text(int appearance, @NonNull CharSequence value) {
        final TextView view = new TextView(context);
        TextViewCompat.setTextAppearance(view, appearance);
        view.setTextColor(look.color(R.color.v2_text));
        view.setText(value);
        return view;
    }

    @NonNull
    private TextView label(@StringRes int value) {
        final TextView view = text(R.style.TextAppearance_T8_V2_Label, context.getString(value));
        view.setAccessibilityHeading(true);
        return view;
    }

    @NonNull
    private LinearLayout column() {
        final LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    @NonNull
    private LinearLayout row() {
        final LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    /** An equal share of a row, a hair apart from its neighbours: two chips side by side never touch. */
    @NonNull
    private LinearLayout.LayoutParams weight() {
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT,
                1f);
        final int apart = Math.round(context.getResources().getDisplayMetrics().density);
        params.setMarginStart(apart);
        params.setMarginEnd(apart);
        return params;
    }

    @NonNull
    private LinearLayout.LayoutParams wide(int top) {
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = top == 0 ? 0 : context.getResources().getDimensionPixelSize(top);
        return params;
    }
}
