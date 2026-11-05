package com.project_t48.t8.media;

import androidx.annotation.NonNull;

/**
 * Runs the attempts to read one media: starts the first, and after each failure asks the {@link RetryPolicy}
 * whether and when to start the next. One loop per media shown; it holds no Android class (the clock is a
 * {@link Scheduler}, the attempt an {@link Attempt}), so the whole sequence is tested on the JVM.
 *
 * <p>Meant for one thread, the one that shows the media (the main thread): the loader reports from its callback
 * there. {@link #cancel()} is how a recycled row or a closed popup stops waiting: a retry already scheduled does
 * not run, and a late report from an attempt that was under way is ignored.
 */
public final class RetryLoop {

    /** Runs a task after a delay. On Android a view's {@code postDelayed}; in a test, a queue the test drives. */
    public interface Scheduler {
        void postDelayed(@NonNull Runnable task, long delayMillis);
    }

    /** One try at reading the media. It reports with {@link #succeeded()} or {@link #failed(MediaFailure)}. */
    public interface Attempt {
        /** @param retriesDone 0 for the first try, then 1, 2... */
        void run(int retriesDone);
    }

    /** What the screen shows while the loop works and when it stops. */
    public interface Listener {
        /** A retry is scheduled: show the waiting state, not an error. */
        default void onRetry(@NonNull MediaFailure failure, int retriesDone, long delayMillis) {
        }

        /** No more tries: the failure that ended it. */
        void onGiveUp(@NonNull MediaFailure failure);
    }

    private final RetryPolicy policy;
    private final Scheduler scheduler;
    private final Attempt attempt;
    private final Listener listener;

    private int retriesDone;
    private boolean started;
    private boolean finished;
    private boolean givenUp;
    /** Bumped by every attempt and by {@link #cancel()}: a report from an older one is stale. */
    private int generation;

    public RetryLoop(@NonNull RetryPolicy policy, @NonNull Scheduler scheduler, @NonNull Attempt attempt,
                     @NonNull Listener listener) {
        this.policy = policy;
        this.scheduler = scheduler;
        this.attempt = attempt;
        this.listener = listener;
    }

    /** Starts the first attempt. A loop starts once. */
    public void start() {
        if (started || finished) return;
        started = true;
        runAttempt();
    }

    /** The current attempt read the media: the loop is over. */
    public void succeeded() {
        finished = true;
        generation++;
    }

    /**
     * The current attempt failed. Schedules the next one, or gives up.
     *
     * @return the delay before the next attempt, or {@link RetryPolicy#GIVE_UP}; a report from a cancelled or
     * finished loop is ignored and also answers {@code GIVE_UP}
     */
    public long failed(@NonNull MediaFailure failure) {
        if (finished || !started) return RetryPolicy.GIVE_UP;

        final long delay = policy.delayMillis(failure, retriesDone);
        if (delay == RetryPolicy.GIVE_UP) {
            finished = true;
            givenUp = true;
            generation++;
            listener.onGiveUp(failure);
            return RetryPolicy.GIVE_UP;
        }

        final int scheduledFor = ++generation;
        retriesDone++;
        listener.onRetry(failure, retriesDone, delay);
        scheduler.postDelayed(() -> {
            // cancelled, or finished, since it was scheduled
            if (finished || scheduledFor != generation) return;
            runAttempt();
        }, delay);
        return delay;
    }

    /** Stops the loop: no retry will run, no further report is heeded, {@link Listener#onGiveUp} is not called. */
    public void cancel() {
        finished = true;
        generation++;
    }

    /** How many retries have been scheduled so far. */
    public int retries() {
        return retriesDone;
    }

    /** True once the loop has succeeded, given up or been cancelled. */
    public boolean isFinished() {
        return finished;
    }

    /** True once the loop has stopped because no try was left (not for a success or a cancel). */
    public boolean isGivenUp() {
        return givenUp;
    }

    private void runAttempt() {
        generation++;
        attempt.run(retriesDone);
    }
}
