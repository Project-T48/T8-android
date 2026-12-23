package com.project_t48.t8.fonction;

import android.content.res.Resources;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;

import java.util.concurrent.ConcurrentHashMap;

/**
 * What a T7 failure reason means, in plain words. T7 returns a short code ({@code network}, {@code undecryptable},
 * {@code http-502}, or HiF's reason: {@code sql}, {@code var}…); the error screen shows the sentence, followed by the
 * technical detail when T7 reported one for this entry point (the message of the decryption error, for instance).
 */
public final class CallFailureText {

    private static final String TAG = "T7";

    /** The last detail reported by T7, by entry point. */
    private static final ConcurrentHashMap<String, String> DETAILS = new ConcurrentHashMap<>();

    /** The last incident, all entry points together: reason then detail. */
    private static volatile String[] last = new String[2];

    private CallFailureText() {
    }

    /** The listener plugged into T7: logs the incident and keeps its detail for the error screen. */
    public static void incident(@NonNull String path, @NonNull String reason, @Nullable String detail) {
        Log.w(TAG, path + " : " + reason + (detail != null ? " — " + detail : ""));
        record(path, reason, detail);
    }

    /** Keeps the detail, without a log (tests without Android). */
    static void record(@NonNull String path, @NonNull String reason, @Nullable String detail) {
        if (detail != null) DETAILS.put(path, detail);
        else DETAILS.remove(path);
        last = new String[]{reason, detail};
    }

    /**
     * The detail of the last incident, if it carries this reason: the startup calls follow one another, so the last
     * incident is that of the step that has just failed.
     */
    @Nullable
    public static String lastDetail(@Nullable String reason) {
        final String[] current = last;
        return reason != null && reason.equals(current[0]) ? current[1] : null;
    }

    /** The last technical detail reported for this entry point, or {@code null}. */
    @Nullable
    public static String detail(@Nullable String path) {
        return path == null ? null : DETAILS.get(path);
    }

    /** The sentence for this reason, followed by the detail if there is one. */
    @NonNull
    public static String of(@NonNull Resources resources, @Nullable String reason, @Nullable String detail) {
        return join(sentence(resources, reason), detail);
    }

    /**
     * The sentence, then the detail on its own line unless it only repeats the sentence. Defect D6 (tests of
     * 2026-11-24): « Serveur injoignable : vérifiez la connexion internet. » was followed by T7's « serveur
     * injoignable ». Pure: testable without Android.
     */
    @NonNull
    static String join(@NonNull String sentence, @Nullable String detail) {
        if (detail == null || detail.isBlank()) return sentence;
        final String said = plain(sentence);
        final String added = plain(detail);
        // whole words only: a detail « net » is not a repeat of « internet »
        return added.isEmpty() || (" " + said + " ").contains(" " + added + " ") ? sentence : sentence + "\n" + detail;
    }

    /** Lower case letters and digits only, one space between words: « Serveur injoignable ! » reads « serveur injoignable ». */
    @NonNull
    private static String plain(@NonNull String text) {
        return text.toLowerCase(java.util.Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    @NonNull
    static String sentence(@NonNull Resources resources, @Nullable String reason) {
        if ("http-503".equals(reason) && com.project_t48.t8.client.ServerMaintenance.active()) {
            return resources.getString(R.string.call_failure_maintenance);
        }
        if (reason != null && reason.startsWith("http-")) {
            return resources.getString(R.string.call_failure_http, reason.substring("http-".length()));
        }
        final int id = sentenceId(reason);
        if (id == 0) return resources.getString(R.string.call_failure_other, reason == null ? "unknown" : reason);
        return resources.getString(id);
    }

    /**
     * The string without argument that explains this reason, or 0 for an unknown reason (shown as is) or an HTTP code
     * (read separately, with its number). Pure: testable without Android.
     */
    static int sentenceId(@Nullable String reason) {
        if (reason == null || reason.startsWith("http-")) return 0;
        return switch (reason) {
            case "network" -> R.string.call_failure_network;
            case "session" -> R.string.call_failure_session;
            case "undecryptable" -> R.string.call_failure_undecryptable;
            case "malformed" -> R.string.call_failure_malformed;
            case "unreadable" -> R.string.call_failure_unreadable;
            case "sql" -> R.string.call_failure_sql;
            case "connexion" -> R.string.call_failure_connexion;
            case "var" -> R.string.call_failure_var;
            case "deprecated" -> R.string.call_failure_deprecated;
            // HiF OriginFilter (APRES-TESTS.md §20, §22): another server answers at this address
            case "wrongServer" -> R.string.call_failure_wrong_server;
            // the last tier excludes the account from this server (HiF UNDERGROUND.md §6.1)
            case "excluded" -> R.string.excluded_plain;
            // HiF Aegis (DEFENSE.md): too many searches or creations in a short time
            case "busy" -> R.string.call_failure_busy;
            default -> 0;
        };
    }
}
