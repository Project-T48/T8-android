package com.project_t48.t8.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

/** The lines of a feed that are not messages (UI v2 part 5, HiF BULLE-V2.md C7): a member left. */
public class FeedLinesTest {

    @Test
    public void unDepartEstUneLigneDuGroupeAvecSonMembreEtSonHeure() {
        final modelMessageGroup line = FeedLines.departure("g1", "u7", 1_000L);
        assertEquals("g1", line.getIdGroup());
        assertEquals("u7", line.getIdUser());
        assertEquals(1_000L, line.getDate());
        assertEquals(enumWs.notificationDisconnectToGroups, line.getTagMessage());
        assertTrue(line.getIdMessage().startsWith(FeedLines.ID_PREFIX));
        assertTrue(FeedLines.isLine(line));
    }

    @Test
    public void deuxDepartsOntDeuxIdentifiants() {
        assertNotEquals(FeedLines.departure("g1", "u7", 1_000L).getIdMessage(),
                FeedLines.departure("g1", "u7", 2_000L).getIdMessage());
        assertNotEquals(FeedLines.departure("g1", "u7", 1_000L).getIdMessage(),
                FeedLines.departure("g1", "u8", 1_000L).getIdMessage());
    }

    @Test
    public void unMessageOuLaLigneDAttenteNeSontPasDesLignes() {
        final modelMessageGroup message = new modelMessageGroup();
        message.setTagMessage(enumWs.notificationMessageWs);
        assertFalse(FeedLines.isLine(message));
        assertFalse(FeedLines.isLine(new modelMessageGroup()));
        assertFalse(FeedLines.isLine(null));
    }
}
