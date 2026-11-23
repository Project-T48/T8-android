package com.project_t48.t8.report;

import androidx.annotation.NonNull;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Masks what must never leave the phone in a shared problem report: session and renewal tokens, signed documents,
 * passwords, secrets. The report is shared by hand, often in a chat, so every log line is scrubbed even though T8
 * does not write those values to its log: a library, or a future line, could.
 */
public final class LogScrubber {

    /** What replaces a masked value. */
    public static final String MASK = "•••";

    /** A T10 renewal token ({@code t10r_…}). */
    private static final Pattern RENEWAL = Pattern.compile("t10r_[A-Za-z0-9_\\-.]+");
    /** A compact JWS or JWT: three base64url parts, the first one starting a JSON object. */
    private static final Pattern JWS = Pattern.compile("eyJ[A-Za-z0-9_\\-]+\\.[A-Za-z0-9_\\-]+\\.[A-Za-z0-9_\\-]*");
    /** An authorization header value. */
    private static final Pattern BEARER = Pattern.compile("(?i)(bearer\\s+)[A-Za-z0-9_\\-.=+/]+");
    /** A named value: {@code token=…}, {@code "password":"…"}, {@code secret: …} (an authorization header: above). */
    private static final Pattern NAMED = Pattern.compile(
            "(?i)((?:token|password|passwd|secret|apikey|api_key)\"?\\s*[=:]\\s*\"?)([^\\s\",;&\\}]+)");

    private LogScrubber() {
    }

    /** The line with every secret masked; the rest of the line is kept as it is. */
    @NonNull
    public static String scrub(@NonNull String line) {
        String result = RENEWAL.matcher(line).replaceAll(MASK);
        result = JWS.matcher(result).replaceAll(MASK);
        result = BEARER.matcher(result).replaceAll("$1" + Matcher.quoteReplacement(MASK));
        result = NAMED.matcher(result).replaceAll("$1" + Matcher.quoteReplacement(MASK));
        return result;
    }
}
