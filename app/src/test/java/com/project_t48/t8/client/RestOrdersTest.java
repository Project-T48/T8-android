package com.project_t48.t8.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import com.projectt48.T7.api.restAccounts;
import com.projectt48.T7.interfaces.httpCall;
import com.projectt48.T7.interfaces.sessionStorage;
import com.projectt48.T7.records.loginStep;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Les ordres de T10-rest passés dans l'ordre, et ce que chaque réponse de la personne envoie. */
public class RestOrdersTest {

    private static final String REALM = "https://hif.example.com/t10/rest/v1/realms/HiF/";

    /** Un réseau qui rend ses réponses dans l'ordre et note les chemins appelés. */
    private static final class Network implements httpCall {
        final List<String> paths = new ArrayList<>();
        final List<String> bodies = new ArrayList<>();
        final List<httpResponse> answers = new ArrayList<>();

        Network answer(int code, String body) {
            answers.add(new httpResponse(code, body));
            return this;
        }

        @Override
        public httpResponse post(String url, Map<String, String> headers, Map<String, String> form) {
            throw new AssertionError("T10-rest only speaks JSON");
        }

        @Override
        public httpResponse request(String method, String url, Map<String, String> headers, String jsonBody) {
            paths.add(url.substring(REALM.length()));
            bodies.add(jsonBody);
            return answers.remove(0);
        }
    }

    private static final class Memory implements sessionStorage {
        String token;
        String device;
        String renewal;

        public String sessionToken() { return token; }
        public void sessionToken(String t) { token = t; }
        public String deviceToken() { return device; }
        public void deviceToken(String t) { device = t; }
        public String renewalToken() { return renewal; }
        public void renewalToken(String t) { renewal = t; }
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

    private final Network network = new Network();
    private final Memory memory = new Memory();
    private final restAccounts rest = new restAccounts("https://hif.example.com/", "HiF", memory, network);
    private final Person person = new Person();

    private static loginStep orders(boolean keys, String... offered) {
        return new loginStep(loginStep.Kind.ORDERS, "pend-1", null, null, null, null, 5, null, keys,
                List.of(offered), null);
    }

    private static final String OPEN = "{\"state\":\"OPEN\",\"token\":\"t10s_a\",\"renewalToken\":\"t10r_a\"}";

    @Test
    public void notedKeysThenDoneOpenTheSession() {
        network.answer(200, "{\"keys\":[\"k1\",\"k2\"]}").answer(204, null).answer(200, OPEN);

        final loginStep step = RestOrders.run(rest, orders(true), person);

        assertTrue(step.open());
        assertEquals(List.of("k1", "k2"), person.shownKeys);
        assertEquals(List.of("orders/keys", "orders/keys/noted", "orders/done"), network.paths);
        assertEquals("t10s_a", memory.token);
        assertEquals("t10r_a", memory.renewal);
    }

    @Test
    public void keysNotNotedOpenNothing() {
        network.answer(200, "{\"keys\":[\"k1\"]}");
        person.notes = false;

        final loginStep step = RestOrders.run(rest, orders(true), person);

        assertEquals(RestOrders.KEYS_NOT_NOTED, step.failure());
        assertEquals(List.of("orders/keys"), network.paths);
    }

    @Test
    public void anExportIsFetchedOnlyWhenWanted() {
        network.answer(200, "{\"content\":\"{}\"}").answer(200, OPEN);
        assertTrue(RestOrders.run(rest, orders(false, RestOrders.EXPORT), person).open());
        assertEquals("{}", person.exported);
        assertEquals(List.of("orders/export", "orders/done"), network.paths);

        network.paths.clear();
        person.exports = false;
        network.answer(200, OPEN);
        assertTrue(RestOrders.run(rest, orders(false, RestOrders.EXPORT), person).open());
        assertEquals(List.of("orders/done"), network.paths);
    }

    @Test
    public void aFailedExportDoesNotBlockTheLogin() {
        network.answer(503, null).answer(200, OPEN);
        assertTrue(RestOrders.run(rest, orders(false, RestOrders.EXPORT), person).open());
    }

    @Test
    public void aConfirmedErasureEndsTheLogin() {
        network.answer(200, "{\"state\":\"ERASED\",\"order\":\"eraseAccount\"}");
        person.erasure = RestOrders.Erasure.ERASE;

        final loginStep step = RestOrders.run(rest, orders(false, "eraseAccount"), person);

        assertEquals(loginStep.Kind.ERASED, step.kind());
        assertEquals(List.of("orders/erase"), network.paths);
        assertTrue(network.bodies.get(0).contains("\"confirm\":true"));
    }

    @Test
    public void aWithdrawnErasureLetsTheSessionOpen() {
        network.answer(204, null).answer(200, OPEN);
        person.erasure = RestOrders.Erasure.WITHDRAW;
        assertTrue(RestOrders.run(rest, orders(false, "eraseAccount"), person).open());
        assertEquals(List.of("orders/withdraw", "orders/done"), network.paths);
    }

    @Test
    public void aLaterErasureIsLeftForNextTime() {
        network.answer(200, OPEN);
        assertTrue(RestOrders.run(rest, orders(false, "eraseAccount"), person).open());
        assertEquals(List.of("orders/done"), network.paths);
    }

    @Test
    public void aRefusedKeyRequestStopsThere() {
        network.answer(401, "{\"code\":\"PENDING_EXPIRED\",\"status\":401}");
        final loginStep step = RestOrders.run(rest, orders(true), person);
        assertFalse(step.open());
        assertEquals(1, network.paths.size());
    }
}
