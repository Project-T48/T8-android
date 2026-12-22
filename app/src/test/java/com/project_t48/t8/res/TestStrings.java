package com.project_t48.t8.res;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.StringSource;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import javax.xml.parsers.DocumentBuilderFactory;

/**
 * The texts of {@code res/values/strings.xml} for a test on the JVM, which has neither {@code Resources} nor a
 * device: a {@link StringSource} that reads the file as is and returns the sentences in French.
 *
 * <p>A resource's text is the one {@code aapt2} compiles: blanks are reduced to a single one and those at both ends
 * removed (except between quotes), and the escapes {@code \n}, {@code \'}, {@code \"}, {@code \@}, {@code \\} and
 * {@code \}{@code uXXXX} are resolved. The identifier numbers come from the application's {@code R} class, by
 * reflection: a test that writes {@code texts.string(R.string.x)} therefore reads line {@code x} of the file, like
 * the device.
 *
 * <p>The plural is that of French: zero and one take the singular.
 */
public final class TestStrings implements StringSource {

    private final Map<String, String> strings = new HashMap<>();
    private final Map<String, Map<String, String>> plurals = new HashMap<>();
    private final Map<Integer, String> stringNames = new HashMap<>();
    private final Map<Integer, String> pluralNames = new HashMap<>();

    /**
     * Reads the module's {@code strings.xml} and the {@code R} class.
     */
    @NonNull
    public static TestStrings french() {
        try {
            final TestStrings texts = new TestStrings();
            final Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    .parse(StringResourcesTest.module().resolve("res/values/strings.xml").toFile());
            final NodeList strings = document.getElementsByTagName("string");
            for (int i = 0; i < strings.getLength(); i++) {
                final Element element = (Element) strings.item(i);
                texts.strings.put(element.getAttribute("name"), compile(element.getTextContent()));
            }
            final NodeList plurals = document.getElementsByTagName("plurals");
            for (int i = 0; i < plurals.getLength(); i++) {
                final Element element = (Element) plurals.item(i);
                final Map<String, String> forms = new HashMap<>();
                final NodeList items = element.getElementsByTagName("item");
                for (int j = 0; j < items.getLength(); j++) {
                    final Element item = (Element) items.item(j);
                    forms.put(item.getAttribute("quantity"), compile(item.getTextContent()));
                }
                texts.plurals.put(element.getAttribute("name"), forms);
            }
            names(R.string.class, texts.stringNames);
            names(R.plurals.class, texts.pluralNames);
            return texts;
        } catch (Exception e) {
            throw new AssertionError("strings.xml illisible : " + e, e);
        }
    }

    private static void names(Class<?> type, Map<Integer, String> into) throws IllegalAccessException {
        for (Field field : type.getFields()) {
            if (Modifier.isStatic(field.getModifiers()) && field.getType() == int.class) {
                into.put(field.getInt(null), field.getName());
            }
        }
    }

    @NonNull
    @Override
    public String string(int id, @NonNull Object... args) {
        final String name = stringNames.get(id);
        if (name == null) throw new AssertionError("R.string inconnu : " + id);
        final String text = strings.get(name);
        if (text == null) throw new AssertionError("string absente de strings.xml : " + name);
        return String.format(Locale.FRANCE, text, args);
    }

    @NonNull
    @Override
    public String quantity(int id, int quantity, @NonNull Object... args) {
        final String name = pluralNames.get(id);
        if (name == null) throw new AssertionError("R.plurals inconnu : " + id);
        final Map<String, String> forms = plurals.get(name);
        if (forms == null) throw new AssertionError("plurals absent de strings.xml : " + name);
        // French: 0 and 1 in the singular, all the rest in the plural
        final String form = forms.get(quantity == 0 || quantity == 1 ? "one" : "other");
        if (form == null) throw new AssertionError("forme manquante pour " + name + " et " + quantity);
        return String.format(Locale.FRANCE, form, args);
    }

    /**
     * The text as {@code aapt2} compiles it.
     */
    static String compile(String raw) {
        final StringBuilder out = new StringBuilder();
        boolean quoted = false;
        boolean pendingSpace = false;
        for (int i = 0; i < raw.length(); i++) {
            final char c = raw.charAt(i);
            if (c == '\\' && i + 1 < raw.length()) {
                final char next = raw.charAt(++i);
                if (pendingSpace) out.append(' ');
                pendingSpace = false;
                switch (next) {
                    case 'n' -> out.append('\n');
                    case 't' -> out.append('\t');
                    case 'u' -> {
                        out.append((char) Integer.parseInt(raw.substring(i + 1, i + 5), 16));
                        i += 4;
                    }
                    default -> out.append(next);
                }
            } else if (c == '"') {
                quoted = !quoted;
            } else if (!quoted && Character.isWhitespace(c)) {
                if (out.length() > 0) pendingSpace = true;
            } else {
                if (pendingSpace) out.append(' ');
                pendingSpace = false;
                out.append(c);
            }
        }
        return out.toString();
    }
}
