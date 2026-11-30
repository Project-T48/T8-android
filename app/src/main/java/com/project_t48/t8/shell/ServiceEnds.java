package com.project_t48.t8.shell;

import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumWs;

/**
 * La dernière fin du flux annoncée, gardée pour le processus (G3) : la pastille d'état la relit à chaque passage, au
 * lieu de ne la voir qu'au moment de l'annonce. Elle s'efface quand le flux s'ouvre ou quand l'utilisateur relance.
 */
public final class ServiceEnds {

    @Nullable
    private static volatile enumWs last;

    private ServiceEnds() {
    }

    /** Garde une fin annoncée ({@link enumWs#normalExitWs} ou {@link enumWs#failureExitWs}) ; un autre motif n'en est pas une. */
    public static void announced(@Nullable enumWs exit) {
        if (exit == enumWs.normalExitWs || exit == enumWs.failureExitWs) last = exit;
    }

    /** Le flux est ouvert, ou l'utilisateur relance : la fin passée ne dit plus rien. */
    public static void forget() {
        last = null;
    }

    @Nullable
    public static enumWs last() {
        return last;
    }
}
