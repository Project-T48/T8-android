package com.project_t48.t8.identity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T7.records.migrationExport;
import com.projectt48.T7.records.result;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/** The six steps of a change of server, the two servers played by the test. */
public class MigrationFlowTest {

    /** Every call, in order, as "server:step". */
    private final List<String> calls = new ArrayList<>();
    private final List<String> seen = new ArrayList<>();
    private PendingMove kept;
    private String failAt;
    private String failReason;
    private String newServerAsked;
    private String otpSent;
    private MigrationFlow flow;

    @Before
    public void build() {
        kept = null;
        failAt = null;
        final MigrationFlow.OldMaster old = new MigrationFlow.OldMaster() {
            @Override
            public result<List<String>> leaveIdentity() {
                return answer("A:identity", List.of("bi.r.th"));
            }

            @Override
            public result<migrationExport> leave(List<String> token, String password, @Nullable String otp) {
                assertEquals(List.of("to.k.en"), token);
                assertEquals("ancien12", password);
                otpSent = otp;
                return answer("A:token", new migrationExport(List.of("ex.p.ort"), "K7Q2M9XA"));
            }

            @Override
            public result<List<String>> depart(List<String> receipt) {
                assertEquals(List.of("re.ce.ipt"), receipt);
                return answer("A:receipt", List.of("mo.v.e"));
            }

            @Override
            public result<List<String>> departed(List<String> receipt) {
                assertEquals(List.of("re.ce.ipt"), receipt);
                return answer("A:moved", List.of("mo.v.e"));
            }
        };
        flow = new MigrationFlow(old, url -> {
            newServerAsked = url;
            return new MigrationFlow.NewServer() {
                @Override
                public result<List<String>> arrive(List<String> identityFile) {
                    assertEquals(List.of("bi.r.th"), identityFile);
                    return answer("B:identity", List.of("to.k.en"));
                }

                @Override
                public result<List<String>> receive(List<String> export, String code, String password) {
                    assertEquals(List.of("ex.p.ort"), export);
                    // the code shown by the old master is carried by T8 itself
                    assertEquals("K7Q2M9XA", code);
                    assertEquals("nouveau12", password);
                    return answer("B:export", List.of("re.ce.ipt"));
                }

                @Override
                public result<String> complete(List<String> move) {
                    assertEquals(List.of("mo.v.e"), move);
                    return answer("B:move", "hif1abc");
                }
            };
        }, new MigrationFlow.MoveStore() {
            @Nullable
            @Override
            public PendingMove pending() {
                return kept;
            }

            @Override
            public void keep(@NonNull PendingMove move) {
                kept = move;
            }

            @Override
            public void clear() {
                kept = null;
            }
        });
    }

    private <T> result<T> answer(String call, T value) {
        calls.add(call);
        return call.equals(failAt) ? result.failure(failReason) : result.success(value);
    }

    private final MigrationFlow.Progress progress = new MigrationFlow.Progress() {
        @Override
        public void step(@NonNull MigrationFlow.Step step) {
            seen.add(step.name());
        }

        @Override
        public void failed(@NonNull MigrationFlow.Step step, @Nullable String reason) {
            seen.add("failed " + step + " " + reason);
        }

        @Override
        public void done(@NonNull String server) {
            seen.add("done " + server);
        }
    };

    @Test
    public void theSixStepsRunInOrderAndTheNewServerBecomesTheMaster() {
        flow.run("https://b.hif.test/", "ancien12", "nouveau12", progress);
        assertEquals(Arrays.asList("A:identity", "B:identity", "A:token", "B:export", "A:receipt", "B:move"), calls);
        assertEquals(Arrays.asList("IDENTITY", "TOKEN", "EXPORT", "RECEIPT", "MOVE", "COMPLETE", "done https://b.hif.test/"), seen);
        assertEquals("https://b.hif.test/", newServerAsked);
        assertNull(kept);
    }

    @Test
    public void theSecondFactorCodeGoesToTheOldMaster() {
        flow.run("https://b.hif.test/", "ancien12", "123456", "nouveau12", progress);
        assertEquals("123456", otpSent);
        assertEquals("done https://b.hif.test/", seen.get(seen.size() - 1));
    }

    @Test
    public void aMoveWhoseAnswerWasLostIsAskedAgainWithTheReceipt() {
        failAt = "A:receipt";
        failReason = "network";
        flow.run("https://b.hif.test/", "ancien12", "nouveau12", progress);
        assertEquals(Arrays.asList("A:identity", "B:identity", "A:token", "B:export", "A:receipt", "A:moved", "B:move"), calls);
        assertEquals("done https://b.hif.test/", seen.get(seen.size() - 1));
    }

    @Test
    public void aFailureBeforeTheMoveKeepsNothingAndStops() {
        failAt = "A:token";
        failReason = "password";
        flow.run("https://b.hif.test/", "ancien12", "nouveau12", progress);
        assertEquals(Arrays.asList("A:identity", "B:identity", "A:token"), calls);
        assertEquals("failed EXPORT password", seen.get(seen.size() - 1));
        assertNull(kept);
        assertNull(flow.pending());
    }

    @Test
    public void aMoveTheNewServerDidNotTakeIsKeptAndOnlyTheLastStepIsTriedAgain() {
        failAt = "B:move";
        failReason = "network";
        flow.run("https://b.hif.test/", "ancien12", "nouveau12", progress);
        assertNotNull(kept);
        assertEquals("https://b.hif.test/", kept.server());
        assertEquals("failed COMPLETE network", seen.get(seen.size() - 1));

        // the next attempt, even with another address typed, carries the kept move to its own server only
        calls.clear();
        seen.clear();
        failAt = null;
        flow.run("https://c.hif.test/", "", "", progress);
        assertEquals(Arrays.asList("B:move"), calls);
        assertEquals("https://b.hif.test/", newServerAsked);
        assertEquals(Arrays.asList("COMPLETE", "done https://b.hif.test/"), seen);
        assertNull(kept);
    }

    @Test
    public void finishCarriesAKeptMoveAlone() {
        kept = new PendingMove("https://b.hif.test/", List.of("mo.v.e"));
        flow.finish(flow.pending(), progress);
        assertEquals(Arrays.asList("B:move"), calls);
        assertNull(kept);
    }

    @Test
    public void anIncompleteKeptMoveIsNotOne() {
        kept = new PendingMove("https://b.hif.test/", List.of());
        assertNull(flow.pending());
    }
}
