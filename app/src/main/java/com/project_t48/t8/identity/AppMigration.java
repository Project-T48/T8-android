package com.project_t48.t8.identity;

import com.project_t48.t8.client.AppAccount;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.BuildConfig;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.sessionLogout;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.enumClass.enumUrlBase;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T7.net.ServerAddress;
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
import com.projectt48.T7.chat.TempleKey;
import com.projectt48.T7.identity.ExodusFlow;
import com.projectt48.T7.identity.CrossingFlow;
import com.projectt48.T7.identity.EmergencyExodusFlow;
import com.projectt48.T7.identity.RuinFlow;
import com.projectt48.T7.identity.NarthexVisit;
import com.projectt48.T7.identity.Ark;
import com.projectt48.T7.identity.NarthexBook;
import com.projectt48.T7.identity.DeviceKey;
import com.projectt48.T7.identity.ArkKeeper;
import com.projectt48.T7.host.Journal;
import com.project_t48.t8.client.PreferencesStore;
import com.project_t48.t8.client.LogcatJournal;

/**
 * client of its own (empty session in memory), the signed move in a device file, one thread of its own. When the new
 * server becomes the master, this phone leaves the old one (logout: it closed its sessions anyway) and the new
 * server becomes the one T8 calls (the self-hosted server setting).
 *
 * thread: one at a time, one server at a time, in order (owner, 2026-11-16).
 */
public final class AppMigration {

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8-migration");
        thread.setDaemon(true);
        return thread;
    });

    /** The journal of the identity flows of T7 (Logcat). */
    private static final Journal JOURNAL = new LogcatJournal();

    /** The Ark, in T8's file {@code identityKept} (encrypted, erased at logout). */
    private static final ArkKeeper ARKS = ArkKeeper.create(PreferencesStore.get(), JOURNAL);

    /** One entry per server: its public address written the canonical way, the id of a server (owner, 2026-11-17). */
    private static final NarthexBook NARTHEXES = NarthexBook.create(PreferencesStore.get(), JOURNAL,
            TempleKey::server);

    private AppMigration() {
    }

    /**
     * Runs the migration to {@code server}; {@code progress} is called on the main thread.
     *
     * @param acceptExclusion the account of the 13th circle agreed to be excluded there ({@link ExclusionAgreement})
     */
    public static void start(@NonNull String server, @NonNull String password, @Nullable String otp,
                             @NonNull String newPassword, boolean acceptExclusion, @NonNull ExodusFlow.Progress progress) {
        WORKER.execute(() -> flow().run(server, password, otp, newPassword, acceptExclusion, onMain(progress)));
    }

    /**
     * Visits the secondary {@code server}; {@code progress} is called on the main thread. What the visit read is kept
     * in the list of instances first. Several visits asked at once run one after the other, in order.
     */
    public static void enter(@NonNull String server, @NonNull CrossingFlow.Progress progress) {
        final CrossingFlow.Progress shown = onMain(progress);
        WORKER.execute(() -> CrossingFlow.create(new EntryMaster(), AppMigration::secondary, ServerAddress::authority)
                .run(server, new CrossingFlow.Progress() {
                    @Override
                    public void step(@NonNull CrossingFlow.Step step) {
                        shown.step(step);
                    }

                    @Override
                    public void failed(@NonNull CrossingFlow.Step step, @Nullable String reason) {
                        shown.failed(step, reason);
                    }

                    @Override
                    public void done(@NonNull CrossingFlow.Visit visit) {
                        narthexes().record(NarthexVisit.of(visit, System.currentTimeMillis()));
                        // the link to that instance is built anew from this visit (its key as just read)
                        com.project_t48.t8.instances.AppInstances.revisited(visit.server());
                        shown.done(visit);
                    }
                }));
    }

    /** The instances visited, read off the main thread, given on the main thread. */
    public static void instances(@NonNull java.util.function.Consumer<List<NarthexVisit>> answer) {
        WORKER.execute(() -> {
            final List<NarthexVisit> instances = narthexes().list();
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
            final String id = TempleKey.server(server);
            for (NarthexVisit instance : narthexes().list()) {
                if (!TempleKey.server(instance.server()).equals(id)) continue;
                narthexes().record(new NarthexVisit(instance.server(), instance.fingerprint(), points,
                        instance.circle(), System.currentTimeMillis()));
                return;
            }
        });
    }

    /** Forgets an instance of the list, then gives the list left. */
    public static void forget(@NonNull String server, @NonNull java.util.function.Consumer<List<NarthexVisit>> answer) {
        WORKER.execute(() -> {
            narthexes().remove(server);
            final List<NarthexVisit> instances = narthexes().list();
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
            if (shown != null) AppAccount.state().points(shown.doubleValue());
            T8Context.getHandler().post(() -> answer.accept(shown));
        });
    }

    // ------------------------------------------------------------------ the device key and the emergency (§5.7)

    /**
     * After each login by password: what the master gives of the identity is kept (for an emergency), and the device
     * key of this installation registered in its card with the password just typed. Off the main thread; a failure is
     * only logged (the next login tries again). The master answering {@code frozen} opens the screen of the old
     * master; {@code arriving} signs out (the account is not on this server yet).
     */
    public static void afterLogin(@NonNull String password) {
        WORKER.execute(() -> keepAndRegister(password));
    }

    @androidx.annotation.WorkerThread
    private static void keepAndRegister(@NonNull String password) {
        final Context app = T8Context.getAppContext();
        try {
            final identity calls = t8Client.get(app).identity();
            final com.projectt48.T7.part.meshDocument.key device = deviceKey();
            final result<identityHeld> held = calls.held(device);
            if (!held.successful() || held.value() == null) {
                if (identity.FROZEN.equals(held.reason())) {
                    T8Context.getHandler().post(() -> app.startActivity(activityEmergency.intent(app, true)
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)));
                } else if (identity.ARRIVING.equals(held.reason())) {
                    T8Context.getHandler().post(() -> {
                        sessionLogout.run(app);
                        // the one short message of T8 (v2 glass, over other applications when no screen is open)
                        com.project_t48.t8.fonction.fonctionSnackBarService.make(app,
                                com.project_t48.t8.R.string.login_error_arriving,
                                com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show();
                    });
                }
                return;
            }
            final String master = com.project_t48.t8.client.MainOrigin.address();
            ARKS.keep(Ark.of(held.value(), master));
            final String origin = identity.cardOrigin(held.value().card());
            if (origin == null) return;
            final result<Boolean> registered = calls.registerDevice(held.value().id(), origin,
                    fonctionUserPreferences.getIdGenerate(), device, password);
            if (!registered.successful()) {
                android.util.Log.w("AppMigration", "appareil non inscrit dans la fiche : " + registered.reason());
                return;
            }
            // the card that lists this device, the one an emergency rests on
            final result<identityHeld> again = calls.held(device);
            if (again.successful() && again.value() != null) {
                ARKS.keep(Ark.of(again.value(), master));
            }
        } catch (RuntimeException | LinkageError failure) {
            // a class of T7 that fails its initialisation (ExceptionInInitializerError, then NoClassDefFoundError) is
            // an Error: uncaught, it killed the whole app from this worker (beta79); the next login tries again
            android.util.Log.w("AppMigration", "documents d'identité : " + failure);
        }
    }

    /** Is an emergency possible from this phone? Given on the main thread. */
    public static void emergencyPossible(@NonNull java.util.function.Consumer<Boolean> answer) {
        WORKER.execute(() -> {
            final boolean possible = emergencyFlow().possible();
            T8Context.getHandler().post(() -> answer.accept(possible));
        });
    }

    /** The old master an emergency replaced, {@code null} for none; given on the main thread. */
    public static void former(@NonNull java.util.function.Consumer<String> answer) {
        WORKER.execute(() -> {
            final String former = fonctionUserPreferences.getIdentityFormer();
            T8Context.getHandler().post(() -> answer.accept(former));
        });
    }

    /**
     * The emergency migration to {@code server}; {@code progress} on the main thread. Done, this phone signs out and
     * calls the new master, as after a change of server.
     */
    public static void emergency(@NonNull String server, @NonNull String email, @NonNull String password, @Nullable String name,
                                 boolean acceptExclusion, @NonNull EmergencyExodusFlow.Progress progress) {
        WORKER.execute(() -> emergencyFlow().run(server, email, password, name, acceptExclusion, new EmergencyExodusFlow.Progress() {
            @Override
            public void step(@NonNull EmergencyExodusFlow.Step step) {
                T8Context.getHandler().post(() -> progress.step(step));
            }

            @Override
            public void failed(@NonNull EmergencyExodusFlow.Step step, @Nullable String reason) {
                T8Context.getHandler().post(() -> progress.failed(step, reason));
            }

            @Override
            public void done(@NonNull String server) {
                T8Context.getHandler().post(() -> {
                    arrived(T8Context.getAppContext(), server);
                    progress.done(server);
                });
            }
        }));
    }

    /**
     * A session on the old master an emergency replaced, in memory only and closed at the end of the choice (§5.7).
     * The screen opens it first by T10-rest ({@link #rest()}: second factor, browser step, pending orders, as for the
     * login on the main server, owner 2026-11-22); a session not opened that way signs in by password in the choice.
     */
    public static final class OldMasterSession {
        private final String url;
        private final MemorySession memory = new MemorySession();
        private final com.projectt48.T7.api.restAccounts rest;
        private final clientT7 client;

        private OldMasterSession(@NonNull String url) {
            this.url = url;
            client = new clientT7(url, memory, t8Client.network());
            client.obsolete().clientVersion(BuildConfig.VERSION_CODE);
            // a T10 session that expires during the choice reopens by its own renewal token, as on the main server
            rest = client.rest(t8Client.REALM);
        }

        @NonNull
        public String url() {
            return url;
        }

        /** The T10-rest login of this session, for {@code RestLoginFlow}. */
        @NonNull
        public com.projectt48.T7.api.restAccounts rest() {
            return rest;
        }

        /** Was it opened (by T10-rest)? */
        boolean opened() {
            return memory.sessionToken() != null;
        }
    }

    /** A new session on the old master at {@code url}, nothing opened yet. */
    @NonNull
    public static OldMasterSession oldMasterSession(@NonNull String url) {
        return new OldMasterSession(url);
    }

    /**
     * The choice on the old master of {@code session}; {@code progress} on the main thread. A return makes it this
     * phone's server again (sign out first); after the final copy or the deletion it is forgotten. The session is
     * closed at the end, whatever happens.
     */
    public static void former(@NonNull OldMasterSession session, @NonNull RuinFlow.Choice choice, @NonNull String email,
                              @NonNull String password, @Nullable String otp, @NonNull RuinFlow.Progress progress) {
        WORKER.execute(() -> RuinFlow.create(new RuinFlow.Current() {
            @Nullable
            @Override
            public Ark kept() {
                return ARKS.kept();
            }

            @Override
            public result<List<String>> takeCopy(List<String> copy) {
                return t8Client.get(T8Context.getAppContext()).identity().takeCopy(copy);
            }
        }, url -> oldMaster(session)).run(session.url(), choice, email, password, otp, new RuinFlow.Progress() {
            @Override
            public void step(@NonNull RuinFlow.Step step) {
                T8Context.getHandler().post(() -> progress.step(step));
            }

            @Override
            public void failed(@NonNull RuinFlow.Step step, @Nullable String reason) {
                // nothing left to choose on a former master that is no more than a secondary: forgotten
                if (RuinFlow.SECONDARY.equals(reason)) fonctionUserPreferences.setIdentityFormer(null);
                T8Context.getHandler().post(() -> progress.failed(step, reason));
            }

            @Override
            public void done(@NonNull RuinFlow.Choice choice, @NonNull String server) {
                fonctionUserPreferences.setIdentityFormer(null);
                T8Context.getHandler().post(() -> {
                    if (choice == RuinFlow.Choice.RETURN) arrived(T8Context.getAppContext(), server);
                    progress.done(choice, server);
                });
            }
        }));
    }

    @NonNull
    private static EmergencyExodusFlow emergencyFlow() {
        return EmergencyExodusFlow.create(new EmergencyExodusFlow.Keeper() {
            @Nullable
            @Override
            public Ark kept() {
                return ARKS.kept();
            }

            @NonNull
            @Override
            public com.projectt48.T7.part.meshDocument.key device() {
                return deviceKey();
            }

            @Override
            public void former(@NonNull String server) {
                fonctionUserPreferences.setIdentityFormer(server);
            }
        }, url -> {
            final clientT7 client = new clientT7(url, new MemorySession(), com.project_t48.t8.client.t8Client.network());
            client.obsolete().clientVersion(BuildConfig.VERSION_CODE);
            final identity calls = client.identity();
            return new EmergencyExodusFlow.NewServer() {
                @Override
                public result<com.projectt48.T7.records.emergencyOffer> offer(List<String> kept, boolean acceptExclusion) {
                    return calls.emergencyOffer(kept, acceptExclusion);
                }

                @Override
                public result<List<String>> emergency(List<String> kept, com.projectt48.T7.records.emergencyOffer offer,
                                                      com.projectt48.T7.part.meshDocument.key device, @Nullable String copy,
                                                      String email, String password, @Nullable String name) {
                    return calls.emergency(kept, offer, device, copy, email, password, name);
                }
            };
        });
    }

    /** The old master, through the session of the screen (in memory), closed at the end. */
    @NonNull
    private static RuinFlow.Former oldMaster(@NonNull OldMasterSession session) {
        final clientT7 client = session.client;
        final MemorySession memory = session.memory;
        final identity calls = client.identity();
        return new RuinFlow.Former() {
            /** Opened by T10-rest on the screen: closed at T10, its renewal token with it. */
            private boolean byRest = false;

            @Override
            public result<Boolean> login(String email, String password) {
                if (session.opened()) {
                    byRest = true;
                    return result.success(Boolean.TRUE);
                }
                final result<?> login = client.accounts().login(email, password);
                return login.successful() ? result.success(Boolean.TRUE) : result.failure(login.reason());
            }

            @Override
            public result<com.projectt48.T7.records.formerState> freeze(List<String> file) {
                return calls.freeze(file);
            }

            @Override
            public result<List<String>> returnHere(String password, @Nullable String otp) {
                return calls.returnHere(password, otp);
            }

            @Override
            public result<List<String>> finalCopy() {
                return calls.finalCopy();
            }

            @Override
            public result<Boolean> finalReceipt(List<String> receipt) {
                return calls.finalReceipt(receipt);
            }

            @Override
            public result<Boolean> deleteHere(String password, @Nullable String otp) {
                return calls.deleteHere(password, otp);
            }

            @Override
            public void close() {
                if (byRest) {
                    session.rest.logout();
                    return;
                }
                final String token = memory.sessionToken();
                memory.sessionToken(null);
                if (token != null) client.accounts().revoke(token, null);
            }
        };
    }

    /** The Narthexes the account visited (blocks on the store: off the main thread). */
    @NonNull
    public static NarthexBook narthexes() {
        return NARTHEXES;
    }

    @androidx.annotation.WorkerThread
    @NonNull
    private static com.projectt48.T7.part.meshDocument.key deviceKey() {
        return DeviceKey.of(PreferencesStore.get(), JOURNAL);
    }

    /**
     * Carries again what an earlier attempt kept, if anything: the move (step 6), or the receipt whose step 5 got no
     * answer (step 5 asked again, then step 6; review of 2026-12-08); {@code progress} is called on the main thread.
     */
    public static void finishPending(@NonNull ExodusFlow.Progress progress) {
        WORKER.execute(() -> flow().resume(onMain(progress)));
    }

    /**
     * Gives on the main thread the server of what an earlier attempt kept (a move or a receipt), {@code null} for
     * none; read off the main thread.
     */
    public static void pending(@NonNull java.util.function.Consumer<String> answer) {
        WORKER.execute(() -> {
            final String server = flow().keptServer();
            T8Context.getHandler().post(() -> answer.accept(server));
        });
    }

    /**
     * At the start of T8: a move or a receipt left by a migration that could not finish (screen closed, phone off) is
     * carried again. The old master may have closed its sessions: the phone may well be on the login screen by now.
     */
    public static void resumeAtStart() {
        finishPending(new ExodusFlow.Progress() {
            @Override
            public void step(@NonNull ExodusFlow.Step step) {
            }

            @Override
            public void failed(@NonNull ExodusFlow.Step step, @Nullable String reason) {
            }

            @Override
            public void done(@NonNull String server) {
            }
        });
    }

    @NonNull
    private static ExodusFlow flow() {
        // the signed move in T8's file identityMove, which survives the logout
        return ExodusFlow.create(new CurrentServer(), AppMigration::newServer, PreferencesStore.get(), JOURNAL);
    }

    /** The progress on the main thread; reaching the new master moves this phone there first. */
    @NonNull
    private static ExodusFlow.Progress onMain(@NonNull ExodusFlow.Progress progress) {
        return new ExodusFlow.Progress() {
            @Override
            public void step(@NonNull ExodusFlow.Step step) {
                T8Context.getHandler().post(() -> progress.step(step));
            }

            @Override
            public void failed(@NonNull ExodusFlow.Step step, @Nullable String reason) {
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
    private static CrossingFlow.Progress onMain(@NonNull CrossingFlow.Progress progress) {
        return new CrossingFlow.Progress() {
            @Override
            public void step(@NonNull CrossingFlow.Step step) {
                T8Context.getHandler().post(() -> progress.step(step));
            }

            @Override
            public void failed(@NonNull CrossingFlow.Step step, @Nullable String reason) {
                T8Context.getHandler().post(() -> progress.failed(step, reason));
            }

            @Override
            public void done(@NonNull CrossingFlow.Visit visit) {
                T8Context.getHandler().post(() -> progress.done(visit));
            }
        };
    }

    /**
     * The secondary of a visit: a client of its own whose session lives in memory and goes with the visit. Nothing of
     * this phone's session on its master is ever sent to it.
     */
    @NonNull
    private static CrossingFlow.Secondary secondary(@NonNull String url) {
        final MemorySession memory = new MemorySession();
        final clientT7 client = new clientT7(url, memory, com.project_t48.t8.client.t8Client.network());
        client.obsolete().clientVersion(BuildConfig.VERSION_CODE);
        return new CrossingFlow.Secondary() {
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
    private static final class EntryMaster implements CrossingFlow.Master {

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
    private static ExodusFlow.NewServer newServer(@NonNull String url) {
        final clientT7 client = new clientT7(url, new MemorySession(), com.project_t48.t8.client.t8Client.network());
        client.obsolete().clientVersion(BuildConfig.VERSION_CODE);
        final identity calls = client.identity();
        return new ExodusFlow.NewServer() {
            @Override
            public result<List<String>> arrive(List<String> identityFile, boolean acceptExclusion) {
                return calls.arrive(identityFile, acceptExclusion);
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
    private static final class CurrentServer implements ExodusFlow.OldMaster {

        private identity calls() {
            return t8Client.get(T8Context.getAppContext()).identity();
        }

        @Override
        public result<List<String>> leaveIdentity() {
            return calls().leaveIdentity();
        }

        @Override
        public result<migrationExport> leave(List<String> token, String password, @Nullable String otp) {
            return calls().leave(token, password, otp);
        }

        @Override
        public result<List<String>> depart(List<String> receipt) {
            return calls().depart(receipt);
        }

        @Override
        public result<List<String>> departed(List<String> receipt) {
            return calls().departed(receipt);
        }
    }
}
