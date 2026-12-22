package com.project_t48.t8.adapter.publicinfo;

import android.view.View;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.model.modelPublicInfo;

/**
 * A page of the public sheet: the user, the group, its members or a message. Each reads the same {@link
 * modelPublicInfo} (the visitor, the target, and the group or the message depending on the page) and sets its views
 * at each binding.
 */
abstract class PublicInfoHolder extends RecyclerView.ViewHolder {

    PublicInfoHolder(@NonNull View root) {
        super(root);
    }

    /**
     * Sets the page from the sheet. A reused view starts again from the default state: everything one binding hides
     * or disables, the next restores.
     */
    public abstract void bind(@NonNull modelPublicInfo info);

    /**
     * An inert button with its label: {@code setEnabled(false)} is enough to make it inert.
     */
    static void disable(@NonNull Button button, @StringRes int text) {
        button.setText(text);
        button.setEnabled(false);
    }

    /**
     * An active button with its label.
     */
    static void enable(@NonNull Button button, @StringRes int text) {
        button.setText(text);
        button.setEnabled(true);
    }
}
