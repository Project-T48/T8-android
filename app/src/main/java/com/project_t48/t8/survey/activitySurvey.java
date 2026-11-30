package com.project_t48.t8.survey;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.projectt48.T6.enums.enumSurveyResults;
import com.projectt48.T6.model.modelSurvey;
import com.projectt48.T6.model.modelSurveyAnswer;
import com.projectt48.T6.model.modelSurveyQuestion;
import com.projectt48.T6.model.modelSurveyResults;

import java.util.ArrayList;
import java.util.List;

/**
 * One survey (HiF APRES-TESTS.md §2): its questions to answer, once and for all and anonymously, while it is open and
 * not answered; « close now » for its author; its results when the author's choice lets this account see them.
 */
public class activitySurvey extends activityBase {

    private static final String EXTRA_SURVEY = "survey";
    private static final Gson GSON = new Gson();

    private modelSurvey survey;
    private String idUser;
    private LinearLayout page;
    private LinearLayout body;
    private final List<modelSurveyAnswer> answers = new ArrayList<>();
    /** The questions of each page, all drawn once: going back and forth keeps what was chosen. */
    private final List<LinearLayout> pages = new ArrayList<>();
    private int shownPage;
    private TextView pageLabel;
    private Button previous;
    private Button next;
    private Button send;

    /** @param surveyJson the survey as the list received it (T6 {@code modelSurvey}, in JSON) */
    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull String surveyJson) {
        // the server of the screen that opens it (HiF DISCUSSION.md, one path for every server)
        return com.project_t48.t8.chat.ChatServers.tag(new Intent(context, activitySurvey.class).putExtra(EXTRA_SURVEY, surveyJson), context);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            survey = GSON.fromJson(getIntent().getStringExtra(EXTRA_SURVEY), modelSurvey.class);
        } catch (JsonParseException unreadable) {
            survey = null;
        }
        if (survey == null) {
            finish();
            return;
        }
        idUser = server().idUser();
        page = SurveyViews.page(this);
        page.addView(SurveyViews.title(this, survey.getTitle()));
        body = SurveyViews.column(this);
        page.addView(body, SurveyViews.wide(this, 8));
        render();
    }

    private boolean isAuthor() {
        return idUser != null && idUser.equals(survey.getIdAuthor());
    }

    /** Draws what this account can do with the survey now. */
    private void render() {
        body.removeAllViews();
        final long now = System.currentTimeMillis();
        final boolean closed = survey.isClosed(now);
        body.addView(SurveyViews.text(this, closed ? getString(R.string.survey_state_closed)
                : getString(R.string.survey_state_open, SurveyViews.date(survey.getClosesAt()))));
        body.addView(SurveyViews.text(this, getString(R.string.survey_anonymous_note)));

        if (isAuthor() && !closed) {
            final Button close = SurveyViews.quietButton(this, R.string.survey_close_now);
            close.setOnClickListener(v -> confirmClose());
            body.addView(close);
        }

        if (!survey.isAnswered() && !closed) {
            drawQuestions();
        } else if (survey.isAnswered()) {
            body.addView(SurveyViews.text(this, getString(R.string.survey_state_answered)), SurveyViews.wide(this, 8));
        }

        if (survey.isResultsVisible()) {
            loadResults();
        } else if (survey.isAnswered() || closed) {
            body.addView(SurveyViews.text(this, getString(SurveyTexts.hiddenBecause(survey.getResults()))),
                    SurveyViews.wide(this, 12));
        }
    }

    // ------------------------------------------------------------------ answering

    private void drawQuestions() {
        answers.clear();
        pages.clear();
        final List<modelSurveyQuestion> questions = survey.getQuestions();
        final int[] pageOf = SurveyRules.pageIndexes(questions);
        final int pageCount = questions.isEmpty() ? 1 : pageOf[pageOf.length - 1] + 1;
        for (int p = 0; p < pageCount; p++) {
            final LinearLayout column = SurveyViews.column(this);
            pages.add(column);
            body.addView(column);
        }
        for (int i = 0; i < questions.size(); i++) {
            final modelSurveyQuestion question = questions.get(i);
            final modelSurveyAnswer answer = new modelSurveyAnswer();
            answers.add(answer);
            final LinearLayout column = pages.get(pageOf[i]);
            column.addView(SurveyViews.heading(this, getString(R.string.survey_create_question_number, i + 1)
                    + " · " + question.getLabel()));
            switch (question.getType()) {
                case single -> column.addView(single(question, answer));
                case multiple -> column.addView(multiple(question, answer));
                case scale -> column.addView(scale(question, answer));
                case text -> column.addView(text(answer));
                case ranking -> column.addView(ranking(question, answer));
            }
        }
        if (survey.getAnswerCost() > 0) {
            body.addView(SurveyViews.text(this, getString(R.string.survey_answer_cost, survey.getAnswerCost())),
                    SurveyViews.wide(this, 12));
        }
        pageLabel = SurveyViews.text(this, "");
        body.addView(pageLabel, SurveyViews.wide(this, 12));
        previous = SurveyViews.quietButton(this, R.string.survey_page_previous);
        previous.setOnClickListener(v -> showPage(shownPage - 1));
        body.addView(previous, SurveyViews.wide(this, 8));
        next = SurveyViews.button(this, R.string.survey_page_next);
        next.setOnClickListener(v -> {
            final int missing = SurveyRules.firstIncompleteOn(survey.getQuestions(), answers, shownPage);
            if (missing >= 0) {
                fonctionSnackBarService.make(this, getString(R.string.survey_answer_incomplete, missing + 1),
                        Snackbar.LENGTH_LONG).show();
                return;
            }
            showPage(shownPage + 1);
        });
        body.addView(next, SurveyViews.wide(this, 8));
        send = SurveyViews.button(this, R.string.survey_answer_send);
        send.setOnClickListener(v -> confirmAnswer(send));
        body.addView(send, SurveyViews.wide(this, 16));
        showPage(0);
    }

    /** Shows one page of questions, and the buttons that lead from it. */
    private void showPage(int index) {
        if (pages.isEmpty()) return;
        shownPage = Math.max(0, Math.min(index, pages.size() - 1));
        for (int p = 0; p < pages.size(); p++) pages.get(p).setVisibility(p == shownPage ? View.VISIBLE : View.GONE);
        final boolean last = shownPage == pages.size() - 1;
        pageLabel.setVisibility(pages.size() > 1 ? View.VISIBLE : View.GONE);
        pageLabel.setText(getString(R.string.survey_page_of, shownPage + 1, pages.size()));
        previous.setVisibility(shownPage > 0 ? View.VISIBLE : View.GONE);
        next.setVisibility(last ? View.GONE : View.VISIBLE);
        send.setVisibility(last ? View.VISIBLE : View.GONE);
        if (page.getParent() instanceof android.widget.ScrollView scroll) scroll.scrollTo(0, 0);
    }

    @NonNull
    private View single(@NonNull modelSurveyQuestion question, @NonNull modelSurveyAnswer answer) {
        final RadioGroup group = new RadioGroup(this);
        for (int o = 0; o < question.getOptions().size(); o++) {
            final RadioButton button = new RadioButton(this);
            button.setId(View.generateViewId());
            button.setText(question.getOptions().get(o));
            button.setMinHeight(SurveyViews.dp(this, 48));
            final int option = o;
            button.setOnCheckedChangeListener((b, checked) -> {
                if (checked) answer.setChoices(List.of(option));
            });
            group.addView(button);
        }
        return group;
    }

    @NonNull
    private View multiple(@NonNull modelSurveyQuestion question, @NonNull modelSurveyAnswer answer) {
        final LinearLayout column = SurveyViews.column(this);
        for (int o = 0; o < question.getOptions().size(); o++) {
            final CheckBox box = new CheckBox(this);
            box.setText(question.getOptions().get(o));
            box.setMinHeight(SurveyViews.dp(this, 48));
            final int option = o;
            box.setOnCheckedChangeListener((b, checked) -> {
                final List<Integer> chosen = new ArrayList<>(answer.getChoices());
                chosen.remove(Integer.valueOf(option));
                if (checked) chosen.add(option);
                answer.setChoices(chosen);
            });
            column.addView(box);
        }
        return column;
    }

    @NonNull
    private View scale(@NonNull modelSurveyQuestion question, @NonNull modelSurveyAnswer answer) {
        // nothing is chosen at first: a value given in advance would weigh on the answer
        answer.setValue(Integer.MIN_VALUE);
        final HorizontalScrollView scroll = new HorizontalScrollView(this);
        final RadioGroup group = new RadioGroup(this);
        group.setOrientation(RadioGroup.HORIZONTAL);
        for (int value = question.getScaleMin(); value <= question.getScaleMax(); value++) {
            final RadioButton button = new RadioButton(this);
            button.setId(View.generateViewId());
            button.setText(String.valueOf(value));
            button.setMinHeight(SurveyViews.dp(this, 48));
            final int chosen = value;
            button.setOnCheckedChangeListener((b, checked) -> {
                if (checked) answer.setValue(chosen);
            });
            group.addView(button);
        }
        scroll.addView(group);
        return scroll;
    }

    @NonNull
    private View text(@NonNull modelSurveyAnswer answer) {
        final EditText field = new EditText(this);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setMinLines(2);
        field.setHint(R.string.survey_answer_text_hint);
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                answer.setText(s.toString());
            }
        });
        return field;
    }

    @NonNull
    private View ranking(@NonNull modelSurveyQuestion question, @NonNull modelSurveyAnswer answer) {
        final LinearLayout column = SurveyViews.column(this);
        answer.setChoices(SurveyRules.initialOrder(question.getOptions().size()));
        drawRanking(column, question, answer);
        return column;
    }

    private void drawRanking(@NonNull LinearLayout column, @NonNull modelSurveyQuestion question,
                             @NonNull modelSurveyAnswer answer) {
        column.removeAllViews();
        column.addView(SurveyViews.text(this, getString(R.string.survey_answer_ranking_hint)));
        final List<Integer> order = answer.getChoices();
        for (int position = 0; position < order.size(); position++) {
            final LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            final TextView label = SurveyViews.text(this, (position + 1) + ". " + question.getOptions().get(order.get(position)));
            row.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            final int at = position;
            row.addView(arrow(android.R.drawable.arrow_up_float, R.string.survey_answer_move_up, at > 0, () -> {
                answer.setChoices(SurveyRules.moved(answer.getChoices(), at, -1));
                drawRanking(column, question, answer);
            }));
            row.addView(arrow(android.R.drawable.arrow_down_float, R.string.survey_answer_move_down,
                    at < order.size() - 1, () -> {
                        answer.setChoices(SurveyRules.moved(answer.getChoices(), at, 1));
                        drawRanking(column, question, answer);
                    }));
            column.addView(row);
        }
    }

    @NonNull
    private ImageButton arrow(int icon, int description, boolean enabled, @NonNull Runnable action) {
        final ImageButton button = new ImageButton(this);
        button.setImageResource(icon);
        button.setContentDescription(getString(description));
        button.setMinimumWidth(SurveyViews.dp(this, 48));
        button.setMinimumHeight(SurveyViews.dp(this, 48));
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.3f);
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private void confirmAnswer(@NonNull Button send) {
        final int missing = SurveyRules.firstIncomplete(survey.getQuestions(), answers);
        if (missing >= 0) {
            showPage(SurveyRules.pageIndexes(survey.getQuestions())[missing]);
            fonctionSnackBarService.make(this, getString(R.string.survey_answer_incomplete, missing + 1),
                    Snackbar.LENGTH_LONG).show();
            return;
        }
        final WaveWindow window = WaveWindow.create(this).title(R.string.survey_answer_confirm_title)
                .message(R.string.survey_answer_confirm_message);
        window.action(R.string.survey_answer_confirm_yes, WaveWindow.Kind.MAIN, dialog -> {
            dialog.dismiss();
            sendAnswer(send);
        });
        window.action(R.string.survey_answer_confirm_no, WaveWindow.Kind.NEUTRAL, null);
        window.show("sondage : envoyer les réponses");
    }

    private void sendAnswer(@NonNull Button send) {
        send.setEnabled(false);
        final List<modelSurveyAnswer> sent = new ArrayList<>(answers);
        server().callAs((client, me) -> client.surveys().answer(me, survey.getIdSurvey(), sent), new t8Call.onResult<>() {
            @Override
            public void onSuccess(String code) {
                if (isFinishing() || isDestroyed()) return;
                survey.setAnswered(true);
                survey.setAnswerCount(survey.getAnswerCount() + 1);
                survey.setResultsVisible(isAuthor() || survey.getResults() == enumSurveyResults.afterAnswer);
                render();
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                send.setEnabled(true);
                if (com.projectt48.T7.api.surveys.REASON_ANSWERED.equals(reason)) {
                    survey.setAnswered(true);
                    render();
                }
                showFailure(reason);
            }
        });
    }

    // ------------------------------------------------------------------ closing

    private void confirmClose() {
        // closing ends the survey for everyone, for good: the error colour
        final WaveWindow window = WaveWindow.create(this).message(R.string.survey_close_confirm);
        window.action(R.string.survey_close_now, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
            dialog.dismiss();
            close();
        });
        window.action(R.string.survey_answer_confirm_no, WaveWindow.Kind.NEUTRAL, null);
        window.show("sondage : clore");
    }

    private void close() {
        server().callAs((client, me) -> client.surveys().close(me, survey.getIdSurvey()), new t8Call.onResult<>() {
            @Override
            public void onSuccess(String code) {
                if (isFinishing() || isDestroyed()) return;
                survey.setClosedAt(System.currentTimeMillis());
                survey.setResultsVisible(isAuthor() || survey.getResults() != enumSurveyResults.authorOnly);
                render();
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                showFailure(reason);
            }
        });
    }

    // ------------------------------------------------------------------ results

    private void loadResults() {
        final ProgressBar progress = new ProgressBar(this);
        body.addView(progress, SurveyViews.wide(this, 12));
        server().callAs((client, me) -> client.surveys().results(me, survey.getIdSurvey()), new t8Call.onResult<>() {
            @Override
            public void onSuccess(modelSurveyResults results) {
                if (isFinishing() || isDestroyed()) return;
                body.removeView(progress);
                drawResults(results);
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                body.removeView(progress);
                final int refusal = SurveyRules.refusalOf(reason);
                body.addView(SurveyViews.text(activitySurvey.this, refusal != 0 ? getString(refusal)
                        : CallFailureText.of(getResources(), reason, null)));
            }
        });
    }

    private void drawResults(@NonNull modelSurveyResults results) {
        body.addView(SurveyViews.heading(this, getString(R.string.survey_results_title)));
        final int total = results.getAnswerCount();
        body.addView(SurveyViews.text(this, getResources().getQuantityString(R.plurals.survey_answers, total, total)));
        final List<modelSurveyQuestion> questions = survey.getQuestions();
        for (int i = 0; i < questions.size() && i < results.getQuestions().size(); i++) {
            final modelSurveyQuestion question = questions.get(i);
            final modelSurveyResults.Question result = results.getQuestions().get(i);
            body.addView(SurveyViews.heading(this, (i + 1) + ". " + question.getLabel()));
            switch (question.getType()) {
                case single, multiple -> {
                    for (int o = 0; o < question.getOptions().size() && o < result.getCounts().size(); o++) {
                        body.addView(SurveyViews.text(this, question.getOptions().get(o) + " : "
                                + SurveyTexts.share(result.getCounts().get(o), total)));
                    }
                }
                case scale -> {
                    for (int s = 0; s < result.getCounts().size(); s++) {
                        body.addView(SurveyViews.text(this, (question.getScaleMin() + s) + " : "
                                + SurveyTexts.share(result.getCounts().get(s), total)));
                    }
                }
                case ranking -> {
                    body.addView(SurveyViews.text(this, getString(R.string.survey_results_mean_rank)));
                    for (int o = 0; o < question.getOptions().size() && o < result.getMeanRanks().size(); o++) {
                        body.addView(SurveyViews.text(this, question.getOptions().get(o) + " : "
                                + String.format(java.util.Locale.getDefault(), "%.2f", result.getMeanRanks().get(o))));
                    }
                }
                case text -> {
                    if (result.getTexts().isEmpty()) body.addView(SurveyViews.text(this, "—"));
                    for (String answer : result.getTexts()) body.addView(SurveyViews.text(this, "• " + answer));
                }
            }
        }
    }

    private void showFailure(@Nullable String reason) {
        final int refusal = SurveyRules.refusalOf(reason);
        fonctionSnackBarService.make(this, refusal != 0 ? getString(refusal)
                : CallFailureText.of(getResources(), reason, null), Snackbar.LENGTH_LONG).show();
    }
}
