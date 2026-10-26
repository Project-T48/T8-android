package com.project_t48.t8.chat;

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

    private final ConcurrentHashMap<String, Long> limits = new ConcurrentHashMap<>();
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
        final long age = clock.getAsLong() - date;
        Long limit = idUser != null ? limits.get(idUser) : null;
        if (limit == null) {
            final Limit rule = rules.limitOf(idUser);
            limit = rule.displayMs;
            // un profil encore inconnu donne la règle par défaut : la garder figerait cette valeur
            if (idUser != null && rule.resolved) limits.put(idUser, limit);
        }
        return age > limit;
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
        if (idUser != null) limits.remove(idUser);
    }

    /**
     * Oublie toutes les durées (déconnexion).
     */
    public void clear() {
        limits.clear();
    }
}
