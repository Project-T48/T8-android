package com.project_t48.t8.survey;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumSurveyQuestionType;
import com.projectt48.T6.enums.enumSurveyResults;

import java.util.Locale;

/** The words of the survey screens that depend on a value. Pure: tested alone. */
public final class SurveyTexts {

    private SurveyTexts() {
    }

    @StringRes
    public static int typeName(@NonNull enumSurveyQuestionType type) {
        return switch (type) {
            case single -> R.string.survey_type_single;
            case multiple -> R.string.survey_type_multiple;
            case scale -> R.string.survey_type_scale;
            case text -> R.string.survey_type_text;
            case ranking -> R.string.survey_type_ranking;
        };
    }

    /** Why the results are not shown to this account. */
    @StringRes
    public static int hiddenBecause(@NonNull enumSurveyResults results) {
        return switch (results) {
            case afterAnswer -> R.string.survey_results_after_answering;
            case atClose -> R.string.survey_results_at_closing;
            case authorOnly -> R.string.survey_results_author_alone;
        };
    }

    /** A share of the answers, as a whole percentage: « 2 (67 %) ». */
    @NonNull
    public static String share(int count, int total) {
        final int percent = total <= 0 ? 0 : Math.round(count * 100f / total);
        return String.format(Locale.ROOT, "%d (%d %%)", count, percent);
    }
}
