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
 * Les endroits où l'application écrit sur le téléphone sont connus : une déconnexion efface les données du
 * compte ({@code AccountData}), et un endroit de plus échapperait à cet effacement sans que personne s'en
 * aperçoive. Ce test lit les sources : un fichier qui ouvre l'un de ces endroits sans figurer ici échoue.
 *
 * <p>Pour passer, il faut décider si ce qui y sera écrit appartient à un compte (alors l'ajouter à
 * {@code AccountData} et à {@code AccountDataPurge}) ou à l'appareil (alors le dire ici, avec la raison).
 */
public class StorageLocationsTest {

    /**
     * L'appel qui ouvre un endroit de stockage → les fichiers autorisés à l'appeler, et pourquoi.
     */
    private static final Map<String, Set<String>> KNOWN = new TreeMap<>(Map.of(
            // fonctionUserPreferences : les fichiers JSON de AccountData ; AccountDataPurge : l'effacement ;
            // AccountData : la liste, qui le nomme dans sa documentation
            // MeshHost : the serverless groups of each account in a folder of its own (T7 VigilFiles), erased at
            // logout by MeshHost.stop and AccountDataPurge (owner, 2026-11-15)
            "getFilesDir()", Set.of("fonctionUserPreferences.java", "AccountDataPurge.java", "AccountData.java",
                    "MeshHost.java"),
            // fonctionUser.ResizeImage : images réduites avant le dépôt ; AccountDataPurge : l'effacement ;
            // ReportFiles : the problem reports (screenshots, logs), erased at logout (AccountData.CACHE_FOLDERS)
            // InstanceFiles: the copy of a file sent to another instance, deleted after it, erased at logout too
            // InstancePhoto: the photo of the public identity read on the master, deleted once given to the instance
            // MeshMedia: the sound of a Vigil being played (one at a time), erased at logout (CACHE_FOLDERS)
            // FormatFiles: a voice note, an annotated photo, a loop without sound before they leave (HiF FORMATS.md),
            // erased at logout (CACHE_FOLDERS)
            "getCacheDir()", Set.of("fonctionUser.java", "AccountDataPurge.java", "AccountData.java",
                    "ReportFiles.java", "InstanceFiles.java", "InstancePhoto.java", "MeshMedia.java", "FormatFiles.java"),
            // serviceUploadFile : les commandes de dépôt, que la déconnexion supprime
            "getNoBackupFilesDir()", Set.of("serviceUploadFile.java"),
            // sessionStorageAndroid : les jetons de T7 (chiffrés) ; activityPermission : « notifications
            // demandées », un état d'appareil ; InstanceContents : les contenus que le HiF a coupés pour tous,
            // un état du serveur, pas d'un compte (relu à chaque démarrage)
            // MeshHost : « allow direct » for the serverless groups, a choice of the device's owner
            // BubblePosition: where the closed bubble sits on this screen (edge, share of the height), a setting of the
            // device, not of an account (HiF BULLE-V2.md C5)
            "getSharedPreferences(", Set.of("sessionStorageAndroid.java", "activityPermission.java",
                    "InstanceContents.java", "MeshHost.java", "BubblePosition.java"),
            // l'ancien dossier public des médias de groupes, nettoyé par purgeGroup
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
