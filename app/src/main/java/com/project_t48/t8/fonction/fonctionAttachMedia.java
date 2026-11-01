package com.project_t48.t8.fonction;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.WorkRequest;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.sessionExpiry;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.service.serviceUploadFile;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.api.resources;
import com.projectt48.T7.records.result;
import com.google.android.material.snackbar.Snackbar;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Records the media of a message with the server, then has the files uploaded.
 *
 * <p>Replaces {@code javaCallInsertMediaMessage}. The remote folder is not created here: HiF creates
 * it when the first file arrives. The path of every file is computed here, before the upload, by the
 * rule of {@link resources}, which is the rule the upload applies to the same name and folder: the path
 * recorded and announced to the other members is the path that is sent.
 */
public final class fonctionAttachMedia {

    private static final String TAG = "fonctionAttachMedia";

    /**
     * The first folder of every user file on the resource server.
     */
    public static final String MAIN_DIR = resources.USER_ROOT;

    private final Context context;
    /**
     * La session de chat : les droits du cercle de l'utilisateur courant se lisent dans son annuaire.
     */
    private final ChatSession session;
    private final modelMessageGroup messageGroup;
    private final String subDir;
    private final ArrayList<modelMediaSend> mediaContentSends;

    public fonctionAttachMedia(Context context, ChatSession session, modelMessageGroup messageGroup,
                               String subDir, ArrayList<modelMediaSend> mediaContentSends) {
        this.context = context;
        this.session = session;
        this.messageGroup = messageGroup;
        this.subDir = subDir;
        this.mediaContentSends = mediaContentSends;
    }

    /**
     * The folder of the media of a message, under {@code RessourceUser/<idUser>/}; empty when the group
     * or the message is unknown. The chat screen computes it again with {@link #remotePath} to find a
     * media of which it only knows the message.
     */
    @NonNull
    public static String subDir(@Nullable String idGroup, @Nullable String idMessage) {
        return resources.messageMediaDir(idGroup, idMessage);
    }

    /**
     * Where the media is stored on the resource server: the address the server records for it and the
     * other members read. The folder and the name go through the rule the upload applies to what it
     * sends (a camera name such as {@code IMG 0001.jpg} is stored as {@code IMG_0001.jpg}), so this is
     * the path that is sent.
     *
     * @return the path, or {@code null} when nothing can be stored for these parts
     */
    @Nullable
    public static String remotePath(@Nullable String idUser, @Nullable String subDir, @Nullable String name) {
        return resources.userFilePath(idUser, subDir, name);
    }

    /**
     * Les médias d'un message tels que les autres membres les reçoivent par le flux : le nom, le
     * genre, la taille et l'adresse <em>distante</em> où le fichier sera (ou est déjà) déposé —
     * jamais le chemin du fichier sur le téléphone de l'auteur.
     *
     * <p>Le message est annoncé avant le dépôt, avec les objets de l'écran de saisie : leur chemin
     * est local ({@code /storage/emulated/0/...}). Il ne dit rien au lecteur, mais il révèle
     * l'arborescence du téléphone de l'auteur à chaque membre du groupe. L'adresse distante se calcule
     * avant le dépôt ({@link #remotePath}) : le lecteur affiche alors la ligne, retombe sur l'image
     * d'erreur tant que le fichier n'est pas arrivé, puis se rafraîchit quand le message définitif
     * remplace l'annonce.
     *
     * <p>Les objets reçus ne sont pas modifiés : le dépôt les lit (et la réduction d'image les
     * renomme) sur un autre fil. Un média sans nom n'a pas d'adresse et est écarté.
     *
     * @param idUser    l'auteur : son dossier sur le serveur de ressources
     * @param idGroup   le groupe du message
     * @param idMessage le message, dont le dossier se déduit avec {@link #subDir}
     * @param medias    les médias à envoyer, ou {@code null}
     * @return une liste neuve, vide si rien n'est annonçable
     */
    @NonNull
    public static ArrayList<modelMediaSend> announcedMedias(@Nullable String idUser, @Nullable String idGroup,
                                                            @Nullable String idMessage,
                                                            @Nullable List<modelMediaSend> medias) {
        return announcedMedias(idUser, idGroup, idMessage, medias, null);
    }

    /**
     * Same as {@link #announcedMedias(String, String, String, List)}, for a message announced once its
     * files are stored: the path the server answered for a file is announced as it is, whatever the
     * client computed in advance.
     *
     * @param uploadedPaths the path the server returned for each media, in the order of {@code medias}
     *                      (an entry may be {@code null}: the computed path is used then), or {@code null}
     */
    @NonNull
    public static ArrayList<modelMediaSend> announcedMedias(@Nullable String idUser, @Nullable String idGroup,
                                                            @Nullable String idMessage,
                                                            @Nullable List<modelMediaSend> medias,
                                                            @Nullable List<String> uploadedPaths) {
        final ArrayList<modelMediaSend> announced = new ArrayList<>();
        if (medias == null || isEmpty(idUser) || isEmpty(idGroup) || isEmpty(idMessage)) return announced;

        final String dir = subDir(idGroup, idMessage);
        for (int i = 0; i < medias.size(); i++) {
            final modelMediaSend sent = medias.get(i);
            final modelMedia source = sent != null ? sent.getMediaSelectedBrut() : null;
            if (source == null || isEmpty(source.getName())) continue;

            String path = uploadedPaths != null && i < uploadedPaths.size() ? uploadedPaths.get(i) : null;
            if (isEmpty(path)) path = remotePath(idUser, dir, source.getName());
            // nothing can be stored under this name: there is nothing to announce
            if (path == null) continue;

            final modelMedia media = new modelMedia();
            media.setName(source.getName());
            media.setExtension(source.getExtension());
            media.setMediaType(source.getMediaType());
            media.setSize(source.getSize());
            media.setPath(path);

            final modelMediaSend send = new modelMediaSend();
            send.setIdSend(sent.getIdSend());
            send.setPosition(sent.getPosition());
            send.setDate(sent.getDate());
            send.setMediaSelectedBrut(media);
            announced.add(send);
        }
        return announced;
    }

    private static boolean isEmpty(@Nullable String value) {
        return value == null || value.isEmpty();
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
        int rejected = 0;
        boolean sessionLost = false;
        // une seule fois pour tous les médias : la règle relit les cercles à chaque construction
        final fonctionCompilCircleRule rule = new fonctionCompilCircleRule(
                session, fonctionUserPreferences.getIdUserCurrent(), null);

        for (modelMediaSend media : mediaContentSends) {
            final String path = media.getMediaSelectedBrut().getPath();
            if (path == null || path.isEmpty()) continue;

            shrinkIfTooLarge(media, rule);

            final String remotePath = remotePath(messageGroup.getIdUser(), subDir,
                    media.getMediaSelectedBrut().getName());
            // refused here rather than after the server has recorded a media that will never arrive: no
            // path can be stored for this name, or the file is above the limit of the resource server
            if (remotePath == null || resources.isTooLarge(new File(media.getMediaSelectedBrut().getPath()).length())) {
                Log.w(TAG, "media not sent: nothing can be stored for it, or it is too large");
                rejected++;
                continue;
            }

            final result<String> outcome = t8Client.get(context).messages().attachMedia(
                    messageGroup.getIdMessage(),
                    media.getIdSend(),
                    messageGroup.getIdUser(),
                    media.getMediaSelectedBrut().getName(),
                    "T8 android sending",
                    media.getMediaSelectedBrut().getExtension(),
                    remotePath,
                    media.getMediaSelectedBrut().getSize(),
                    media.getDate());

            // La réponse du serveur n'était pas lue : un média refusé (réseau, refus, session perdue)
            // était quand même déposé, et l'écran ne l'apprenait jamais.
            if (!outcome.successful()) {
                Log.w(TAG, "média non enregistré : " + outcome.reason());
                rejected++;
                if (sessionExpiry.isSessionLost(outcome.reason())) sessionLost = true;
                continue;
            }
            accepted.add(media);
        }

        if (rejected > 0) tellRejected(rejected, sessionLost);
        if (accepted.isEmpty()) return;
        enqueueUpload(accepted);
    }

    /**
     * Dit à l'utilisateur combien de médias n'ont pas été pris en compte, et le renvoie à la connexion
     * si sa session est perdue : le contournement de {@code t8Call.run(Supplier, onResult)} laissait
     * l'utilisateur à session expirée sans retour à la connexion par cet appel.
     */
    private void tellRejected(int count, boolean sessionLost) {
        T8Context.getHandler().post(() -> {
            fonctionSnackBarService.make(context,
                    context.getResources().getQuantityString(R.plurals.media_not_sent, count, count),
                    Snackbar.LENGTH_LONG).show();
            if (sessionLost) sessionExpiry.handle(T8Context.getAppContext());
        });
    }

    /**
     * Réduit une image qui dépasse ce que le cercle de l'utilisateur autorise.
     */
    private void shrinkIfTooLarge(@NonNull modelMediaSend media, @NonNull fonctionCompilCircleRule rule) {
        // getSize() est en Mo, tronqués : seule la longueur du fichier dit s'il dépasse vraiment la règle
        if (media.getMediaSelectedBrut().getMediaType() != enumRefMedia.simpleImage
                || rule.getSizeRuleBytes() >= new File(media.getMediaSelectedBrut().getPath()).length()) return;

        // le nom est celui d'un fichier du cache, pas le chemin d'origine : celui-ci désigne un dossier
        // qui n'existe pas sous le cache. L'identifiant d'envoi évite que deux images de même nom
        // s'écrasent avant que le téléversement ne les lise.
        final String id = media.getIdSend() == null || media.getIdSend().isEmpty()
                ? String.valueOf(Math.abs(media.getMediaSelectedBrut().getPath().hashCode()))
                : media.getIdSend();
        final File resized = new fonctionUser().ResizeImage(context,
                media.getMediaSelectedBrut().getPath(),
                "T8_Resize" + File.separator + id + ".jpg", rule.getSizeRule() * 1024);

        // le fichier d'origine revient tel quel si l'image n'a pas pu être réduite
        if (resized.getAbsolutePath().equals(media.getMediaSelectedBrut().getPath())) return;

        media.getMediaSelectedBrut().setPath(resized.getAbsolutePath());
        media.getMediaSelectedBrut().setName(resized.getName());
        media.getMediaSelectedBrut().setExtension(".jpg");
        media.getMediaSelectedBrut().setSize(resized.length() / (1024 * 1024));
    }

    private void enqueueUpload(@NonNull List<modelMediaSend> medias) {
        final WorkRequest upload = new OneTimeWorkRequest.Builder(serviceUploadFile.class)
                .setInputData(serviceUploadFile.generateParams(subDir,
                        new ArrayList<>(medias), messageGroup.getIdGroup(),
                        messageGroup.getIdMessage(), messageGroup.getMessage()))
                .build();
        WorkManager.getInstance(context).enqueue(upload);
    }
}
