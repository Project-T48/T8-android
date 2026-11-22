package com.project_t48.t8.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.enumClass.enumRefKeyCommon.Scope;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Ce qu'une déconnexion efface du téléphone, et ce qu'elle laisse : la liste elle-même, épinglée. Ajouter
 * une clé à l'énumération oblige à dire sa portée ; la changer fait échouer ici, pour que ce soit un choix.
 */
public class AccountDataTest {

    private static Set<enumRefKeyCommon> set(enumRefKeyCommon... keys) {
        return new HashSet<>(Arrays.asList(keys));
    }

    @Test
    public void everyKeyHasAScope() {
        for (enumRefKeyCommon key : enumRefKeyCommon.values()) assertNotNull(key.name(), key.scope());
    }

    @Test
    public void theAccountDataAndTheSecretsAreErased() {
        final Set<enumRefKeyCommon> erased = new HashSet<>(AccountData.keysToErase());

        // les informations du compte, ses points, ses demandes, son identifiant...
        assertTrue(erased.containsAll(set(enumRefKeyCommon.users, enumRefKeyCommon.pointsUserCurrent,
                enumRefKeyCommon.idUserCurrent, enumRefKeyCommon.requestGroupPrivate,
                enumRefKeyCommon.RequestPrivateGroup)));
        // ... toutes les listes de groupes ...
        assertTrue(erased.containsAll(set(enumRefKeyCommon.All, enumRefKeyCommon.Suivi,
                enumRefKeyCommon.Public, enumRefKeyCommon.Protected, enumRefKeyCommon.Private)));
        // ... et les clés des groupes et du flux
        assertTrue(erased.containsAll(set(enumRefKeyCommon.wsCommon, enumRefKeyCommon.wsPrivate)));
    }

    @Test
    public void whatNoCodeWritesAnyMoreIsErasedIfAnOlderVersionLeftIt() {
        final Set<enumRefKeyCommon> erased = new HashSet<>(AccountData.keysToErase());

        assertTrue(erased.containsAll(set(enumRefKeyCommon.modelInfoT8, enumRefKeyCommon.groupSuivi,
                enumRefKeyCommon.groupMessage)));
    }

    @Test
    public void theSettingsOfTheDeviceSurviveALogout() {
        final Set<enumRefKeyCommon> kept = new HashSet<>(AccountData.keysToKeep());

        // les réglages : affichage, accent, son, serveur choisi, période d'actualisation
        assertTrue(kept.contains(enumRefKeyCommon.setting));
        // l'identité de l'installation
        assertTrue(kept.containsAll(set(enumRefKeyCommon.idUniqueGenerate, enumRefKeyCommon.idUniqueGenerateToFile)));
        // les versions déjà chargées vont avec les catalogues conservés
        assertTrue(kept.contains(enumRefKeyCommon.versionActualModule));
    }

    @Test
    public void theCataloguesTheSameForEveryAccountAreKept() {
        final Set<enumRefKeyCommon> kept = new HashSet<>(AccountData.keysToKeep());

        assertTrue(kept.containsAll(set(enumRefKeyCommon.Circle, enumRefKeyCommon.news,
                enumRefKeyCommon.versionNewModule)));
    }

    @Test
    public void exactlyTheKeptKeysAreTheOnesNotErased() {
        final List<enumRefKeyCommon> all = new ArrayList<>(Arrays.asList(enumRefKeyCommon.values()));
        final Set<enumRefKeyCommon> erased = new HashSet<>(AccountData.keysToErase());
        final Set<enumRefKeyCommon> kept = new HashSet<>(AccountData.keysToKeep());

        assertEquals(all.size(), erased.size() + kept.size());
        for (enumRefKeyCommon key : erased) assertFalse(key.name(), kept.contains(key));
        // le classement complet, épinglé
        assertEquals(set(enumRefKeyCommon.modelInfoT8, enumRefKeyCommon.wsCommon, enumRefKeyCommon.wsPrivate,
                enumRefKeyCommon.users, enumRefKeyCommon.pointsUserCurrent, enumRefKeyCommon.circleRights,
                enumRefKeyCommon.Suivi,
                enumRefKeyCommon.All, enumRefKeyCommon.Public, enumRefKeyCommon.Protected,
                enumRefKeyCommon.Private, enumRefKeyCommon.groupSuivi, enumRefKeyCommon.groupMessage,
                enumRefKeyCommon.idUserCurrent, enumRefKeyCommon.requestGroupPrivate,
                enumRefKeyCommon.RequestPrivateGroup, enumRefKeyCommon.outbox, enumRefKeyCommon.alertInbox,
                // the instances visited, with the account's points there (T8 beta60)
                enumRefKeyCommon.instances,
                // the favourite instances, followed in real time (T8 beta62)
                enumRefKeyCommon.instanceFavourites,
                // the texts other instances have not recorded yet (T8 beta66)
                enumRefKeyCommon.instanceOutbox,
                // the identity kept for an emergency and the seed of the device key (T8 beta75)
                enumRefKeyCommon.identityKept, enumRefKeyCommon.identityDevice), erased);
        assertEquals(set(enumRefKeyCommon.news, enumRefKeyCommon.Circle, enumRefKeyCommon.setting,
                enumRefKeyCommon.idUniqueGenerate, enumRefKeyCommon.versionNewModule,
                enumRefKeyCommon.idUniqueGenerateToFile, enumRefKeyCommon.versionActualModule,
                // the move of a change of server must outlive the logout that follows it (T8 beta56)
                enumRefKeyCommon.identityMove,
                // the public address of the main server, read on its card: device data (T8 beta65)
                enumRefKeyCommon.mainOrigin,
                // the identities the HiF gave on their cards: public, device data (T8 beta68)
                enumRefKeyCommon.instanceProfiles,
                // the old master an emergency replaced must outlive the logout that follows it (T8 beta75)
                enumRefKeyCommon.identityFormer), kept);
    }

    @Test
    public void theSecretsAreTheKeysOfTheSecretScope() {
        // fonctionUserPreferences chiffre exactement ces fichiers : la liste ne se tient plus à part
        // the offline send queue holds messages of the account (T8 beta55)
        // the Alerts section holds the account's alerts (T8 beta57)
        // the send queues of the other instances hold messages of the account too (T8 beta66)
        // the identity kept for an emergency and the seed of the device key (T8 beta75)
        assertEquals(Arrays.asList(enumRefKeyCommon.wsCommon, enumRefKeyCommon.wsPrivate, enumRefKeyCommon.outbox,
                enumRefKeyCommon.alertInbox, enumRefKeyCommon.instanceOutbox, enumRefKeyCommon.identityKept,
                enumRefKeyCommon.identityDevice), enumRefKeyCommon.keysOf(Scope.SECRET));
    }

    @Test
    public void theGroupListsAreAllAccountData() {
        for (enumRefKeyCommon key : AccountData.groupListKeys()) {
            assertEquals(key.name(), Scope.ACCOUNT, key.scope());
        }
        assertEquals(5, AccountData.groupListKeys().size());
    }

    @Test
    public void theFoldersOfTheAccountAreTheKnownOnes() {
        assertEquals(Arrays.asList("T8", "T8_capture"), AccountData.FILES_FOLDERS);
        // the copies of the files sent to other instances (T8 beta67)
        assertEquals(Arrays.asList("T8_Resize", "reports", "instance_upload"), AccountData.CACHE_FOLDERS);
    }

    @Test
    public void aFolderNeverCarriesTheNameOfAKeptFile() {
        // les fichiers conservés sont <clé>.json à la racine du stockage privé ; aucun dossier effacé n'en porte le nom
        for (String folder : AccountData.FILES_FOLDERS) {
            for (enumRefKeyCommon key : AccountData.keysToKeep()) {
                assertFalse(folder, folder.equals(key.name() + ".json"));
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // la connexion d'un autre compte après une session expirée
    // ---------------------------------------------------------------------------------------------

    @Test
    public void anotherAccountLoggingInErasesThePreviousOne() {
        assertTrue(AccountData.shouldPurgeOnLogin("alice", "bob"));
    }

    @Test
    public void theSameAccountLoggingInAgainKeepsItsData() {
        assertFalse(AccountData.shouldPurgeOnLogin("alice", "alice"));
    }

    @Test
    public void nobodyOnTheDiskMeansNothingToErase() {
        // après une déconnexion volontaire, tout est déjà effacé
        assertFalse(AccountData.shouldPurgeOnLogin("", "bob"));
        assertFalse(AccountData.shouldPurgeOnLogin(null, "bob"));
    }

    @Test
    public void anAnswerWithoutIdentifierProvesNothing() {
        assertFalse(AccountData.shouldPurgeOnLogin("alice", ""));
        assertFalse(AccountData.shouldPurgeOnLogin("alice", null));
    }

    @Test
    public void theComparisonIsExact() {
        // deux identifiants qui ne diffèrent que par la casse sont deux comptes
        assertTrue(AccountData.shouldPurgeOnLogin("Alice", "alice"));
    }
}
