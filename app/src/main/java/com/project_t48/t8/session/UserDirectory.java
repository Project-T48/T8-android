package com.project_t48.t8.session;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelUserWs;

import java.util.Collection;
import java.util.Collections;

/**
 * L'annuaire des profils publics que l'application a rencontrés : les membres d'un groupe, les
 * auteurs des messages, l'utilisateur courant.
 *
 * <p>Il est rempli par le flux (la réponse à une demande de profils) et par les écrans qui chargent
 * des profils eux-mêmes ; il est lu par l'affichage, les services et la bulle. Tous les fils s'en
 * servent : une implémentation doit donc être sûre vis-à-vis d'accès concurrents.
 *
 * <p>Les noms disent ce que fait chaque appel, ce que {@code getUserService} (qui pouvait envoyer une
 * demande et attendre cinq secondes sous un nom de simple lecture) ne faisait pas :
 * <ul>
 *   <li>{@link #peek} lit, et ne fait rien d'autre ;</li>
 *   <li>{@link #await} lit, demande ce qui manque et attend la réponse si le fil le permet ;</li>
 *   <li>{@link #request} demande ce qui manque, et attend de même ;</li>
 *   <li>{@link #put} et {@link #putAll} rangent ce que le serveur a rendu.</li>
 * </ul>
 */
public interface UserDirectory {

    /**
     * Le profil s'il est déjà en mémoire, sans rien demander à personne. Peut être appelé de partout,
     * dans une liaison de ligne comme dans un clic.
     */
    @Nullable
    modelUserWs peek(@Nullable String idUser);

    /**
     * Le profil d'un utilisateur, demandé au serveur s'il n'est pas encore connu.
     *
     * <p>Sur un fil de travail, l'appel attend la réponse, cinq secondes au plus. Sur le fil
     * d'affichage ou sur celui du flux il n'attend jamais : la demande part, et l'appel rend le profil
     * déjà connu ou {@code null} — l'appelant le trouvera au passage suivant.
     */
    @Nullable
    modelUserWs await(@Nullable String idUser);

    /**
     * Demande au serveur les profils qui manquent, et les attend si le fil appelant le permet (voir
     * {@link #await}).
     *
     * <p>Une liste vide, ou des profils tous connus, rend la main aussitôt. Sans flux ouvert ou sans
     * clé de session, rien ne peut arriver : l'appel ne patiente pas pour rien.
     */
    void request(@NonNull Collection<String> idUsers);

    /**
     * Range le profil reçu et réveille ceux qui l'attendent. Sans effet si l'identifiant ou le profil
     * manque.
     */
    void put(@Nullable String idUser, @Nullable modelUserWs user);

    /**
     * Range des profils reçus, chacun sous son identifiant, et réveille ceux qui les attendent. Les
     * profils sans identifiant sont ignorés.
     */
    void putAll(@NonNull Collection<modelUserWs> users);

    /**
     * Marque le fil courant comme celui qui délivre les événements du flux, le temps d'un rappel :
     * il ne doit jamais attendre une réponse que lui seul peut recevoir.
     */
    void setOnSocketThread(boolean on);

    /**
     * Oublie tous les profils, et les demandes en cours : la session change de compte.
     */
    void clear();

    /** The profiles in memory now (the people the application met): the serverless groups invite among them. */
    @NonNull
    default Collection<modelUserWs> known() {
        return Collections.emptyList();
    }
}
