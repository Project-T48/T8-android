package com.project_t48.t8.chat;

import androidx.annotation.Nullable;

/**
 * A screen opened for one server (HiF DISCUSSION.md, owner, 2026-11-17: one path for every server). What it builds and
 * what it asks — an avatar, a dialog, a call — goes to that server, exactly as in that server's pane of the bubble:
 * {@link ServerContext#serverOf} finds it from any view of the screen.
 */
public interface ServerScreen {

    /** The context of that server's pane around this screen; {@code null} when it was opened for the main server. */
    @Nullable
    ServerContext serverContext();
}
