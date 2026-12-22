package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.project_t48.t8.R;

import org.junit.Test;

/** Each T7 reason has its sentence; the detail of the last incident only serves the same reason. */
public class CallFailureTextTest {

    @Test
    public void eachKnownReasonHasItsSentence() {
        assertEquals(R.string.call_failure_undecryptable, CallFailureText.sentenceId("undecryptable"));
        assertEquals(R.string.call_failure_malformed, CallFailureText.sentenceId("malformed"));
        assertEquals(R.string.call_failure_unreadable, CallFailureText.sentenceId("unreadable"));
        assertEquals(R.string.call_failure_network, CallFailureText.sentenceId("network"));
        assertEquals(R.string.call_failure_busy, CallFailureText.sentenceId("busy"));
        assertEquals("an HTTP code is read apart, with its number", 0, CallFailureText.sentenceId("http-502"));
        assertEquals(R.string.call_failure_sql, CallFailureText.sentenceId("sql"));
        assertEquals("another server answers at this address (HiF OriginFilter)",
                R.string.call_failure_wrong_server, CallFailureText.sentenceId("wrongServer"));
        assertEquals("an unknown reason is shown as it is", 0, CallFailureText.sentenceId("owned"));
        assertEquals(0, CallFailureText.sentenceId(null));
    }

    /** Defect D6 (2026-11-24): a detail that only repeats the sentence is not shown twice. */
    @Test
    public void aDetailThatRepeatsTheSentenceIsDropped() {
        final String sentence = "Serveur injoignable : vérifiez la connexion internet.";
        assertEquals(sentence, CallFailureText.join(sentence, "serveur injoignable"));
        assertEquals(sentence, CallFailureText.join(sentence, "  Serveur  injoignable !"));
        assertEquals(sentence, CallFailureText.join(sentence, null));
        assertEquals(sentence, CallFailureText.join(sentence, " "));
        assertEquals(sentence, CallFailureText.join(sentence, "…"));
        assertEquals("whole words only", sentence + "\nnet", CallFailureText.join(sentence, "net"));
        assertEquals(sentence + "\nfileFormatException: Paramètres absents.",
                CallFailureText.join(sentence, "fileFormatException: Paramètres absents."));
    }

    @Test
    public void theLastDetailOnlyGoesWithItsOwnReason() {
        CallFailureText.record("selectVersion", "undecryptable", "fileFormatException: Paramètres de chiffrement absents.");
        assertEquals("fileFormatException: Paramètres de chiffrement absents.", CallFailureText.lastDetail("undecryptable"));
        assertEquals("fileFormatException: Paramètres de chiffrement absents.", CallFailureText.detail("selectVersion"));
        assertNull("another reason does not borrow this detail", CallFailureText.lastDetail("network"));
    }
}
