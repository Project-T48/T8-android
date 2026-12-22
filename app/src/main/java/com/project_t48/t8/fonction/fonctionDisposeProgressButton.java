package com.project_t48.t8.fonction;

import android.content.Context;
import android.view.View;
import android.widget.Button;

import com.project_t48.t8.enumClass.enumButtonGravity;
import com.project_t48.t8.model.modelSettingButtonDrawable;
import com.project_t48.t8.model.modelSettingProgressButton;

public class fonctionDisposeProgressButton {

    private final Context context;
    private final Button button;
    private final int color;
    private final int radius;
    private final int margin;
    private final boolean disabled;

    public fonctionDisposeProgressButton(Context context, Button button, int Color, int radius, int margin, boolean disabled) {

        this.context = context;
        this.button = button;
        this.color = Color;
        this.radius = radius;
        this.margin = margin;
        this.disabled = disabled;
    }

    public void right() {
        show(enumButtonGravity.GRAVITY_TEXT_END);
    }

    public void center() {
        show(enumButtonGravity.GRAVITY_CENTER);
    }

    public void left() {
        show(enumButtonGravity.GRAVITY_TEXT_START);
    }

    /**
     * Shows the wheel in the button. On the display thread, at once: the wheel used to be set by a thread started for
     * the purpose, hence afterwards, and a quick answer (immediate failure, no network) made {@link #Dispose()} come
     * before it. The button then stayed waiting and disabled for good.
     */
    private void show(@androidx.annotation.NonNull enumButtonGravity gravity) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            button.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);

            modelSettingProgressButton modelSettingProgressButton = new modelSettingProgressButton();
            modelSettingProgressButton.setProgressColor(color);
            modelSettingProgressButton.setProgressStrokePx(fonctionModificationInterface.convertPxToDp(context, button.getMeasuredHeight()) / 2);
            modelSettingProgressButton.setProgressRadiusPx(radius);

            modelSettingButtonDrawable params = new modelSettingButtonDrawable();
            params.setTextMarginPx(margin);
            params.setButtonText(button.getText().toString());
            params.setGravity(gravity);

            fonctionDrawableButton.showProgress(button, modelSettingProgressButton, params);
            if (disabled) button.setEnabled(false);
        });
    }

    public void Dispose() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            button.setEnabled(true);
            fonctionDrawableButton.hideDrawable(button, button.getText().toString());
        });
    }

    public void GoneAndDisable() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            fonctionDrawableButton.hideDrawable(button, button.getText().toString());
            button.setEnabled(false);
            button.setVisibility(View.GONE);
        });
    }
}
