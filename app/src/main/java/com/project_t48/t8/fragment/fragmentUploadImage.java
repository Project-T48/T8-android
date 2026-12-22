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
     * Reduces the image if it is heavy, then has the file uploaded by a background job. Returns immediately: the
     * reduction decodes the image and is not done on the display thread.
     *
     * @param dir       the remote folder, under {@code RessourceUser/<idUser>/}
     * @param name      the name of the remote file
     * @param localPath the local path of the chosen image
     * @param maxKb     the size aimed at, in kilobytes
     */
    public static void enqueue(@NonNull Context context, @NonNull String dir, @NonNull String name,
                               @NonNull String localPath, int maxKb) {
        start(context, dir, name, localPath, maxKb, null, null);
    }

    /**
     * Like {@link #enqueue(Context, String, String, String, int)}, then chains a second job that only starts if the
     * upload succeeded — attaching the image to a profile, for instance: the profile must never point to a missing
     * file. The chain is kept by WorkManager, so it survives the death of the process; if the upload fails for good,
     * what follows is not started.
     *
     * @param chainName the name of the chain: a chain of the same name, still pending, is replaced
     * @param then      the job to start once the image is uploaded
     */
    static void enqueue(@NonNull Context context, @NonNull String dir, @NonNull String name,
                        @NonNull String localPath, int maxKb, @NonNull String chainName,
                        @NonNull OneTimeWorkRequest then) {
        start(context, dir, name, localPath, maxKb, chainName, then);
    }

    /** Blocking: the same, the image read and reduced when this returns; its source may then be deleted. */
    @androidx.annotation.WorkerThread
    static void enqueueNow(@NonNull Context context, @NonNull String dir, @NonNull String name,
                           @NonNull String localPath, int maxKb, @NonNull String chainName,
                           @NonNull OneTimeWorkRequest then) {
        enqueueShrunk(context.getApplicationContext(), dir, name, localPath, maxKb, chainName, then,
                UUID.randomUUID().toString());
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
                // a raw thread that throws crashes the application: the image is not uploaded, the profile keeps the
                // old one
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
            // neither group nor message to announce: the upload is enough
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
