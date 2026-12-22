package com.project_t48.t8.shell;

import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumWs;

/**
 * The last announced end of the stream, kept for the process (G3): the state pill reads it at each pass, instead of
 * only seeing it at the moment of the announcement. It is erased when the stream opens or when the user restarts it.
 */
public final class ServiceEnds {

    @Nullable
    private static volatile enumWs last;

    private ServiceEnds() {
    }

    /**
     * Keeps an announced end ({@link enumWs#normalExitWs} or {@link enumWs#failureExitWs}); any other reason is not
     * one.
     */
    public static void announced(@Nullable enumWs exit) {
        if (exit == enumWs.normalExitWs || exit == enumWs.failureExitWs) last = exit;
    }

    /** The stream is open, or the user restarts it: the past end no longer says anything. */
    public static void forget() {
        last = null;
    }

    @Nullable
    public static enumWs last() {
        return last;
    }
}
