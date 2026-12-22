package com.project_t48.t8.fonction;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.exifinterface.media.ExifInterface;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelReportedUser;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;

/**
 * The type Fonction user.
 */
public class fonctionUser {

    /**
     * ResizeImage's floor JPEG quality: below it, the image is damaged and its dimensions are reduced instead.
     */
    private static final int MIN_COMPRESS_QUALITY = 30;
    /**
     * The shortest side ResizeImage accepts to produce when reducing the dimensions.
     */
    private static final int MIN_SIDE = 320;
    /**
     * Maximum number of pixels decoded by ResizeImage (16 Mpx = 64 MB in ARGB_8888).
     */
    private static final long MAX_DECODED_PIXELS = 16_000_000L;

    /**
     * Read image array list.
     *
     * @param context the activity
     * @return the array list
     */
    @NonNull
    static ArrayList<modelMedia> readImage(@NonNull Context context) {
        ArrayList<modelMedia> arrayList = new ArrayList<>();

        // The external volume has had a name since Android 10, T8's minimum level: the old branch aimed at
        // INTERNAL_CONTENT_URI, the system's internal storage, and the gallery displayed the device's images, never
        // the user's.
        final Uri collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL);

        String[] projection = new String[]{
                MediaStore.Images.Media.DATA,
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.SIZE
        };
        String sortOrder = MediaStore.Images.Media.DISPLAY_NAME + " ASC";
        try (
                Cursor cursor = context.getContentResolver().query(
                        collection,
                        projection,
                        null,
                        null,
                        sortOrder)) {
            if (cursor == null) return arrayList;

            while (cursor.moveToNext()) {
                String path = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA));
                // a pending or trashed image has no path: without this skip, the whole gallery failed
                if (path == null) continue;
                long size = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE));
                String extension = path.substring(path.lastIndexOf(".") + 1);
                String name = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME));
                modelMedia mediaSelectedBrut = new modelMedia();
                mediaSelectedBrut.setMediaType(enumRefMedia.simpleImage);
                mediaSelectedBrut.setSize(fonctionCompilCircleRule.imageSizeMegabytes(size));
                mediaSelectedBrut.setName(name);
                mediaSelectedBrut.setPath(path);
                mediaSelectedBrut.setExtension(extension);
                arrayList.add(mediaSelectedBrut);
            }
        }
        return arrayList;
    }

    /**
     * The gallery's videos, with their duration.
     *
     * <p>This method opened one {@code MediaPlayer} per video to read its duration, on the display thread, and waited
     * for each opening. Four defects followed:
     *
     * <ul>
     *   <li>the duration went through a shared {@code static} field, overwritten by the next iteration
     *       before being read;</li>
     *   <li>each model was added to the list from a thread started without being waited for: the method
     *       therefore returned a list still filling up, often empty;</li>
     *   <li>{@code task.get()} waited for the display thread — called from that thread, the method
     *       blocked there for good;</li>
     *   <li>the cursor stayed open if an exception occurred.</li>
     * </ul>
     *
     * <p>MediaStore already publishes the duration: reading it costs one more column, where opening a player cost one
     * decoding per file.
     */
    @NonNull
    static ArrayList<modelMedia> readVideo(@NonNull Context activity) {
        final ArrayList<modelMedia> arrayList = new ArrayList<>();
        final String[] projection = {
                MediaStore.Video.Media.DATA,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DURATION
        };

        try (Cursor cursor = activity.getContentResolver().query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI, projection, null, null, null)) {

            if (cursor == null) return arrayList;

            final int pathColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA);
            final int nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME);
            final int durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION);

            while (cursor.moveToNext()) {
                final String path = cursor.getString(pathColumn);
                if (path == null) continue;

                final modelMedia mediaSelectedBrut = new modelMedia();
                mediaSelectedBrut.setMediaType(enumRefMedia.simpleVideo);
                // the duration is in milliseconds; the rest of the application wants it in minutes, rounded up
                mediaSelectedBrut.setSize(fonctionCompilCircleRule.videoDurationMinutes(cursor.getLong(durationColumn)));
                mediaSelectedBrut.setName(cursor.getString(nameColumn));
                mediaSelectedBrut.setPath(path);
                mediaSelectedBrut.setExtension(path.substring(path.lastIndexOf(".") + 1));
                arrayList.add(mediaSelectedBrut);
            }
        }
        return arrayList;
    }

    /**
     * Is the account in the thirteenth circle now? HiF decides it (HiF APRES-TESTS.md §11: account reports weighted by
     * their author's circle, 24 h, 72 h, a week, then for good) and T8 only says it, with the time left. T8 computed it
     * from a rounded count, which since the weighted scores banished for 72 h after a single report.
     *
     * @param displayAlert show the explanation in a dialog
     */
    public static boolean checkReportUserActual(@NonNull Context context, @Nullable modelReportedUser report, boolean displayAlert) {
        final long now = System.currentTimeMillis();
        if (report == null || !report.isBannedAt(now)) return false;
        if (displayAlert) {
            final String message = ReportedText.banned(StringSource.of(context), report.getBanLevel(),
                    report.getBannedUntil(), now);
            fonctionCallHandlerSecure.runOnUiThread(() -> SafeDialog.show(new fonctionT8Dialog(context)
                    .popupInfo(context.getString(R.string.reported_title), message, false)));
        }
        return true;
    }

    /**
     * Resize image file.
     *
     * <p>The image is read at a reduced size, then recompressed as JPEG in quality steps until it falls below the
     * limit; if the floor quality is not enough, the dimensions are reduced in turn. The file written is that of the
     * last attempt, not a separate recompression.
     *
     * <p>If the image cannot be read or written, the original file is returned: the caller thus keeps a usable path.
     *
     * @param context  the context
     * @param filePath the file path
     * @param fileName the name of the file created in the cache, subfolder included; the folder is created if needed
     * @param MaxSize  the max size, in kilobytes
     * @return the file
     */
    @NonNull
    public File ResizeImage(@NonNull Context context, String filePath, String fileName, int MaxSize) {
        final File source = new File(filePath);
        final long maxBytes = Math.max(0, MaxSize) * 1024L; // max final file size in bytes

        // First decode with inJustDecodeBounds=true to check dimensions of image: nothing is loaded in memory
        final BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(filePath, options);
        if (options.outWidth <= 0 || options.outHeight <= 0) return source;

        // Calculate inSampleSize(First we are going to resize the image to half its size, in order to not have a big but very low quality image.
        //resizing the image will already reduce the file size, but after resizing we will check the file size and start to compress image
        int sampleSize = Math.max(1, fonctionModificationInterface.calculateInSampleSize(options,
                Math.max(1, options.outWidth / 2), Math.max(1, options.outHeight / 2)));
        // a very large image stays heavy even halved: the number of decoded pixels is bounded
        while ((long) (options.outWidth / sampleSize) * (options.outHeight / sampleSize) > MAX_DECODED_PIXELS) {
            sampleSize *= 2;
        }

        // Decode bitmap with inSampleSize set
        options.inJustDecodeBounds = false;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;

        Bitmap bmpPic = null;
        for (int attempt = 0; attempt < 4 && bmpPic == null; attempt++) {
            try {
                options.inSampleSize = sampleSize;
                bmpPic = BitmapFactory.decodeFile(filePath, options);
                if (bmpPic == null) break; // unreadable file: no use trying again
            } catch (OutOfMemoryError e) {
                sampleSize *= 2;
            }
        }
        if (bmpPic == null) return source;

        // Decoding does not apply the EXIF orientation and the rewritten JPEG does not copy it: a photo taken in
        // portrait (stored as landscape + tag) left lying on its side. The pixels are therefore set upright here. A
        // white background replaces transparency, which JPEG would make black.
        try {
            final Bitmap upright = uprightOnWhite(bmpPic, exifMatrix(filePath));
            if (upright != bmpPic) {
                bmpPic.recycle();
                bmpPic = upright;
            }
        } catch (OutOfMemoryError e) {
            bmpPic.recycle();
            return source;
        }

        int compressQuality = 100; // quality decreasing by 5 every loop.
        byte[] bmpPicByteArray;
        try {
            while (true) {
                final ByteArrayOutputStream bmpStream = new ByteArrayOutputStream();
                Log.d("compressBitmap", "Quality: " + compressQuality);
                bmpPic.compress(Bitmap.CompressFormat.JPEG, compressQuality, bmpStream);
                bmpPicByteArray = bmpStream.toByteArray();
                Log.d("compressBitmap", "Size: " + bmpPicByteArray.length + " bytes, max " + maxBytes);

                if (bmpPicByteArray.length < maxBytes) break;

                if (compressQuality > MIN_COMPRESS_QUALITY) {
                    compressQuality = Math.max(MIN_COMPRESS_QUALITY, compressQuality - 5);
                    continue;
                }

                // the floor quality is not enough: the dimensions are reduced and it starts again from a decent
                // quality
                final int width = bmpPic.getWidth() * 3 / 4;
                final int height = bmpPic.getHeight() * 3 / 4;
                if (width < MIN_SIDE || height < MIN_SIDE) break; // no going any lower: this is the best possible
                final Bitmap smaller = Bitmap.createScaledBitmap(bmpPic, width, height, true);
                if (smaller != bmpPic) bmpPic.recycle();
                bmpPic = smaller;
                compressQuality = 70;
            }
        } catch (OutOfMemoryError e) {
            return source;
        } finally {
            bmpPic.recycle();
        }

        final File tempFile = new File(context.getCacheDir(), fileName);
        final File parent = tempFile.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) return source;

        try (FileOutputStream bmpFile = new FileOutputStream(tempFile)) {
            bmpFile.write(bmpPicByteArray);
            bmpFile.flush();
        } catch (IOException e) {
            // a half-written file must not be sent: it is removed and the original is kept
            // noinspection ResultOfMethodCallIgnored
            tempFile.delete();
            return source;
        }

        return tempFile;
    }

    /**
     * The preview of a JPEG photo held in memory: decoded at the screen's size and set upright according to its EXIF.
     *
     * <p>The camera's preview decoded the photo at full resolution then always rotated it by a quarter turn. A 50 Mpx
     * photo (200 MB once decoded) crashed the application, and a photo taken in landscape or with the front camera
     * (sensor at 270°) was displayed the wrong way round.
     *
     * @param maxSide the largest side wanted, in pixels
     * @return {@code null} if the image is unreadable or too heavy for memory
     */
    @Nullable
    public static Bitmap previewOf(@NonNull byte[] jpeg, int maxSide) {
        final BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, options);
        if (options.outWidth <= 0 || options.outHeight <= 0) return null;

        options.inJustDecodeBounds = false;
        options.inSampleSize = previewSampleSize(options.outWidth, options.outHeight, maxSide);
        try {
            final Bitmap decoded = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, options);
            if (decoded == null) return null;
            int orientation = ExifInterface.ORIENTATION_NORMAL;
            try {
                orientation = new ExifInterface(new java.io.ByteArrayInputStream(jpeg)).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            } catch (IOException | RuntimeException ignored) {
                // without a readable tag, the image stays as it was recorded
            }
            final Matrix matrix = orientationMatrix(orientation);
            if (matrix == null) return decoded;
            final Bitmap upright = Bitmap.createBitmap(decoded, 0, 0, decoded.getWidth(), decoded.getHeight(), matrix, true);
            if (upright != decoded) decoded.recycle();
            return upright;
        } catch (OutOfMemoryError e) {
            return null;
        }
    }

    /**
     * The largest power of two that keeps the largest decoded side at least equal to {@code maxSide}.
     */
    static int previewSampleSize(int width, int height, int maxSide) {
        final int longest = Math.max(width, height);
        final int wanted = Math.max(1, maxSide);
        int sample = 1;
        while (longest / (sample * 2) >= wanted) sample *= 2;
        return sample;
    }

    /**
     * The transformation that sets an image upright according to its EXIF orientation tag.
     *
     * @return {@code null} if the image is already upright or if the tag is unreadable
     */
    @Nullable
    private static Matrix exifMatrix(@NonNull String filePath) {
        final int orientation;
        try {
            orientation = new ExifInterface(filePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (IOException | RuntimeException e) {
            return null;
        }
        return orientationMatrix(orientation);
    }

    /**
     * The transformation for an EXIF orientation value.
     *
     * @return {@code null} if the image is already upright
     */
    @Nullable
    private static Matrix orientationMatrix(int orientation) {
        final Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90);
            case ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180);
            case ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270);
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1, 1);
            case ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1, -1);
            case ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90);
                matrix.postScale(-1, 1);
            }
            case ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270);
                matrix.postScale(-1, 1);
            }
            default -> {
                return null;
            }
        }
        return matrix;
    }

    /**
     * Applies the transformation, and sets the image on a white background if it is transparent.
     *
     * @return the image received if nothing is to be changed, otherwise a new image (the one received is not
     *         released)
     */
    @NonNull
    private static Bitmap uprightOnWhite(@NonNull Bitmap bitmap, @Nullable Matrix matrix) {
        Bitmap result = bitmap;
        if (matrix != null) {
            result = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        }
        if (result.hasAlpha()) {
            final Bitmap flat = Bitmap.createBitmap(result.getWidth(), result.getHeight(), Bitmap.Config.ARGB_8888);
            final Canvas canvas = new Canvas(flat);
            canvas.drawColor(Color.WHITE);
            canvas.drawBitmap(result, 0, 0, null);
            if (result != bitmap) result.recycle();
            result = flat;
        }
        return result;
    }

}
