package com.project_t48.t8.identity;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

/**
 * The move the old master signed (step 5 of a migration), kept until the new server accepts it (step 6). The old
 * master has let the account go and closed its sessions: without this the account would be left between two
 * servers. A public link of the identity's chain (secondaries receive it in every entry), so it is kept in a device
 * file that survives the logout, not with the account's secrets.
 *
 * <p>Stored as JSON by Gson: plain fields, no record.
 */
public final class PendingMove {

    private String server;
    private ArrayList<String> documents;

    /** For Gson. */
    @SuppressWarnings("unused")
    private PendingMove() {
    }

    public PendingMove(@NonNull String server, @NonNull List<String> documents) {
        this.server = server;
        this.documents = new ArrayList<>(documents);
    }

    /** The new server's address (its base URL, as T8 calls it). */
    public String server() {
        return server;
    }

    public List<String> documents() {
        return documents == null ? List.of() : List.copyOf(documents);
    }

    /** A file written by another version may lack a field: such a move cannot be carried. */
    boolean complete() {
        return server != null && !server.isEmpty() && documents != null && !documents.isEmpty();
    }
}
