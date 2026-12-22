package com.project_t48.t8.client;

import androidx.annotation.NonNull;

import com.projectt48.T7.api.restAccounts;
import com.projectt48.T7.records.loginStep;
import com.projectt48.T7.records.result;

import java.util.List;

/**
 * The orders waiting for an account when signing in through T10-rest ({@code ORDERS} state, T10-rest 0.0.171): rescue
 * keys to note, data export ready, erasure ready. Gone through here in T10's order; the session only opens at the end
 * ({@code orders/done}).
 *
 * <p>Blocking: to be run off the main thread. Questions to the person go through {@link Ui}, whose Android
 * implementation shows a dialog and waits for the answer.
 */
public final class RestOrders {

    /** T10's export order; any other order offered is an erasure. */
    public static final String EXPORT = "exportData";
    /** The requested export format. */
    public static final String FORMAT = "JSON";
    /** The reason when the person has not noted their keys: the session does not open, the same keys will come back. */
    public static final String KEYS_NOT_NOTED = "keysNotNoted";

    /** What the person answers when faced with an erasure that is ready. */
    public enum Erasure {
        /** Erase now: the login stops there. */
        ERASE,
        /** Withdraw the order: the account stays. */
        WITHDRAW,
        /** Neither: the order will wait for the next login. */
        LATER
    }

    /** The questions to the person, called from the call's thread. */
    public interface Ui {

        /** Shows the rescue keys; {@code true} if the person says they have noted them. */
        boolean keysNoted(@NonNull List<String> keys);

        /** An export is ready: {@code true} to retrieve it. */
        boolean wantsExport();

        /** The content of the retrieved export. */
        void exported(@NonNull String content);

        /** An erasure is ready ({@code order}, as T10 names it). */
        @NonNull
        Erasure erasure(@NonNull String order);
    }

    private RestOrders() {
    }

    /**
     * Goes through the orders of {@code orders} and returns the next state: {@code OPEN} most often, {@code ERASED}
     * after a confirmed erasure, {@code FAILED} on a refusal or if the keys are not noted.
     */
    @NonNull
    public static loginStep run(@NonNull restAccounts rest, @NonNull loginStep orders, @NonNull Ui ui) {
        return run(Server.of(rest), orders, ui);
    }

    /**
     * What the orders ask of T10-rest: the calls of {@link restAccounts} that {@link #run} makes, so that its rule is
     * tested without a network.
     */
    interface Server {
        result<List<String>> backupKeys(String pendingId);

        result<Boolean> keysNoted(String pendingId);

        result<String> export(String pendingId, String format);

        loginStep erase(String pendingId, String order);

        result<Boolean> withdraw(String pendingId, String order);

        loginStep ordersDone(String pendingId);

        static Server of(restAccounts rest) {
            return new Server() {
                @Override
                public result<List<String>> backupKeys(String pendingId) {
                    return rest.backupKeys(pendingId);
                }

                @Override
                public result<Boolean> keysNoted(String pendingId) {
                    return rest.keysNoted(pendingId);
                }

                @Override
                public result<String> export(String pendingId, String format) {
                    return rest.export(pendingId, format);
                }

                @Override
                public loginStep erase(String pendingId, String order) {
                    return rest.erase(pendingId, order);
                }

                @Override
                public result<Boolean> withdraw(String pendingId, String order) {
                    return rest.withdraw(pendingId, order);
                }

                @Override
                public loginStep ordersDone(String pendingId) {
                    return rest.ordersDone(pendingId);
                }
            };
        }
    }

    @NonNull
    static loginStep run(@NonNull Server rest, @NonNull loginStep orders, @NonNull Ui ui) {
        final String pendingId = orders.pendingId();
        if (pendingId == null) return loginStep.failed("unreadable");

        if (orders.keys()) {
            final result<List<String>> keys = rest.backupKeys(pendingId);
            if (!keys.successful()) return loginStep.failed(keys.reason());
            if (!ui.keysNoted(keys.value())) return loginStep.failed(KEYS_NOT_NOTED);
            final result<Boolean> noted = rest.keysNoted(pendingId);
            if (!noted.successful()) return loginStep.failed(noted.reason());
        }

        for (String order : orders.offered()) {
            if (EXPORT.equals(order)) {
                if (!ui.wantsExport()) continue;
                // a failed export does not prevent entering: it can still be requested from « Mon compte »
                final result<String> export = rest.export(pendingId, FORMAT);
                if (export.successful()) ui.exported(export.value());
                continue;
            }
            switch (ui.erasure(order)) {
                case ERASE -> {
                    return rest.erase(pendingId, order);
                }
                case WITHDRAW -> {
                    final result<Boolean> withdrawn = rest.withdraw(pendingId, order);
                    if (!withdrawn.successful()) return loginStep.failed(withdrawn.reason());
                }
                case LATER -> {
                    // nothing: the order waits for the next login
                }
            }
        }
        return rest.ordersDone(pendingId);
    }
}
