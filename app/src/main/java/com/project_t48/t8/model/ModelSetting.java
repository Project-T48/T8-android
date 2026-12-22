package com.project_t48.t8.model;

import com.google.gson.annotations.SerializedName;
import com.project_t48.t8.enumClass.enumUrlBase;
import com.project_t48.t8.fonction.ThemeChoice;

/**
 * The user's settings, as they are stored as JSON in {@code setting.json}.
 *
 * <p>The name of each field is a key of the file that earlier versions have already written for each user: renaming
 * it, without a {@link SerializedName} of the former name, would make the settings start again from scratch, without
 * an error. The fields are in camelCase; those for which the file keeps a capitalised name or one with an underscore
 * announce it, and {@code ModelSettingJsonTest} pins the file. A field missing from the file keeps the default value
 * written here; a field of the file that the model no longer knows (the old {@code modeFriend}, which nothing read)
 * is ignored on reading and is no longer rewritten.
 */
public class ModelSetting {
    @SerializedName("Design")
    private boolean design = true;
    /**
     * The theme choice ({@link ThemeChoice#value()}), or {@code null} in a file from before this choice: the {@code
     * Design} boolean is then authoritative. Missing from the JSON as long as it is {@code null}.
     */
    private String themeMode;
    private boolean startWebSocket = true;
    /** Receive the weak alerts (other people's circle changes...); the strong ones always arrive. */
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
     * The address of the user's own server, brought down to {@code https://host[:port]/}, when {@link #urlBase} is
     * {@code custom}. Missing (hence not written in the file) as long as they have entered none.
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
     * The default settings of a user who has changed nothing.
     */
    public ModelSetting() {
    }

    /**
     * @return true for the dark theme
     */
    public boolean isDesign() {
        return design;
    }

    public void setDesign(boolean design) {
        this.design = design;
    }

    /**
     * @return the chosen theme; a file from before this choice keeps its {@code Design} boolean as the choice
     */
    public ThemeChoice getThemeChoice() {
        return ThemeChoice.stored(themeMode, design);
    }

    /**
     * Sets the theme choice. {@code Design} follows (dark only for « dark ») so that an earlier version, reinstalled
     * over this file, reads a theme that is not the reverse of the choice.
     */
    public void setThemeChoice(ThemeChoice choice) {
        this.themeMode = choice.value();
        this.design = choice == ThemeChoice.DARK;
    }

    /**
     * An installation's theme: that of the settings file, or, without a file (nothing ever changed), follow the
     * system.
     */
    public static ThemeChoice themeChoiceOf(ModelSetting fileOrNull) {
        return fileOrNull != null ? fileOrNull.getThemeChoice() : ThemeChoice.SYSTEM;
    }

    /**
     * @return the raw value of {@code themeMode}, {@code null} in a file from before this choice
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
     * @return the refresh period, in seconds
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
     * @return the chosen accent colour, or 0 if the user has chosen none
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
