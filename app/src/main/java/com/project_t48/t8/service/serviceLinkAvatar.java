package com.project_t48.t8.service;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.sessionExpiry;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.enums.enumRefUserUpdate;
import com.projectt48.T6.model.modelUserUpdate;
import com.projectt48.T7.api.users;
import com.projectt48.T7.records.result;

import java.util.concurrent.TimeUnit;

/**
 * Attaches to the profile the photo that has just been uploaded to the resource server.
 *
 * <p>The upload ({@link serviceUploadFile}) places the file, but the profile only designates a photo when the server
 * has recorded its address. This job only starts <em>after</em> a successful upload, chained by WorkManager ({@code
 * fragmentUploadImage.enqueue(..., then)}): if the upload fails for good, it is never started and the profile points
 * to nothing missing. WorkManager keeps the chain on disk, so it survives the death of the process.
 *
 * <p>A network, server or session failure is tried again (with WorkManager's exponential delay, while waiting for a
 * connection). A server answer that refuses the address is not tried again: it would be the same.
 *
 * <p>The path to record is the one the upload answered: WorkManager hands the output of the upload ({@link
 * serviceUploadFile#OUTPUT_PATH}) to the work chained after it, and it replaces the path computed in advance that
 * this work was built with (the two are the same unless the server decided otherwise, and then the server's is the
 * one that exists). The server checks that a file is stored at the address: {@code fileNotFound} is a final answer
 * here, see {@link #doWork}.
 */
public class serviceLinkAvatar extends Worker {

    private static final String TAG = "serviceLinkAvatar";

    private static final String KEY_ID_USER = "idUser";
    /**
     * Same key as the output of the upload work: the merged input carries the path the server answered.
     */
    private static final String KEY_PATH = serviceUploadFile.OUTPUT_PATH;

    /**
     * The attempts before giving up: from 30 seconds to half an hour apart, that is about one hour for a network or a
     * session to come back.
     */
    private static final int MAX_ATTEMPTS = 8;
    private static final long BACKOFF_SECONDS = 30;

    /**
     * The chat session of the process: the job runs without a screen, whether the stream is open or not.
     */
    private final ChatSession session = T8Context.session();

    public serviceLinkAvatar(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    /**
     * The attachment request, to be chained after the upload.
     *
     * @param idUser     the account, that of the session
     * @param remotePath the address of the uploaded image, relative to the resource server
     */
    @NonNull
    public static OneTimeWorkRequest request(@NonNull String idUser, @NonNull String remotePath) {
        return new OneTimeWorkRequest.Builder(serviceLinkAvatar.class)
                .setInputData(new Data.Builder()
                        .putString(KEY_ID_USER, idUser)
                        .putString(KEY_PATH, remotePath)
                        .build())
                .setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
                .build();
    }

    @NonNull
    @Override
    public Result doWork() {
        final String idUser = getInputData().getString(KEY_ID_USER);
        final String path = getInputData().getString(KEY_PATH);
        if (idUser == null || idUser.isBlank() || path == null || path.isBlank()) return Result.failure();

        final Context application = getApplicationContext();
        // the T7 call blocks: that is the role of a background job, without t8Call (which answers on the screen)
        final result<String> outcome = t8Client.get(application).users()
                .updateProfile(idUser, enumRefUserUpdate.photo, path);

        if (outcome.successful()) {
            if (users.UPDATE_ACCEPTED.equals(outcome.value())) {
                applyLocally(idUser, path);
                return Result.success();
            }
            // The server answered and refuses: asking again gets the same answer. That holds for the
            // address refused (valueRefused) and for fileNotFound: this work runs only after the upload
            // succeeded, so a file the server does not find at the address it just answered means the
            // storage lost it or the server is another one. Nothing to upload from here; the profile keeps
            // its previous photo, and picking the photo again uploads it again.
            if (users.UPDATE_FILE_NOT_FOUND.equals(outcome.value())) {
                Log.w(TAG, "profile photo not recorded: the server finds no file at the uploaded address");
            } else {
                Log.w(TAG, "photo de profil refusée par le serveur : " + outcome.value());
            }
            return Result.failure();
        }

        // stopped by the system: the attempt does not count, it will resume
        if (isStopped()) return Result.retry();

        // a lost session concerns the whole application, as for t8Call's calls: back to the login, then the next
        // attempt (the session is back by then) will succeed
        if (sessionExpiry.isSessionLost(outcome.reason())) sessionExpiry.handle(application);

        Log.w(TAG, "photo de profil non rattachée (essai " + (getRunAttemptCount() + 1) + ") : " + outcome.reason());
        return getRunAttemptCount() < MAX_ATTEMPTS - 1 ? Result.retry() : Result.failure();
    }

    /**
     * The server has recorded the photo: the in-memory profile and the filed avatar follow, and the other sessions
     * are notified if the stream is open — as for a change of name.
     *
     * <p>The stream is not waited for: without it, the others will learn of the new photo with the account's profile,
     * which the server already serves up to date.
     */
    private void applyLocally(@NonNull String idUser, @NonNull String path) {
        final modelUserUpdate update = new modelUserUpdate();
        update.setIdUser(idUser);
        update.setRefUpdate(enumRefUserUpdate.photo);
        update.setValueUpdate(path);
        fonctionUserPreferences.updateUser(session, idUser, update);
        // the instances keep the photo of the master only: they get the new one at once (HiF owner, 2026-12-08)
        com.project_t48.t8.instances.AppInstances.publicIdentityChanged();

        final String key = fonctionUserPreferences.getPrivateKeyUser().getKeyUpdate();
        if (session.isStreamOpen() && key != null && !key.isEmpty()) {
            update.setKeyForUpdate(key);
            webSocketHiF.sendMsgUpdateUser(update);
        }
    }
}
