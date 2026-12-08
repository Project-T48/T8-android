package com.project_t48.t8.instances;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.ResourceAccess;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.resourceLocation;
import com.projectt48.T7.records.result;
import com.projectt48.T7.temple.Temples;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;

import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * The photo of the public identity, given to an instance that asked it at the entry (HiF owner, 2026-12-08: the master
 * gives the public identity in the card, T7 carries it). The master signed the digest of its photo in the card; the
 * instance keeps the photo only if its bytes have that digest, so the very bytes the master serves are read there,
 * unchanged, and sent as they are.
 */
final class InstancePhoto {

    private static final String TAG = Temples.TAG;
    /** A profile photo larger than this is not carried (the master keeps them far smaller). */
    private static final long MAX_BYTES = 10L * 1024 * 1024;

    private InstancePhoto() {
    }

    /** Reads the account's photo on its master and gives it to {@code server}, whose session {@code instance} holds. */
    @WorkerThread
    static void give(@NonNull String server, @NonNull clientT7 instance) {
        final Context app = T8Context.getAppContext();
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        if (idUser == null || idUser.isEmpty()) return;
        final result<String> path = t8Client.get(app).users().photo(idUser);
        if (!path.successful() || path.value() == null || path.value().isEmpty()) {
            Log.w(TAG, "photo de l'identité publique pour " + server + " : chemin illisible sur le maître (" + path.reason() + ")");
            return;
        }
        final resourceLocation where = t8Client.resources(app).locate(path.value());
        // a default image is no photo of the account: the master signed no digest for it
        if (!where.needsToken()) return;
        final File file = new File(app.getCacheDir(), "public-identity-photo");
        try {
            final String type = download(app, where, file);
            if (type == null) return;
            final result<Boolean> given = instance.identity().givePhoto(file, type);
            if (given.successful()) Log.i(TAG, "photo de l'identité publique donnée à " + server);
            else Log.w(TAG, "photo de l'identité publique refusée par " + server + " : " + given.reason());
        } finally {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }

    /** The photo as the master serves it, into {@code file}; its type, {@code null} when it could not be read. */
    @WorkerThread
    private static String download(@NonNull Context app, @NonNull resourceLocation where, @NonNull File file) {
        final Request.Builder request = new Request.Builder().url(where.url()).get();
        for (Map.Entry<String, String> header : ResourceAccess.headersFor(app, where).entrySet()) {
            request.header(header.getKey(), header.getValue());
        }
        try (Response response = t8Client.network().client().newCall(request.build()).execute()) {
            final ResponseBody body = response.body();
            if (!response.isSuccessful() || body == null) {
                Log.w(TAG, "photo de l'identité publique : le maître répond " + response.code());
                return null;
            }
            if (body.contentLength() > MAX_BYTES) return null;
            long total = 0;
            try (InputStream in = body.byteStream(); OutputStream out = new FileOutputStream(file)) {
                final byte[] buffer = new byte[16 * 1024];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    total += read;
                    if (total > MAX_BYTES) return null;
                    out.write(buffer, 0, read);
                }
            }
            final okhttp3.MediaType type = body.contentType();
            return type == null ? "image/jpeg" : type.type() + "/" + type.subtype();
        } catch (IOException | RuntimeException failed) {
            Log.w(TAG, "photo de l'identité publique : lecture sur le maître impossible (" + failed + ")");
            return null;
        }
    }
}
