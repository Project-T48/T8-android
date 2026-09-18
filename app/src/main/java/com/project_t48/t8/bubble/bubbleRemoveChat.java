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
        // absolue elle aussi : voir bubbleMainChat
        paramsRemove.gravity = Gravity.TOP | Gravity.LEFT;
        removeRoot.setVisibility(View.GONE);
        removeImg = removeRoot.findViewById(R.id.remove_img);
        mWindowManager.addView(removeRoot, paramsRemove);

    }

    public void remove() {
        mWindowManager.removeView(removeRoot);
    }

    public View getRemoveRoot() {
        return removeRoot;
    }

    public View getRemoveImg() {
        return removeImg;
    }
}
