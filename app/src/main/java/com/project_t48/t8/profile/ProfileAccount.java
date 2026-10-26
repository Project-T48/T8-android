package com.project_t48.t8.profile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelUserUpdate;

/**
 * Ce que l'onglet Compte montre de l'utilisateur connecté, en valeurs et non en vues.
 *
 * <p>Le profil et les données du compte peuvent ne pas être arrivés (premier lancement, panne) : les
 * textes valent alors le vide, la lecture 13+ « non » et les dates {@code null}. L'écran s'affiche vide
 * plutôt que de planter.
 *
 * @param idUser           l'utilisateur connecté
 * @param name             son nom
 * @param signature        sa signature
 * @param email            l'adresse de connexion
 * @param read13Circle     lit-il les contenus signalés (13ème cercle) ?
 * @param birthDate        sa date de naissance, ou {@code null} si elle est inconnue
 * @param registrationDate sa date d'inscription, ou {@code null} si elle est inconnue
 */
public record ProfileAccount(@NonNull String idUser, @NonNull String name, @NonNull String signature,
                             @NonNull String email, boolean read13Circle,
                             @Nullable Long birthDate, @Nullable Long registrationDate) {

    /**
     * Une date de naissance de 0 ou moins est une date que l'utilisateur n'a pas donnée.
     */
    public boolean hasBirthDate() {
        return birthDate != null && birthDate >= 1;
    }

    /**
     * Applique une modification de profil confirmée par le serveur.
     *
     * <p>Le flux annonce aussi les modifications des autres membres : celles-ci ne changent rien ici.
     * La photo non plus : elle ne se lit pas dans ce compte (l'avatar du haut de l'écran la suit).
     *
     * @return le compte modifié, ou {@code null} si la modification ne concerne pas ce compte. Une
     * modification qui concerne ce compte rend toujours un nouveau compte, même si la valeur est la
     * même : l'écran s'en sert aussi pour savoir que la modification demandée a abouti
     */
    @Nullable
    public ProfileAccount apply(@NonNull modelUserUpdate update) {
        if (update.getRefUpdate() == null || !idUser.equals(update.getIdUser())) return null;
        final String value = update.getValueUpdate() != null ? update.getValueUpdate() : "";
        return switch (update.getRefUpdate()) {
            case name -> new ProfileAccount(idUser, value, signature, email, read13Circle, birthDate, registrationDate);
            case signature -> new ProfileAccount(idUser, name, value, email, read13Circle, birthDate, registrationDate);
            case read13Circle -> new ProfileAccount(idUser, name, signature, email, Boolean.parseBoolean(value), birthDate, registrationDate);
            default -> null;
        };
    }
}
