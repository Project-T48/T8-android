package com.project_t48.t8.fonction;

import android.content.Context;
import android.text.format.DateFormat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.ConcurrentHashMap;

/**
 * L'heure d'un message, écrite comme le téléphone écrit l'heure.
 *
 * <h2>Pourquoi</h2>
 * Quatre adaptateurs de ligne de message recréaient un {@code SimpleDateFormat("HH.mm.ss")} à
 * chaque liaison (RS-41), puis collaient {@code "à " + heures} à la main. Ce format ignore la
 * langue et le réglage 12 h / 24 h de l'appareil, et le point comme séparateur d'heure n'est une
 * convention d'aucune langue. Ici le motif vient du système ({@code getBestDateTimePattern}), et
 * la phrase vient de {@code strings.xml}.
 *
 * <h2>Ce que ça rend</h2>
 * <ul>
 *   <li>{@link #clock} : « 14:05 » ou « 2:05 PM », selon la langue et le réglage 12 h / 24 h ;</li>
 *   <li>{@link #clockWithSeconds} : la même avec les secondes (l'ancien affichage en avait) ;</li>
 *   <li>{@link #sentAt} et {@link #sentAtBy} : « à 14:05 » et « à 14:05 par Alice ».</li>
 * </ul>
 *
 * <p>Le fuseau horaire est lu à chaque appel : un téléphone qui change de fuseau en voyage ne
 * montre pas l'heure de l'ancien jusqu'au prochain démarrage.
 *
 * <p>Utilisable depuis n'importe quel fil. {@code SimpleDateFormat} ne l'est pas ; chaque fil garde
 * donc ses propres instances, construites une fois par motif et par langue au lieu de l'être à
 * chaque ligne.
 */
public final class TimeFormat {

    /**
     * Ce qui remplace le nom d'un auteur dont le profil n'est pas encore connu (l'ancien affichage).
     */
    static final String UNKNOWN_AUTHOR = "…";

    /**
     * Le motif que le système choisit pour une langue et un squelette : la recherche passe par ICU,
     * on ne la refait pas à chaque ligne.
     */
    private static final Map<String, String> PATTERNS = new ConcurrentHashMap<>();

    /**
     * Les formats du fil courant, par langue et par motif.
     */
    private static final ThreadLocal<Map<String, SimpleDateFormat>> FORMATS =
            ThreadLocal.withInitial(HashMap::new);

    private TimeFormat() {
    }

    /**
     * L'heure sans les secondes, au réglage 12 h / 24 h de l'appareil.
     */
    @NonNull
    public static String clock(@NonNull Context context, long millis) {
        return format(context, millis, false);
    }

    /**
     * L'heure avec les secondes.
     */
    @NonNull
    public static String clockWithSeconds(@NonNull Context context, long millis) {
        return format(context, millis, true);
    }

    /**
     * « à 14:05 », la mention sous un message.
     */
    @NonNull
    public static String sentAt(@NonNull Context context, long millis) {
        return context.getString(R.string.message_time_at, clock(context, millis));
    }

    /**
     * « à 14:05 par Alice », la mention sous le message d'un autre. Un auteur inconnu (son profil
     * n'est pas encore arrivé) s'écrit « … ».
     */
    @NonNull
    public static String sentAtBy(@NonNull Context context, long millis, @Nullable String author) {
        return context.getString(R.string.message_time_at_by, clock(context, millis),
                author != null ? author : UNKNOWN_AUTHOR);
    }

    /**
     * The author's name in the pill of a received message (UI v2 part 5): « … » while the profile has not arrived.
     */
    @NonNull
    public static String author(@Nullable String name) {
        return name != null ? name : UNKNOWN_AUTHOR;
    }

    @NonNull
    private static String format(@NonNull Context context, long millis, boolean withSeconds) {
        final Locale locale = context.getResources().getConfiguration().getLocales().get(0);
        final String skeleton = skeleton(DateFormat.is24HourFormat(context), withSeconds);
        final String pattern = PATTERNS.computeIfAbsent(locale.toLanguageTag() + '|' + skeleton,
                key -> DateFormat.getBestDateTimePattern(locale, skeleton));
        return format(millis, pattern, locale, TimeZone.getDefault());
    }

    /**
     * Le squelette que le système traduit en motif pour la langue : {@code H} pour 24 heures,
     * {@code h} pour 12 heures avec le marqueur matin / après-midi.
     */
    @NonNull
    static String skeleton(boolean twentyFourHours, boolean withSeconds) {
        final String hours = twentyFourHours ? "H" : "h";
        return hours + (withSeconds ? "ms" : "m");
    }

    /**
     * Écrit l'instant selon le motif, la langue et le fuseau donnés. C'est le seul endroit qui
     * manipule un {@code SimpleDateFormat} ; il n'utilise ni le contexte ni le réglage de
     * l'appareil, donc il se vérifie sans eux.
     */
    @NonNull
    static String format(long millis, @NonNull String pattern, @NonNull Locale locale, @NonNull TimeZone zone) {
        final Map<String, SimpleDateFormat> formats = FORMATS.get();
        final String key = locale.toLanguageTag() + '|' + pattern;
        SimpleDateFormat format = formats.get(key);
        if (format == null) {
            format = new SimpleDateFormat(pattern, locale);
            formats.put(key, format);
        }
        // posé à chaque appel : le format gardé ne fige pas le fuseau du premier appel
        format.setTimeZone(zone);
        return format.format(new Date(millis));
    }
}
