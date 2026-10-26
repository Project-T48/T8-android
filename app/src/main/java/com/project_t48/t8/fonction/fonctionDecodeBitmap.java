package com.project_t48.t8.fonction;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterPicker;


/**
 * The type Fonction decode bitmap.
 */
public class fonctionDecodeBitmap {
    /**
     * The Context.
     */
    private final Context context;
    /**
     * The Bitmap.
     */
    private Bitmap Bitmap;

    /**
     * Instantiates a new Fonction decode bitmap.
     *
     * @param context the context
     */
    public fonctionDecodeBitmap(Context context) {
        this.context = context;
    }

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

    /**
     * Load bitmap for picker.
     *
     * <p>Appelée depuis un fil d'arrière-plan (la liste du sélecteur lance déjà le sien) : elle ne lance
     * plus un fil de plus, et l'image de secours se pose sur le fil d'affichage — elle se posait depuis
     * le fil de décodage.
     *
     * @param resId     the res id
     * @param imageView the image view
     * @param selected  the selected
     */
    public void loadBitmapForPicker(String resId, @NonNull ImageView imageView, @NonNull adapterPicker.selected selected) {
        try {
            selected.setBitmap(resId);
            Bitmap bitmap = decodeSampledBitmapFromResource(selected.getBitmap(), 100, 100);
            fonctionCallHandlerSecure.runOnUiThread(() ->
                    imageView.setImageBitmap(bitmap));
        } catch (Exception e) {
            fonctionCallHandlerSecure.runOnUiThread(() ->
                    imageView.setImageDrawable(context.getResources().getDrawable(R.drawable.bug_t8_black_192x192, null)));
        }
    }

}
