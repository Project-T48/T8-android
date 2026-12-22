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
 * The preview of an image of a message, in a wave window (UI v2 part 5, owner 2026-12-01: « Fenêtre à vague »): the
 * image at the width of the window, its height bounded, then « Fermer ». From the bubble the window is an overlay.
 *
 * <p>The message's row notifies this class when an image is touched ({@link
 * adapterInternalItemMessage.inflaterContentMedia}). The preview opens at once, the image is set there when it
 * arrives: it is set in the view (and not as a background, where it would be stretched) and decoded at the window's
 * size, not at the photo's.
 */
public final class MediaPreviewPopup implements adapterInternalItemMessage.inflaterContentMedia {

    @Nullable
    private Context context;
    /**
     * The last preview opened, to close it with the chat.
     */
    @Nullable
    private AlertDialog window;

    public MediaPreviewPopup(@NonNull Context context) {
        this.context = context;
    }

    /**
     * Closes the preview if it is open and gives the context back: a window does not outlive the bubble that carries
     * it.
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

        // the image is decoded at the width of the windows, not at the photo's; MediaImage requests again an image
        // that has not arrived (slow network, session not open yet)
        final int side = Math.min(ctx.getResources().getDisplayMetrics().widthPixels,
                ctx.getResources().getDimensionPixelSize(R.dimen.v2_window_max_width));
        MediaImage.show(image, mediaContentRead.getUrl(), side, side);
        // closed before the image arrived, the preview no longer waits for anything: neither the request, nor a retry
        shown.setOnDismissListener(d -> MediaImage.clear(image));
    }
}
