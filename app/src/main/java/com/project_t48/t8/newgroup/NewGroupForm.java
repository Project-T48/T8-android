package com.project_t48.t8.newgroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelGroup;

import java.time.Clock;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the user has entered to create a group: name, description, labels and type. Reading the labels, checking the
 * mandatory fields and building the {@link modelGroup} lived in the fragment's confirm click; they are done here, on
 * strings, without a view or a device.
 *
 * <p>The group takes its date when it is built, that is on confirmation: the date frozen when the screen was
 * displayed could put the group's date several hours behind.
 */
public final class NewGroupForm {

    /**
     * The mandatory fields, in the order in which the screen presents them.
     */
    public enum Field {
        NAME, DESCRIPTION, TAGS
    }

    /**
     * A label: letters (accents included), digits, hyphen and underscore, ended by a blank or by the end of the
     * input. Group 2 is empty when it is the end of the input.
     */
    private static final Pattern TAG = Pattern.compile("([\\p{L}\\p{N}_-]+)(\\s|$)");

    @NonNull
    private final String name;
    @NonNull
    private final String description;
    @NonNull
    private final List<String> tags;
    @NonNull
    private final enumTypeGroup type;

    private NewGroupForm(@NonNull String name, @NonNull String description, @NonNull List<String> tags,
                         @NonNull enumTypeGroup type) {
        this.name = name;
        this.description = description;
        this.tags = tags;
        this.type = type;
    }

    /**
     * Reads the fields as the user entered them: the name and the description are trimmed, and the last label counts
     * even if no blank follows it.
     *
     * @param type the type chosen in the list; without a choice, a public group
     */
    @NonNull
    public static NewGroupForm read(@Nullable CharSequence name, @Nullable CharSequence description,
                                    @Nullable CharSequence tags, @Nullable enumTypeGroup type) {
        return new NewGroupForm(trimmed(name), trimmed(description), parseTags(String.valueOf(tags == null ? "" : tags), true),
                type != null ? type : enumTypeGroup.Public);
    }

    @NonNull
    private static String trimmed(@Nullable CharSequence text) {
        return text == null ? "" : text.toString().trim();
    }

    /**
     * The labels entered, without duplicates and in order. Without {@code includeLast}, the last one is only taken if
     * a blank ends it (it is still being typed, as for the preview in chips); on confirmation, it counts too.
     */
    @NonNull
    public static ArrayList<String> parseTags(@NonNull String text, boolean includeLast) {
        final Set<String> found = new LinkedHashSet<>();
        final Matcher matcher = TAG.matcher(text);
        while (matcher.find()) {
            if (includeLast || !matcher.group(2).isEmpty()) found.add(matcher.group(1));
        }
        return new ArrayList<>(found);
    }

    /**
     * The mandatory fields left empty, in the screen's order; empty when the form is complete.
     */
    @NonNull
    public Set<Field> validate() {
        final Set<Field> missing = EnumSet.noneOf(Field.class);
        if (name.isEmpty()) missing.add(Field.NAME);
        if (description.isEmpty()) missing.add(Field.DESCRIPTION);
        if (tags.isEmpty()) missing.add(Field.TAGS);
        return missing;
    }

    /**
     * Builds the group, dated at the instant given by the clock.
     *
     * @param idGroup the identifier of the new group
     * @param idUser  its creator
     */
    @NonNull
    public modelGroup toGroup(@NonNull String idGroup, @NonNull String idUser, @NonNull Clock clock) {
        final modelGroup group = new modelGroup();
        group.setIdGroup(idGroup);
        group.setIdUser(idUser);
        group.setName(name);
        group.setDescriptif(description);
        group.setTags(new ArrayList<>(tags));
        group.setTypeGroup(type);
        group.setDate(clock.millis());
        return group;
    }
}
