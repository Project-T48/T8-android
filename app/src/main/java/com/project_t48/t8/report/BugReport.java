package com.project_t48.t8.report;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * The text of a problem report (owner, 2026-11-16): what HiF's TEST-APPAREIL.md asks of every bug — the device, the
 * version, the time, the server, the log lines — then what the person wrote. French, since people read it.
 */
public final class BugReport {

    /** At most this many log lines: the end of the log, where the problem is. */
    public static final int MAX_LOG_LINES = 800;

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss xxx");

    /**
     * What the phone says about itself when the report is made.
     *
     * @param device     maker and model
     * @param screen     size and density, as written in the report
     * @param language   the language tag of the phone
     * @param server     the HiF address T8 calls
     * @param streamOpen whether the real-time stream is open
     * @param account    the account signed in, {@code null} or empty for none
     */
    public record Facts(@NonNull String versionName, int versionCode, @NonNull String device, int sdk,
                        @NonNull String screen, @NonNull String language, @NonNull String server, boolean streamOpen,
                        @Nullable String account) {
    }

    private BugReport() {
    }

    /** The subject of the share: the version first, which is what tells two builds apart. */
    @NonNull
    public static String subject(@NonNull Facts facts) {
        return "Rapport T8 " + facts.versionName() + " (" + facts.versionCode() + ")";
    }

    /**
     * The facts and the description, without the log: the body a chat or a mail shows at once.
     *
     * @param screenshot whether a screenshot goes with the report
     */
    @NonNull
    public static String summary(@NonNull Facts facts, @NonNull ZonedDateTime at, @Nullable String description,
                                 boolean screenshot) {
        final String written = description == null ? "" : description.strip();
        final String account = facts.account() == null || facts.account().isBlank() ? "aucun" : facts.account();
        return "Rapport de problème T8\n"
                + "Heure : " + TIME.format(at) + " (" + at.getZone().getId() + ")\n"
                + "Version : " + facts.versionName() + " (" + facts.versionCode() + ")\n"
                + "Appareil : " + facts.device() + ", Android API " + facts.sdk() + ", " + facts.screen()
                + ", langue " + facts.language() + "\n"
                + "Serveur : " + facts.server() + "\n"
                + "Flux : " + (facts.streamOpen() ? "ouvert" : "fermé") + "\n"
                + "Compte : " + account + "\n"
                + "Capture d'écran : " + (screenshot ? "jointe" : "non jointe") + "\n"
                + "\n"
                + "Ce qui s'est passé :\n"
                + (written.isEmpty() ? "(rien d'écrit)" : written) + "\n";
    }

    /**
     * The whole report: the summary, then the end of the log with every secret masked.
     *
     * @param log the log lines, oldest first; {@code null} when the person chose not to join it
     */
    @NonNull
    public static String text(@NonNull Facts facts, @NonNull ZonedDateTime at, @Nullable String description,
                              @Nullable List<String> log, boolean screenshot) {
        final StringBuilder text = new StringBuilder(summary(facts, at, description, screenshot)).append('\n');
        if (log == null) return text.append("Journal : non joint\n").toString();
        final List<String> kept = log.size() > MAX_LOG_LINES ? log.subList(log.size() - MAX_LOG_LINES, log.size()) : log;
        text.append("Journal (").append(kept.size()).append(" dernières lignes, secrets masqués) :\n");
        for (String line : kept) text.append(LogScrubber.scrub(line)).append('\n');
        return text.toString();
    }
}
