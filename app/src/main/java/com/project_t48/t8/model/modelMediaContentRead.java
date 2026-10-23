package com.project_t48.t8.model;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.fonctionUserPreferences;

import java.io.File;
import java.io.Serializable;

/**
 * The type Model media content read.
 */
public class modelMediaContentRead implements Serializable {
    /**
     * The Url.
     */
    private String url = "", /**
     * The Desc.
     */
    Desc = "", /**
     * The Extension media.
     */
    extensionMedia = "", /**
     * The Id message.
     */
    idMessage = "", /**
     * The Id media.
     */
    idMedia = "";
    /**
     * The Type.
     */
    private int Type = 0, /**
     * The Position.
     */
    position = 0;
    /**
     * The Bitmap.
     */
    @Nullable
    private transient Bitmap bitmap = null;
    /**
     * The Download.
     */
    private boolean download = false;

    /**
     * Instantiates a new Model media content read.
     */
    public modelMediaContentRead() {

    }

    /**
     * Gets bitmap save.
     *
     * @param nameFile the name file
     * @param id_Group the id group
     * @return the bitmap save
     */
    public Bitmap getBitmapSave(String nameFile, String id_Group) {
        // le même dossier que la purge : fonctionUserPreferences en est la seule source
        File mediaStorageDir = fonctionUserPreferences.getGroupMediaDirectory(id_Group);
        if (mediaStorageDir == null || nameFile == null) return getBitmapForMessage();

        File mediaFile = new File(mediaStorageDir.getPath() + File.separator + nameFile);
        if (mediaFile.exists() && mediaFile.length() > 0) {
            return bitmap = BitmapFactory.decodeFile(mediaFile.getPath());
        } else {
            return getBitmapForMessage();
        }

    }

    /**
     * Gets type.
     *
     * @return the type
     */
    public int getType() {
        return Type;
    }

    /**
     * Sets type.
     *
     * @param type the type
     */
    public void setType(int type) {
        Type = type;
    }

    /**
     * Gets url.
     *
     * @return the url
     */
    public String getUrl() {
        return url;
    }

    /**
     * Sets url.
     *
     * @param url the url
     */
    public void setUrl(String url) {
        this.url = url;
    }

    /**
     * Gets desc.
     *
     * @return the desc
     */
    public String getDesc() {
        return Desc;
    }

    /**
     * Sets desc.
     *
     * @param desc the desc
     */
    public void setDesc(String desc) {
        Desc = desc;
    }

    /**
     * Gets position.
     *
     * @return the position
     */
    public int getPosition() {
        return position;
    }

    /**
     * Sets position.
     *
     * @param position the position
     */
    public void setPosition(int position) {
        this.position = position;
    }

    /**
     * Is download boolean.
     *
     * @return the boolean
     */
    public boolean isDownload() {
        return download;
    }

    /**
     * Sets download.
     *
     * @param download the download
     */
    public void setDownload(boolean download) {
        this.download = download;
    }

    /**
     * Gets extension media.
     *
     * @return the extension media
     */
    public String getExtensionMedia() {
        return extensionMedia;
    }

    /**
     * Sets extension media.
     *
     * @param extensionMedia the extension media
     */
    public void setExtensionMedia(String extensionMedia) {
        this.extensionMedia = extensionMedia;
    }

    /**
     * Gets id message.
     *
     * @return the id message
     */
    public String getIdMessage() {
        return idMessage;
    }

    /**
     * Sets id message.
     *
     * @param idMessage the id message
     */
    public void setIdMessage(String idMessage) {
        this.idMessage = idMessage;
    }

    /**
     * Gets bitmap for message.
     *
     * @return the bitmap for message
     */
    public Bitmap getBitmapForMessage() {
        return bitmap;
    }

    /**
     * Sets bitmap for message.
     *
     * @param bitmap the bitmap
     */
    public void setBitmapForMessage(Bitmap bitmap) {
        this.bitmap = bitmap;
    }

    /**
     * Gets id media.
     *
     * @return the id media
     */
    public String getIdMedia() {
        return idMedia;
    }

    /**
     * Sets id media.
     *
     * @param idMedia the id media
     */
    public void setIdMedia(String idMedia) {
        this.idMedia = idMedia;
    }
}
