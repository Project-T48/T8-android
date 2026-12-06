package com.project_t48.t8.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.BuildConfig;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Owner, 2026-12-06: « une activité qui liste les dépendances de T8 avec leur version, copyright si disponible ». */
public class DependenciesTest {

    @Test
    public void theVersionsWrittenByGradleAreRead() {
        final Map<String, String> versions = Dependencies.versions("t7=1.21.0; okhttp = 5.5.1;broken;=x;y=;glide=5.0.9");
        assertEquals(Map.of("t7", "1.21.0", "okhttp", "5.5.1", "glide", "5.0.9"), versions);
        assertTrue(Dependencies.versions(null).isEmpty());
    }

    @Test
    public void aLibraryTheBuildDidNotNameHasNoVersionRatherThanAnInventedOne() {
        final List<Dependencies.Shown> shown = Dependencies.shown("t7=1.21.0");
        assertEquals(Dependencies.ALL.size(), shown.size());
        assertEquals("1.21.0", shown.get(0).version());
        assertNull(shown.get(1).version());
    }

    /** Every library of the screen has its version in this build, and every version written has its library. */
    @Test
    public void theBuildGivesEveryVersionAndNothingElse() {
        final Map<String, String> versions = Dependencies.versions(BuildConfig.DEPENDENCY_VERSIONS);
        final Set<String> keys = new HashSet<>();
        for (Dependencies.Dependency dependency : Dependencies.ALL) {
            assertTrue("one card per library: " + dependency.key(), keys.add(dependency.key()));
            assertNotNull("no version for " + dependency.key(), versions.get(dependency.key()));
        }
        assertEquals(keys, versions.keySet());
    }

    /** The coordinates on the cards are the ones the build file declares. */
    @Test
    public void everyCoordinateIsDeclaredInTheBuildFile() throws Exception {
        Path build = Path.of("build.gradle");
        if (!Files.exists(build)) build = Path.of("app", "build.gradle");
        final String declared = new String(Files.readAllBytes(build), StandardCharsets.UTF_8);
        for (Dependencies.Dependency dependency : Dependencies.ALL) {
            final String coordinates = dependency.coordinates().replace(", …", "");
            assertTrue(coordinates + " is not in app/build.gradle", declared.contains("\"" + coordinates + ":")
                    || declared.contains("(\"" + coordinates + ":"));
        }
    }
}
