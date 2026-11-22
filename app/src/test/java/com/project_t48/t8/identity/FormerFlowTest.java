package com.project_t48.t8.identity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T7.records.formerState;
import com.projectt48.T7.records.identityHeld;
import com.projectt48.T7.records.result;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The choices on an old master an emergency replaced, both servers played by the test. */
public class FormerFlowTest {

    private static final String OLD = "https://a.hif.test";

    private final List<String> calls = new ArrayList<>();
    private KeptIdentity kept;
    private List<String> frozenWith;
    private formerState state;
    private String failAt;
    private String failReason;
    private boolean closed;
    private FormerFlow flow;

    private String failedStep;
    private String failedReason;
    private FormerFlow.Choice done;

    @Before
    public void build() {
        kept = new KeptIdentity(new identityHeld("hif1abc", 2, "ca.r.d", null, List.of("bi.r.th", "em.er.gency"),
                List.of()), "https://c.hif.test");
        state = new formerState("frozen", 2, true);
        failAt = null;
        closed = false;
        flow = new FormerFlow(new FormerFlow.Current() {
            @Nullable
            @Override
            public KeptIdentity kept() {
                return kept;
            }

            @Override
            public result<List<String>> takeCopy(List<String> copy) {
                assertEquals(List.of("fi.n.al"), copy);
                return answer("C:copy", List.of("re.ce.ipt"));
            }
        }, url -> {
            assertEquals(OLD, url);
            return new FormerFlow.Former() {
                @Override
                public result<Boolean> login(String email, String password) {
                    return answer("A:login", Boolean.TRUE);
                }

                @Override
                public result<formerState> freeze(List<String> file) {
                    frozenWith = file;
                    return answer("A:state", state);
                }

                @Override
                public result<List<String>> returnHere(String password, @Nullable String otp) {
                    assertEquals("123456", otp);
                    return answer("A:return", List.of("re.t.urn"));
                }

                @Override
                public result<List<String>> finalCopy() {
                    return answer("A:final", List.of("fi.n.al"));
                }

                @Override
                public result<Boolean> finalReceipt(List<String> receipt) {
                    assertEquals(List.of("re.ce.ipt"), receipt);
                    return answer("A:receipt", Boolean.TRUE);
                }

                @Override
                public result<Boolean> deleteHere(String password, @Nullable String otp) {
                    return answer("A:delete", Boolean.TRUE);
                }

                @Override
                public void close() {
                    closed = true;
                }
            };
        });
    }

    private <T> result<T> answer(String call, T value) {
        calls.add(call);
        return call.equals(failAt) ? result.failure(failReason) : result.success(value);
    }

    private void run(FormerFlow.Choice choice) {
        flow.run(OLD, choice, "ana@hif.test", "ancien-mot-de-passe", "123456", new FormerFlow.Progress() {
            @Override
            public void step(@NonNull FormerFlow.Step step) {
            }

            @Override
            public void failed(@NonNull FormerFlow.Step step, @Nullable String reason) {
                failedStep = step.name();
                failedReason = reason;
            }

            @Override
            public void done(@NonNull FormerFlow.Choice choice, @NonNull String former) {
                done = choice;
            }
        });
    }

    @Test
    public void theReturnIsSignedByTheOldMaster() {
        run(FormerFlow.Choice.RETURN);
        assertEquals(List.of("A:login", "A:state", "A:return"), calls);
        assertEquals(List.of("bi.r.th", "em.er.gency", "ca.r.d"), frozenWith);
        assertEquals(FormerFlow.Choice.RETURN, done);
        assertTrue(closed);
    }

    @Test
    public void theFinalCopyGoesToTheNewMasterThenItsReceiptBack() {
        run(FormerFlow.Choice.FINAL);
        assertEquals(List.of("A:login", "A:state", "A:final", "C:copy", "A:receipt"), calls);
        assertEquals(FormerFlow.Choice.FINAL, done);
        assertTrue(closed);
    }

    @Test
    public void theDeletionAsksTheOldMasterOnly() {
        run(FormerFlow.Choice.DELETE);
        assertEquals(List.of("A:login", "A:state", "A:delete"), calls);
        assertEquals(FormerFlow.Choice.DELETE, done);
    }

    @Test
    public void aClosedReturnIsNotAsked() {
        state = new formerState("frozen", 3, false);
        run(FormerFlow.Choice.RETURN);
        assertEquals(List.of("A:login", "A:state"), calls);
        assertEquals("RETURN", failedStep);
        assertEquals("returnClosed", failedReason);
        assertNull(done);
        assertTrue(closed);
    }

    @Test
    public void aSecondaryHasNothingLeftToChoose() {
        state = new formerState(FormerFlow.SECONDARY, 3, false);
        run(FormerFlow.Choice.DELETE);
        assertEquals(List.of("A:login", "A:state"), calls);
        assertEquals("STATE", failedStep);
        assertEquals(FormerFlow.SECONDARY, failedReason);
        assertNull(done);
    }

    @Test
    public void aPhoneWithoutTheNewChainGivesAnEmptyFile() {
        // signed in on the old master, which said it is frozen: nothing kept of the new master
        kept = null;
        run(FormerFlow.Choice.DELETE);
        assertEquals(List.of(), frozenWith);
        assertEquals(FormerFlow.Choice.DELETE, done);
    }

    @Test
    public void aRefusedLoginClosesTheSession() {
        failAt = "A:login";
        failReason = "invalid";
        run(FormerFlow.Choice.RETURN);
        assertEquals(List.of("A:login"), calls);
        assertEquals("LOGIN", failedStep);
        assertEquals("invalid", failedReason);
        assertTrue(closed);
    }
}
