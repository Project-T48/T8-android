package com.project_t48.t8.instances;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * A photo or a video chosen for another instance (HiF DISCUSSION.md phase 4): its name, and a copy in the cache that
 * the upload reads and deletes afterwards.
 */
public final class InstanceFiles {

    /** Erased at logout with the account's other cache folders ({@code AccountData.CACHE_FOLDERS}). */
    public static final String DIR = "instance_upload";

    private InstanceFiles() {
    }

    /** The name the picker gives, with an extension taken from its type when it has none. */
    @WorkerThread
    @NonNull
    static String nameOf(@NonNull Context context, @NonNull Uri uri) {
        String name = null;
        try (Cursor cursor = context.getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) name = cursor.getString(0);
        } catch (RuntimeException ignored) {
            // no name: one is made below
        }
        if (name == null || name.isBlank()) name = "media_" + System.currentTimeMillis();
        if (InstanceUpload.extensionOf(name).isEmpty()) {
            final String type = context.getContentResolver().getType(uri);
            final String extension = type == null ? null : MimeTypeMap.getSingleton().getExtensionFromMimeType(type);
            if (extension != null) name = name + "." + extension;
        }
        return name;
    }

    /** A copy of the chosen file in the cache; {@code null} when it cannot be read. */
    @WorkerThread
    @Nullable
    static File copy(@NonNull Context context, @NonNull Uri uri, @NonNull String name) {
        final File dir = new File(context.getCacheDir(), DIR);
        if (!dir.isDirectory() && !dir.mkdirs()) return null;
        final File target = new File(dir, System.currentTimeMillis() + "_" + Math.abs(name.hashCode()));
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(target)) {
            if (in == null) return null;
            final byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
            return target;
        } catch (IOException | SecurityException e) {
            if (!target.delete()) target.deleteOnExit();
            return null;
        }
    }
}
