package com.project_t48.t8.identity;

import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.res.TestStrings;

import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import com.projectt48.T7.identity.ExodusFlow;

/** The sentences of the change-of-server screen, read from {@code strings.xml} ({@link TestStrings}). */
public class MigrationTextTest {

    private static StringSource texts;

    @BeforeClass
    public static void load() {
        texts = TestStrings.french();
    }

    @Test
    public void aRefusedPasswordIsTheCurrentOneAtStepThreeAndTheNewOneAtStepFour() {
        assertEquals("Mot de passe incorrect pour ce serveur.",
                MigrationText.refusal(texts, ExodusFlow.Step.EXPORT, "password"));
        assertTrue(MigrationText.refusal(texts, ExodusFlow.Step.RECEIPT, "password").startsWith("Le nouveau serveur refuse"));
    }

    @Test
    public void anotherMajorVersionIsSaidInWordsOnBothServers() {
        final String text = MigrationText.refusal(texts, ExodusFlow.Step.EXPORT, "incompatible");
        assertTrue(text, text.contains("version majeure"));
        assertEquals(text, MigrationText.refusal(texts, ExodusFlow.Step.RECEIPT,
                com.projectt48.T7.api.identity.DOCUMENT_REFUSED + "INCOMPATIBLE"));
    }

    @Test
    public void anArrivalNoLongerAwaitedSaysTheChangeMayHaveSucceeded() {
        assertTrue(MigrationText.refusal(texts, ExodusFlow.Step.COMPLETE, "none").contains("déjà abouti"));
        assertTrue(MigrationText.refusal(texts, ExodusFlow.Step.MOVE, "none").contains("recommencez"));
    }

    @Test
    public void aRefusedDocumentGivesItsStableReasonAndAnUnknownReasonIsShown() {
        assertEquals("Un document du changement a été refusé (EXPIRED) : recommencez.",
                MigrationText.refusal(texts, ExodusFlow.Step.TOKEN, "documentRefused:EXPIRED"));
        assertEquals("Le changement de serveur a échoué (http-500).",
                MigrationText.refusal(texts, ExodusFlow.Step.TOKEN, "http-500"));
    }

    @Test
    public void aServerWithoutTheThirteenthCircleSaysItWouldExcludeTheAccount() {
        assertTrue(MigrationText.refusal(texts, ExodusFlow.Step.TOKEN, "excluded:1798761600000").contains("13ème cercle"));
        assertTrue(EmergencyText.emergency(texts, "excluded:1798761600000").contains("13ème cercle"));
    }

    @Test
    public void theStepsAreNumbered() {
        assertTrue(MigrationText.step(texts, ExodusFlow.Step.IDENTITY).startsWith("1/6"));
        assertTrue(MigrationText.step(texts, ExodusFlow.Step.COMPLETE).startsWith("6/6"));
    }

    @Test
    public void theServersRefusalsHaveTheirOwnSentences() {
        assertTrue(MigrationText.refusal(texts, ExodusFlow.Step.TOKEN, "server_full").contains("n’accepte plus de comptes"));
        assertTrue(MigrationText.refusal(texts, ExodusFlow.Step.RECEIPT, "emailTaken").contains("adresse e-mail"));
        assertTrue(MigrationText.refusal(texts, ExodusFlow.Step.TOKEN, "selfMaster").contains("déjà ce serveur"));
    }
}
