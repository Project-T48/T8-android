package com.project_t48.t8.chat;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.PopupWindow;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterInternalItemMessage;
import com.project_t48.t8.fonction.fonctionCommonDownloadBitmap;
import com.project_t48.t8.model.modelMediaContentRead;

/**
 * L'aperçu d'une image d'un message, en fenêtre au centre de l'écran.
 *
 * <p>La ligne du message prévient cette classe au toucher d'une image ({@link adapterInternalItemMessage.inflaterContentMedia}).
 * L'aperçu s'ouvre tout de suite, l'image s'y pose à son arrivée : elle est posée dans la vue (et non en
 * fond, où elle serait étirée) et décodée à la taille de la vue, pas à celle de la photo.
 */
public final class MediaPreviewPopup implements adapterInternalItemMessage.inflaterContentMedia {

    /**
     * Le côté de l'image de l'aperçu, en dp : celui de {@code popup_chat_media_content}.
     */
    private static final int PREVIEW_DP = 250;

    @Nullable
    private Context context;
    /**
     * Le dernier aperçu ouvert, pour le fermer avec le chat.
     */
    @Nullable
    private PopupWindow popup;

    public MediaPreviewPopup(@NonNull Context context) {
        this.context = context;
    }

    /**
     * Ferme l'aperçu s'il est ouvert et rend le contexte : une fenêtre ne survit pas à la bulle qui la
     * porte.
     */
    public void release() {
        final PopupWindow open = popup;
        popup = null;
        context = null;
        if (open != null && open.isShowing()) open.dismiss();
    }

    @Override
    public void InterfaceInflaterContentMedia(@NonNull modelMediaContentRead mediaContentRead, View parent) {
        final Context ctx = context;
        if (ctx == null) return;

        //instantiate the popup.xml layout file
        final View customView = LayoutInflater.from(ctx).inflate(R.layout.popup_chat_media_content, null);
        final PopupWindow popupWindow = new PopupWindow(customView, WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        popupWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popupWindow.setOutsideTouchable(true);
        popupWindow.setFocusable(true);

        final ImageView imageViewMediaContent = customView.findViewById(R.id.detail_media_content_image);
        popupWindow.showAtLocation(parent, Gravity.CENTER, 0, 0);
        popup = popupWindow;

        // l'aperçu s'ouvre tout de suite, l'image s'y pose à son arrivée ; elle est décodée à la taille
        // de la vue (250 dp), pas à celle de la photo
        final Context appContext = ctx.getApplicationContext();
        final int side = Math.round(PREVIEW_DP * ctx.getResources().getDisplayMetrics().density);
        new fonctionCommonDownloadBitmap(ctx, ctx.getString(R.string.url_first_contact))
                .setBackgroundGlide(mediaContentRead.getUrl())
                .override(side, side)
                .into(imageViewMediaContent);
        // fermé avant l'arrivée de l'image, l'aperçu n'attend plus rien
        popupWindow.setOnDismissListener(() -> Glide.with(appContext).clear(imageViewMediaContent));
    }
}
