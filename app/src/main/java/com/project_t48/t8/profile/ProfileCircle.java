package com.project_t48.t8.profile;

import androidx.annotation.Nullable;

/**
 * Ce que l'onglet Cercle montre : les règles du cercle de l'utilisateur et son solde de points.
 *
 * <p>Les données, non les phrases : elles s'écrivent à l'affichage ({@link CircleRulesFormatter}), dans la
 * langue et la configuration de l'écran qui les montre, et non à la création de l'état partagé qui
 * survit à une rotation.
 *
 * @param rules  les règles du cercle, ou {@code null} quand il n'y a rien à décrire (le profil ou les
 *               cercles ne sont pas encore connus)
 * @param points le solde de points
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
