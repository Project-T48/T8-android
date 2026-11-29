package com.project_t48.t8.identity;

import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.res.TestStrings;
import com.projectt48.T7.records.identityEntry;

import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import com.projectt48.T7.identity.CrossingFlow;

/** The sentences of a visit to another server, read from {@code strings.xml}. */
public class EntryTextTest {

    private static StringSource texts;

    @BeforeClass
    public static void load() {
        texts = TestStrings.french();
    }

    @Test
    public void everyStepSaysWhatItDoes() {
        for (CrossingFlow.Step step : CrossingFlow.Step.values()) {
            assertTrue(step.name(), EntryText.step(texts, step).endsWith("…"));
        }
    }

    @Test
    public void anotherMajorVersionIsSaidInWordsOnBothServers() {
        final String text = EntryText.refusal(texts, CrossingFlow.Step.TICKET, "incompatible");
        assertTrue(text, text.contains("version majeure"));
        assertEquals(text, EntryText.refusal(texts, CrossingFlow.Step.ENTER, "entryRefused:INCOMPATIBLE"));
    }

    @Test
    public void theRefusalsOfTheEntryAreSaidInWords() {
        assertTrue(EntryText.refusal(texts, CrossingFlow.Step.ENTER, "entryRefused:EXPIRED").startsWith("Le ticket a expiré"));
        assertEquals("Ce ticket a déjà servi : recommencez.",
                EntryText.refusal(texts, CrossingFlow.Step.ENTER, "entryRefused:REPLAYED"));
        assertEquals("L’autre serveur a refusé un document de l’entrée (CHAIN).",
                EntryText.refusal(texts, CrossingFlow.Step.ENTER, "entryRefused:CHAIN"));
        assertTrue(EntryText.refusal(texts, CrossingFlow.Step.CHECK, "unknown").startsWith("Ce serveur n’est pas le serveur principal"));
        assertTrue(EntryText.refusal(texts, CrossingFlow.Step.ENTER, "selfMaster").startsWith("Cet autre serveur est votre serveur principal"));
        assertEquals("C’est le serveur sur lequel vous êtes déjà.", EntryText.refusal(texts, CrossingFlow.Step.CARD, "self"));
        assertTrue(EntryText.refusal(texts, CrossingFlow.Step.CARD, "noKey").startsWith("Cet autre serveur ne signe pas"));
        assertEquals("L’entrée a échoué (bizarre).",
                EntryText.refusal(texts, CrossingFlow.Step.TICKET, "bizarre"));
    }

    @Test
    public void aNetworkFailureNamesTheServerThatWasNotReached() {
        assertTrue(EntryText.refusal(texts, CrossingFlow.Step.CHECK, "network").startsWith("Ce serveur"));
        assertTrue(EntryText.refusal(texts, CrossingFlow.Step.CARD, "network").startsWith("L’autre serveur"));
    }

    @Test
    public void theVisitGivesWhatTheOtherServerHoldsAndThatNothingStaysOpen() {
        final String text = EntryText.visit(texts, new CrossingFlow.Visit("https://b.exemple.org", "ABCD EFGH",
                new identityEntry("g-1", 3, "c4", "https://a.exemple.org", true, false), 12.5));
        assertTrue(text, text.startsWith("Entré sur b.exemple.org."));
        assertTrue(text, text.contains("Clé du serveur : ABCD EFGH"));
        assertTrue(text, text.contains("Vos points là-bas : 12"));
        assertTrue(text, text.contains("Cercle reçu : c4"));
        assertTrue(text, text.contains("Serveur principal : a.exemple.org"));
        assertTrue(text, text.contains("Version de l’identité : 3"));
        assertFalse(text, text.contains("Non vérifié"));
        assertTrue(text, text.endsWith("aucune session ne reste ouverte là-bas."));

        final String unverified = EntryText.visit(texts, new CrossingFlow.Visit("https://b.exemple.org", "",
                new identityEntry("g-1", 4, "", "https://c.exemple.org", true, true), null));
        assertTrue(unverified, unverified.contains("illisibles pour l’instant"));
        assertTrue(unverified, unverified.contains("Non vérifié"));
        assertFalse(unverified, unverified.contains("Clé du serveur"));
    }
}
