package com.project_t48.t8.survey;

import android.content.Context;
import android.graphics.Typeface;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.view.ContextThemeWrapper;

import com.project_t48.t8.R;

import java.text.DateFormat;
import java.util.Date;

/**
 * The few views the survey screens (and the group search) are built of, in code: plain on purpose, the new design of
 * T8 will restyle them (as the master-server screen).
 */
public final class SurveyViews {

    private SurveyViews() {
    }

    public static int dp(@NonNull Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /** A scrolling page and the column it holds. */
    @NonNull
    public static LinearLayout page(@NonNull android.app.Activity activity) {
        final ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        final LinearLayout column = column(activity);
        final int padding = dp(activity, 20);
        column.setPadding(padding, padding, padding, padding);
        scroll.addView(column, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        activity.setContentView(scroll);
        return column;
    }

    @NonNull
    public static LinearLayout column(@NonNull Context context) {
        final LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    @NonNull
    public static TextView title(@NonNull Context context, @NonNull CharSequence text) {
        final TextView view = text(context, text);
        view.setTextSize(22);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        return view;
    }

    @NonNull
    public static TextView heading(@NonNull Context context, @NonNull CharSequence text) {
        final TextView view = text(context, text);
        view.setTextSize(16);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setPadding(0, dp(context, 16), 0, dp(context, 4));
        return view;
    }

    @NonNull
    public static TextView text(@NonNull Context context, @NonNull CharSequence text) {
        final TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(14);
        view.setPadding(0, dp(context, 2), 0, dp(context, 2));
        return view;
    }

    /** A pink button, as the other screens of T8. */
    @NonNull
    public static Button button(@NonNull Context context, @StringRes int text) {
        final Button button = new Button(new ContextThemeWrapper(context, R.style.ThemeOverlay_T8_Button_Pink));
        button.setText(text);
        button.setAllCaps(false);
        button.setMinHeight(dp(context, 50));
        return button;
    }

    /** A quiet button, for the secondary actions. */
    @NonNull
    public static Button quietButton(@NonNull Context context, @StringRes int text) {
        final Button button = new Button(context, null, android.R.attr.borderlessButtonStyle);
        button.setText(text);
        button.setAllCaps(false);
        button.setMinHeight(dp(context, 48));
        return button;
    }

    @NonNull
    public static LinearLayout.LayoutParams wide(@NonNull Context context, int topDp) {
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(context, topDp);
        return params;
    }

    @NonNull
    public static String date(long millis) {
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(millis));
    }
}
