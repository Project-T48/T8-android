package com.project_t48.t8.client;

import android.content.Context;
import android.os.Handler;
import android.widget.Toast;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;

/**
 * Le serveur est-il en maintenance ? HiF en mode d'urgence (une base injoignable, ou une maintenance demandée par
 * ses développeurs) ou sous une maintenance de son administration (HiF APRES-TESTS.md §13) refuse chaque appel par
 * « maintenance » et ferme le flux ; T7 le voit et le dit ici, une fois au début et une fois à la fin.
 *
 * <p>When the administration told an end, the message says until when; past it, that the maintenance goes on (HiF
 * stays closed until the administration reopens).
 *
 * <p>L'utilisateur le lit dans un message bref (« serveur en maintenance, T8 réessaie seul »), puis dans le texte
 * d'erreur des appels refusés ({@code CallFailureText}). Rien n'est à faire de sa part : le flux se reconnecte seul,
 * et sa réouverture — comme la première réponse ordinaire — met fin à la maintenance.
 */
public final class ServerMaintenance {

    private static volatile boolean active;

    private ServerMaintenance() {
    }

    /** Le serveur a-t-il répondu « maintenance » à son dernier appel ? */
    public static boolean active() {
        return active;
    }

    /**
     * L'écouteur branché sur T7 : appelé depuis le fil de l'appel, le message part sur le fil d'affichage.
     *
     * @param until the end the administration told, in milliseconds since the epoch; 0 when none
     */
    static void changed(boolean nowActive, long retryAfterSeconds, long until) {
        active = nowActive;
        final Handler handler = T8Context.getHandler();
        final Context context = T8Context.getAppContext();
        if (handler == null || context == null) return;
        final long now = System.currentTimeMillis();
        handler.post(() -> Toast.makeText(context, text(context, nowActive, retryAfterSeconds, until, now),
                Toast.LENGTH_LONG).show());
    }

    /** What the message says. */
    enum Kind {
        /** The server serves again. */
        over,
        /** Under maintenance until the end told. */
        until,
        /** Past the end told: it goes on until the administration reopens. */
        longer,
        /** Under maintenance, with a time before the next try of the server. */
        retry,
        /** Under maintenance, nothing more said. */
        plain
    }

    static Kind kind(boolean nowActive, long retryAfterSeconds, long until, long now) {
        if (!nowActive) return Kind.over;
        if (until > 0) return until > now ? Kind.until : Kind.longer;
        return retryAfterSeconds > 0 ? Kind.retry : Kind.plain;
    }

    private static String text(Context context, boolean nowActive, long retryAfterSeconds, long until, long now) {
        return switch (kind(nowActive, retryAfterSeconds, until, now)) {
            case over -> context.getString(R.string.server_maintenance_over);
            case until -> context.getString(R.string.server_maintenance_until, MaintenanceNotice.when(until, now));
            case longer -> context.getString(R.string.server_maintenance_longer);
            case retry -> context.getString(R.string.server_maintenance_retry, retryAfterSeconds);
            case plain -> context.getString(R.string.server_maintenance);
        };
    }
}
