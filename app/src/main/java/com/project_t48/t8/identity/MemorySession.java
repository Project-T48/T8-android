package com.project_t48.t8.identity;

import androidx.annotation.Nullable;

import com.projectt48.T7.interfaces.sessionStorage;

/**
 * The session storage of a client of the new server during a migration: empty and in memory. Nothing of this phone's
 * session on its current server (session, renewal or device token) is ever sent to the new server.
 */
public final class MemorySession implements sessionStorage {

    private volatile String session;
    private volatile String device;

    @Nullable
    @Override
    public String sessionToken() {
        return session;
    }

    @Override
    public void sessionToken(@Nullable String token) {
        session = token;
    }

    @Nullable
    @Override
    public String deviceToken() {
        return device;
    }

    @Override
    public void deviceToken(@Nullable String token) {
        device = token;
    }
}
