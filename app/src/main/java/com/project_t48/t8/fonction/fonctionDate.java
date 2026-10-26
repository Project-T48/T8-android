package com.project_t48.t8.fonction;

import android.content.Context;
import android.text.format.DateFormat;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.util.Date;
import java.util.WeakHashMap;

/**
 * The type Fonction date.
 */
public class fonctionDate {
    /**
     * The Context.
     */
    private final Context context;

    /**
     * Le rang de la dernière demande d'affichage de chaque vue : l'ancien minuteur d'une vue qu'on
     * relie le constate et s'arrête, au lieu de se relancer sans fin à côté du nouveau. Les clés sont
     * faibles ; une valeur qui ne retient pas la vue ne l'empêche pas de disparaître.
     */
    private static final WeakHashMap<TextView, Integer> TICKERS = new WeakHashMap<>();

    /**
     * Instantiates a new Fonction date.
     *
     * @param context the context
     */
    public fonctionDate(Context context) {
        this.context = context;
    }

    /**
     * Date dynamique for tex view.
     *
     * @param milseconds the milseconds
     * @param textView   the text view
     * @param TimeIs     the time is
     */
    public void DateDynamiqueForTexView(final long milseconds, @NonNull TextView textView, boolean TimeIs) {
        // Le rang change à chaque demande : les minuteurs d'une liaison précédente de cette vue s'arrêtent.
        final int rank = TICKERS.merge(textView, 1, Integer::sum);

        // Les millisecondes passent telles quelles : elles étaient divisées par 1000 ici, puis encore
        // dans convertMilisecond (un âge de 1970, « 56 ans »), et new Date(secondes) donnait janvier 1970.
        if (fonctionUserPreferences.getAutoTime()) {
            textView.setText(convertMilisecond(milseconds, TimeIs));
            textView.postDelayed(new Runnable() {
                @Override
                public void run() {
                    // un minuteur qui se relançait sans fin retenait la vue, donc l'écran, après sa fermeture
                    final Integer current = TICKERS.get(textView);
                    if (current == null || current != rank || !textView.isAttachedToWindow()) return;

                    textView.setText(convertMilisecond(milseconds, TimeIs));
                    textView.postDelayed(this, 1000);
                }
            }, 1000);

        } else {
            // la date à la façon du téléphone (langue, ordre jour/mois), plus « dd.MM.yyyy » imposé
            textView.setText(DateFormat.getMediumDateFormat(context).format(new Date(milseconds)));
        }

    }

    /**
     * Le temps écoulé (ou, si {@code timeIs}, restant) depuis {@code milseconds}, voir
     * {@link ElapsedText#elapsed}.
     *
     * @param milseconds the milseconds
     * @param timeIs     {@code true} : compte à rebours vers le futur
     * @return the string
     */
    @NonNull
    public final String convertMilisecond(final long milseconds, final boolean timeIs) {
        return ElapsedText.elapsed(StringSource.of(context), milseconds, timeIs, System.currentTimeMillis());
    }

    /**
     * La tranche de temps de {@code miliseconds}, voir {@link ElapsedText#bucket}.
     */
    @NonNull
    public final String displayTimeString(final long miliseconds) {
        return ElapsedText.bucket(StringSource.of(context), miliseconds, System.currentTimeMillis());
    }
}
