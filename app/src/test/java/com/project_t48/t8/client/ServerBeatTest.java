package com.project_t48.t8.client;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A favourite's stream follows HiF's beat: cut only after 75 s of silence, never while it hears pings or messages. */
public class ServerBeatTest {

    @Test
    public void aStreamThatHearsHiFsBeatStaysOpen() {
        final ServerBeat beat = new ServerBeat();
        assertFalse(beat.silent(0, 0));
        // a ping every 30 s, checked every 25 s
        long heard = 0;
        for (long now = 25_000; now <= 600_000; now += 25_000) {
            if (now % 30_000 < 25_000) heard++;
            assertFalse("at " + now, beat.silent(heard, now));
        }
    }

    @Test
    public void oneLostPingIsNotADeathButTwoAndAHalfBeatsOfSilenceAre() {
        final ServerBeat beat = new ServerBeat();
        assertFalse(beat.silent(3, 0));
        assertFalse(beat.silent(3, 60_000));
        assertFalse(beat.silent(3, 74_999));
        assertTrue(beat.silent(3, ServerBeat.SILENCE_MS));
    }

    @Test
    public void aMessageCountsAsHearingTheServer() {
        final ServerBeat beat = new ServerBeat();
        assertFalse(beat.silent(5, 0));
        assertFalse(beat.silent(6, 70_000));
        assertFalse(beat.silent(6, 140_000));
        assertTrue(beat.silent(6, 145_000));
    }
}
