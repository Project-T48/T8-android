package com.project_t48.t8.model;

import android.graphics.Bitmap;
import android.view.View;

import androidx.annotation.Nullable;

import java.io.Serializable;

public class modelNotificationWs implements Serializable {
    @Nullable
    private String notificationText = "", idUser = null, textButton = null;
    @Nullable
    private Bitmap imageNotification = null;
    @Nullable
    private View.OnClickListener listenerButton = null;

    public String getTextButton() {
        return textButton;
    }

    public void setTextButton(String textButton) {
        this.textButton = textButton;
    }

    public String getNotificationText() {
        return notificationText;
    }

    public void setNotificationText(String notificationText) {
        this.notificationText = notificationText;
    }

    public String getIdUser() {
        return idUser;
    }

    public void setIdUser(String idUser) {
        this.idUser = idUser;
    }

    public Bitmap getImageNotification() {
        return imageNotification;
    }

    public void setImageNotification(Bitmap imageNotification) {
        this.imageNotification = imageNotification;
    }

    public View.OnClickListener getListenerButton() {
        return listenerButton;
    }

    public void setListenerButton(View.OnClickListener listenerButton) {
        this.listenerButton = listenerButton;
    }
}
