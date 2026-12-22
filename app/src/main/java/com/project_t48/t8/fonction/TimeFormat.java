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
 * The time of a message, written the way the phone writes the time.
 *
 * <h2>Why</h2>
 * Four message row adapters recreated a {@code SimpleDateFormat("HH.mm.ss")} at each binding (RS-41), then glued
 * {@code "à " + heures} by hand. That format ignores the device's language and 12 h / 24 h setting, and the dot as a
 * time separator is a convention of no language. Here the pattern comes from the system ({@code
 * getBestDateTimePattern}), and the sentence comes from {@code strings.xml}.
 *
 * <h2>What it returns</h2>
 * <ul>
 *   <li>{@link #clock}: « 14:05 » or « 2:05 PM », according to the language and the 12 h / 24 h setting;</li>
 *   <li>{@link #clockWithSeconds}: the same with seconds (the old display had them);</li>
 *   <li>{@link #sentAt} and {@link #sentAtBy}: « à 14:05 » and « à 14:05 par Alice ».</li>
 * </ul>
 *
 * <p>The time zone is read at each call: a phone that changes time zone while travelling does not show the old one's
 * time until the next start.
 *
 * <p>Usable from any thread. {@code SimpleDateFormat} is not; each thread therefore keeps its own instances, built
 * once per pattern and per language instead of at each row.
 */
public final class TimeFormat {

    /**
     * What replaces the name of an author whose profile is not known yet (the old display).
     */
    static final String UNKNOWN_AUTHOR = "…";

    /**
     * The pattern the system chooses for a language and a skeleton: the search goes through ICU, it is not done again
     * at each row.
     */
    private static final Map<String, String> PATTERNS = new ConcurrentHashMap<>();

    /**
     * The current thread's formats, by language and by pattern.
     */
    private static final ThreadLocal<Map<String, SimpleDateFormat>> FORMATS =
            ThreadLocal.withInitial(HashMap::new);

    private TimeFormat() {
    }

    /**
     * The time without seconds, in the device's 12 h / 24 h setting.
     */
    @NonNull
    public static String clock(@NonNull Context context, long millis) {
        return format(context, millis, false);
    }

    /**
     * The time with seconds.
     */
    @NonNull
    public static String clockWithSeconds(@NonNull Context context, long millis) {
        return format(context, millis, true);
    }

    /**
     * « à 14:05 », the mention under a message.
     */
    @NonNull
    public static String sentAt(@NonNull Context context, long millis) {
        return context.getString(R.string.message_time_at, clock(context, millis));
    }

    /**
     * « à 14:05 par Alice », the mention under someone else's message. An unknown author (their profile has not
     * arrived yet) is written « … ».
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
     * The skeleton the system translates into a pattern for the language: {@code H} for 24 hours, {@code h} for 12
     * hours with the morning / afternoon marker.
     */
    @NonNull
    static String skeleton(boolean twentyFourHours, boolean withSeconds) {
        final String hours = twentyFourHours ? "H" : "h";
        return hours + (withSeconds ? "ms" : "m");
    }

    /**
     * Writes the instant according to the given pattern, language and time zone. It is the only place that handles a
     * {@code SimpleDateFormat}; it uses neither the context nor the device's setting, so it can be checked without
     * them.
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
        // set at each call: the kept format does not freeze the time zone of the first call
        format.setTimeZone(zone);
        return format.format(new Date(millis));
    }
}
