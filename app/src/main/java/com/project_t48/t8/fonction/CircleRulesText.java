package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;

import java.util.concurrent.TimeUnit;

/**
 * Les phrases de l'écran « Cercle » du profil : l'avertissement du 13ème cercle et la liste des
 * avantages (ce que le cercle courant, puis l'ancien, permet d'envoyer).
 *
 * <h2>Pourquoi</h2>
 * Ces lignes étaient assemblées par quatorze concaténations « début + nombre + fin » dans
 * {@code adapterInflaterFragmentResumeUser} (RS-40) : l'ordre des mots était figé dans le code, rien
 * ne s'accordait (« 1 minutes », « 4.0 signalement ») et un texte ne pouvait pas se traduire. Chaque
 * phrase est maintenant une ressource à paramètres ou un {@code <plurals>} (un nom qui suit un nombre
 * s'accorde), et le choix des lignes à écrire est ici, hors de l'adaptateur, donc vérifiable.
 *
 * <p>Chaque ligne se termine par un saut de ligne : l'appelant concatène l'avertissement et les
 * avantages, et sait qu'il n'y a rien à montrer quand le résultat est vide.
 */
public final class CircleRulesText {

    /**
     * Les règles d'un cercle, telles que {@code fonctionFindCircleRuleCurrent} et
     * {@code ...Legacy} les rendent. Une règle à zéro n'est pas accordée : sa ligne n'est pas écrite.
     *
     * @param sizeMb        la taille d'une image, en mégaoctets
     * @param timeDisplayMs la durée d'un média et celle d'affichage des messages, en millisecondes
     * @param number        le nombre de médias par message
     * @param usersConvers  le nombre de personnes d'un groupe privé
     */
    public record Rule(int sizeMb, long timeDisplayMs, int number, int usersConvers) {
    }

    private CircleRulesText() {
    }

    /**
     * « attention vous avez 4 signalements pour cela vous avez été placé dans le 13ème cercle… ».
     * Le nombre de signalements est un flottant côté serveur : il s'écrit arrondi, sans « .0 ».
     */
    @NonNull
    public static String warning(@NonNull StringSource texts, float reports) {
        final int count = Math.round(reports);
        return texts.quantity(R.plurals.circle_warning_13th, count, count) + "\n";
    }

    /**
     * Une ligne par avantage accordé, dans l'ordre : images, vidéos, sons, médias par message,
     * personnes par groupe privé, durée d'affichage. Vide si la règle n'accorde rien.
     *
     * @param images ce cercle permet d'envoyer des images
     * @param videos ce cercle permet d'envoyer des vidéos
     * @param sounds ce cercle permet d'envoyer des sons
     */
    @NonNull
    public static String advantages(@NonNull StringSource texts, boolean images, boolean videos, boolean sounds,
                                    @NonNull Rule rule) {
        final StringBuilder lines = new StringBuilder();
        if (images && rule.sizeMb() != 0) {
            line(lines, texts.string(R.string.circle_advantage_image, rule.sizeMb()));
        }
        // la durée d'un média est en minutes (le texte l'annonce) alors que la règle est en millisecondes
        final int mediaMinutes = clamp(TimeUnit.MILLISECONDS.toMinutes(rule.timeDisplayMs()));
        if (videos && rule.timeDisplayMs() != 0) {
            line(lines, texts.quantity(R.plurals.circle_advantage_video, mediaMinutes, mediaMinutes));
        }
        if (sounds && rule.timeDisplayMs() != 0) {
            line(lines, texts.quantity(R.plurals.circle_advantage_sound, mediaMinutes, mediaMinutes));
        }
        if (rule.number() != 0) {
            line(lines, texts.quantity(R.plurals.circle_advantage_number, rule.number(), rule.number()));
        }
        if (rule.usersConvers() != 0) {
            line(lines, texts.quantity(R.plurals.circle_advantage_users, rule.usersConvers(), rule.usersConvers()));
        }
        if (rule.timeDisplayMs() != 0) {
            final int hours = clamp(TimeUnit.MILLISECONDS.toHours(rule.timeDisplayMs()));
            line(lines, texts.quantity(R.plurals.circle_advantage_hours, hours, hours));
        }
        return lines.toString();
    }

    private static void line(@NonNull StringBuilder lines, @NonNull String text) {
        lines.append(text).append('\n');
    }

    /**
     * Une quantité de {@code <plurals>} est un entier : une durée absurde ne déborde pas en négatif.
     */
    private static int clamp(long value) {
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, value));
    }
}
