package com.project_t48.t8.client;

import android.content.Context;
import android.os.Handler;
import android.widget.Toast;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;

/**
 * Le serveur est-il en maintenance ? HiF en mode d'urgence (une base injoignable, ou une maintenance demandée par
 * ses développeurs) refuse chaque appel par « maintenance » et ferme le flux ; T7 le voit et le dit ici, une fois au
 * début et une fois à la fin.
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

    /** L'écouteur branché sur T7 : appelé depuis le fil de l'appel, le message part sur le fil d'affichage. */
    static void changed(boolean nowActive, long retryAfterSeconds) {
        active = nowActive;
        final Handler handler = T8Context.getHandler();
        final Context context = T8Context.getAppContext();
        if (handler == null || context == null) return;
        handler.post(() -> Toast.makeText(context, text(context, nowActive, retryAfterSeconds), Toast.LENGTH_LONG)
                .show());
    }

    private static String text(Context context, boolean nowActive, long retryAfterSeconds) {
        if (!nowActive) return context.getString(R.string.server_maintenance_over);
        return retryAfterSeconds > 0
                ? context.getString(R.string.server_maintenance_retry, retryAfterSeconds)
                : context.getString(R.string.server_maintenance);
    }
}
