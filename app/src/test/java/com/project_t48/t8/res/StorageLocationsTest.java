package com.project_t48.t8.res;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * The places where the application writes on the phone are known: signing out erases the account's data ({@code
 * AccountData}), and one more place would escape that erasure without anyone noticing. This test reads the sources: a
 * file that opens one of these places without appearing here fails.
 *
 * <p>To pass, one must decide whether what will be written there belongs to an account (then add it to {@code
 * AccountData} and to {@code AccountDataPurge}) or to the device (then say so here, with the reason).
 */
public class StorageLocationsTest {

    /**
     * The call that opens a storage place → the files allowed to call it, and why.
     */
    private static final Map<String, Set<String>> KNOWN = new TreeMap<>(Map.of(
            // fonctionUserPreferences: AccountData's JSON files; AccountDataPurge: the erasure;
            // AccountData: the list, which names it in its documentation
            // MeshHost : the serverless groups of each account in a folder of its own (T7 VigilFiles), erased at
            // logout by MeshHost.stop and AccountDataPurge (owner, 2026-11-15)
            "getFilesDir()", Set.of("fonctionUserPreferences.java", "AccountDataPurge.java", "AccountData.java",
                    "MeshHost.java"),
            // fonctionUser.ResizeImage: images reduced before the upload; AccountDataPurge: the erasure;
            // ReportFiles : the problem reports (screenshots, logs), erased at logout (AccountData.CACHE_FOLDERS)
            // InstanceFiles: the copy of a file sent to another instance, deleted after it, erased at logout too
            // InstancePhoto: the photo of the public identity read on the master, deleted once given to the instance
            // MeshMedia: the sound of a Vigil being played (one at a time), erased at logout (CACHE_FOLDERS)
            // FormatFiles: a voice note, an annotated photo, a loop without sound before they leave (HiF FORMATS.md),
            // erased at logout (CACHE_FOLDERS)
            // RegistrationPhoto: the photo chosen at the registration, deleted once handed over to the upload
            "getCacheDir()", Set.of("RegistrationPhoto.java", "fonctionUser.java", "AccountDataPurge.java", "AccountData.java",
                    "ReportFiles.java", "InstanceFiles.java", "InstancePhoto.java", "MeshMedia.java", "FormatFiles.java"),
            // serviceUploadFile: the upload orders, which signing out deletes
            "getNoBackupFilesDir()", Set.of("serviceUploadFile.java"),
            // sessionStorageAndroid: T7's tokens (encrypted); activityPermission: « notifications asked for », a
            // device state; InstanceContents: the contents that HiF turned off for everyone, a state of the server,
            // not of an account (read again at each start)
            // MeshHost: « allow direct » for the serverless groups, a choice of the device's owner
            // ConversationWritings: the questions about the 13th circle this device already notified, a print of the
            // conversation and a date, nothing of the account; kept, so that signing in again does not ask twice
            // BubblePosition: where the closed bubble sits on this screen (edge, share of the height), a setting of
            // the device, not of an account (HiF BULLE-V2.md C5)
            "getSharedPreferences(", Set.of("sessionStorageAndroid.java", "activityPermission.java",
                    "InstanceContents.java", "MeshHost.java", "BubblePosition.java", "ConversationWritings.java"),
            // the old public folder of the groups' media, cleaned by purgeGroup
            "getExternalStoragePublicDirectory(", Set.of("fonctionUserPreferences.java"),
            "getExternalFilesDir(", Set.of(),
            "getExternalCacheDir(", Set.of(),
            "openFileOutput(", Set.of()));

    @Test
    public void everyPlaceTheApplicationWritesToIsKnown() throws IOException {
        final Path java = StringResourcesTest.module().resolve("java");
        final List<String> unknown = new ArrayList<>();

        for (Path file : StringResourcesTest.files(java, ".java")) {
            final String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            final String name = file.getFileName().toString();
            for (Map.Entry<String, Set<String>> place : KNOWN.entrySet()) {
                if (content.contains(place.getKey()) && !place.getValue().contains(name)) {
                    unknown.add(name + " -> " + place.getKey());
                }
            }
        }
        assertTrue("new place where the application stores data (decide whether a logout must erase it: "
                + "AccountData, AccountDataPurge): " + unknown, unknown.isEmpty());
    }
}
