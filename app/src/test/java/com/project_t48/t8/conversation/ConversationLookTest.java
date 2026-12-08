package com.project_t48.t8.conversation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.enums.enumConversationState;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelConversationRequest;
import com.projectt48.T6.model.modelGroup;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** How T8 shows a conversation between two accounts (HiF CONVERSATIONS.md, owner 2026-12-08). */
public class ConversationLookTest {

    private static final Map<String, String> NAMES = Map.of("ana", "Ana", "bob", "Bob");

    private static modelGroup group(String creator, String with) {
        final modelGroup group = new modelGroup();
        group.setIdGroup(with == null ? "g1" : "cv-1");
        group.setTypeGroup(enumTypeGroup.Private);
        group.setIdUser(creator);
        group.setName("Conversation");
        if (with != null) group.setConversation(creator, with);
        return group;
    }

    private static modelConversationRequest request(String from, String to, enumConversationState state) {
        return new modelConversationRequest("cv-1", from, to, state, 1L, 0L, 0L);
    }

    @Test
    public void eachSideSeesTheOtherPerson() {
        final modelGroup conversation = group("ana", "bob");
        assertTrue(ConversationLook.is(conversation));
        assertEquals("bob", ConversationLook.partner(conversation, "ana"));
        assertEquals("ana", ConversationLook.partner(conversation, "bob"));
        assertEquals("bob", ConversationLook.face(conversation, "ana"));
        assertEquals("Bob", ConversationLook.title(conversation, "ana", NAMES::get, "?"));
        assertEquals("Ana", ConversationLook.title(conversation, "bob", NAMES::get, "?"));
    }

    @Test
    public void anUnknownNameWaitsUnderTheGenericWords() {
        assertEquals("?", ConversationLook.title(group("ana", "eve"), "ana", NAMES::get, "?"));
    }

    @Test
    public void anOrdinaryGroupKeepsItsNameAndItsCreator() {
        final modelGroup ordinary = group("ana", null);
        assertFalse(ConversationLook.is(ordinary));
        assertNull(ConversationLook.partner(ordinary, "bob"));
        assertEquals("ana", ConversationLook.face(ordinary, "bob"));
        assertEquals("Conversation", ConversationLook.title(ordinary, "bob", NAMES::get, "?"));
        ordinary.setName("");
        assertEquals("g1", ConversationLook.title(ordinary, "bob", NAMES::get, "?"));
    }

    @Test
    public void theRequestsAreSortedBetweenReceivedAndSent() {
        final List<modelConversationRequest> all = Arrays.asList(
                request("bob", "ana", enumConversationState.pending),
                request("ana", "eve", enumConversationState.pending),
                request("ana", "max", enumConversationState.refused),
                request("ana", "zoe", enumConversationState.accepted),
                request("eve", "ana", enumConversationState.refused),
                request("ana", "kim", null),
                null);
        assertEquals(1, ConversationLook.received(all, "ana").size());
        assertEquals("bob", ConversationLook.received(all, "ana").get(0).idFrom());
        final List<modelConversationRequest> sent = ConversationLook.sent(all, "ana");
        assertEquals("waiting, and refused while the wait lasts", 2, sent.size());
        assertEquals("eve", sent.get(0).idTo());
        assertEquals("max", sent.get(1).idTo());
        assertTrue(ConversationLook.received(all, null).isEmpty());
    }

    @Test
    public void theOtherPersonOfARequest() {
        final modelConversationRequest one = request("bob", "ana", enumConversationState.pending);
        assertEquals("bob", ConversationLook.other(one, "ana"));
        assertEquals("ana", ConversationLook.other(one, "bob"));
    }
}
