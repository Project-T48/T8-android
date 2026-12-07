package com.project_t48.t8.bubble;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * The bubble blocked by a cut opens again when the stream comes back (bug of 2026-12-07: « lorsque la connexion revient
 * le système ne déverrouille pas automatiquement »).
 */
public class StreamReturnTest {

    @Test
    public void aRestorationAnnouncedByT7AsksTheGroupsAgain() {
        assertEquals(StreamReturn.Step.REGISTER_AGAIN, StreamReturn.of(true, true, true));
        assertEquals(StreamReturn.Step.REGISTER_AGAIN, StreamReturn.of(true, true, false));
    }

    @Test
    public void aBubbleWaitingSinceACutAsksThemAgainEvenWhenT7AnnouncedNothing() {
        assertEquals("reopened by hand, bubble came during the cut, no group followed",
                StreamReturn.Step.REGISTER_AGAIN, StreamReturn.of(false, true, true));
    }

    @Test
    public void aFirstOpeningRegistersByItself() {
        assertEquals(StreamReturn.Step.NOTHING, StreamReturn.of(false, true, false));
        assertEquals(StreamReturn.Step.NOTHING, StreamReturn.of(false, false, false));
    }

    @Test
    public void aBubbleGoneSinceTheLossStartsAgain() {
        assertEquals(StreamReturn.Step.RESTART_SERVICE, StreamReturn.of(true, false, false));
    }
}
