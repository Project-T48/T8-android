package com.project_t48.t8.fonction;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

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
import java.util.stream.Stream;

/**
 * Defect D20 of the tests of 2026-11-25: the « contenu complexe » button of the chat killed T8. The chat lives in the
 * bubble, a window of the service with no activity; a dialog shown there as it is gets « token null is not valid ». Every
 * dialog of the packages the bubble shows goes through {@link WindowDialogs#show}, which makes it an overlay window.
 */
public class WindowDialogsTest {

    /** The packages whose views the bubble shows: the chat, the bubble, the rows and cards, the service. */
    private static final String[] BUBBLE_PACKAGES = {"chat", "bubble", "adapter", "service"};

    private static final Pattern BUILDER = Pattern.compile(
            "new\\s+(?:[\\w.]*\\.)?(?:MaterialAlertDialogBuilder|AlertDialog\\.Builder)\\s*\\(");

    @Test
    public void everyDialogTheBubbleShowsGoesThroughWindowDialogs() throws IOException {
        final List<String> direct = new ArrayList<>();
        for (Path file : javaFiles()) {
            final String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            final Matcher builder = BUILDER.matcher(text);
            while (builder.find()) {
                final String before = text.substring(Math.max(0, builder.start() - 120), builder.start());
                if (!before.contains("WindowDialogs.show(")) {
                    direct.add(file.getFileName() + " ligne " + lineOf(text, builder.start()));
                }
            }
        }
        assertTrue("dialogue montré sans WindowDialogs.show (la bulle le refuse et T8 est tué) : " + direct,
                direct.isEmpty());
    }

    @Test
    public void noContextIsNoActivity() {
        assertFalse(WindowDialogs.insideActivity(null));
    }

    private static int lineOf(String text, int index) {
        int line = 1;
        for (int i = 0; i < index; i++) if (text.charAt(i) == '\n') line++;
        return line;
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
            final Path root = sources().resolve(name);
            if (!Files.isDirectory(root)) throw new AssertionError("paquet introuvable : " + root);
            try (Stream<Path> walk = Files.walk(root)) {
                walk.filter(p -> p.toString().endsWith(".java")).forEach(files::add);
            }
        }
        return files;
    }
}
