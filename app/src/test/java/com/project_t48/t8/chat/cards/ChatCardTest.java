package com.project_t48.t8.chat.cards;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.chat.GroupContentRules;
import com.project_t48.t8.model.modelMediaContentRead;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * The surveys, the events and the results as cards of the chat (HiF CONTENUS-CHAT.md; owner, 2026-12-07: « une carte
 * où l'on répond »): HiF lays a message without text whose only media names the content.
 */
public class ChatCardTest {

    private static modelMessageGroup message(enumRefMedia type, String path) {
        final modelMedia media = new modelMedia();
        media.setMediaType(type);
        media.setPath(path);
        media.setExtension("cardSurvey");
        final modelMediaSend send = new modelMediaSend();
        send.setMediaSelectedBrut(media);
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdMessage("m1");
        message.setIdUser("ana");
        message.setIdGroup("g1");
        message.setMediaSends(new ArrayList<>(List.of(send)));
        return message;
    }

    @Test
    public void aMessageOfHiFCarriesItsCard() {
        final ChatCard survey = ChatCard.of(message(enumRefMedia.complexSurvey, "s1"));
        assertEquals(new ChatCard(enumRefMedia.complexSurvey, "s1", "m1"), survey);
        assertTrue(survey.survey());
        assertTrue("its results read the survey too", ChatCard.of(message(enumRefMedia.complexSurveyResult, "s1")).survey());
        final ChatCard event = ChatCard.of(message(enumRefMedia.complexEvent, " e1 "));
        assertEquals("e1", event.idContent());
        assertFalse(event.survey());
    }

    @Test
    public void aFileALocationOrAnEmptyIdIsNoCard() {
        assertNull(ChatCard.of(message(enumRefMedia.simpleImage, "RessourceUser/a.jpg")));
        assertNull(ChatCard.of(message(enumRefMedia.complexMap, "")));
        assertNull(ChatCard.of(message(enumRefMedia.complexSurvey, "")));
        assertNull(ChatCard.of(null));
        assertNull(ChatCard.of(new modelMessageGroup()));
        assertFalse(ChatCard.isCard(null));
        assertFalse(ChatCard.isCard(enumRefMedia.complexMap));
    }

    @Test
    public void aCardIsDrawnByItsRowNotAsAMediaTile() {
        for (enumRefMedia type : List.of(enumRefMedia.complexSurvey, enumRefMedia.complexEvent,
                enumRefMedia.complexSurveyResult)) {
            assertTrue(type.name(), modelMediaContentRead.of(message(type, "x1")).isEmpty());
        }
    }

    @Test
    public void aCardFollowsWhatTheGroupAllowsForItsContent() {
        assertEquals(enumGroupContent.survey, GroupContentRules.of(enumRefMedia.complexSurvey));
        assertEquals(enumGroupContent.survey, GroupContentRules.of(enumRefMedia.complexSurveyResult));
        assertEquals(enumGroupContent.event, GroupContentRules.of(enumRefMedia.complexEvent));
    }

    @Test
    public void aContentGoneSaysSoAFailureOfTheNetworkRetries() {
        for (String gone : List.of("access", "circle13", "disabled", "var")) assertTrue(gone, ChatCardRules.gone(gone));
        for (String retry : new String[]{"network", "session", "sql", null}) assertFalse(String.valueOf(retry),
                ChatCardRules.gone(retry));
    }

    @Test
    public void eachKindHasItsName() {
        assertEquals(com.project_t48.t8.R.string.chat_card_survey, ChatCards.kindOf(enumRefMedia.complexSurvey));
        assertEquals(com.project_t48.t8.R.string.chat_card_event, ChatCards.kindOf(enumRefMedia.complexEvent));
        assertEquals(com.project_t48.t8.R.string.chat_card_results, ChatCards.kindOf(enumRefMedia.complexSurveyResult));
    }

    @Test
    public void aCardIsReadAgainJustAfterTheHourItChangesAtWhenItComesSoon() {
        final long now = 1_000_000L;
        final long max = ChatCards.TIMER_MAX_MILLIS;
        assertEquals(5000 + ChatCardRules.AFTER_MILLIS, ChatCardRules.delayUntil(now + 5000, now, max));
        assertEquals("past", -1, ChatCardRules.delayUntil(now, now, max));
        assertEquals("too far: read when shown again", -1, ChatCardRules.delayUntil(now + max + 1, now, max));
        assertEquals("none", -1, ChatCardRules.delayUntil(0, now, max));
    }

    @Test
    public void theNextHourOfAnEventIsItsStartThenItsEnd() {
        assertEquals(20, ChatCardRules.nextHour(10, 20, 30));
        assertEquals(30, ChatCardRules.nextHour(25, 20, 30));
        assertEquals("over", 0, ChatCardRules.nextHour(30, 20, 30));
    }
}
