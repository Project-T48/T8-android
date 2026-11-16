package com.project_t48.t8.outbox;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The offline send queue with a file, HiF and a stream played by the test; everything runs on the caller. */
public class OutboxTest {

    private List<PendingText> file;
    private final List<String> recorded = new ArrayList<>();
    private final List<String> relayed = new ArrayList<>();
    private final List<String> refused = new ArrayList<>();
    /** HiF's next answers; recorded when empty. */
    private final Deque<Outbox.Answer> answers = new ArrayDeque<>();
    private String user = "alice";
    private boolean writable = true;
    private Outbox outbox;

    @Before
    public void build() {
        file = null;
        outbox = new Outbox(new Outbox.Store() {
            @Nullable
            @Override
            public List<PendingText> load() {
                return file == null ? null : new ArrayList<>(file);
            }

            @Override
            public void save(@NonNull List<PendingText> texts) {
                if (writable) file = texts.isEmpty() ? null : new ArrayList<>(texts);
            }
        }, text -> {
            recorded.add(text.idMessage());
            final Outbox.Answer answer = answers.poll();
            return answer != null ? answer : new Outbox.Answer(true, null);
        }, text -> relayed.add(text.idMessage()), () -> user, Runnable::run, Runnable::run);
        outbox.addListener(new Outbox.Listener() {
            @Override
            public void onOutboxChanged() {
            }

            @Override
            public void onRefused(@NonNull String idGroup, @Nullable String reason) {
                refused.add(idGroup + ":" + reason);
            }
        });
    }

    private static PendingText text(String idGroup, String idMessage, boolean relayed) {
        return new PendingText(idGroup, "alice", idMessage, "texte " + idMessage, 1000L, relayed);
    }

    @Test
    public void aTextRecordedAtOnceLeavesNothingBehind() {
        outbox.send(text("g1", "m1", true));
        assertEquals(Arrays.asList("m1"), recorded);
        assertNull(file);
        assertEquals(0, outbox.pending("g1"));
        // already relayed when written: not relayed twice
        assertTrue(relayed.isEmpty());
    }

    @Test
    public void aCutKeepsTheTextAndTheNextOccasionSendsItThenRelaysIt() {
        answers.add(new Outbox.Answer(false, "network"));
        outbox.send(text("g1", "m1", false));
        assertEquals(1, file.size());
        assertEquals(1, outbox.pending("g1"));
        assertEquals(Arrays.asList("texte m1"), outbox.pendingWords("g1"));

        outbox.flushAll();
        assertEquals(Arrays.asList("m1", "m1"), recorded);
        assertNull(file);
        assertEquals(Arrays.asList("m1"), relayed);
    }

    @Test
    public void aGroupsTextsLeaveInOrderAndTheFirstThatWaitsStopsItsGroupOnly() {
        answers.add(new Outbox.Answer(false, "network"));
        outbox.send(text("g1", "m1", false));
        // m2 is written after m1: m1 is sent first again, and waits again, so m2 is not sent before it
        answers.add(new Outbox.Answer(false, "network"));
        outbox.send(text("g1", "m2", false));
        assertEquals(Arrays.asList("m1", "m1"), recorded);
        assertEquals(2, outbox.pending("g1"));

        // another group is not held back by g1
        answers.add(new Outbox.Answer(false, "network"));
        outbox.send(text("g2", "m3", false));
        assertEquals(Arrays.asList("m1", "m1", "m3"), recorded);

        recorded.clear();
        outbox.flushAll();
        assertEquals(Arrays.asList("m1", "m2", "m3"), recorded);
        assertEquals(Arrays.asList("m1", "m2", "m3"), relayed);
        assertNull(file);
    }

    @Test
    public void aRefusedTextIsDroppedAndSaidAndTheNextOneStillLeaves() {
        answers.add(new Outbox.Answer(false, "network"));
        outbox.send(text("g1", "m1", false));
        answers.add(new Outbox.Answer(false, "network"));
        outbox.send(text("g1", "m2", false));

        recorded.clear();
        answers.add(new Outbox.Answer(false, "access"));
        outbox.retry("g1");
        assertEquals(Arrays.asList("m1", "m2"), recorded);
        assertEquals(Arrays.asList("g1:access"), refused);
        // a refused text is not relayed
        assertEquals(Arrays.asList("m2"), relayed);
        assertNull(file);
    }

    @Test
    public void givingUpEmptiesTheGroupOnly() {
        answers.add(new Outbox.Answer(false, "network"));
        outbox.send(text("g1", "m1", false));
        answers.add(new Outbox.Answer(false, "network"));
        outbox.send(text("g2", "m2", false));
        outbox.discard("g1");
        assertEquals(0, outbox.pending("g1"));
        assertEquals(1, outbox.pending("g2"));
    }

    @Test
    public void anotherAccountsTextsAreNeitherCountedNorSent() {
        answers.add(new Outbox.Answer(false, "network"));
        outbox.send(text("g1", "m1", false));
        user = "bob";
        assertEquals(0, outbox.pending("g1"));
        recorded.clear();
        outbox.flushAll();
        assertTrue(recorded.isEmpty());

        // bob writes in g1: alice's text is dropped from the file, never sent with bob's session
        outbox.send(new PendingText("g1", "bob", "m2", "texte", 2000L, true));
        assertEquals(Arrays.asList("m2"), recorded);
        assertNull(file);
    }

    @Test
    public void nobodyLoggedInSendsNothing() {
        answers.add(new Outbox.Answer(false, "network"));
        outbox.send(text("g1", "m1", false));
        user = null;
        recorded.clear();
        outbox.flushAll();
        outbox.retry("g1");
        assertTrue(recorded.isEmpty());
        assertEquals(0, outbox.pending("g1"));
    }

    @Test
    public void aFileThatCannotBeWrittenDoesNotSendTheSameTextTwiceInOneRound() {
        answers.add(new Outbox.Answer(false, "network"));
        outbox.send(text("g1", "m1", false));
        writable = false;
        recorded.clear();
        outbox.flushAll();
        assertEquals(Arrays.asList("m1"), recorded);
    }

    @Test
    public void theSameTextIsNotKeptTwice() {
        answers.add(new Outbox.Answer(false, "network"));
        outbox.send(text("g1", "m1", false));
        answers.add(new Outbox.Answer(false, "network"));
        answers.add(new Outbox.Answer(false, "network"));
        outbox.send(text("g1", "m1", false));
        assertEquals(1, file.size());
    }

    @Test
    public void anIncompleteEntryOfTheFileIsLeftOut() {
        file = new ArrayList<>(Arrays.asList(null, text("g1", "m1", false)));
        outbox.refresh();
        assertEquals(1, outbox.pending("g1"));
    }
}
