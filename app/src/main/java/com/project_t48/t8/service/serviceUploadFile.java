package com.project_t48.t8.service;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.util.Log;
import android.webkit.MimeTypeMap;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.gson.Gson;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.sessionStorageAndroid;
import com.project_t48.t8.fonction.fonctionAttachMedia;
import com.project_t48.t8.fonction.fonctionProgressOkhttp;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.model.modelCommonWs;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.Call;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Dépose les fichiers d'un message, puis envoie le message une fois que tous sont arrivés.
 *
 * <p>Le travail reste vivant jusqu'à la fin des dépôts : {@code doWork} les attend. Il rendait avant
 * « succès » dès que les fils étaient lancés, le système pouvait alors arrêter le processus au
 * milieu d'un envoi, et le message partait au dernier fichier <em>lancé</em>, qu'il ait réussi ou
 * non — voire plusieurs fois.
 *
 * <p>Ce qui règle le sort du message est le nombre de fichiers arrivés ({@link AtomicInteger}), pas
 * la position du dernier. Un échec ne l'envoie pas : il se retente, puis se signale à l'utilisateur
 * par une notification.
 */
public class serviceUploadFile extends Worker {

    private static final String TAG = "serviceUploadFile";

    /**
     * La donnée du travail : le nom du fichier qui porte la commande. La commande elle-même — la
     * liste des médias et le texte du message — dépasse vite les 10 Ko que {@link Data} accepte.
     */
    private static final String KEY_PAYLOAD = "payload";
    private static final String DIRECTORY_PAYLOADS = "uploads";

    private static final String NOTIFICATION_CHANNEL_ID = "t8_upload";
    private static final AtomicInteger NOTIFICATION_IDS = new AtomicInteger(2000);

    /**
     * Le nombre d'essais avant d'abandonner et de le dire à l'utilisateur.
     */
    private static final int MAX_ATTEMPTS = 3;
    private static final int MAX_PARALLEL_UPLOADS = 3;
    /**
     * Un travail ne peut pas durer plus de dix minutes : on s'arrête avant, proprement.
     */
    private static final long UPLOAD_TIMEOUT_MINUTES = 9;

    private static final String DEFAULT_MIME = "application/octet-stream";

    private static final Gson GSON = new Gson();

    /**
     * Le sort d'un dépôt. Un échec définitif — dossier invalide, média sans chemin, fichier supprimé
     * entre-temps — ne s'arrangera pas au second essai : il était pourtant retenté jusqu'à
     * {@link #MAX_ATTEMPTS} fois, avec le délai exponentiel de WorkManager entre chaque.
     */
    private enum Outcome {
        OK, RETRY, FAIL
    }

    /**
     * Les appels en vol, pour les couper si le système arrête le travail.
     */
    private final CopyOnWriteArrayList<Call> calls = new CopyOnWriteArrayList<>();

    public serviceUploadFile(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    /**
     * La commande de dépôt, telle qu'elle est conservée dans son fichier.
     */
    private static final class payload {
        String dir;
        String idGroup;
        String idMessage;
        String message;
        ArrayList<modelMediaSend> medias;
        /**
         * Vrai quand tous les fichiers sont arrivés : un nouvel essai n'envoie plus que le message.
         */
        boolean uploaded;
    }

    /**
     * Prépare les données du travail. La commande est écrite dans un fichier privé, hors des
     * sauvegardes : {@link Data} refuse au-delà de 10 Ko et la liste des médias les dépasse.
     */
    @NonNull
    public static Data generateParams(
            @NonNull String dir,
            @NonNull ArrayList<modelMediaSend> modelMediaSends,
            @Nullable String idGroup,
            @Nullable String idMessage,
            @Nullable String message) {
        final payload job = new payload();
        job.dir = dir;
        job.idGroup = idGroup;
        job.idMessage = idMessage;
        job.message = message;
        job.medias = modelMediaSends;

        final Data.Builder data = new Data.Builder();
        final String name = UUID.randomUUID() + ".json";
        if (writePayload(payloadFile(name), job)) data.putString(KEY_PAYLOAD, name);
        else Log.w(TAG, "commande de dépôt non écrite : le travail échouera");
        return data.build();
    }

    @NonNull
    private static File payloadFile(@NonNull String name) {
        final File directory = new File(T8Context.getAppContext().getNoBackupFilesDir(), DIRECTORY_PAYLOADS);
        directory.mkdirs();
        // seul le nom est repris : la donnée du travail ne désigne pas un fichier hors du dossier
        return new File(directory, new File(name).getName());
    }

    private static boolean writePayload(@NonNull File file, @NonNull payload job) {
        try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            GSON.toJson(job, writer);
            return true;
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "écriture de la commande : " + e);
            return false;
        }
    }

    @Nullable
    private static payload readPayload(@NonNull File file) {
        if (!file.isFile()) return null;
        try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            return GSON.fromJson(reader, payload.class);
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "lecture de la commande : " + e);
            return null;
        }
    }

    /**
     * Le temps qu'une prise de vue reste dans le dossier privé : de quoi attendre un envoi différé,
     * pas de quoi encombrer l'appareil.
     */
    private static final long CAPTURE_MAX_AGE_MS = TimeUnit.DAYS.toMillis(30);

    @NonNull
    @Override
    public Result doWork() {
        fonctionUserPreferences.purgeOldCaptures(CAPTURE_MAX_AGE_MS);

        final String name = getInputData().getString(KEY_PAYLOAD);
        final File file = name != null ? payloadFile(name) : null;
        final payload job = file != null ? readPayload(file) : null;

        if (job == null || job.dir == null || job.medias == null || job.medias.isEmpty()) {
            notifyFailure(null);
            if (file != null) file.delete();
            return Result.failure();
        }

        if (!job.uploaded) {
            final Outcome outcome = uploadAll(job);
            if (outcome != Outcome.OK) {
                // arrêté par le système : l'essai ne compte pas, il reprendra
                if (isStopped()) return Result.retry();
                if (outcome == Outcome.FAIL) {
                    notifyFailure(job);
                    file.delete();
                    return Result.failure();
                }
                return giveUpOrRetry(file, job);
            }
            job.uploaded = true;
            // un nouvel essai ne renvoie pas des fichiers déjà arrivés
            writePayload(file, job);
        }

        if (!sendMessage(job)) return giveUpOrRetry(file, job);

        file.delete();
        return Result.success();
    }

    @NonNull
    private Result giveUpOrRetry(@NonNull File file, @NonNull payload job) {
        if (getRunAttemptCount() < MAX_ATTEMPTS - 1) return Result.retry();

        notifyFailure(job);
        file.delete();
        return Result.failure();
    }

    @Override
    public void onStopped() {
        super.onStopped();
        for (Call call : calls) call.cancel();
    }

    /**
     * Dépose tous les fichiers, quelques-uns à la fois, et attend la fin.
     *
     * @return {@link Outcome#OK} si chaque fichier est arrivé, {@link Outcome#FAIL} si l'un ne peut
     * jamais l'être, sinon {@link Outcome#RETRY}
     */
    private Outcome uploadAll(@NonNull payload job) {
        final String dir = sanitizeDir(job.dir);
        if (dir.isEmpty()) return Outcome.FAIL;

        final String token = new sessionStorageAndroid(getApplicationContext()).sessionToken();
        final OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.MINUTES)
                .build();

        final int total = job.medias.size();
        final AtomicInteger succeeded = new AtomicInteger();
        final AtomicInteger permanent = new AtomicInteger();
        final CountDownLatch finished = new CountDownLatch(total);
        final ExecutorService pool = Executors.newFixedThreadPool(Math.min(total, MAX_PARALLEL_UPLOADS));

        try {
            for (modelMediaSend media : job.medias) {
                pool.execute(() -> {
                    try {
                        switch (upload(client, media, dir, token)) {
                            case OK -> succeeded.incrementAndGet();
                            case FAIL -> permanent.incrementAndGet();
                            case RETRY -> {
                            }
                        }
                    } catch (Exception e) {
                        Log.w(TAG, "dépôt : " + e);
                    } finally {
                        finished.countDown();
                    }
                });
            }
            if (!finished.await(UPLOAD_TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
                for (Call call : calls) call.cancel();
            }
        } catch (InterruptedException e) {
            for (Call call : calls) call.cancel();
            Thread.currentThread().interrupt();
        } finally {
            pool.shutdownNow();
        }
        if (permanent.get() > 0) return Outcome.FAIL;
        return succeeded.get() == total ? Outcome.OK : Outcome.RETRY;
    }

    /**
     * Dépose un fichier.
     *
     * @return {@link Outcome#OK} si le serveur l'a accepté, {@link Outcome#FAIL} si le média n'a pas de
     * fichier à déposer, sinon {@link Outcome#RETRY}
     */
    private Outcome upload(@NonNull OkHttpClient client, @NonNull modelMediaSend media,
                           @NonNull String dir, @Nullable String token) throws IOException {
        final modelMedia selected = media.getMediaSelectedBrut();
        if (selected == null || selected.getPath() == null) return Outcome.FAIL;

        final File file = new File(selected.getPath());
        if (!file.isFile()) return Outcome.FAIL;

        final String fileName = selected.getName() != null ? selected.getName() : file.getName();
        final Context context = getApplicationContext();
        final NotificationManager notifications =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        ensureChannel(notifications);

        final int notificationId = NOTIFICATION_IDS.incrementAndGet();
        final NotificationCompat.Builder notification = new NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setWhen(System.currentTimeMillis())
                .setContentTitle(context.getResources().getStringArray(R.array.value_notification_service_upload)[1])
                .setContentText(context.getResources().getStringArray(R.array.value_notification_service_upload)[2] + " de \n" + fileName)
                .setTicker("T8")
                .setSmallIcon(R.drawable.attach_file);

        final RequestBody body = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("dir", dir)
                .addFormDataPart("file", fileName, RequestBody.create(file, mediaTypeOf(fileName)))
                .build();

        final fonctionProgressOkhttp.Listener progress = (bytesRead, contentLength) -> {
            if (contentLength > 0) {
                notification.setProgress(100, (int) (((double) bytesRead / contentLength) * 100), false);
                notifications.notify(notificationId, notification.build());
            }
        };

        final Request.Builder request = new Request.Builder()
                .url(context.getString(R.string.url_first_contact).trim()
                        + context.getString(R.string.entrySqluploadFileUser).trim())
                .header("Accept", "application/json")
                .post(new fonctionProgressOkhttp(body, progress));
        // le jeton de session, comme les autres appels de l'application (en-tête de T7)
        if (token != null && !token.isBlank()) request.header("token", token);

        final Call call = client.newCall(request.build());
        calls.add(call);
        try (Response response = call.execute()) {
            // un code d'erreur n'est pas une exception pour OkHttp : sans ce contrôle, un dépôt
            // refusé comptait comme réussi
            return response.isSuccessful() ? Outcome.OK : Outcome.RETRY;
        } finally {
            calls.remove(call);
            notifications.cancel(notificationId);
        }
    }

    /**
     * Le type du fichier d'après son extension, ou un type générique si on ne le connaît pas
     * ({@code MediaType.parse(null)} levait une exception sur une extension inconnue).
     */
    @NonNull
    private static MediaType mediaTypeOf(@NonNull String fileName) {
        final int dot = fileName.lastIndexOf('.');
        final String extension = dot >= 0 ? fileName.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        final String mime = extension.isEmpty()
                ? null : MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);

        final MediaType type = mime != null ? MediaType.parse(mime) : null;
        final MediaType fallback = MediaType.parse(DEFAULT_MIME);
        return type != null ? type : fallback;
    }

    /**
     * Le dossier distant tel que le serveur le recevra : des segments simples, séparés par une barre
     * oblique. Un segment vide ou fait de points ({@code ..}) est écarté et tout caractère hors
     * lettres, chiffres, point, tiret et soulignement devient un soulignement, de sorte qu'aucune
     * valeur ne remonte l'arborescence ou ne désigne un chemin absolu.
     */
    @NonNull
    static String sanitizeDir(@Nullable String dir) {
        if (dir == null) return "";

        final StringBuilder clean = new StringBuilder();
        for (String segment : dir.split("[/\\\\]")) {
            final String safe = segment.replaceAll("[^A-Za-z0-9._-]", "_");
            if (safe.isEmpty() || safe.matches("\\.+")) continue;
            if (clean.length() > 0) clean.append('/');
            clean.append(safe);
        }
        return clean.toString();
    }

    /**
     * Envoie le message du groupe, une fois les fichiers arrivés.
     *
     * @return faux si le message n'a pas pu partir et doit être retenté — flux fermé, clé du groupe
     * pas encore reçue
     */
    private boolean sendMessage(@NonNull payload job) {
        // rien à annoncer : le dépôt suffit
        if (job.idGroup == null || job.idGroup.isEmpty()
                || job.idMessage == null || job.idMessage.isEmpty()) return true;

        final modelKeyGroupUser key = fonctionUserPreferences.getCommonKey(job.idGroup);
        final String messageKey = key != null ? key.getMessageKey() : null;
        if (messageKey == null || messageKey.isEmpty()
                || !modelCommonWs.isReady() || !modelCommonWs.isGroupReady(job.idGroup)) return false;

        final modelMessageGroup message = new modelMessageGroup();
        message.setIdGroup(job.idGroup);
        message.setIdMessage(job.idMessage);
        message.setIdUser(fonctionUserPreferences.getIdUserCurrent());
        message.setDate(System.currentTimeMillis());
        message.setMessage(job.message);
        message.setKeyMessage(messageKey);
        // le message qui remplace l'annonce de saisie chez les autres membres : sans ses médias, la ligne
        // du chat se vidait à l'arrivée du message et l'image n'apparaissait qu'à la prochaine ouverture du groupe
        message.setMediaSends(announcedMedias(job));
        webSocketHiF.sendMsgMessage(message);
        return true;
    }

    /**
     * Les médias déposés, tels que les autres membres les lisent : le chemin est celui du serveur de
     * ressources — le fichier y est arrivé —, pas celui du téléphone de l'auteur, qui ne regarde
     * personne d'autre.
     */
    @NonNull
    private static ArrayList<modelMediaSend> announcedMedias(@NonNull payload job) {
        final ArrayList<modelMediaSend> announced = new ArrayList<>();
        if (job.medias == null || isEmpty(job.idGroup) || isEmpty(job.idMessage)) return announced;

        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final String dir = fonctionAttachMedia.subDir(job.idGroup, job.idMessage);
        for (modelMediaSend sent : job.medias) {
            final modelMedia source = sent != null ? sent.getMediaSelectedBrut() : null;
            if (source == null || isEmpty(source.getName())) continue;

            final modelMedia media = new modelMedia();
            media.setName(source.getName());
            media.setExtension(source.getExtension());
            media.setMediaType(source.getMediaType());
            media.setSize(source.getSize());
            media.setPath(fonctionAttachMedia.remotePath(fonctionAttachMedia.MAIN_DIR, idUser, dir, source.getName()));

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

    private void ensureChannel(@NonNull NotificationManager notifications) {
        if (notifications.getNotificationChannel(NOTIFICATION_CHANNEL_ID) != null) return;

        final NotificationChannel channel = new NotificationChannel(NOTIFICATION_CHANNEL_ID,
                getApplicationContext().getResources().getStringArray(R.array.value_notification_service_upload)[0],
                NotificationManager.IMPORTANCE_LOW);
        channel.enableVibration(false);
        notifications.createNotificationChannel(channel);
    }

    /**
     * Dit à l'utilisateur que l'envoi a échoué : le message n'est pas parti.
     */
    private void notifyFailure(@Nullable payload job) {
        final Context context = getApplicationContext();
        final NotificationManager notifications =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        ensureChannel(notifications);

        final String detail = job != null && job.medias != null && !job.medias.isEmpty()
                && job.medias.get(0).getMediaSelectedBrut() != null
                && job.medias.get(0).getMediaSelectedBrut().getName() != null
                ? job.medias.get(0).getMediaSelectedBrut().getName() + " : " : "";
        notifications.notify(NOTIFICATION_IDS.incrementAndGet(),
                new NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
                        .setAutoCancel(true)
                        .setWhen(System.currentTimeMillis())
                        .setContentTitle(context.getString(R.string.error_title))
                        .setContentText(detail + context.getString(R.string.error_text_inconnue).trim())
                        .setSmallIcon(R.drawable.attach_file)
                        .build());
    }
}
