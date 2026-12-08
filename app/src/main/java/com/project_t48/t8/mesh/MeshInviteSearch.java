package com.project_t48.t8.mesh;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The search of the sheet « Inviter » (owner, 2026-12-08: « que se passe-t-il s'il y a 60 connus ? »): the people the
 * phone knows filtered by what is typed, the names that start with it first, then those that contain it, then the
 * identifiers that start with it; a whole identifier the phone does not know is offered as it is. Pure.
 */
final class MeshInviteSearch {

    /** The most rows the sheet lays at once: typing narrows the rest down. */
    static final int MAX_ROWS = 50;

    /** An account identifier of HiF: « hif1 » then its key in lower-case base 32 (56 characters in all). */
    private static final Pattern IDENTIFIER = Pattern.compile("hif1[a-z2-7]{40,80}");

    /** One person: its identifier and the words shown (name and start of the identifier). */
    record person(@NonNull String id, @NonNull String label) {
    }

    private MeshInviteSearch() {
    }

    /**
     * The people matching {@code query}, best first; everyone in the order of their words when nothing is typed.
     */
    @NonNull
    static List<person> filter(@NonNull List<person> people, @Nullable String query) {
        final String typed = fold(query);
        final List<person> sorted = new ArrayList<>(people);
        sorted.sort(Comparator.comparing(p -> fold(p.label())));
        if (typed.isEmpty()) return sorted;
        final List<person> starts = new ArrayList<>();
        final List<person> contains = new ArrayList<>();
        final List<person> ids = new ArrayList<>();
        for (person p : sorted) {
            final String label = fold(p.label());
            if (label.startsWith(typed)) starts.add(p);
            else if (label.contains(typed)) contains.add(p);
            else if (p.id().toLowerCase(Locale.ROOT).startsWith(typed)) ids.add(p);
        }
        starts.addAll(contains);
        starts.addAll(ids);
        return starts;
    }

    /**
     * A whole identifier typed or pasted that is not in the list and may be invited: not the phone's own, not a member
     * already; {@code null} otherwise.
     */
    @Nullable
    static String unknownIdentifier(@Nullable String query, @NonNull List<person> people,
                                    @NonNull Collection<String> members, @NonNull Collection<String> mine) {
        if (query == null) return null;
        final String id = query.trim().toLowerCase(Locale.ROOT);
        if (!IDENTIFIER.matcher(id).matches() || members.contains(id) || mine.contains(id)) return null;
        for (person p : people) if (p.id().equals(id)) return null;
        return id;
    }

    /** Lower case, without accents nor surrounding spaces: « Éloïse » is found by « elo ». */
    @NonNull
    private static String fold(@Nullable String text) {
        if (text == null) return "";
        final String plain = Normalizer.normalize(text.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return plain.toLowerCase(Locale.ROOT);
    }
}
