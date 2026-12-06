package com.project_t48.t8.shell;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumWs;

/**
 * Ce que la pastille d'état du service global, dans la barre du haut, annonce et propose (HiF
 * INTERFACE-V2-PARTIES.md, partie 3 ; avant, un bouton dans l'en-tête du tiroir).
 *
 * <h2>Pourquoi</h2>
 * {@code checkServiceGlobal} mêlait quatre branches (« connecté », « fin normale », « échec », « on ne
 * sait pas ») qui recopiaient trois fois le même écouteur « démarrer le service », prenaient leur texte
 * par position dans un tableau de ressources, et fermaient le flux depuis une méthode qui ne devait
 * que mettre un bouton à jour. La décision est ici, sans vue ni service, et se teste.
 *
 * <h2>G3 (tests du 2026-11-23, titulaire : à nettoyer et améliorer)</h2>
 * L'état n'était qu'une photo du flux et du dernier motif annoncé : « dysfonctionnel » n'existait qu'au moment de
 * l'annonce, toute relecture retombait sur « arrêté » ; rien ne disait « connexion en cours » pendant un
 * relancement, ni la reconnexion automatique de T7. L'état se lit maintenant sur cinq faits : le flux prêt, le refus
 * des clés, la reprise de T7, la dernière fin annoncée (gardée par {@link ServiceEnds} jusqu'à l'ouverture suivante
 * ou un relancement), et le service du flux qui tourne.
 */
public enum ServiceUiState {

    /** Le flux est ouvert et sa clé reçue : la pastille propose de l'arrêter. */
    CONNECTED,

    /** Le service du flux tourne, le flux n'est pas encore ouvert : on attend. */
    CONNECTING,

    /** T7 reprend un flux perdu (D7) : la perte n'est pas une fin, on attend. */
    RECONNECTING,

    /**
     * The stream has been awaited (connecting or T7 retrying) for more than {@link #STALL_MS}: the connection is
     * probably too weak; the pill offers to try again (owner, 2026-12-01: « reste constamment en connexion, aucun
     * timeout et aucune possibilité de retenter »).
     */
    STALLED,

    /**
     * HiF refuses the stream because the keys of the account are unavailable (the key lock, HiF beta-83): T8 reconnects
     * by itself; the pill offers to start the service, like a failure.
     */
    KEYS_UNAVAILABLE,

    /** Le flux a échoué, et rien ne le reprend : la pastille propose de relancer. */
    FAILED,

    /** Le flux est fermé : la pastille propose de relancer. */
    STOPPED;

    /**
     * L'état à afficher, sans rien savoir de la reprise ni du service (l'ancienne lecture : un motif {@code null}
     * retombe sur « arrêté »).
     *
     * @param ready vrai si le flux est ouvert et sa clé de session reçue
     * @param exit  le motif de fin que le flux vient d'annoncer, ou {@code null}
     */
    public static ServiceUiState of(boolean ready, @Nullable enumWs exit) {
        return of(ready, exit, false);
    }

    /**
     * @param keysRefused HiF refused the stream for the keys of the account and the keys have not come back yet
     */
    public static ServiceUiState of(boolean ready, @Nullable enumWs exit, boolean keysRefused) {
        return of(new Facts(ready, keysRefused, false, exit, false));
    }

    /**
     * Ce que l'état lit.
     *
     * @param ready          le flux est ouvert et sa clé de session reçue
     * @param keysRefused    HiF refuse le flux pour les clés du compte
     * @param retrying       T7 reprend un flux perdu
     * @param lastEnd        la dernière fin annoncée depuis l'ouverture ou le relancement, ou {@code null}
     * @param serviceRunning le service du flux tourne
     */
    public record Facts(boolean ready, boolean keysRefused, boolean retrying, @Nullable enumWs lastEnd,
                        boolean serviceRunning, long waitingMs) {

        /** Without the time the stream has been awaited ({@link ServiceWait}): never stalled. */
        public Facts(boolean ready, boolean keysRefused, boolean retrying, @Nullable enumWs lastEnd,
                     boolean serviceRunning) {
            this(ready, keysRefused, retrying, lastEnd, serviceRunning, 0L);
        }

        /** True while the stream is awaited: connecting, or T7 retrying. */
        public boolean waiting() {
            return !ready && !keysRefused && (retrying || (lastEnd != enumWs.failureExitWs && serviceRunning));
        }
    }

    /** How long the stream may be awaited before the pill says the connection is too slow and offers to try again. */
    public static final long STALL_MS = 30_000L;

    /**
     * L'état à afficher. Un échec annoncé le reste tant que rien ne reprend le flux ; un service qui tourne sans flux
     * ouvert est une connexion en cours.
     */
    @NonNull
    public static ServiceUiState of(@NonNull Facts facts) {
        if (facts.ready()) return CONNECTED;
        if (facts.keysRefused()) return KEYS_UNAVAILABLE;
        if (facts.waiting() && facts.waitingMs() >= STALL_MS) return STALLED;
        if (facts.retrying()) return RECONNECTING;
        if (facts.lastEnd() == enumWs.failureExitWs) return FAILED;
        if (facts.serviceRunning()) return CONNECTING;
        return STOPPED;
    }

    /**
     * True when T8, back in front, restarts the stream by itself (bug of 2026-12-06: « lorsque le système se met en
     * dysfonctionnel aucun mécanisme n'existe hormis le fait de couper puis redémarrer le service »). Only a failure
     * nothing takes back, and only for an account that starts its stream with T8: a stream stopped on purpose stays
     * stopped, and T7 already tries again in every waiting state.
     *
     * @param startsWithT8 the setting « start the stream with T8 »
     */
    public static boolean restartsInFront(@NonNull ServiceUiState state, boolean startsWithT8) {
        return startsWithT8 && state == FAILED;
    }

    /** Vrai quand la pastille propose de relancer le flux ; dans les autres états, on attend ou on arrête. */
    public boolean offersRestart() {
        return this == KEYS_UNAVAILABLE || this == STALLED || this == FAILED || this == STOPPED;
    }

    /**
     * Vrai si le flux qui vient d'annoncer sa fin doit être refermé de bout en bout (services
     * arrêtés, clé de session effacée). Cela ne regarde pas l'affichage : l'appelant le fait avant de
     * montrer l'état, et seulement pour une fin annoncée.
     *
     * <p>Defect D7 (tests of 2026-11-25): a loss that T7 retries is announced once too (sound, failed state), and the
     * button took it for an end: it closed the stream, stopped the services and erased the session key, and the stream
     * never came back by itself after a restart of HiF. A retried loss leaves the stream to the retries.
     *
     * @param retrying true while T7 retries the stream that was lost
     */
    public static boolean mustCloseStream(boolean ready, @Nullable enumWs exit, boolean retrying) {
        return !ready && !retrying && (exit == enumWs.normalExitWs || exit == enumWs.failureExitWs);
    }
}
