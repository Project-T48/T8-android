package com.project_t48.t8.survey;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.core.widget.TextViewCompat;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.design.Ambiance;
import com.project_t48.t8.design.AmbianceBar;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.EdgeField;
import com.project_t48.t8.design.GlassViews;
import com.project_t48.t8.design.GradedBar;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.projectt48.T6.enums.enumSurveyQuestionType;
import com.projectt48.T6.enums.enumSurveyResults;
import com.projectt48.T6.model.modelSurvey;
import com.projectt48.T6.model.modelSurveyAnswer;
import com.projectt48.T6.model.modelSurveyQuestion;
import com.projectt48.T6.model.modelSurveyResults;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * One survey (HiF APRES-TESTS.md §2): its questions to answer, once and for all and anonymously, while it is open and
 * not answered; « close now » for its author; its results when the author's choice lets this account see them.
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
    /** The height of a bar of the results and of the tallest column of a scale, in dp. */
    private static final int BAR_DP = 8;
    private static final int COLUMNS_DP = 72;
    /** The line of the ambiance at the start of a quote, in dp. */
    private static final int QUOTE_LINE_DP = 3;

    private modelSurvey survey;
    private String idUser;
    private NestedScrollView scroll;
    private LinearLayout content;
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
        Backdrop.install(this,this.getWindow().getDecorView(), true);
        setContentView(R.layout.activity_survey);
        final TextView title = findViewById(R.id.survey_title);
        title.setText(survey.getTitle());
        title.setBackground(Look.of(this).micro(true));
        scroll = findViewById(R.id.survey_scroll);
        content = findViewById(R.id.survey_content);
        render();
    }

    private boolean isAuthor() {
        return idUser != null && idUser.equals(survey.getIdAuthor());
    }

    /** Draws what this account can do with the survey now. */
    private void render() {
        content.removeAllViews();
        final long now = System.currentTimeMillis();
        final boolean closed = survey.isClosed(now);
        stateCard(closed);

        if (!survey.isAnswered() && !closed) drawQuestions();

        if (survey.isResultsVisible()) {
            loadResults();
        } else if (survey.isAnswered() || closed) {
            content.addView(note(getString(SurveyTexts.hiddenBecause(survey.getResults()))),
                    GlassViews.wide(this, R.dimen.v2_space_m));
        }
    }

    /** Its state in chips, the anonymity, the price of an answer, « Clore maintenant » for its author. */
    private void stateCard(boolean closed) {
        final LinearLayout card = GlassViews.card(this, false);
        final List<String> chips = new ArrayList<>();
        chips.add(closed ? getString(R.string.survey_state_closed)
                : getString(R.string.survey_state_open, SurveyViews.date(survey.getClosesAt())));
        if (survey.isAnswered()) chips.add(getString(R.string.survey_chip_answered));
        final ChipGroup group = GlassViews.chips(this, chips);
        if (group != null) card.addView(group);
        card.addView(text(R.style.TextAppearance_T8_V2_Small, getString(R.string.survey_anonymous_note), true),
                GlassViews.wide(this, R.dimen.v2_space_s));
        if (!survey.isAnswered() && !closed && survey.getAnswerCost() > 0) {
            card.addView(text(R.style.TextAppearance_T8_V2_Small,
                    getString(R.string.survey_answer_cost, survey.getAnswerCost()), true),
                    GlassViews.wide(this, R.dimen.v2_space_xs));
        }
        if (isAuthor() && !closed) {
            // closing ends the survey for everyone, for good: the error colour
            final Button close = GlassViews.action(this, R.string.survey_close_now, WaveWindow.Kind.DESTRUCTIVE);
            close.setOnClickListener(v -> confirmClose());
            card.addView(close, GlassViews.wide(this, R.dimen.v2_space_m));
        }
        content.addView(card, GlassViews.wide(this, R.dimen.v2_space_s));
    }

    // ------------------------------------------------------------------ answering

    private void drawQuestions() {
        answers.clear();
        pages.clear();
        final List<modelSurveyQuestion> questions = survey.getQuestions();
        final int[] pageOf = SurveyRules.pageIndexes(questions);
        final int pageCount = questions.isEmpty() ? 1 : pageOf[pageOf.length - 1] + 1;
        for (int p = 0; p < pageCount; p++) {
            final LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);
            pages.add(column);
            content.addView(column, GlassViews.wide(this, R.dimen.v2_space_xs));
        }
        for (int i = 0; i < questions.size(); i++) {
            final modelSurveyQuestion question = questions.get(i);
            final modelSurveyAnswer answer = new modelSurveyAnswer();
            answers.add(answer);
            final LinearLayout card = questionCard(i, question);
            switch (question.getType()) {
                case single, multiple -> choices(card, question, answer);
                case scale -> scale(card, question, answer);
                case text -> text(card, answer);
                case ranking -> ranking(card, question, answer);
            }
            pages.get(pageOf[i]).addView(card, GlassViews.wide(this, R.dimen.v2_space_s));
        }
        pageControls();
        showPage(0);
    }

    /** A card for question {@code index}: its number in a pill, its label. */
    @NonNull
    private LinearLayout questionCard(int index, @NonNull modelSurveyQuestion question) {
        final LinearLayout card = GlassViews.card(this, false);
        final TextView number = GlassViews.heading(this, getString(R.string.survey_create_question_number, index + 1));
        card.addView(number);
        card.addView(text(R.style.TextAppearance_T8_V2_Title, question.getLabel(), false),
                GlassViews.wide(this, R.dimen.v2_space_s));
        return card;
    }

    /** The options of a single or multiple choice: a micro-card each, with the include of its kind. */
    private void choices(@NonNull LinearLayout card, @NonNull modelSurveyQuestion question,
                         @NonNull modelSurveyAnswer answer) {
        final enumSurveyQuestionType type = question.getType();
        final List<View> rows = new ArrayList<>();
        for (int o = 0; o < question.getOptions().size(); o++) {
            final View row = OptionRow.inflate(card, R.layout.item_survey_option);
            OptionRow.mark(row, type, o + 1);
            ((TextView) row.findViewById(R.id.survey_option_label)).setText(question.getOptions().get(o));
            OptionRow.speakAs(row, type);
            OptionRow.chosen(row, false);
            final int option = o;
            row.setOnClickListener(v -> {
                if (type == enumSurveyQuestionType.single) {
                    answer.setChoices(List.of(option));
                    for (View other : rows) OptionRow.chosen(other, other == row);
                } else {
                    final List<Integer> chosen = new ArrayList<>(answer.getChoices());
                    final boolean now = !OptionRow.isChosen(row);
                    chosen.remove(Integer.valueOf(option));
                    if (now) chosen.add(option);
                    answer.setChoices(chosen);
                    OptionRow.chosen(row, now);
                }
            });
            rows.add(row);
            card.addView(row, GlassViews.wide(this, R.dimen.v2_space_xs));
        }
    }

    /** A scale: its values in numbered pills, on one or two rows, the chosen one in the ambiance; its bounds below. */
    private void scale(@NonNull LinearLayout card, @NonNull modelSurveyQuestion question,
                       @NonNull modelSurveyAnswer answer) {
        // nothing is chosen at first: a value given in advance would weigh on the answer
        answer.setValue(Integer.MIN_VALUE);
        final Look look = Look.of(this);
        final List<CompoundButton> pills = new ArrayList<>();
        int value = question.getScaleMin();
        for (int size : ResultBars.scaleRows(question.getScaleMax() - question.getScaleMin() + 1)) {
            final LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = 0; i < size; i++, value++) {
                final RadioButton pill = new RadioButton(this);
                pill.setButtonDrawable(null);
                final StateListDrawable surface = new StateListDrawable();
                surface.addState(new int[]{android.R.attr.state_checked}, look.chip());
                surface.addState(new int[]{}, look.micro(true));
                pill.setBackground(look.pressable(surface));
                TextViewCompat.setTextAppearance(pill, R.style.TextAppearance_T8_V2_Action);
                pill.setTextColor(look.color(R.color.v2_text));
                pill.setGravity(Gravity.CENTER);
                pill.setText(String.valueOf(value));
                pill.setContentDescription(getString(R.string.survey_scale_value, value));
                pill.setMinHeight(getResources().getDimensionPixelSize(R.dimen.v2_touch));
                pill.setMinimumHeight(getResources().getDimensionPixelSize(R.dimen.v2_touch));
                pill.setPadding(0, 0, 0, 0);
                final int chosen = value;
                pill.setOnClickListener(v -> {
                    answer.setValue(chosen);
                    for (CompoundButton other : pills) other.setChecked(other == pill);
                });
                pills.add(pill);
                final LinearLayout.LayoutParams share = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                final int apart = getResources().getDimensionPixelSize(R.dimen.v2_space_xs) / 2;
                share.setMarginStart(apart);
                share.setMarginEnd(apart);
                row.addView(pill, share);
            }
            card.addView(row, GlassViews.wide(this, R.dimen.v2_space_xs));
        }
        card.addView(text(R.style.TextAppearance_T8_V2_Small, getString(R.string.survey_scale_bounds,
                question.getScaleMin(), question.getScaleMax()), true), GlassViews.wide(this, R.dimen.v2_space_xs));
    }

    private void text(@NonNull LinearLayout card, @NonNull modelSurveyAnswer answer) {
        final EditText field = new EditText(this);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setMinLines(2);
        field.setHint(R.string.survey_answer_text_hint);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(SurveyRules.MAX_TEXT_ANSWER)});
        EdgeField.dress(field);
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
        card.addView(field, GlassViews.wide(this, R.dimen.v2_space_s));
    }

    private void ranking(@NonNull LinearLayout card, @NonNull modelSurveyQuestion question,
                         @NonNull modelSurveyAnswer answer) {
        answer.setChoices(SurveyRules.initialOrder(question.getOptions().size()));
        card.addView(text(R.style.TextAppearance_T8_V2_Small, getString(R.string.survey_answer_ranking_hint), true),
                GlassViews.wide(this, R.dimen.v2_space_xs));
        card.addView(RankingList.of(this, question, answer), GlassViews.wide(this, R.dimen.v2_space_xs));
    }

    /** « Page 1 sur 3 », « Page précédente » neutral, « Page suivante » or « Envoyer mes réponses » main. */
    private void pageControls() {
        pageLabel = GlassViews.heading(this, "");
        content.addView(pageLabel, GlassViews.fitted(this, R.dimen.v2_space_m));
        ((LinearLayout.LayoutParams) pageLabel.getLayoutParams()).gravity = Gravity.CENTER_HORIZONTAL;
        final LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        previous = GlassViews.action(this, R.string.survey_page_previous, WaveWindow.Kind.NEUTRAL);
        previous.setOnClickListener(v -> showPage(shownPage - 1));
        next = GlassViews.action(this, R.string.survey_page_next, WaveWindow.Kind.MAIN);
        next.setOnClickListener(v -> {
            final int missing = SurveyRules.firstIncompleteOn(survey.getQuestions(), answers, shownPage);
            if (missing >= 0) {
                snack(getString(R.string.survey_answer_incomplete, missing + 1));
                return;
            }
            showPage(shownPage + 1);
        });
        send = GlassViews.action(this, R.string.survey_answer_send, WaveWindow.Kind.MAIN);
        send.setOnClickListener(v -> confirmAnswer(send));
        final int apart = getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        for (Button button : new Button[]{previous, next, send}) {
            final LinearLayout.LayoutParams share = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (button != previous) share.setMarginStart(apart);
            row.addView(button, share);
        }
        content.addView(row, GlassViews.wide(this, R.dimen.v2_space_s));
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
        scroll.scrollTo(0, 0);
    }

    private void confirmAnswer(@NonNull Button send) {
        final int missing = SurveyRules.firstIncomplete(survey.getQuestions(), answers);
        if (missing >= 0) {
            showPage(SurveyRules.pageIndexes(survey.getQuestions())[missing]);
            snack(getString(R.string.survey_answer_incomplete, missing + 1));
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
        progress.setIndeterminateTintList(ColorStateList.valueOf(Look.of(this).ambiance().accent()));
        final LinearLayout.LayoutParams centred = GlassViews.fitted(this, R.dimen.v2_space_l);
        centred.gravity = Gravity.CENTER_HORIZONTAL;
        content.addView(progress, centred);
        server().callAs((client, me) -> client.surveys().results(me, survey.getIdSurvey()), new t8Call.onResult<>() {
            @Override
            public void onSuccess(modelSurveyResults results) {
                if (isFinishing() || isDestroyed()) return;
                content.removeView(progress);
                drawResults(results);
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                content.removeView(progress);
                final int refusal = SurveyRules.refusalOf(reason);
                content.addView(note(refusal != 0 ? getString(refusal) : CallFailureText.of(getResources(), reason, null)),
                        GlassViews.wide(activitySurvey.this, R.dimen.v2_space_m));
            }
        });
    }

    private void drawResults(@NonNull modelSurveyResults results) {
        content.addView(GlassViews.heading(this, getString(R.string.survey_results_title)),
                GlassViews.fitted(this, R.dimen.v2_space_l));
        final int total = results.getAnswerCount();
        content.addView(text(R.style.TextAppearance_T8_V2_Small,
                getResources().getQuantityString(R.plurals.survey_answers, total, total), true),
                GlassViews.wide(this, R.dimen.v2_space_xs));
        final List<modelSurveyQuestion> questions = survey.getQuestions();
        for (int i = 0; i < questions.size() && i < results.getQuestions().size(); i++) {
            final modelSurveyQuestion question = questions.get(i);
            final modelSurveyResults.Question result = results.getQuestions().get(i);
            final LinearLayout card = questionCard(i, question);
            switch (question.getType()) {
                case single, multiple -> optionResults(card, question.getOptions(), result.getCounts(), total);
                case scale -> scaleResults(card, question, result.getCounts());
                case ranking -> rankingResults(card, question.getOptions(), result.getMeanRanks());
                case text -> textResults(card, result.getTexts());
            }
            content.addView(card, GlassViews.wide(this, R.dimen.v2_space_s));
        }
    }

    /** A bar of the ambiance per option, filled to its share; the leading ones in the full ambiance. */
    private void optionResults(@NonNull LinearLayout card, @NonNull List<String> options, @NonNull List<Integer> counts,
                               int total) {
        final Set<Integer> leaders = ResultBars.leaders(counts);
        for (int o = 0; o < options.size() && o < counts.size(); o++) {
            final int count = counts.get(o) == null ? 0 : counts.get(o);
            final int percent = ResultBars.percent(count, total);
            final LinearLayout block = bar(options.get(o), getString(R.string.survey_result_share, count, percent),
                    percent, leaders.contains(o));
            block.setContentDescription(getString(R.string.survey_result_option, options.get(o), count, total, percent));
            card.addView(block, GlassViews.wide(this, R.dimen.v2_space_s));
        }
    }

    /** A line of the results: its label and its figure in a micro-card, then its bar. Read as one by TalkBack. */
    @NonNull
    private LinearLayout bar(@NonNull String label, @NonNull String figure, int progress, boolean leading) {
        final Look look = Look.of(this);
        final LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        final LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        line.addView(text(R.style.TextAppearance_T8_V2_Body, label, false),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        final TextView share = text(R.style.TextAppearance_T8_V2_Small, figure, false);
        share.setBackground(leading ? look.chip() : look.micro(true));
        final int horizontal = getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        final int vertical = Math.round(2 * getResources().getDisplayMetrics().density);
        share.setPadding(horizontal, vertical, horizontal, vertical);
        final LinearLayout.LayoutParams beside = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        beside.setMarginStart(horizontal);
        line.addView(share, beside);
        block.addView(line);
        final ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        AmbianceBar.dress(bar, leading);
        bar.setMax(100);
        bar.setProgress(progress);
        bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        final LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                dp(BAR_DP));
        size.topMargin = getResources().getDimensionPixelSize(R.dimen.v2_space_xs);
        block.addView(bar, size);
        return block;
    }

    /** A scale: a column per value (the most chosen in the full ambiance), then its mean on T9's graded bar. */
    private void scaleResults(@NonNull LinearLayout card, @NonNull modelSurveyQuestion question,
                              @NonNull List<Integer> counts) {
        final Look look = Look.of(this);
        final Set<Integer> leaders = ResultBars.leaders(counts);
        final List<Float> heights = ResultBars.columns(counts);
        final LinearLayout columns = new LinearLayout(this);
        columns.setOrientation(LinearLayout.HORIZONTAL);
        columns.setGravity(Gravity.BOTTOM);
        for (int s = 0; s < counts.size(); s++) {
            final int value = question.getScaleMin() + s;
            final int count = counts.get(s) == null ? 0 : counts.get(s);
            final LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
            column.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            column.setContentDescription(getString(R.string.survey_result_value, value, count));
            final TextView figure = text(R.style.TextAppearance_T8_V2_Small, String.valueOf(count), true);
            figure.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            column.addView(figure);
            final View pillar = new View(this);
            final GradientDrawable fill = new GradientDrawable();
            final float radius = getResources().getDimensionPixelSize(R.dimen.v2_radius_micro);
            fill.setCornerRadii(new float[]{radius, radius, radius, radius, 0, 0, 0, 0});
            fill.setColor(leaders.contains(s) ? look.ambiance().accent()
                    : Ambiance.withAlpha(look.ambiance().accent(), AmbianceBar.HALF_ALPHA));
            pillar.setBackground(count == 0 ? new ColorDrawable(Color.TRANSPARENT) : fill);
            final LinearLayout.LayoutParams pillarSize = new LinearLayout.LayoutParams(dp(BAR_DP * 3),
                    Math.max(dp(2), Math.round(heights.get(s) * dp(COLUMNS_DP))));
            pillarSize.topMargin = getResources().getDimensionPixelSize(R.dimen.v2_space_xs);
            column.addView(pillar, pillarSize);
            final TextView name = text(R.style.TextAppearance_T8_V2_Small, String.valueOf(value), false);
            name.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            column.addView(name);
            columns.addView(column, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        card.addView(columns, GlassViews.wide(this, R.dimen.v2_space_m));

        final double mean = ResultBars.mean(counts, question.getScaleMin());
        if (Double.isNaN(mean)) return;
        final String said = getString(R.string.survey_result_mean, String.format(locale(), "%.1f", mean));
        final GradedBar graded = new GradedBar(this);
        graded.setPosition(ResultBars.meanPosition(mean, question.getScaleMin(), question.getScaleMax()));
        graded.setContentDescription(said);
        card.addView(graded, GlassViews.wide(this, R.dimen.v2_space_m));
        final TextView caption = text(R.style.TextAppearance_T8_V2_Small, said, false);
        caption.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        card.addView(caption, GlassViews.wide(this, R.dimen.v2_space_xs));
    }

    /** A ranking from the preferred: its place, its label and its mean rank, a bar full for the first. */
    private void rankingResults(@NonNull LinearLayout card, @NonNull List<String> options,
                                @NonNull List<Double> meanRanks) {
        card.addView(text(R.style.TextAppearance_T8_V2_Small, getString(R.string.survey_results_mean_rank), true),
                GlassViews.wide(this, R.dimen.v2_space_xs));
        final List<Integer> order = ResultBars.rankingOrder(meanRanks);
        final int count = Math.min(options.size(), meanRanks.size());
        Double first = null;
        int place = 0;
        for (int option : order) {
            if (option >= count) continue;
            place++;
            final double mean = meanRanks.get(option) == null ? Double.NaN : meanRanks.get(option);
            if (first == null) first = mean;
            final String shown = String.format(locale(), "%.1f", mean);
            final LinearLayout block = bar(place + ". " + options.get(option),
                    getString(R.string.survey_result_mean_rank, shown), ResultBars.rankProgress(mean, count),
                    first.equals(mean));
            block.setContentDescription(getString(R.string.survey_result_ranked, place, options.get(option), shown));
            card.addView(block, GlassViews.wide(this, R.dimen.v2_space_s));
        }
    }

    /** The free answers, each a quote: a micro-card with a line of the ambiance at its start. */
    private void textResults(@NonNull LinearLayout card, @NonNull List<String> texts) {
        if (texts.isEmpty()) {
            card.addView(text(R.style.TextAppearance_T8_V2_Small, getString(R.string.survey_result_no_text), true),
                    GlassViews.wide(this, R.dimen.v2_space_s));
            return;
        }
        final Look look = Look.of(this);
        final int space = getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        for (String answer : texts) {
            final LinearLayout quote = new LinearLayout(this);
            quote.setOrientation(LinearLayout.HORIZONTAL);
            quote.setBackground(look.micro(false));
            quote.setPadding(space, space, space, space);
            final View line = new View(this);
            final GradientDrawable stroke = new GradientDrawable();
            stroke.setCornerRadius(dp(QUOTE_LINE_DP));
            stroke.setColor(look.ambiance().accent());
            line.setBackground(stroke);
            quote.addView(line, new LinearLayout.LayoutParams(dp(QUOTE_LINE_DP), LinearLayout.LayoutParams.MATCH_PARENT));
            final LinearLayout.LayoutParams after = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            after.setMarginStart(space);
            quote.addView(text(R.style.TextAppearance_T8_V2_Body, answer, false), after);
            card.addView(quote, GlassViews.wide(this, R.dimen.v2_space_xs));
        }
    }

    // ------------------------------------------------------------------ helpers

    /** A text of the page, in its v2 style; {@code secondary} for the lines that complete another. */
    @NonNull
    private TextView text(int appearance, @NonNull CharSequence value, boolean secondary) {
        final TextView view = GlassViews.text(this, appearance, value);
        view.setTextColor(Look.of(this).color(secondary ? R.color.v2_text_secondary : R.color.v2_text));
        return view;
    }

    /** A sentence alone (why the results are hidden, a refusal) in a micro-card. */
    @NonNull
    private TextView note(@NonNull String sentence) {
        final TextView view = text(R.style.TextAppearance_T8_V2_Small, sentence, false);
        view.setBackground(Look.of(this).micro(false));
        final int padding = getResources().getDimensionPixelSize(R.dimen.v2_space_m);
        view.setPadding(padding, padding, padding, padding);
        return view;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @NonNull
    private Locale locale() {
        return getResources().getConfiguration().getLocales().get(0);
    }

    private void snack(@NonNull String message) {
        fonctionSnackBarService.make(this, message, Snackbar.LENGTH_LONG).show();
    }

    private void showFailure(@Nullable String reason) {
        final int refusal = SurveyRules.refusalOf(reason);
        snack(refusal != 0 ? getString(refusal) : CallFailureText.of(getResources(), reason, null));
    }
}
