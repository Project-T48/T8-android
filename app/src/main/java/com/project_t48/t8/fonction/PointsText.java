package com.project_t48.t8.fonction;

import android.content.res.Resources;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * La phrase « Vous avez N points », écrite une seule fois.
 *
 * <h2>Pourquoi</h2>
 * Quatre copies de la phrase existaient (AC-09, AD-138) : deux {@code String.format("Vous avez %s
 * point", …)} dans {@code activitySecond}, deux {@code MessageFormat} dans
 * {@code adapterInflaterFragmentResumeUser}. Elles ne s'accordaient pas (« 5 point »), n'étaient
 * pas traduisibles, et n'écrivaient même pas le nombre de la même façon : {@code %s} sur un
 * {@code Float} donne « 3.0 », {@code MessageFormat} donne « 3 ».
 *
 * <h2>Ce que ça fait</h2>
 * <ul>
 *   <li>le texte est la ressource {@code <plurals name="user_points">}, accordée par
 *       {@code getQuantityString} ;</li>
 *   <li>le nombre est écrit selon la langue (« 12,5 » en français, « 12.5 » en anglais), à deux
 *       décimales au plus et sans « .0 » inutile ;</li>
 *   <li>le pluriel se décide sur le nombre <em>tel qu'il est écrit</em> : 1,999 s'écrit « 2 » et
 *       prend le pluriel.</li>
 * </ul>
 *
 * <p>Limite connue : {@code getQuantityString} prend un entier. On lui passe la partie entière du
 * nombre arrondi, ce qui est exact pour le français (« 1,5 point » : le singulier va de 0 à moins de
 * 2). Une langue qui accorde autrement les nombres décimaux demanderait une règle à elle.
 */
public final class PointsText {

    /**
     * Le nombre de décimales écrites au plus. Les points sont des flottants : sans borne,
     * {@code 0.1f + 0.2f} s'écrirait « 0,3000000119… ».
     */
    static final int MAX_DECIMALS = 2;

    private PointsText() {
    }

    /**
     * « Vous avez 1 point », « Vous avez 12,5 points ».
     */
    @NonNull
    public static String format(@NonNull Resources resources, float points) {
        final Locale locale = resources.getConfiguration().getLocales().get(0);
        final BigDecimal rounded = rounded(points);
        return resources.getQuantityString(R.plurals.user_points, quantity(rounded), number(rounded, locale));
    }

    /**
     * Le nombre seul, écrit selon la langue à deux décimales au plus : « 0,95 », « 3 ». Pour les points d'un
     * message et les prix, là où la phrase entière n'a pas sa place.
     */
    @NonNull
    public static String number(@NonNull Resources resources, double points) {
        return number(rounded(points), resources.getConfiguration().getLocales().get(0));
    }

    /**
     * Comme {@link #rounded(float)}, pour un décimal reçu du serveur.
     */
    @NonNull
    static BigDecimal rounded(double points) {
        if (Double.isNaN(points) || Double.isInfinite(points)) return BigDecimal.ZERO;
        return new BigDecimal(Double.toString(points)).setScale(MAX_DECIMALS, RoundingMode.HALF_UP);
    }

    /**
     * Le nombre de points arrondi à {@link #MAX_DECIMALS} décimales. Une valeur qui n'est pas un
     * nombre (jamais écrite par l'application, mais lisible dans des préférences abîmées) compte
     * pour zéro : l'écran affiche « 0 point » plutôt que « NaN ».
     */
    @NonNull
    static BigDecimal rounded(float points) {
        if (Float.isNaN(points) || Float.isInfinite(points)) return BigDecimal.ZERO;
        // via la représentation décimale la plus courte du flottant : 0.1f se lit 0.1, pas
        // 0.100000001490116…
        return new BigDecimal(Float.toString(points)).setScale(MAX_DECIMALS, RoundingMode.HALF_UP);
    }

    /**
     * La quantité qui choisit le singulier ou le pluriel : la partie entière de la valeur absolue.
     */
    static int quantity(@NonNull BigDecimal rounded) {
        final BigDecimal whole = rounded.abs().setScale(0, RoundingMode.DOWN);
        return whole.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0 ? Integer.MAX_VALUE : whole.intValue();
    }

    /**
     * Le nombre écrit selon la langue, sans zéros inutiles.
     */
    @NonNull
    static String number(@NonNull BigDecimal rounded, @NonNull Locale locale) {
        final NumberFormat format = NumberFormat.getNumberInstance(locale);
        format.setMinimumFractionDigits(0);
        format.setMaximumFractionDigits(MAX_DECIMALS);
        return format.format(rounded);
    }
}
