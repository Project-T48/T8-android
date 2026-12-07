package com.project_t48.t8.shell;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Bug of 2026-12-06 (owner): « en mode plein écran les contenus header ne possède pas de margin visible ». Since Android
 * 15 every window goes under the status bar; thirteen screens never kept their title away from it. Every screen is now
 * kept away from the bars: by {@code activityBase}, or by itself when it says it draws behind them.
 */
public class SystemBarsCoverageTest {

    /** Activities that do not extend activityBase on purpose. */
    private static final Set<String> OUTSIDE_BASE = Set.of(
            "activityBase.java",
            // translucent, no content of its own: it only asks Android for a permission
            "activityPermission.java",
            // no window at all: it opens the bubble from the notification and ends at once (2026-12-07)
            "activityShowBubble.java",
            // never started (not in the manifest): a holder of dialog helpers
            "fonctionT8Dialog.java");

    private static final Pattern ACTIVITY = Pattern.compile(
            "extends\\s+(AppCompatActivity|ComponentActivity|FragmentActivity|Activity)\\b");
    private static final Pattern DRAWS_BEHIND = Pattern.compile(
            "boolean\\s+drawsBehindSystemBars\\(\\)\\s*\\{[^}]*return\\s+true\\s*;", Pattern.DOTALL);

    private static Map<String, String> sources() throws Exception {
        Path java = null;
        for (String candidate : new String[]{"src/main/java", "app/src/main/java"}) {
            if (new File(candidate).isDirectory()) java = new File(candidate).toPath();
        }
        final Map<String, String> sources = new LinkedHashMap<>();
        try (Stream<Path> walk = Files.walk(java)) {
            for (Path file : (Iterable<Path>) walk.filter(p -> p.toString().endsWith(".java"))::iterator) {
                sources.put(file.getFileName().toString(),
                        new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
            }
        }
        return sources;
    }

    @Test
    public void toutEcranPasseParActivityBase() throws Exception {
        final List<String> outside = new ArrayList<>();
        for (Map.Entry<String, String> source : sources().entrySet()) {
            if (OUTSIDE_BASE.contains(source.getKey())) continue;
            if (ACTIVITY.matcher(source.getValue()).find()) outside.add(source.getKey());
        }
        assertTrue("écrans hors d'activityBase, sans écart des barres : " + outside, outside.isEmpty());
    }

    @Test
    public void activityBaseEcarteLaRacineDesAutresEcrans() throws Exception {
        final String base = sources().get("activityBase.java");
        final int hook = base.indexOf("public void onContentChanged()");
        assertTrue("activityBase.onContentChanged", hook > 0);
        final String body = base.substring(hook, base.indexOf("\n    }\n", hook));
        assertTrue(body.contains("if (drawsBehindSystemBars()) return;"));
        assertTrue(body.contains("SystemBars.padContent(root, root);"));
        // every screen goes edge to edge, not only those that keep themselves away from the bars
        final int create = base.indexOf("protected void onCreate(");
        final String onCreate = base.substring(create, base.indexOf("\n    }\n", create));
        assertTrue(onCreate.contains("SystemBars.enable(this);"));
        assertTrue("sans condition", !onCreate.contains("if (drawsBehindSystemBars()) SystemBars.enable"));
    }

    @Test
    public void unEcranQuiDessineSousLesBarresSEnEcarteLuiMeme() throws Exception {
        final List<String> bare = new ArrayList<>();
        for (Map.Entry<String, String> source : sources().entrySet()) {
            if (!DRAWS_BEHIND.matcher(source.getValue()).find()) continue;
            if (!source.getValue().contains("SystemBars.padContent(")) bare.add(source.getKey());
        }
        assertTrue("écrans sous les barres sans SystemBars.padContent : " + bare, bare.isEmpty());
    }
}
