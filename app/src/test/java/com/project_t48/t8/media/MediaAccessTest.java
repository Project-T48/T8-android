package com.project_t48.t8.media;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T7.api.resources;
import com.projectt48.T7.records.resourceLocation;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * What every reader of a media shares, and that every reader goes through it. The source scans keep the
 * unification from eroding: a new screen that builds its own player or its own Glide request brings back the
 * 2.5 s wait and the "404 image for anything" that this class replaced.
 */
public class MediaAccessTest {

    private static final String BASE = "https://hif.example.com/";
    private final resources hif = new resources(BASE);

    // ---- the session ----

    @Test
    public void aUserFileWaitsForTheSessionTokenWhenThereIsNone() {
        final resourceLocation user = hif.locate("RessourceUser/u1/photo.jpg");

        assertTrue(MediaAccess.waitsForSession(user, null));
        assertTrue(MediaAccess.waitsForSession(user, ""));
        assertTrue(MediaAccess.waitsForSession(user, "   "));
        assertFalse(MediaAccess.waitsForSession(user, "token-value"));
    }

    @Test
    public void aPublicImageNeverWaitsForTheSession() {
        for (String path : new String[]{"/RessourceDefaultT8/default_group_img.jpg", null, ""}) {
            final resourceLocation location = hif.locate(path);
            assertFalse(String.valueOf(path), MediaAccess.waitsForSession(location, null));
            assertFalse(String.valueOf(path), MediaAccess.waitsForSession(location, "token-value"));
        }
    }

    // ---- the waits ----

    @Test
    public void theWaitsAreThoseOfAMobileConnection() {
        // Glide's default is 2500 ms, which a first byte behind the proxy often exceeds
        assertTrue(MediaAccess.IMAGE_TIMEOUT_MS > 2_500);
        assertTrue(MediaAccess.CONNECT_TIMEOUT_MS > 8_000);
        assertTrue(MediaAccess.READ_TIMEOUT_MS >= MediaAccess.CONNECT_TIMEOUT_MS);
        // and not so long that a dead server holds a row for minutes: the retries add their own wait
        assertTrue(MediaAccess.IMAGE_TIMEOUT_MS <= 30_000);
        assertTrue(MediaAccess.READ_TIMEOUT_MS <= 60_000);
    }

    // ---- everything goes through the unified classes ----

    private static Path sources() {
        for (String candidate : new String[]{"src/main/java/com/project_t48/t8", "app/src/main/java/com/project_t48/t8"}) {
            final Path path = new File(candidate).toPath();
            if (Files.isDirectory(path)) return path;
        }
        throw new AssertionError("sources introuvables depuis " + new File(".").getAbsolutePath());
    }

    private static List<Path> javaFiles() throws IOException {
        final List<Path> files = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(sources())) {
            walk.filter(p -> p.toString().endsWith(".java")).forEach(files::add);
        }
        return files;
    }

    private static String read(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    /** The files (by name) that contain the text, outside comments only roughly: a code line has no leading *. */
    private static List<String> filesWithCode(String text) throws IOException {
        final List<String> names = new ArrayList<>();
        for (Path file : javaFiles()) {
            for (String line : read(file).split("\\R")) {
                final String trimmed = line.trim();
                if (trimmed.startsWith("*") || trimmed.startsWith("//") || trimmed.startsWith("/*")) continue;
                if (trimmed.contains(text)) {
                    names.add(file.getFileName().toString());
                    break;
                }
            }
        }
        return names;
    }

    @Test
    public void onlyMediaAccessBuildsTheHttpSourceOfThePlayer() throws IOException {
        // on the client T7 lends since beta102 (HiF T8-VERS-T7.md, M6); the player's own HTTP stack is used nowhere
        assertEquals(List.of("MediaAccess.java"), filesWithCode("new OkHttpDataSource.Factory("));
        assertEquals(List.of(), filesWithCode("new DefaultHttpDataSource.Factory("));
    }

    @Test
    public void everyGlideRequestForAHifFileGoesThroughOneBuilderThatSetsTheTimeout() throws IOException {
        // the only code that touches Glide's HTTP loader options
        assertEquals(List.of("fonctionCommonDownloadBitmap.java"), filesWithCode("HttpGlideUrlLoader.TIMEOUT"));
        assertTrue(read(sources().resolve("fonction/fonctionCommonDownloadBitmap.java"))
                .contains("HttpGlideUrlLoader.TIMEOUT, MediaAccess.IMAGE_TIMEOUT_MS"));
    }

    @Test
    public void theMediaOfAMessageIsShownThroughMediaImage() throws IOException {
        final String tile = read(sources().resolve("adapter/MediaTileHolder.java"));
        final String popup = read(sources().resolve("chat/MediaPreviewPopup.java"));

        assertTrue(tile.contains("MediaImage.show("));
        assertTrue(tile.contains("MediaImage.clear("));
        assertTrue(popup.contains("MediaImage.show("));
        assertTrue(popup.contains("MediaImage.clear("));
        // a direct request would not be retried and would show the 404 image for a slow answer
        assertFalse(filesWithCode("setBackgroundGlide(").contains("MediaTileHolder.java"));
        assertFalse(filesWithCode("setBackgroundGlide(").contains("MediaPreviewPopup.java"));
    }

    @Test
    public void thePlayerRetriesWithTheUnifiedPolicyAndDecidesOnTheClassifiedFailure() throws IOException {
        final String adapter = read(sources().resolve("adapter/adapterInternalItemMessage.java"));

        assertTrue(adapter.contains("MediaAccess.httpDataSource("));
        assertTrue(adapter.contains("MediaFailure.ofPlayback("));
        assertTrue(adapter.contains("new RetryLoop(RetryPolicy.STANDARD"));
        assertTrue(adapter.contains("MediaAccess.waitsForSession("));
    }

    /**
     * A stream cut within the first second of playing must spend the tries of its loop, not be given up: the loop
     * succeeds when the media has played (a position message), never on the first ready frame.
     */
    @Test
    public void thePlayerLoopSucceedsOnProgressNotOnTheFirstReadyFrame() throws IOException {
        final String adapter = read(sources().resolve("adapter/adapterInternalItemMessage.java"));

        assertTrue(adapter.contains(".setPosition(resumeAtMs + PROGRESS_MS)"));
        assertFalse("succeeded() on STATE_READY gives a cut within the first second no retry",
                adapter.contains("Player.STATE_READY"));
    }

    @Test
    public void aSoundIsPlayedByTheSamePlayerAsAVideo() throws IOException {
        final String adapter = read(sources().resolve("adapter/adapterInternalItemMessage.java"));

        // one holder for both: the same tries, the same HTTP source, the same release
        assertTrue(adapter.contains("new itemPlayer(parent, false, Shape.PLAIN)"));
        assertTrue(adapter.contains("new itemPlayer(parent, true, Shape.PLAIN)"));
        // the forms of the media batch (HiF FORMATS.md) play through the same holder
        assertTrue(adapter.contains("new itemPlayer(parent, true, Shape.VOICE)"));
        assertTrue(adapter.contains("new itemPlayer(parent, false, Shape.LOOP)"));
        assertTrue(adapter.contains("modelMediaContentRead.TYPE_SOUND"));
    }

    @Test
    public void everyGlideRequestForAHifBitmapIsMadeByMediaImageOrMediaBitmap() throws IOException {
        // the three loaders that used to build a request each, with no retry, now go through MediaBitmap
        final List<String> builders = filesWithCode("setBackgroundGlide(");
        assertEquals(List.of("MediaBitmap.java", "MediaImage.java", "fonctionCommonDownloadBitmap.java"),
                builders.stream().sorted().collect(java.util.stream.Collectors.toList()));

        for (String loader : new String[]{"fonction/UserAvatarLoader.java", "appelReseau/callDownloadImageUserWs.java",
                "appelReseau/callDownloadImageUrl.java"}) {
            assertTrue(loader, read(sources().resolve(loader)).contains("MediaBitmap.load("));
        }
    }

    @Test
    public void anAvatarThatTheServerCouldNotBeAskedForIsNotRememberedAsMissing() throws IOException {
        // only a file the server says it does not have goes to the cache as the "missing" picture
        for (String loader : new String[]{"fonction/UserAvatarLoader.java", "appelReseau/callDownloadImageUserWs.java"}) {
            assertTrue(loader, read(sources().resolve(loader)).contains("failure == MediaFailure.NOT_FOUND"));
        }
    }
}
