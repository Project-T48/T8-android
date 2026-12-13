package com.project_t48.t8.enumClass;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Les clés des fichiers JSON que {@code fonctionUserPreferences} range dans le dossier privé de
 * l'application ({@code <clé>.json}), et le type de groupe qui sert aussi d'étiquette aux listes.
 *
 * <p>Chaque clé dit à quoi appartient ce qu'elle contient ({@link Scope}) : c'est la liste que la
 * déconnexion lit pour savoir quoi effacer. Une clé nouvelle doit donc dire sa portée, le compilateur
 * l'exige, et {@code AccountDataTest} épingle le classement.
 */
public enum enumRefKeyCommon {
    /**
     * Clé d'une version précédente : plus rien ne l'écrit ni ne la lit.
     */
    modelInfoT8(Scope.LEGACY),
    /**
     * Les nouveautés de l'application : la même liste pour tous les comptes.
     */
    news(Scope.SHARED),
    /**
     * Les clés des groupes (secret, chiffré par le Keystore).
     */
    wsCommon(Scope.SECRET),
    /**
     * Le catalogue des cercles : le même pour tous les comptes. Le cercle d'un utilisateur est dans son
     * profil, pas ici.
     */
    Circle(Scope.SHARED),
    /**
     * La clé privée du flux (secret, chiffré par le Keystore).
     */
    wsPrivate(Scope.SECRET),
    /**
     * Les informations du compte rendues à la connexion : adresse, dates, lecture du 13e cercle.
     */
    users(Scope.ACCOUNT),
    /**
     * Le solde de points du compte.
     */
    pointsUserCurrent(Scope.ACCOUNT),
    /**
     * Les droits de cercle du compte, calculés par HiF (modelCircleRights).
     */
    circleRights(Scope.ACCOUNT),
    /**
     * Les réglages de l'application : l'affichage, le serveur, le son... Ils décrivent l'appareil.
     */
    setting(Scope.DEVICE),
    /**
     * Type de groupe : les groupes suivis. Sert aussi d'étiquette de page.
     */
    Suivi(Scope.ACCOUNT),
    /**
     * Tous les groupes connus du compte.
     */
    All(Scope.ACCOUNT),
    /**
     * Type de groupe : les groupes publics.
     */
    Public(Scope.ACCOUNT),
    /**
     * Type de groupe : les groupes protégés.
     */
    Protected(Scope.ACCOUNT),
    /**
     * Type de groupe : les groupes privés.
     */
    Private(Scope.ACCOUNT),
    /**
     * Clé d'une version précédente : plus rien ne l'écrit ni ne la lit.
     */
    groupSuivi(Scope.LEGACY),
    /**
     * Clé d'une version précédente : plus rien ne l'écrit ni ne la lit.
     */
    groupMessage(Scope.LEGACY),
    /**
     * L'identifiant d'installation (il désigne l'appareil, pas un compte).
     */
    idUniqueGenerate(Scope.DEVICE),

    /**
     * L'identifiant du compte connecté : effacé, plus personne n'est connecté.
     */
    idUserCurrent(Scope.ACCOUNT),

    /**
     * Les demandes d'adhésion du compte à des groupes privés.
     */
    requestGroupPrivate(Scope.ACCOUNT),
    /**
     * Étiquette de la page des demandes ; un fichier de ce nom est traité comme les demandes.
     */
    RequestPrivateGroup(Scope.ACCOUNT),
    /**
     * Label of the « Conversations » page (HiF CONVERSATIONS.md, owner 2026-12-08): the account's conversations with
     * one other person, out of « Suivi ». No file carries this name; it is erased with the account like the other lists.
     */
    Conversations(Scope.ACCOUNT),
    /**
     * Les versions des modules que le serveur annonce : les mêmes pour tous les comptes.
     */
    versionNewModule(Scope.SHARED),
    /**
     * Le second identifiant d'installation, celui des fichiers (il désigne l'appareil).
     */
    idUniqueGenerateToFile(Scope.DEVICE),
    /**
     * Les versions des catalogues (cercles, nouveautés) et de l'application déjà chargées sur cet
     * appareil : elles vont avec les catalogues conservés.
     */
    versionActualModule(Scope.DEVICE),
    /**
     * Les textes que HiF n'a pas encore enregistrés (file d'envoi hors ligne, Limbo de T7) : des messages
     * du compte, donc chiffrés et effacés à la déconnexion.
     */
    outbox(Scope.SECRET),
    /**
     * La section Alertes ({@code alerts.HeraldInbox}) : les alertes reçues par le compte (événements, maintenance) et
     * les jours que HiF les garde ; chiffrées et effacées à la déconnexion.
     */
    alertInbox(Scope.SECRET),
    /**
     * Les instances que le compte a visitées et ce que la dernière visite y a lu (ses points là-bas ;
     * {@code T7 identity.NarthexBook}) : des données du compte, effacées à la déconnexion.
     */
    instances(Scope.ACCOUNT),
    /**
     * The favourite instances, followed in real time (T7 {@code temple.ShrineRules}; owner, 2026-11-17): their public
     * addresses in the order chosen. Account data, erased at logout.
     */
    instanceFavourites(Scope.ACCOUNT),
    /**
     * Le maillon signé par l'ancien serveur principal pendant un changement de serveur
     * ({@code T7 identity.ExodusMove}), gardé jusqu'à ce que le nouveau l'accepte. L'ancien a fermé les sessions du
     * compte : le maillon doit survivre à la déconnexion qui suit. C'est un document public de la chaîne de l'identité,
     * pas un secret.
     */
    identityMove(Scope.DEVICE),
    /**
     * The public address of the main server as its card gave it ({@code client.MainOrigin}), for the address typed:
     * sent on every call. Device data, like the choice of server.
     */
    mainOrigin(Scope.DEVICE),
    /**
     * The texts other instances have not recorded yet, by canonical address ({@code instances.InstanceOutboxes},
     * HiF DISCUSSION.md phase 2): encrypted, erased at logout, like {@link #outbox}.
     */
    instanceOutbox(Scope.SECRET),
    /**
     * The identity each HiF gives itself on its card, by canonical address ({@code instances.InstanceProfiles}, HiF
     * beta-61): public data, kept through a logout.
     */
    instanceProfiles(Scope.DEVICE),
    /**
     * What the master gave of the identity at the last login by password ({@code T7 identity.Ark}, HiF
     * IDENTITY.md §5.7): the chain, the card and the copy of the account, for an emergency migration. Account data:
     * encrypted, erased at logout.
     */
    identityKept(Scope.SECRET),
    /**
     * The seed of the device key this installation registers in the card ({@code T7 identity.DeviceKey}): it signs
     * the consent to an emergency migration. Secret, erased at logout.
     */
    identityDevice(Scope.SECRET),
    /**
     * The old master an emergency replaced ({@code T7 identity.RuinFlow}): its address, to offer the return, the final
     * copy or the deletion when it answers again. Must outlive the logout that follows the emergency: device data.
     */
    identityFormer(Scope.DEVICE),
    /**
     * The number of the format T7 wrote its store in ({@code T7 host.Store.openFormat}, owner's choice M4; HiF
     * T8-VERS-T7.md, phase 8). It describes the installation, not an account: it survives the logout.
     */
    storeFormat(Scope.DEVICE),
    /**
     * The messages sent in single view this account opened on this device ({@code chat.FormatViews}, HiF FORMATS.md):
     * a media still in the cache is not shown again. Account data, erased at logout.
     */
    viewOnceSeen(Scope.ACCOUNT);

    /**
     * À quoi appartient ce qu'un fichier contient : c'est ce qui décide s'il survit à une déconnexion.
     */
    public enum Scope {
        /**
         * Les données d'un compte (profil, groupes, points, demandes) : effacées à la déconnexion, pour
         * que le compte suivant sur le même téléphone ne les trouve pas.
         */
        ACCOUNT,
        /**
         * Un secret d'un compte (clés de groupes, clé du flux) : comme {@link #ACCOUNT}, et chiffré sur
         * le disque. {@code fonctionUserPreferences.purgeSecrets} les efface aussi, seul.
         */
        SECRET,
        /**
         * Les données du serveur, les mêmes pour tous les comptes (catalogue des cercles, nouveautés,
         * versions annoncées) : conservées, les effacer ne protégerait personne et les ferait
         * retélécharger.
         */
        SHARED,
        /**
         * Ce qui décrit l'installation ou les goûts de la personne qui tient le téléphone (réglages,
         * identifiant d'installation, versions déjà chargées) : conservé.
         */
        DEVICE,
        /**
         * Une clé que plus aucun code n'écrit : un fichier laissé par une version précédente peut
         * contenir des données d'un compte, il est effacé s'il existe.
         */
        LEGACY
    }

    private final Scope scope;

    enumRefKeyCommon(Scope scope) {
        this.scope = scope;
    }

    /**
     * @return la portée de ce que ce fichier contient
     */
    @NonNull
    public Scope scope() {
        return scope;
    }

    /**
     * @param scope une portée
     * @return les clés de cette portée, dans l'ordre de déclaration
     */
    @NonNull
    public static List<enumRefKeyCommon> keysOf(@NonNull Scope scope) {
        final List<enumRefKeyCommon> keys = new ArrayList<>();
        for (enumRefKeyCommon key : values()) {
            if (key.scope == scope) keys.add(key);
        }
        return keys;
    }
}
