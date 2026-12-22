package com.project_t48.t8.profile;

import androidx.annotation.Nullable;

/**
 * What the « Cercle » tab shows: the rules of the user's circle and their points balance.
 *
 * <p>The data, not the sentences: they are written at display time ({@link CircleRulesFormatter}), in the language
 * and the configuration of the screen that shows them, and not when the shared state, which survives a rotation, is
 * created.
 *
 * @param rules  the circle's rules, or {@code null} when there is nothing to describe (the profile or the circles are
 *         not known yet)
 * @param points the points balance
 */
public record ProfileCircle(@Nullable CircleRulesFormatter.Input rules, float points) {

    /**
     * What to show after a new reading: a reading that finds no rules (the connection lost, a refresh before the stream
     * is back) keeps the rules shown, with the points read now (owner, 2026-12-06: « perdre la connexion au serveur
     * fait perdre les données (cercle user) lors des réactualisations »). Pure: tested on the JVM.
     */
    @androidx.annotation.NonNull
    public static ProfileCircle keepKnown(@Nullable ProfileCircle shown, @androidx.annotation.NonNull ProfileCircle read) {
        if (read.rules() != null || shown == null || shown.rules() == null) return read;
        return new ProfileCircle(shown.rules(), read.points());
    }
}
