package com.project_t48.t8.client;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionUserPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * Ce que l'application garde sur le disque du téléphone pour un compte, et ce qu'une déconnexion en
 * efface. C'est la liste elle-même, sans accès au disque : {@link AccountDataPurge} l'applique,
 * {@code AccountDataTest} l'épingle.
 *
 * <h2>Effacé à la déconnexion volontaire</h2>
 * <ul>
 *   <li>les fichiers JSON des clés {@link enumRefKeyCommon.Scope#ACCOUNT ACCOUNT} (informations du compte —
 *       adresse et dates —, points, listes de groupes, demandes d'adhésion, identifiant du compte),
 *       {@link enumRefKeyCommon.Scope#SECRET SECRET} (clés des groupes et du flux) et
 *       {@link enumRefKeyCommon.Scope#LEGACY LEGACY} (clés d'anciennes versions, qui peuvent contenir
 *       des données d'un compte) ;</li>
 *   <li>les dossiers {@link #FILES_FOLDERS} du stockage privé : médias de groupes d'anciennes versions et
 *       prises de vue en attente d'envoi ;</li>
 *   <li>les dossiers {@link #CACHE_FOLDERS} du cache : images réduites pour l'envoi, rapports de problème
 *       (captures d'écran et journaux, qui peuvent montrer les messages du compte) ;</li>
 *   <li>les groupes sans serveur (dossiers {@code mesh-…} : chartes, messages, clé d'appareil) : HiF n'en
 *       garde rien, ils sont donc perdus (titulaire, 2026-11-15) ;</li>
 *   <li>le cache disque et le cache mémoire de Glide : avatars, fonds de groupes et médias des
 *       conversations du compte quitté, gardés par adresse ;</li>
 *   <li>les envois en attente : les travaux de WorkManager sont annulés et leurs commandes
 *       ({@code serviceUploadFile}) supprimées ;</li>
 *   <li>les notifications encore affichées (un échec d'envoi nomme un fichier du compte quitté).</li>
 * </ul>
 *
 * <h2>Conservé</h2>
 * <ul>
 *   <li>les réglages ({@code setting}) : affichage, couleur d'accent, son, serveur choisi, période
 *       d'actualisation... Ils décrivent l'appareil et les goûts de la personne qui le tient ; la
 *       déconnexion ne doit pas les lui faire refaire, et ils ne contiennent aucune donnée de compte ;</li>
 *   <li>les identifiants d'installation, les versions des catalogues déjà chargés ({@code
 *       versionActualModule}) et celles que le serveur annonce ;</li>
 *   <li>le catalogue des cercles et les nouveautés : les mêmes pour tous les comptes, les effacer ne
 *       protège personne et les ferait retélécharger ;</li>
 *   <li>le jeton d'appareil de T7 ({@code t7-session}) : il désigne l'appareil, pas la session (voir
 *       {@code accounts.logout} de T7) ;</li>
 *   <li>la clé du Keystore qui chiffre les secrets (elle ne sert qu'à cet appareil), l'état « notifications
 *       déjà demandées » ({@code activityPermission}) et les canaux de notification : réglages d'appareil.</li>
 * </ul>
 */
public final class AccountData {

    /**
     * Les dossiers du stockage privé ({@code getFilesDir()}) qui ne servent qu'au compte courant : les médias
     * de groupes que d'anciennes versions y copiaient, et les photos et vidéos prises dans l'application
     * pour être envoyées.
     */
    public static final List<String> FILES_FOLDERS = List.of(
            fonctionUserPreferences.GROUP_MEDIA_DIR, fonctionUserPreferences.CAPTURE_DIR);

    /**
     * Les dossiers du cache ({@code getCacheDir()}) qui ne servent qu'au compte courant : les images
     * réduites avant leur dépôt.
     */
    public static final List<String> CACHE_FOLDERS = List.of(fonctionUserPreferences.RESIZE_DIR,
            com.project_t48.t8.report.ReportFiles.FOLDER, com.project_t48.t8.instances.InstanceFiles.DIR);

    private AccountData() {
    }

    /**
     * Les clés dont le fichier est effacé à la déconnexion : les données du compte, ses secrets, et les
     * clés d'anciennes versions.
     *
     * @return la liste, dans l'ordre de déclaration de l'énumération
     */
    @NonNull
    public static List<enumRefKeyCommon> keysToErase() {
        final List<enumRefKeyCommon> keys = new ArrayList<>();
        for (enumRefKeyCommon key : enumRefKeyCommon.values()) {
            switch (key.scope()) {
                case ACCOUNT, SECRET, LEGACY -> keys.add(key);
                case SHARED, DEVICE -> {
                }
            }
        }
        return keys;
    }

    /**
     * Les clés dont le fichier est conservé à la déconnexion.
     */
    @NonNull
    public static List<enumRefKeyCommon> keysToKeep() {
        final List<enumRefKeyCommon> keys = new ArrayList<>(List.of(enumRefKeyCommon.values()));
        keys.removeAll(keysToErase());
        return keys;
    }

    /**
     * Les listes de groupes du compte, d'où l'on tire les identifiants dont il faut nettoyer les médias.
     */
    @NonNull
    public static List<enumRefKeyCommon> groupListKeys() {
        return List.of(enumRefKeyCommon.All, enumRefKeyCommon.Suivi, enumRefKeyCommon.Public,
                enumRefKeyCommon.Protected, enumRefKeyCommon.Private);
    }

    /**
     * Faut-il effacer les données du compte précédent quand ce compte se connecte ?
     *
     * <p>Une déconnexion volontaire a déjà tout effacé ({@code previous} est alors vide). Mais une session
     * expirée garde le profil local — il n'y a qu'à se reconnecter —, et c'est peut-être une autre
     * personne qui se connecte ensuite : elle ne doit pas hériter des groupes, de l'adresse ni des clés du
     * premier. Reconnecter le <em>même</em> compte ne touche à rien.
     *
     * @param previous le compte dont les données sont sur le disque, vide s'il n'y en a pas
     * @param next     le compte qui se connecte
     */
    public static boolean shouldPurgeOnLogin(@Nullable String previous, @Nullable String next) {
        if (previous == null || previous.isEmpty()) return false;
        // une réponse sans identifiant ne prouve pas qu'il s'agit d'un autre compte
        if (next == null || next.isEmpty()) return false;
        return !previous.equals(next);
    }
}
