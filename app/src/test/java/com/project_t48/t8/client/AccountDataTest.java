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
 * What signing out erases from the phone, and what it leaves: the list itself, pinned. Adding a key to the
 * enumeration requires stating its scope; changing it fails here, so that it is a choice.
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

        // the account's information, its points, its requests, its identifier...
        assertTrue(erased.containsAll(set(enumRefKeyCommon.users, enumRefKeyCommon.pointsUserCurrent,
                enumRefKeyCommon.idUserCurrent, enumRefKeyCommon.requestGroupPrivate,
                enumRefKeyCommon.RequestPrivateGroup)));
        // ... all the group lists ...
        assertTrue(erased.containsAll(set(enumRefKeyCommon.All, enumRefKeyCommon.Suivi,
                enumRefKeyCommon.Public, enumRefKeyCommon.Protected, enumRefKeyCommon.Private)));
        // ... and the keys of the groups and of the stream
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

        // the settings: display, accent, sound, chosen server, refresh period
        assertTrue(kept.contains(enumRefKeyCommon.setting));
        // the identity of the installation
        assertTrue(kept.containsAll(set(enumRefKeyCommon.idUniqueGenerate, enumRefKeyCommon.idUniqueGenerateToFile)));
        // the versions already loaded go with the kept catalogues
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
        // the complete classification, pinned
        assertEquals(set(enumRefKeyCommon.modelInfoT8, enumRefKeyCommon.wsCommon, enumRefKeyCommon.wsPrivate,
                enumRefKeyCommon.users, enumRefKeyCommon.pointsUserCurrent, enumRefKeyCommon.circleRights,
                enumRefKeyCommon.Suivi,
                enumRefKeyCommon.All, enumRefKeyCommon.Public, enumRefKeyCommon.Protected,
                enumRefKeyCommon.Private, enumRefKeyCommon.groupSuivi, enumRefKeyCommon.groupMessage,
                enumRefKeyCommon.idUserCurrent, enumRefKeyCommon.requestGroupPrivate,
                enumRefKeyCommon.RequestPrivateGroup, enumRefKeyCommon.outbox, enumRefKeyCommon.alertInbox,
                // the label of the « Conversations » page (T8 beta227)
                enumRefKeyCommon.Conversations,
                // the instances visited, with the account's points there (T8 beta60)
                enumRefKeyCommon.instances,
                // the favourite instances, followed in real time (T8 beta62)
                enumRefKeyCommon.instanceFavourites,
                // the last ban seen (T8 beta255)
                enumRefKeyCommon.exclusionSeen,
                // the texts other instances have not recorded yet (T8 beta66)
                enumRefKeyCommon.instanceOutbox,
                // the identity kept for an emergency and the seed of the device key (T8 beta75)
                enumRefKeyCommon.identityKept, enumRefKeyCommon.identityDevice,
                enumRefKeyCommon.viewOnceSeen), erased);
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
                enumRefKeyCommon.identityFormer,
                // the number of the format T7 keeps its store in describes the installation (T8 beta116)
                enumRefKeyCommon.storeFormat), kept);
    }

    @Test
    public void theSecretsAreTheKeysOfTheSecretScope() {
        // fonctionUserPreferences encrypts exactly these files: the list is no longer held separately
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
        assertEquals(Arrays.asList("T8_Resize", "reports", "instance_upload", "vigil", "formats"), AccountData.CACHE_FOLDERS);
    }

    @Test
    public void aFolderNeverCarriesTheNameOfAKeptFile() {
        // the kept files are <key>.json at the root of the private storage; no erased folder bears their name
        for (String folder : AccountData.FILES_FOLDERS) {
            for (enumRefKeyCommon key : AccountData.keysToKeep()) {
                assertFalse(folder, folder.equals(key.name() + ".json"));
            }
        }
    }

    @Test
    public void aChangeOfSideErasesTheContentsAndNeverTheAccount() {
        final Set<enumRefKeyCommon> contents = new HashSet<>(AccountData.keysOfContents());

        assertEquals(set(enumRefKeyCommon.All, enumRefKeyCommon.Suivi, enumRefKeyCommon.Public,
                enumRefKeyCommon.Protected, enumRefKeyCommon.Private, enumRefKeyCommon.Conversations,
                enumRefKeyCommon.requestGroupPrivate, enumRefKeyCommon.RequestPrivateGroup, enumRefKeyCommon.wsCommon,
                enumRefKeyCommon.wsPrivate, enumRefKeyCommon.outbox, enumRefKeyCommon.alertInbox), contents);
        // never more than a sign-out
        assertTrue(AccountData.keysToErase().containsAll(contents));
    }
}
