package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.project_t48.t8.R;

import org.junit.Test;

/** Chaque motif de T7 a sa phrase ; le détail du dernier incident ne sert qu'au même motif. */
public class CallFailureTextTest {

    @Test
    public void eachKnownReasonHasItsSentence() {
        assertEquals(R.string.call_failure_undecryptable, CallFailureText.sentenceId("undecryptable"));
        assertEquals(R.string.call_failure_malformed, CallFailureText.sentenceId("malformed"));
        assertEquals(R.string.call_failure_unreadable, CallFailureText.sentenceId("unreadable"));
        assertEquals(R.string.call_failure_network, CallFailureText.sentenceId("network"));
        assertEquals("an HTTP code is read apart, with its number", 0, CallFailureText.sentenceId("http-502"));
        assertEquals(R.string.call_failure_sql, CallFailureText.sentenceId("sql"));
        assertEquals("another server answers at this address (HiF OriginFilter)",
                R.string.call_failure_wrong_server, CallFailureText.sentenceId("wrongServer"));
        assertEquals("an unknown reason is shown as it is", 0, CallFailureText.sentenceId("owned"));
        assertEquals(0, CallFailureText.sentenceId(null));
    }

    @Test
    public void theLastDetailOnlyGoesWithItsOwnReason() {
        CallFailureText.record("selectVersion", "undecryptable", "fileFormatException: Paramètres de chiffrement absents.");
        assertEquals("fileFormatException: Paramètres de chiffrement absents.", CallFailureText.lastDetail("undecryptable"));
        assertEquals("fileFormatException: Paramètres de chiffrement absents.", CallFailureText.detail("selectVersion"));
        assertNull("another reason does not borrow this detail", CallFailureText.lastDetail("network"));
    }
}
