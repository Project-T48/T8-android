package com.project_t48.t8.identity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T7.part.meshDocument;
import com.projectt48.T7.records.emergencyOffer;
import com.projectt48.T7.records.identityHeld;
import com.projectt48.T7.records.result;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** The two steps of an emergency migration, the new server played by the test. */
public class EmergencyFlowTest {

    private static final String OLD = "https://a.hif.test";
    private static final String NEW = "https://c.hif.test";

    private final List<String> calls = new ArrayList<>();
    private final meshDocument.key device = meshDocument.key.of(new byte[32]);
    private KeptIdentity kept;
    private String former;
    private String failAt;
    private String failReason;
    private EmergencyFlow flow;

    private final List<String> steps = new ArrayList<>();
    private String failedStep;
    private String failedReason;
    private String doneServer;

    @Before
    public void build() {
        kept = new KeptIdentity(new identityHeld("hif1abc", 1, "ca.r.d", "co.p.y", List.of("bi.r.th", "mo.v.e"),
                List.of("ro.ta.tion")), OLD);
        former = null;
        failAt = null;
        flow = new EmergencyFlow(new EmergencyFlow.Store() {
            @Nullable
            @Override
            public KeptIdentity kept() {
                return kept;
            }

            @NonNull
            @Override
            public meshDocument.key device() {
                return device;
            }

            @Override
            public void former(@NonNull String server) {
                former = server;
            }
        }, url -> {
            assertEquals(NEW, url);
            return new EmergencyFlow.NewServer() {
                @Override
                public result<emergencyOffer> offer(List<String> file) {
                    assertEquals(List.of("bi.r.th", "mo.v.e", "ro.ta.tion", "ca.r.d"), file);
                    return answer("offer", new emergencyOffer("hif1abc", 1, "digest", NEW, "keyC"));
                }

                @Override
                public result<List<String>> emergency(List<String> file, emergencyOffer offer, meshDocument.key key,
                                                      @Nullable String copy, String email, String password,
                                                      @Nullable String name) {
                    assertEquals("keyC", offer.key());
                    assertSame(device, key);
                    assertEquals("co.p.y", copy);
                    assertEquals("ana@hif.test", email);
                    assertEquals("Nouveau-Mot-De-Passe-1!", password);
                    assertNull(name);
                    return answer("emergency", List.of("em.er.gency"));
                }
            };
        });
    }

    private <T> result<T> answer(String call, T value) {
        calls.add(call);
        return call.equals(failAt) ? result.failure(failReason) : result.success(value);
    }

    private void run() {
        flow.run(NEW, "ana@hif.test", "Nouveau-Mot-De-Passe-1!", null, new EmergencyFlow.Progress() {
            @Override
            public void step(@NonNull EmergencyFlow.Step step) {
                steps.add(step.name());
            }

            @Override
            public void failed(@NonNull EmergencyFlow.Step step, @Nullable String reason) {
                failedStep = step.name();
                failedReason = reason;
            }

            @Override
            public void done(@NonNull String server) {
                doneServer = server;
            }
        });
    }

    @Test
    public void theNewServerBecomesTheMasterAndTheOldOneIsRemembered() {
        assertTrue(flow.possible());
        run();
        assertEquals(List.of("offer", "emergency"), calls);
        assertEquals(List.of("OFFER", "EMERGENCY"), steps);
        assertEquals(NEW, doneServer);
        assertNull(failedStep);
        // the old master's choices are offered when it answers again
        assertEquals(OLD, former);
    }

    @Test
    public void withoutAKeptFileNothingIsAsked() {
        kept = null;
        assertFalse(flow.possible());
        run();
        assertTrue(calls.isEmpty());
        assertEquals("OFFER", failedStep);
        assertEquals(EmergencyFlow.NO_KEPT, failedReason);
        assertNull(former);
    }

    @Test
    public void aRefusedConsentKeepsTheOldMasterUnremembered() {
        failAt = "emergency";
        failReason = "noDevice";
        run();
        assertEquals(List.of("offer", "emergency"), calls);
        assertEquals("EMERGENCY", failedStep);
        assertEquals("noDevice", failedReason);
        assertNull(doneServer);
        assertNull(former);
    }

    @Test
    public void aRefusedOfferStopsBeforeTheConsent() {
        failAt = "offer";
        failReason = "selfMaster";
        run();
        assertEquals(List.of("offer"), calls);
        assertEquals("OFFER", failedStep);
        assertEquals("selfMaster", failedReason);
    }
}
