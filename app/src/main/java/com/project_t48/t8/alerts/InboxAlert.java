package com.project_t48.t8.alerts;

import androidx.annotation.NonNull;

import com.projectt48.T6.model.modelAlert;

/**
 * An alert filed in the Alerts section: its id (the same live and from HiF's history, so it is filed once), its kind,
 * when HiF sent it, its body (JSON, read with the T6 model of its kind) and whether the person saw it.
 *
 * <p>Stored as JSON by Gson (encrypted, erased at logout): plain fields, no record; never changed once made.
 */
public final class InboxAlert {

    private String id;
    private String type;
    private long at;
    private String body;
    private boolean read;

    /** For Gson. */
    @SuppressWarnings("unused")
    private InboxAlert() {
    }

    public InboxAlert(@NonNull String id, @NonNull String type, long at, @NonNull String body, boolean read) {
        this.id = id;
        this.type = type;
        this.at = at;
        this.body = body;
        this.read = read;
    }

    /** A verified alert of the stream or of the history, not read yet. */
    @NonNull
    public static InboxAlert of(@NonNull modelAlert alert) {
        return new InboxAlert(alert.id(), alert.type().name(), alert.at(), alert.body() == null ? "" : alert.body(), false);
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

    /** The same alert, seen: the inbox never changes an alert the screen may be reading. */
    @NonNull
    InboxAlert asRead() {
        return read ? this : new InboxAlert(id, type, at, body, true);
    }

    /** A file written by another version may lack a field: such an entry is left out. */
    boolean complete() {
        return id != null && type != null && body != null;
    }
}
