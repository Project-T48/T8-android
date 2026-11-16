package com.project_t48.t8.identity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/**
 * The instances the account visited, with what the last visit read (owner, 2026-11-16: the section that shows the
 * instances gives the points the account holds on each). One entry per server, whatever way its address is written.
 * Pure: the file and the way to compare two addresses are given.
 */
public final class InstanceBook {

    public interface Store {
        @Nullable
        List<KnownInstance> load();

        void save(@NonNull List<KnownInstance> instances);
    }

    private final Store store;
    /** The authority of an address (« hôte[:port] »). */
    private final Function<String, String> authority;

    public InstanceBook(@NonNull Store store, @NonNull Function<String, String> authority) {
        this.store = store;
        this.authority = authority;
    }

    /** The instances visited, by address. */
    @NonNull
    public List<KnownInstance> list() {
        final List<KnownInstance> instances = new ArrayList<>();
        final List<KnownInstance> stored = store.load();
        if (stored != null) for (KnownInstance instance : stored) if (instance != null && instance.complete()) instances.add(instance);
        instances.sort(Comparator.comparing(instance -> key(instance.server())));
        return instances;
    }

    /** Keeps what a visit read, in place of the last visit to the same server. */
    public void record(@NonNull KnownInstance visited) {
        final List<KnownInstance> instances = list();
        instances.removeIf(instance -> key(instance.server()).equals(key(visited.server())));
        instances.add(visited);
        store.save(instances);
    }

    /** Forgets a server (nothing changes there: only this phone's list). */
    public void remove(@NonNull String server) {
        final List<KnownInstance> instances = list();
        if (instances.removeIf(instance -> key(instance.server()).equals(key(server)))) store.save(instances);
    }

    @NonNull
    private String key(@NonNull String server) {
        final String value = authority.apply(server);
        return value == null ? server : value.toLowerCase(java.util.Locale.ROOT);
    }
}
