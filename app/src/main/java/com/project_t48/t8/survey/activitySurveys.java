package com.project_t48.t8.survey;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelSurvey;

import java.util.List;

/**
 * The surveys of a group (HiF APRES-TESTS.md §2): the newest first, each with its state, and « new survey » for the
 * members who may create one. A tap opens it, to answer or to read its results.
 */
public class activitySurveys extends activityBase {

    private static final String EXTRA_GROUP = "idGroup";
    private static final String EXTRA_NAME = "groupName";
    private static final String EXTRA_CREATOR = "idCreator";
    private static final String EXTRA_ALLOWED = "surveysAllowed";

    private static final Gson GSON = new Gson();

    private String idGroup;
    private String idCreator;
    private LinearLayout list;
    private ProgressBar progress;
    private TextView empty;

    /** The screen of this group's surveys. */
    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull modelGroup group) {
        // the server of the screen that opens it (HiF DISCUSSION.md, one path for every server)
        return com.project_t48.t8.chat.ChatServers.tag(new Intent(context, activitySurveys.class)
                .putExtra(EXTRA_GROUP, group.getIdGroup())
                .putExtra(EXTRA_NAME, group.getName())
                .putExtra(EXTRA_CREATOR, group.getIdUser())
                .putExtra(EXTRA_ALLOWED, group.allows(enumGroupContent.survey)), context);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        idGroup = getIntent().getStringExtra(EXTRA_GROUP);
        idCreator = getIntent().getStringExtra(EXTRA_CREATOR);
        if (idGroup == null) {
            finish();
            return;
        }
        final String name = getIntent().getStringExtra(EXTRA_NAME);
        final boolean allowed = getIntent().getBooleanExtra(EXTRA_ALLOWED, true);

        final LinearLayout page = SurveyViews.page(this);
        page.addView(SurveyViews.title(this, getString(R.string.survey_list_title, name == null ? "" : name)));

        if (!allowed) {
            page.addView(SurveyViews.text(this, getString(R.string.survey_refused_forbidden)), SurveyViews.wide(this, 8));
        } else if (SurveyRules.canCreate(fonctionUserPreferences.getCircleRights(), true)) {
            final Button create = SurveyViews.button(this, R.string.survey_new);
            create.setOnClickListener(v -> startActivity(activitySurveyCreate.intent(this, idGroup)));
            page.addView(create, SurveyViews.wide(this, 12));
        } else {
            // creating needs the complex-content purchase (HiF APRES-TESTS.md §1): say where it is
            page.addView(SurveyViews.text(this, getString(R.string.survey_needs_complex)), SurveyViews.wide(this, 8));
        }

        progress = new ProgressBar(this);
        page.addView(progress, SurveyViews.wide(this, 16));
        empty = SurveyViews.text(this, getString(R.string.survey_list_empty));
        empty.setVisibility(View.GONE);
        page.addView(empty, SurveyViews.wide(this, 16));
        list = SurveyViews.column(this);
        page.addView(list, SurveyViews.wide(this, 8));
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
                list.addView(SurveyViews.text(activitySurveys.this, refusal != 0 ? getString(refusal)
                        : CallFailureText.of(getResources(), reason, null)));
            }
        });
    }

    private void show(@NonNull List<modelSurvey> surveys) {
        progress.setVisibility(View.GONE);
        list.removeAllViews();
        empty.setVisibility(surveys.isEmpty() ? View.VISIBLE : View.GONE);
        final long now = System.currentTimeMillis();
        for (modelSurvey survey : surveys) {
            final LinearLayout card = SurveyViews.column(this);
            final int padding = SurveyViews.dp(this, 12);
            card.setPadding(padding, padding, padding, padding);
            card.setBackgroundResource(R.drawable.bg_survey_card);
            card.addView(SurveyViews.heading(this, survey.getTitle()));
            card.addView(SurveyViews.text(this, stateOf(survey, now)));
            card.setOnClickListener(v -> startActivity(activitySurvey.intent(this, GSON.toJson(survey))));
            list.addView(card, SurveyViews.wide(this, 8));
        }
    }

    /** « Open until … · 3 answers · answered ». */
    @NonNull
    private String stateOf(@NonNull modelSurvey survey, long now) {
        final StringBuilder state = new StringBuilder(survey.isClosed(now)
                ? getString(R.string.survey_state_closed)
                : getString(R.string.survey_state_open, SurveyViews.date(survey.getClosesAt())));
        state.append(" · ").append(survey.getPlaces() > 0
                ? getString(R.string.survey_places_taken, survey.getAnswerCount(), survey.getPlaces())
                : getResources().getQuantityString(R.plurals.survey_answers, survey.getAnswerCount(), survey.getAnswerCount()));
        if (survey.isAnswered()) state.append(" · ").append(getString(R.string.survey_state_answered));
        return state.toString();
    }
}
