package com.project_t48.t8.alerts;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelAlert;

/**
 * An alert filed in the Alerts section: its id (the same live and from HiF's history, so it is filed once), its kind,
 * when HiF sent it, its body (JSON, read with the T6 model of its kind) and whether the person saw it.
 *
 * <p>An alert of a favourite instance (HiF APRES-TESTS.md §21) carries the public address of that server, and its id is
 * keyed by (address, id): two servers may give the same id to two alerts.
 *
 * <p>Stored as JSON by Gson (encrypted, erased at logout): plain fields, no record; never changed once made.
 */
public final class InboxAlert {

    private String id;
    private String type;
    private long at;
    private String body;
    private boolean read;
    /** The public address of the instance it came from; {@code null} for the main server. */
    private String server;

    /** For Gson. */
    @SuppressWarnings("unused")
    private InboxAlert() {
    }

    public InboxAlert(@NonNull String id, @NonNull String type, long at, @NonNull String body, boolean read) {
        this(id, type, at, body, read, null);
    }

    public InboxAlert(@NonNull String id, @NonNull String type, long at, @NonNull String body, boolean read,
                      @Nullable String server) {
        this.id = id;
        this.type = type;
        this.at = at;
        this.body = body;
        this.read = read;
        this.server = server == null || server.isBlank() ? null : com.project_t48.t8.instances.InstanceKey.server(server);
    }

    /** A verified alert of the stream or of the history, not read yet. */
    @NonNull
    public static InboxAlert of(@NonNull modelAlert alert) {
        return of(alert, null);
    }

    /** A verified alert of the instance {@code server} ({@code null}: the main server), not read yet. */
    @NonNull
    public static InboxAlert of(@NonNull modelAlert alert, @Nullable String server) {
        final String id = alert.id() == null ? "" : alert.id();
        return new InboxAlert(com.project_t48.t8.instances.InstanceKey.of(server, id), alert.type().name(), alert.at(),
                alert.body() == null ? "" : alert.body(), false, server);
    }

    public String id() {
        return id;
    }

    /** The name of its {@code enumAlertType}. */
    public String type() {
        return type;
    }

    public long at() {
        return at;
    }

    public String body() {
        return body;
    }

    public boolean read() {
        return read;
    }

    /** The instance it came from, its address canonical; {@code null} for the main server. */
    @Nullable
    public String server() {
        return server;
    }

    /** The same alert, seen: the inbox never changes an alert the screen may be reading. */
    @NonNull
    InboxAlert asRead() {
        return read ? this : new InboxAlert(id, type, at, body, true, server);
    }

    /** A file written by another version may lack a field: such an entry is left out. */
    boolean complete() {
        return id != null && type != null && body != null;
    }
}
