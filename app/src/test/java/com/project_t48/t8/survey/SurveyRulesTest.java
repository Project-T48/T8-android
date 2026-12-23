package com.project_t48.t8.survey;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumSurveyQuestionType;
import com.projectt48.T6.enums.enumSurveyResults;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelSurveyAnswer;
import com.projectt48.T6.model.modelSurveyQuestion;

import org.junit.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.RecordComponent;
import java.util.List;

/** What T8 checks of a survey and of an answer before sending them (HiF APRES-TESTS.md §2). */
public class SurveyRulesTest {

    /** A rights record with these rewards and this display time, whatever the other components are. */
    private static modelCircleRights rights(long timeDisplay, String... rewards) throws Exception {
        return rights(timeDisplay, false, rewards);
    }

    /** The same, with or without the right to create complex contents (HiF beta-24). */
    private static modelCircleRights rights(long timeDisplay, boolean complexContent, String... rewards) throws Exception {
        final RecordComponent[] components = modelCircleRights.class.getRecordComponents();
        final Class<?>[] types = new Class<?>[components.length];
        final Object[] values = new Object[components.length];
        for (int i = 0; i < components.length; i++) {
            types[i] = components[i].getType();
            final String name = components[i].getName();
            if (name.equals("timeDisplay")) values[i] = timeDisplay;
            else if (name.equals("complexContent")) values[i] = complexContent;
            else if (name.equals("rewards")) values[i] = List.of(rewards);
            else if (types[i] == int.class) values[i] = 0;
            else if (types[i] == long.class) values[i] = 0L;
            else if (types[i] == double.class) values[i] = 0.0;
            else if (types[i] == boolean.class) values[i] = false;
            else if (types[i] == String.class) values[i] = "";
            else if (types[i] == List.class) values[i] = List.of();
            else values[i] = null;
        }
        final Constructor<modelCircleRights> constructor = modelCircleRights.class.getDeclaredConstructor(types);
        return constructor.newInstance(values);
    }

    private static modelSurveyQuestion question(enumSurveyQuestionType type, String label, String... options) {
        final modelSurveyQuestion question = new modelSurveyQuestion();
        question.setType(type);
        question.setLabel(label);
        question.setOptions(List.of(options));
        return question;
    }

    private static modelSurveyAnswer choices(Integer... chosen) {
        final modelSurveyAnswer answer = new modelSurveyAnswer();
        answer.setChoices(List.of(chosen));
        return answer;
    }

    @Test
    public void onlyTheComplexContentPurchaseCreatesNeverWhereTheGroupForbids() throws Exception {
        // the old reward gives nothing any more, the group's creator buys too (HiF APRES-TESTS.md §1)
        final modelCircleRights without = rights(7_200_000L, "imageMedia", "createSurvey");
        final modelCircleRights with = rights(7_200_000L, true);
        assertFalse(SurveyRules.canCreate(without, true));
        assertTrue(SurveyRules.canCreate(with, true));
        assertFalse(SurveyRules.canCreate(with, false));
        assertFalse(SurveyRules.canCreate(null, true));
        assertEquals(R.string.survey_refused_complex, SurveyRules.refusalOf("complex"));
    }

    @Test
    public void displayHoursGiveTheDays() throws Exception {
        assertEquals(2, SurveyRules.maxDays(rights(7_200_000L)));
        assertEquals(48, SurveyRules.maxDays(rights(172_800_000L)));
        assertEquals(0, SurveyRules.maxDays(null));
    }

    @Test
    public void optionsAreTypedOnePerField() {
        assertEquals(List.of("Pizza", "Sushi"), SurveyRules.optionsFrom(List.of(" Pizza ", "", " Sushi")));
        assertTrue(SurveyRules.optionsFrom(List.of()).isEmpty());
        assertEquals("les doublons restent, pour être refusés", List.of("A", "A"),
                SurveyRules.optionsFrom(List.of("A", " A ")));
    }

    /** The options of the creation: from two to ten fields (part 8, the includes). */
    @Test
    public void lesOptionsVontDeDeuxADix() {
        assertTrue(SurveyRules.canAddOption(2));
        assertTrue(SurveyRules.canAddOption(9));
        assertFalse(SurveyRules.canAddOption(10));
        assertFalse(SurveyRules.canRemoveOption(2));
        assertTrue(SurveyRules.canRemoveOption(3));
    }

    /** The days in chips and the bounds of a scale (part 8, « Comme les événements »). */
    @Test
    public void lesJoursEnPucesEtLesBornesDeLEchelle() {
        assertEquals(List.of(), SurveyRules.dayChips(0));
        assertEquals(List.of(1, 3), SurveyRules.dayChips(5));
        assertEquals(List.of(1, 3, 7, 14, 30), SurveyRules.dayChips(48));
        assertEquals(List.of(2, 11), List.of(SurveyRules.scaleMaxBounds(1)[0], SurveyRules.scaleMaxBounds(1)[1]));
        assertEquals(List.of(1, 10), List.of(SurveyRules.scaleMaxBounds(0)[0], SurveyRules.scaleMaxBounds(0)[1]));
    }

    /** « − 10 + »: one by one, then by 5, 10, 50 and 100, on round numbers (part 8). */
    @Test
    public void lesPlacesAvancentParPasRonds() {
        assertEquals(10, SurveyRules.nextPlaces(9, true));
        assertEquals(15, SurveyRules.nextPlaces(10, true));
        assertEquals(15, SurveyRules.nextPlaces(12, true));
        assertEquals(9, SurveyRules.nextPlaces(10, false));
        assertEquals(10, SurveyRules.nextPlaces(12, false));
        assertEquals(45, SurveyRules.nextPlaces(50, false));
        assertEquals(60, SurveyRules.nextPlaces(50, true));
        assertEquals(1000, SurveyRules.nextPlaces(950, true));
        assertEquals(1100, SurveyRules.nextPlaces(1000, true));
        assertEquals(950, SurveyRules.nextPlaces(1000, false));
        assertEquals("jamais sous une place", 1, SurveyRules.nextPlaces(1, false));
        assertEquals("jamais plus que permis", SurveyRules.MAX_PLACES, SurveyRules.nextPlaces(SurveyRules.MAX_PLACES, true));
    }

    @Test
    public void incompleteSurveysAreCaughtBeforeSending() {
        final modelSurveyQuestion good = question(enumSurveyQuestionType.single, "Where?", "A", "B");
        assertEquals(0, SurveyRules.problemOf("Lunch", List.of(good), 2, 2));
        assertEquals(R.string.survey_problem_title, SurveyRules.problemOf(" ", List.of(good), 2, 2));
        assertEquals(R.string.survey_problem_questions, SurveyRules.problemOf("Lunch", List.of(), 2, 2));
        assertEquals(R.string.survey_problem_closing, SurveyRules.problemOf("Lunch", List.of(good), 3, 2));
        assertEquals(R.string.survey_problem_options,
                SurveyRules.problemOf("Lunch", List.of(question(enumSurveyQuestionType.ranking, "?", "A", "A")), 1, 2));
        final modelSurveyQuestion scale = question(enumSurveyQuestionType.scale, "How much?");
        scale.setScaleMin(5);
        scale.setScaleMax(5);
        assertEquals(R.string.survey_problem_scale, SurveyRules.problemOf("Lunch", List.of(scale), 1, 2));
        assertEquals(R.string.survey_problem_label,
                SurveyRules.problemOf("Lunch", List.of(question(enumSurveyQuestionType.text, "")), 1, 2));
    }

    @Test
    public void eachKindOfAnswerIsCompleteItsOwnWay() {
        final modelSurveyQuestion single = question(enumSurveyQuestionType.single, "?", "A", "B");
        final modelSurveyQuestion multiple = question(enumSurveyQuestionType.multiple, "?", "A", "B", "C");
        final modelSurveyQuestion ranking = question(enumSurveyQuestionType.ranking, "?", "A", "B", "C");
        final modelSurveyQuestion text = question(enumSurveyQuestionType.text, "?");
        final modelSurveyQuestion scale = question(enumSurveyQuestionType.scale, "?");

        assertTrue(SurveyRules.complete(single, choices(1)));
        assertFalse(SurveyRules.complete(single, choices()));
        assertTrue(SurveyRules.complete(multiple, choices(0, 2)));
        assertFalse(SurveyRules.complete(multiple, choices(0, 0)));
        assertTrue(SurveyRules.complete(ranking, choices(2, 0, 1)));
        assertFalse(SurveyRules.complete(ranking, choices(2, 0)));
        final modelSurveyAnswer written = new modelSurveyAnswer();
        written.setText("  ");
        assertFalse(SurveyRules.complete(text, written));
        final modelSurveyAnswer none = new modelSurveyAnswer();
        none.setValue(Integer.MIN_VALUE);
        assertFalse(SurveyRules.complete(scale, none));
        none.setValue(3);
        assertTrue(SurveyRules.complete(scale, none));

        assertEquals(1, SurveyRules.firstIncomplete(List.of(single, multiple), List.of(choices(0), choices())));
        assertEquals(-1, SurveyRules.firstIncomplete(List.of(single), List.of(choices(0))));
    }

    @Test
    public void aRankingMovesOnePlaceAtATime() {
        assertEquals(List.of(0, 1, 2), SurveyRules.initialOrder(3));
        assertEquals(List.of(1, 0, 2), SurveyRules.moved(List.of(0, 1, 2), 1, -1));
        assertEquals(List.of(0, 2, 1), SurveyRules.moved(List.of(0, 1, 2), 1, 1));
        assertEquals(List.of(0, 1, 2), SurveyRules.moved(List.of(0, 1, 2), 0, -1));
    }

    @Test
    public void hifRefusalsAndHiddenResultsHaveTheirSentence() {
        assertEquals(R.string.survey_refused_answered, SurveyRules.refusalOf("exist"));
        assertEquals(R.string.survey_refused_forbidden, SurveyRules.refusalOf("forbidden_survey"));
        assertEquals(0, SurveyRules.refusalOf("network"));
        assertEquals(R.string.survey_results_at_closing, SurveyTexts.hiddenBecause(enumSurveyResults.atClose));
    }

    private static modelSurveyQuestion text(String label) {
        final modelSurveyQuestion question = new modelSurveyQuestion();
        question.setType(enumSurveyQuestionType.text);
        question.setLabel(label);
        return question;
    }

    @Test
    public void pagesStartWhereTheAuthorAsked() {
        final List<modelSurveyQuestion> questions = List.of(text("a"), text("b"), text("c"), text("d"));
        // a new page asked on the first question is ignored: it always opens page 1
        SurveyRules.paginate(questions, List.of(true, false, true, true));
        assertEquals(List.of(1, 1, 2, 3), questions.stream().map(modelSurveyQuestion::getPage).toList());
        assertEquals("[0, 0, 1, 2]", java.util.Arrays.toString(SurveyRules.pageIndexes(questions)));
    }

    @Test
    public void aPageIsCheckedBeforeTheNextOne() {
        final List<modelSurveyQuestion> questions = List.of(text("a"), text("b"), text("c"));
        SurveyRules.paginate(questions, List.of(false, false, true));
        final modelSurveyAnswer done = new modelSurveyAnswer();
        done.setText("yes");
        final modelSurveyAnswer empty = new modelSurveyAnswer();
        assertEquals(1, SurveyRules.firstIncompleteOn(questions, List.of(done, empty, empty), 0));
        assertEquals(-1, SurveyRules.firstIncompleteOn(questions, List.of(done, done, empty), 0));
        assertEquals(2, SurveyRules.firstIncompleteOn(questions, List.of(done, done, empty), 1));
        // a survey of an older HiF: one page
        assertEquals("[0, 0]", java.util.Arrays.toString(SurveyRules.pageIndexes(List.of(text("x"), text("y")))));
    }

    @Test
    public void placesAreANumberFromOneToTenThousand() {
        assertEquals(12, SurveyRules.placesOf(" 12 "));
        assertEquals(0, SurveyRules.placesOf("douze"));
        assertEquals(R.string.survey_problem_places, SurveyRules.placesProblem(0));
        assertEquals(R.string.survey_problem_places, SurveyRules.placesProblem(10_001));
        assertEquals(0, SurveyRules.placesProblem(10));
        assertEquals(R.string.survey_refused_full, SurveyRules.refusalOf("full"));
        assertEquals(R.string.survey_refused_points, SurveyRules.refusalOf("points"));
    }

    /** The bar of the places of a survey's card (part 8, « Cartes + barre des places »). */
    @Test
    public void laBarreDesPlacesVaDeZeroACent() {
        assertEquals(0, SurveyRules.placesProgress(3, 0));
        assertEquals(0, SurveyRules.placesProgress(0, 10));
        assertEquals(60, SurveyRules.placesProgress(6, 10));
        assertEquals(33, SurveyRules.placesProgress(1, 3));
        assertEquals(100, SurveyRules.placesProgress(10, 10));
        assertEquals("jamais plus que pleine", 100, SurveyRules.placesProgress(12, 10));
        assertEquals(0, SurveyRules.placesProgress(-1, 10));
    }

    @org.junit.Test
    public void theLimitsComeFromTheMainServer() {
        try {
            com.project_t48.t8.fonction.ServerLimits.remember(new com.projectt48.T7.records.contentLimits(
                    0, 0, 0, 0, 0, 0, 3, 0, 0, 0, 0, 0, 100, 0));
            assertEquals(3, SurveyRules.maxQuestions());
            assertEquals("never more than the server allows", 100, SurveyRules.nextPlaces(100, true));
            assertEquals("the others keep their former value", SurveyRules.MAX_TITLE, SurveyRules.maxTitle());
        } finally {
            com.project_t48.t8.fonction.ServerLimits.remember(com.projectt48.T7.records.contentLimits.defaults());
        }
    }
}
