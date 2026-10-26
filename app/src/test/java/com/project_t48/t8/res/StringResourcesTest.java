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
 * Les textes de strings.xml et la façon dont le code les lit.
 *
 * <p>Une faute de placeholder ne fait pas échouer la compilation : {@code getString(R.string.x, a)}
 * pour un texte qui attend deux valeurs plante à l'exécution, et un texte lu sans argument affiche
 * « %1$s » tel quel. Ce test lit les ressources et les sources comme des fichiers et vérifie :
 * <ul>
 *   <li>que les placeholders de chaque {@code <string>} et de chaque {@code <item>} de
 *       {@code <plurals>} sont cohérents (positions numérotées dès qu'il y en a plusieurs, sans trou,
 *       même type à chaque emploi d'une position) ;</li>
 *   <li>que chaque {@code getString(R.string.x, …)} et {@code getQuantityString(R.plurals.x, n, …)} du
 *       code donne autant d'arguments que le texte a de placeholders ;</li>
 *   <li>qu'un texte lu sans argument (ou depuis un layout) n'a aucun « % ».</li>
 * </ul>
 */
public class StringResourcesTest {

    /**
     * Un spécificateur de format : numéro de position, drapeaux, largeur, précision, conversion.
     */
    private static final Pattern SPEC = Pattern.compile("%(?:(\\d+)\\$)?([-#+ 0,(]*)(\\d+)?(?:\\.(\\d+))?([a-zA-Z%])");

    /**
     * Les conversions que le code de l'application emploie vraiment.
     */
    private static final String CONVERSIONS = "sSdfxXcbB";

    private static final Pattern RESOURCE = Pattern.compile("\\bR\\.(string|plurals)\\.(\\w+)");

    // ---------------------------------------------------------------------------------------------
    // les fichiers
    // ---------------------------------------------------------------------------------------------

    static Path module() {
        // Gradle lance les tests dans le dossier du module ; un IDE peut les lancer à la racine
        for (String candidate : new String[]{"src/main", "app/src/main"}) {
            final Path path = new File(candidate).toPath();
            if (Files.isDirectory(path)) return path;
        }
        throw new AssertionError("src/main introuvable depuis " + new File(".").getAbsolutePath());
    }

    /**
     * Les textes d'un fichier de ressources : nom → liste des formes (une pour un {@code <string>}, une
     * par {@code <item>} pour un {@code <plurals>}).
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
    // les placeholders d'un texte
    // ---------------------------------------------------------------------------------------------

    /**
     * Ce que le texte attend : le nombre d'arguments, ou un message qui dit pourquoi il est incohérent.
     * Un texte sans placeholder attend zéro argument ; « %% » et « %n » n'en comptent pas.
     */
    static final class Expectation {
        final int arguments;
        final String problem;
        /**
         * Le type de chaque position (1 = premier argument).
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
            // un « % » isolé que le motif a sauté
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
     * Le type d'un placeholder, sans la casse ni la nuance : s et S, d et x se valent pour la cohérence.
     */
    private static char normal(char conversion) {
        return switch (conversion) {
            case 's', 'S', 'b', 'B' -> 's';
            case 'd', 'x', 'X' -> 'd';
            default -> conversion;
        };
    }

    // ---------------------------------------------------------------------------------------------
    // le code Java : sans commentaires ni contenu de chaîne
    // ---------------------------------------------------------------------------------------------

    /**
     * La source où chaque commentaire et chaque contenu de chaîne ou de caractère est remplacé par des
     * espaces (les sauts de ligne restent) : les positions ne bougent pas, et un « R.string.x » dans un
     * commentaire, une virgule dans un texte ne comptent plus.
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
     * Le nombre d'arguments à la suite du premier, dans l'appel qui contient {@code from}. {@code from} est
     * la fin de « R.string.x » : on compte les virgules de premier niveau jusqu'à la parenthèse fermante.
     * Rend -1 si l'appel ne se referme pas.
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
     * Le nom de la méthode dont {@code R.x.y} est le premier argument, ou {@code null} si c'est autre chose
     * (un argument suivant, un tableau, une affectation…). Une alternative d'un ternaire
     * ({@code getString(ok ? R.string.a : R.string.b, n)}) compte comme le premier argument.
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
    // les tests
    // ---------------------------------------------------------------------------------------------

    @Test
    public void lesPlaceholdersDesTextesSontCoherents() throws Exception {
        final List<String> problems = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : strings().entrySet()) {
            final Expectation expectation = expectation(entry.getValue().get(0));
            if (expectation.problem != null) problems.add("string " + entry.getKey() + " : " + expectation.problem);
        }
        // un <plurals> : chaque forme est cohérente, et une même position garde le même type d'une forme à l'autre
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
                // le compilateur dit déjà qu'une ressource manque ; ici on ne regarde que les formats
                if (forms == null) continue;

                final String where = file.getFileName() + " : R." + matcher.group(1) + "." + name;
                final String method = methodOf(masked, matcher.start());
                // Resources.getString / getQuantityString, et les deux méthodes de StringSource qui les portent
                final boolean formatted = isPlural
                        ? "getQuantityString".equals(method) || "quantity".equals(method)
                        : "getString".equals(method) || "string".equals(method);
                int expected = 0;
                for (String form : forms) expected = Math.max(expected, expectation(form).arguments);

                if (formatted) {
                    final int commas = commasAfter(masked, matcher.end());
                    // getString(id, a, b) : deux virgules, deux arguments ; getQuantityString(id, n, a) : la
                    // quantité n'est pas un argument du texte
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
    // le vérificateur lui-même : un test qui ne peut pas échouer ne protège de rien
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
        // le seul appel de premier niveau compte deux arguments après le premier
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
