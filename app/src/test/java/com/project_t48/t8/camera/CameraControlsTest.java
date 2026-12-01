package com.project_t48.t8.camera;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** The duration of a recording, as its pill shows it (UI v2 part 5). */
public class CameraControlsTest {

    @Test
    public void laDureeSEcritEnMinutesEtSecondes() {
        assertEquals("0:00", CameraControls.elapsed(0L));
        assertEquals("0:07", CameraControls.elapsed(7_900L));
        assertEquals("12:30", CameraControls.elapsed(750_000L));
        assertEquals("1:02:03", CameraControls.elapsed(3_723_000L));
        assertEquals("une horloge qui recule ne donne pas de durée négative", "0:00", CameraControls.elapsed(-5_000L));
    }
}
