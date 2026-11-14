package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.projectt48.T6.model.modelReportedUser;

/**
 * Les phrases que voit un utilisateur placé au 13ème cercle : ce qui lui arrive, et pour combien de temps.
 *
 * <h2>Pourquoi</h2>
 * Ces textes étaient des éléments des tableaux {@code value_reported} et
 * {@code value_reported_finish}, lus par index et collés les uns aux autres dans
 * {@code fonctionUser} et {@code serviceStartWebSocket} (RS-40). Chaque message est maintenant une ressource, et le
 * choix de la phrase est ici, hors des classes qui parlent au serveur, donc vérifiable.
 *
 * <p>HiF décide du bannissement (HiF APRES-TESTS.md §11) : signalements du compte pondérés par le cercle de leur auteur,
 * niveau 1 pour 24 h, 2 pour 72 h, 3 pour une semaine, 4 pour toujours. Le compte garde sa connexion ; il ne lit et
 * n'écrit plus qu'avec les bannis et ceux qui ont choisi de voir le 13ème cercle. T8 ne fait que le dire.
 */
public final class ReportedText {

    /**
     * Le niveau à partir duquel le 13ème cercle est définitif.
     */
    static final int PERMANENT_FROM = 4;

    /**
     * Au niveau 3 le bannissement dure encore une semaine, mais le texte rappelle que le niveau 4 sera définitif.
     */
    static final int LAST_WARNING = 3;

    private static final long HOUR_MS = 3_600_000L;

    private ReportedText() {
    }

    /**
     * Ce qu'on dit à un compte banni : la raison, son niveau et le temps qui lui reste, ou l'inscription définitive,
     * puis ce que le 13ème cercle change.
     *
     * @param level le niveau que HiF a donné (1 à 4)
     * @param until la fin du bannissement, {@link modelReportedUser#FOREVER} pour toujours
     * @param now   l'heure de l'affichage
     */
    @NonNull
    public static String banned(@NonNull StringSource texts, int level, long until, long now) {
        final String reason = texts.string(R.string.reported_reason) + "\n";
        final String scope = "\n" + texts.string(R.string.reported_scope);
        if (until == modelReportedUser.FOREVER || level >= PERMANENT_FROM) {
            return reason + texts.string(R.string.reported_permanent) + scope;
        }
        final String left = hoursLeft(texts, (until - now) / HOUR_MS);
        return reason + texts.string(level >= LAST_WARNING ? R.string.reported_long_ban : R.string.reported_short_ban,
                level, left) + scope;
    }

    /** La ligne courte dite pendant que l'application tourne : le niveau, et où sont les détails. */
    @NonNull
    public static String bannedShort(@NonNull StringSource texts, int level) {
        return texts.string(R.string.reported_banned_short, level);
    }

    /**
     * Le temps qui reste, en heures accordées : « 23 heures », « 1 heure », « moins d'une heure ».
     */
    @NonNull
    static String hoursLeft(@NonNull StringSource texts, long hours) {
        if (hours <= 0) return texts.string(R.string.reported_hours_under_one);
        final int count = (int) Math.min(hours, Integer.MAX_VALUE);
        return texts.quantity(R.plurals.reported_hours, count, count);
    }

}
