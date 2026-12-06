package com.project_t48.t8.bubble;

import static org.junit.Assert.assertEquals;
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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

/**
 * Point G9 of the tests of 2026-11-25: a screen opened from the bubble opened underneath it, the bubble still unfolded,
 * and the user could believe nothing had happened. The bubble now folds first.
 */
public class BubbleLaunchTest {

    /** The packages whose views the bubble shows. */
    private static final String[] BUBBLE_PACKAGES = {"chat", "bubble", "adapter", "service"};

    private final Runnable none = () -> { };

    @After
    public void forgetTheBubble() {
        BubbleLaunch.attach(none);
        BubbleLaunch.detach(none);
    }

    @Test
    public void aScreenOpenedOutsideAnActivityFoldsTheBubbleShown() {
        final AtomicInteger folded = new AtomicInteger();
        final Runnable bubble = folded::incrementAndGet;
        BubbleLaunch.attach(bubble);
        assertTrue("no activity around: the screen needs a task of its own", BubbleLaunch.foldIfBubble(null, "essai"));
        assertEquals(1, folded.get());
        BubbleLaunch.detach(bubble);
        BubbleLaunch.foldIfBubble(null, "essai");
        assertEquals("a bubble removed folds no more", 1, folded.get());
    }

    @Test
    public void aBubbleRemovedDoesNotForgetTheOneShownSince() {
        final AtomicInteger folded = new AtomicInteger();
        final Runnable old = () -> { };
        final Runnable shown = folded::incrementAndGet;
        BubbleLaunch.attach(old);
        BubbleLaunch.attach(shown);
        BubbleLaunch.detach(old);
        BubbleLaunch.foldIfBubble(null, "essai");
        assertEquals(1, folded.get());
    }

    @Test
    public void aPermissionGrantedOpensTheBubbleItFoldedAgain() {
        // HiF BUGS-2026-12-01.md §2: the camera granted from the bubble opened out of sight in the folded bubble
        final AtomicInteger unfolded = new AtomicInteger();
        final Runnable folds = () -> { };
        BubbleLaunch.attach(folds, unfolded::incrementAndGet);
        BubbleLaunch.unfold("autorisation CAMERA");
        assertEquals(1, unfolded.get());
        BubbleLaunch.detach(folds);
        BubbleLaunch.unfold("autorisation CAMERA");
        assertEquals("a bubble removed opens no more", 1, unfolded.get());
    }

    @Test
    public void aBubbleShownWithoutUnfoldingForgetsTheOldOne() {
        final AtomicInteger unfolded = new AtomicInteger();
        BubbleLaunch.attach(() -> { }, unfolded::incrementAndGet);
        BubbleLaunch.attach(none);
        BubbleLaunch.unfold("autorisation CAMERA");
        assertEquals("the unfolding of the bubble replaced is not kept", 0, unfolded.get());
    }

    @Test
    public void theViewsOfTheBubbleOpenTheirScreensThroughBubbleLaunch() throws IOException {
        final List<String> direct = new ArrayList<>();
        for (Path file : javaFiles()) {
            if (file.getFileName().toString().equals("BubbleLaunch.java")) continue;
            final String[] lines = new String(Files.readAllBytes(file), StandardCharsets.UTF_8).split("\n");
            for (int i = 0; i < lines.length; i++) {
                final String line = lines[i].trim();
                if (line.startsWith("*") || line.startsWith("//")) continue;
                if (line.contains(".startActivity(")) direct.add(file.getFileName() + " ligne " + (i + 1));
            }
        }
        assertTrue("écran ouvert sans BubbleLaunch (il s'ouvrirait sous la bulle) : " + direct, direct.isEmpty());
    }

    private static Path sources() {
        for (String candidate : new String[]{"src/main/java/com/project_t48/t8", "app/src/main/java/com/project_t48/t8"}) {
            final Path path = new File(candidate).toPath();
            if (Files.isDirectory(path)) return path;
        }
        throw new AssertionError("sources introuvables depuis " + new File(".").getAbsolutePath());
    }

    private static List<Path> javaFiles() throws IOException {
        final List<Path> files = new ArrayList<>();
        for (String name : BUBBLE_PACKAGES) {
            try (Stream<Path> walk = Files.walk(sources().resolve(name))) {
                walk.filter(p -> p.toString().endsWith(".java")).forEach(files::add);
            }
        }
        return files;
    }
}
