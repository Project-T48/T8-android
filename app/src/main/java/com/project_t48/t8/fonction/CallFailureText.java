package com.project_t48.t8.fonction;

import android.content.res.Resources;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Ce qu'un motif d'échec de T7 veut dire, en clair. T7 rend un code court ({@code network}, {@code undecryptable},
 * {@code http-502}, ou le motif de HiF : {@code sql}, {@code var}…) ; l'écran d'erreur montre la phrase, suivie du
 * détail technique quand T7 en a signalé un pour ce point d'entrée (message de l'erreur de déchiffrement, par
 * exemple).
 */
public final class CallFailureText {

    private static final String TAG = "T7";

    /** Le dernier détail signalé par T7, par point d'entrée. */
    private static final ConcurrentHashMap<String, String> DETAILS = new ConcurrentHashMap<>();

    /** Le dernier incident, tous points d'entrée confondus : motif puis détail. */
    private static volatile String[] last = new String[2];

    private CallFailureText() {
    }

    /** L'écouteur branché sur T7 : journalise l'incident et garde son détail pour l'écran d'erreur. */
    public static void incident(@NonNull String path, @NonNull String reason, @Nullable String detail) {
        Log.w(TAG, path + " : " + reason + (detail != null ? " — " + detail : ""));
        record(path, reason, detail);
    }

    /** Garde le détail, sans journal (essais sans Android). */
    static void record(@NonNull String path, @NonNull String reason, @Nullable String detail) {
        if (detail != null) DETAILS.put(path, detail);
        else DETAILS.remove(path);
        last = new String[]{reason, detail};
    }

    /**
     * Le détail du dernier incident, s'il porte ce motif : les appels du démarrage se suivent un à un, le dernier
     * incident est donc celui de l'étape qui vient d'échouer.
     */
    @Nullable
    public static String lastDetail(@Nullable String reason) {
        final String[] current = last;
        return reason != null && reason.equals(current[0]) ? current[1] : null;
    }

    /** Le dernier détail technique signalé pour ce point d'entrée, ou {@code null}. */
    @Nullable
    public static String detail(@Nullable String path) {
        return path == null ? null : DETAILS.get(path);
    }

    /** La phrase pour ce motif, suivie du détail s'il y en a un. */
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
     * La chaîne sans argument qui explique ce motif, ou 0 pour un motif inconnu (montré tel quel) ou un code HTTP
     * (lu à part, avec son numéro). Pur : testable sans Android.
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
            // HiF Aegis (DEFENSE.md): too many searches or creations in a short time
            case "busy" -> R.string.call_failure_busy;
            default -> 0;
        };
    }
}
