package com.project_t48.t8.fonction;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

/**
 * Decodes an image of the phone reduced to the wanted size: only a sample of the pixels is read, a 12 Mpx photo does
 * not fit in memory at full size. To be called off the display thread.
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
