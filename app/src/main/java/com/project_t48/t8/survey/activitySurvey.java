package com.project_t48.t8.survey;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.Look;
import com.projectt48.T6.model.modelSurvey;

/**
 * One survey (HiF APRES-TESTS.md §2): its questions to answer, once and for all and anonymously, while it is open and
 * not answered; « close now » for its author; its results when the author's choice lets this account see them. The
 * screen holds the title and the scroll; the survey itself is {@link SurveyPanel}, which its card in the chat draws too
 * (HiF CONTENUS-CHAT.md, 2026-12-07).
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 8; owner, 2026-12-01: « des vrais composants graphiques à la place du texte
 * 1 par ligne », « Micro-cartes + pastilles », « Glisser pour classer », « Barres de l'ambiance »): on the page of the
 * web, the title in a pill, a glass card for its state, a card per question. An option is a micro-card with the include
 * of its kind (a radio button, a box to tick), bordered by the ambiance with its tick once chosen; a scale is a row of
 * numbered pills; a ranking is dragged. The results: a bar of the ambiance per option, the leading one full; a scale in
 * columns with its mean on T9's graded bar; a ranking from the preferred; the free answers as quotes.
 */
public class activitySurvey extends activityBase {

    private static final String EXTRA_SURVEY = "survey";
    private static final Gson GSON = new Gson();

    /** @param surveyJson the survey as the list received it (T6 {@code modelSurvey}, in JSON) */
    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull String surveyJson) {
        // the server of the screen that opens it (HiF DISCUSSION.md, one path for every server)
        return com.project_t48.t8.chat.ChatServers.tag(new Intent(context, activitySurvey.class).putExtra(EXTRA_SURVEY, surveyJson), context);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        modelSurvey survey;
        try {
            survey = GSON.fromJson(getIntent().getStringExtra(EXTRA_SURVEY), modelSurvey.class);
        } catch (JsonParseException unreadable) {
            survey = null;
        }
        if (survey == null) {
            finish();
            return;
        }
        Backdrop.install(this,this.getWindow().getDecorView(), true);
        setContentView(R.layout.activity_survey);
        final TextView title = findViewById(R.id.survey_title);
        title.setText(survey.getTitle());
        title.setBackground(Look.of(this).micro(true));
        final NestedScrollView scroll = findViewById(R.id.survey_scroll);
        final LinearLayout content = findViewById(R.id.survey_content);
        new SurveyPanel(this, server(), survey, content, new SurveyPanel.Host() {
            @Override
            public void top() {
                scroll.scrollTo(0, 0);
            }

            @Override
            public boolean gone() {
                return isFinishing() || isDestroyed();
            }
        }, false).render();
    }
}
