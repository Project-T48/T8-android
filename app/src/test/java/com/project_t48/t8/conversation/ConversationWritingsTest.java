package com.project_t48.t8.conversation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.enums.enumConversationState;
import com.projectt48.T6.model.modelConversationRequest;

import org.junit.Test;

import java.util.List;

/** The question about an account of the 13th circle: one per conversation and per stay (HiF UNDERGROUND.md §6.4). */
public class ConversationWritingsTest {

    private static modelConversationRequest asked(String idGroup, long stay, long answeredAt) {
        return new modelConversationRequest(idGroup, "eve", "bob", enumConversationState.writingAsked, stay, answeredAt, 0);
    }

    @Test
    public void theAlertAndTheListNameTheSameQuestion() {
        assertEquals(ConversationWritings.key(asked("cv-1", 5, 99)), ConversationWritings.key(asked("cv-1", 5, 0)));
        assertNotEquals("another stay asks again", ConversationWritings.key(asked("cv-1", 5, 0)), ConversationWritings.key(asked("cv-1", 6, 0)));
        assertNotEquals(ConversationWritings.key(asked("cv-1", 5, 0)), ConversationWritings.key(asked("cv-2", 5, 0)));
    }

    @Test
    public void aQuestionIsNotARequestToTalk() {
        final List<modelConversationRequest> read = List.of(asked("cv-1", 5, 0));
        assertTrue(ConversationLook.received(read, "bob").isEmpty());
        assertTrue(ConversationLook.sent(read, "bob").isEmpty());
    }
}
