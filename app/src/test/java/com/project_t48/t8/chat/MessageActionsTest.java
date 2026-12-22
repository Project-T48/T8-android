package com.project_t48.t8.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

/**
 * What goes to the other members when a vote is accepted: only a newly recorded vote is announced, and the
 * announcement carries the message voted for, not its text.
 */
public class MessageActionsTest {

    @Test
    public void seulUnVoteEnregistreS_annonce() {
        assertTrue(MessageActions.announcesVote("ok"));
    }

    @Test
    public void unVoteDejaCompteNeS_annoncePas() {
        assertFalse(MessageActions.announcesVote("exist"));
    }

    @Test
    public void unVoteSurSonPropreMessageNeS_annoncePas() {
        assertFalse(MessageActions.announcesVote("author"));
    }

    @Test
    public void uneReponseAbsenteNeS_annoncePas() {
        assertFalse(MessageActions.announcesVote(null));
    }

    @Test
    public void l_annonceDuVoteDesigneLeMessageVoteSansSonTexte() {
        final modelMessageGroup voted = new modelMessageGroup();
        voted.setIdGroup("g1");
        voted.setIdMessage("m1");
        voted.setIdUser("alice");
        voted.setMessage("bonjour");
        voted.setKeyMessage("cle-du-message");

        final modelMessageGroup announcement = MessageActions.voteAnnouncement(voted, 1234L);

        assertEquals("g1", announcement.getIdGroup());
        assertEquals("m1", announcement.getIdMessage());
        assertEquals("alice", announcement.getIdUser());
        assertEquals(1234L, announcement.getDate());
        assertNull(announcement.getMessage());
        // the announcement is another object: the message voted for keeps its text and its key, and the announcement
        // does not have its own (the caller sets the group's point-adding key there)
        assertEquals("bonjour", voted.getMessage());
        assertEquals("cle-du-message", voted.getKeyMessage());
        assertNotEquals("cle-du-message", announcement.getKeyMessage());
    }
    @Test
    public void laModificationEnregistreeEstLaDerniereDeL_historique() {
        final modelMessageGroup message = new modelMessageGroup();
        message.setMessage("texte d'origine");
        message.setDate(1000L);
        assertNull("sans modification, rien à enregistrer", MessageActions.latestEdit(message));

        message.setUpdate(edit("première", 2000L));
        message.setUpdate(edit("seconde", 3000L));
        final com.projectt48.T6.model.modelUpdateMessage latest = MessageActions.latestEdit(message);
        // the text and the date sent to the server are those of the edit, not those of the original message
        assertEquals("seconde", latest.getNewMessage());
        assertEquals(3000L, latest.getDate());
    }

    @Test
    public void uneModificationVideN_estPasEnregistree() {
        final modelMessageGroup message = new modelMessageGroup();
        message.setUpdate(edit("", 2000L));
        assertNull(MessageActions.latestEdit(message));
    }

    private static com.projectt48.T6.model.modelUpdateMessage edit(String text, long date) {
        final com.projectt48.T6.model.modelUpdateMessage update = new com.projectt48.T6.model.modelUpdateMessage();
        update.setNewMessage(text);
        update.setDate(date);
        return update;
    }
}
