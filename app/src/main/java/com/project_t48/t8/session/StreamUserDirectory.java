package com.project_t48.t8.session;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/**
 * L'annuaire des profils, rempli par le flux et interrogé de tous les fils.
 *
 * <h2>Accès concurrents</h2>
 * <ul>
 *   <li>les profils et les dates des demandes sont dans deux {@link ConcurrentHashMap} : une lecture
 *       ne bloque jamais, une écriture ne bloque que les écritures de la même case ;</li>
 *   <li>l'attente d'une réponse se fait sur un moniteur : l'appelant qui le peut y dort jusqu'à
 *       l'arrivée du profil, au plus {@value #WAIT_MS} ms ; {@link #put} et {@link #putAll} le
 *       réveillent. Un seul moniteur pour tous les profils : un réveil de trop ne coûte qu'un test
 *       de plus à chaque dormeur ;</li>
 *   <li>un fil ne dort jamais s'il est celui de l'affichage (il gèlerait l'écran) ou celui du flux
 *       (il empêcherait la réponse d'arriver, puisque c'est lui qui la reçoit).</li>
 * </ul>
 *
 * <p>Ces garanties sont celles de l'ancien {@code modelCommonWs} : la logique est la même, déplacée.
 */
public final class StreamUserDirectory implements UserDirectory {

    /**
     * Combien de temps un appelant autorisé à attendre patiente avant de rendre la main sans le
     * profil demandé : un utilisateur inconnu du serveur ne répond jamais.
     */
    static final long WAIT_MS = 5000L;
    /**
     * En dessous de ce délai, une demande déjà partie pour un profil n'est pas renvoyée : un écran
     * qui se redessine redemanderait sinon le même profil à chaque passage.
     */
    static final long REPEAT_MS = 5000L;

    private final ConcurrentHashMap<String, modelUserWs> users = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> requestedAt = new ConcurrentHashMap<>();
    private final Object monitor = new Object();
    /**
     * Vrai sur le fil qui délivre les événements du flux : il ne doit jamais attendre une réponse
     * que lui seul peut recevoir.
     */
    private final ThreadLocal<Boolean> onSocketThread = ThreadLocal.withInitial(() -> false);

    private final UserRequester requester;
    private final BooleanSupplier onUiThread;
    private final LongSupplier clockMs;
    private final long waitMs;
    private final long repeatMs;

    /**
     * @param requester  ce qui envoie les demandes au serveur
     * @param onUiThread vrai quand le fil appelant est celui de l'affichage
     */
    public StreamUserDirectory(@NonNull UserRequester requester, @NonNull BooleanSupplier onUiThread) {
        this(requester, onUiThread, () -> System.nanoTime() / 1_000_000L, WAIT_MS, REPEAT_MS);
    }

    /**
     * Pour les tests : l'horloge des demandes et les délais se règlent.
     *
     * @param clockMs  l'heure, en millisecondes, qui date les demandes
     * @param waitMs   la durée maximale de l'attente d'une réponse
     * @param repeatMs le délai sous lequel une demande n'est pas renvoyée
     */
    StreamUserDirectory(@NonNull UserRequester requester, @NonNull BooleanSupplier onUiThread,
                        @NonNull LongSupplier clockMs, long waitMs, long repeatMs) {
        this.requester = requester;
        this.onUiThread = onUiThread;
        this.clockMs = clockMs;
        this.waitMs = waitMs;
        this.repeatMs = repeatMs;
    }

    @Override
    @Nullable
    public modelUserWs peek(@Nullable String idUser) {
        return idUser == null ? null : users.get(idUser);
    }

    @Override
    @Nullable
    public modelUserWs await(@Nullable String idUser) {
        if (idUser == null) return null;

        if (!users.containsKey(idUser)) {
            final ArrayList<String> idUsers = new ArrayList<>();
            idUsers.add(idUser);
            request(idUsers);
        }
        return users.get(idUser);
    }

    @Override
    public void request(@NonNull Collection<String> idUsers) {
        final ArrayList<String> missing = new ArrayList<>();
        for (String id : idUsers) {
            if (id != null && !users.containsKey(id) && !missing.contains(id)) missing.add(id);
        }
        if (missing.isEmpty()) return;

        if (!requester.canRequest()) return;

        final long now = clockMs.getAsLong();
        final ArrayList<String> toRequest = new ArrayList<>();
        for (String id : missing) {
            final Long previous = requestedAt.get(id);
            if (previous == null || now - previous >= repeatMs) {
                requestedAt.put(id, now);
                toRequest.add(id);
            }
        }
        if (!toRequest.isEmpty()) requester.send(toRequest);

        if (mustNotBlock()) return;

        final long deadline = System.nanoTime() + waitMs * 1_000_000L;
        synchronized (monitor) {
            while (!users.keySet().containsAll(missing)) {
                final long left = (deadline - System.nanoTime()) / 1_000_000L;
                if (left <= 0) break;
                try {
                    monitor.wait(left);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    /**
     * Le fil d'affichage et celui du flux ne doivent pas attendre : le premier gèlerait l'écran,
     * le second empêcherait la réponse attendue d'arriver.
     */
    private boolean mustNotBlock() {
        return onUiThread.getAsBoolean() || onSocketThread.get();
    }

    @Override
    public void setOnSocketThread(boolean on) {
        onSocketThread.set(on);
    }

    @Override
    public void put(@Nullable String idUser, @Nullable modelUserWs user) {
        if (idUser == null || user == null) return;
        users.put(idUser, user);
        requestedAt.remove(idUser);
        wakeWaiters();
    }

    @Override
    public void putAll(@NonNull Collection<modelUserWs> received) {
        for (modelUserWs userWs : received) {
            if (userWs == null || userWs.getIdUser() == null) continue;
            users.put(userWs.getIdUser(), userWs);
            requestedAt.remove(userWs.getIdUser());
        }
        wakeWaiters();
    }

    @NonNull
    @Override
    public Collection<modelUserWs> known() {
        return new java.util.ArrayList<>(users.values());
    }

    @Override
    public void clear() {
        users.clear();
        requestedAt.clear();
        wakeWaiters();
    }

    private void wakeWaiters() {
        synchronized (monitor) {
            monitor.notifyAll();
        }
    }
}
