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
     * Qualité JPEG plancher de ResizeImage : en dessous, l'image est abîmée et on réduit plutôt ses dimensions.
     */
    private static final int MIN_COMPRESS_QUALITY = 30;
    /**
     * Côté le plus court que ResizeImage accepte de produire en réduisant les dimensions.
     */
    private static final int MIN_SIDE = 320;
    /**
     * Nombre de pixels décodés au plus par ResizeImage (16 Mpx = 64 Mo en ARGB_8888).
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

        // Le volume externe se nomme depuis Android 10, le niveau minimal de T8 : l'ancienne branche
        // visait INTERNAL_CONTENT_URI, le stockage interne du système, et la galerie affichait les
        // images de l'appareil, jamais celles de l'utilisateur.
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
                // une image en attente ou à la corbeille n'a pas de chemin : sans ce saut, toute la galerie tombait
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
     * Les vidéos de la galerie, avec leur durée.
     *
     * <p>Cette méthode ouvrait un {@code MediaPlayer} par vidéo pour en lire la durée, sur le fil
     * d'affichage, et attendait chaque ouverture. Quatre défauts en découlaient :
     *
     * <ul>
     *   <li>la durée transitait par un champ {@code static} partagé, écrasé par l'itération
     *       suivante avant d'être lue ;</li>
     *   <li>chaque modèle était ajouté à la liste depuis un thread lancé sans être attendu : la
     *       méthode rendait donc une liste encore en train de se remplir, souvent vide ;</li>
     *   <li>{@code task.get()} attendait le fil d'affichage — appelée depuis ce fil, la méthode s'y
     *       bloquait définitivement ;</li>
     *   <li>le curseur restait ouvert si une exception survenait.</li>
     * </ul>
     *
     * <p>MediaStore publie déjà la durée : la lire coûte une colonne de plus, là où ouvrir un
     * lecteur coûtait un décodage par fichier.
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
                // la durée est en millisecondes ; le reste de l'application la veut en minutes, arrondies vers le haut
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
     * Time reported int.
     *
     * @return the int
     */
    public static int timeReported(@Nullable modelReportedUser reportedUser) {
        int nbReport = 0;
        if (reportedUser != null) nbReport = Math.round(reportedUser.getNumberReport());

        switch (nbReport) {
            case 0:
                return 0;
            case 1:
                return 24;
            case 2:
                return 72;
            case 3:
                return 168;
            default:
                return -1;
        }

    }

    /**
     * Check report user actual boolean.
     *
     * @param context      the context
     * @param displayAlert the display alert
     * @return the boolean
     */
    public static boolean checkReportUserActual(@NonNull Context context, @Nullable modelReportedUser modelReportedUser, boolean displayAlert) {
        boolean verif = false;
        // on verifie que l'user n'est pas éte signaler d'apres le schema suivant
        // 1 signalement = 24 heure  d'expulsion  : 86400000 milliseconds
        // 2 signalement = 72 heure  d'expulsion : 259200000 milliseconds
        // 3 signalement = 168 heures (1 semaine)  d'expulsion :604800000 milliseconds
        // 4 signalement = expulsion definitive
        String messageValue = null;
        int nbReport = 0;
        if (modelReportedUser != null) nbReport = Math.round(modelReportedUser.getNumberReport());
        long currentDate = System.currentTimeMillis();
        final StringSource texts = StringSource.of(context);
        if (nbReport > 0) {
            long lastDateReport = modelReportedUser.getLastDateReport();

            if (nbReport == 1 && currentDate < lastDateReport + 86400000 || (nbReport == 2 && currentDate < lastDateReport + 259200000)) {

                final long hoursLeft = ((lastDateReport + (nbReport == 1 ? 86400000L : 259200000L)) - currentDate) / 3600000;
                messageValue = ReportedText.ban(texts, nbReport, hoursLeft);
                if (displayAlert) {
                    String finalMessageValue = messageValue;
                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        SafeDialog.show(new fonctionT8Dialog(context).popupInfo(context.getString(R.string.reported_title), finalMessageValue, false));

                    });
                }
                verif = true;

            } else if (nbReport == 3 && currentDate < lastDateReport + 604800000) {
                final long hoursLeft = ((lastDateReport + 604800000L) - currentDate) / 3600000;
                messageValue = ReportedText.ban(texts, nbReport, hoursLeft);
                if (displayAlert) {
                    String finalMessageValue1 = messageValue;
                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        SafeDialog.show(new fonctionT8Dialog(context).popupInfo(context.getString(R.string.reported_title), finalMessageValue1, false));

                    });
                }
                verif = true;

            } else if (nbReport >= 4) {
                messageValue = ReportedText.ban(texts, nbReport, 0);
                if (displayAlert) {
                    String finalMessageValue2 = messageValue;
                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        SafeDialog.show(new fonctionT8Dialog(context).popupInfo(context.getString(R.string.reported_title), finalMessageValue2, false));

                    });
                }
                verif = true;
            }
        }
        return verif;
    }

    /**
     * Resize image file.
     *
     * <p>L'image est lue à taille réduite, puis recompressée en JPEG par paliers de qualité jusqu'à
     * passer sous la limite ; si la qualité plancher ne suffit pas, les dimensions sont réduites à
     * leur tour. Le fichier écrit est celui du dernier essai, pas une recompression à part.
     *
     * <p>Si l'image ne peut pas être lue ou écrite, c'est le fichier d'origine qui est rendu : l'appelant
     * garde ainsi un chemin utilisable.
     *
     * @param context  the context
     * @param filePath the file path
     * @param fileName le nom du fichier créé dans le cache, sous-dossier compris ; le dossier est créé au besoin
     * @param MaxSize  the max size, en kilo-octets
     * @return the file
     */
    @NonNull
    public File ResizeImage(@NonNull Context context, String filePath, String fileName, int MaxSize) {
        final File source = new File(filePath);
        final long maxBytes = Math.max(0, MaxSize) * 1024L; // max final file size in bytes

        // First decode with inJustDecodeBounds=true to check dimensions of image : rien n'est chargé en mémoire
        final BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(filePath, options);
        if (options.outWidth <= 0 || options.outHeight <= 0) return source;

        // Calculate inSampleSize(First we are going to resize the image to half its size, in order to not have a big but very low quality image.
        //resizing the image will already reduce the file size, but after resizing we will check the file size and start to compress image
        int sampleSize = Math.max(1, fonctionModificationInterface.calculateInSampleSize(options,
                Math.max(1, options.outWidth / 2), Math.max(1, options.outHeight / 2)));
        // une très grande image reste lourde même à moitié : on borne le nombre de pixels décodés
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
                if (bmpPic == null) break; // fichier illisible : inutile de réessayer
            } catch (OutOfMemoryError e) {
                sampleSize *= 2;
            }
        }
        if (bmpPic == null) return source;

        // Le décodage n'applique pas l'orientation EXIF et le JPEG réécrit ne la recopie pas : une photo
        // prise en portrait (stockée en paysage + balise) repartait couchée. Les pixels sont donc remis
        // droits ici. Un fond blanc remplace la transparence, que le JPEG rendrait noire.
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

                // la qualité plancher ne suffit pas : on réduit les dimensions et on repart d'une qualité correcte
                final int width = bmpPic.getWidth() * 3 / 4;
                final int height = bmpPic.getHeight() * 3 / 4;
                if (width < MIN_SIDE || height < MIN_SIDE) break; // on ne descend pas plus bas : c'est le mieux possible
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
            // un fichier à moitié écrit ne doit pas partir : on le retire et on garde l'original
            //noinspection ResultOfMethodCallIgnored
            tempFile.delete();
            return source;
        }

        return tempFile;
    }

    /**
     * L'aperçu d'une photo JPEG tenue en mémoire : décodée à la taille de l'écran et remise droite selon son EXIF.
     *
     * <p>L'aperçu de la caméra décodait la photo en pleine résolution puis la tournait toujours d'un quart de
     * tour. Une photo de 50 Mpx (200 Mo une fois décodée) faisait tomber l'application, et une photo prise en
     * paysage ou par la caméra frontale (capteur à 270°) s'affichait de travers.
     *
     * @param maxSide le plus grand côté voulu, en pixels
     * @return {@code null} si l'image est illisible ou trop lourde pour la mémoire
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
                // sans balise lisible, l'image reste comme elle a été enregistrée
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
     * La plus grande puissance de deux qui garde le plus grand côté décodé au moins égal à {@code maxSide}.
     */
    static int previewSampleSize(int width, int height, int maxSide) {
        final int longest = Math.max(width, height);
        final int wanted = Math.max(1, maxSide);
        int sample = 1;
        while (longest / (sample * 2) >= wanted) sample *= 2;
        return sample;
    }

    /**
     * La transformation qui remet droite une image selon sa balise EXIF d'orientation.
     *
     * @return {@code null} si l'image est déjà droite ou si la balise est illisible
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
     * La transformation d'une valeur d'orientation EXIF.
     *
     * @return {@code null} si l'image est déjà droite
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
     * Applique la transformation, et pose l'image sur un fond blanc si elle est transparente.
     *
     * @return l'image reçue si rien n'est à changer, sinon une nouvelle image (la reçue n'est pas libérée)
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
