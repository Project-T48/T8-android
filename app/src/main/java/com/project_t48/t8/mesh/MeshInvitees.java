package com.project_t48.t8.mesh;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The people the creator of an ephemeral group may invite from the sheet « Inviter »: the accounts the application met
 * on the server the group lives on, never one already a member, never the phone's own account (owner, 2026-12-06: « le
 * compte Alex De Jong apparaît […] cela récupère l'identité du possesseur du téléphone » — the directory of the
 * session holds the account's own profile too). Pure: tested on the JVM.
 */
final class MeshInvitees {

    /** Logcat tag of the sheet « Inviter ». */
    static final String TAG = "T8MeshInvite";

    private MeshInvitees() {
    }

    /**
     * @param known   the identifiers the session's directory knows, in its order
     * @param members the members of the group, its creator included
     * @param mine    the phone's own identifiers (the Vigil's and the account's), any of them null or empty
     */
    @NonNull
    static List<String> of(@NonNull Collection<String> known, @NonNull Collection<String> members,
                           @NonNull Collection<String> mine) {
        final Set<String> out = new LinkedHashSet<>();
        for (String id : known) {
            if (id == null || id.isBlank()) continue;
            if (members.contains(id) || mine.contains(id)) continue;
            out.add(id);
        }
        return new ArrayList<>(out);
    }

    /** How many characters of an identifier tell two accounts of the same name apart. */
    static final int SHORT_ID = 10;

    /**
     * The words of a person on the sheet: its name, and when the phone's own account has the same name, the start of
     * its identifier — another account of the same name (owner, 2026-12-06, again: « Alex De Jong est toujours
     * présent »; the owner has two accounts named so, and only the one logged in is the phone's).
     *
     * @param name      the name the directory gives, or the identifier when it has none
     * @param id        the identifier of the person
     * @param mineNames the names of the phone's own accounts
     * @param otherOne  the words of another account: the name and the short identifier
     */
    @NonNull
    static String label(@NonNull String name, @NonNull String id, @NonNull Collection<String> mineNames,
                        @NonNull java.util.function.BinaryOperator<String> otherOne) {
        for (String mine : mineNames) {
            if (mine != null && !mine.isBlank() && mine.trim().equalsIgnoreCase(name.trim())) {
                final String shortId = id.length() > SHORT_ID ? id.substring(0, SHORT_ID) + "…" : id;
                return otherOne.apply(name, shortId);
            }
        }
        return name;
    }

    /**
     * The phone's own identifiers, without the absent ones and each once (2026-12-07: the Vigil's identifier and the
     * main account's are the same on the main server, and the journal listed « moi » twice).
     */
    @NonNull
    static List<String> mine(@Nullable String... ids) {
        final List<String> out = new ArrayList<>();
        if (ids == null) return out;
        for (String id : ids) if (id != null && !id.isBlank() && !out.contains(id)) out.add(id);
        return out;
    }
}
