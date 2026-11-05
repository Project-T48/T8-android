package com.project_t48.t8.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

/**
 * L'adresse d'un serveur HiF que l'utilisateur a saisie lui-même (un serveur à lui, décentralisé), lue et
 * ramenée à la forme que T7 attend : {@code https://hôte[:port]/}.
 *
 * <p>Ce qui est accepté : un nom d'hôte, une adresse IPv4 ou une adresse IPv6 entre crochets, avec ou sans
 * {@code https://}, avec un port facultatif ({@code :443} est omis, c'est celui de HTTPS), avec ou sans barre
 * oblique finale. Tout le reste est refusé avec la raison, pour que l'écran puisse la dire :
 * <ul>
 *   <li>{@code http://} et tout autre schéma — T7 refuse une adresse en clair (la charge chiffrée emporte sa
 *       propre clé, c'est TLS qui la protège), et saisir autre chose ici ne le contournerait pas ;</li>
 *   <li>un chemin, une requête, un fragment : T8 appelle des chemins à la racine du serveur ;</li>
 *   <li>un identifiant ({@code nom@hôte}) : il ne servirait qu'à tromper sur l'hôte réellement joint.</li>
 * </ul>
 *
 * <p>Pure : ni Android ni réseau, pour être testée seule. Elle ne dit pas que le serveur répond, ni que son
 * certificat sera accepté par le téléphone.
 */
public final class ServerAddress {

    /** Pourquoi une adresse est refusée. */
    public enum Problem {
        /** Rien de saisi. */
        EMPTY,
        /** Un schéma autre que {@code https}. */
        NOT_HTTPS,
        /** Un {@code nom@} devant l'hôte. */
        USER_INFO,
        /** Un chemin, une requête ou un fragment après l'hôte. */
        PATH,
        /** Un hôte qui n'en est pas un. */
        HOST,
        /** Un port qui n'est pas un nombre de 1 à 65535. */
        PORT
    }

    /**
     * Le résultat : l'adresse ramenée à sa forme, ou le problème — l'un des deux seulement.
     */
    public record Result(@Nullable String url, @Nullable Problem problem) {
        public boolean valid() {
            return url != null;
        }
    }

    private static final String SCHEME = "https://";
    private static final int HTTPS_PORT = 443;
    private static final int MAX_HOST = 253;
    private static final int MAX_LABEL = 63;

    private ServerAddress() {
    }

    /**
     * Lit une adresse saisie.
     */
    @NonNull
    public static Result check(@Nullable String input) {
        String text = input == null ? "" : input.trim();
        if (text.isEmpty()) return refused(Problem.EMPTY);

        final int scheme = text.indexOf("://");
        if (scheme >= 0) {
            if (!text.substring(0, scheme).equalsIgnoreCase("https")) return refused(Problem.NOT_HTTPS);
            text = text.substring(scheme + 3);
        }
        if (text.endsWith("/")) text = text.substring(0, text.length() - 1);
        if (text.isEmpty()) return refused(Problem.HOST);
        if (text.indexOf('/') >= 0 || text.indexOf('?') >= 0 || text.indexOf('#') >= 0) return refused(Problem.PATH);
        if (text.indexOf('@') >= 0) return refused(Problem.USER_INFO);
        for (int i = 0; i < text.length(); i++) {
            if (Character.isWhitespace(text.charAt(i))) return refused(Problem.HOST);
        }

        final String host;
        final String port;
        if (text.startsWith("[")) {
            final int close = text.indexOf(']');
            if (close < 0) return refused(Problem.HOST);
            host = text.substring(1, close);
            final String after = text.substring(close + 1);
            if (!after.isEmpty() && !after.startsWith(":")) return refused(Problem.HOST);
            port = after.isEmpty() ? null : after.substring(1);
            if (!isIpv6(host)) return refused(Problem.HOST);
        } else {
            final int colon = text.lastIndexOf(':');
            host = colon < 0 ? text : text.substring(0, colon);
            port = colon < 0 ? null : text.substring(colon + 1);
            // une adresse IPv6 sans crochets : le dernier groupe passerait pour un port
            if (host.indexOf(':') >= 0) return refused(Problem.HOST);
            if (!isIpv4(host) && !isHostname(host)) return refused(Problem.HOST);
        }

        int number = HTTPS_PORT;
        if (port != null) {
            if (port.isEmpty() || port.length() > 5 || !port.chars().allMatch(c -> c >= '0' && c <= '9')) {
                return refused(Problem.PORT);
            }
            number = Integer.parseInt(port);
            if (number < 1 || number > 65535) return refused(Problem.PORT);
        }

        final String shown = host.indexOf(':') >= 0 ? "[" + host.toLowerCase(Locale.ROOT) + "]" : host.toLowerCase(Locale.ROOT);
        return new Result(SCHEME + shown + (number == HTTPS_PORT ? "" : ":" + number) + "/", null);
    }

    /**
     * La partie « hôte[:port] » d'une adresse déjà ramenée à sa forme, pour l'afficher sans le schéma.
     */
    @NonNull
    public static String authority(@NonNull String url) {
        String text = url.startsWith(SCHEME) ? url.substring(SCHEME.length()) : url;
        if (text.endsWith("/")) text = text.substring(0, text.length() - 1);
        return text;
    }

    private static Result refused(Problem problem) {
        return new Result(null, problem);
    }

    private static boolean isIpv4(String host) {
        final String[] parts = host.split("\\.", -1);
        if (parts.length != 4) return false;
        for (String part : parts) {
            if (part.isEmpty() || part.length() > 3 || !part.chars().allMatch(c -> c >= '0' && c <= '9')) return false;
            if (Integer.parseInt(part) > 255) return false;
        }
        return true;
    }

    /**
     * Un nom : des étiquettes de lettres, chiffres et traits d'union, séparées par des points. Une suite de
     * chiffres et de points qui n'est pas une IPv4 ({@code 1.2.3}, {@code 999.1.1.1}) n'en est pas un.
     */
    private static boolean isHostname(String host) {
        if (host.isEmpty() || host.length() > MAX_HOST) return false;
        if (host.chars().allMatch(c -> (c >= '0' && c <= '9') || c == '.')) return false;
        for (String label : host.split("\\.", -1)) {
            if (label.isEmpty() || label.length() > MAX_LABEL) return false;
            if (label.startsWith("-") || label.endsWith("-")) return false;
            for (int i = 0; i < label.length(); i++) {
                final char c = label.charAt(i);
                final boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '-';
                if (!ok) return false;
            }
        }
        return true;
    }

    /** Une IPv6 en groupes hexadécimaux, avec au plus un {@code ::}. Les formes mêlées à de l'IPv4 sont refusées. */
    private static boolean isIpv6(String host) {
        if (host.isEmpty() || host.indexOf(':') < 0) return false;
        final int gap = host.indexOf("::");
        if (gap >= 0 && host.indexOf("::", gap + 1) >= 0) return false;

        final int groups;
        if (gap < 0) {
            groups = countGroups(host);
            return groups == 8;
        }
        final String before = host.substring(0, gap);
        final String after = host.substring(gap + 2);
        final int head = before.isEmpty() ? 0 : countGroups(before);
        final int tail = after.isEmpty() ? 0 : countGroups(after);
        if (head < 0 || tail < 0) return false;
        // « :: » remplace au moins un groupe
        return head + tail <= 7;
    }

    /** Le nombre de groupes d'une suite {@code a:b:c}, ou -1 si l'un n'est pas de 1 à 4 chiffres hexadécimaux. */
    private static int countGroups(String run) {
        final String[] groups = run.split(":", -1);
        for (String group : groups) {
            if (group.isEmpty() || group.length() > 4) return -1;
            for (int i = 0; i < group.length(); i++) {
                if (Character.digit(group.charAt(i), 16) < 0) return -1;
            }
        }
        return groups.length;
    }
}
