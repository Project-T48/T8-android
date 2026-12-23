package com.project_t48.t8.survey;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumSurveyQuestionType;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelSurveyAnswer;
import com.projectt48.T6.model.modelSurveyQuestion;
import com.projectt48.T7.api.surveys;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * What T8 checks of a survey before sending it, and of an answer before sending it (HiF APRES-TESTS.md §2). HiF checks
 * the same things and decides; checking here first says what is missing without a round trip. The limits are those of
 * HiF {@code SurveyRules}.
 *
 * <p>Pure: tested alone.
 */
public final class SurveyRules {

    public static final int MAX_TITLE = 200;
    public static final int MAX_QUESTIONS = 20;
    public static final int MAX_LABEL = 500;
    public static final int MIN_OPTIONS = 2;
    public static final int MAX_OPTIONS = 10;
    public static final int MAX_OPTION = 200;
    public static final int MAX_SCALE_STEPS = 11;
    public static final int MAX_TEXT_ANSWER = 2000;

    private SurveyRules() {
    }

    // ------------------------------------------------------------------ who, how long

    /**
     * May this account create a survey in this group? Only with the right to create complex contents, bought once in the
     * purchases tab, the group's creator included (HiF APRES-TESTS.md §1, owner's answers of 2026-11-14). Never where
     * the group forbids surveys.
     */
    public static boolean canCreate(@Nullable modelCircleRights rights, boolean groupAllowsSurveys) {
        return groupAllowsSurveys && rights != null && rights.complexContent();
    }

    /** The longest a survey may stay open, in days: the display hours of the circle, read as days. */
    public static int maxDays(@Nullable modelCircleRights rights) {
        if (rights == null) return 0;
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0, rights.timeDisplay() / 3_600_000L));
    }

    // ------------------------------------------------------------------ the survey

    /**
     * The options typed one per field (part 8, the includes of the creation; they were typed one per line): blank ones
     * dropped, each trimmed, repeats kept (to be refused).
     */
    @NonNull
    public static List<String> optionsFrom(@NonNull List<? extends CharSequence> fields) {
        final List<String> options = new ArrayList<>();
        for (CharSequence field : fields) {
            final String option = field == null ? "" : field.toString().strip();
            if (!option.isEmpty()) options.add(option);
        }
        return options;
    }

    /** May one more option be added to a question that has {@code count}? */
    public static boolean canAddOption(int count) {
        return count < maxOptions();
    }

    /** May an option be taken from a question that has {@code count}? Never below the two a question needs. */
    public static boolean canRemoveOption(int count) {
        return count > MIN_OPTIONS;
    }

    /** The usual durations offered in chips, in days (part 8, « Comme les événements »), that the circle allows. */
    @NonNull
    public static List<Integer> dayChips(int maxDays) {
        final List<Integer> chips = new ArrayList<>();
        for (int days : new int[]{1, 3, 7, 14, 30}) if (days <= maxDays) chips.add(days);
        return chips;
    }

    /** The bounds of the scale's upper value once its lower one is {@code min}: two values at least, eleven at most. */
    @NonNull
    public static int[] scaleMaxBounds(int min) {
        return new int[]{min + 1, min + maxScaleSteps() - 1};
    }

    /**
     * The places after a touch on « − » or « + »: one by one under 10, then by 5 up to 50, by 10 up to 200, by 50 up to
     * 1 000, by 100 beyond, landing on round numbers; within 1 and {@link #MAX_PLACES}.
     */
    public static int nextPlaces(int value, boolean up) {
        final int from = up ? value : value - 1;
        final int step = from < 10 ? 1 : from < 50 ? 5 : from < 200 ? 10 : from < 1000 ? 50 : 100;
        final int next = up ? (Math.floorDiv(value, step) + 1) * step : Math.floorDiv(value - 1, step) * step;
        return Math.max(1, Math.min(maxPlaces(), next));
    }

    /** What is wrong with a question, as a sentence; 0 when it is complete. */
    @StringRes
    public static int problemOf(@NonNull modelSurveyQuestion question) {
        final String label = question.getLabel() == null ? "" : question.getLabel().strip();
        if (label.isEmpty() || label.length() > maxLabel()) return R.string.survey_problem_label;
        if (question.getType().hasOptions()) {
            final List<String> options = question.getOptions();
            if (options.size() < MIN_OPTIONS || options.size() > maxOptions()) return R.string.survey_problem_options;
            final Set<String> distinct = new LinkedHashSet<>();
            for (String option : options) {
                if (option.isEmpty() || option.length() > maxOption() || !distinct.add(option)) {
                    return R.string.survey_problem_options;
                }
            }
        }
        if (question.getType() == enumSurveyQuestionType.scale) {
            final int steps = question.getScaleMax() - question.getScaleMin() + 1;
            if (steps < 2 || steps > maxScaleSteps()) return R.string.survey_problem_scale;
        }
        return 0;
    }

    /** What is wrong with a whole survey, as a sentence; 0 when it may be sent. */
    @StringRes
    public static int problemOf(@Nullable String title, @NonNull List<modelSurveyQuestion> questions, int days, int maxDays) {
        final String trimmed = title == null ? "" : title.strip();
        if (trimmed.isEmpty() || trimmed.length() > maxTitle()) return R.string.survey_problem_title;
        if (questions.isEmpty() || questions.size() > maxQuestions()) return R.string.survey_problem_questions;
        for (modelSurveyQuestion question : questions) {
            final int problem = problemOf(question);
            if (problem != 0) return problem;
        }
        if (days < 1 || days > maxDays) return R.string.survey_problem_closing;
        return 0;
    }

    /** As HiF: the places a survey may buy, at most (the spendable points are the real limit). */
    public static final int MAX_PLACES = 10_000;

    /** What is wrong with the places asked for, or 0. */
    @StringRes
    public static int placesProblem(int places) {
        return places < 1 || places > maxPlaces() ? R.string.survey_problem_places : 0;
    }

    /** The places typed, or 0 when it is not a number. */
    public static int placesOf(@Nullable CharSequence typed) {
        try {
            return typed == null ? 0 : Integer.parseInt(typed.toString().strip());
        } catch (NumberFormatException notANumber) {
            return 0;
        }
    }

    /**
     * How full the places of a survey are, from 0 to 100, for the bar of its card (part 8, « Cartes + barre des
     * places »); 0 when it has no places.
     */
    public static int placesProgress(int answers, int places) {
        if (places <= 0) return 0;
        return (int) Math.max(0, Math.min(100, Math.round(answers * 100.0 / places)));
    }

    // ------------------------------------------------------------------ answers

    /** Does this answer answer its question, as its kind wants? */
    public static boolean complete(@NonNull modelSurveyQuestion question, @Nullable modelSurveyAnswer answer) {
        if (answer == null) return false;
        final int options = question.getOptions().size();
        final List<Integer> choices = answer.getChoices();
        return switch (question.getType()) {
            case single -> choices.size() == 1 && inRange(choices.get(0), options);
            case multiple -> !choices.isEmpty() && distinctInRange(choices, options);
            case ranking -> choices.size() == options && distinctInRange(choices, options);
            case scale -> answer.getValue() >= question.getScaleMin() && answer.getValue() <= question.getScaleMax();
            case text -> !answer.getText().isBlank() && answer.getText().length() <= maxTextAnswer();
        };
    }

    /** The first question left unanswered (0-based), or -1 when every one is answered. */
    public static int firstIncomplete(@NonNull List<modelSurveyQuestion> questions, @NonNull List<modelSurveyAnswer> answers) {
        for (int i = 0; i < questions.size(); i++) {
            if (i >= answers.size() || !complete(questions.get(i), answers.get(i))) return i;
        }
        return -1;
    }

    // ------------------------------------------------------------------ pages

    /**
     * Gives each question its page (HiF 2.0.0-beta-18): the first on page 1, and a new page wherever the author asked
     * for one.
     *
     * @param newPage for each question, whether a new page starts with it (ignored for the first)
     */
    public static void paginate(@NonNull List<modelSurveyQuestion> questions, @NonNull List<Boolean> newPage) {
        int page = 1;
        for (int i = 0; i < questions.size(); i++) {
            if (i > 0 && i < newPage.size() && Boolean.TRUE.equals(newPage.get(i))) page++;
            questions.get(i).setPage(page);
        }
    }

    /**
     * The page of each question, from 0, as the screen shows them: a new page wherever the page number changes (a
     * survey from an older HiF has one page).
     */
    @NonNull
    public static int[] pageIndexes(@NonNull List<modelSurveyQuestion> questions) {
        final int[] indexes = new int[questions.size()];
        int current = 0;
        for (int i = 1; i < questions.size(); i++) {
            if (questions.get(i).getPage() != questions.get(i - 1).getPage()) current++;
            indexes[i] = current;
        }
        return indexes;
    }

    /** The first question of this page (0-based) left unanswered, or -1. */
    public static int firstIncompleteOn(@NonNull List<modelSurveyQuestion> questions,
                                        @NonNull List<modelSurveyAnswer> answers, int page) {
        final int[] pages = pageIndexes(questions);
        for (int i = 0; i < questions.size(); i++) {
            if (pages[i] == page && (i >= answers.size() || !complete(questions.get(i), answers.get(i)))) return i;
        }
        return -1;
    }

    /** The order of a ranking with one option moved one place up ({@code delta} -1) or down (+1). */
    @NonNull
    public static List<Integer> moved(@NonNull List<Integer> order, int position, int delta) {
        final List<Integer> moved = new ArrayList<>(order);
        final int target = position + delta;
        if (position < 0 || position >= moved.size() || target < 0 || target >= moved.size()) return moved;
        final Integer item = moved.remove(position);
        moved.add(target, item);
        return moved;
    }

    /** The first order of a ranking: the options as the author listed them. */
    @NonNull
    public static List<Integer> initialOrder(int options) {
        final List<Integer> order = new ArrayList<>();
        for (int i = 0; i < options; i++) order.add(i);
        return order;
    }

    private static boolean inRange(Integer choice, int options) {
        return choice != null && choice >= 0 && choice < options;
    }

    private static boolean distinctInRange(List<Integer> choices, int options) {
        final Set<Integer> seen = new LinkedHashSet<>();
        for (Integer choice : choices) {
            if (!inRange(choice, options) || !seen.add(choice)) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ HiF's refusals

    /** The sentence for a refusal of HiF; 0 for a reason that is not a survey's (the caller shows its own). */
    @StringRes
    public static int refusalOf(@Nullable String reason) {
        if (reason == null) return 0;
        return switch (reason) {
            case surveys.REASON_FORBIDDEN -> R.string.survey_refused_forbidden;
            case surveys.REASON_CIRCLE -> R.string.survey_refused_circle;
            case surveys.REASON_COMPLEX -> R.string.survey_refused_complex;
            case surveys.REASON_RIGHTS -> R.string.survey_refused_rights;
            case surveys.REASON_TOO_MANY -> R.string.survey_refused_too_many;
            case surveys.REASON_TITLE -> R.string.survey_problem_title;
            case surveys.REASON_QUESTIONS -> R.string.survey_problem_questions;
            case surveys.REASON_QUESTION -> R.string.survey_problem_options;
            case surveys.REASON_CLOSING -> R.string.survey_problem_closing;
            case surveys.REASON_CLOSED -> R.string.survey_refused_closed;
            case surveys.REASON_ANSWERED -> R.string.survey_refused_answered;
            case surveys.REASON_HIDDEN -> R.string.survey_results_hidden;
            case surveys.REASON_REFUSED -> R.string.survey_refused_close;
            case surveys.REASON_POINTS -> R.string.survey_refused_points;
            case surveys.REASON_PLACES -> R.string.survey_problem_places;
            case surveys.REASON_FULL -> R.string.survey_refused_full;
            case surveys.REASON_CIRCLE13 -> R.string.circle13_refused;
            case surveys.REASON_GROUP_FROZEN -> R.string.group_frozen_refused;
            case surveys.REASON_CONVERSATION_LOCKED -> R.string.conversation_locked_refused;
            default -> 0;
        };
    }

    // ---- the limits the main server applies (HiF beta-136); the constants above are their former values
    public static int maxTitle() {
        return com.project_t48.t8.fonction.ServerLimits.current().surveyTitle();
    }
    public static int maxQuestions() {
        return com.project_t48.t8.fonction.ServerLimits.current().surveyQuestions();
    }
    public static int maxLabel() {
        return com.project_t48.t8.fonction.ServerLimits.current().surveyLabel();
    }
    public static int maxOptions() {
        return com.project_t48.t8.fonction.ServerLimits.current().surveyOptions();
    }
    public static int maxOption() {
        return com.project_t48.t8.fonction.ServerLimits.current().surveyOption();
    }
    public static int maxScaleSteps() {
        return com.project_t48.t8.fonction.ServerLimits.current().surveyScale();
    }
    public static int maxTextAnswer() {
        return com.project_t48.t8.fonction.ServerLimits.current().surveyTextAnswer();
    }
    public static int maxPlaces() {
        return com.project_t48.t8.fonction.ServerLimits.current().surveyPlaces();
    }

}
