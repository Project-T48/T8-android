package com.project_t48.t8.webSocket;

import androidx.annotation.Nullable;

import com.projectt48.T7.api.stream;

/**
 * Whether a close of the stream is T7 saying it renewed the session HiF refused, and whether T8 may reopen at once.
 *
 * <p>Defect D7 (tests of 2026-11-24): after a restart of HiF, the first stream opened with a token from before the
 * restart is refused; T7 renews the session and reports {@code 1013 sessionRenewed}. T8 took it for a loss: an end
 * announced to the screens and the bubble, the services stopped, then the reconnection reopened everything. The
 * stream now reopens at once with the new token, silently.
 *
 * <p>Only once before the stream is established: a second renewal in a row goes the ordinary way (announced loss,
 * timer), so that a token HiF keeps refusing, or a renewal the server did not answer, cannot loop.
 */
final class RenewedReopen {

    private boolean used = false;

    /** True when the close is T7's « session renewed, try again ». */
    static boolean isRenewal(int code, @Nullable String reason) {
        return code == stream.CLOSE_RETRY && stream.REASON_RENEWED.equals(reason);
    }

    /**
     * @return true when this close is a renewal and the immediate reopen has not been used since the stream was last
     * established; the reopen is then counted
     */
    synchronized boolean claim(int code, @Nullable String reason) {
        if (!isRenewal(code, reason) || used) return false;
        used = true;
        return true;
    }

    /** True when the immediate reopen was already used and not cleared since. */
    synchronized boolean used() {
        return used;
    }

    /** The stream is established (its session key came), or the user started it again: a new reopen is allowed. */
    synchronized void reset() {
        used = false;
    }
}
