package com.project_t48.t8.survey;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.view.AccessibilityDelegateCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.CheckChip;
import com.project_t48.t8.design.EdgeField;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.PillTabs;
import com.project_t48.t8.design.Stepper;
import com.project_t48.t8.design.T9Switch;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.projectt48.T6.enums.enumSurveyQuestionType;
import com.projectt48.T6.enums.enumSurveyResults;
import com.projectt48.T6.model.modelSurvey;
import com.projectt48.T6.model.modelSurveyQuestion;

import java.util.ArrayList;
import java.util.List;

/**
 * Creates a survey in a group (HiF APRES-TESTS.md §2): a title, who sees the results and when (fixed now), how many
 * days it stays open (at most the display hours of the circle, read as days), its places, and its questions. Media in
 * questions are not offered yet: they will follow the message media rules.
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 8; owner, 2026-12-01: « des vrais composants graphiques à la place du texte
 * 1 par ligne », « Tuiles à icône », « des include checkbox + label, radioButton + label », « Comme les événements »):
 * on the page of the web, glass cards. Who sees the results in pills; the days in chips and « − 7 j + »; the places in
 * « − 10 + » with the price in a micro-card. A card per question: its kind in tiles with an icon, its text, and each
 * option a row with the include of its kind (a radio button, a box to tick, its place), its label in a T9 field, ✕ to
 * take it away and « Ajouter une option »; a scale in two steppers; « nouvelle page » as the T9 switch.
 */
public class activitySurveyCreate extends activityBase {

    private static final String EXTRA_GROUP = "idGroup";
    /** Is the group the account's own personal space, where it has the rights of the Masters? */
    private static final String EXTRA_OWN_SPACE = "ownSpace";

    /** The kinds of question, in the order of the tiles, with their icon. */
    private static final enumSurveyQuestionType[] TYPES = {enumSurveyQuestionType.single,
            enumSurveyQuestionType.multiple, enumSurveyQuestionType.scale, enumSurveyQuestionType.text,
            enumSurveyQuestionType.ranking};
    @DrawableRes
    private static final int[] TYPE_ICONS = {R.drawable.survey_type_single, R.drawable.survey_type_multiple,
            R.drawable.survey_type_scale, R.drawable.survey_type_text, R.drawable.survey_type_ranking};
    /** Who sees the results, in the order of the pills, with the sentence that says it fully. */
    private static final enumSurveyResults[] VISIBILITIES = {enumSurveyResults.afterAnswer, enumSurveyResults.atClose,
            enumSurveyResults.authorOnly};
    private static final int[] VISIBILITY_PILLS = {R.string.survey_results_pill_after, R.string.survey_results_pill_close,
            R.string.survey_results_pill_author};
    private static final int[] VISIBILITY_SENTENCES = {R.string.survey_results_after_answer,
            R.string.survey_results_at_close, R.string.survey_results_author_only};
    /** The places and the days offered first, as before. */
    private static final int FIRST_PLACES = 10;
    private static final int FIRST_DAYS = 7;
    /** The scale offered first, and how low its start may go. */
    private static final int FIRST_SCALE_MIN = 1;
    private static final int FIRST_SCALE_MAX = 5;
    private static final int LOWEST_SCALE = -10;

    private String idGroup;
    private boolean ownSpace;
    private EditText title;
    private enumSurveyResults visibility = enumSurveyResults.afterAnswer;
    private Stepper days;
    private final List<CheckBox> dayChips = new ArrayList<>();
    private Stepper places;
    private TextView placesCost;
    private LinearLayout questions;
    private Button addQuestion;
    private Button send;
    private int maxDays;
    private final List<QuestionEditor> editors = new ArrayList<>();

    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull String idGroup, boolean ownSpace) {
        return com.project_t48.t8.chat.ChatServers.tag(new Intent(context, activitySurveyCreate.class).putExtra(EXTRA_GROUP, idGroup)
                .putExtra(EXTRA_OWN_SPACE, ownSpace), context);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        idGroup = getIntent().getStringExtra(EXTRA_GROUP);
        ownSpace = getIntent().getBooleanExtra(EXTRA_OWN_SPACE, false);
        if (idGroup == null) {
            finish();
            return;
        }
        maxDays = SurveyRules.maxDays(server().rightsIn(ownSpace));

        Backdrop.install(this,this.getWindow().getDecorView(), true);
        setContentView(R.layout.activity_survey_create);
        final Look look = Look.of(this);
        findViewById(R.id.survey_create_title).setBackground(look.micro(true));
        findViewById(R.id.survey_create_questions_heading).setBackground(look.micro(true));
        for (int card : new int[]{R.id.survey_create_card_survey, R.id.survey_create_card_results,
                R.id.survey_create_card_days, R.id.survey_create_card_places}) {
            findViewById(card).setBackground(look.card(false));
        }

        title = findViewById(R.id.survey_create_name);
        EdgeField.dress(title);
        title.setFilters(new InputFilter[]{new InputFilter.LengthFilter(SurveyRules.maxTitle())});

        visibilitySection();
        daysSection(look);
        placesSection(look);

        questions = findViewById(R.id.survey_create_questions);
        addQuestion = findViewById(R.id.survey_create_add_question);
        ActionButton.dress(addQuestion, WaveWindow.Kind.NEUTRAL);
        addQuestion.setOnClickListener(v -> addQuestion());
        send = findViewById(R.id.survey_create_send);
        ActionButton.dress(send, WaveWindow.Kind.MAIN);
        send.setOnClickListener(v -> send());
        send.setEnabled(maxDays >= 1);

        addQuestion();
    }

    // ------------------------------------------------------------------ the survey

    /** Who sees the results, in pills; the sentence of the one chosen below them. */
    private void visibilitySection() {
        final TextView help = findViewById(R.id.survey_create_results_help);
        help.setTextColor(Look.of(this).color(R.color.v2_text_secondary));
        final TabLayout pills = findViewById(R.id.survey_create_results);
        PillTabs.dress(pills);
        pills.removeAllTabs();
        for (int label : VISIBILITY_PILLS) pills.addTab(pills.newTab().setText(label));
        pills.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                final int position = Math.max(0, Math.min(VISIBILITIES.length - 1, tab.getPosition()));
                visibility = VISIBILITIES[position];
                help.setText(VISIBILITY_SENTENCES[position]);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        help.setText(VISIBILITY_SENTENCES[0]);
    }

    /** The usual days the circle allows in chips, and « − 7 j + » day by day. */
    private void daysSection(@NonNull Look look) {
        final TextView label = findViewById(R.id.survey_create_days_label);
        label.setText(getString(R.string.survey_create_days_label, maxDays));
        if (maxDays < 1) findViewById(R.id.survey_create_no_days).setVisibility(View.VISIBLE);
        final ChipGroup chips = findViewById(R.id.survey_create_days);
        days = Stepper.of(findViewById(R.id.survey_create_days_stepper))
                .describe(getString(R.string.survey_create_days_less), getString(R.string.survey_create_days_more))
                .format(value -> getString(R.string.survey_create_days_value, value))
                .bounds(1, Math.max(1, maxDays))
                .onChange(value -> {
                    for (CheckBox chip : dayChips) chip.setChecked(Integer.valueOf(value).equals(chip.getTag()));
                });
        for (int value : SurveyRules.dayChips(maxDays)) {
            final CheckBox chip = new CheckBox(this);
            chip.setText(getString(R.string.survey_create_days_value, value));
            chip.setTag(value);
            CheckChip.dress(chip);
            chip.setOnClickListener(v -> days.set(value));
            chips.addView(chip);
            dayChips.add(chip);
        }
        days.set(Math.max(1, Math.min(FIRST_DAYS, maxDays)));
        days.setEnabled(maxDays >= 1);
    }

    /** « − 10 + » by round steps, and about what they cost in a micro-card. */
    private void placesSection(@NonNull Look look) {
        placesCost = findViewById(R.id.survey_create_cost);
        placesCost.setBackground(look.micro(false));
        placesCost.setTextColor(look.color(R.color.v2_text));
        places = Stepper.of(findViewById(R.id.survey_create_places_stepper))
                .describe(getString(R.string.survey_create_places_less), getString(R.string.survey_create_places_more))
                .step(SurveyRules::nextPlaces)
                .bounds(1, SurveyRules.maxPlaces())
                .onChange(value -> showPlacesCost());
        places.set(FIRST_PLACES);
    }

    /** About what the places cost, from the cost of one that HiF gave; the rule alone when it did not. */
    private void showPlacesCost() {
        final double cost = com.projectt48.T7.account.PointCosts.places(server().rightsIn(ownSpace), places.value());
        placesCost.setText(cost >= 0
                ? getString(R.string.survey_create_places_cost, PointsText.number(getResources(), cost))
                : getString(R.string.survey_create_places_rule));
    }

    // ------------------------------------------------------------------ the questions

    private void addQuestion() {
        if (editors.size() >= SurveyRules.maxQuestions()) return;
        final QuestionEditor editor = new QuestionEditor();
        editors.add(editor);
        questions.addView(editor.root, com.project_t48.t8.design.GlassViews.wide(this, R.dimen.v2_space_s));
        renumber();
    }

    private void remove(@NonNull QuestionEditor editor) {
        editors.remove(editor);
        questions.removeView(editor.root);
        renumber();
    }

    private void renumber() {
        for (int i = 0; i < editors.size(); i++) {
            final QuestionEditor editor = editors.get(i);
            editor.number.setText(getString(R.string.survey_create_question_number, i + 1));
            // the first question always opens the first page
            editor.newPage.setVisibility(i == 0 ? View.GONE : View.VISIBLE);
            // a survey keeps one question at least
            editor.remove.setVisibility(editors.size() > 1 ? View.VISIBLE : View.GONE);
        }
        addQuestion.setEnabled(editors.size() < SurveyRules.maxQuestions());
    }

    private void send() {
        final List<modelSurveyQuestion> built = new ArrayList<>();
        final List<Boolean> newPages = new ArrayList<>();
        for (QuestionEditor editor : editors) {
            built.add(editor.build());
            newPages.add(editor.newPage.isChecked());
        }
        SurveyRules.paginate(built, newPages);
        int problem = SurveyRules.problemOf(title.getText().toString(), built, days.value(), maxDays);
        final int placeCount = places.value();
        if (problem == 0) problem = SurveyRules.placesProblem(placeCount);
        // a field that is wrong turns red (as the creation of an event)
        EdgeField.invalid(title, problem == R.string.survey_problem_title);
        for (int i = 0; i < editors.size(); i++) {
            final int own = SurveyRules.problemOf(built.get(i));
            EdgeField.invalid(editors.get(i).label, own == R.string.survey_problem_label);
        }
        if (problem != 0) {
            fonctionSnackBarService.make(this, getString(problem), Snackbar.LENGTH_LONG).show();
            return;
        }
        final modelSurvey survey = new modelSurvey();
        survey.setTitle(title.getText().toString().strip());
        survey.setQuestions(built);
        survey.setPlaces(placeCount);
        survey.setResults(visibility);
        survey.setClosesAt(System.currentTimeMillis() + days.value() * 86_400_000L);

        send.setEnabled(false);
        server().callAs((client, me) -> client.surveys().create(me, idGroup, survey), new t8Call.onResult<>() {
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

    /** One question's card: its kind in tiles, its text, its options as includes, or its scale. */
    private final class QuestionEditor {

        final View root;
        final TextView number;
        final SwitchCompat newPage;
        final EditText label;
        final Button remove;
        private final LinearLayout types;
        private final LinearLayout options;
        private final Button addOption;
        private final View scale;
        private final Stepper scaleMin;
        private final Stepper scaleMax;
        private final List<View> optionRows = new ArrayList<>();
        private enumSurveyQuestionType type = enumSurveyQuestionType.single;

        QuestionEditor() {
            final Look look = Look.of(activitySurveyCreate.this);
            root = LayoutInflater.from(activitySurveyCreate.this).inflate(R.layout.item_survey_question_edit, questions,
                    false);
            root.setBackground(look.card(false));
            number = root.findViewById(R.id.survey_question_number);
            number.setBackground(look.micro(true));
            number.setTextColor(look.color(R.color.v2_text));
            newPage = root.findViewById(R.id.survey_question_new_page);
            T9Switch.dress(newPage);
            types = root.findViewById(R.id.survey_question_types);
            label = root.findViewById(R.id.survey_question_label);
            EdgeField.dress(label);
            label.setFilters(new InputFilter[]{new InputFilter.LengthFilter(SurveyRules.maxLabel())});
            options = root.findViewById(R.id.survey_question_options);
            addOption = root.findViewById(R.id.survey_question_add_option);
            ActionButton.dress(addOption, WaveWindow.Kind.NEUTRAL);
            addOption.setOnClickListener(v -> {
                final EditText field = addOptionRow();
                if (field != null) field.requestFocus();
            });
            scale = root.findViewById(R.id.survey_question_scale);
            scaleMax = Stepper.of(root.findViewById(R.id.survey_question_scale_max))
                    .describe(getString(R.string.survey_create_scale_max_less),
                            getString(R.string.survey_create_scale_max_more));
            scaleMin = Stepper.of(root.findViewById(R.id.survey_question_scale_min))
                    .describe(getString(R.string.survey_create_scale_min_less),
                            getString(R.string.survey_create_scale_min_more))
                    .bounds(LOWEST_SCALE, -LOWEST_SCALE)
                    .onChange(min -> {
                        // the end follows the start: two values at least, eleven at most
                        final int[] bounds = SurveyRules.scaleMaxBounds(min);
                        scaleMax.bounds(bounds[0], bounds[1]);
                    });
            scaleMin.set(FIRST_SCALE_MIN);
            scaleMax.set(FIRST_SCALE_MAX);
            remove = root.findViewById(R.id.survey_question_remove);
            ActionButton.dress(remove, WaveWindow.Kind.DESTRUCTIVE);
            remove.setOnClickListener(v -> remove(this));

            for (int t = 0; t < TYPES.length; t++) types.addView(tile(TYPES[t], TYPE_ICONS[t]));
            for (int o = 0; o < SurveyRules.MIN_OPTIONS; o++) addOptionRow();
            setType(enumSurveyQuestionType.single);
        }

        /** A kind of question as a tile: its icon and its name, read as a radio button by TalkBack. */
        @NonNull
        private View tile(@NonNull enumSurveyQuestionType kind, @DrawableRes int icon) {
            final Look look = Look.of(activitySurveyCreate.this);
            final View tile = LayoutInflater.from(activitySurveyCreate.this).inflate(R.layout.item_survey_type_tile,
                    types, false);
            final ImageView image = tile.findViewById(R.id.survey_type_icon);
            image.setImageResource(icon);
            image.setImageTintList(ColorStateList.valueOf(look.color(R.color.v2_text)));
            final TextView name = tile.findViewById(R.id.survey_type_name);
            name.setText(SurveyTexts.typeName(kind));
            tile.setTag(kind);
            tile.setOnClickListener(v -> setType(kind));
            ViewCompat.setAccessibilityDelegate(tile, new AccessibilityDelegateCompat() {
                @Override
                public void onInitializeAccessibilityNodeInfo(@NonNull View host,
                                                              @NonNull AccessibilityNodeInfoCompat info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.setClassName(RadioButton.class.getName());
                    info.setCheckable(true);
                    info.setChecked(host.isSelected());
                }
            });
            final LinearLayout.LayoutParams apart = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            apart.setMarginEnd(getResources().getDimensionPixelSize(R.dimen.v2_space_xs));
            tile.setLayoutParams(apart);
            return tile;
        }

        /** Chooses the kind: its tile bordered by the ambiance, the marks of the options follow, the right fields. */
        private void setType(@NonNull enumSurveyQuestionType kind) {
            type = kind;
            final Look look = Look.of(activitySurveyCreate.this);
            for (int t = 0; t < types.getChildCount(); t++) {
                final View tile = types.getChildAt(t);
                final boolean chosen = tile.getTag() == kind;
                tile.setSelected(chosen);
                tile.setBackground(look.pressable(chosen ? look.action(WaveWindow.Kind.MAIN) : look.micro(false)));
            }
            final boolean withOptions = kind.hasOptions();
            options.setVisibility(withOptions ? View.VISIBLE : View.GONE);
            addOption.setVisibility(withOptions ? View.VISIBLE : View.GONE);
            scale.setVisibility(kind == enumSurveyQuestionType.scale ? View.VISIBLE : View.GONE);
            refreshOptions();
        }

        /** One more option: a row with the include of the kind, a T9 field and ✕; {@code null} at ten. */
        @Nullable
        private EditText addOptionRow() {
            if (!SurveyRules.canAddOption(optionRows.size())) return null;
            final View row = OptionRow.inflate(options, R.layout.item_survey_option_edit);
            final EditText field = row.findViewById(R.id.survey_option_field);
            EdgeField.dress(field);
            field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(SurveyRules.maxOption())});
            final ImageButton removeOption = row.findViewById(R.id.survey_option_remove);
            removeOption.setImageTintList(ColorStateList.valueOf(Look.of(activitySurveyCreate.this)
                    .color(R.color.v2_text)));
            removeOption.setOnClickListener(v -> {
                if (!SurveyRules.canRemoveOption(optionRows.size())) return;
                optionRows.remove(row);
                options.removeView(row);
                refreshOptions();
            });
            optionRows.add(row);
            options.addView(row, com.project_t48.t8.design.GlassViews.wide(activitySurveyCreate.this,
                    R.dimen.v2_space_xs));
            refreshOptions();
            return field;
        }

        /** The marks of the kind on every option, their numbers, ✕ and « Ajouter une option » within the bounds. */
        private void refreshOptions() {
            final boolean removable = SurveyRules.canRemoveOption(optionRows.size());
            for (int o = 0; o < optionRows.size(); o++) {
                final View row = optionRows.get(o);
                OptionRow.mark(row, type, o + 1);
                ((EditText) row.findViewById(R.id.survey_option_field))
                        .setHint(getString(R.string.survey_create_option_hint, o + 1));
                final View removeOption = row.findViewById(R.id.survey_option_remove);
                removeOption.setEnabled(removable);
                removeOption.setAlpha(removable ? 1f : 0.3f);
            }
            addOption.setEnabled(SurveyRules.canAddOption(optionRows.size()));
        }

        @NonNull
        modelSurveyQuestion build() {
            final modelSurveyQuestion question = new modelSurveyQuestion();
            question.setType(type);
            question.setLabel(label.getText().toString().strip());
            if (type.hasOptions()) {
                final List<CharSequence> typed = new ArrayList<>();
                for (View row : optionRows) typed.add(((EditText) row.findViewById(R.id.survey_option_field)).getText());
                question.setOptions(SurveyRules.optionsFrom(typed));
            }
            if (type == enumSurveyQuestionType.scale) {
                question.setScaleMin(scaleMin.value());
                question.setScaleMax(scaleMax.value());
            }
            return question;
        }
    }
}
