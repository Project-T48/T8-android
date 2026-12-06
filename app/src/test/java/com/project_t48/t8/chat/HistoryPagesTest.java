package com.project_t48.t8.chat;

import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.api.messages;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The pages of a group's history (owner, 2026-12-06: « une vraie pagination »). */
public class HistoryPagesTest {

    private static modelMessageGroup message(String id, long date, enumWs tag) {
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdMessage(id);
        message.setDate(date);
        message.setTagMessage(tag);
        return message;
    }

    private static modelMessageGroup message(String id, long date) {
        return message(id, date, enumWs.notificationMessageWs);
    }

    @Test
    public void theOlderPageStartsBeforeTheOldestRealMessage() {
        final ArrayList<modelMessageGroup> list = new ArrayList<>(Arrays.asList(
                null,                                                        // the waiting row of a reload
                message("line", 100, enumWs.notificationDisconnectToGroups), // a line of the feed
                message("", 200),                                            // no id: nothing to start before
                message("undated", 0),
                message("m5", 5000),
                message("m3", 3000),                                         // the stream may file it after m5
                message("m9", 9000)));

        assertEquals("m3", HistoryPages.oldest(list).getIdMessage());
    }

    @Test
    public void withoutAMessageTheLatestPageIsAsked() {
        assertNull(HistoryPages.oldest(null));
        assertNull(HistoryPages.oldest(new ArrayList<>()));
        assertNull(HistoryPages.oldest(new ArrayList<>(Arrays.asList(null, message("line", 1, enumWs.notificationDisconnectToGroups)))));
    }

    @Test
    public void aGroupAsksNoMoreOnceHiFSaidItsHistoryEnds() {
        final HistoryPages pages = new HistoryPages();
        assertFalse(pages.isComplete("g1"));

        pages.ended("g1");

        assertTrue(pages.isComplete("g1"));
        assertFalse(pages.isComplete("g2"));
    }

    @Test
    public void aResumedGroupReadsWhatItShowsAtLeastOnePageAtMostWhatHiFGives() {
        assertEquals(45, HistoryPages.resumeSize(0, 45));
        assertEquals(45, HistoryPages.resumeSize(12, 45));
        assertEquals(230, HistoryPages.resumeSize(230, 45));
        assertEquals(messages.MAX_PAGE, HistoryPages.resumeSize(4000, 45));
        assertEquals(1, HistoryPages.resumeSize(0, 0));
    }
}
