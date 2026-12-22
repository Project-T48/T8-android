package com.project_t48.t8.shell;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumWs;

/**
 * What the state pill of the global service, in the top bar, announces and offers (HiF INTERFACE-V2-PARTIES.md, part
 * 3; before, a button in the drawer's header).
 *
 * <h2>Why</h2>
 * {@code checkServiceGlobal} mixed four branches (« connected », « normal end », « failure », « unknown ») that
 * copied the same « start the service » listener three times, took their text by position in a resource array, and
 * closed the stream from a method that was only meant to update a button. The decision is here, without a view or a
 * service, and can be tested.
 *
 * <h2>G3 (tests of 2026-11-23, owner: to be cleaned and improved)</h2>
 * The state was only a snapshot of the stream and of the last announced reason: « dysfonctionnel » only existed at
 * the moment of the announcement, any re-read fell back on « arrêté »; nothing said « connexion en cours » during a
 * restart, nor T7's automatic reconnection. The state is now read from five facts: the stream ready, the refusal of
 * the keys, T7's resume, the last announced end (kept by {@link ServiceEnds} until the next opening or a restart),
 * and the stream's service running.
 */
public enum ServiceUiState {

    /** The stream is open and its key received: the pill offers to stop it. */
    CONNECTED,

    /** The stream's service is running, the stream is not open yet: wait. */
    CONNECTING,

    /** T7 is resuming a lost stream (D7): the loss is not an end, wait. */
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

    /** The stream failed, and nothing is resuming it: the pill offers to restart. */
    FAILED,

    /** The stream is closed: the pill offers to restart. */
    STOPPED;

    /**
     * The state to display, knowing nothing of the resume or the service (the old reading: a {@code null} reason
     * falls back on « arrêté »).
     *
     * @param ready true if the stream is open and its session key received
     * @param exit  the end reason the stream has just announced, or {@code null}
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
     * What the state reads.
     *
     * @param ready          the stream is open and its session key received
     * @param keysRefused    HiF refuses the stream because of the account's keys
     * @param retrying       T7 is resuming a lost stream
     * @param lastEnd        the last end announced since the opening or the restart, or {@code null}
     * @param serviceRunning the stream's service is running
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
     * The state to display. An announced failure stays so as long as nothing resumes the stream; a service running
     * without an open stream is a connection in progress.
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

    /** True when the pill offers to restart the stream; in the other states, one waits or stops. */
    public boolean offersRestart() {
        return this == KEYS_UNAVAILABLE || this == STALLED || this == FAILED || this == STOPPED;
    }

    /**
     * True if the stream that has just announced its end must be closed from end to end (services
     * stopped, session key erased). This does not concern the display: the caller does it before
     * showing the state, and only for an announced end.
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
