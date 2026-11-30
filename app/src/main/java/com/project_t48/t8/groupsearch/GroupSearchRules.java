package com.project_t48.t8.groupsearch;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelCity;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * What the group search screen decides (HiF APRES-TESTS.md §8), apart from its views: which query may leave, and what
 * a found group offers.
 */
public final class GroupSearchRules {

    /** As HiF: a shorter query would match everything. */
    public static final int MIN_QUERY = 2;
    public static final int MAX_QUERY = 100;

    /** What a found group offers. */
    public enum Action {
        /** A group followed: open it in the chat. */
        OPEN,
        /** A public or protected group not followed: its sheet, to follow it or ask to enter. */
        SHEET,
        /** A private group, found by its exact name: ask to enter it. */
        REQUEST,
        /** A private group already asked for. */
        PENDING
    }

    private GroupSearchRules() {
    }

    /** The query to send, stripped, or {@code null} when it is too short or too long. */
    @Nullable
    public static String queryOf(@Nullable CharSequence typed) {
        if (typed == null) return null;
        final String query = typed.toString().strip();
        return query.length() < MIN_QUERY || query.length() > MAX_QUERY ? null : query;
    }

    /** Why the query cannot leave, or 0. */
    @StringRes
    public static int problemOf(@Nullable CharSequence typed) {
        final int length = typed == null ? 0 : typed.toString().strip().length();
        if (length < MIN_QUERY) return R.string.group_search_too_short;
        if (length > MAX_QUERY) return R.string.group_search_too_long;
        return 0;
    }

    /**
     * Why the search cannot leave, or 0, with a city chosen or not (HiF CARTE.md §3.2): with a city the query is
     * optional, but one typed must still fit.
     */
    @StringRes
    public static int problemOf(@Nullable CharSequence typed, boolean byCity) {
        final int length = typed == null ? 0 : typed.toString().strip().length();
        if (byCity && length == 0) return 0;
        return problemOf(typed);
    }

    /**
     * @param followed the user follows the group
     * @param known    the group is among the user's (followed or asked for)
     */
    @NonNull
    public static Action actionOf(@Nullable enumTypeGroup type, boolean followed, boolean known) {
        if (followed) return Action.OPEN;
        if (type == enumTypeGroup.Private) return known ? Action.PENDING : Action.REQUEST;
        return Action.SHEET;
    }

    @StringRes
    public static int typeLabel(@Nullable enumTypeGroup type) {
        if (type == enumTypeGroup.Private) return R.string.group_search_type_private;
        if (type == enumTypeGroup.Protected) return R.string.group_search_type_protected;
        return R.string.group_search_type_public;
    }

    /** « #walks  #plants », or an empty text. */
    @NonNull
    public static String tagsLine(@Nullable List<String> tags) {
        return String.join("  ", tagWords(tags));
    }

    /** « #walks », « #plants »: each tag that says something, stripped, as the chips of a result show it (part 4). */
    @NonNull
    public static List<String> tagWords(@Nullable List<String> tags) {
        final List<String> words = new java.util.ArrayList<>();
        if (tags == null) return words;
        for (String tag : tags) {
            if (tag == null || tag.isBlank()) continue;
            words.add("#" + tag.strip());
        }
        return words;
    }

    /** The creators of the groups found, once each, in their order: their profiles open the group sheet. */
    @NonNull
    public static Set<String> creatorsOf(@NonNull List<modelGroup> groups) {
        final Set<String> creators = new LinkedHashSet<>();
        for (modelGroup group : groups) {
            if (group.getIdUser() != null && !group.getIdUser().isEmpty()) creators.add(group.getIdUser());
        }
        return creators;
    }

    /** What one server answered a search: the groups found, and which of them the account follows or asked for there. */
    public record Found(@NonNull List<modelGroup> groups, @NonNull Set<String> followed, @NonNull Set<String> known) {
    }

    /**
     * One server's answer (HiF DISCUSSION.md, one path for every server): the groups found, and the account's own ties
     * there ({@code followedBy}, whose ties of other accounts are the requests to the account's groups): followed when
     * its tie says « suivi », known when it has any tie (a request, a refusal, a ban).
     */
    @NonNull
    public static Found found(@Nullable List<modelGroup> groups, @Nullable String idUser,
                              @Nullable List<modelRequestGroup> ties) {
        final List<modelGroup> shown = new ArrayList<>();
        if (groups != null) for (modelGroup group : groups) if (group != null) shown.add(group);
        final Set<String> followed = new LinkedHashSet<>();
        final Set<String> known = new LinkedHashSet<>();
        if (ties != null && idUser != null) {
            for (modelRequestGroup tie : ties) {
                if (tie == null || tie.getIdGroup() == null || !idUser.equals(tie.getIdUserRequest())) continue;
                known.add(tie.getIdGroup());
                if (tie.getRefActionGroupSuivi() == enumRefActionGroupSuivi.suivi) followed.add(tie.getIdGroup());
            }
        }
        return new Found(Collections.unmodifiableList(shown), Collections.unmodifiableSet(followed),
                Collections.unmodifiableSet(known));
    }

    /**
     * The cities of every server searched, one line per city (its groups added up, the same city written in another
     * case is the same), the most groups first.
     */
    @NonNull
    public static List<modelCity> mergeCities(@NonNull List<List<modelCity>> perServer) {
        final Map<String, modelCity> merged = new LinkedHashMap<>();
        for (List<modelCity> cities : perServer) {
            if (cities == null) continue;
            for (modelCity city : cities) {
                if (city == null || city.getCity() == null || city.getCity().isBlank()) continue;
                final String key = city.getCity().strip().toLowerCase(Locale.ROOT) + '\n'
                        + (city.getCountry() == null ? "" : city.getCountry().strip().toLowerCase(Locale.ROOT));
                final modelCity known = merged.get(key);
                if (known == null) {
                    final modelCity copy = new modelCity();
                    copy.setCity(city.getCity());
                    copy.setCountry(city.getCountry());
                    copy.setLatitude(city.getLatitude());
                    copy.setLongitude(city.getLongitude());
                    copy.setGroups(city.getGroups());
                    merged.put(key, copy);
                } else {
                    known.setGroups(known.getGroups() + city.getGroups());
                }
            }
        }
        final List<modelCity> sorted = new ArrayList<>(merged.values());
        sorted.sort(Comparator.comparingInt(modelCity::getGroups).reversed());
        return sorted;
    }
}
