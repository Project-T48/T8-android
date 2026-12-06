package com.project_t48.t8.settings;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.BuildConfig;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.survey.SurveyViews;

import java.util.ArrayList;
import java.util.List;

/**
 * « Dépendances de T8 », an entry of « Moi » under the settings (owner, 2026-12-06): every library the application carries, in a
 * card that unfolds — its name and version when folded; its Maven coordinates, its copyright, its licence and what it
 * does in T8 when unfolded. The list and the texts are {@link Dependencies}; the versions come from the build. The
 * unfolded cards are kept across a rotation. Logcat {@value Dependencies#TAG}.
 */
public class activityDependencies extends activityBase {

    private static final String STATE_OPEN = "openDependencies";

    /** The details of each card, in the order of {@link Dependencies#ALL}. */
    private final List<View> details = new ArrayList<>();
    private final List<TextView> chevrons = new ArrayList<>();

    @NonNull
    public static Intent intent(@NonNull Context context) {
        return new Intent(context, activityDependencies.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final LinearLayout page = SurveyViews.page(this);
        Backdrop.install(this, getWindow().getDecorView(), true);
        page.addView(SurveyViews.title(this, getString(R.string.dependencies_title)));
        page.addView(SurveyViews.text(this, getString(R.string.dependencies_help, BuildConfig.VERSION_NAME)),
                SurveyViews.wide(this, 4));

        final List<Dependencies.Shown> shown = Dependencies.shown(BuildConfig.DEPENDENCY_VERSIONS);
        int unknown = 0;
        for (Dependencies.Shown one : shown) {
            if (one.version() == null) unknown++;
            page.addView(card(one), SurveyViews.wide(this, 12));
        }
        Log.i(Dependencies.TAG, shown.size() + " dépendance(s) affichée(s)"
                + (unknown == 0 ? "" : ", " + unknown + " sans version donnée par la construction"));

        final boolean[] open = savedInstanceState == null ? null : savedInstanceState.getBooleanArray(STATE_OPEN);
        if (open != null) {
            for (int i = 0; i < open.length && i < details.size(); i++) show(i, open[i]);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        final boolean[] open = new boolean[details.size()];
        for (int i = 0; i < open.length; i++) open[i] = details.get(i).getVisibility() == View.VISIBLE;
        outState.putBooleanArray(STATE_OPEN, open);
    }

    /** The card of one library: a header (name, version, chevron) that unfolds its details. */
    @NonNull
    private View card(@NonNull Dependencies.Shown shown) {
        final Look look = Look.of(this);
        final Dependencies.Dependency dependency = shown.dependency();
        final int padding = SurveyViews.dp(this, 14);

        final LinearLayout card = SurveyViews.column(this);
        card.setBackground(look.card(false));
        card.setPadding(padding, padding, padding, padding);

        final LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        final LinearLayout names = SurveyViews.column(this);
        names.addView(SurveyViews.heading(this, dependency.name()));
        final TextView version = SurveyViews.text(this, shown.version() == null
                ? getString(R.string.dependencies_version_unknown)
                : getString(R.string.dependencies_version, shown.version()));
        version.setTextColor(look.color(R.color.v2_text_secondary));
        names.addView(version);
        header.addView(names, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        final TextView chevron = SurveyViews.text(this, "▾");
        chevron.setTextSize(18);
        chevron.setContentDescription(getString(R.string.dependencies_unfold));
        header.addView(chevron);
        card.addView(header);

        final LinearLayout detail = SurveyViews.column(this);
        detail.setVisibility(View.GONE);
        detail.addView(SurveyViews.text(this, getString(dependency.description())), SurveyViews.wide(this, 10));
        detail.addView(line(look, getString(R.string.dependencies_coordinates, dependency.coordinates())),
                SurveyViews.wide(this, 8));
        if (dependency.copyright() != null) {
            detail.addView(line(look, getString(R.string.dependencies_copyright, dependency.copyright())),
                    SurveyViews.wide(this, 4));
        }
        detail.addView(line(look, dependency.licence() != null
                        ? getString(R.string.dependencies_licence, dependency.licence())
                        : getString(R.string.dependencies_no_notice)),
                SurveyViews.wide(this, 4));
        card.addView(detail);

        final int index = details.size();
        details.add(detail);
        chevrons.add(chevron);
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(clicked -> show(index, detail.getVisibility() != View.VISIBLE));
        return card;
    }

    @NonNull
    private TextView line(@NonNull Look look, @NonNull String text) {
        final TextView view = SurveyViews.text(this, text);
        view.setTextSize(13);
        view.setTextColor(look.color(R.color.v2_text_secondary));
        return view;
    }

    private void show(int index, boolean open) {
        details.get(index).setVisibility(open ? View.VISIBLE : View.GONE);
        final TextView chevron = chevrons.get(index);
        chevron.setText(open ? "▴" : "▾");
        chevron.setContentDescription(getString(open ? R.string.dependencies_fold : R.string.dependencies_unfold));
    }
}
