package com.project_t48.t8.fragment;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.service.serviceUploadFile;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;

import java.io.File;
import java.util.ArrayList;
import java.util.UUID;

/**
 * Dépose une image seule (photo de profil, fond de groupe) sur le serveur de ressources, hors de tout
 * message.
 *
 * <p>Le chemin distant suit celui des médias de message : le serveur range ce qui est déposé dans
 * {@code RessourceUser/<idUser>/<dossier>/<nom>}, l'utilisateur étant celui du jeton de session. Le
 * nom du fichier distant est fixé par l'appelant, pour que l'adresse de l'image soit connue avant
 * même la fin du dépôt.
 */
public final class fragmentUploadImage {

    /**
     * La racine des ressources d'un utilisateur, comme pour les médias d'un message.
     */
    private static final String MAIN_DIR = "RessourceUser";

    private fragmentUploadImage() {
    }

    /**
     * L'adresse, relative au serveur de ressources, d'un fichier déposé dans {@code dir}.
     */
    @NonNull
    public static String remotePath(@NonNull String idUser, @NonNull String dir, @NonNull String name) {
        return MAIN_DIR + "/" + idUser + "/" + dir + "/" + name;
    }

    /**
     * Réduit l'image si elle est lourde, puis fait déposer le fichier par un travail de fond. Rend la
     * main immédiatement : la réduction décode l'image et ne se fait pas sur le fil d'affichage.
     *
     * @param dir       le dossier distant, sous {@code RessourceUser/<idUser>/}
     * @param name      le nom du fichier distant
     * @param localPath le chemin local de l'image choisie
     * @param maxKb     la taille visée, en kilo-octets
     */
    public static void enqueue(@NonNull Context context, @NonNull String dir, @NonNull String name,
                               @NonNull String localPath, int maxKb) {
        start(context, dir, name, localPath, maxKb, null, null);
    }

    /**
     * Comme {@link #enqueue(Context, String, String, String, int)}, puis enchaîne un second travail
     * qui ne part que si le dépôt a réussi — le rattachement de l'image à un profil, par exemple : le
     * profil ne doit jamais pointer vers un fichier absent. La chaîne est gardée par WorkManager, donc
     * elle survit à la mort du processus ; si le dépôt échoue pour de bon, la suite n'est pas lancée.
     *
     * @param chainName le nom de la chaîne : une chaîne du même nom, encore en attente, est remplacée
     * @param then      le travail à lancer une fois l'image déposée
     */
    static void enqueue(@NonNull Context context, @NonNull String dir, @NonNull String name,
                        @NonNull String localPath, int maxKb, @NonNull String chainName,
                        @NonNull OneTimeWorkRequest then) {
        start(context, dir, name, localPath, maxKb, chainName, then);
    }

    private static void start(@NonNull Context context, @NonNull String dir, @NonNull String name,
                              @NonNull String localPath, int maxKb, @Nullable String chainName,
                              @Nullable OneTimeWorkRequest then) {
        final Context application = context.getApplicationContext();
        final String id = UUID.randomUUID().toString();
        new Thread(() -> {
            final File shrunk = new fonctionUser().ResizeImage(application, localPath,
                    "T8_Resize" + File.separator + id + ".jpg", maxKb);

            final modelMedia media = new modelMedia();
            media.setMediaType(enumRefMedia.simpleImage);
            media.setPath(shrunk.getAbsolutePath());
            media.setName(name);
            media.setExtension(".jpg");
            media.setSize(shrunk.length() / (1024 * 1024));

            final modelMediaSend send = new modelMediaSend();
            send.setIdSend(id);
            send.setMediaSelectedBrut(media);

            final ArrayList<modelMediaSend> medias = new ArrayList<>();
            medias.add(send);
            // ni groupe ni message à annoncer : le dépôt suffit
            final OneTimeWorkRequest upload = new OneTimeWorkRequest.Builder(serviceUploadFile.class)
                    .setInputData(serviceUploadFile.generateParams(dir, medias, null, null, null))
                    .build();
            final WorkManager manager = WorkManager.getInstance(application);
            if (then == null || chainName == null) {
                manager.enqueue(upload);
            } else {
                manager.beginUniqueWork(chainName, ExistingWorkPolicy.REPLACE, upload).then(then).enqueue();
            }
        }, "uploadImage").start();
    }
}
