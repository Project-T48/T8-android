package com.project_t48.t8.fonction;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.Log;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelReportedUser;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Timestamp;
import java.util.ArrayList;

/**
 * The type Fonction user.
 */
public class fonctionUser {

    /**
     * The Bmp file.
     */
    private FileOutputStream bmpFile;

    /**
     * Read image array list.
     *
     * @param context the activity
     * @return the array list
     */
    @NonNull
    static ArrayList<modelMedia> readImage(@NonNull Context context) {
        ArrayList<modelMedia> arrayList = new ArrayList<>();

        // La branche inférieure visait INTERNAL_CONTENT_URI, qui est le stockage interne du
        // système : sous Android 10 la galerie affichait donc les images de l'appareil, jamais
        // celles de l'utilisateur. Les deux volumes ne se distinguent que par leur nom d'accès.
        final Uri collection = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                ? MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                : MediaStore.Images.Media.EXTERNAL_CONTENT_URI;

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
                long size = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE));
                String extension = path.substring(path.lastIndexOf(".") + 1);
                String name = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME));
                modelMedia mediaSelectedBrut = new modelMedia();
                mediaSelectedBrut.setMediaType(enumRefMedia.simpleImage);
                mediaSelectedBrut.setSize(size / (1024 * 1024));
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
                // la durée est en millisecondes ; le reste de l'application la veut en minutes
                mediaSelectedBrut.setSize(cursor.getLong(durationColumn) / 60000);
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
        // 2 signalement = 72 heure  d'expulsion : 169200000 milliseconds
        // 3 signalement = 168 heures (1 semaine)  d'expulsion :604800000 milliseconds
        // 4 signalement = expulsion definitive
        String messageValue = null;
        int nbReport = 0;
        if (modelReportedUser != null) nbReport = Math.round(modelReportedUser.getNumberReport());
        long currentDate = new Timestamp(System.currentTimeMillis()).getTime();
        String resteDate;
        if (nbReport > 0) {
            long lastDateReport = modelReportedUser.getLastDateReport();

            if (nbReport == 1 && currentDate < lastDateReport + 86400000 || (nbReport == 2 && currentDate < lastDateReport + 169200000)) {

                if (nbReport == 1) {
                    resteDate = String.valueOf(((lastDateReport + 86400000) - currentDate) / 3600000);
                } else {
                    resteDate = String.valueOf(((lastDateReport + 169200000) - currentDate) / 3600000);
                }
                if (resteDate.equals("0")) {
                    resteDate = "moins d'une";
                }
                messageValue = context.getResources().getStringArray(R.array.value_reported)[1] + "\n"
                        + context.getResources().getStringArray(R.array.value_reported)[2] + " " + nbReport + " "
                        + context.getResources().getStringArray(R.array.value_reported)[3] + "\n " +
                        context.getResources().getStringArray(R.array.value_reported)[5] + " " + resteDate + " " +
                        context.getResources().getStringArray(R.array.value_reported)[4];
                if (displayAlert) {
                    String finalMessageValue = messageValue;
                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        new fonctionT8Dialog(context).popupInfo(context.getResources().getStringArray(R.array.value_reported)[0], finalMessageValue, false).show();

                    });
                }
                verif = true;

            } else if (nbReport == 3 && currentDate < lastDateReport + 604800000) {
                resteDate = String.valueOf(((lastDateReport + 604800000) - currentDate) / 3600000);
                if (resteDate.equals("0")) {
                    resteDate = "moins d'une";
                }
                messageValue = context.getResources().getStringArray(R.array.value_reported)[1] + "\n"
                        + context.getResources().getStringArray(R.array.value_reported)[2] + " " + nbReport + " "
                        + context.getResources().getStringArray(R.array.value_reported)[3] + "\n " +
                        context.getResources().getStringArray(R.array.value_reported)[6] + " " + resteDate + " "
                        + context.getResources().getStringArray(R.array.value_reported)[4];
                if (displayAlert) {
                    String finalMessageValue1 = messageValue;
                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        new fonctionT8Dialog(context).popupInfo(context.getResources().getStringArray(R.array.value_reported)[0], finalMessageValue1, false).show();

                    });
                }
                verif = true;

            } else if (nbReport >= 4) {
                messageValue = context.getResources().getStringArray(R.array.value_reported)[1] + "\n" +
                        context.getResources().getStringArray(R.array.value_reported)[7];
                if (displayAlert) {
                    String finalMessageValue2 = messageValue;
                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        new fonctionT8Dialog(context).popupInfo(context.getResources().getStringArray(R.array.value_reported)[0], finalMessageValue2, false).show();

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
     * @param context  the context
     * @param filePath the file path
     * @param fileName the file name
     * @param MaxSize  the max size
     * @return the file
     */
    @NonNull
    public File ResizeImage(@NonNull Context context, String filePath, String fileName, int MaxSize) {
        final int MAX_IMAGE_SIZE = MaxSize * 1024; // max final file size in kilobytes

        // First decode with inJustDecodeBounds=true to check dimensions of image
        final BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        Bitmap bmpPic = BitmapFactory.decodeFile(filePath);

        // Calculate inSampleSize(First we are going to resize the image to 800x800 image, in order to not have a big but very low quality image.
        //resizing the image will already reduce the file size, but after resizing we will check the file size and start to compress image
        options.inSampleSize = fonctionModificationInterface.calculateInSampleSize(options, bmpPic.getWidth() / 2, bmpPic.getHeight() / 2);
        // Decode bitmap with inSampleSize set
        options.inJustDecodeBounds = false;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;

        bmpPic = BitmapFactory.decodeFile(filePath, options);

        int compressQuality = 100; // quality decreasing by 5 every loop.
        int streamLength;
        do {
            ByteArrayOutputStream bmpStream = new ByteArrayOutputStream();
            Log.d("compressBitmap", "Quality: " + compressQuality);
            bmpPic.compress(Bitmap.CompressFormat.JPEG, compressQuality, bmpStream);
            byte[] bmpPicByteArray = bmpStream.toByteArray();
            streamLength = bmpPicByteArray.length;
            compressQuality -= 2;
            Log.d("compressBitmap", "Size: " + streamLength + " kb" + MAX_IMAGE_SIZE);
        } while (streamLength >= MAX_IMAGE_SIZE);
        File dir = new File(context.getCacheDir().getPath());
        File tempFile = new File(dir + File.separator + fileName);
        try {
            bmpFile = new FileOutputStream(tempFile);
            if (!tempFile.exists()) {
                tempFile.mkdir();
                tempFile.createNewFile();
            }
            bmpPic.compress(Bitmap.CompressFormat.JPEG, 5, bmpFile);
            bmpFile.flush();
        } catch (IOException ignored) {
            if (bmpFile != null) {
                try {
                    bmpFile.close();
                } catch (IOException ignored1) {
                }
            }
        } finally {
            if (bmpFile != null) {
                try {
                    bmpFile.close();
                } catch (IOException ignored) {
                }
            }
        }

        return tempFile;
    }

    /**
     * User permissions.
     *
     * @param activity               the activity
     * @param context2               the context 2
     * @param activityResultLauncher the activity result launcher
     */
    public void UserPermissions(@NonNull AppCompatActivity activity, @NonNull Context context2, @NonNull ActivityResultLauncher<Intent> activityResultLauncher) {
        final ArrayList<String> permissions = new ArrayList<>();
        permissions.add(Manifest.permission.CAMERA);
        permissions.add(Manifest.permission.RECORD_AUDIO);

        // L'accès aux médias a changé de nom avec Android 13. Les trois READ_MEDIA_* étaient
        // demandées à tout le monde : sur Android 8 à 12 elles n'existent pas, la demande n'y
        // accordait donc rien et READ_EXTERNAL_STORAGE, la seule qui aurait marché, n'était jamais
        // réclamée — la galerie restait vide sans que rien ne le signale.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.READ_MEDIA_IMAGES);
            permissions.add(Manifest.permission.READ_MEDIA_VIDEO);
            permissions.add(Manifest.permission.READ_MEDIA_AUDIO);
            permissions.add(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE);
        }

        final ArrayList<String> missing = new ArrayList<>();
        for (String permission : permissions) {
            if (ContextCompat.checkSelfPermission(context2, permission) != PackageManager.PERMISSION_GRANTED) {
                missing.add(permission);
            }
        }
        // ne redemander que ce qui manque : réclamer une permission déjà accordée rouvre une
        // fenêtre système pour rien
        if (!missing.isEmpty()) {
            activity.requestPermissions(missing.toArray(new String[0]), 1);
        }

        if (!Settings.canDrawOverlays(context2)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + activity.getPackageName()));
            fonctionCallHandlerSecure.runOnUiThread(() -> activityResultLauncher.launch(intent));
        }
    }
}
