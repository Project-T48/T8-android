package com.project_t48.t8.report;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** What must never leave the phone in a shared report. */
public class LogScrubberTest {

    private static final String M = LogScrubber.MASK;

    @Test
    public void tokensPasswordsAndSignedDocumentsAreMasked() {
        assertEquals("renewal " + M + " sent", LogScrubber.scrub("renewal t10r_9fK2-x.y_z sent"));
        assertEquals("Authorization: Bearer " + M, LogScrubber.scrub("Authorization: Bearer abc.DEF-123=="));
        assertEquals("GET /selectUser?token=" + M + "&idUser=u1", LogScrubber.scrub("GET /selectUser?token=s3cr3t&idUser=u1"));
        assertEquals("{\"password\":\"" + M + "\",\"name\":\"Ana\"}",
                LogScrubber.scrub("{\"password\":\"hunter2\",\"name\":\"Ana\"}"));
        assertEquals("secret: " + M, LogScrubber.scrub("secret: abc"));
        assertEquals("ticket " + M + " read", LogScrubber.scrub("ticket eyJhbGciOiJFZERTQSJ9.eyJ2IjoxfQ.c2ln read"));
    }

    @Test
    public void ordinaryLinesAreKeptAsTheyAre() {
        final String line = "11-16 11:42:07.123  4242  4250 W T8Media: image 3/4 retried in 2 s (timeout)";
        assertEquals(line, LogScrubber.scrub(line));
        assertEquals("écriture de setting_sound : ok", LogScrubber.scrub("écriture de setting_sound : ok"));
        assertEquals("versionCode=70", LogScrubber.scrub("versionCode=70"));
    }
}
