package com.project_t48.t8.res;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import javax.xml.parsers.DocumentBuilderFactory;

/**
 * The texts of strings.xml and the way the code reads them.
 *
 * <p>A placeholder mistake does not make the compilation fail: {@code getString(R.string.x, a)} for a text that
 * expects two values crashes at run time, and a text read without an argument displays « %1$s » as is. This test
 * reads the resources and the sources as files and checks:
 * <ul>
 *   <li>that the placeholders of each {@code <string>} and of each {@code <item>} of {@code <plurals>}
 *       are consistent (numbered positions as soon as there are several, without a gap, same type at
 *       each use of a position);</li>
 *   <li>that each {@code getString(R.string.x, …)} and {@code getQuantityString(R.plurals.x, n, …)} of
 *       the code gives as many arguments as the text has placeholders;</li>
 *   <li>that a text read without an argument (or from a layout) has no « % ».</li>
 * </ul>
 */
public class StringResourcesTest {

    /**
     * A format specifier: position number, flags, width, precision, conversion.
     */
    private static final Pattern SPEC = Pattern.compile("%(?:(\\d+)\\$)?([-#+ 0,(]*)(\\d+)?(?:\\.(\\d+))?([a-zA-Z%])");

    /**
     * The conversions the application's code really uses.
     */
    private static final String CONVERSIONS = "sSdfxXcbB";

    private static final Pattern RESOURCE = Pattern.compile("\\bR\\.(string|plurals)\\.(\\w+)");

    // ---------------------------------------------------------------------------------------------
    // the files
    // ---------------------------------------------------------------------------------------------

    static Path module() {
        // Gradle runs the tests in the module's folder; an IDE may run them at the root
        for (String candidate : new String[]{"src/main", "app/src/main"}) {
            final Path path = new File(candidate).toPath();
            if (Files.isDirectory(path)) return path;
        }
        throw new AssertionError("src/main introuvable depuis " + new File(".").getAbsolutePath());
    }

    /**
     * The texts of a resource file: name → list of the forms (one for a {@code <string>}, one per {@code <item>} for
     * a {@code <plurals>}).
     */
    private static Map<String, List<String>> texts(Path file, String tag) throws Exception {
        final Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file.toFile());
        final NodeList nodes = document.getElementsByTagName(tag);
        final Map<String, List<String>> texts = new TreeMap<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            final Element element = (Element) nodes.item(i);
            final List<String> forms = new ArrayList<>();
            if (tag.equals("plurals")) {
                final NodeList items = element.getElementsByTagName("item");
                for (int j = 0; j < items.getLength(); j++) forms.add(items.item(j).getTextContent());
            } else {
                forms.add(element.getTextContent());
            }
            texts.put(element.getAttribute("name"), forms);
        }
        return texts;
    }

    private static Map<String, List<String>> strings() throws Exception {
        return texts(module().resolve("res/values/strings.xml"), "string");
    }

    private static Map<String, List<String>> plurals() throws Exception {
        return texts(module().resolve("res/values/strings.xml"), "plurals");
    }

    static List<Path> files(Path root, String extension) throws IOException {
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(p -> p.toString().endsWith(extension)).sorted().toList();
        }
    }

    // ---------------------------------------------------------------------------------------------
    // the placeholders of a text
    // ---------------------------------------------------------------------------------------------

    /**
     * What the text expects: the number of arguments, or a message saying why it is inconsistent. A text without a
     * placeholder expects zero arguments; « %% » and « %n » do not count as any.
     */
    static final class Expectation {
        final int arguments;
        final String problem;
        /**
         * The type of each position (1 = first argument).
         */
        final Map<Integer, Character> types;

        Expectation(int arguments, String problem, Map<Integer, Character> types) {
            this.arguments = arguments;
            this.problem = problem;
            this.types = types;
        }
    }

    static Expectation expectation(String text) {
        final Map<Integer, Character> types = new TreeMap<>();
        boolean numbered = false;
        boolean plain = false;
        int plainCount = 0;
        int end = 0;
        final Matcher matcher = SPEC.matcher(text);
        while (matcher.find()) {
            // an isolated « % » that the pattern skipped
            final String skipped = text.substring(end, matcher.start());
            if (skipped.contains("%")) return invalid("« % » isolé dans « " + text.trim() + " »");
            end = matcher.end();

            final char conversion = matcher.group(5).charAt(0);
            if (conversion == '%' || conversion == 'n') continue;
            if (CONVERSIONS.indexOf(conversion) < 0) {
                return invalid("conversion %" + conversion + " inconnue dans « " + text.trim() + " »");
            }
            if (matcher.group(1) != null) {
                numbered = true;
                final int position = Integer.parseInt(matcher.group(1));
                final Character before = types.put(position, normal(conversion));
                if (before != null && before != normal(conversion)) {
                    return invalid("la position " + position + " est employée avec deux types dans « " + text.trim() + " »");
                }
            } else {
                plain = true;
                plainCount++;
                types.put(plainCount, normal(conversion));
            }
        }
        if (text.substring(end).contains("%")) return invalid("« % » isolé dans « " + text.trim() + " »");

        if (numbered && plain) return invalid("positions numérotées et non numérotées mêlées dans « " + text.trim() + " »");
        if (plainCount > 1) return invalid("plusieurs placeholders sans position dans « " + text.trim() + " » : numérotez-les (%1$s, %2$d)");
        for (int position = 1; position <= types.size(); position++) {
            if (!types.containsKey(position)) {
                return invalid("la position " + position + " manque dans « " + text.trim() + " »");
            }
        }
        return new Expectation(types.size(), null, types);
    }

    private static Expectation invalid(String problem) {
        return new Expectation(0, problem, new TreeMap<>());
    }

    /**
     * The type of a placeholder, without the case or the nuance: s and S, d and x are equal for consistency.
     */
    private static char normal(char conversion) {
        return switch (conversion) {
            case 's', 'S', 'b', 'B' -> 's';
            case 'd', 'x', 'X' -> 'd';
            default -> conversion;
        };
    }

    // ---------------------------------------------------------------------------------------------
    // the Java code: without comments or string contents
    // ---------------------------------------------------------------------------------------------

    /**
     * The source in which each comment and each string or character content is replaced by spaces (line breaks stay):
     * the positions do not move, and an « R.string.x » in a comment, a comma in a text no longer count.
     */
    static String masked(String source) {
        final StringBuilder out = new StringBuilder(source.length());
        final int n = source.length();
        int i = 0;
        while (i < n) {
            final char c = source.charAt(i);
            if (c == '/' && i + 1 < n && source.charAt(i + 1) == '/') {
                while (i < n && source.charAt(i) != '\n') {
                    out.append(' ');
                    i++;
                }
            } else if (c == '/' && i + 1 < n && source.charAt(i + 1) == '*') {
                out.append("  ");
                i += 2;
                while (i < n && !(source.charAt(i) == '*' && i + 1 < n && source.charAt(i + 1) == '/')) {
                    out.append(source.charAt(i) == '\n' ? '\n' : ' ');
                    i++;
                }
                if (i < n) {
                    out.append("  ");
                    i += 2;
                }
            } else if (c == '"' || c == '\'') {
                out.append(c);
                i++;
                while (i < n && source.charAt(i) != c) {
                    if (source.charAt(i) == '\\' && i + 1 < n) {
                        out.append("  ");
                        i += 2;
                    } else {
                        out.append(source.charAt(i) == '\n' ? '\n' : ' ');
                        i++;
                    }
                }
                if (i < n) {
                    out.append(c);
                    i++;
                }
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    /**
     * The number of arguments after the first one, in the call that contains {@code from}. {@code from} is the end of
     * « R.string.x »: the first-level commas are counted up to the closing parenthesis. Returns -1 if the call does
     * not close.
     */
    static int commasAfter(String masked, int from) {
        int depth = 0;
        int commas = 0;
        for (int i = from; i < masked.length(); i++) {
            final char c = masked.charAt(i);
            if (c == '(' || c == '[' || c == '{') depth++;
            else if (c == ')' || c == ']' || c == '}') {
                if (depth == 0) return commas;
                depth--;
            } else if (c == ',' && depth == 0) commas++;
        }
        return -1;
    }

    /**
     * The name of the method of which {@code R.x.y} is the first argument, or {@code null} if it is something else (a
     * following argument, an array, an assignment…). An alternative of a ternary ({@code getString(ok ? R.string.a :
     * R.string.b, n)}) counts as the first argument.
     */
    static String methodOf(String masked, int resourceStart) {
        int depth = 0;
        for (int i = resourceStart - 1; i >= 0; i--) {
            final char c = masked.charAt(i);
            if (c == ')' || c == ']' || c == '}') {
                depth++;
            } else if (c == '(' || c == '[' || c == '{') {
                if (depth == 0) {
                    if (c != '(') return null;
                    int j = i - 1;
                    while (j >= 0 && Character.isWhitespace(masked.charAt(j))) j--;
                    final int end = j + 1;
                    while (j >= 0 && Character.isJavaIdentifierPart(masked.charAt(j))) j--;
                    return end > j + 1 ? masked.substring(j + 1, end) : null;
                }
                depth--;
            } else if (depth == 0 && (c == ',' || c == ';')) {
                return null;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------------------------------------
    // the tests
    // ---------------------------------------------------------------------------------------------

    @Test
    public void lesPlaceholdersDesTextesSontCoherents() throws Exception {
        final List<String> problems = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : strings().entrySet()) {
            final Expectation expectation = expectation(entry.getValue().get(0));
            if (expectation.problem != null) problems.add("string " + entry.getKey() + " : " + expectation.problem);
        }
        // a <plurals>: each form is consistent, and a same position keeps the same type from one form to another
        for (Map.Entry<String, List<String>> entry : plurals().entrySet()) {
            final Map<Integer, Character> seen = new TreeMap<>();
            for (String form : entry.getValue()) {
                final Expectation expectation = expectation(form);
                if (expectation.problem != null) {
                    problems.add("plurals " + entry.getKey() + " : " + expectation.problem);
                    continue;
                }
                for (Map.Entry<Integer, Character> type : expectation.types.entrySet()) {
                    final Character before = seen.put(type.getKey(), type.getValue());
                    if (before != null && before != type.getValue()) {
                        problems.add("plurals " + entry.getKey() + " : la position " + type.getKey()
                                + " change de type d'une forme à l'autre");
                    }
                }
            }
        }
        assertTrue(String.join("\n", problems), problems.isEmpty());
    }

    @Test
    public void chaqueAppelDonneLesArgumentsQueLeTexteAttend() throws Exception {
        final Map<String, List<String>> strings = strings();
        final Map<String, List<String>> plurals = plurals();
        final List<String> problems = new ArrayList<>();
        int checked = 0;

        for (Path file : files(module().resolve("java"), ".java")) {
            final String masked = masked(Files.readString(file, StandardCharsets.UTF_8));
            final Matcher matcher = RESOURCE.matcher(masked);
            while (matcher.find()) {
                final boolean isPlural = matcher.group(1).equals("plurals");
                final String name = matcher.group(2);
                final Map<String, List<String>> known = isPlural ? plurals : strings;
                final List<String> forms = known.get(name);
                // the compiler already says that a resource is missing; here only the formats are looked at
                if (forms == null) continue;

                final String where = file.getFileName() + " : R." + matcher.group(1) + "." + name;
                final String method = methodOf(masked, matcher.start());
                // Resources.getString / getQuantityString, and the two methods of StringSource that carry them
                final boolean formatted = isPlural
                        ? "getQuantityString".equals(method) || "quantity".equals(method)
                        : "getString".equals(method) || "string".equals(method);
                int expected = 0;
                for (String form : forms) expected = Math.max(expected, expectation(form).arguments);

                if (formatted) {
                    final int commas = commasAfter(masked, matcher.end());
                    // getString(id, a, b): two commas, two arguments; getQuantityString(id, n, a): the quantity is
                    // not an argument of the text
                    final int given = isPlural ? commas - 1 : commas;
                    if (commas < 0 || given != expected) {
                        problems.add(where + " : " + given + " argument(s) donné(s), " + expected + " attendu(s)");
                    }
                    checked++;
                } else if (isPlural) {
                    problems.add(where + " : un <plurals> ne se lit que par getQuantityString");
                } else if (expected > 0 || forms.get(0).contains("%")) {
                    problems.add(where + " : texte à placeholders lu sans getString(id, arguments)");
                }
            }
        }
        assertTrue(String.join("\n", problems), problems.isEmpty());
        assertTrue("aucun appel formaté trouvé : le test ne lit plus rien", checked > 0);
    }

    @Test
    public void lesLayoutsNeLisentPasDeTexteAPlaceholders() throws Exception {
        final Map<String, List<String>> strings = strings();
        final Pattern reference = Pattern.compile("@string/(\\w+)");
        final List<String> problems = new ArrayList<>();
        final List<Path> files = new ArrayList<>(files(module().resolve("res"), ".xml"));
        files.add(module().resolve("AndroidManifest.xml"));
        for (Path file : files) {
            if (file.endsWith("values/strings.xml")) continue;
            final Matcher matcher = reference.matcher(Files.readString(file, StandardCharsets.UTF_8));
            while (matcher.find()) {
                final List<String> forms = strings.get(matcher.group(1));
                if (forms != null && forms.get(0).contains("%")) {
                    problems.add(file.getFileName() + " : @string/" + matcher.group(1)
                            + " a des placeholders et un fichier XML ne peut pas les remplir");
                }
            }
        }
        assertTrue(String.join("\n", problems), problems.isEmpty());
    }

    // ---------------------------------------------------------------------------------------------
    // the checker itself: a test that cannot fail protects from nothing
    // ---------------------------------------------------------------------------------------------

    @Test
    public void unTexteSansPlaceholderAttendZeroArgument() {
        assertEquals(0, expectation("Fermer la fenêtre .").arguments);
        assertEquals(0, expectation("100 %% sûr").arguments);
        assertEquals(0, expectation("ligne%nsuivante").arguments);
    }

    @Test
    public void lesPositionsSontComptees() {
        assertEquals(2, expectation("%1$s : %2$d").arguments);
        assertEquals(1, expectation("%1$s puis encore %1$s").arguments);
        assertEquals(1, expectation("%d média non envoyé").arguments);
        assertEquals(2, expectation("%2$s avant %1$s").arguments);
    }

    @Test
    public void lesIncoherencesSontDetectees() {
        assertTrue(expectation("%s et %s").problem != null);
        assertTrue(expectation("%1$s et %d").problem != null);
        assertTrue(expectation("%2$s sans la première").problem != null);
        assertTrue(expectation("%1$s puis %1$d").problem != null);
        assertTrue(expectation("remise de 50 % aujourd'hui").problem != null);
        assertTrue(expectation("%1$q").problem != null);
        assertFalse(expectation("%1$s").problem != null);
    }

    @Test
    public void lesCommentairesEtLesChainesNeCompterontPas() {
        final String source = "a(R.string.x, \"un, deux\", /* R.string.y, */ f(1, 2)); // R.string.z";
        final String masked = masked(source);
        final Matcher matcher = RESOURCE.matcher(masked);
        assertTrue(matcher.find());
        assertEquals("x", matcher.group(2));
        // the only first-level call counts two arguments after the first
        assertEquals(2, commasAfter(masked, matcher.end()));
        assertFalse(matcher.find());
        assertEquals("a", methodOf(masked, masked.indexOf("R.string.x")));
    }

    @Test
    public void lesDeuxAlternativesDUnTernaireSontLePremierArgument() {
        final String masked = masked("a.getString(ok ? R.string.x : R.string.y, f(1, 2), 3)");
        final Matcher matcher = RESOURCE.matcher(masked);
        assertTrue(matcher.find());
        assertEquals("getString", methodOf(masked, matcher.start()));
        assertEquals(2, commasAfter(masked, matcher.end()));
        assertTrue(matcher.find());
        assertEquals("getString", methodOf(masked, matcher.start()));
        assertEquals(2, commasAfter(masked, matcher.end()));
    }

    @Test
    public void unElementDeTableauNEstPasUnAppel() {
        final String masked = masked("int[] a = {R.string.x, R.string.y};");
        final Matcher matcher = RESOURCE.matcher(masked);
        assertTrue(matcher.find());
        assertEquals(null, methodOf(masked, matcher.start()));
        assertTrue(matcher.find());
        assertEquals(null, methodOf(masked, matcher.start()));
    }

    @Test
    public void unArgumentSuivantNEstPasUnAppelFormate() {
        final String masked = masked("popupInfo(R.string.a, R.string.b, true)");
        final Matcher matcher = RESOURCE.matcher(masked);
        assertTrue(matcher.find());
        assertEquals("popupInfo", methodOf(masked, matcher.start()));
        assertTrue(matcher.find());
        assertEquals(null, methodOf(masked, matcher.start()));
    }
}
