package com.project_t48.t8.mesh;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Log;
import android.util.LruCache;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * The media of the ephemeral group on this phone (owner, 2026-12-13: « Téléphone à téléphone »): a photo is shrunk and
 * compressed before it leaves, a sound goes as it is when it is short enough; T7 carries them in pieces from phone to
 * phone ({@code meshNetwork.sendMedia}) and keeps them 30 days with their message. Nothing goes through HiF but its
 * relay, when two phones do not reach each other.
 */
public final class MeshMedia {

    /** The cache folder of the sound being played, erased at logout ({@code AccountData.CACHE_FOLDERS}). */
    public static final String PLAYER_DIR = "vigil";
    /** The longest side of a photo sent; {@link #PHOTO_SIDE_LARGE} when the HiF allows 1 MB or more. */
    static final int PHOTO_SIDE = 1280;
    static final int PHOTO_SIDE_LARGE = 1920;
    /** The longest side of a photo in the list. */
    static final int THUMB_SIDE = 480;

    private static final String TAG = "T8Vigil";
    private static final LruCache<String, Bitmap> THUMBS = new LruCache<>(8 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private MeshMedia() {
    }

    /** What a media message says of itself (T7 {@code VigilMedia}): {@code null} when it is no media. */
    record Info(String type, String mime, int size) {

        boolean image() {
            return "image".equals(type);
        }
    }

    @Nullable
    static Info info(@Nullable String body) {
        if (body == null) return null;
        try {
            final JsonObject object = JsonParser.parseString(body).getAsJsonObject();
            return new Info(object.get("type").getAsString(), object.get("mime").getAsString(),
                    object.get("size").getAsInt());
        } catch (RuntimeException unreadable) {
            return null;
        }
    }

    /**
     * A photo of the gallery, shrunk to {@link #PHOTO_SIDE} and compressed in JPEG, lower and lower until it fits in
     * {@code max} bytes, the size this HiF chose (owner, 2026-12-13); {@code null} when it cannot be read or does not
     * fit.
     */
    @Nullable
    static byte[] photo(@NonNull ContentResolver resolver, @NonNull Uri uri, int max) {
        final byte[] original = read(resolver, uri, 40 * 1024 * 1024);
        if (original == null) return null;
        final Bitmap bitmap = decode(original, max >= 1024 * 1024 ? PHOTO_SIDE_LARGE : PHOTO_SIDE);
        if (bitmap == null) return null;
        try {
            for (int quality = 85; quality >= 35; quality -= 10) {
                final ByteArrayOutputStream out = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out);
                if (out.size() <= max) {
                    Log.i(TAG, "photo prête : " + out.size() + " octets (qualité " + quality + ")");
                    return out.toByteArray();
                }
            }
            Log.w(TAG, "photo trop lourde même compressée");
            return null;
        } finally {
            bitmap.recycle();
        }
    }

    /** A sound chosen by the person, as it is: {@code null} when it cannot be read or is over {@code max} bytes. */
    @Nullable
    static byte[] sound(@NonNull ContentResolver resolver, @NonNull Uri uri, int max) {
        return read(resolver, uri, max);
    }

    /** The text of a notification for a media message ({@code null}: no media). */
    @Nullable
    static String noticeText(@NonNull Context context, @Nullable String body) {
        final Info info = info(body);
        if (info == null) return null;
        return context.getString(info.image() ? com.project_t48.t8.R.string.mesh_notice_photo
                : com.project_t48.t8.R.string.mesh_notice_sound);
    }

    /** The format of a sound chosen, {@code audio/…}; {@code audio/mpeg} when the phone does not say. */
    @NonNull
    static String soundMime(@NonNull ContentResolver resolver, @NonNull Uri uri) {
        final String type = resolver.getType(uri);
        return type != null && type.startsWith("audio/") ? type : "audio/mpeg";
    }

    /** The photo of a media message, shrunk for the list and kept in memory. */
    @Nullable
    static Bitmap thumb(@NonNull String key, @NonNull byte[] bytes) {
        final Bitmap kept = THUMBS.get(key);
        if (kept != null) return kept;
        final Bitmap decoded = decode(bytes, THUMB_SIDE);
        if (decoded != null) THUMBS.put(key, decoded);
        return decoded;
    }

    /** The whole photo, for its sheet. */
    @Nullable
    static Bitmap full(@NonNull byte[] bytes) {
        return decode(bytes, PHOTO_SIDE);
    }

    /** Writes a sound in the cache folder for the player; {@code null} when it cannot be written. */
    @Nullable
    static File playable(@NonNull Context context, @NonNull String name, @NonNull byte[] bytes) {
        final File dir = new File(context.getCacheDir(), PLAYER_DIR);
        if (!dir.isDirectory() && !dir.mkdirs()) return null;
        // one sound at a time: the one played before is dropped
        final File[] before = dir.listFiles();
        if (before != null) for (File old : before) if (!old.delete()) Log.w(TAG, "son ancien gardé : " + old.getName());
        final File file = new File(dir, name.replaceAll("[^A-Za-z0-9_-]", "_"));
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(bytes);
            return file;
        } catch (IOException failed) {
            Log.w(TAG, "son illisible : " + failed);
            return null;
        }
    }

    @Nullable
    private static Bitmap decode(@NonNull byte[] bytes, int side) {
        final BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= side) sample *= 2;
        final BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        final Bitmap sampled = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
        if (sampled == null) return null;
        final int longest = Math.max(sampled.getWidth(), sampled.getHeight());
        if (longest <= side) return sampled;
        final float scale = side / (float) longest;
        final Bitmap scaled = Bitmap.createScaledBitmap(sampled, Math.round(sampled.getWidth() * scale),
                Math.round(sampled.getHeight() * scale), true);
        if (scaled != sampled) sampled.recycle();
        return scaled;
    }

    @Nullable
    private static byte[] read(@NonNull ContentResolver resolver, @NonNull Uri uri, int most) {
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) return null;
            final ByteArrayOutputStream out = new ByteArrayOutputStream();
            final byte[] buffer = new byte[16 * 1024];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
                if (out.size() > most) return null;
            }
            return out.toByteArray();
        } catch (IOException | SecurityException unreadable) {
            Log.w(TAG, "média illisible : " + unreadable);
            return null;
        }
    }
}
