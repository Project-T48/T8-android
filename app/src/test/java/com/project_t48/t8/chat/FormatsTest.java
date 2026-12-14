package com.project_t48.t8.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.format.enumMessageFormat;
import com.projectt48.T6.model.format.modelMessageFormat;
import com.projectt48.T6.model.format.modelVeil;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The forms of a message in T8 (HiF FORMATS.md, owner 2026-12-13). */
public class FormatsTest {

    @Test
    public void theDraftGivesACardToTheTextAndAVeilOrASingleViewToTheMedia() {
        final FormatDraft draft = new FormatDraft();
        assertNull(draft.forText("bonjour"));
        assertNull(draft.forMedia(java.util.List.of(com.projectt48.T6.enums.enumRefMedia.simpleImage)));
        draft.setCard(true);
        assertEquals(enumMessageFormat.textCard, draft.forText("bonjour").format());
        assertEquals("bonjour", draft.forText("bonjour").card().text());
        draft.setVeil(new modelVeil(modelVeil.SPOILER, ""));
        draft.setViewOnce(true);
        final modelMessageFormat media = draft.forMedia(java.util.List.of(com.projectt48.T6.enums.enumRefMedia.simpleImage));
        assertEquals(enumMessageFormat.classic, media.format());
        assertTrue(media.viewOnce());
        assertEquals(modelVeil.SPOILER, media.veil().warning());
        draft.clear();
        assertNull(draft.forText("x"));
        assertNull(draft.forMedia(java.util.List.of(com.projectt48.T6.enums.enumRefMedia.simpleImage)));
    }

    @Test
    public void aSingleViewKeepsItsMediaRowOnceHiFTookItsMedia() {
        final modelMessageGroup message = message("m1", "photo.jpg");
        assertTrue(FormatViews.mediaRow(message));
        message.setMediaSends(new ArrayList<>());
        assertFalse(FormatViews.mediaRow(message));
        message.setFormat(new modelMessageFormat(enumMessageFormat.classic, null, null, null, true, 1));
        assertTrue(FormatViews.mediaRow(message));
    }

    @Test
    public void theWallTakesThePhotosNewestFirstAndLeavesTheCoveredOnesOut() {
        final List<modelMessageGroup> messages = List.of(message("m1", "a.jpg"), message("m2", "b.jpg"),
                message("m3", "c.jpg"));
        final List<GroupWall.Tile> tiles = GroupWall.tiles(messages, message -> "m2".equals(message.getIdMessage()));
        assertEquals(2, tiles.size());
        assertEquals("m3", tiles.get(0).idMessage());
        assertEquals("m1", tiles.get(1).idMessage());
    }

    @Test
    public void theSingleViewsSeenAreBounded() {
        final Set<String> seen = new HashSet<>();
        for (int i = 0; i < FormatViews.SEEN_MAX + 1; i++) seen.add("m" + i);
        assertEquals(FormatViews.SEEN_MAX / 2, FormatViews.trimmed(seen).size());
        final Set<String> few = new HashSet<>(Set.of("a", "b"));
        assertEquals(few, FormatViews.trimmed(few));
    }

    private static modelMessageGroup message(String id, String file) {
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdMessage(id);
        message.setIdUser("ana");
        final modelMedia media = new modelMedia();
        media.setName(file);
        media.setPath("RessourceUser/ana/ressources_Group_g/media_message_" + id + "/" + file);
        media.setMediaType(enumRefMedia.simpleImage);
        final modelMediaSend send = new modelMediaSend();
        send.setMediaSelectedBrut(media);
        message.getMediaSends().add(send);
        return message;
    }
}
