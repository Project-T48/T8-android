package com.project_t48.t8.alerts;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumAlertType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import com.projectt48.T7.chat.TempleKey;

/**
 * The Alerts section's content (owner, 2026-11-16): the alerts T8 received live and those HiF kept while no session was
 * open, one list per kind, kept the days HiF's administration chose. Everything that reads or writes the file runs on
 * {@code worker}; the screen counts from the last reading ({@link #snapshot}) and its listeners are called on
 * {@code main}. Android is reached only through the interfaces, wired by {@link AppAlertInbox}.
 */
public final class AlertInbox {

    /** The most alerts kept per kind (HiF gives 200 at most per answer). */
    public static final int MAX_PER_KIND = 200;

    /**
     * The file: the alerts, the days HiF keeps them (its last answer), the time of the most recent alert ever filed (a
     * cleared page does not lower it, so HiF does not give its alerts again), and for each cleared page the time of
     * the last alert it held (a page that takes back its history never brings back what was cleared).
     */
    public static final class Content {
        private int keepDays;
        private long latestFiled;
        private HashMap<String, Long> clearedUpTo;
        private ArrayList<InboxAlert> alerts;

        /** For Gson. */
        @SuppressWarnings("unused")
        private Content() {
        }

        Content(int keepDays, long latestFiled, @NonNull Map<String, Long> clearedUpTo, @NonNull List<InboxAlert> alerts) {
            this.keepDays = keepDays;
            this.latestFiled = latestFiled;
            this.clearedUpTo = clearedUpTo.isEmpty() ? null : new HashMap<>(clearedUpTo);
            this.alerts = new ArrayList<>(alerts);
        }

        /** The time of the last alert each cleared page held. */
        @NonNull
        Map<String, Long> clearedUpTo() {
            return clearedUpTo == null ? new HashMap<>() : new HashMap<>(clearedUpTo);
        }

        /** The most recent alert of the main server ever filed: the alerts of the instances never move it. */
        long latestFiled() {
            long latest = latestFiled;
            for (InboxAlert alert : alerts()) if (alert.server() == null) latest = Math.max(latest, alert.at());
            return latest;
        }

        /** The most recent alert of the instance {@code server} the section holds; 0 without one. */
        long latestFiledOf(@NonNull String server) {
            final String id = TempleKey.server(server);
            long latest = 0;
            for (InboxAlert alert : alerts()) if (id.equals(alert.server())) latest = Math.max(latest, alert.at());
            return latest;
        }

        int keepDays() {
            return keepDays > 0 ? keepDays : DEFAULT_KEEP_DAYS;
        }

        @NonNull
        List<InboxAlert> alerts() {
            final List<InboxAlert> complete = new ArrayList<>();
            if (alerts != null) for (InboxAlert alert : alerts) if (alert != null && alert.complete()) complete.add(alert);
            return complete;
        }
    }

    /** Until HiF has said (T7 {@code alertHistory.DEFAULT_KEEP_DAYS}). */
    static final int DEFAULT_KEEP_DAYS = 30;

    public interface Store {
        @Nullable
        Content load();

        void save(@NonNull Content content);
    }

    /** Receives the time to ask HiF from, on the inbox's thread. */
    public interface Since {
        void from(long after);
    }

    /** Called on the main thread when the alerts or their read state change. */
    public interface Listener {
        void onAlertsChanged();
    }

    private final Store store;
    private final Executor worker;
    private final Executor main;
    private final Object lock = new Object();
    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
    private volatile List<InboxAlert> snapshot = Collections.emptyList();
    private volatile int keepDays = DEFAULT_KEEP_DAYS;

    public AlertInbox(@NonNull Store store, @NonNull Executor worker, @NonNull Executor main) {
        this.store = store;
        this.worker = worker;
        this.main = main;
    }

    public void addListener(@NonNull Listener listener) {
        listeners.addIfAbsent(listener);
    }

    public void removeListener(@NonNull Listener listener) {
        listeners.remove(listener);
    }

    /** Reads the file again (a screen opens). */
    public void refresh() {
        worker.execute(() -> {
            synchronized (lock) {
                load();
            }
            changed();
        });
    }

    /** Files an alert received live (shown kinds only); an alert already filed (same id) is not filed twice. */
    public void add(@NonNull InboxAlert alert, long now) {
        worker.execute(() -> {
            synchronized (lock) {
                final Content content = load();
                final List<InboxAlert> alerts = content.alerts();
                if (!file(alerts, alert, content.clearedUpTo())) return;
                final long latest = alert.server() == null ? Math.max(content.latestFiled(), alert.at()) : content.latestFiled();
                save(new Content(content.keepDays(), latest, content.clearedUpTo(), kept(alerts, now, content.keepDays())));
            }
            changed();
        });
    }

    /**
     * Gives the time to ask HiF's history from ({@code selectAlerts}): the most recent alert ever filed, less one
     * millisecond (two alerts may share it; the id keeps them from being filed twice). Read before the stream's alerts
     * can be filed, so none sent in between is skipped.
     */
    public void since(@NonNull Since then) {
        worker.execute(() -> {
            final long latest;
            synchronized (lock) {
                latest = load().latestFiled();
            }
            then.from(Math.max(0, latest - 1));
        });
    }

    /** The same for the history of the instance {@code server} (its stream just opened). */
    public void since(@NonNull String server, @NonNull Since then) {
        worker.execute(() -> {
            final long latest;
            synchronized (lock) {
                latest = load().latestFiledOf(server);
            }
            then.from(Math.max(0, latest - 1));
        });
    }

    /**
     * Files the alerts HiF kept ({@code selectAlerts}, every kind at the opening of the stream, or one kind when its
     * page comes back on) and takes its days. Alerts older than the newest filed are welcome: a page taking back its
     * history files them in their place.
     */
    public void merge(@NonNull List<InboxAlert> missed, int keepDays, long now) {
        worker.execute(() -> {
            synchronized (lock) {
                final Content content = load();
                final List<InboxAlert> alerts = content.alerts();
                final Map<String, Long> cleared = content.clearedUpTo();
                long latest = content.latestFiled();
                for (InboxAlert alert : missed) {
                    if (file(alerts, alert, cleared) && alert.server() == null) latest = Math.max(latest, alert.at());
                }
                final int days = keepDays > 0 ? keepDays : DEFAULT_KEEP_DAYS;
                save(new Content(days, latest, cleared, kept(alerts, now, days)));
            }
            changed();
        });
    }

    /** The person opened the page of this kind: its alerts are read. */
    public void markRead(@NonNull String type) {
        worker.execute(() -> {
            boolean changed = false;
            synchronized (lock) {
                final Content content = load();
                final List<InboxAlert> alerts = content.alerts();
                for (int i = 0; i < alerts.size(); i++) {
                    final InboxAlert alert = alerts.get(i);
                    if (alert.type().equals(type) && !alert.read()) {
                        alerts.set(i, alert.asRead());
                        changed = true;
                    }
                }
                if (changed) save(new Content(content.keepDays(), content.latestFiled(), content.clearedUpTo(), alerts));
            }
            if (changed) changed();
        });
    }

    /** Empties the page of this kind; the page goes until its next alert, and what it held never comes back. */
    public void clear(@NonNull String type) {
        worker.execute(() -> {
            synchronized (lock) {
                final Content content = load();
                final List<InboxAlert> alerts = content.alerts();
                final long latest = content.latestFiled();
                final Map<String, Long> cleared = content.clearedUpTo();
                for (InboxAlert alert : alerts) {
                    if (alert.type().equals(type)) cleared.merge(type, alert.at(), Math::max);
                }
                alerts.removeIf(alert -> alert.type().equals(type));
                save(new Content(content.keepDays(), latest, cleared, alerts));
            }
            changed();
        });
    }

    // ------------------------------------------------------------------ what the screen reads (no disk access)

    /** The kinds that have a page: shown kinds with at least one alert, in the catalogue's order. */
    @NonNull
    public List<enumAlertType> pages() {
        final Set<String> present = new HashSet<>();
        for (InboxAlert alert : snapshot) present.add(alert.type());
        final List<enumAlertType> pages = new ArrayList<>();
        for (enumAlertType type : AlertCatalogue.SHOWN) if (present.contains(type.name())) pages.add(type);
        return pages;
    }

    /** The alerts of a kind, newest first. */
    @NonNull
    public List<InboxAlert> alerts(@NonNull enumAlertType type) {
        final List<InboxAlert> alerts = new ArrayList<>();
        for (InboxAlert alert : snapshot) if (alert.type().equals(type.name())) alerts.add(alert);
        alerts.sort(Comparator.comparingLong(InboxAlert::at).reversed());
        return alerts;
    }

    /** The days HiF keeps the alerts, as it last said; T8 keeps its section as long. */
    public int keepDays() {
        return keepDays;
    }

    /** The alerts not seen yet, every kind. */
    public int unread() {
        int count = 0;
        for (InboxAlert alert : snapshot) if (!alert.read()) count++;
        return count;
    }

    public int unread(@NonNull enumAlertType type) {
        int count = 0;
        for (InboxAlert alert : snapshot) if (!alert.read() && alert.type().equals(type.name())) count++;
        return count;
    }

    // ------------------------------------------------------------------ inside

    /**
     * Adds the alert unless one with its id is there, its kind is not shown, or its page was cleared after it; returns
     * whether it was added.
     */
    private static boolean file(@NonNull List<InboxAlert> alerts, @NonNull InboxAlert alert,
                                @NonNull Map<String, Long> cleared) {
        if (!alert.complete() || !AlertCatalogue.shown(AlertCatalogue.kind(alert.type()))) return false;
        final Long clearedAt = cleared.get(alert.type());
        if (clearedAt != null && alert.at() <= clearedAt) return false;
        for (InboxAlert filed : alerts) if (filed.id().equals(alert.id())) return false;
        alerts.add(alert);
        return true;
    }

    /** Leaves out what is older than the days kept, and the oldest beyond {@link #MAX_PER_KIND} of a kind. */
    @NonNull
    static List<InboxAlert> kept(@NonNull List<InboxAlert> alerts, long now, int keepDays) {
        final long limit = now - TimeUnit.DAYS.toMillis(keepDays);
        final List<InboxAlert> sorted = new ArrayList<>(alerts);
        sorted.sort(Comparator.comparingLong(InboxAlert::at).reversed());
        final Map<String, Integer> perKind = new HashMap<>();
        final List<InboxAlert> kept = new ArrayList<>();
        for (InboxAlert alert : sorted) {
            if (alert.at() <= limit) continue;
            final int count = perKind.merge(alert.type(), 1, Integer::sum);
            if (count <= MAX_PER_KIND) kept.add(alert);
        }
        Collections.reverse(kept);
        return kept;
    }

    @NonNull
    private Content load() {
        final Content stored = store.load();
        final Content content = stored != null ? stored : new Content(DEFAULT_KEEP_DAYS, 0, Map.of(), List.of());
        snapshot = Collections.unmodifiableList(content.alerts());
        keepDays = content.keepDays();
        return content;
    }

    private void save(@NonNull Content content) {
        store.save(content);
        snapshot = Collections.unmodifiableList(content.alerts());
        keepDays = content.keepDays();
    }

    private void changed() {
        main.execute(() -> {
            for (Listener listener : listeners) listener.onAlertsChanged();
        });
    }
}
