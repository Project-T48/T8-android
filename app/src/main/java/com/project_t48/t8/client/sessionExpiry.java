package com.project_t48.t8.client;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityCreateConnectionCompte;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T7.records.serverResponse;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Ce que fait T8 quand le serveur ne reconnaît plus la session.
 *
 * <p>Un jeton expire au plus tard trente jours après son émission, ou après une semaine sans usage.
 * T7 l'efface alors et rend le motif {@link serverResponse#REASON_SESSION} ; T8 ne traitait pas ce
 * motif : chaque appel suivant échouait sur une erreur générique, et seul un relancement de
 * l'application ramenait à l'écran de connexion.
 *
 * <p>Ici, le flux temps réel est fermé — il repose sur la même session — puis l'utilisateur est
 * ramené à la connexion, où un popup lui dit pourquoi. Le profil local est conservé : il n'y a qu'à
 * se reconnecter. La session de chat, elle, est vidée : celui qui se reconnecte peut être un autre
 * compte, qui ne doit pas trouver en mémoire les profils du premier.
 */
public final class sessionExpiry {

    /** Dit à l'écran de connexion qu'il s'ouvre sur une session perdue. */
    public static final String EXTRA_SESSION_EXPIRED = "sessionExpired";

    /**
     * Les appels en vol échouent ensemble quand la session tombe : un seul retour à la connexion
     * pour toute la rafale.
     */
    private static final long BURST_MS = 10_000;

    private static final AtomicLong lastHandled = new AtomicLong(-BURST_MS);

    private sessionExpiry() {
    }

    /** The Temple no longer knows the session (T7's rule since phase 7 of HiF T8-VERS-T7.md). */
    public static boolean isSessionLost(@Nullable String reason) {
        return com.projectt48.T7.startup.Startup.sessionLost(reason);
    }

    /**
     * Ferme le flux et ramène à l'écran de connexion. Sans effet si un retour vient d'avoir lieu.
     */
    public static void handle(@NonNull Context context) {
        final long now = SystemClock.elapsedRealtime();
        final long last = lastHandled.get();
        if (now - last < BURST_MS || !lastHandled.compareAndSet(last, now)) return;

        webSocketHiF.stop();
        T8Context.session().clear();
        context.startActivity(new Intent(context, activityCreateConnectionCompte.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .putExtra(EXTRA_SESSION_EXPIRED, true));
    }
}
