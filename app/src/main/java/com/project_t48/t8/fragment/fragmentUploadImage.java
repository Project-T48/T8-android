package com.project_t48.t8.fragment;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.project_t48.t8.fonction.fonctionAttachMedia;
import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.service.serviceUploadFile;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;

import java.io.File;
import java.util.ArrayList;
import java.util.UUID;

/**
 * Uploads a single image (profile photo, group background) to the resource server, outside any message.
 *
 * <p>The remote path follows the one of the message media: the server stores what is uploaded under
 * {@code RessourceUser/<idUser>/<dir>/<name>}, the user being the one of the session token. The name of
 * the remote file is chosen by the caller, so that the address of the image is known before the upload
 * ends. {@link #remotePath} computes it with the rule the upload applies to what it sends, so it is the
 * path the server will answer.
 */
public final class fragmentUploadImage {

    private fragmentUploadImage() {
    }

    /**
     * The address, relative to the resource server, of a file uploaded to {@code dir}.
     *
     * @return the path, or {@code null} when nothing can be stored for these parts
     */
    @Nullable
    public static String remotePath(@NonNull String idUser, @NonNull String dir, @NonNull String name) {
        return fonctionAttachMedia.remotePath(idUser, dir, name);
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
            try {
                enqueueShrunk(application, dir, name, localPath, maxKb, chainName, then, id);
            } catch (RuntimeException e) {
                // un fil brut qui lève fait tomber l'application : l'image n'est pas déposée, le profil garde l'ancienne
                android.util.Log.w("fragmentUploadImage", "image non déposée : " + e);
            }
        }, "uploadImage").start();
    }

    private static void enqueueShrunk(@NonNull Context application, @NonNull String dir, @NonNull String name,
                                      @NonNull String localPath, int maxKb, @Nullable String chainName,
                                      @Nullable OneTimeWorkRequest then, @NonNull String id) {
        {
            final File shrunk = new fonctionUser().ResizeImage(application, localPath,
                    fonctionUserPreferences.RESIZE_DIR + File.separator + id + ".jpg", maxKb);

            final modelMedia media = new modelMedia();
            media.setMediaType(enumRefMedia.simpleImage);
            media.setPath(shrunk.getAbsolutePath());
            media.setName(name);
            media.setExtension(".jpg");
            media.setSize(com.project_t48.t8.fonction.fonctionCompilCircleRule.imageSizeMegabytes(shrunk.length()));

            final modelMediaSend send = new modelMediaSend();
            send.setIdSend(id);
            send.setMediaSelectedBrut(media);

            final ArrayList<modelMediaSend> medias = new ArrayList<>();
            medias.add(send);
            // ni groupe ni message à annoncer : le dépôt suffit
            final OneTimeWorkRequest upload = new OneTimeWorkRequest.Builder(serviceUploadFile.class)
                    .setInputData(serviceUploadFile.generateParams(dir, medias, null, null, null))
                    .setConstraints(serviceUploadFile.constraints())
                    .build();
            final WorkManager manager = WorkManager.getInstance(application);
            if (then == null || chainName == null) {
                manager.enqueue(upload);
            } else {
                manager.beginUniqueWork(chainName, ExistingWorkPolicy.REPLACE, upload).then(then).enqueue();
            }
        }
    }
}
