package com.project_t48.t8.identity;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.BuildConfig;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.httpCallOkHttp;
import com.project_t48.t8.client.sessionLogout;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.client.wsConnectionOkHttp;
import com.project_t48.t8.enumClass.enumUrlBase;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.settings.ServerAddress;
import com.project_t48.t8.settings.SettingsDataStore;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.api.identity;
import com.projectt48.T7.records.identityEntry;
import com.projectt48.T7.records.identityHeld;
import com.projectt48.T7.records.migrationExport;
import com.projectt48.T7.records.result;
import com.projectt48.T7.records.serverCard;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The application's {@link MigrationFlow}: the current server through this phone's session, the new server through a
 * client of its own (empty session in memory), the signed move in a device file, one thread of its own. When the new
 * server becomes the master, this phone leaves the old one (logout: it closed its sessions anyway) and the new
 * server becomes the one T8 calls (the self-hosted server setting).
 *
 * <p>Also the application's {@link EntryFlow} (a visit to a secondary). Every identity operation runs on the same
 * thread: one at a time, one server at a time, in order (owner, 2026-11-16).
 */
public final class AppMigration {

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8-migration");
        thread.setDaemon(true);
        return thread;
    });

    private AppMigration() {
    }

    /** Runs the migration to {@code server}; {@code progress} is called on the main thread. */
    public static void start(@NonNull String server, @NonNull String password, @NonNull String newPassword,
                             @NonNull MigrationFlow.Progress progress) {
        WORKER.execute(() -> flow().run(server, password, newPassword, onMain(progress)));
    }

    /**
     * Visits the secondary {@code server}; {@code progress} is called on the main thread. What the visit read is kept
     * in the list of instances first. Several visits asked at once run one after the other, in order.
     */
    public static void enter(@NonNull String server, @NonNull EntryFlow.Progress progress) {
        final EntryFlow.Progress shown = onMain(progress);
        WORKER.execute(() -> new EntryFlow(new EntryMaster(), AppMigration::secondary, ServerAddress::authority)
                .run(server, new EntryFlow.Progress() {
                    @Override
                    public void step(@NonNull EntryFlow.Step step) {
                        shown.step(step);
                    }

                    @Override
                    public void failed(@NonNull EntryFlow.Step step, @Nullable String reason) {
                        shown.failed(step, reason);
                    }

                    @Override
                    public void done(@NonNull EntryFlow.Visit visit) {
                        book().record(KnownInstance.of(visit, System.currentTimeMillis()));
                        // the link to that instance is built anew from this visit (its key as just read)
                        com.project_t48.t8.instances.AppInstances.revisited(visit.server());
                        shown.done(visit);
                    }
                }));
    }

    /** The instances visited, read off the main thread, given on the main thread. */
    public static void instances(@NonNull java.util.function.Consumer<List<KnownInstance>> answer) {
        WORKER.execute(() -> {
            final List<KnownInstance> instances = book().list();
            T8Context.getHandler().post(() -> answer.accept(instances));
        });
    }

    /**
     * The account's points on an instance, read again after that instance said its rights changed (a strong alert on a
     * favourite's stream); the rest of what the last visit read stays.
     */
    public static void instancePoints(@NonNull String server, @Nullable Double points) {
        if (points == null) return;
        WORKER.execute(() -> {
            final String id = com.project_t48.t8.instances.InstanceKey.server(server);
            for (KnownInstance instance : book().list()) {
                if (!com.project_t48.t8.instances.InstanceKey.server(instance.server()).equals(id)) continue;
                book().record(new KnownInstance(instance.server(), instance.fingerprint(), points, instance.circle(),
                        System.currentTimeMillis()));
                return;
            }
        });
    }

    /** Forgets an instance of the list, then gives the list left. */
    public static void forget(@NonNull String server, @NonNull java.util.function.Consumer<List<KnownInstance>> answer) {
        WORKER.execute(() -> {
            book().remove(server);
            final List<KnownInstance> instances = book().list();
            T8Context.getHandler().post(() -> answer.accept(instances));
        });
    }

    /**
     * The account's points on the server this phone is on, read again ({@code null} when HiF does not answer: the
     * screen keeps those it knows); given on the main thread.
     */
    public static void masterPoints(@NonNull java.util.function.Consumer<Double> answer) {
        WORKER.execute(() -> {
            final String idUser = fonctionUserPreferences.getIdUserCurrent();
            Double read = null;
            if (idUser != null && !idUser.isEmpty()) {
                final result<Double> points = t8Client.get(T8Context.getAppContext()).users().points(idUser);
                read = points.successful() ? points.value() : null;
            }
            final Double shown = read;
            if (shown != null) fonctionUserPreferences.setPoints(shown.floatValue());
            T8Context.getHandler().post(() -> answer.accept(shown));
        });
    }

    @NonNull
    private static InstanceBook book() {
        return new InstanceBook(new InstanceBook.Store() {
            @Nullable
            @Override
            public List<KnownInstance> load() {
                return fonctionUserPreferences.getInstances();
            }

            @Override
            public void save(@NonNull List<KnownInstance> instances) {
                fonctionUserPreferences.setInstances(instances);
            }
            // one entry per server: its public address written the canonical way, the id of a server (owner, 2026-11-17)
        }, com.project_t48.t8.instances.InstanceKey::server);
    }

    /** Finishes a move kept from an earlier attempt, if any; {@code progress} is called on the main thread. */
    public static void finishPending(@NonNull MigrationFlow.Progress progress) {
        WORKER.execute(() -> {
            final MigrationFlow flow = flow();
            final PendingMove move = flow.pending();
            if (move != null) flow.finish(move, onMain(progress));
        });
    }

    /** Reads the kept move off the main thread and gives it ({@code null} for none) on the main thread. */
    public static void pending(@NonNull java.util.function.Consumer<PendingMove> answer) {
        WORKER.execute(() -> {
            final PendingMove move = flow().pending();
            T8Context.getHandler().post(() -> answer.accept(move));
        });
    }

    /**
     * At the start of T8: a move left by a migration that could not finish (screen closed, phone off) is carried
     * again. The old master closed its sessions: the phone may well be on the login screen by now.
     */
    public static void resumeAtStart() {
        finishPending(new MigrationFlow.Progress() {
            @Override
            public void step(@NonNull MigrationFlow.Step step) {
            }

            @Override
            public void failed(@NonNull MigrationFlow.Step step, @Nullable String reason) {
            }

            @Override
            public void done(@NonNull String server) {
            }
        });
    }

    @NonNull
    private static MigrationFlow flow() {
        return new MigrationFlow(new CurrentServer(), AppMigration::newServer, new MigrationFlow.MoveStore() {
            @Nullable
            @Override
            public PendingMove pending() {
                return fonctionUserPreferences.getIdentityMove();
            }

            @Override
            public void keep(@NonNull PendingMove move) {
                fonctionUserPreferences.setIdentityMove(move);
            }

            @Override
            public void clear() {
                fonctionUserPreferences.setIdentityMove(null);
            }
        });
    }

    /** The progress on the main thread; reaching the new master moves this phone there first. */
    @NonNull
    private static MigrationFlow.Progress onMain(@NonNull MigrationFlow.Progress progress) {
        return new MigrationFlow.Progress() {
            @Override
            public void step(@NonNull MigrationFlow.Step step) {
                T8Context.getHandler().post(() -> progress.step(step));
            }

            @Override
            public void failed(@NonNull MigrationFlow.Step step, @Nullable String reason) {
                T8Context.getHandler().post(() -> progress.failed(step, reason));
            }

            @Override
            public void done(@NonNull String server) {
                T8Context.getHandler().post(() -> {
                    arrived(T8Context.getAppContext(), server);
                    progress.done(server);
                });
            }
        };
    }

    /**
     * The account's master is now {@code server}: the phone signs out of the old one, then calls the new one. In this
     * order, as when the server is changed in the settings: the old session must not exist when the new server
     * becomes the one called.
     */
    private static void arrived(@NonNull Context context, @NonNull String server) {
        sessionLogout.run(context);
        final SettingsDataStore settings = SettingsDataStore.create(context);
        settings.putString(SettingsDataStore.SERVER_CUSTOM, server);
        settings.putString(SettingsDataStore.SERVER, enumUrlBase.custom.name());
    }

    @NonNull
    private static EntryFlow.Progress onMain(@NonNull EntryFlow.Progress progress) {
        return new EntryFlow.Progress() {
            @Override
            public void step(@NonNull EntryFlow.Step step) {
                T8Context.getHandler().post(() -> progress.step(step));
            }

            @Override
            public void failed(@NonNull EntryFlow.Step step, @Nullable String reason) {
                T8Context.getHandler().post(() -> progress.failed(step, reason));
            }

            @Override
            public void done(@NonNull EntryFlow.Visit visit) {
                T8Context.getHandler().post(() -> progress.done(visit));
            }
        };
    }

    /**
     * The secondary of a visit: a client of its own whose session lives in memory and goes with the visit. Nothing of
     * this phone's session on its master is ever sent to it.
     */
    @NonNull
    private static EntryFlow.Secondary secondary(@NonNull String url) {
        final MemorySession memory = new MemorySession();
        final clientT7 client = new clientT7(url, memory, new httpCallOkHttp(), new wsConnectionOkHttp());
        client.obsolete().clientVersion(BuildConfig.VERSION_CODE);
        return new EntryFlow.Secondary() {
            @Override
            public result<serverCard> card() {
                final result<serverCard> card = client.server().card();
                // the identity of the instance visited (HiF beta-61), shown in « Mes instances »
                if (card.successful()) com.project_t48.t8.instances.InstanceProfiles.remember(url, client, card.value());
                return card;
            }

            @Override
            public result<identityEntry> enter(List<String> bundle) {
                return client.identity().enter(bundle);
            }

            @Override
            public result<Double> points(String idUser) {
                return client.users().points(idUser);
            }

            @Override
            public result<Boolean> close() {
                final String token = memory.sessionToken();
                memory.sessionToken(null);
                return client.accounts().revoke(token, null);
            }
        };
    }

    /** The account's master for a visit: this phone's session on the server it is on. */
    private static final class EntryMaster implements EntryFlow.Master {

        private identity calls() {
            return t8Client.get(T8Context.getAppContext()).identity();
        }

        @Override
        public result<identityHeld> held() {
            return calls().held();
        }

        @Override
        public result<List<String>> ticket(String aud, int major) {
            return calls().ticket(aud, major);
        }

        @NonNull
        @Override
        public String address() {
            // its public address once read on its card: an alias typed in the settings is the same server
            return com.project_t48.t8.client.MainOrigin.address();
        }
    }

    /** The new server, without session; it still learns T8's version (a server with a minimum refuses without it). */
    @NonNull
    private static MigrationFlow.NewServer newServer(@NonNull String url) {
        final clientT7 client = new clientT7(url, new MemorySession(), new httpCallOkHttp(), new wsConnectionOkHttp());
        client.obsolete().clientVersion(BuildConfig.VERSION_CODE);
        final identity calls = client.identity();
        return new MigrationFlow.NewServer() {
            @Override
            public result<List<String>> arrive(List<String> identityFile) {
                return calls.arrive(identityFile);
            }

            @Override
            public result<List<String>> receive(List<String> export, String code, String password) {
                return calls.receive(export, code, password);
            }

            @Override
            public result<String> complete(List<String> move) {
                return calls.complete(move);
            }
        };
    }

    /** The current master, through the shared client and this phone's session. */
    private static final class CurrentServer implements MigrationFlow.OldMaster {

        private identity calls() {
            return t8Client.get(T8Context.getAppContext()).identity();
        }

        @Override
        public result<List<String>> leaveIdentity() {
            return calls().leaveIdentity();
        }

        @Override
        public result<migrationExport> leave(List<String> token, String password) {
            return calls().leave(token, password);
        }

        @Override
        public result<List<String>> depart(List<String> receipt) {
            return calls().depart(receipt);
        }
    }
}
