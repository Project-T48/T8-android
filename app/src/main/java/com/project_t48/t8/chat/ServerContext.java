package com.project_t48.t8.chat;

import android.content.Context;
import android.content.ContextWrapper;
import android.view.LayoutInflater;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.session.ChatSession;

/**
 * The context of the views of one server's pane in the bubble (HiF DISCUSSION.md phase 3, owner, 2026-11-17: one pane
 * per server once the bubble is open). It carries the {@link ChatServer} the pane talks to, so that what the views of
 * that pane read — an avatar, an image, a video of a message — is read on that server, with that server's session,
 * never on the main server ({@code fonction.ResourceAccess}). The views inflated through it keep it as their context.
 *
 * <p>The main server's views have no such context: nothing changes for them.
 */
public final class ServerContext extends ContextWrapper {

    @NonNull
    private final ChatServer server;
    /** The session of that pane: the profiles, groups, messages and avatars of that server only. */
    @NonNull
    private final ChatSession session;
    @Nullable
    private LayoutInflater inflater;

    public ServerContext(@NonNull Context base, @NonNull ChatServer server, @NonNull ChatSession session) {
        super(base);
        this.server = server;
        this.session = session;
    }

    @NonNull
    public ChatServer server() {
        return server;
    }

    /** The inflater of this context: the views it builds keep this context, and with it the server. */
    @Override
    public Object getSystemService(String name) {
        if (Context.LAYOUT_INFLATER_SERVICE.equals(name)) {
            if (inflater == null) inflater = LayoutInflater.from(getBaseContext()).cloneInContext(this);
            return inflater;
        }
        return super.getSystemService(name);
    }

    /** The server whose pane a context belongs to; {@code null} for the main server (no pane context around it). */
    @Nullable
    public static ChatServer serverOf(@Nullable Context context) {
        final ServerContext pane = paneOf(context);
        return pane == null ? null : pane.server;
    }

    /** The session of the pane a context belongs to; {@code null} for the main server's views. */
    @Nullable
    public static ChatSession sessionOf(@Nullable Context context) {
        final ServerContext pane = paneOf(context);
        return pane == null ? null : pane.session;
    }

    @Nullable
    private static ServerContext paneOf(@Nullable Context context) {
        Context current = context;
        while (current instanceof ContextWrapper) {
            if (current instanceof ServerContext pane) return pane;
            // a screen opened for a favourite (a survey, an event, a search result of that server)
            if (current instanceof ServerScreen screen) {
                final ServerContext held = screen.serverContext();
                if (held != null) return held;
            }
            final Context base = ((ContextWrapper) current).getBaseContext();
            if (base == current) break;
            current = base;
        }
        return null;
    }
}
