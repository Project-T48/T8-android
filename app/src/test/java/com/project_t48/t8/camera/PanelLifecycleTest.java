package com.project_t48.t8.camera;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The camera of the bubble (HiF BUGS-2026-12-01.md §2): no screen carries it, CameraX found no lifecycle and the camera
 * never opened. It has its own now, running while its preview is really on the screen.
 */
public class PanelLifecycleTest {

    @Test
    public void theCameraOfTheBubbleRunsOnlyWhileItsPreviewIsOnTheScreen() {
        assertTrue(PanelLifecycle.shouldRun(true, true, true, true, true));
        assertFalse("the panel closed", PanelLifecycle.shouldRun(false, true, true, true, true));
        assertFalse("the preview out of any window", PanelLifecycle.shouldRun(true, false, true, true, true));
        assertFalse("the panel or a parent hidden", PanelLifecycle.shouldRun(true, true, false, true, true));
        assertFalse("the bubble folded: the preview has no area left", PanelLifecycle.shouldRun(true, true, true, false, true));
        assertFalse("the screen off", PanelLifecycle.shouldRun(true, true, true, true, false));
    }

    @Test
    public void withoutAScreenAroundThePreviewTheCameraTakesItsOwnLifecycle() throws IOException {
        // the cause of « Caméra indisponible » in the bubble: no lifecycle → the camera closed at each opening
        final String source = read("camera/CameraCapture.java");
        final int owner = source.indexOf("private LifecycleOwner lifecycleOwner()");
        assertTrue(owner > 0);
        final String body = source.substring(owner, source.indexOf("\n    }\n", owner));
        assertTrue("the screen around the preview first", body.contains("ViewTreeLifecycleOwner.get(previewView)"));
        assertTrue("then the camera's own lifecycle, never nothing", body.contains("new PanelLifecycle()"));
        assertFalse("no more « no lifecycle » for the bubble", body.contains("return null"));
    }

    @Test
    public void thePanelTellsTheCauseInsteadOfTheSameUnavailable() throws IOException {
        final String panel = read("fonction/fonctionModificationInterface.java");
        assertTrue(panel.contains("setOnFault("));
        assertTrue(panel.contains("fault.message()"));
        assertFalse("« Caméra indisponible » for every cause is gone", panel.contains("R.string.camera_unavailable"));
    }

    /** A source of the application, its line ends made Unix (a checkout on Windows gives CRLF). */
    private static String read(String path) throws IOException {
        return new String(Files.readAllBytes(sources().resolve(path)), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private static Path sources() {
        for (String candidate : new String[]{"src/main/java/com/project_t48/t8", "app/src/main/java/com/project_t48/t8"}) {
            final Path path = new File(candidate).toPath();
            if (Files.isDirectory(path)) return path;
        }
        throw new AssertionError("sources introuvables depuis " + new File(".").getAbsolutePath());
    }
}
