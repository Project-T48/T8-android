package com.project_t48.t8.fonction;

import android.content.res.Resources;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * The sentence « Vous avez N points », written only once.
 *
 * <h2>Why</h2>
 * Four copies of the sentence existed (AC-09, AD-138): two {@code String.format("Vous avez %s point", …)} in {@code
 * activitySecond}, two {@code MessageFormat} in {@code adapterInflaterFragmentResumeUser}. They did not agree in
 * number (« 5 point »), could not be translated, and did not even write the number the same way: {@code %s} on a
 * {@code Float} gives « 3.0 », {@code MessageFormat} gives « 3 ».
 *
 * <h2>What it does</h2>
 * <ul>
 *   <li>the text is the {@code <plurals name="user_points">} resource, made to agree by
 *       {@code getQuantityString};</li>
 *   <li>the number is written according to the language (« 12,5 » in French, « 12.5 » in English), with
 *       two decimals at most and without a useless « .0 »;</li>
 *   <li>the plural is decided on the number <em>as it is written</em>: 1.999 is written « 2 » and
 *       takes the plural.</li>
 * </ul>
 *
 * <p>Known limit: {@code getQuantityString} takes an integer. It is given the integer part of the rounded number,
 * which is exact for French (« 1,5 point »: the singular goes from 0 to less than 2). A language that handles decimal
 * numbers differently would need a rule of its own.
 */
public final class PointsText {

    /**
     * The maximum number of decimals written. Points are floats: without a bound, {@code 0.1f + 0.2f} would be
     * written « 0,3000000119… ».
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
     * The number alone, written according to the language with two decimals at most: « 0,95 », « 3 ». For a message's
     * points and prices, where the whole sentence has no place.
     */
    @NonNull
    public static String number(@NonNull Resources resources, double points) {
        return number(rounded(points), resources.getConfiguration().getLocales().get(0));
    }

    /**
     * Like {@link #rounded(float)}, for a decimal received from the server.
     */
    @NonNull
    static BigDecimal rounded(double points) {
        if (Double.isNaN(points) || Double.isInfinite(points)) return BigDecimal.ZERO;
        return new BigDecimal(Double.toString(points)).setScale(MAX_DECIMALS, RoundingMode.HALF_UP);
    }

    /**
     * The number of points rounded to {@link #MAX_DECIMALS} decimals. A value that is not a number (never written by
     * the application, but readable from damaged preferences) counts as zero: the screen shows « 0 point » rather
     * than « NaN ».
     */
    @NonNull
    static BigDecimal rounded(float points) {
        if (Float.isNaN(points) || Float.isInfinite(points)) return BigDecimal.ZERO;
        // through the float's shortest decimal representation: 0.1f reads 0.1, not 0.100000001490116…
        return new BigDecimal(Float.toString(points)).setScale(MAX_DECIMALS, RoundingMode.HALF_UP);
    }

    /**
     * The quantity that chooses the singular or the plural: the integer part of the absolute value.
     */
    static int quantity(@NonNull BigDecimal rounded) {
        final BigDecimal whole = rounded.abs().setScale(0, RoundingMode.DOWN);
        return whole.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0 ? Integer.MAX_VALUE : whole.intValue();
    }

    /**
     * The number written according to the language, without useless zeros.
     */
    @NonNull
    static String number(@NonNull BigDecimal rounded, @NonNull Locale locale) {
        final NumberFormat format = NumberFormat.getNumberInstance(locale);
        format.setMinimumFractionDigits(0);
        format.setMaximumFractionDigits(MAX_DECIMALS);
        return format.format(rounded);
    }
}
