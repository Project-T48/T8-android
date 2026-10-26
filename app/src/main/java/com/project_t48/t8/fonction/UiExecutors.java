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
 * Où s'exécute le travail que l'interface délègue : un petit groupe de fils d'entrées-sorties
 * partagé, et le fil d'affichage.
 *
 * <h2>Pourquoi</h2>
 * Le code lance un {@code new Thread(...)} ou un {@code Executors.newSingleThreadExecutor()} à la
 * demande (une cinquantaine de sites relevés), y compris dans des liaisons de liste : un défilement
 * rapide crée autant de fils que de lignes passées à l'écran, et un exécuteur jamais arrêté garde
 * son fil vivant. Un seul groupe borné remet ce travail en file au lieu de le multiplier.
 *
 * <h2>Ce que le groupe garantit</h2>
 * <ul>
 *   <li>au plus {@value #IO_THREADS} tâches s'exécutent en même temps ; les suivantes attendent,
 *       dans l'ordre d'arrivée ;</li>
 *   <li>un fil inactif disparaît au bout de {@value #IDLE_SECONDS} s : au repos, l'application n'en
 *       garde aucun pour ce groupe ;</li>
 *   <li>la file d'attente n'est pas bornée : une tâche déposée n'est jamais refusée ni perdue.
 *       Une tâche qui n'a plus d'intérêt une fois en attente (la ligne a défilé) doit le constater
 *       elle-même en démarrant — par exemple en comparant l'étiquette de sa vue, comme le fait
 *       {@link UserAvatarLoader} ;</li>
 *   <li>une exception non interceptée dans une tâche suit le chemin habituel d'Android (fil fautif,
 *       gestionnaire d'exceptions de l'application) : rien n'est avalé en silence.</li>
 * </ul>
 *
 * <p>Le travail réseau passe toujours par {@code t8Call}, qui a son propre fil ; ce groupe est pour
 * le reste (décodage, lecture de fichier, calcul). Il ne doit pas porter d'attente longue — une
 * tâche qui bloque occupe l'un des {@value #IO_THREADS} fils pour toutes les autres.
 */
public final class UiExecutors {

    /**
     * Le nombre maximal de tâches simultanées.
     */
    static final int IO_THREADS = 4;

    /**
     * Combien de temps un fil sans tâche est gardé avant de s'arrêter.
     */
    static final long IDLE_SECONDS = 30;

    @Nullable
    private static ThreadPoolExecutor pool;

    /**
     * Ce que {@link #io()} rend : la tâche est déposée dans le groupe courant, recréé s'il a été
     * arrêté entre-temps. Un appelant qui a gardé cette référence n'est donc pas cassé par
     * {@link #shutdown()}.
     */
    private static final Executor IO = UiExecutors::submit;

    private UiExecutors() {
    }

    /**
     * Le groupe de fils partagé pour le travail hors du fil d'affichage.
     */
    @NonNull
    public static Executor io() {
        return IO;
    }

    /**
     * Exécute la tâche sur le fil d'affichage, sans attendre qu'elle se termine (directement si on y
     * est déjà). Voir {@link fonctionCallHandlerSecure#runOnUiThread}, dont c'est le point d'entrée
     * unique pour les nouveaux sites.
     */
    public static void runOnUiThread(@NonNull Runnable task) {
        fonctionCallHandlerSecure.runOnUiThread(task);
    }

    /**
     * Arrête le groupe d'entrées-sorties : les tâches déjà déposées s'achèvent, aucune autre n'est
     * prise par ce groupe-là. Le prochain appel de {@link #io()} en ouvre un nouveau.
     *
     * <p>À appeler quand plus rien ne peut les utiliser (la déconnexion, la fin des tests) ; le
     * processus qui s'arrête n'en a pas besoin, ses fils sont des démons.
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
        // sans cela les fils du cœur restent même au repos
        created.allowCoreThreadTimeOut(true);
        return created;
    }

    /**
     * Des fils démons, nommés (un vidage de fils les reconnaît), un cran sous le fil d'affichage.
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
