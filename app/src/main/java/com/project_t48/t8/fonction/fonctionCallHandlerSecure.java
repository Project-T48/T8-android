package com.project_t48.t8.fonction;

import android.os.Looper;

import androidx.annotation.NonNull;

import com.project_t48.t8.T8Context;

/**
 * Has a task run on the display thread.
 *
 * <h2>What changed</h2>
 * This class used to wait for the task to be finished before returning. A name in {@code runOnUiThread} does not
 * promise that, and no one can keep such a promise without risk: the calling thread stayed blocked until the display
 * thread was free, which, from a network callback or a service, forced the whole application through a bottleneck.
 *
 * <p>Four defects followed from this wait:
 *
 * <ul>
 *   <li>the task was posted with {@code postAtFrontOfQueue}, which moved it ahead of the drawing and
 *       touch events already queued — Android's documentation describes it as « very dangerous »,
 *       precisely because it starves the queue;</li>
 *   <li>the waiting loop removed the task from the queue at <em>each</em> turn, in a
 *       {@code finally}: woken before the task could run, it deleted it, and the wait then never
 *       ended;</li>
 *   <li>after seven seconds, it reset its counter to zero without ever leaving — an infinite loop,
 *       what is more while holding the {@code Handler}'s monitor, hence blocking all the other
 *       callers at the same time;</li>
 *   <li>nothing guaranteed that the task ran only once.</li>
 * </ul>
 *
 * <p>Posting the task is enough. A caller that needs the result gets it through a callback — which is what {@code
 * t8Call} does for the network.
 */
public final class fonctionCallHandlerSecure {

    private fonctionCallHandlerSecure() {
    }

    /**
     * Runs the task on the display thread, and returns without waiting for it.
     *
     * <p>Called from that thread, it runs directly: going through the queue would delay to the next turn a task that
     * can be done at once.
     */
    public static void runOnUiThread(@NonNull Runnable task) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            task.run();
            return;
        }
        T8Context.getHandler().post(task);
    }
}
