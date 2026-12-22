package com.project_t48.t8.model;

import android.view.View;

import androidx.annotation.Nullable;

/**
 * The type Model info t 8.
 */
public class modelInfoT8 {
    /**
     * The Info.
     */
    private String info = "";
    /**
     * The Listener.
     */
    @Nullable
    private View.OnClickListener listener = null;
    /**
     * The Info listener.
     */
    private String infoListener = "";
    /**
     * The background image.
     */
    private int imageFond = 0;
    /**
     * The Titre.
     */
    private String titre = "";

    /**
     * Gets info.
     *
     * @return the info
     */
    public String getInfo() {
        return info;
    }

    /**
     * Sets info.
     *
     * @param info the info
     */
    public void setInfo(String info) {
        this.info = info;
    }

    /**
     * Gets listener.
     *
     * @return the listener
     */
    public View.OnClickListener getListener() {
        return listener;
    }

    /**
     * Sets listener.
     *
     * @param listener the listener
     */
    public void setListener(View.OnClickListener listener) {
        this.listener = listener;
    }

    /**
     * Gets info listener.
     *
     * @return the info listener
     */
    public String getInfoListener() {
        return infoListener;
    }

    /**
     * Sets info listener.
     *
     * @param infoListener the info listener
     */
    public void setInfoListener(String infoListener) {
        this.infoListener = infoListener;
    }

    /**
     * Gets the background image.
     *
     * @return the background image
     */
    public int getImageFond() {
        return imageFond;
    }

    /**
     * Sets the background image.
     *
     * @param imageFond the image fond
     */
    public void setImageFond(int imageFond) {
        this.imageFond = imageFond;
    }

    /**
     * Gets the title.
     *
     * @return the title
     */
    public String getTitre() {
        return titre;
    }

    /**
     * Sets the title.
     *
     * @param titre the titre
     */
    public void setTitre(String titre) {
        this.titre = titre;
    }
}
