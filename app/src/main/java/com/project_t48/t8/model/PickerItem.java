package com.project_t48.t8.model;

import androidx.annotation.NonNull;

import com.projectt48.T6.model.modelMedia;

/**
 * A media of the phone offered by the picker: the media itself, an identifier that designates it in the table of
 * chosen elements, and its selection state.
 *
 * <p>The identifier is required at construction: the table is indexed by it, and an element without an identifier
 * (videos received none) made the choice fail. The selection state changes from the picker's threads and is read on
 * the display thread, hence {@code volatile}.
 */
public final class PickerItem {

    @NonNull
    private final modelMedia media;
    @NonNull
    private final String idItem;
    private volatile boolean selected;

    public PickerItem(@NonNull modelMedia media, @NonNull String idItem) {
        this.media = media;
        this.idItem = idItem;
    }

    @NonNull
    public modelMedia getMedia() {
        return media;
    }

    @NonNull
    public String getIdItem() {
        return idItem;
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }
}
