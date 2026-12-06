package com.project_t48.t8.camera;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import androidx.camera.core.CameraState;
import androidx.camera.core.CameraUnavailableException;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.InitializationException;

import org.junit.Test;

import java.util.concurrent.ExecutionException;

/**
 * « Le bug de caméra indisponible » (HiF BUGS-2026-12-01.md §2): every error of the chain is named, and the user reads
 * why the camera is missing instead of the same « Caméra indisponible ».
 */
public class CameraFaultTest {

    /** Stands for CameraX's CameraValidator$CameraIdListIncorrectException, read by its name. */
    private static final class CameraIdListIncorrectException extends Exception {
        CameraIdListIncorrectException() {
            super("Expected camera missing from device.");
        }
    }

    @Test
    public void theCodesOfCameraXAreTheOnesTheRuleReads() {
        // the rule keeps its own copy of the codes, so that it reads without Android: they must not drift
        assertEquals(CameraState.ERROR_MAX_CAMERAS_IN_USE, CameraFault.STATE_MAX_CAMERAS_IN_USE);
        assertEquals(CameraState.ERROR_CAMERA_IN_USE, CameraFault.STATE_CAMERA_IN_USE);
        assertEquals(CameraState.ERROR_OTHER_RECOVERABLE_ERROR, CameraFault.STATE_OTHER_RECOVERABLE);
        assertEquals(CameraState.ERROR_STREAM_CONFIG, CameraFault.STATE_STREAM_CONFIG);
        assertEquals(CameraState.ERROR_CAMERA_DISABLED, CameraFault.STATE_CAMERA_DISABLED);
        assertEquals(CameraState.ERROR_CAMERA_FATAL_ERROR, CameraFault.STATE_CAMERA_FATAL);
        assertEquals(CameraState.ERROR_DO_NOT_DISTURB_MODE_ENABLED, CameraFault.STATE_DO_NOT_DISTURB);
        assertEquals(CameraState.ERROR_CAMERA_REMOVED, CameraFault.STATE_CAMERA_REMOVED);
    }

    @Test
    public void eachStateErrorHasItsOwnCause() {
        assertEquals(CameraFault.MAX_IN_USE, CameraFault.ofState(CameraState.ERROR_MAX_CAMERAS_IN_USE, false));
        assertEquals(CameraFault.IN_USE, CameraFault.ofState(CameraState.ERROR_CAMERA_IN_USE, false));
        assertEquals(CameraFault.RECOVERABLE, CameraFault.ofState(CameraState.ERROR_OTHER_RECOVERABLE_ERROR, false));
        assertEquals(CameraFault.STREAM_CONFIG, CameraFault.ofState(CameraState.ERROR_STREAM_CONFIG, true));
        assertEquals(CameraFault.DISABLED, CameraFault.ofState(CameraState.ERROR_CAMERA_DISABLED, true));
        assertEquals(CameraFault.FATAL, CameraFault.ofState(CameraState.ERROR_CAMERA_FATAL_ERROR, true));
        assertEquals(CameraFault.DO_NOT_DISTURB, CameraFault.ofState(CameraState.ERROR_DO_NOT_DISTURB_MODE_ENABLED, true));
        assertEquals(CameraFault.REMOVED, CameraFault.ofState(CameraState.ERROR_CAMERA_REMOVED, true));
        assertEquals("a code newer than T8 closes when CameraX calls it critical",
                CameraFault.UNKNOWN, CameraFault.ofState(42, true));
        assertEquals("and passes when CameraX recovers from it", CameraFault.RECOVERABLE, CameraFault.ofState(42, false));
    }

    @Test
    public void aCameraTakenByAnotherApplicationLeavesThePanelOpen() {
        assertFalse(CameraFault.IN_USE.closes());
        assertFalse(CameraFault.MAX_IN_USE.closes());
        assertFalse(CameraFault.RECOVERABLE.closes());
        assertNotEquals("the user is told why the preview stays black", 0, CameraFault.IN_USE.message());
        assertNotEquals(0, CameraFault.MAX_IN_USE.message());
        assertEquals("a passing error recovered by CameraX is not said", 0, CameraFault.RECOVERABLE.message());
    }

    @Test
    public void everyFaultThatClosesTheCameraSaysWhyExceptWhenNoOneIsThere() {
        for (CameraFault fault : CameraFault.values()) {
            if (!fault.closes()) continue;
            if (fault == CameraFault.SCREEN_GONE) {
                assertEquals("the screen is gone: there is no one to tell", 0, fault.message());
            } else {
                assertNotEquals(fault + " closes the camera without a word", 0, fault.message());
            }
            assertFalse(fault + " has no cause for Logcat", fault.cause().isEmpty());
        }
    }

    @Test
    public void theMessagesNameTheCauseInsteadOfTheSameUnavailable() {
        // until beta171 every cause showed « Caméra indisponible »: the causes the user can act on have their own text
        final CameraFault[] own = {CameraFault.PERMISSION, CameraFault.NO_CAMERA, CameraFault.POLICY,
                CameraFault.IN_USE, CameraFault.MAX_IN_USE, CameraFault.DISABLED, CameraFault.BACKGROUND,
                CameraFault.FATAL, CameraFault.DO_NOT_DISTURB, CameraFault.REMOVED};
        for (int i = 0; i < own.length; i++) {
            for (int j = i + 1; j < own.length; j++) {
                assertNotEquals(own[i] + " and " + own[j] + " say the same", own[i].message(), own[j].message());
            }
            assertNotEquals(own[i] + " says only that the camera failed to start",
                    CameraFault.PROVIDER.message(), own[i].message());
        }
    }

    @Test
    public void aRefusalOfTheSystemIsNamedMorePrecisely() {
        assertEquals("the administrator first", CameraFault.POLICY,
                CameraFault.refine(CameraFault.DISABLED, true, true, false));
        assertEquals("the administrator also when CameraX does not start", CameraFault.POLICY,
                CameraFault.refine(CameraFault.PROVIDER, true, false, false));
        assertEquals("the bubble whose service could not take the type « camera »", CameraFault.BACKGROUND,
                CameraFault.refine(CameraFault.DISABLED, false, true, false));
        assertEquals("the bubble holding the type: another refusal of Android", CameraFault.DISABLED,
                CameraFault.refine(CameraFault.DISABLED, false, true, true));
        assertEquals("a screen of T8 never meets the type « camera »", CameraFault.DISABLED,
                CameraFault.refine(CameraFault.DISABLED, false, false, false));
        assertEquals("another fault stays what it is", CameraFault.IN_USE,
                CameraFault.refine(CameraFault.IN_USE, true, true, false));
    }

    @Test
    public void aFailureOfTheProviderIsReadThroughItsCauses() {
        assertEquals(CameraFault.NO_CAMERA, CameraFault.ofProvider(new ExecutionException(
                new InitializationException(new CameraIdListIncorrectException()))));
        assertEquals(CameraFault.IN_USE, CameraFault.ofProvider(new InitializationException(
                new CameraUnavailableException(CameraUnavailableException.CAMERA_IN_USE))));
        assertEquals(CameraFault.DISABLED, CameraFault.ofProvider(new InitializationException(
                new CameraUnavailableException(CameraUnavailableException.CAMERA_DISABLED))));
        assertEquals(CameraFault.MAX_IN_USE, CameraFault.ofProvider(
                new CameraUnavailableException(CameraUnavailableException.CAMERA_MAX_IN_USE)));
        assertEquals(CameraFault.FATAL, CameraFault.ofProvider(
                new CameraUnavailableException(CameraUnavailableException.CAMERA_ERROR)));
        assertEquals(CameraFault.PROVIDER, CameraFault.ofProvider(
                new CameraUnavailableException(CameraUnavailableException.CAMERA_UNKNOWN_ERROR)));
        assertEquals("a cause that says nothing", CameraFault.PROVIDER,
                CameraFault.ofProvider(new InitializationException("boom")));
        assertEquals(CameraFault.PROVIDER, CameraFault.ofProvider(null));
    }

    @Test
    public void theLineOfLogcatNamesTheFaultItsCauseAndTheDetail() {
        assertEquals("IN_USE (caméra prise par une autre application)", CameraFault.IN_USE.describe(null));
        assertEquals("BIND (liaison de la caméra refusée par CameraX) : IllegalStateException",
                CameraFault.BIND.describe("IllegalStateException"));
        assertEquals("T8Camera", CameraFault.TAG);
    }

    @Test
    public void theErrorsOfAPhotoAreNamed() {
        assertTrue(CameraFault.pictureError(ImageCapture.ERROR_FILE_IO).startsWith("ERROR_FILE_IO"));
        assertTrue(CameraFault.pictureError(ImageCapture.ERROR_CAPTURE_FAILED).startsWith("ERROR_CAPTURE_FAILED"));
        assertTrue(CameraFault.pictureError(ImageCapture.ERROR_CAMERA_CLOSED).startsWith("ERROR_CAMERA_CLOSED"));
        assertTrue(CameraFault.pictureError(ImageCapture.ERROR_INVALID_CAMERA).startsWith("ERROR_INVALID_CAMERA"));
        assertEquals("ERROR_UNKNOWN (99)", CameraFault.pictureError(99));
    }
}
