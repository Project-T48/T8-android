package com.project_t48.t8.webSocket;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Defect D10 (tests of 2026-11-24): a registration of groups waits for HiF's answer without closing the stream. */
public class RegistrationWatchTest {

    @Test
    public void aRegistrationWaitsForAnAnswer() {
        final RegistrationWatch watch = new RegistrationWatch();
        final long first = watch.sent();
        assertTrue(watch.unanswered(first));

        watch.answered();
        assertFalse(watch.unanswered(first));
    }

    @Test
    public void anAnswerCoversTheRegistrationsSentBeforeItOnly() {
        final RegistrationWatch watch = new RegistrationWatch();
        final long first = watch.sent();
        final long second = watch.sent();
        watch.answered();
        assertFalse(watch.unanswered(first));
        assertFalse(watch.unanswered(second));

        final long third = watch.sent();
        assertTrue("a registration sent after the answer still waits", watch.unanswered(third));
    }
}
