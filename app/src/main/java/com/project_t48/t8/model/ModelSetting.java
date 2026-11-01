package com.project_t48.t8.model;

import static com.project_t48.t8.enumClass.enumUrlBase.release;


import com.google.gson.annotations.SerializedName;
import com.project_t48.t8.enumClass.enumUrlBase;

/**
 * Les réglages de l'utilisateur, tels qu'ils sont rangés en JSON dans {@code setting.json}.
 *
 * <p>Le nom de chaque champ est une clé du fichier que les versions précédentes ont déjà écrit chez
 * chaque utilisateur : le renommer, sans {@link SerializedName} du nom d'avant, ferait repartir les
 * réglages de zéro, sans une erreur. Les champs sont en camelCase ; ceux dont le fichier garde un nom
 * capitalisé ou avec un tiret bas l'annoncent, et {@code ModelSettingJsonTest} épingle le fichier.
 * Un champ absent du fichier garde la valeur par défaut écrite ici ; un champ du fichier que le modèle
 * ne connaît plus (l'ancien {@code modeFriend}, que rien ne lisait) est ignoré à la lecture et n'est
 * plus réécrit.
 */
public class ModelSetting {
    @SerializedName("Design")
    private boolean design = true;
    private boolean startWebSocket = true;
    @SerializedName("Son")
    private boolean son = true;
    private boolean notificationExterne = false;
    private boolean firstRead = false;
    private boolean autoTime = true;
    @SerializedName("Reselect")
    private boolean reselect = false;
    @SerializedName("CompressImage")
    private boolean compressImage = true;
    @SerializedName("time_Refresh")
    private int timeRefresh = 300;
    private int sizeImport = 45;
    private int colorTheme = 0;

    private enumUrlBase urlBase = release;

    /**
     * Les réglages par défaut d'un utilisateur qui n'a rien changé.
     */
    public ModelSetting() {
    }

    /**
     * @return vrai pour le thème sombre
     */
    public boolean isDesign() {
        return design;
    }

    public void setDesign(boolean design) {
        this.design = design;
    }

    public boolean isSon() {
        return son;
    }

    public void setSon(boolean son) {
        this.son = son;
    }

    public boolean isNotificationExterne() {
        return notificationExterne;
    }

    public void setNotificationExterne(boolean notificationExterne) {
        this.notificationExterne = notificationExterne;
    }

    public boolean isFirstRead() {
        return firstRead;
    }

    public void setFirstRead(boolean firstRead) {
        this.firstRead = firstRead;
    }

    public boolean isAutoTime() {
        return autoTime;
    }

    public void setAutoTime(boolean autoTime) {
        this.autoTime = autoTime;
    }

    public boolean isReselect() {
        return reselect;
    }

    public void setReselect(boolean reselect) {
        this.reselect = reselect;
    }

    public boolean isCompressImage() {
        return compressImage;
    }

    public void setCompressImage(boolean compressImage) {
        this.compressImage = compressImage;
    }

    /**
     * @return la période de rafraîchissement, en secondes
     */
    public int getTimeRefresh() {
        return timeRefresh;
    }

    public void setTimeRefresh(int timeRefresh) {
        this.timeRefresh = timeRefresh;
    }

    public int getSizeImport() {
        return sizeImport;
    }

    public void setSizeImport(int sizeImport) {
        this.sizeImport = sizeImport;
    }

    /**
     * @return la couleur d'accent choisie, ou 0 si l'utilisateur n'en a pas choisi
     */
    public int getColorTheme() {
        return colorTheme;
    }

    public void setColorTheme(int colorTheme) {
        this.colorTheme = colorTheme;
    }

    public boolean isStartWebSocket() {
        return startWebSocket;
    }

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
