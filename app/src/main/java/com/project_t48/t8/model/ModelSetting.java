package com.project_t48.t8.model;

import static com.project_t48.t8.enumClass.enumUrlBase.release;


import com.project_t48.t8.enumClass.enumUrlBase;

import java.io.Serializable;

/**
 * The type Model for setting.
 */
public class ModelSetting implements Serializable {
    /**
     * The Design.
     */
    private boolean Design = true,
    /**
     * The Start web socket.
     */
    startWebSocket = true,
    /**
     * The Mode friend.
     */
    modeFriend = false, /**
     * The Son.
     */
    Son = true, /**
     * The Notification externe.
     */
    notificationExterne = false,
    /**
     * The First read.
     */
    firstRead = false, /**
     * The Auto time.
     */
    autoTime = true, /**
     * The Reselect.
     */
    Reselect = false, /**
     * The Compress image.
     */
    CompressImage = true;
    /**
     * The Time refresh.
     */
    private int time_Refresh = 300, /**
     * The Size import.
     */
    sizeImport = 45, /**
     * The Color theme.
     */
    colorTheme = 0;

    private enumUrlBase urlBase = release;

    /**
     * 1
     * Instantiates a new Model for setting.
     */
    public ModelSetting() {
    }

    /**
     * Is design boolean.
     *
     * @return the boolean
     */
    public boolean isDesign() {
        return Design;
    }

    /**
     * Sets design.
     *
     * @param design the design
     */
    public void setDesign(boolean design) {
        Design = design;
    }

    /**
     * Is mode friend boolean.
     *
     * @return the boolean
     */
    public boolean isModeFriend() {
        return modeFriend;
    }

    /**
     * Sets mode friend.
     *
     * @param modeFriend the mode friend
     */
    public void setModeFriend(boolean modeFriend) {
        this.modeFriend = modeFriend;
    }

    /**
     * Is son boolean.
     *
     * @return the boolean
     */
    public boolean isSon() {
        return Son;
    }

    /**
     * Sets son.
     *
     * @param son the son
     */
    public void setSon(boolean son) {
        Son = son;
    }

    /**
     * Is notification externe boolean.
     *
     * @return the boolean
     */
    public boolean isNotificationExterne() {
        return notificationExterne;
    }

    /**
     * Sets notification externe.
     *
     * @param notificationExterne the notification externe
     */
    public void setNotificationExterne(boolean notificationExterne) {
        this.notificationExterne = notificationExterne;
    }

    /**
     * Is first read boolean.
     *
     * @return the boolean
     */
    public boolean isFirstRead() {
        return firstRead;
    }

    /**
     * Sets first read.
     *
     * @param firstRead the first read
     */
    public void setFirstRead(boolean firstRead) {
        this.firstRead = firstRead;
    }

    /**
     * Is auto time boolean.
     *
     * @return the boolean
     */
    public boolean isAutoTime() {
        return autoTime;
    }

    /**
     * Sets auto time.
     *
     * @param autoTime the auto time
     */
    public void setAutoTime(boolean autoTime) {
        this.autoTime = autoTime;
    }

    /**
     * Is reselect boolean.
     *
     * @return the boolean
     */
    public boolean isReselect() {
        return Reselect;
    }

    /**
     * Sets reselect.
     *
     * @param reselect the reselect
     */
    public void setReselect(boolean reselect) {
        Reselect = reselect;
    }

    /**
     * Is compress image boolean.
     *
     * @return the boolean
     */
    public boolean isCompressImage() {
        return CompressImage;
    }

    /**
     * Sets compress image.
     *
     * @param compressImage the compress image
     */
    public void setCompressImage(boolean compressImage) {
        CompressImage = compressImage;
    }

    /**
     * Gets time refresh.
     *
     * @return the time refresh
     */
    public int getTime_Refresh() {
        return time_Refresh;
    }

    /**
     * Sets time refresh.
     *
     * @param time_Refresh the time refresh
     */
    public void setTime_Refresh(int time_Refresh) {
        this.time_Refresh = time_Refresh;
    }

    /**
     * Gets size import.
     *
     * @return the size import
     */
    public int getSizeImport() {
        return sizeImport;
    }

    /**
     * Sets size import.
     *
     * @param sizeImport the size import
     */
    public void setSizeImport(int sizeImport) {
        this.sizeImport = sizeImport;
    }

    /**
     * Gets color theme.
     *
     * @return the color theme
     */
    public int getColorTheme() {
        return colorTheme;
    }

    /**
     * Sets color theme.
     *
     * @param colorTheme the color theme
     */
    public void setColorTheme(int colorTheme) {
        this.colorTheme = colorTheme;
    }

    /**
     * Is start web socket boolean.
     *
     * @return the boolean
     */
    public boolean isStartWebSocket() {
        return startWebSocket;
    }

    /**
     * Sets start web socket.
     *
     * @param startWebSocket the start web socket
     */
    public void setStartWebSocket(boolean startWebSocket) {
        this.startWebSocket = startWebSocket;
    }

    public enumUrlBase getUrlBase() {
        return urlBase;
    }

    public void setUrlBase(enumUrlBase urlBase) {
        this.urlBase = urlBase;
    }

}
