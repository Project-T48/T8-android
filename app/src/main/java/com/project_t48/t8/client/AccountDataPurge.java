package com.project_t48.t8.client;

import android.app.NotificationManager;
import android.content.Context;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Operation;
import androidx.work.WorkManager;

import com.bumptech.glide.Glide;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.fonction.UiExecutors;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.service.serviceUploadFile;

import java.io.File;
import java.util.Set;

/**
 * Efface du téléphone les données non secrètes du compte que l'on quitte (la liste exacte est celle de
 * {@link AccountData}), pour que le compte suivant ne les trouve pas : groupes, informations du compte,
 * images en cache, envois en attente, notifications.
 *
 * <p>Ce qui doit être fait avant l'écran suivant l'est tout de suite : les fichiers JSON du compte, les
 * notifications, le cache mémoire des images. Le reste — dossiers de médias, cache disque de Glide,
 * commandes d'envoi — peut peser des dizaines de mégaoctets et se fait hors du fil d'affichage.
 *
 * <h2>Les envois en attente</h2>
 * Un envoi non terminé est abandonné ({@code cancelUploads}) : le message n'a pas été enregistré (il ne
 * l'est qu'une fois les fichiers arrivés), le perdre est le prix d'une déconnexion voulue, et la
 * confirmation le dit. Le laisser vivre serait pire : ses fichiers partiraient sous le jeton du compte
 * suivant, dans le dossier de celui-ci. Les travaux sont annulés d'abord, leurs commandes supprimées
 * ensuite ({@link serviceUploadFile#discardPayloads}), sans quoi un travail en cours pourrait en recréer une.
 * Seul le dépôt d'une photo de profil juste après une inscription, enchaîné avec le rattachement, est
 * aussi perdu : le compte existe, la photo se rechoisira.
 */
public final class AccountDataPurge {

    private static final String TAG = "AccountDataPurge";

    private AccountDataPurge() {
    }

    /**
     * @param cancelUploads vrai pour abandonner aussi les envois en attente — la déconnexion voulue et la
     *                      remise à zéro. Faux quand un autre compte se connecte après une session expirée :
     *                      le dépôt de la photo d'une inscription toute fraîche est peut-être en cours et
     *                      doit aller jusqu'au bout.
     */
    public static void run(@NonNull Context context, boolean cancelUploads) {
        final Context app = context.getApplicationContext();

        // les identifiants des groupes se lisent avant l'effacement des listes qui les donnent
        final Set<String> groups = fonctionUserPreferences.knownGroupIds();
        fonctionUserPreferences.purgeAccountFiles();
        cancelNotifications(app);
        clearImageMemory(app);

        UiExecutors.io().execute(() -> {
            cleanFolders(app, groups);
            clearImageDisk(app);
        });
        if (cancelUploads) cancelUploads(app);
    }

    /**
     * Ce qui est encore affiché : l'échec d'un envoi nomme un fichier du compte quitté. Les notifications
     * des services de discussion disparaissent avec les services, que l'appelant arrête.
     */
    private static void cancelNotifications(@NonNull Context app) {
        final NotificationManager manager = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.cancelAll();
    }

    /**
     * Le cache mémoire de Glide : il doit se vider sur le fil d'affichage.
     */
    private static void clearImageMemory(@NonNull Context app) {
        final Runnable clear = () -> Glide.get(app).clearMemory();
        if (Looper.myLooper() == Looper.getMainLooper() || T8Context.getHandler() == null) {
            clear.run();
        } else {
            T8Context.getHandler().post(clear);
        }
    }

    /**
     * Les dossiers de médias du compte, et ceux que d'anciennes versions ont laissés pour ses groupes.
     */
    private static void cleanFolders(@NonNull Context app, @NonNull Set<String> groups) {
        for (String folder : AccountData.FILES_FOLDERS) {
            fonctionUserPreferences.deleteDirectory(new File(app.getFilesDir(), folder));
        }
        for (String folder : AccountData.CACHE_FOLDERS) {
            fonctionUserPreferences.deleteDirectory(new File(app.getCacheDir(), folder));
        }
        // the serverless groups (their charters, messages and device key): lost with the account
        com.project_t48.t8.mesh.MeshHost.erase(app);
        // l'ancien dossier public de chaque groupe (DCIM) et le fichier interne qui porte son identifiant
        for (String idGroup : groups) {
            fonctionUserPreferences.purgeGroup(app, idGroup);
        }
    }

    /**
     * Le cache disque de Glide (avatars, fonds de groupes, médias des conversations) : il se vide hors du
     * fil d'affichage.
     */
    private static void clearImageDisk(@NonNull Context app) {
        try {
            Glide.get(app).clearDiskCache();
        } catch (RuntimeException e) {
            Log.w(TAG, "cache d'images : " + e);
        }
    }

    /**
     * Annule les travaux de WorkManager — tous ceux de l'application sont des dépôts de fichiers d'un
     * compte —, puis supprime leurs commandes une fois l'annulation faite.
     */
    private static void cancelUploads(@NonNull Context app) {
        try {
            final WorkManager manager = WorkManager.getInstance(app);
            final Operation cancelled = manager.cancelAllWork();
            cancelled.getResult().addListener(() -> {
                serviceUploadFile.discardPayloads();
                // les travaux terminés ou annulés n'ont plus rien à faire dans la base de WorkManager
                manager.pruneWork();
            }, UiExecutors.io());
        } catch (RuntimeException e) {
            // WorkManager indisponible : les commandes sont supprimées quand même, un travail qui reste
            // échouera faute de commande
            Log.w(TAG, "annulation des envois : " + e);
            UiExecutors.io().execute(serviceUploadFile::discardPayloads);
        }
    }
}
