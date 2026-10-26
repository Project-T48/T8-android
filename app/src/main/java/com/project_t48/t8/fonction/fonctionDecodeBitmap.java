package com.project_t48.t8.fonction;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

/**
 * Décode une image du téléphone réduite à la taille voulue : seul un échantillon des pixels est lu, une photo
 * de 12 Mpx ne tient pas en mémoire en pleine taille. À appeler hors du fil d'affichage.
 */
public class fonctionDecodeBitmap {
    /**
     * Decode sampled bitmap from resource bitmap.
     *
     * @param resId     the res id
     * @param reqWidth  the req width
     * @param reqHeight the req height
     * @return the bitmap
     */
    public static Bitmap decodeSampledBitmapFromResource(String resId, int reqWidth, int reqHeight) {

        // First decode with inJustDecodeBounds=true to check dimensions
        final BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(resId, options);

        // Calculate inSampleSize
        options.inSampleSize = fonctionModificationInterface.calculateInSampleSize(options, reqWidth, reqHeight);

        // Decode bitmap with inSampleSize set
        options.inJustDecodeBounds = false;

        return BitmapFactory.decodeFile(resId, options);
    }
}
