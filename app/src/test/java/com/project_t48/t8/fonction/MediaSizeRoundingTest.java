package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Les tailles d'image comptent en Mo entamés, comme les durées de vidéo en minutes entamées. */
public class MediaSizeRoundingTest {

    private static final long MB = 1024L * 1024L;

    @Test
    public void anImageCountsEveryStartedMegabyte() {
        assertEquals(0, fonctionCompilCircleRule.imageSizeMegabytes(0));
        assertEquals(1, fonctionCompilCircleRule.imageSizeMegabytes(300 * 1024));
        assertEquals(1, fonctionCompilCircleRule.imageSizeMegabytes(MB));
        assertEquals("5.9 MB is over a 5 MB rule", 6, fonctionCompilCircleRule.imageSizeMegabytes(5 * MB + 900 * 1024));
        assertEquals(0, fonctionCompilCircleRule.imageSizeMegabytes(-5));
    }

    @Test
    public void aVideoCountsEveryStartedMinute() {
        assertEquals(6, fonctionCompilCircleRule.videoDurationMinutes(5 * 60_000L + 30_000L));
        assertEquals(5, fonctionCompilCircleRule.videoDurationMinutes(5 * 60_000L));
    }
}
