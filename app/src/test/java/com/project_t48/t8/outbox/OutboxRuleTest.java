package com.project_t48.t8.outbox;

import org.junit.Test;

import static com.project_t48.t8.outbox.OutboxRule.Outcome.REFUSED;
import static com.project_t48.t8.outbox.OutboxRule.Outcome.SENT;
import static com.project_t48.t8.outbox.OutboxRule.Outcome.WAIT;
import static org.junit.Assert.assertEquals;

public class OutboxRuleTest {

    @Test
    public void aRecordedTextIsSent() {
        assertEquals(SENT, OutboxRule.of(true, null));
        assertEquals(SENT, OutboxRule.of(true, "network"));
    }

    @Test
    public void aFailureThatCanPassWaits() {
        for (String reason : new String[]{null, "network", "session", "renewalRefused", "maintenance", "obsolete",
                "connexion", "sql", "unreadable", "undecryptable", "malformed", "exception",
                "http-500", "http-502", "http-503", "http-408", "http-429"}) {
            assertEquals(String.valueOf(reason), WAIT, OutboxRule.of(false, reason));
        }
    }

    @Test
    public void aRefusalOfTheMessageIsFinal() {
        for (String reason : new String[]{"access", "var", "forbidden_text", "forbidden_link", "circle13",
                "http-403", "http-404", "http-400", "something-new"}) {
            assertEquals(reason, REFUSED, OutboxRule.of(false, reason));
        }
    }
}
