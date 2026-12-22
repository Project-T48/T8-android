package com.project_t48.t8.res;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resource arrays no longer serve as pseudo-formats: a sentence is a named {@code <string>}, with its positions, or a
 * {@code <plurals>}.
 *
 * <p>Reading {@code getStringArray(R.array.x)[5]} makes the array's order a contract that nothing checks: inserting a
 * line shifts all the displays, without a compilation error, and the text cannot be translated. An array stays
 * legitimate for a list of choices (a {@code Spinner}); this test only refuses reading an element by an index written
 * in the code (RS-40).
 */
public class ResourceArraysTest {

    private static final Pattern ARRAY_BY_INDEX = Pattern.compile("\\bget(?:String|Text)Array\\s*\\([^;]*?\\)\\s*\\[");

    @Test
    public void aucunTableauNEstLuParUnIndexEcritEnDur() throws Exception {
        final List<String> problems = new ArrayList<>();
        for (Path file : StringResourcesTest.files(StringResourcesTest.module().resolve("java"), ".java")) {
            final String masked = StringResourcesTest.masked(Files.readString(file, StandardCharsets.UTF_8));
            final Matcher matcher = ARRAY_BY_INDEX.matcher(masked);
            while (matcher.find()) {
                final int line = masked.substring(0, matcher.start()).split("\n", -1).length;
                problems.add(file.getFileName() + ":" + line + " lit un tableau de ressources par index");
            }
        }
        assertTrue("Une chaîne nommée remplace la lecture par index (RS-40) :\n" + String.join("\n", problems),
                problems.isEmpty());
    }

    @Test
    public void leDetecteurVoitUneLectureParIndex() {
        final Pattern pattern = ARRAY_BY_INDEX;
        assertTrue(pattern.matcher("x.getResources().getStringArray(R.array.a)[3]").find());
        assertTrue(pattern.matcher("ctx.getResources().getTextArray(R.array.a) [ 0 ]").find());
        assertTrue(!pattern.matcher("final String[] labels = res.getStringArray(R.array.a);").find());
    }
}
