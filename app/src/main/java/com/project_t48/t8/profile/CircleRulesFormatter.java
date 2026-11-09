package com.project_t48.t8.profile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.CircleRulesText;
import com.project_t48.t8.fonction.StringSource;

/**
 * Ce que l'écran Cercle écrit : le nom du cercle et ses avantages (précédés de l'avertissement du
 * 13ème cercle pour un utilisateur sanctionné).
 *
 * <p>Les avantages sont les droits que HiF a calculés (cercle tenu, meilleur article acheté jusqu'à lui,
 * sinon la valeur de départ) : il n'y a plus de colonne « ancien cercle », que l'application calculait
 * elle-même. L'entrée est un {@link Input}, la sortie un {@link Summary} nommé ; la classe ne lit ni
 * préférences ni ressources et se vérifie sur la JVM.
 */
public final class CircleRulesFormatter {

    /**
     * Les données d'un cercle, telles que la source les a relevées.
     *
     * @param circleName le nom du cercle courant, ou {@code null} s'il n'en a pas
     * @param reports    le nombre de signalements (arrondi) dont l'avertissement du 13ème cercle doit
     *                   parler ; 0 quand l'utilisateur n'est pas sanctionné en ce moment
     * @param images     le cercle courant permet d'envoyer des images
     * @param videos     le cercle courant permet d'envoyer des vidéos
     * @param sounds     le cercle courant permet d'envoyer des sons
     * @param current    les droits calculés par HiF (cercle tenu et articles achetés)
     */
    public record Input(@Nullable String circleName, int reports, boolean images, boolean videos, boolean sounds,
                        @NonNull CircleRulesText.Rule current) {
    }

    /**
     * Les textes de l'écran. Un bloc vide n'a rien à montrer : l'écran écrit alors « aucun avantage » à
     * la place.
     *
     * @param circleName le nom du cercle, vide s'il est inconnu
     * @param current    l'avertissement éventuel, puis une ligne par avantage
     */
    public record Summary(@NonNull String circleName, @NonNull String current) {

        /**
         * Rien à décrire : ni profil, ni cercles reçus, ni cercle courant.
         */
        public static final Summary EMPTY = new Summary("", "");

        public boolean hasCurrent() {
            return !current.isEmpty();
        }
    }

    private CircleRulesFormatter() {
    }

    /**
     * Écrit les textes de l'écran Cercle.
     *
     * @param input les données du cercle, ou {@code null} quand il n'y a rien à décrire (le profil ou
     *              les cercles ne sont pas encore connus) : le résultat est alors {@link Summary#EMPTY}
     */
    @NonNull
    public static Summary format(@NonNull StringSource texts, @Nullable Input input) {
        if (input == null) return Summary.EMPTY;

        final StringBuilder current = new StringBuilder();
        if (input.reports() > 0) current.append(CircleRulesText.warning(texts, input.reports()));
        current.append(CircleRulesText.advantages(texts, input.images(), input.videos(), input.sounds(), input.current()));
        return new Summary(input.circleName() != null ? input.circleName() : "", current.toString());
    }
}
