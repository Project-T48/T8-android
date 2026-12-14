package com.project_t48.t8.design;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.Test;

/**
 * Permanent guard: one popup model in T8 (owner, 2026-12-14). Every confirmation, information and choice window is a
 * {@link WaveWindow}; every short message goes through {@code fonctionSnackBarService}. No other dialog, popup window,
 * menu or toast is built anywhere else.
 */
public class OnePopupModelTest {

    /** What builds a popup outside the model. */
    private static final Pattern FORBIDDEN = Pattern.compile(
            "new\\s+(?:[\\w.]*\\.)?(?:Dialog|AppCompatDialog|BottomSheetDialog|PopupWindow|ListPopupWindow|PopupMenu"
                    + "|MaterialAlertDialogBuilder|AlertDialog\\.Builder|DatePickerDialog|TimePickerDialog|ProgressDialog)\\s*\\("
                    + "|extends\\s+(?:[\\w.]*\\.)?(?:DialogFragment|BottomSheetDialogFragment)\\b"
                    + "|Toast\\.makeText\\s*\\(");

    /** The model itself, and the short message's last way out (no screen, no overlay permission). */
    private static final Set<String> MODEL = Set.of("WaveWindow.java", "WindowDialogs.java", "fonctionSnackBarService.java");

    @Test
    public void theGuardSeesAPopupOutsideTheModel() {
        assertTrue(FORBIDDEN.matcher("new MaterialAlertDialogBuilder(context)").find());
        assertTrue(FORBIDDEN.matcher("new android.widget.PopupWindow(view, 10, 10)").find());
        assertTrue(FORBIDDEN.matcher("android.widget.Toast.makeText(app, R.string.x, 1)").find());
        assertTrue(FORBIDDEN.matcher("class Pick extends DialogFragment {").find());
    }

    @Test
    public void everyPopupIsAWaveWindow() throws IOException {
        final List<String> outside = new ArrayList<>();
        final Path root = Paths.get("src", "main", "java");
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path file : walk.filter(path -> path.toString().endsWith(".java")).toList()) {
                if (MODEL.contains(file.getFileName().toString())) continue;
                final String[] lines = new String(Files.readAllBytes(file), StandardCharsets.UTF_8).split("\n");
                for (int i = 0; i < lines.length; i++) {
                    final String line = lines[i].strip();
                    if (line.startsWith("*") || line.startsWith("//") || line.startsWith("/*")) continue;
                    final Matcher found = FORBIDDEN.matcher(line);
                    if (found.find()) outside.add(root.relativize(file) + ":" + (i + 1) + " " + found.group());
                }
            }
        }
        assertEquals("popups built outside WaveWindow / fonctionSnackBarService", List.of(), outside);
    }
}
