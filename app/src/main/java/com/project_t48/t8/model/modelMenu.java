package com.project_t48.t8.model;

import android.graphics.drawable.Drawable;

import androidx.annotation.Nullable;

/**
 * The type Model for menu.
 */
public class modelMenu {
    /**
     * The Name.
     */
    private String name = "";
    /**
     * The Icon.
     */
    @Nullable
    private Drawable icon = null;
    /**
     * The News.
     */
    private boolean news = false;

    /**
     * Instantiates a new Model for menu.
     *
     * @param icon the icon
     * @param name the name
     * @param news the news
     */
// Constructor.
    public modelMenu(Drawable icon, String name, boolean news) {
        this.setIcon(icon);
        this.setName(name);
        this.setNews(news);

    }

    /**
     * Gets name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Sets name.
     *
     * @param name the name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Gets icon.
     *
     * @return the icon
     */
    public Drawable getIcon() {
        return icon;
    }

    /**
     * Sets icon.
     *
     * @param icon the icon
     */
    public void setIcon(Drawable icon) {
        this.icon = icon;
    }

    /**
     * Is news boolean.
     *
     * @return the boolean
     */
    public boolean isNews() {
        return news;
    }

    /**
     * Sets news.
     *
     * @param news the news
     */
    public void setNews(boolean news) {
        this.news = news;
    }
}
