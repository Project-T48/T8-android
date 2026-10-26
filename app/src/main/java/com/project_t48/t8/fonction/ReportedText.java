package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;

/**
 * Les phrases que voit un utilisateur signalé : ce qui lui arrive, et pour combien de temps.
 *
 * <h2>Pourquoi</h2>
 * Ces textes étaient des éléments des tableaux {@code value_reported} et
 * {@code value_reported_finish}, lus par index et collés les uns aux autres dans
 * {@code fonctionUser} et {@code serviceStartWebSocket} (RS-40). L'ordre du tableau était un
 * contrat invisible, « heure(s) » ne s'accordait pas et « moins d'une » était écrit en français dans le
 * code. Chaque message est maintenant une ressource, et le choix de la phrase est ici, hors des
 * classes qui parlent au serveur, donc vérifiable.
 *
 * <p>Le barème des blocages est celui de {@code fonctionUser.timeReported} : un signalement bloque
 * 24 h, deux 72 h, trois 168 h (une semaine), quatre définitivement.
 */
public final class ReportedText {

    /**
     * À partir de combien de signalements l'inscription au 13ème cercle est définitive.
     */
    static final int PERMANENT_FROM = 4;

    /**
     * Au troisième signalement le blocage dure encore une semaine, mais le texte rappelle que le
     * quatrième sera définitif.
     */
    static final int LAST_WARNING = 3;

    private ReportedText() {
    }

    /**
     * Ce qu'on dit à quelqu'un qui vient d'être signalé : la raison, puis son nombre de signalements et le
     * temps qu'il lui reste à attendre, ou l'inscription définitive à partir du quatrième.
     *
     * @param reports   le nombre de signalements de l'utilisateur
     * @param hoursLeft les heures entières qui restent avant qu'il retrouve ses droits ; 0 vaut « moins
     *                  d'une heure »
     */
    @NonNull
    public static String ban(@NonNull StringSource texts, int reports, long hoursLeft) {
        final String reason = texts.string(R.string.reported_reason) + "\n";
        if (reports >= PERMANENT_FROM) {
            return reason + texts.string(R.string.reported_permanent);
        }
        final String left = hoursLeft(texts, hoursLeft);
        return reason + texts.string(reports >= LAST_WARNING ? R.string.reported_long_ban : R.string.reported_short_ban,
                reports, left);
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

    /**
     * Le message du décompte avant la fermeture de l'application, quand c'est l'utilisateur lui-même qui est
     * signalé : la raison, puis la durée du mode 13ème cercle.
     *
     * @param banHours la durée du blocage en heures, ou -1 pour une inscription définitive
     */
    @NonNull
    public static String exit(@NonNull StringSource texts, int banHours) {
        final String reason = texts.string(R.string.reported_reason) + "\n";
        if (banHours == -1) return reason + texts.string(R.string.reported_exit_forever);
        final int days = banHours / 24;
        return reason + texts.quantity(R.plurals.reported_exit_days, days, days);
    }
}
