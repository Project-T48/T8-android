package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Test;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Le groupe de fils d'entrées-sorties de {@link UiExecutors} : il borne les fils, ne perd aucune
 * tâche et survit à son arrêt. Le fil d'affichage ({@code runOnUiThread}) demande un appareil.
 */
public class UiExecutorsTest {

    @After
    public void arreter() {
        UiExecutors.shutdown();
    }

    @Test
    public void executeHorsDuFilAppelant() throws Exception {
        final Thread[] ranOn = new Thread[1];
        final CountDownLatch done = new CountDownLatch(1);
        UiExecutors.io().execute(() -> {
            ranOn[0] = Thread.currentThread();
            done.countDown();
        });
        assertTrue(done.await(10, TimeUnit.SECONDS));
        assertNotSame(Thread.currentThread(), ranOn[0]);
        assertTrue(ranOn[0].getName().startsWith("t8-io-"));
        assertTrue("les fils ne retiennent pas le processus", ranOn[0].isDaemon());
    }

    @Test
    public void jamaisPlusDeFilsQueLaBorne() throws Exception {
        final int tasks = UiExecutors.IO_THREADS * 5;
        final Executor io = UiExecutors.io();
        final CountDownLatch release = new CountDownLatch(1);
        final CountDownLatch allDone = new CountDownLatch(tasks);
        final AtomicInteger running = new AtomicInteger();
        final AtomicInteger maxRunning = new AtomicInteger();
        final Set<Thread> threads = ConcurrentHashMap.newKeySet();

        for (int i = 0; i < tasks; i++) {
            io.execute(() -> {
                threads.add(Thread.currentThread());
                maxRunning.accumulateAndGet(running.incrementAndGet(), Math::max);
                try {
                    release.await(30, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    running.decrementAndGet();
                    allDone.countDown();
                }
            });
        }

        // les tâches bloquées occupent tous les fils : on attend qu'ils soient tous pris
        final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (running.get() < UiExecutors.IO_THREADS && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }
        // et on laisse aux tâches en trop le temps de démarrer, si elles le pouvaient
        Thread.sleep(200);
        assertEquals(UiExecutors.IO_THREADS, running.get());

        release.countDown();
        assertTrue("aucune tâche déposée n'est perdue", allDone.await(30, TimeUnit.SECONDS));
        assertEquals(UiExecutors.IO_THREADS, maxRunning.get());
        assertTrue(threads.size() <= UiExecutors.IO_THREADS);
    }

    @Test
    public void lExecuteurGardeEstRepris_apresUnArret() throws Exception {
        final Executor kept = UiExecutors.io();
        final CountDownLatch first = new CountDownLatch(1);
        kept.execute(first::countDown);
        assertTrue(first.await(10, TimeUnit.SECONDS));

        UiExecutors.shutdown();

        // la référence gardée avant l'arrêt reste valable : le groupe est recréé
        final CountDownLatch second = new CountDownLatch(1);
        kept.execute(second::countDown);
        assertTrue(second.await(10, TimeUnit.SECONDS));
    }

    @Test
    public void arreterDeuxFoisNeCasseRien() {
        UiExecutors.shutdown();
        UiExecutors.shutdown();
    }

    @Test
    public void lesTachesDejaDeposeesSAchevent_apresUnArret() throws Exception {
        final CountDownLatch started = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final CountDownLatch finished = new CountDownLatch(1);
        UiExecutors.io().execute(() -> {
            started.countDown();
            try {
                release.await(30, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            finished.countDown();
        });
        assertTrue(started.await(10, TimeUnit.SECONDS));

        UiExecutors.shutdown();
        release.countDown();

        assertTrue(finished.await(10, TimeUnit.SECONDS));
    }
}
