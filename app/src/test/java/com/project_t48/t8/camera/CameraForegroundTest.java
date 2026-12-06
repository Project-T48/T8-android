package com.project_t48.t8.camera;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The camera of the bubble: since Android 11 the camera only goes to what is on screen or to a foreground service of
 * type « camera » (HiF BUGS-2026-12-01.md §2). The bubble's service holds that type while the camera runs.
 */
public class CameraForegroundTest {

    private static final int REMOTE_MESSAGING = 512;
    private static final int CAMERA = 64;
    private static final int MICROPHONE = 128;

    private final List<String> calls = new ArrayList<>();
    private final CameraForeground.Holder service = new CameraForeground.Holder() {
        @Override
        public boolean hold(boolean microphone) {
            calls.add("hold " + microphone);
            return true;
        }

        @Override
        public void letGo() {
            calls.add("letGo");
        }
    };

    @After
    public void forgetTheService() {
        CameraForeground.unregister(service);
    }

    @Test
    public void beforeAndroid11TheManifestSaysTheTypesAsBefore() {
        assertEquals(-1, CameraForeground.types(29, false, false));
        assertEquals(-1, CameraForeground.types(29, true, true));
    }

    @Test
    public void fromAndroid11TheCameraTakesItsTypeOnlyWhileItRuns() {
        assertEquals("no type yet for messaging before Android 14", 0, CameraForeground.types(30, false, false));
        assertEquals(CAMERA, CameraForeground.types(33, true, false));
        assertEquals(CAMERA | MICROPHONE, CameraForeground.types(33, true, true));
        assertEquals("the microphone never comes without the camera", 0, CameraForeground.types(33, false, true));
    }

    @Test
    public void fromAndroid14TheServiceKeepsItsMessagingType() {
        assertEquals(REMOTE_MESSAGING, CameraForeground.types(34, false, false));
        assertEquals(REMOTE_MESSAGING | CAMERA, CameraForeground.types(34, true, false));
        assertEquals(REMOTE_MESSAGING | CAMERA | MICROPHONE, CameraForeground.types(37, true, true));
    }

    @Test
    public void theTypesAreWrittenInWords() {
        assertEquals("remoteMessaging|camera|microphone", CameraForeground.describe(REMOTE_MESSAGING | CAMERA | MICROPHONE));
        assertEquals("camera", CameraForeground.describe(CAMERA));
        assertEquals("aucun type", CameraForeground.describe(0));
        assertEquals("types du manifeste", CameraForeground.describe(-1));
    }

    @Test
    public void theCameraAsksTheServiceRegisteredAndGivesItBack() {
        CameraForeground.register(service);
        assertTrue(CameraForeground.take(true));
        CameraForeground.release();
        assertEquals(List.of("hold true", "letGo"), calls);
        final CameraForeground.Holder other = new CameraForeground.Holder() {
            @Override
            public boolean hold(boolean microphone) {
                return false;
            }

            @Override
            public void letGo() {
            }
        };
        CameraForeground.unregister(other);
        CameraForeground.release();
        assertEquals("a service that is not the one registered does not remove it", "letGo", calls.get(2));
    }

    @Test
    public void theManifestLetsTheBubbleServiceHoldTheCamera() throws IOException {
        final String manifest = new String(Files.readAllBytes(module().resolve("AndroidManifest.xml")), StandardCharsets.UTF_8);
        assertTrue(manifest.contains("android.permission.FOREGROUND_SERVICE_CAMERA"));
        assertTrue(manifest.contains("android.permission.FOREGROUND_SERVICE_MICROPHONE"));
        final Matcher service = Pattern.compile("<service[^>]*\\.service\\.serviceGroup\"[^>]*>", Pattern.DOTALL).matcher(manifest);
        assertTrue("serviceGroup is declared", service.find());
        final String declaration = service.group();
        assertTrue(declaration, declaration.contains("foregroundServiceType=\"remoteMessaging|camera|microphone\""));
        final Matcher other = Pattern.compile("<service[^>]*\\.service\\.serviceStartWebSocket\"[^>]*>", Pattern.DOTALL).matcher(manifest);
        assertTrue(other.find());
        assertFalse("only the bubble's service holds the camera", other.group().contains("camera"));
    }

    @Test
    public void theBubbleServiceSaysItsTypeEachTimeItTakesTheForeground() throws IOException {
        // without a type, Android 14 and later would start it with every type of the manifest, the camera included
        final String source = new String(Files.readAllBytes(module().resolve(
                "java/com/project_t48/t8/service/serviceGroup.java")), StandardCharsets.UTF_8);
        // the single permanent notification of part 10, shared with the stream's service
        final Matcher call = Pattern.compile("startForeground\\(\\s*com\\.project_t48\\.t8\\.notify\\.PresenceNotice\\.ID\\s*,"
                + "\\s*com\\.project_t48\\.t8\\.notify\\.PresenceNotice\\.bubbleUp\\(this\\)\\s*([,)])")
                .matcher(source);
        int found = 0;
        while (call.find()) {
            found++;
            assertEquals("startForeground without its type: " + call.group(), ",", call.group(1));
        }
        assertTrue("the service takes the foreground at its start and for the camera", found >= 2);
        assertTrue(source.contains("CameraForeground.register(cameraHold)"));
        assertTrue(source.contains("CameraForeground.unregister(cameraHold)"));
    }

    private static Path module() {
        // Gradle runs the tests in the module's folder; an IDE may run them at the root
        for (String candidate : new String[]{"src/main", "app/src/main"}) {
            final Path path = new File(candidate).toPath();
            if (Files.isDirectory(path)) return path;
        }
        throw new AssertionError("src/main introuvable depuis " + new File(".").getAbsolutePath());
    }
}
