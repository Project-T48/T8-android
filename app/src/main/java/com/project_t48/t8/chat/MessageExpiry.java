package com.project_t48.t8.chat;

import java.util.concurrent.atomic.AtomicLong;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelMessageGroup;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Dit si un message a passé sa durée d'affichage.
 *
 * <p>La durée dépend de l'auteur (de son cercle) et se calculait dans le contrôleur du chat, derrière
 * une méthode statique et une table statique. Elle vit ici, sans rien d'Android : la règle d'un auteur
 * est demandée à une {@link Rules} que l'application fournit, et l'heure à une horloge que les tests
 * remplacent.
 *
 * <p>Les durées retenues se lisent depuis les fils du flux comme depuis l'affichage : la table est
 * concurrente. Elle ne retient que les durées établies (voir {@link Limit#resolved}) : celle d'un profil
 * encore inconnu est la valeur par défaut, et la garder la figerait.
 */
public final class MessageExpiry {

    /**
     * La durée d'affichage d'un auteur, et si elle repose sur une règle établie.
     */
    public static final class Limit {
        final long displayMs;
        final boolean resolved;

        /**
         * @param displayMs la durée d'affichage, en millisecondes
         * @param resolved  faux quand le profil ou les cercles manquent encore : la durée est celle par
         *                  défaut et ne doit pas être retenue
         */
        public Limit(long displayMs, boolean resolved) {
            this.displayMs = displayMs;
            this.resolved = resolved;
        }
    }

    /**
     * Où trouver la règle d'un auteur.
     */
    public interface Rules {
        @NonNull
        Limit limitOf(@Nullable String idUser);
    }

    /** Relevé à chaque changement de règles annoncé par HiF : chaque instance oublie alors ses durées retenues. */
    private static final AtomicLong GENERATION = new AtomicLong();

    /**
     * Combien de temps une durée non établie (profil pas encore arrivé, durée que HiF n'a pas dite) sert avant
     * d'être redemandée. Sans ce délai, chaque ligne affichée la redemandait à chaque seconde, et la demande
     * relisait les préférences du cercle sur le disque, sur le fil d'affichage.
     */
    static final long UNRESOLVED_TTL_MS = 5_000L;

    private final ConcurrentHashMap<String, Long> limits = new ConcurrentHashMap<>();
    /**
     * Les durées non établies et l'heure où elles ont été demandées : {@code {durée, heure}}.
     */
    private final ConcurrentHashMap<String, long[]> unresolved = new ConcurrentHashMap<>();
    private final AtomicLong seenGeneration = new AtomicLong(GENERATION.get());
    private final Rules rules;
    private final LongSupplier clock;

    public MessageExpiry(@NonNull Rules rules) {
        this(rules, System::currentTimeMillis);
    }

    MessageExpiry(@NonNull Rules rules, @NonNull LongSupplier clock) {
        this.rules = rules;
        this.clock = clock;
    }

    /**
     * Vrai quand le message, daté de {@code date}, a dépassé la durée d'affichage de son auteur.
     */
    public boolean isObsolete(long date, @Nullable String idUser) {
        return remainingMs(date, idUser) < 0;
    }

    /**
     * Le temps qui reste au message avant de passer sa durée d'affichage : négatif quand il l'a passée,
     * {@link Long#MAX_VALUE} quand sa durée est illimitée. Le minuteur d'une ligne se règle dessus au lieu de
     * vérifier chaque seconde.
     */
    public long remainingMs(long date, @Nullable String idUser) {
        final long generation = GENERATION.get();
        if (seenGeneration.getAndSet(generation) != generation) {
            limits.clear();
            unresolved.clear();
        }
        final long now = clock.getAsLong();
        final long limit = limitOf(idUser, now);
        if (limit == Long.MAX_VALUE) return Long.MAX_VALUE;
        return limit - (now - date);
    }

    private long limitOf(@Nullable String idUser, long now) {
        if (idUser == null) return rules.limitOf(null).displayMs;
        final Long known = limits.get(idUser);
        if (known != null) return known;
        final long[] pending = unresolved.get(idUser);
        if (pending != null && now - pending[1] >= 0 && now - pending[1] < UNRESOLVED_TTL_MS) return pending[0];

        final Limit rule = rules.limitOf(idUser);
        // un profil encore inconnu donne la règle par défaut : la garder figerait cette valeur ; elle sert
        // seulement quelques secondes, le temps que le profil arrive
        if (rule.resolved) {
            limits.put(idUser, rule.displayMs);
            unresolved.remove(idUser);
        } else {
            unresolved.put(idUser, new long[]{rule.displayMs, now});
        }
        return rule.displayMs;
    }

    /**
     * Remet à jour l'état « obsolète » de chaque message de la liste.
     *
     * <p>Les fils du flux écrivent dans cette liste sous son verrou : le parcours le prend aussi.
     */
    public void refresh(@Nullable List<modelMessageGroup> messages) {
        if (messages == null) return;
        synchronized (messages) {
            for (modelMessageGroup message : messages) {
                if (message != null) message.setObsolete(isObsolete(message.getDate(), message.getIdUser()));
            }
        }
    }

    /**
     * Oublie la durée de cet auteur : la suivante est redemandée. À appeler quand sa règle change
     * (achat de cercle).
     */
    public void invalidate(@Nullable String idUser) {
        if (idUser == null) return;
        limits.remove(idUser);
        unresolved.remove(idUser);
    }

    /**
     * HiF a annoncé que des durées d'affichage ont changé (alerte {@code circleChange}) : toutes les durées retenues,
     * dans tous les écrans, sont redemandées. Les changements sont rares : tout oublier coûte peu.
     */
    public static void rulesChanged() {
        GENERATION.incrementAndGet();
    }

    /**
     * Oublie toutes les durées (déconnexion).
     */
    public void clear() {
        limits.clear();
        unresolved.clear();
    }
}
