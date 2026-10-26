package com.project_t48.t8.profile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.CircleRulesText;
import com.project_t48.t8.fonction.StringSource;

/**
 * Ce que l'écran Cercle écrit : le nom du cercle, les avantages du cercle courant (précédés de
 * l'avertissement du 13ème cercle pour un utilisateur sanctionné) et ceux de l'ancien cercle.
 *
 * <h2>Pourquoi</h2>
 * {@code compilRuleCircle} rendait un {@code String[3]} (« courant », « ancien », nom, lus par leur
 * position) après avoir lu à la main deux jeux de règles. Ici l'entrée est un {@link Input} où chaque
 * colonne est une {@link CircleRulesText.Rule} — la table libellé/valeur courante/valeur ancienne du
 * rapport est cette règle, une par colonne, dont {@link CircleRulesText#advantages} écrit les lignes
 * — et la sortie un {@link Summary} nommé. La classe ne lit ni préférences ni ressources : le choix
 * de ce qui s'écrit (l'avertissement seulement dans la colonne courante, rien sans cercle) se vérifie
 * sur la JVM.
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
     * @param current    les règles du cercle courant
     * @param legacy     les règles des cercles précédents. Les droits d'envoi (images, vidéos, sons)
     *                   sont ceux du cercle courant : les deux colonnes ne diffèrent que par leurs valeurs
     */
    public record Input(@Nullable String circleName, int reports, boolean images, boolean videos, boolean sounds,
                        @NonNull CircleRulesText.Rule current, @NonNull CircleRulesText.Rule legacy) {
    }

    /**
     * Les textes de l'écran. Un bloc vide n'a rien à montrer : l'écran écrit alors « aucun avantage » à
     * la place.
     *
     * @param circleName le nom du cercle, vide s'il est inconnu
     * @param current    l'avertissement éventuel, puis une ligne par avantage du cercle courant
     * @param legacy     une ligne par avantage de l'ancien cercle
     */
    public record Summary(@NonNull String circleName, @NonNull String current, @NonNull String legacy) {

        /**
         * Rien à décrire : ni profil, ni cercles reçus, ni cercle courant.
         */
        public static final Summary EMPTY = new Summary("", "", "");

        public boolean hasCurrent() {
            return !current.isEmpty();
        }

        public boolean hasLegacy() {
            return !legacy.isEmpty();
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

        final String legacy = CircleRulesText.advantages(texts, input.images(), input.videos(), input.sounds(), input.legacy());
        return new Summary(input.circleName() != null ? input.circleName() : "", current.toString(), legacy);
    }
}
