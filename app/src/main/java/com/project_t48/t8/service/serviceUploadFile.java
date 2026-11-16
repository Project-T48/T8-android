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
import com.project_t48.t8.client.sessionExpiry;
import com.project_t48.t8.client.sessionStorageAndroid;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.MediaKinds;
import com.project_t48.t8.fonction.fonctionAttachMedia;
import com.project_t48.t8.fonction.fonctionProgressOkhttp;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.api.resources;
import com.projectt48.T7.records.renewalOutcome;
import com.projectt48.T7.records.uploadResult;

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
import java.util.concurrent.atomic.AtomicReferenceArray;

import okhttp3.Call;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Uploads the files of a message to HiF's resource server, then sends the message once all of them
 * have arrived.
 *
 * <p>The work stays alive until the uploads are over: {@code doWork} waits for them. It used to
 * return "success" as soon as the threads were started; the system could then stop the process in the
 * middle of an upload, and the message left on the last file <em>started</em>, whether it had
 * succeeded or not, or even several times.
 *
 * <p>What decides the fate of the message is the number of files that arrived ({@link AtomicInteger}),
 * not the position of the last one. A failure does not send it: it is retried, then reported to the
 * user by a notification.
 *
 * <p><strong>What is sent.</strong> The folder and the file name go through the naming rule of the
 * server ({@link resources#sanitizeDir}, {@link resources#sanitizeFileName}): the server never renames,
 * it refuses a name it dislikes. The path announced to the other members is the one the server answers
 * in its 200/201 body, stored in the work's payload file and used to announce the message.
 *
 * <p><strong>What is retried.</strong> The rule of the contract (see {@link UploadVerdict}): every 4xx
 * and the 507 are permanent, so the work fails at once and tells the user why instead of trying three
 * times; the 401 sends the user to the login screen and the work tries again afterwards (WorkManager
 * back-off; there is no silent login because the application keeps no password); the 429 is retried
 * with the same back-off (the delay of {@code Retry-After} is not honoured to the second: WorkManager
 * has no per-attempt delay); the 500, the other 5xx and a network failure are retried.
 */
public class serviceUploadFile extends Worker {

    private static final String TAG = "serviceUploadFile";

    /**
     * La donnée du travail : le nom du fichier qui porte la commande. La commande elle-même — la
     * liste des médias et le texte du message — dépasse vite les 10 Ko que {@link Data} accepte.
     */
    private static final String KEY_PAYLOAD = "payload";
    private static final String DIRECTORY_PAYLOADS = "uploads";

    /**
     * Key of the output of a successful job that uploaded exactly one file: the path the server stored
     * it under. WorkManager merges the output of a work into the input of the work chained after it,
     * so the profile photo link ({@link serviceLinkAvatar}) records the path the server answered rather
     * than the one computed in advance.
     */
    public static final String OUTPUT_PATH = "path";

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

    /**
     * How much of a success body is read: the answer is {@code {"path":...,"size":...}}, a few hundred bytes.
     */
    private static final long MAX_BODY_BYTES = 4096;

    /**
     * The size limit told to the user, in megabytes ({@link resources#DEFAULT_MAX_FILE_BYTES}).
     */
    private static final int MAX_FILE_MEGABYTES = (int) (resources.DEFAULT_MAX_FILE_BYTES / (1024 * 1024));

    private static final Gson GSON = new Gson();

    /**
     * Le sort d'un dépôt. Un échec définitif — dossier invalide, média sans chemin, fichier supprimé
     * entre-temps, refus du serveur — ne s'arrangera pas au second essai : il était pourtant retenté
     * jusqu'à {@link #MAX_ATTEMPTS} fois, avec le délai exponentiel de WorkManager entre chaque.
     */
    private enum Outcome {
        OK, RETRY, FAIL
    }

    /**
     * Les appels en vol, pour les couper si le système arrête le travail.
     */
    private final CopyOnWriteArrayList<Call> calls = new CopyOnWriteArrayList<>();
    /**
     * La session de chat du processus : le travail s'exécute sans écran, flux ouvert ou non.
     */
    private final ChatSession session = T8Context.session();

    /**
     * Why the first file that can never be sent was refused, and which file: the failure notification
     * tells the user. Written by the upload threads, read after they are done.
     */
    private volatile UploadVerdict.Failure failure = UploadVerdict.Failure.NONE;
    @Nullable
    private volatile String failedName;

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
        /**
         * The path the server answered for each media, in the order of {@link #medias}; set with
         * {@link #uploaded}. An entry is {@code null} when the answer carried none: the computed path
         * is used then. Absent from a payload written by an earlier version.
         */
        ArrayList<String> remotePaths;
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

    /**
     * Les conditions d'un dépôt : un réseau. Sans elles, un envoi fait hors réseau (métro, avion) épuisait ses
     * trois essais en une minute et demie de délai, puis annonçait l'échec ; il attend maintenant le réseau, et
     * les essais ne comptent que les vrais échecs.
     */
    @NonNull
    public static androidx.work.Constraints constraints() {
        return new androidx.work.Constraints.Builder()
                .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                .build();
    }

    @NonNull
    private static File payloadDirectory() {
        final File directory = new File(T8Context.getAppContext().getNoBackupFilesDir(), DIRECTORY_PAYLOADS);
        directory.mkdirs();
        return directory;
    }

    @NonNull
    private static File payloadFile(@NonNull String name) {
        // seul le nom est repris : la donnée du travail ne désigne pas un fichier hors du dossier
        return new File(payloadDirectory(), new File(name).getName());
    }

    /**
     * Supprime les commandes de dépôt de tous les travaux en attente. À la déconnexion, une fois les
     * travaux annulés ({@code WorkManager.cancelAllWork}) : elles désignent des fichiers et des groupes du
     * compte quitté, et aucune ne doit repartir sous le jeton du compte suivant.
     */
    public static void discardPayloads() {
        final File[] files = payloadDirectory().listFiles();
        if (files == null) return;
        for (File file : files) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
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
            // arrêté (déconnexion : le travail est annulé et sa commande supprimée) : la commande ne doit
            // pas renaître, elle désigne le compte quitté
            if (isStopped()) return Result.retry();
            // un nouvel essai ne renvoie pas des fichiers déjà arrivés
            writePayload(file, job);
        }

        if (!sendMessage(job)) return giveUpOrRetry(file, job);

        file.delete();
        return Result.success(outputOf(job));
    }

    /**
     * The output handed to the work chained after this one: the stored path of the single file, when
     * there is exactly one.
     */
    @NonNull
    private static Data outputOf(@NonNull payload job) {
        final Data.Builder output = new Data.Builder();
        if (job.medias.size() == 1 && job.remotePaths != null && job.remotePaths.size() == 1
                && job.remotePaths.get(0) != null) {
            output.putString(OUTPUT_PATH, job.remotePaths.get(0));
        }
        return output.build();
    }

    @NonNull
    private Result giveUpOrRetry(@NonNull File file, @NonNull payload job) {
        // arrêté ou annulé (déconnexion) : pas d'échec à annoncer pour un compte que l'on a quitté
        if (isStopped() || getRunAttemptCount() < MAX_ATTEMPTS - 1) return Result.retry();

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
     * Uploads every file, a few at a time, and waits for the end.
     *
     * <p>What can never be sent is found before anything is sent: a file gone from the phone, a name
     * or a folder that cannot be stored, a file above the size limit. The message would not be sent
     * anyway, so the other files are not uploaded for nothing.
     *
     * @return {@link Outcome#OK} when every file arrived, {@link Outcome#FAIL} when one can never
     * arrive, {@link Outcome#RETRY} otherwise. On {@link Outcome#OK} the paths the server answered are
     * in {@code job.remotePaths}.
     */
    private Outcome uploadAll(@NonNull payload job) {
        final String dir = resources.sanitizeDir(job.dir);
        if (dir.isEmpty()) {
            refuse(UploadVerdict.Failure.REFUSED, null);
            return Outcome.FAIL;
        }
        if (!allCanBeSent(job)) return Outcome.FAIL;

        final String token = new sessionStorageAndroid(getApplicationContext()).sessionToken();
        if (token == null || token.isBlank()) {
            // the session is gone (a 401 cleared the token) and the user has not logged in again yet: sending
            // would only collect another 401, and send the user to the login screen once more
            return Outcome.RETRY;
        }

        final OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.MINUTES)
                .build();

        final int total = job.medias.size();
        final AtomicInteger succeeded = new AtomicInteger();
        final AtomicInteger permanent = new AtomicInteger();
        final AtomicReferenceArray<String> stored = new AtomicReferenceArray<>(total);
        final CountDownLatch finished = new CountDownLatch(total);
        final ExecutorService pool = Executors.newFixedThreadPool(Math.min(total, MAX_PARALLEL_UPLOADS));

        try {
            for (int i = 0; i < total; i++) {
                final int index = i;
                final modelMediaSend media = job.medias.get(i);
                pool.execute(() -> {
                    try {
                        switch (upload(client, media, index, dir, token, stored)) {
                            case OK -> succeeded.incrementAndGet();
                            case FAIL -> permanent.incrementAndGet();
                            case RETRY -> {
                            }
                        }
                    } catch (Exception e) {
                        // a network failure is an ordinary case: the file is tried again
                        Log.w(TAG, "upload: " + e);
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
        if (succeeded.get() != total) return Outcome.RETRY;

        final ArrayList<String> paths = new ArrayList<>(total);
        for (int i = 0; i < total; i++) paths.add(stored.get(i));
        job.remotePaths = paths;
        return Outcome.OK;
    }

    /**
     * Checks, before anything is sent, what no retry could change: every media has a file on the
     * phone, a name the server can store, and a size within the limit. Records why when one does not.
     */
    private boolean allCanBeSent(@NonNull payload job) {
        for (modelMediaSend media : job.medias) {
            final modelMedia selected = media.getMediaSelectedBrut();
            if (selected == null || selected.getPath() == null) {
                refuse(UploadVerdict.Failure.REFUSED, null);
                return false;
            }
            final File file = new File(selected.getPath());
            final String shown = selected.getName() != null ? selected.getName() : file.getName();
            if (!file.isFile() || remoteNameOf(selected, file).isEmpty()) {
                refuse(UploadVerdict.Failure.REFUSED, shown);
                return false;
            }
            // a body far above the limit may end as a dropped connection instead of a 413: the size is
            // checked here, against the limit HiF has by default
            if (resources.isTooLarge(file.length())) {
                refuse(UploadVerdict.Failure.TOO_LARGE, shown);
                return false;
            }
        }
        return true;
    }

    /**
     * The file name the server will store: the name of the media, made to follow the server's rule.
     * Empty when nothing of it can be kept.
     */
    @NonNull
    private static String remoteNameOf(@NonNull modelMedia selected, @NonNull File file) {
        return resources.sanitizeFileName(selected.getName() != null ? selected.getName() : file.getName());
    }

    /**
     * Uploads one file.
     *
     * @param index  the position of the media in the job: where the stored path is kept
     * @param stored receives the path the server answered, at {@code index}, when the file is stored
     * @return {@link Outcome#OK} when the server stored the file, {@link Outcome#FAIL} when it refused
     * it for good, otherwise {@link Outcome#RETRY}
     */
    private Outcome upload(@NonNull OkHttpClient client, @NonNull modelMediaSend media, int index,
                           @NonNull String dir, @NonNull String token,
                           @NonNull AtomicReferenceArray<String> stored) throws IOException {
        final modelMedia selected = media.getMediaSelectedBrut();
        if (selected == null || selected.getPath() == null) return Outcome.FAIL;

        final File file = new File(selected.getPath());
        if (!file.isFile()) return Outcome.FAIL;

        final String shownName = selected.getName() != null ? selected.getName() : file.getName();
        final String fileName = remoteNameOf(selected, file);
        final Context context = getApplicationContext();
        final NotificationManager notifications =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        ensureChannel(notifications);

        final int notificationId = NOTIFICATION_IDS.incrementAndGet();
        final NotificationCompat.Builder notification = new NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setWhen(System.currentTimeMillis())
                .setContentTitle(context.getString(R.string.upload_notification_title))
                .setContentText(context.getString(R.string.upload_notification_text, shownName))
                .setTicker("T8")
                .setSmallIcon(R.drawable.attach_file);

        // the part is named with the sanitised name: the server stores exactly this name
        final RequestBody body = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("dir", dir)
                .addFormDataPart("file", fileName, RequestBody.create(file, mediaTypeOf(fileName)))
                .build();

        // La progression arrive à chaque bloc de 8 Ko écrit : des milliers d'appels pour une vidéo. Chacun
        // reconstruisait et republiait la notification ; le système en jette l'essentiel au-delà de quelques
        // mises à jour par seconde, et chaque appel coûte un aller-retour avec lui. Seul un pourcentage nouveau,
        // et au plus quatre fois par seconde, est publié.
        final long[] lastShown = {-1L, 0L}; // le pourcentage publié, l'heure de la publication
        final fonctionProgressOkhttp.Listener progress = (bytesRead, contentLength) -> {
            if (contentLength <= 0) return;
            final int percent = (int) Math.min(100, (bytesRead * 100) / contentLength);
            final long now = System.currentTimeMillis();
            if (percent == lastShown[0] || (percent < 100 && now - lastShown[1] < 250)) return;
            lastShown[0] = percent;
            lastShown[1] = now;
            notification.setProgress(100, percent, false);
            notifications.notify(notificationId, notification.build());
        };

        final Request request = new Request.Builder()
                .url(t8Client.resources(context).uploadUrl())
                .header("Accept", "application/json")
                .header(resources.TOKEN_HEADER, token)
                .header(com.project_t48.t8.client.ClientVersion.HEADER, com.project_t48.t8.client.ClientVersion.value())
                .post(new fonctionProgressOkhttp(body, progress))
                .build();

        final Call call = client.newCall(request);
        calls.add(call);
        final uploadResult result;
        try (Response response = call.execute()) {
            // an error code is not an exception for OkHttp: it is classified by the rule of the contract
            final String answer = response.isSuccessful() ? response.peekBody(MAX_BODY_BYTES).string() : null;
            result = resources.classifyUpload(response.code(), response.header("Retry-After"), answer);
        } finally {
            calls.remove(call);
            notifications.cancel(notificationId);
        }
        return settle(result, shownName, dir, fileName, index, token, stored);
    }

    /**
     * Applies the verdict on one answer: keeps the stored path, records the refusal, or asks the user
     * to log in again.
     */
    private Outcome settle(@NonNull uploadResult result, @NonNull String shownName, @NonNull String dir,
                           @NonNull String fileName, int index, @NonNull String sentToken,
                           @NonNull AtomicReferenceArray<String> stored) {
        final UploadVerdict verdict = UploadVerdict.of(result);
        switch (verdict.step()) {
            case OK:
                stored.set(index, storedPath(result, dir, fileName));
                return Outcome.OK;
            case FAIL:
                Log.w(TAG, "upload refused for good: HTTP " + result.status());
                refuse(verdict.failure(), shownName);
                return Outcome.FAIL;
            default:
                Log.w(TAG, "upload to be retried: HTTP " + result.status());
                if (verdict.loginAgain()) sessionLost(sentToken);
                return Outcome.RETRY;
        }
    }

    /**
     * The path the server stored the file under: its answer, which is the path to announce. When the
     * answer carries none, the path computed with the same rule; when the two differ, the server's one
     * wins and the difference is logged.
     */
    @Nullable
    private static String storedPath(@NonNull uploadResult result, @NonNull String dir, @NonNull String fileName) {
        final String computed = resources.userFilePath(fonctionUserPreferences.getIdUserCurrent(), dir, fileName);
        final String answered = result.path();
        if (answered == null) return computed;
        if (computed != null && !computed.equals(answered)) {
            Log.w(TAG, "the server stored the file under another path than the computed one");
        }
        return answered;
    }

    /**
     * The server no longer knows the session (401). T7 first tries to re-open it with the renewal token (the
     * server restarted, or the session expired): when that works the upload simply goes again with the new
     * token, the user sees nothing. Only when it cannot be re-opened does the application go back to the login
     * screen; the upload then waits for the next attempt, by which time the user has logged in again.
     *
     * <p>Runs on the upload's worker thread: the renewal is a network call. T7 renews once for every caller
     * that was refused the same token, and the token is cleared only if it is still the one that was sent: a
     * login that already replaced it must not be undone.
     */
    private void sessionLost(@NonNull String sentToken) {
        final Context context = getApplicationContext();
        final renewalOutcome outcome = t8Client.get(context).accounts().renew(sentToken);
        // re-opened, or the server could not say: the retry decides, the user is not sent to the login screen
        if (outcome == renewalOutcome.RENEWED || outcome == renewalOutcome.UNAVAILABLE) return;
        final sessionStorageAndroid storage = new sessionStorageAndroid(context);
        if (sentToken.equals(storage.sessionToken())) storage.sessionToken(null);
        sessionExpiry.handle(context);
    }

    /**
     * Records why a file will never be sent; the first reason is the one told to the user.
     */
    private synchronized void refuse(@NonNull UploadVerdict.Failure why, @Nullable String name) {
        if (failure != UploadVerdict.Failure.NONE) return;
        failure = why;
        failedName = name;
    }

    /**
     * Le type du fichier d'après son extension, ou un type générique si on ne le connaît pas
     * ({@code MediaType.parse(null)} levait une exception sur une extension inconnue).
     */
    @NonNull
    private static MediaType mediaTypeOf(@NonNull String fileName) {
        final int dot = fileName.lastIndexOf('.');
        final String extension = dot >= 0 ? fileName.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        // the table of the application first (it knows heic, mov, flac, opus, amr, which an older
        // platform table may not), the platform's second
        final String mime = extension.isEmpty() ? null
                : MediaKinds.mimeOf(extension) != null ? MediaKinds.mimeOf(extension)
                : MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);

        final MediaType type = mime != null ? MediaType.parse(mime) : null;
        final MediaType fallback = MediaType.parse(DEFAULT_MIME);
        return type != null ? type : fallback;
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
                || !session.isStreamOpen() || !session.isGroupReady(job.idGroup)) return false;

        final modelMessageGroup message = new modelMessageGroup();
        message.setIdGroup(job.idGroup);
        message.setIdMessage(job.idMessage);
        message.setIdUser(fonctionUserPreferences.getIdUserCurrent());
        message.setDate(System.currentTimeMillis());
        message.setMessage(job.message);
        message.setKeyMessage(messageKey);
        // le message qui remplace l'annonce de saisie chez les autres membres : sans ses médias, la ligne
        // du chat se vidait à l'arrivée du message et l'image n'apparaissait qu'à la prochaine ouverture du groupe.
        // The address is the one the server answered for each file (the computed one when it said nothing)
        message.setMediaSends(fonctionAttachMedia.announcedMedias(message.getIdUser(), job.idGroup,
                job.idMessage, job.medias, job.remotePaths));
        webSocketHiF.sendMsgMessage(message);
        return true;
    }

    private void ensureChannel(@NonNull NotificationManager notifications) {
        if (notifications.getNotificationChannel(NOTIFICATION_CHANNEL_ID) != null) return;

        final NotificationChannel channel = new NotificationChannel(NOTIFICATION_CHANNEL_ID,
                getApplicationContext().getString(R.string.upload_channel_name),
                NotificationManager.IMPORTANCE_LOW);
        channel.enableVibration(false);
        notifications.createNotificationChannel(channel);
    }

    /**
     * Tells the user the upload failed: the message was not sent. When the reason is known (a file too
     * large, a type that is not stored, a full quota...) the notification says it, with the name of the
     * file it is about.
     */
    private void notifyFailure(@Nullable payload job) {
        final Context context = getApplicationContext();
        final NotificationManager notifications =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        ensureChannel(notifications);

        String name = failedName;
        if (name == null && job != null && job.medias != null && !job.medias.isEmpty()
                && job.medias.get(0).getMediaSelectedBrut() != null) {
            name = job.medias.get(0).getMediaSelectedBrut().getName();
        }
        final String error = failureText(context, failure);
        final String text = name != null ? context.getString(R.string.upload_failed_named, name, error) : error;
        notifications.notify(NOTIFICATION_IDS.incrementAndGet(),
                new NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
                        .setAutoCancel(true)
                        .setWhen(System.currentTimeMillis())
                        .setContentTitle(context.getString(R.string.error_title))
                        .setContentText(text)
                        .setSmallIcon(R.drawable.attach_file)
                        .build());
    }

    /**
     * What the user reads for a failure: the reason when it is known, the generic error otherwise.
     */
    @NonNull
    private static String failureText(@NonNull Context context, @NonNull UploadVerdict.Failure failure) {
        switch (failure) {
            case TOO_LARGE:
                return context.getString(R.string.upload_error_too_large, MAX_FILE_MEGABYTES);
            case TOO_LARGE_ON_SERVER:
                return context.getString(R.string.upload_error_too_large_server);
            case UNSUPPORTED_TYPE:
                return context.getString(R.string.upload_error_type);
            case QUOTA:
                return context.getString(R.string.upload_error_quota);
            case REFUSED:
                return context.getString(R.string.upload_error_refused);
            default:
                return context.getString(R.string.error_text_inconnue).trim();
        }
    }
}
