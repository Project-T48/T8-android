package com.project_t48.t8.shell;

/**
 * What the server polling remembers from one pass to the next so as to announce nothing twice, and the period between
 * two passes.
 *
 * <h2>Why</h2>
 * Polled every thirty seconds, the server was badly reported in two ways (AC-04): offline, each attempt stacked the
 * same error card; as long as the application was older than the server, the « nouvelle version » window came back at
 * each poll. Both rules hold here, without a network or a screen, and can be tested.
 *
 * <p>The state is that of a screen: it starts from zero again with it. This is intended for the error (the banner
 * that carries it starts empty again); for the version, the window may therefore come back once after a rotation,
 * thirty seconds later.
 *
 * <p>No lock: the state is only touched by the display thread, where {@code t8Call} gives its answers.
 */
public final class ServerPollState {

    /**
     * The default period, when the setting gives no valid one.
     */
    static final int DEFAULT_SECONDS = 30;

    private static final int NO_VERSION = -1;

    private boolean lastFailed;
    private int announcedVersion = NO_VERSION;

    /**
     * The polling period, in milliseconds.
     *
     * @param refreshSeconds the user's setting; zero or less (setting missing, or damaged: a negative period made
     *         {@code Timer.scheduleAtFixedRate} throw) gives the default period
     */
    public static long periodMillis(int refreshSeconds) {
        return (refreshSeconds <= 0 ? DEFAULT_SECONDS : refreshSeconds) * 1000L;
    }

    /**
     * The server answered: a later failure will be announced again.
     */
    public void onSuccess() {
        lastFailed = false;
    }

    /**
     * The server did not answer.
     *
     * @return true if this failure is to be announced: it is the first since the last answer
     */
    public boolean onFailure() {
        if (lastFailed) return false;
        lastFailed = true;
        return true;
    }

    /**
     * Decides whether the « nouvelle version » window is to be shown, and notes that it has been.
     *
     * @param installed the application's version number
     * @param server    the version number the server has just announced
     * @return true if the server is more recent and that version has not already been announced
     */
    public boolean announceVersion(int installed, int server) {
        if (installed >= server || announcedVersion == server) return false;
        announcedVersion = server;
        return true;
    }
}
