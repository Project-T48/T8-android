package com.project_t48.t8.fonction;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.WorkRequest;

import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.service.serviceUploadFile;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Enregistre les médias d'un message auprès du serveur, puis fait déposer les fichiers.
 *
 * <p>Remplace {@code javaCallInsertMediaMessage}. Une étape a disparu : la création du répertoire
 * distant ({@code javaCallCreateDir}), qui passait par le FTP. Le chemin déposé était de toute
 * façon calculé ici, pas rendu par le serveur ; sa création reste à refaire quand le dépôt de
 * fichiers aura son remplaçant.
 */
public final class fonctionAttachMedia {

    private final Context context;
    private final modelMessageGroup messageGroup;
    private final String mainDir;
    private final String subDir;
    private final ArrayList<modelMediaSend> mediaContentSends;

    public fonctionAttachMedia(Context context, modelMessageGroup messageGroup, String mainDir,
                               String subDir, ArrayList<modelMediaSend> mediaContentSends) {
        this.context = context;
        this.messageGroup = messageGroup;
        this.mainDir = mainDir;
        this.subDir = subDir;
        this.mediaContentSends = mediaContentSends;
    }

    /**
     * Lance l'enregistrement. Rend la main immédiatement.
     */
    public void send() {
        if (mediaContentSends == null || mediaContentSends.isEmpty()) return;
        t8Call.run(this::register);
    }

    /**
     * Un appel par média — le serveur en enregistre un à la fois —, puis un seul dépôt pour tous.
     */
    private void register() {
        final ArrayList<modelMediaSend> accepted = new ArrayList<>();

        for (modelMediaSend media : mediaContentSends) {
            final String path = media.getMediaSelectedBrut().getPath();
            if (path == null || path.isEmpty()) continue;

            shrinkIfTooLarge(media);
            accepted.add(media);

            final String remotePath = mainDir + "/" + messageGroup.getIdUser() + "/" + subDir
                    + "/" + media.getMediaSelectedBrut().getName();

            t8Client.get(context).messages().attachMedia(
                    messageGroup.getIdMessage(),
                    media.getIdSend(),
                    messageGroup.getIdUser(),
                    media.getMediaSelectedBrut().getName(),
                    "T8 android sending",
                    media.getMediaSelectedBrut().getExtension(),
                    remotePath,
                    media.getMediaSelectedBrut().getSize(),
                    media.getDate());
        }

        if (accepted.isEmpty()) return;
        enqueueUpload(accepted);
    }

    /**
     * Réduit une image qui dépasse ce que le cercle de l'utilisateur autorise.
     */
    private void shrinkIfTooLarge(@NonNull modelMediaSend media) {
        final int maxSize = new fonctionCompilCircleRule(
                fonctionUserPreferences.getIdUserCurrent(), null).getSizeRule();

        if (media.getMediaSelectedBrut().getMediaType() != enumRefMedia.simpleImage
                || maxSize >= media.getMediaSelectedBrut().getSize()) return;

        final File resized = new fonctionUser().ResizeImage(context,
                media.getMediaSelectedBrut().getPath(),
                "T8_Resize" + media.getMediaSelectedBrut().getPath(), maxSize * 1024);

        media.getMediaSelectedBrut().setPath(resized.getAbsolutePath());
        media.getMediaSelectedBrut().setName(resized.getName());
        media.getMediaSelectedBrut().setSize(resized.length());
    }

    private void enqueueUpload(@NonNull List<modelMediaSend> medias) {
        final WorkRequest upload = new OneTimeWorkRequest.Builder(serviceUploadFile.class)
                .setInputData(serviceUploadFile.generateParams(1, subDir,
                        new ArrayList<>(medias), messageGroup.getIdGroup(),
                        messageGroup.getIdMessage(), messageGroup.getMessage()))
                .build();
        WorkManager.getInstance(context).enqueue(upload);
    }
}
