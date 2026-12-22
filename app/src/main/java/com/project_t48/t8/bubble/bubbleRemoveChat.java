package com.project_t48.t8.bubble;

import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;

public class bubbleRemoveChat {

    private final View removeRoot;
    private final ImageView removeImg;
    private final WindowManager mWindowManager;
    /**
     * True between the addition of the window and its removal ({@code isAttachedToWindow()} stays false until the
     * first drawing).
     */
    private boolean added = false;

    public bubbleRemoveChat(@NonNull LayoutInflater inflater, WindowManager windowManager) {
        this.mWindowManager = windowManager;
        removeRoot = inflater.inflate(R.layout.custom_widget_remove, null);
        WindowManager.LayoutParams paramsRemove;
        paramsRemove = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        // absolute too: see bubbleMainChat
        paramsRemove.gravity = Gravity.TOP | Gravity.LEFT;
        // in screen coordinates as the bubble, which places it against the bottom of the usable area (C4)
        bubbleMainChat.screenCoordinates(paramsRemove);
        removeRoot.setVisibility(View.GONE);
        removeImg = removeRoot.findViewById(R.id.remove_img);
        // UI v2 part 5: a round micro-card bordered by the error colour, its cross of that colour
        final com.project_t48.t8.design.Look look = com.project_t48.t8.design.Look.of(removeRoot.getContext());
        removeImg.setBackground(look.closingTarget());
        ((android.widget.ImageView) removeImg).setImageTintList(
                android.content.res.ColorStateList.valueOf(look.color(R.color.v2_error)));
        mWindowManager.addView(removeRoot, paramsRemove);
        added = true;
    }

    /**
     * Removes the removal window, if it is in place: the service may stop twice, or the addition may have failed, and
     * {@code removeView} then throws an {@code IllegalArgumentException}.
     */
    public void remove() {
        if (!added) return;
        added = false;
        try {
            mWindowManager.removeView(removeRoot);
        } catch (IllegalArgumentException ignored) {
            // already removed by the system
        }
    }

    /**
     * Moves the removal window, if it is in place: a gesture in progress may outlive the stop of the service, and
     * {@code updateViewLayout} on a removed view throws an {@code IllegalArgumentException}.
     */
    public void update(@NonNull WindowManager.LayoutParams params) {
        if (!added) return;
        try {
            mWindowManager.updateViewLayout(removeRoot, params);
        } catch (IllegalArgumentException ignored) {
            // removed in the meantime
        }
    }

    public View getRemoveRoot() {
        return removeRoot;
    }

    public View getRemoveImg() {
        return removeImg;
    }
}
