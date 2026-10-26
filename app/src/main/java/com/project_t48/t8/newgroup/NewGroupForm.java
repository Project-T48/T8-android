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
 * Ce que l'utilisateur a saisi pour créer un groupe : nom, description, étiquettes et type. La lecture des
 * étiquettes, la vérification des champs obligatoires et la construction du {@link modelGroup} vivaient dans
 * le clic de validation du fragment ; elles se font ici, sur des chaînes, sans vue ni appareil.
 *
 * <p>Le groupe prend sa date au moment où on le construit, c'est-à-dire à la validation : la date figée à
 * l'affichage de l'écran pouvait retarder de plusieurs heures celle du groupe.
 */
public final class NewGroupForm {

    /**
     * Les champs obligatoires, dans l'ordre où l'écran les présente.
     */
    public enum Field {
        NAME, DESCRIPTION, TAGS
    }

    /**
     * Une étiquette : lettres (accents compris), chiffres, tiret et soulignement, terminée par un blanc ou par
     * la fin de la saisie. Le groupe 2 est vide quand c'est la fin de la saisie.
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
     * Lit les champs tels que l'utilisateur les a saisis : le nom et la description sont rognés, et la
     * dernière étiquette compte même si aucun blanc ne la suit.
     *
     * @param type le type choisi dans la liste ; sans choix, un groupe public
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
     * Les étiquettes saisies, sans doublon et dans l'ordre. Sans {@code includeLast}, la dernière n'est prise
     * que si un blanc la termine (elle est encore en cours de saisie, comme pour l'aperçu en puces) ; à la
     * validation, elle compte aussi.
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
     * Les champs obligatoires restés vides, dans l'ordre de l'écran ; vide quand le formulaire est complet.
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
     * Construit le groupe, daté de l'instant donné par l'horloge.
     *
     * @param idGroup l'identifiant du nouveau groupe
     * @param idUser  son créateur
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
