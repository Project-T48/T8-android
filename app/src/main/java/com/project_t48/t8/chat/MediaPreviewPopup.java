package com.project_t48.t8.chat;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterInternalItemMessage;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.media.MediaImage;
import com.project_t48.t8.model.modelMediaContentRead;

/**
 * L'aperçu d'une image d'un message, en fenêtre à vague (UI v2 part 5, owner 2026-12-01: « Fenêtre à vague »): the
 * image at the width of the window, its height bounded, then « Fermer ». From the bubble the window is an overlay.
 *
 * <p>La ligne du message prévient cette classe au toucher d'une image ({@link adapterInternalItemMessage.inflaterContentMedia}).
 * L'aperçu s'ouvre tout de suite, l'image s'y pose à son arrivée : elle est posée dans la vue (et non en
 * fond, où elle serait étirée) et décodée à la taille de la fenêtre, pas à celle de la photo.
 */
public final class MediaPreviewPopup implements adapterInternalItemMessage.inflaterContentMedia {

    @Nullable
    private Context context;
    /**
     * Le dernier aperçu ouvert, pour le fermer avec le chat.
     */
    @Nullable
    private AlertDialog window;

    public MediaPreviewPopup(@NonNull Context context) {
        this.context = context;
    }

    /**
     * Ferme l'aperçu s'il est ouvert et rend le contexte : une fenêtre ne survit pas à la bulle qui la
     * porte.
     */
    public void release() {
        final AlertDialog open = window;
        window = null;
        context = null;
        if (open != null && open.isShowing()) open.dismiss();
    }

    @Override
    public void InterfaceInflaterContentMedia(@NonNull modelMediaContentRead mediaContentRead, View parent) {
        final Context ctx = context;
        if (ctx == null) return;

        final WaveWindow preview = WaveWindow.create(ctx).title(R.string.media_preview_title);
        final View content = preview.content(R.layout.popup_chat_media_content);
        final ImageView image = content.findViewById(R.id.detail_media_content_image);
        image.setBackground(Look.of(ctx).frame(ctx.getResources().getDimension(R.dimen.v2_radius_card), false));
        image.setClipToOutline(true);
        preview.action(R.string.close, WaveWindow.Kind.NEUTRAL, null);
        final AlertDialog shown = preview.show("aperçu d'une image");
        if (shown == null) return;
        window = shown;

        // l'image est décodée à la largeur des fenêtres, pas à celle de la photo ; MediaImage redemande une image qui
        // n'est pas arrivée (réseau lent, session pas encore ouverte)
        final int side = Math.min(ctx.getResources().getDisplayMetrics().widthPixels,
                ctx.getResources().getDimensionPixelSize(R.dimen.v2_window_max_width));
        MediaImage.show(image, mediaContentRead.getUrl(), side, side);
        // fermé avant l'arrivée de l'image, l'aperçu n'attend plus rien : ni la requête, ni une reprise
        shown.setOnDismissListener(d -> MediaImage.clear(image));
    }
}
