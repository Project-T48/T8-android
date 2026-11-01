package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Le texte que l'utilisateur a commencé à écrire, par groupe : il le retrouve en revenant dans le groupe.
 *
 * <p>Un brouillon est le texte entier de la saisie à l'instant où elle a changé — pas la suite du
 * précédent. Il ne vit que le temps du contrôleur ; il n'est lu que sur le fil d'affichage.
 */
public final class DraftStore {

    private final Map<String, String> drafts = new HashMap<>();

    /**
     * Retient le texte de la saisie comme brouillon du groupe.
     */
    public void keep(@NonNull String idGroup, @Nullable CharSequence text) {
        drafts.put(idGroup, text != null ? text.toString() : "");
    }

    /**
     * Le brouillon du groupe, ou une chaîne vide s'il n'y en a pas.
     */
    @NonNull
    public String draftOf(@Nullable String idGroup) {
        final String draft = idGroup != null ? drafts.get(idGroup) : null;
        return draft != null ? draft : "";
    }

    /**
     * Le message est parti : le groupe n'a plus de brouillon.
     */
    public void discard(@NonNull String idGroup) {
        drafts.put(idGroup, "");
    }

    /**
     * Le groupe n'existe plus : son brouillon non plus.
     */
    public void forget(@Nullable String idGroup) {
        if (idGroup != null) drafts.remove(idGroup);
    }
}
