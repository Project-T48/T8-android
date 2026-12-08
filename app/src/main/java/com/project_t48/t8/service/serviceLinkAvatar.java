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
 * Rattache au profil la photo qui vient d'être déposée sur le serveur de ressources.
 *
 * <p>Le dépôt ({@link serviceUploadFile}) place le fichier, mais le profil ne désigne une photo que
 * quand le serveur en a enregistré l'adresse. Ce travail ne part qu'<em>après</em> un dépôt réussi,
 * enchaîné par WorkManager ({@code fragmentUploadImage.enqueue(..., then)}) : si le dépôt échoue pour
 * de bon, il n'est jamais lancé et le profil ne pointe vers rien d'absent. WorkManager garde la
 * chaîne sur disque, donc elle survit à la mort du processus.
 *
 * <p>Un échec de réseau, de serveur ou de session se retente (avec le délai exponentiel de
 * WorkManager, en attendant une connexion). Une réponse du serveur qui refuse l'adresse ne se
 * retente pas : elle donnerait la même.
 *
 * <p>The path to record is the one the upload answered: WorkManager hands the output of the upload
 * ({@link serviceUploadFile#OUTPUT_PATH}) to the work chained after it, and it replaces the path
 * computed in advance that this work was built with (the two are the same unless the server decided
 * otherwise, and then the server's is the one that exists). The server checks that a file is stored
 * at the address: {@code fileNotFound} is a final answer here, see {@link #doWork}.
 */
public class serviceLinkAvatar extends Worker {

    private static final String TAG = "serviceLinkAvatar";

    private static final String KEY_ID_USER = "idUser";
    /**
     * Same key as the output of the upload work: the merged input carries the path the server answered.
     */
    private static final String KEY_PATH = serviceUploadFile.OUTPUT_PATH;

    /**
     * Les essais avant d'abandonner : de 30 secondes à une demi-heure d'écart, soit une heure environ
     * pour qu'un réseau ou une session revienne.
     */
    private static final int MAX_ATTEMPTS = 8;
    private static final long BACKOFF_SECONDS = 30;

    /**
     * La session de chat du processus : le travail s'exécute sans écran, flux ouvert ou non.
     */
    private final ChatSession session = T8Context.session();

    public serviceLinkAvatar(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    /**
     * La demande de rattachement, à enchaîner après le dépôt.
     *
     * @param idUser     le compte, celui de la session
     * @param remotePath l'adresse de l'image déposée, relative au serveur de ressources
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
        // l'appel de T7 bloque : c'est le rôle d'un travail de fond, sans t8Call (qui rend sur l'écran)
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

        // arrêté par le système : l'essai ne compte pas, il reprendra
        if (isStopped()) return Result.retry();

        // une session perdue concerne toute l'application, comme pour les appels de t8Call : retour à
        // la connexion, puis l'essai suivant (la session est alors revenue) aboutira
        if (sessionExpiry.isSessionLost(outcome.reason())) sessionExpiry.handle(application);

        Log.w(TAG, "photo de profil non rattachée (essai " + (getRunAttemptCount() + 1) + ") : " + outcome.reason());
        return getRunAttemptCount() < MAX_ATTEMPTS - 1 ? Result.retry() : Result.failure();
    }

    /**
     * Le serveur a enregistré la photo : le profil en mémoire et l'avatar rangé suivent, et les autres
     * sessions sont prévenues si le flux est ouvert — comme pour une modification de nom.
     *
     * <p>Le flux n'est pas attendu : sans lui, les autres apprendront la nouvelle photo avec le profil
     * du compte, que le serveur sert déjà à jour.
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
