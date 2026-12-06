package com.project_t48.t8.model;

import com.google.gson.annotations.SerializedName;
import com.project_t48.t8.enumClass.enumUrlBase;
import com.project_t48.t8.fonction.ThemeChoice;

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
    /**
     * Le choix de thème ({@link ThemeChoice#value()}), ou {@code null} dans un fichier d'avant ce choix :
     * le booléen {@code Design} fait alors foi. Absent du JSON tant qu'il est {@code null}.
     */
    private String themeMode;
    private boolean startWebSocket = true;
    /** Recevoir les alertes faibles (changements de cercle des autres...) ; les fortes arrivent toujours. */
    private boolean weakAlerts = true;
    /**
     * Share the text typed between the account's devices (defect D15 of the tests of 2026-11-25, owner: on by
     * default); {@code null}, absent from the JSON of an older setting, means on.
     */
    private Boolean shareDrafts;
    /**
     * The weak kinds a page of the Alerts section declined (names of {@code enumAlertType}); {@code null}, absent from
     * the JSON, while none is.
     */
    private java.util.ArrayList<String> declinedAlerts;
    /**
     * Shake to report a problem; {@code null} until the person chooses (absent from the JSON then): the default of
     * the build, {@link #SHAKE_REPORT_BY_DEFAULT}.
     */
    private Boolean shakeReport;
    @SerializedName("Son")
    private boolean son = true;
    private boolean notificationExterne = false;
    private boolean firstRead = false;
    private boolean autoTime = true;
    @SerializedName("CompressImage")
    private boolean compressImage = true;
    @SerializedName("time_Refresh")
    private int timeRefresh = 300;
    private int sizeImport = 45;
    /**
     * The wait between two tries to reach the server again, in seconds (owner, 2026-12-06). Absent (so not written in
     * the file) until chosen once: one minute then.
     */
    private Integer reconnectSeconds;
    private int colorTheme = 0;
    /**
     * The couple of the ambiance (HiF INTERFACE-V2-PARTIES.md, part 6; owner, 2026-12-01): the colour of the light mode
     * and the one of the dark mode. Absent (so not written in the file) until the couple is saved once: the screens
     * then read {@link #colorTheme}, the one colour of before, or the T9 default of the mode. 0 is the T9 default
     * chosen.
     */
    private Integer ambianceLight;
    private Integer ambianceDark;

    private enumUrlBase urlBase = enumUrlBase.byDefault();
    /**
     * L'adresse du serveur de l'utilisateur, ramenée à {@code https://hôte[:port]/}, quand {@link #urlBase}
     * vaut {@code custom}. Absente (donc non écrite dans le fichier) tant qu'il n'en a pas saisi.
     */
    private String customServer;

    /**
     * A new installation still has to choose its master server (APRES-TESTS.md §7): set before the introduction of
     * the very first start, cleared once the user confirmed a server. An installation made before this version
     * never has it, and keeps its server.
     */
    private Boolean masterServerPending; // null = not pending: the key is absent from the file

    /**
     * The id of the signing key the master server showed when the user confirmed it (its fingerprint, read in
     * groups of four); {@code null} when none was shown (a server older than HiF beta-14) or for an older install.
     */
    private String masterServerKid;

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

    /**
     * @return le thème choisi ; un fichier d'avant ce choix garde son booléen {@code Design} comme choix
     */
    public ThemeChoice getThemeChoice() {
        return ThemeChoice.stored(themeMode, design);
    }

    /**
     * Pose le choix de thème. {@code Design} suit (sombre seulement pour « sombre ») pour qu'une version
     * précédente, réinstallée sur ce fichier, lise un thème qui n'est pas inverse du choix.
     */
    public void setThemeChoice(ThemeChoice choice) {
        this.themeMode = choice.value();
        this.design = choice == ThemeChoice.DARK;
    }

    /**
     * Le thème d'une installation : celui du fichier de réglages, ou, sans fichier (jamais rien changé),
     * suivre le système.
     */
    public static ThemeChoice themeChoiceOf(ModelSetting fileOrNull) {
        return fileOrNull != null ? fileOrNull.getThemeChoice() : ThemeChoice.SYSTEM;
    }

    /**
     * @return la valeur brute de {@code themeMode}, {@code null} dans un fichier d'avant ce choix
     */
    public String getThemeMode() {
        return themeMode;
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

    /** @return the wait chosen, in seconds; 0 when it never was (one minute) */
    public int getReconnectSeconds() {
        return reconnectSeconds == null ? 0 : reconnectSeconds;
    }

    public void setReconnectSeconds(int reconnectSeconds) {
        this.reconnectSeconds = reconnectSeconds;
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

    /** The colour of the ambiance of the light mode, 0 for the T9 default, {@code null} until the couple is saved. */
    public Integer getAmbianceLight() {
        return ambianceLight;
    }

    public void setAmbianceLight(Integer ambianceLight) {
        this.ambianceLight = ambianceLight;
    }

    /** The colour of the ambiance of the dark mode, 0 for the T9 default, {@code null} until the couple is saved. */
    public Integer getAmbianceDark() {
        return ambianceDark;
    }

    public void setAmbianceDark(Integer ambianceDark) {
        this.ambianceDark = ambianceDark;
    }

    public boolean isWeakAlerts() {
        return weakAlerts;
    }

    /** On in debug builds (the test devices), off in release builds, until the person chooses. */
    public static final boolean SHAKE_REPORT_BY_DEFAULT = com.project_t48.t8.BuildConfig.DEBUG;

    public boolean isShakeReport() {
        return shakeReport == null ? SHAKE_REPORT_BY_DEFAULT : shakeReport;
    }

    public void setShakeReport(boolean shakeReport) {
        this.shakeReport = shakeReport;
    }

    public void setWeakAlerts(boolean weakAlerts) {
        this.weakAlerts = weakAlerts;
    }

    public boolean isShareDrafts() {
        return shareDrafts == null || shareDrafts;
    }

    public void setShareDrafts(boolean shareDrafts) {
        this.shareDrafts = shareDrafts;
    }

    /** The kinds declined page by page; empty when none is. */
    @androidx.annotation.NonNull
    public java.util.Set<String> getDeclinedAlerts() {
        return declinedAlerts == null ? java.util.Set.of() : java.util.Set.copyOf(declinedAlerts);
    }

    /** Declines a kind, or takes it back; the list goes from the file once empty. */
    public void setDeclinedAlert(@androidx.annotation.NonNull String type, boolean declined) {
        final java.util.ArrayList<String> list = declinedAlerts == null ? new java.util.ArrayList<>()
                : new java.util.ArrayList<>(declinedAlerts);
        list.remove(type);
        if (declined) list.add(type);
        declinedAlerts = list.isEmpty() ? null : list;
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

    @androidx.annotation.Nullable
    public String getCustomServer() {
        return customServer;
    }

    public void setCustomServer(@androidx.annotation.Nullable String customServer) {
        this.customServer = customServer;
    }

    public boolean isMasterServerPending() {
        return Boolean.TRUE.equals(masterServerPending);
    }

    public void setMasterServerPending(boolean masterServerPending) {
        this.masterServerPending = masterServerPending ? Boolean.TRUE : null;
    }

    @androidx.annotation.Nullable
    public String getMasterServerKid() {
        return masterServerKid;
    }

    public void setMasterServerKid(@androidx.annotation.Nullable String masterServerKid) {
        this.masterServerKid = masterServerKid;
    }

}
