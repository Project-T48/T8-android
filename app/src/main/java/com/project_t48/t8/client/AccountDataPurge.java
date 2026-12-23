package com.project_t48.t8.client;

import android.app.NotificationManager;
import android.content.Context;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;
import androidx.work.Operation;
import androidx.work.WorkManager;

import com.bumptech.glide.Glide;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.fonction.UiExecutors;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.service.serviceUploadFile;

import java.io.File;
import java.util.Set;
import java.util.concurrent.CountDownLatch;

/**
 * Erases from the phone the non-secret data of the account being left (the exact list is that of {@link
 * AccountData}), so that the next account does not find it: groups, account information, cached images, pending
 * sendings, notifications.
 *
 * <p>What must be done before the next screen is done at once: the account's JSON files, the notifications, the
 * memory cache of images. The rest — media folders, Glide's disk cache, sending orders — may weigh tens of megabytes
 * and is done off the display thread.
 *
 * <h2>The pending sendings</h2>
 * An unfinished sending is abandoned ({@code cancelUploads}): the message was not recorded (it only is once the files
 * have arrived), losing it is the price of a deliberate sign-out, and the confirmation says so. Letting it live would
 * be worse: its files would leave under the next account's token, into that account's folder. The jobs are cancelled
 * first, their orders deleted afterwards ({@link serviceUploadFile#discardPayloads}), otherwise a job in progress
 * could create one again. Only the upload of a profile photo right after a registration, chained with its attachment,
 * is lost too: the account exists, the photo can be chosen again.
 */
public final class AccountDataPurge {

    private static final String TAG = "AccountDataPurge";

    private AccountDataPurge() {
    }

    /**
     * @param cancelUploads true to abandon the pending sendings too — the deliberate sign-out and the full reset.
     *         False when another account signs in after an expired session: the upload of the photo of a brand new
     *         registration may be in progress and must run to its end.
     */
    public static void run(@NonNull Context context, boolean cancelUploads) {
        final Context app = context.getApplicationContext();

        // the groups' identifiers are read before erasing the lists that give them
        final Set<String> groups = fonctionUserPreferences.knownGroupIds();
        fonctionUserPreferences.purgeAccountFiles();
        cancelNotifications(app);
        clearImageMemory(app);

        final CountDownLatch cleaned = new CountDownLatch(1);
        cleaning = cleaned;
        UiExecutors.io().execute(() -> {
            try {
                cleanFolders(app, groups);
                clearImageDisk(app);
            } finally {
                cleaned.countDown();
            }
        });
        if (cancelUploads) cancelUploads(app);
    }

    /**
     * The account changed sides of the Underground (HiF UNDERGROUND.md §6.3): only what was read of the former side goes,
     * with the sendings that aimed at it. The serverless groups of the phone are not touched.
     */
    static void contents(@NonNull Context context) {
        final Context app = context.getApplicationContext();
        fonctionUserPreferences.purgeContentsFiles();
        cancelNotifications(app);
        clearImageMemory(app);
        cancelUploads(app);
    }

    /** The end of the last erasure of the folders, which goes on after {@link #run} returned. */
    private static volatile CountDownLatch cleaning = new CountDownLatch(0);

    /**
     * Blocking: waits until the folders of the account left are erased. A file of the new account written there before
     * would go with them.
     */
    @WorkerThread
    public static void awaitCleaned() throws InterruptedException {
        cleaning.await();
    }

    /**
     * What is still displayed: a sending failure names a file of the account left. The notifications of the
     * discussion services disappear with the services, which the caller stops.
     */
    private static void cancelNotifications(@NonNull Context app) {
        final NotificationManager manager = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.cancelAll();
    }

    /**
     * Glide's memory cache: it must be emptied on the display thread.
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
     * The account's media folders, and those that earlier versions left for its groups.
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
        // each group's old public folder (DCIM) and the internal file that carries its identifier
        for (String idGroup : groups) {
            fonctionUserPreferences.purgeGroup(app, idGroup);
        }
    }

    /**
     * Glide's disk cache (avatars, group backgrounds, conversation media): it is emptied off the display thread.
     */
    private static void clearImageDisk(@NonNull Context app) {
        try {
            Glide.get(app).clearDiskCache();
        } catch (RuntimeException e) {
            Log.w(TAG, "cache d'images : " + e);
        }
    }

    /**
     * Cancels WorkManager's jobs — all of the application's are file uploads of an account —, then deletes their
     * orders once the cancellation is done.
     */
    private static void cancelUploads(@NonNull Context app) {
        try {
            final WorkManager manager = WorkManager.getInstance(app);
            final Operation cancelled = manager.cancelAllWork();
            cancelled.getResult().addListener(() -> {
                serviceUploadFile.discardPayloads();
                // finished or cancelled jobs have nothing left to do in WorkManager's database
                manager.pruneWork();
            }, UiExecutors.io());
        } catch (RuntimeException e) {
            // WorkManager unavailable: the orders are deleted all the same, a remaining job will fail for lack of an
            // order
            Log.w(TAG, "annulation des envois : " + e);
            UiExecutors.io().execute(serviceUploadFile::discardPayloads);
        }
    }
}
