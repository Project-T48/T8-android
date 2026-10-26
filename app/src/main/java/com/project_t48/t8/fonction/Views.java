package com.project_t48.t8.fonction;

import android.view.View;

import androidx.annotation.Nullable;

/**
 * Montrer ou masquer une vue, en une ligne qui ne peut pas oublier l'autre branche.
 *
 * <p>Dans une ligne de liste, la même vue sert à des éléments différents. Écrire
 * {@code if (x) vue.setVisibility(VISIBLE) else vue.setVisibility(GONE)} demande deux lignes, et
 * c'est la seconde qu'on oublie : la vue reste alors masquée pour toutes les lignes suivantes
 * (AD-03, AD-15, AD-16, AD-113, AD-120, AD-151, AD-175, AD-180 du rapport). {@link #setVisible}
 * rend l'état voulu, quel qu'il soit, à chaque appel.
 */
public final class Views {

    private Views() {
    }

    /**
     * Montre la vue ({@code VISIBLE}) ou la retire de la mise en page ({@code GONE}).
     *
     * <p>Une vue absente est ignorée : les liaisons reçoivent parfois une vue facultative (un layout
     * qui n'existe pas dans une variante), et le test de nullité ne doit pas être récrit à chaque
     * appel.
     *
     * <p>{@code GONE} libère la place, comme le faisaient les sites existants ; {@code INVISIBLE}
     * (qui la garde) n'est pas proposé, il se pose à la main là où la mise en page l'exige.
     */
    public static void setVisible(@Nullable View view, boolean visible) {
        if (view != null) view.setVisibility(visibilityOf(visible));
    }

    /**
     * La constante de visibilité qui correspond à l'état voulu. Séparée de {@link #setVisible} pour
     * que ce contrat se vérifie sans vue (donc sans appareil).
     */
    static int visibilityOf(boolean visible) {
        return visible ? View.VISIBLE : View.GONE;
    }
}
