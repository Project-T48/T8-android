package com.project_t48.t8.client;

import android.content.Context;
import android.os.Handler;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.projectt48.T7.chat.TempleKey;

/**
 * Le serveur est-il en maintenance ? HiF dont les portes sont fermées (un seul état, HiF APRES-TESTS.md §26 : une base
 * perdue, des cercles hors de la liste fixe, ou une maintenance) refuse chaque appel par « maintenance » et ferme le
 * flux ; T7 le voit et le dit ici, une fois au début et une fois à la fin.
 *
 * <p>One state per server (owner, 2026-11-22): the main server and each other instance, each with its own client;
 * the message of another instance carries its name.
 *
 * <p>When the administration told an end, the message says until when; past it, that the maintenance goes on (HiF
 * stays closed until the administration reopens).
 *
 * <p>L'utilisateur le lit dans un message bref (« serveur en maintenance, T8 réessaie seul »), puis dans le texte
 * d'erreur des appels refusés ({@code CallFailureText}). Rien n'est à faire de sa part : le flux se reconnecte seul,
 * et sa réouverture — comme la première réponse ordinaire — met fin à la maintenance.
 */
public final class ServerMaintenance {

    /** The servers under maintenance: {@code ""} for the main server, else an instance's canonical address. */
    private static final java.util.Set<String> ACTIVE = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private ServerMaintenance() {
    }

    /** Le serveur principal a-t-il répondu « maintenance » à son dernier appel ? */
    public static boolean active() {
        return ACTIVE.contains("");
    }

    /** The same for {@code server} ({@code ""} or {@code null}: the main server). */
    public static boolean active(@androidx.annotation.Nullable String server) {
        return ACTIVE.contains(key(server));
    }

    /** L'écouteur branché sur le client T7 du serveur principal. */
    static void changed(boolean nowActive, long retryAfterSeconds, long until) {
        changed("", nowActive, retryAfterSeconds, until);
    }

    /**
     * The listener on the T7 client of {@code server}: called from the call's thread, the message goes on the display
     * thread, with the instance's name for another server.
     *
     * @param until the end the administration told, in milliseconds since the epoch; 0 when none
     */
    public static void changed(@androidx.annotation.Nullable String server, boolean nowActive, long retryAfterSeconds,
                               long until) {
        final String key = key(server);
        if (nowActive) ACTIVE.add(key);
        else ACTIVE.remove(key);
        final Handler handler = T8Context.getHandler();
        final Context context = T8Context.getAppContext();
        if (handler == null || context == null) return;
        final long now = System.currentTimeMillis();
        handler.post(() -> {
            final String text = text(context, nowActive, retryAfterSeconds, until, now);
            fonctionSnackBarService.make(context, key.isEmpty() ? text : context.getString(R.string.server_maintenance_of,
                    com.project_t48.t8.instances.InstanceIdentityView.title(server), text), Snackbar.LENGTH_LONG).show();
        });
    }

    @androidx.annotation.NonNull
    private static String key(@androidx.annotation.Nullable String server) {
        return server == null || server.isBlank() ? "" : TempleKey.server(server);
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
