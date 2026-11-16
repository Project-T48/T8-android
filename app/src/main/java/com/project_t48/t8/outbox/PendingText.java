package com.project_t48.t8.outbox;

import androidx.annotation.NonNull;

/**
 * A text written in a group that HiF has not recorded yet: kept on the phone (encrypted, erased at logout) until
 * it is, with its own id and date, so that sending it again records the same message (HiF {@code MessageRecord}).
 *
 * <p>Stored as JSON by Gson: plain fields, no record.
 */
public final class PendingText {

    private String idGroup;
    private String idUser;
    private String idMessage;
    private String text;
    private long date;
    /** Already relayed on the stream to the members connected: not relayed again once recorded. */
    private boolean relayed;

    /** For Gson. */
    @SuppressWarnings("unused")
    private PendingText() {
    }

    public PendingText(@NonNull String idGroup, @NonNull String idUser, @NonNull String idMessage,
                       @NonNull String text, long date, boolean relayed) {
        this.idGroup = idGroup;
        this.idUser = idUser;
        this.idMessage = idMessage;
        this.text = text;
        this.date = date;
        this.relayed = relayed;
    }

    public String idGroup() {
        return idGroup;
    }

    public String idUser() {
        return idUser;
    }

    public String idMessage() {
        return idMessage;
    }

    public String text() {
        return text;
    }

    public long date() {
        return date;
    }

    public boolean relayed() {
        return relayed;
    }

    /** A file written by another version may lack a field: such an entry cannot be sent and is dropped. */
    boolean complete() {
        return idGroup != null && idUser != null && idMessage != null && text != null;
    }
}
