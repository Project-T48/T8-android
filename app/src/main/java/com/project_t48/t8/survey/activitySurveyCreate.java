package com.project_t48.t8.survey;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumSurveyQuestionType;
import com.projectt48.T6.enums.enumSurveyResults;
import com.projectt48.T6.model.modelSurvey;
import com.projectt48.T6.model.modelSurveyQuestion;

import java.util.ArrayList;
import java.util.List;

/**
 * Creates a survey in a group (HiF APRES-TESTS.md §2): a title, who sees the results and when (fixed now), how many
 * days it stays open (at most the display hours of the circle, read as days), and its questions. Media in questions
 * are not offered yet: they will follow the message media rules.
 */
public class activitySurveyCreate extends activityBase {

    private static final String EXTRA_GROUP = "idGroup";

    /** The kinds of question, in the order of the list. */
    private static final enumSurveyQuestionType[] TYPES = enumSurveyQuestionType.values();

    private String idGroup;
    private EditText title;
    private RadioGroup visibility;
    private NumberPicker days;
    private EditText places;
    private android.widget.TextView placesCost;
    private LinearLayout questions;
    private Button send;
    private int maxDays;
    private final List<QuestionEditor> editors = new ArrayList<>();

    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull String idGroup) {
        return new Intent(context, activitySurveyCreate.class).putExtra(EXTRA_GROUP, idGroup);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        idGroup = getIntent().getStringExtra(EXTRA_GROUP);
        if (idGroup == null) {
            finish();
            return;
        }
        maxDays = SurveyRules.maxDays(fonctionUserPreferences.getCircleRights());

        final LinearLayout page = SurveyViews.page(this);
        page.addView(SurveyViews.title(this, getString(R.string.survey_new)));
        page.addView(SurveyViews.text(this, getString(R.string.survey_create_explain)), SurveyViews.wide(this, 8));

        page.addView(SurveyViews.heading(this, getString(R.string.survey_create_title_label)));
        title = new EditText(this);
        title.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        title.setMinHeight(SurveyViews.dp(this, 48));
        page.addView(title);

        page.addView(SurveyViews.heading(this, getString(R.string.survey_create_results_label)));
        visibility = new RadioGroup(this);
        addChoice(visibility, R.string.survey_results_after_answer, enumSurveyResults.afterAnswer, true);
        addChoice(visibility, R.string.survey_results_at_close, enumSurveyResults.atClose, false);
        addChoice(visibility, R.string.survey_results_author_only, enumSurveyResults.authorOnly, false);
        page.addView(visibility);

        page.addView(SurveyViews.heading(this, getString(R.string.survey_create_days_label, maxDays)));
        if (maxDays < 1) {
            page.addView(SurveyViews.text(this, getString(R.string.survey_create_no_days)));
        }
        days = new NumberPicker(this);
        days.setMinValue(1);
        days.setMaxValue(Math.max(1, maxDays));
        days.setValue(Math.max(1, Math.min(7, maxDays)));
        days.setEnabled(maxDays >= 1);
        page.addView(days);

        // the places: the participants the creator pays for (HiF APRES-TESTS.md §10)
        page.addView(SurveyViews.heading(this, getString(R.string.survey_create_places_label)));
        places = new EditText(this);
        places.setInputType(InputType.TYPE_CLASS_NUMBER);
        places.setText("10");
        places.setMinHeight(SurveyViews.dp(this, 48));
        page.addView(places);
        placesCost = SurveyViews.text(this, "");
        page.addView(placesCost);
        places.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                showPlacesCost();
            }
        });
        showPlacesCost();

        page.addView(SurveyViews.heading(this, getString(R.string.survey_create_questions_label)));
        questions = SurveyViews.column(this);
        page.addView(questions);
        final Button add = SurveyViews.quietButton(this, R.string.survey_create_add_question);
        add.setOnClickListener(v -> addQuestion());
        page.addView(add, SurveyViews.wide(this, 8));

        send = SurveyViews.button(this, R.string.survey_create_send);
        send.setOnClickListener(v -> send());
        send.setEnabled(maxDays >= 1);
        page.addView(send, SurveyViews.wide(this, 16));

        addQuestion();
    }

    /** About what the places cost, from the cost of one that HiF gave; the rule alone when it did not. */
    private void showPlacesCost() {
        final double cost = com.project_t48.t8.fonction.PointCosts.places(fonctionUserPreferences.getCircleRights(),
                SurveyRules.placesOf(places.getText()));
        placesCost.setText(cost >= 0
                ? getString(R.string.survey_create_places_cost, com.project_t48.t8.fonction.PointsText.number(getResources(), cost))
                : getString(R.string.survey_create_places_rule));
    }

    private void addChoice(@NonNull RadioGroup group, int text, @NonNull enumSurveyResults value, boolean checked) {
        final RadioButton button = new RadioButton(this);
        button.setId(View.generateViewId());
        button.setText(text);
        button.setTag(value);
        button.setMinHeight(SurveyViews.dp(this, 48));
        group.addView(button);
        if (checked) group.check(button.getId());
    }

    private void addQuestion() {
        if (editors.size() >= SurveyRules.MAX_QUESTIONS) return;
        final QuestionEditor editor = new QuestionEditor(this);
        editors.add(editor);
        questions.addView(editor.root, SurveyViews.wide(this, 12));
        renumber();
    }

    private void remove(@NonNull QuestionEditor editor) {
        editors.remove(editor);
        questions.removeView(editor.root);
        renumber();
    }

    private void renumber() {
        for (int i = 0; i < editors.size(); i++) {
            editors.get(i).number.setText(getString(R.string.survey_create_question_number, i + 1));
            // the first question always opens the first page
            editors.get(i).newPage.setVisibility(i == 0 ? View.GONE : View.VISIBLE);
        }
    }

    private void send() {
        final List<modelSurveyQuestion> built = new ArrayList<>();
        final List<Boolean> newPages = new ArrayList<>();
        for (QuestionEditor editor : editors) {
            built.add(editor.build());
            newPages.add(editor.newPage.isChecked());
        }
        SurveyRules.paginate(built, newPages);
        int problem = SurveyRules.problemOf(title.getText().toString(), built, days.getValue(), maxDays);
        final int placeCount = SurveyRules.placesOf(places.getText());
        if (problem == 0) problem = SurveyRules.placesProblem(placeCount);
        if (problem != 0) {
            fonctionSnackBarService.make(this, getString(problem), Snackbar.LENGTH_LONG).show();
            return;
        }
        final modelSurvey survey = new modelSurvey();
        survey.setTitle(title.getText().toString().strip());
        survey.setQuestions(built);
        survey.setPlaces(placeCount);
        final View checked = visibility.findViewById(visibility.getCheckedRadioButtonId());
        survey.setResults(checked != null && checked.getTag() instanceof enumSurveyResults chosen
                ? chosen : enumSurveyResults.afterAnswer);
        survey.setClosesAt(System.currentTimeMillis() + days.getValue() * 86_400_000L);

        send.setEnabled(false);
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        t8Call.run(() -> t8Client.get(this).surveys().create(idUser, idGroup, survey), new t8Call.onResult<>() {
            @Override
            public void onSuccess(String idSurvey) {
                if (isFinishing() || isDestroyed()) return;
                finish();
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                send.setEnabled(true);
                final int refusal = SurveyRules.refusalOf(reason);
                fonctionSnackBarService.make(activitySurveyCreate.this, refusal != 0 ? getString(refusal)
                        : CallFailureText.of(getResources(), reason, null), Snackbar.LENGTH_LONG).show();
            }
        });
    }

    /** The fields of one question: its kind, its text, its options or its scale. */
    private final class QuestionEditor {

        final LinearLayout root;
        final android.widget.TextView number;
        final android.widget.CheckBox newPage;
        final Spinner type;
        final EditText label;
        final EditText options;
        final LinearLayout scale;
        final EditText scaleMin;
        final EditText scaleMax;

        QuestionEditor(@NonNull Context context) {
            root = SurveyViews.column(context);
            final int padding = SurveyViews.dp(context, 12);
            root.setPadding(padding, padding, padding, padding);
            root.setBackgroundResource(R.drawable.bg_survey_card);

            number = SurveyViews.heading(context, "");
            root.addView(number);

            newPage = new android.widget.CheckBox(context);
            newPage.setText(R.string.survey_create_new_page);
            newPage.setMinHeight(SurveyViews.dp(context, 48));
            root.addView(newPage);

            type = new Spinner(context);
            final String[] names = new String[TYPES.length];
            for (int i = 0; i < TYPES.length; i++) names[i] = getString(SurveyTexts.typeName(TYPES[i]));
            final ArrayAdapter<String> adapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, names);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            type.setAdapter(adapter);
            type.setMinimumHeight(SurveyViews.dp(context, 48));
            root.addView(type);

            label = new EditText(context);
            label.setHint(R.string.survey_create_question_hint);
            label.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                    | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            root.addView(label);

            options = new EditText(context);
            options.setHint(R.string.survey_create_options_hint);
            options.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            options.setMinLines(3);
            root.addView(options);

            scale = new LinearLayout(context);
            scale.setOrientation(LinearLayout.HORIZONTAL);
            scaleMin = numberField(context, "1");
            scaleMax = numberField(context, "5");
            scale.addView(SurveyViews.text(context, getString(R.string.survey_create_scale_from)));
            scale.addView(scaleMin);
            scale.addView(SurveyViews.text(context, getString(R.string.survey_create_scale_to)));
            scale.addView(scaleMax);
            root.addView(scale);

            final Button delete = SurveyViews.quietButton(context, R.string.survey_create_remove_question);
            delete.setOnClickListener(v -> remove(this));
            root.addView(delete);

            type.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    showFieldsOf(TYPES[position]);
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });
            showFieldsOf(TYPES[0]);
        }

        private EditText numberField(@NonNull Context context, @NonNull String value) {
            final EditText field = new EditText(context);
            field.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
            field.setText(value);
            field.setMinWidth(SurveyViews.dp(context, 56));
            return field;
        }

        private void showFieldsOf(@NonNull enumSurveyQuestionType kind) {
            options.setVisibility(kind.hasOptions() ? View.VISIBLE : View.GONE);
            scale.setVisibility(kind == enumSurveyQuestionType.scale ? View.VISIBLE : View.GONE);
        }

        @NonNull
        modelSurveyQuestion build() {
            final modelSurveyQuestion question = new modelSurveyQuestion();
            final enumSurveyQuestionType kind = TYPES[Math.max(0, type.getSelectedItemPosition())];
            question.setType(kind);
            question.setLabel(label.getText().toString().strip());
            if (kind.hasOptions()) question.setOptions(SurveyRules.optionsOf(options.getText()));
            if (kind == enumSurveyQuestionType.scale) {
                question.setScaleMin(parse(scaleMin, 1));
                question.setScaleMax(parse(scaleMax, 5));
            }
            return question;
        }

        private int parse(@NonNull EditText field, int fallback) {
            try {
                return Integer.parseInt(field.getText().toString().strip());
            } catch (NumberFormatException notANumber) {
                return fallback;
            }
        }
    }
}
