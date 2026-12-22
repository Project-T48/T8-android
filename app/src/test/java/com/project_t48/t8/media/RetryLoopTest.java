package com.project_t48.t8.media;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * The sequence of tries to read one media, with a clock the test drives: no Android class, no waiting.
 */
public class RetryLoopTest {

    /** A queue of delayed tasks that the test runs by hand. */
    private static final class FakeScheduler implements RetryLoop.Scheduler {
        final List<Long> delays = new ArrayList<>();
        final List<Runnable> tasks = new ArrayList<>();

        @Override
        public void postDelayed(@NonNull Runnable task, long delayMillis) {
            delays.add(delayMillis);
            tasks.add(task);
        }

        /** Runs everything that is scheduled now (a task may schedule the next). */
        void runAll() {
            while (!tasks.isEmpty()) tasks.remove(0).run();
        }
    }

    private static final class Probe implements RetryLoop.Attempt, RetryLoop.Listener {
        final List<Integer> attempts = new ArrayList<>();
        final List<Long> retryDelays = new ArrayList<>();
        final List<Integer> retryCounts = new ArrayList<>();
        final List<MediaFailure> givenUp = new ArrayList<>();
        /** What each attempt reports, in order; {@code null} is a success; missing is "does not report yet". */
        final List<MediaFailure> script = new ArrayList<>();
        boolean scripted;
        RetryLoop loop;

        @Override
        public void run(int retriesDone) {
            attempts.add(retriesDone);
            if (!scripted) return;
            final int index = attempts.size() - 1;
            if (index >= script.size()) return;
            final MediaFailure outcome = script.get(index);
            if (outcome == null) loop.succeeded();
            else loop.failed(outcome);
        }

        @Override
        public void onRetry(@NonNull MediaFailure failure, int retriesDone, long delayMillis) {
            retryCounts.add(retriesDone);
            retryDelays.add(delayMillis);
        }

        @Override
        public void onGiveUp(@NonNull MediaFailure failure) {
            givenUp.add(failure);
        }
    }

    private static RetryLoop loop(Probe probe, FakeScheduler scheduler, MediaFailure... outcomes) {
        for (MediaFailure outcome : outcomes) probe.script.add(outcome);
        probe.scripted = true;
        probe.loop = new RetryLoop(RetryPolicy.STANDARD, scheduler, probe, probe);
        return probe.loop;
    }

    @Test
    public void successAtTheFirstTryAsksOnce() {
        final Probe probe = new Probe();
        final FakeScheduler clock = new FakeScheduler();
        final RetryLoop loop = loop(probe, clock, (MediaFailure) null);

        loop.start();
        clock.runAll();

        assertEquals(List.of(0), probe.attempts);
        assertTrue(clock.delays.isEmpty());
        assertTrue(probe.givenUp.isEmpty());
        assertTrue(loop.isFinished());
    }

    @Test
    public void transientFailuresAreRetriedUntilItWorks() {
        final Probe probe = new Probe();
        final FakeScheduler clock = new FakeScheduler();
        final RetryLoop loop = loop(probe, clock, MediaFailure.TRANSIENT, MediaFailure.TRANSIENT, null);

        loop.start();
        // nothing runs before the clock does
        assertEquals(List.of(0), probe.attempts);
        assertEquals(List.of(1_000L), clock.delays);

        clock.runAll();

        assertEquals(List.of(0, 1, 2), probe.attempts);
        assertEquals(List.of(1_000L, 2_000L), clock.delays);
        assertEquals(List.of(1_000L, 2_000L), probe.retryDelays);
        assertEquals(List.of(1, 2), probe.retryCounts);
        assertEquals(2, loop.retries());
        assertTrue(probe.givenUp.isEmpty());
        assertTrue(loop.isFinished());
    }

    @Test
    public void aMediaThatNeverComesIsGivenUpAfterTheLastRetry() {
        final Probe probe = new Probe();
        final FakeScheduler clock = new FakeScheduler();
        final RetryLoop loop = loop(probe, clock, MediaFailure.TRANSIENT, MediaFailure.TRANSIENT,
                MediaFailure.TRANSIENT, MediaFailure.TRANSIENT);

        loop.start();
        clock.runAll();

        assertEquals(List.of(0, 1, 2, 3), probe.attempts);
        assertEquals(List.of(1_000L, 2_000L, 4_000L), clock.delays);
        assertEquals(List.of(MediaFailure.TRANSIENT), probe.givenUp);
        assertTrue(loop.isFinished());
    }

    @Test
    public void aMissingFileIsGivenUpAtOnce() {
        final Probe probe = new Probe();
        final FakeScheduler clock = new FakeScheduler();
        final RetryLoop loop = loop(probe, clock, MediaFailure.NOT_FOUND);

        loop.start();
        clock.runAll();

        assertEquals(List.of(0), probe.attempts);
        assertTrue(clock.delays.isEmpty());
        assertEquals(List.of(MediaFailure.NOT_FOUND), probe.givenUp);
    }

    @Test
    public void anUnreadableFileIsGivenUpAtOnce() {
        final Probe probe = new Probe();
        final FakeScheduler clock = new FakeScheduler();
        final RetryLoop loop = loop(probe, clock, MediaFailure.UNREADABLE);

        loop.start();
        clock.runAll();

        assertEquals(List.of(0), probe.attempts);
        assertEquals(List.of(MediaFailure.UNREADABLE), probe.givenUp);
    }

    @Test
    public void aRefusedSessionGetsOneMoreTry() {
        final Probe probe = new Probe();
        final FakeScheduler clock = new FakeScheduler();
        final RetryLoop loop = loop(probe, clock, MediaFailure.UNAUTHORIZED, MediaFailure.UNAUTHORIZED);

        loop.start();
        clock.runAll();

        assertEquals(List.of(0, 1), probe.attempts);
        assertEquals(List.of(1_000L), clock.delays);
        assertEquals(List.of(MediaFailure.UNAUTHORIZED), probe.givenUp);
    }

    @Test
    public void aRefusedSessionThatIsRenewedWorks() {
        final Probe probe = new Probe();
        final FakeScheduler clock = new FakeScheduler();
        final RetryLoop loop = loop(probe, clock, MediaFailure.UNAUTHORIZED, null);

        loop.start();
        clock.runAll();

        assertEquals(List.of(0, 1), probe.attempts);
        assertTrue(probe.givenUp.isEmpty());
    }

    @Test
    public void cancelledBeforeTheRetryNothingRunsAndNothingIsReported() {
        final Probe probe = new Probe();
        final FakeScheduler clock = new FakeScheduler();
        final RetryLoop loop = loop(probe, clock, MediaFailure.TRANSIENT);

        loop.start();
        // the row is recycled while the retry waits
        loop.cancel();
        clock.runAll();

        assertEquals(List.of(0), probe.attempts);
        assertTrue(probe.givenUp.isEmpty());
        assertTrue(loop.isFinished());
    }

    @Test
    public void aLateReportAfterCancelIsIgnored() {
        final Probe probe = new Probe();
        final FakeScheduler clock = new FakeScheduler();
        final RetryLoop loop = loop(probe, clock);

        loop.start();
        loop.cancel();
        // the request that was under way ends after the row was recycled
        assertEquals(RetryPolicy.GIVE_UP, loop.failed(MediaFailure.TRANSIENT));

        assertTrue(clock.delays.isEmpty());
        assertTrue(probe.givenUp.isEmpty());
    }

    @Test
    public void aReportBeforeStartIsIgnored() {
        final Probe probe = new Probe();
        final FakeScheduler clock = new FakeScheduler();
        final RetryLoop loop = loop(probe, clock);

        assertEquals(RetryPolicy.GIVE_UP, loop.failed(MediaFailure.TRANSIENT));
        assertTrue(clock.delays.isEmpty());
        assertFalse(loop.isFinished());
    }

    @Test
    public void onlyAnExhaustedLoopHasGivenUp() {
        // given up on after its attempts: a touch may start it again
        final Probe exhausted = new Probe();
        final FakeScheduler clock = new FakeScheduler();
        final RetryLoop gone = loop(exhausted, clock, MediaFailure.TRANSIENT, MediaFailure.TRANSIENT,
                MediaFailure.TRANSIENT, MediaFailure.TRANSIENT);
        gone.start();
        clock.runAll();
        assertTrue(gone.isGivenUp());

        // a success, a cancellation, a definitive failure: only the last one is a giving up
        final Probe done = new Probe();
        final RetryLoop ok = loop(done, new FakeScheduler(), (MediaFailure) null);
        ok.start();
        assertFalse(ok.isGivenUp());

        final Probe cancelled = new Probe();
        final RetryLoop stopped = loop(cancelled, new FakeScheduler());
        stopped.start();
        stopped.cancel();
        assertFalse(stopped.isGivenUp());

        final Probe missing = new Probe();
        final RetryLoop notThere = loop(missing, new FakeScheduler(), MediaFailure.NOT_FOUND);
        notThere.start();
        assertTrue(notThere.isGivenUp());
    }

    @Test
    public void aLoopStartsOnce() {
        final Probe probe = new Probe();
        final FakeScheduler clock = new FakeScheduler();
        final RetryLoop loop = loop(probe, clock);

        loop.start();
        loop.start();

        assertEquals(List.of(0), probe.attempts);
    }

    @Test
    public void aFailureReportedTwiceForOneAttemptRunsOneRetry() {
        // Glide's listener and its target can both report the same failure
        final Probe probe = new Probe();
        final FakeScheduler clock = new FakeScheduler();
        final RetryLoop loop = loop(probe, clock);

        loop.start();
        loop.failed(MediaFailure.TRANSIENT);
        loop.failed(MediaFailure.TRANSIENT);
        clock.runAll();

        assertEquals(List.of(0, 2), probe.attempts);
    }

    @Test
    public void successStopsALateRetry() {
        final Probe probe = new Probe();
        final FakeScheduler clock = new FakeScheduler();
        final RetryLoop loop = loop(probe, clock);

        loop.start();
        assertEquals(1_000L, loop.failed(MediaFailure.TRANSIENT));
        // the first request turns out to have worked after all
        loop.succeeded();
        clock.runAll();

        assertEquals(List.of(0), probe.attempts);
        assertTrue(probe.givenUp.isEmpty());
    }

    @Test
    public void theGiveUpAnswerIsTheDelayConstant() {
        final Probe probe = new Probe();
        final FakeScheduler clock = new FakeScheduler();
        final RetryLoop loop = loop(probe, clock);

        loop.start();
        assertEquals(RetryPolicy.GIVE_UP, loop.failed(MediaFailure.NOT_FOUND));
        assertEquals(List.of(MediaFailure.NOT_FOUND), probe.givenUp);
    }
}
