package com.project_t48.t8.identity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T7.records.identityHeld;

import java.util.ArrayList;
import java.util.List;

/**
 * What the master gave of the account's identity at the last login by password (HiF IDENTITY.md §5.1, §5.3, §5.7):
 * the chain, the documents of keys, the card (with the devices that may consent to an emergency) and the copy of the
 * account. Kept so that an emergency migration stays possible when the master can no longer be reached. Account data
 * (the copy holds the address, the name, the birth date): encrypted, erased at logout.
 *
 * <p>Stored as JSON by Gson: plain fields, no record.
 */
public final class KeptIdentity {

    private String id;
    private long version;
    private String card;
    private String copy;
    private ArrayList<String> chain;
    private ArrayList<String> keys;
    /** The address of the master that gave them, as T8 calls it. */
    private String master;

    /** For Gson. */
    @SuppressWarnings("unused")
    private KeptIdentity() {
    }

    public KeptIdentity(@NonNull identityHeld held, @NonNull String master) {
        this.id = held.id();
        this.version = held.version();
        this.card = held.card();
        this.copy = held.copy();
        this.chain = new ArrayList<>(held.chain());
        this.keys = new ArrayList<>(held.keys());
        this.master = master;
    }

    public String id() {
        return id;
    }

    public long version() {
        return version;
    }

    @Nullable
    public String copy() {
        return copy;
    }

    public String master() {
        return master;
    }

    /** The identity file a server checks: the chain, the documents of keys, the card. */
    @NonNull
    public List<String> file() {
        final List<String> file = new ArrayList<>(chain == null ? List.of() : chain);
        if (keys != null) file.addAll(keys);
        if (card != null) file.add(card);
        return file;
    }

    /** A file written by another version may lack a field: then no emergency can rest on it. */
    boolean complete() {
        return id != null && card != null && chain != null && !chain.isEmpty() && keys != null && master != null;
    }
}
