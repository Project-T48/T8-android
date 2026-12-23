package com.project_t48.t8.survey;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.chip.ChipGroup;
import com.google.gson.Gson;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.AmbianceBar;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.GlassViews;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.StateBanner;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.CallFailureText;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelSurvey;

import java.util.ArrayList;
import java.util.List;

/**
 * The surveys of a group (HiF APRES-TESTS.md §2): the newest first, each with its state, and « new survey » for the
 * members who may create one. A tap opens it, to answer or to read its results.
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 8; owner, 2026-12-01: « Cartes + barre des places »): on the page of the
 * web, the title in a pill, « Nouvelle enquête » main, then one glass card per survey: its title, its state in a chip,
 * the bar of the places taken in the ambiance, « Répondue » once answered; a closed survey is pale.
 */
public class activitySurveys extends activityBase {

    private static final String EXTRA_GROUP = "idGroup";
    private static final String EXTRA_SPACE = "spaceOf";
    private static final String EXTRA_NAME = "groupName";
    private static final String EXTRA_CREATOR = "idCreator";
    private static final String EXTRA_ALLOWED = "surveysAllowed";

    /**
     * A closed survey, as a past event (T9's faded steps, {@code opacity: .6}).
     */
    static final float CLOSED_ALPHA = 0.6f;
    /**
     * The height of the bar of the places, in dp.
     */
    private static final int BAR_DP = 8;

    private static final Gson GSON = new Gson();

    private String idGroup;
    /** The account's own personal space, where it has the rights of the Masters. */
    private boolean ownSpace;
    private LinearLayout list;
    private ProgressBar progress;
    private StateBanner status;

    /**
     * The screen of this group's surveys.
     */
    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull modelGroup group) {
        // the server of the screen that opens it (HiF DISCUSSION.md, one path for every server)
        return com.project_t48.t8.chat.ChatServers.tag(new Intent(context, activitySurveys.class)
                .putExtra(EXTRA_GROUP, group.getIdGroup())
                .putExtra(EXTRA_SPACE, group.getSpaceOf())
                .putExtra(EXTRA_NAME, group.getName())
                .putExtra(EXTRA_CREATOR, group.getIdUser())
                .putExtra(EXTRA_ALLOWED, group.allows(enumGroupContent.survey)), context);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        idGroup = getIntent().getStringExtra(EXTRA_GROUP);
        final String spaceOf = getIntent().getStringExtra(EXTRA_SPACE);
        ownSpace = spaceOf != null && spaceOf.equals(server().idUser());
        if (idGroup == null) {
            finish();
            return;
        }
        final String name = getIntent().getStringExtra(EXTRA_NAME);
        final boolean allowed = getIntent().getBooleanExtra(EXTRA_ALLOWED, true);

        Backdrop.install(this, this.getWindow().getDecorView(), true);
        setContentView(R.layout.activity_surveys);
        final Look look = Look.of(this);
        final TextView title = findViewById(R.id.surveys_title);
        title.setText(getString(R.string.survey_list_title, name == null ? "" : name));
        title.setBackground(look.micro(true));

        final TextView reason = findViewById(R.id.surveys_reason);
        if (!allowed) {
            showReason(reason, look, R.string.survey_refused_forbidden);
        } else if (SurveyRules.canCreate(server().rightsIn(ownSpace), true)) {
            final Button create = findViewById(R.id.surveys_new);
            ActionButton.dress(create, WaveWindow.Kind.MAIN);
            create.setVisibility(View.VISIBLE);
            create.setOnClickListener(v -> startActivity(activitySurveyCreate.intent(this, idGroup, ownSpace)));
        } else {
            // creating needs the complex-content purchase (HiF APRES-TESTS.md §1): say where it is
            showReason(reason, look, R.string.survey_needs_complex);
        }

        progress = findViewById(R.id.surveys_progress);
        progress.setIndeterminateTintList(ColorStateList.valueOf(look.ambiance().accent()));
        status = findViewById(R.id.surveys_status);
        list = findViewById(R.id.surveys_list);
    }

    /**
     * Why no survey can be created here, in a micro-card where the action would be.
     */
    private static void showReason(@NonNull TextView reason, @NonNull Look look, int text) {
        reason.setText(text);
        reason.setBackground(look.micro(false));
        reason.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (idGroup != null) load();
    }

    private void load() {
        progress.setVisibility(View.VISIBLE);
        server().callAs((client, me) -> client.surveys().ofGroup(me, idGroup), new t8Call.onResult<>() {
            @Override
            public void onSuccess(List<modelSurvey> surveys) {
                if (isFinishing() || isDestroyed()) return;
                show(surveys);
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                progress.setVisibility(View.GONE);
                list.removeAllViews();
                final int refusal = SurveyRules.refusalOf(reason);
                status.show(StateBanner.Kind.ERROR, refusal != 0 ? getString(refusal)
                        : CallFailureText.of(getResources(), reason, null));
            }
        });
    }

    private void show(@NonNull List<modelSurvey> surveys) {
        progress.setVisibility(View.GONE);
        list.removeAllViews();
        if (surveys.isEmpty())
            status.show(StateBanner.Kind.EMPTY, getString(R.string.survey_list_empty));
        else status.hide();
        final long now = System.currentTimeMillis();
        for (modelSurvey survey : surveys) {
            final LinearLayout card = card(survey, now);
            card.setOnClickListener(v -> startActivity(activitySurvey.intent(this, GSON.toJson(survey))));
            list.addView(card, GlassViews.wide(this, R.dimen.v2_space_s));
        }
    }

    /**
     * One survey: its title, its state, the bar of its places, « Répondue ».
     */
    @NonNull
    private LinearLayout card(@NonNull modelSurvey survey, long now) {
        final Look look = Look.of(this);
        final LinearLayout card = GlassViews.card(this, true);
        final TextView title = GlassViews.text(this, R.style.TextAppearance_T8_V2_Title, survey.getTitle());
        title.setTextColor(look.color(R.color.v2_text));
        card.addView(title);

        final boolean closed = survey.isClosed(now);
        if (survey.getPlaces() > 0) {
            final ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            AmbianceBar.dress(bar);
            bar.setMax(100);
            bar.setProgress(SurveyRules.placesProgress(survey.getAnswerCount(), survey.getPlaces()));
            bar.setContentDescription(getString(R.string.survey_places_description, survey.getAnswerCount(),
                    survey.getPlaces()));
            final LinearLayout.LayoutParams barSize = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Math.round(BAR_DP * getResources().getDisplayMetrics().density));
            barSize.topMargin = getResources().getDimensionPixelSize(R.dimen.v2_space_s);
            card.addView(bar, barSize);
            final TextView places = GlassViews.text(this, R.style.TextAppearance_T8_V2_Small,
                    getString(R.string.survey_places_taken, survey.getAnswerCount(), survey.getPlaces()));
            places.setTextColor(look.color(R.color.v2_text_secondary));
            places.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            card.addView(places, GlassViews.wide(this, R.dimen.v2_space_xs));
        }

        final List<String> chips = new ArrayList<>();
        chips.add(closed ? getString(R.string.survey_state_closed)
                : getString(R.string.survey_state_open, SurveyViews.date(survey.getClosesAt())));
        if (survey.getPlaces() <= 0) {
            chips.add(getResources().getQuantityString(R.plurals.survey_answers, survey.getAnswerCount(),
                    survey.getAnswerCount()));
        }
        if (survey.isAnswered()) chips.add(getString(R.string.survey_chip_answered));
        final ChipGroup group = GlassViews.chips(this, chips);
        if (group != null) card.addView(group, GlassViews.wide(this, R.dimen.v2_space_s));

        if (closed) card.setAlpha(CLOSED_ALPHA);
        return card;
    }
}
