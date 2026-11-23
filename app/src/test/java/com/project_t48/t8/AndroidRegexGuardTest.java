package com.project_t48.t8;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Permanent guard: every regular expression written in the app compiles on Android too (the same guard as T7's
 * {@code androidRegexGuardTest}).
 *
 * <p>Android compiles {@code java.util.regex} patterns with ICU, stricter than the JDK: a literal brace left unescaped
 * is accepted by the JVM and refused on the phone with a {@code PatternSyntaxException}. In a {@code static final} field
 * the refusal becomes an {@code ExceptionInInitializerError}, an {@code Error} that kills the app (T8 0.4.2-beta79,
 * {@code meshDocument.HEADER}, 2026-11-23, right after the first login that worked). A green suite on the JVM cannot see
 * it, hence this reading of the sources: every literal given to {@code Pattern.compile}, {@code matches},
 * {@code replaceAll}, {@code replaceFirst} or {@code split} escapes its braces, except a quantifier ({@code {16}},
 * {@code {1,40}}) and a property ({@code \p{L}}).
 *
 * <p>A pattern held in a named constant and passed by name is not read: write the literal in the call.
 */
public class AndroidRegexGuardTest {

    /** A call that takes a regular expression, followed by one literal or several joined with {@code +}. */
    private static final Pattern CALL = Pattern.compile(
            "(?:Pattern\\.compile|Pattern\\.matches|\\.matches|\\.replaceAll|\\.replaceFirst|\\.split)\\(\\s*"
                    + "(\"(?:[^\"\\\\\\n]|\\\\.)*\"(?:\\s*\\+\\s*\"(?:[^\"\\\\\\n]|\\\\.)*\")*)");
    private static final Pattern LITERAL = Pattern.compile("\"((?:[^\"\\\\\\n]|\\\\.)*)\"");
    private static final Pattern QUANTIFIER = Pattern.compile("\\{\\d+(?:,\\d*)?\\}");

    @Test
    public void theCheckerSeesWhatAndroidRefuses() {
        // the pattern that killed T8 0.4.2-beta79 on the phone
        assertNotNull(problem("\\{\"alg\":\"([A-Za-z0-9]+)\",\"typ\":\"([a-z.]+)\",\"kid\":\"([a-z2-7]{16})\"}"));
        assertNotNull(problem("a{b"));
        assertNotNull(problem("[^,}]"));
        assertNull(problem("\\{\"kid\":\"([a-z2-7]{16})\"\\}"));
        assertNull(problem("[A-Za-z0-9_]{1,40}"));
        assertNull(problem("[0-9]{1,}"));
        assertNull(problem("([\\p{L}\\p{N}_-]+)(\\s|$)"));
        assertNull(problem("\\Q{}\\E"));
    }

    @Test
    public void theSourcesAreRead() throws IOException {
        // the guard reads something: the scrubber of the problem reports is found, joined literals included
        assertTrue(patterns().stream().anyMatch(found -> found.regex().contains("apikey")));
    }

    @Test
    public void everyPatternOfTheAppCompilesOnAndroid() throws IOException {
        final List<String> refused = new ArrayList<>();
        for (Found found : patterns()) {
            final String why = problem(found.regex());
            if (why != null) refused.add(found.where() + " : " + why + " — " + found.regex());
        }
        assertEquals("patterns Android would refuse:\n" + String.join("\n", refused), List.of(), refused);
    }

    /** A regular expression found in the sources, and where. */
    record Found(String where, String regex) {
    }

    /** Why Android would refuse this pattern for its braces, {@code null} when they are all right. */
    static String problem(String regex) {
        for (int i = 0; i < regex.length(); i++) {
            final char c = regex.charAt(i);
            if (c == '\\') {
                if (regex.startsWith("Q", i + 1)) {
                    final int end = regex.indexOf("\\E", i + 2);
                    if (end < 0) return null;
                    i = end + 1;
                } else if (i + 2 < regex.length() && "pPxN".indexOf(regex.charAt(i + 1)) >= 0
                        && regex.charAt(i + 2) == '{') {
                    final int close = regex.indexOf('}', i + 3);
                    if (close < 0) return "unclosed property at index " + i;
                    i = close;
                } else {
                    // the escaped character, a brace included
                    i++;
                }
            } else if (c == '{') {
                final Matcher quantifier = QUANTIFIER.matcher(regex).region(i, regex.length());
                if (!quantifier.lookingAt()) return "unescaped '{' at index " + i + ", refused by Android's ICU";
                i = quantifier.end() - 1;
            } else if (c == '}') {
                return "unescaped '}' at index " + i + ", refused by Android's ICU";
            }
        }
        return null;
    }

    /** Every regular expression written as a literal in the app's sources. */
    static List<Found> patterns() throws IOException {
        final Path root = Paths.get("src", "main", "java");
        final List<Found> found = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root)) {
            final List<Path> files = walk.filter(path -> path.toString().endsWith(".java")).toList();
            for (Path file : files) {
                final String source = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                final Matcher call = CALL.matcher(source);
                while (call.find()) {
                    final StringBuilder regex = new StringBuilder();
                    final Matcher literal = LITERAL.matcher(call.group(1));
                    while (literal.find()) regex.append(unescape(literal.group(1)));
                    final long line = 1 + source.substring(0, call.start()).chars().filter(ch -> ch == '\n').count();
                    found.add(new Found(root.relativize(file) + ":" + line, regex.toString()));
                }
            }
        }
        return found;
    }

    /** The text of a Java string literal, its escapes read. */
    static String unescape(String body) {
        final StringBuilder out = new StringBuilder();
        for (int i = 0; i < body.length(); i++) {
            final char c = body.charAt(i);
            if (c != '\\' || i + 1 == body.length()) {
                out.append(c);
                continue;
            }
            final char next = body.charAt(++i);
            switch (next) {
                case 'n' -> out.append('\n');
                case 't' -> out.append('\t');
                case 'r' -> out.append('\r');
                case 'b' -> out.append('\b');
                case 'f' -> out.append('\f');
                case 's' -> out.append(' ');
                case 'u' -> {
                    out.append((char) Integer.parseInt(body.substring(i + 1, i + 5), 16));
                    i += 4;
                }
                default -> out.append(next);
            }
        }
        return out.toString();
    }
}
