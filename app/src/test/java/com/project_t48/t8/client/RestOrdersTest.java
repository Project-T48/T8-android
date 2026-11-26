package com.project_t48.t8.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import com.projectt48.T7.records.loginStep;
import com.projectt48.T7.records.result;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** Les ordres de T10-rest passés dans l'ordre, et ce que chaque réponse de la personne envoie. */
public class RestOrdersTest {

    private static final String REALM = "https://hif.example.com/t10/rest/v1/realms/HiF/";

    /** Un T10-rest aux réponses écrites d'avance, qui note les ordres appelés (leurs chemins). */
    private static final class Server implements RestOrders.Server {
        final List<String> paths = new ArrayList<>();
        final List<String> orders = new ArrayList<>();
        result<List<String>> keys = result.success(List.of("k1", "k2"));
        result<Boolean> noted = result.success(true);
        result<String> export = result.success("{}");
        result<Boolean> withdrawn = result.success(true);

        @Override
        public result<List<String>> backupKeys(String pendingId) {
            paths.add("orders/keys");
            return keys;
        }

        @Override
        public result<Boolean> keysNoted(String pendingId) {
            paths.add("orders/keys/noted");
            return noted;
        }

        @Override
        public result<String> export(String pendingId, String format) {
            paths.add("orders/export");
            return export;
        }

        @Override
        public loginStep erase(String pendingId, String order) {
            paths.add("orders/erase");
            orders.add(order);
            return loginStep.of(loginStep.Kind.ERASED);
        }

        @Override
        public result<Boolean> withdraw(String pendingId, String order) {
            paths.add("orders/withdraw");
            orders.add(order);
            return withdrawn;
        }

        @Override
        public loginStep ordersDone(String pendingId) {
            paths.add("orders/done");
            return loginStep.of(loginStep.Kind.OPEN);
        }
    }

    /** Une personne aux réponses écrites d'avance. */
    private static final class Person implements RestOrders.Ui {
        boolean notes = true;
        boolean exports = true;
        RestOrders.Erasure erasure = RestOrders.Erasure.LATER;
        final List<String> shownKeys = new ArrayList<>();
        String exported;

        @Override
        public boolean keysNoted(@NonNull List<String> keys) {
            shownKeys.addAll(keys);
            return notes;
        }

        @Override
        public boolean wantsExport() {
            return exports;
        }

        @Override
        public void exported(@NonNull String content) {
            exported = content;
        }

        @NonNull
        @Override
        public RestOrders.Erasure erasure(@NonNull String order) {
            return erasure;
        }
    }

    private final Server rest = new Server();
    private final Person person = new Person();

    private static loginStep orders(boolean keys, String... offered) {
        return new loginStep(loginStep.Kind.ORDERS, "pend-1", null, null, null, null, 5, null, keys,
                List.of(offered), null);
    }

    @Test
    public void notedKeysThenDoneOpenTheSession() {
        final loginStep step = RestOrders.run(rest, orders(true), person);

        assertTrue(step.open());
        assertEquals(List.of("k1", "k2"), person.shownKeys);
        assertEquals(List.of("orders/keys", "orders/keys/noted", "orders/done"), rest.paths);
    }

    @Test
    public void keysNotNotedOpenNothing() {
        rest.keys = result.success(List.of("k1"));
        person.notes = false;

        final loginStep step = RestOrders.run(rest, orders(true), person);

        assertEquals(RestOrders.KEYS_NOT_NOTED, step.failure());
        assertEquals(List.of("orders/keys"), rest.paths);
    }

    @Test
    public void anExportIsFetchedOnlyWhenWanted() {
        assertTrue(RestOrders.run(rest, orders(false, RestOrders.EXPORT), person).open());
        assertEquals("{}", person.exported);
        assertEquals(List.of("orders/export", "orders/done"), rest.paths);

        rest.paths.clear();
        person.exports = false;
        assertTrue(RestOrders.run(rest, orders(false, RestOrders.EXPORT), person).open());
        assertEquals(List.of("orders/done"), rest.paths);
    }

    @Test
    public void aFailedExportDoesNotBlockTheLogin() {
        rest.export = result.failure("http-503");
        assertTrue(RestOrders.run(rest, orders(false, RestOrders.EXPORT), person).open());
    }

    @Test
    public void aConfirmedErasureEndsTheLogin() {
        person.erasure = RestOrders.Erasure.ERASE;

        final loginStep step = RestOrders.run(rest, orders(false, "eraseAccount"), person);

        assertEquals(loginStep.Kind.ERASED, step.kind());
        assertEquals(List.of("orders/erase"), rest.paths);
        assertEquals(List.of("eraseAccount"), rest.orders);
    }

    @Test
    public void aWithdrawnErasureLetsTheSessionOpen() {
        person.erasure = RestOrders.Erasure.WITHDRAW;
        assertTrue(RestOrders.run(rest, orders(false, "eraseAccount"), person).open());
        assertEquals(List.of("orders/withdraw", "orders/done"), rest.paths);
    }

    @Test
    public void aLaterErasureIsLeftForNextTime() {
        assertTrue(RestOrders.run(rest, orders(false, "eraseAccount"), person).open());
        assertEquals(List.of("orders/done"), rest.paths);
    }

    @Test
    public void aRefusedKeyRequestStopsThere() {
        rest.keys = result.failure("PENDING_EXPIRED");
        final loginStep step = RestOrders.run(rest, orders(true), person);
        assertFalse(step.open());
        assertEquals(1, rest.paths.size());
    }
}
