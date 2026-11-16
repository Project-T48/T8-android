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
import com.project_t48.t8.settings.SettingsDataStore;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.api.identity;
import com.projectt48.T7.records.migrationExport;
import com.projectt48.T7.records.result;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The application's {@link MigrationFlow}: the current server through this phone's session, the new server through a
 * client of its own (empty session in memory), the signed move in a device file, one thread of its own. When the new
 * server becomes the master, this phone leaves the old one (logout: it closed its sessions anyway) and the new
 * server becomes the one T8 calls (the self-hosted server setting).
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
