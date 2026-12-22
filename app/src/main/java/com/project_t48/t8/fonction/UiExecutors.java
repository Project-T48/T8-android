package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Where the work the interface delegates runs: a small shared pool of input-output threads, and the display thread.
 *
 * <h2>Why</h2>
 * The code starts a {@code new Thread(...)} or an {@code Executors.newSingleThreadExecutor()} on demand (about fifty
 * places found), including in list bindings: fast scrolling creates as many threads as rows that went by, and an
 * executor never stopped keeps its thread alive. A single bounded pool queues this work instead of multiplying it.
 *
 * <h2>What the pool guarantees</h2>
 * <ul>
 *   <li>at most {@value #IO_THREADS} tasks run at the same time; the following ones wait, in order of
 *       arrival;</li>
 *   <li>an idle thread disappears after {@value #IDLE_SECONDS} s: at rest, the application keeps none
 *       for this pool;</li>
 *   <li>the queue is not bounded: a submitted task is never refused nor lost. A task that is of no
 *       more interest once queued (the row scrolled away) must notice it itself when it starts — for
 *       instance by comparing its view's tag, as {@link UserAvatarLoader} does;</li>
 *   <li>an exception not caught in a task follows Android's usual path (faulty thread, the
 *       application's exception handler): nothing is swallowed silently.</li>
 * </ul>
 *
 * <p>Network work always goes through {@code t8Call}, which has its own thread; this pool is for the rest (decoding,
 * file reading, calculation). It must not carry a long wait — a task that blocks takes one of the {@value
 * #IO_THREADS} threads away from all the others.
 */
public final class UiExecutors {

    /**
     * The maximum number of simultaneous tasks.
     */
    static final int IO_THREADS = 4;

    /**
     * How long a thread without a task is kept before it stops.
     */
    static final long IDLE_SECONDS = 30;

    @Nullable
    private static ThreadPoolExecutor pool;

    /**
     * What {@link #io()} returns: the task is submitted to the current pool, recreated if it was stopped in the
     * meantime. A caller that kept this reference is therefore not broken by {@link #shutdown()}.
     */
    private static final Executor IO = UiExecutors::submit;

    private UiExecutors() {
    }

    /**
     * The thread pool shared for work off the display thread.
     */
    @NonNull
    public static Executor io() {
        return IO;
    }

    /**
     * Runs the task on the display thread, without waiting for it to end (directly if already there). See {@link
     * fonctionCallHandlerSecure#runOnUiThread}, of which this is the single entry point for new places.
     */
    public static void runOnUiThread(@NonNull Runnable task) {
        fonctionCallHandlerSecure.runOnUiThread(task);
    }

    /**
     * Stops the input-output pool: the tasks already submitted finish, no other is taken by that pool. The next call
     * to {@link #io()} opens a new one.
     *
     * <p>To be called when nothing can use them any more (sign-out, end of tests); a process that stops does not need
     * it, its threads are daemons.
     */
    public static synchronized void shutdown() {
        if (pool != null) {
            pool.shutdown();
            pool = null;
        }
    }

    private static synchronized void submit(@NonNull Runnable task) {
        if (pool == null || pool.isShutdown()) pool = newPool();
        pool.execute(task);
    }

    @NonNull
    private static ThreadPoolExecutor newPool() {
        final ThreadPoolExecutor created = new ThreadPoolExecutor(IO_THREADS, IO_THREADS,
                IDLE_SECONDS, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), new NamedThreads());
        // without this the core threads stay even at rest
        created.allowCoreThreadTimeOut(true);
        return created;
    }

    /**
     * Daemon threads, named (a thread dump recognises them), one notch below the display thread.
     */
    private static final class NamedThreads implements ThreadFactory {

        private final AtomicInteger count = new AtomicInteger();

        @Override
        public Thread newThread(@NonNull Runnable runnable) {
            final Thread thread = new Thread(runnable, "t8-io-" + count.incrementAndGet());
            thread.setDaemon(true);
            thread.setPriority(Thread.NORM_PRIORITY - 1);
            return thread;
        }
    }
}
