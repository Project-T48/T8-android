package com.project_t48.t8.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.enumClass.enumUrlBase;
import com.projectt48.T7.net.ServerAddress;

/**
 * The server T8 calls, from the settings: one of T8's three servers, or the address the user entered for a server of
 * their own.
 *
 * <p>Pure, to be tested alone. A « custom » server whose address is missing or cannot be read (the settings file was
 * modified by hand) falls back on {@code fallback} rather than letting T7 throw an exception at each call: the
 * settings screen never records it that way.
 */
public final class ServerChoice {

    private ServerChoice() {
    }

    /**
     * Did the installation choose a server of its own (on the master-server screen or in the settings)? A custom one
     * counts only with an address T7 accepts: otherwise {@link #baseUrl} falls back on the default server of the build.
     */
    public static boolean chosen(@Nullable enumUrlBase choice, @Nullable String custom) {
        if (choice == null) return false;
        return choice != enumUrlBase.custom || ServerAddress.check(custom).valid();
    }

    /**
     * Must T8 ask for the master server before any call (owner, 2026-11-22: nothing may call a server before it is
     * chosen)? A new installation (the flag set before the introduction), or nobody signed in and no server of its own:
     * an installation kept from an older T8, or one signed out. A signed-in account without a choice keeps the server
     * it lives on (HiF APRES-TESTS.md §7: existing installations keep their server).
     */
    public static boolean mustAskMaster(boolean pending, boolean chosen, boolean signedIn) {
        return pending || (!chosen && !signedIn);
    }

    /**
     * The base HTTPS address, ended by a slash.
     *
     * @param choice   the chosen server; {@code null} for a file that carries none
     * @param custom   the address entered for {@link enumUrlBase#custom}, or {@code null}
     * @param fallback the server of an installation that has chosen nothing
     */
    @NonNull
    public static String baseUrl(@Nullable enumUrlBase choice, @Nullable String custom, @NonNull enumUrlBase fallback) {
        if (choice == null) return fallback.getValue();
        if (choice != enumUrlBase.custom) return choice.getValue();

        final String url = ServerAddress.check(custom).url();
        return url != null ? url : fallback.getValue();
    }
}
