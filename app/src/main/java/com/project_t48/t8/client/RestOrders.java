package com.project_t48.t8.client;

import androidx.annotation.NonNull;

import com.projectt48.T7.api.restAccounts;
import com.projectt48.T7.records.loginStep;
import com.projectt48.T7.records.result;

import java.util.List;

/**
 * Les ordres qui attendent un compte à la connexion par T10-rest (état {@code ORDERS}, T10-rest 0.0.171) : clés de
 * secours à noter, export de données prêt, effacement prêt. Passés ici dans l'ordre de T10 ; la session ne s'ouvre
 * qu'à la fin ({@code orders/done}).
 *
 * <p>Bloquant : à lancer hors du fil principal. Les questions à la personne passent par {@link Ui}, dont
 * l'implémentation Android montre une boîte de dialogue et attend la réponse.
 */
public final class RestOrders {

    /** L'ordre d'export de T10 ; tout autre ordre offert est un effacement. */
    public static final String EXPORT = "exportData";
    /** Le format d'export demandé. */
    public static final String FORMAT = "JSON";
    /** Le motif quand la personne n'a pas noté ses clés : la session ne s'ouvre pas, les mêmes clés reviendront. */
    public static final String KEYS_NOT_NOTED = "keysNotNoted";

    /** Ce que la personne répond devant un effacement prêt. */
    public enum Erasure {
        /** Effacer maintenant : la connexion s'arrête là. */
        ERASE,
        /** Retirer l'ordre : le compte reste. */
        WITHDRAW,
        /** Ni l'un ni l'autre : l'ordre attendra la prochaine connexion. */
        LATER
    }

    /** Les questions à la personne, appelées depuis le fil de l'appel. */
    public interface Ui {

        /** Montre les clés de secours ; {@code true} si la personne dit les avoir notées. */
        boolean keysNoted(@NonNull List<String> keys);

        /** Un export est prêt : {@code true} pour le récupérer. */
        boolean wantsExport();

        /** Le contenu de l'export récupéré. */
        void exported(@NonNull String content);

        /** Un effacement est prêt ({@code order}, tel que T10 le nomme). */
        @NonNull
        Erasure erasure(@NonNull String order);
    }

    private RestOrders() {
    }

    /**
     * Passe les ordres de {@code orders} et rend l'état suivant : {@code OPEN} le plus souvent, {@code ERASED} après un
     * effacement confirmé, {@code FAILED} sur un refus ou si les clés ne sont pas notées.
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
                // un export manqué n'empêche pas d'entrer : il reste demandable depuis « Mon compte »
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
                    // rien : l'ordre attend la prochaine connexion
                }
            }
        }
        return rest.ordersDone(pendingId);
    }
}
