package com.project_t48.t8.settings;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.PreferenceDataStore;

import com.project_t48.t8.enumClass.enumSetting;
import com.project_t48.t8.enumClass.enumUrlBase;
import com.project_t48.t8.fonction.fonctionUserPreferences;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * The data store of the settings screen: it has the screen's preferences read and written in {@code ModelSetting},
 * hence in {@code setting.json}, through the path that already existed ({@code fonctionUserPreferences}). The
 * preferences never go through {@code SharedPreferences}: the file, its keys and its form are those of the earlier
 * versions.
 *
 * <h2>The keys</h2>
 * The keys of {@code res/xml/preferences.xml} are those of this class, and each designates an {@link enumSetting} and
 * a type. An unknown key, or one read with the wrong type, throws {@link IllegalArgumentException}: it is a wiring
 * fault that the XML file's consistency test catches, not user data.
 *
 * <h2>An identical value writes nothing</h2>
 * A preference rewrites its value as soon as it reads it to display itself ({@code setChecked}, {@code setValue}).
 * Without the check of {@link #putBoolean}, {@link #putInt} and {@link #putString}, opening the screen would rewrite
 * the file (with an {@code fsync}), and, if the file did not exist yet, would create it with the model's default
 * values, which are not those the readers then return.
 *
 * <p>All the methods run on the display thread, like the screen that calls them: the writing is immediate, one
 * preference at a time, as each checkbox of the old screen did.
 */
public final class SettingsDataStore extends PreferenceDataStore {

    /** The theme: follow the system, light or dark (text, {@link enumSetting#themeMode}). */
    public static final String THEME_MODE = "setting_theme_mode";
    /** Sound notifications (boolean, {@link enumSetting#son}). */
    public static final String SOUND = "setting_sound";
    /** Compression of images on sending (boolean, {@link enumSetting#compressImage}). */
    public static final String COMPRESS_IMAGE = "setting_compress_image";
    /** The refresh period, in seconds written as text ({@link enumSetting#timeSpinner}). */
    public static final String REFRESH_PERIOD = "setting_refresh_period";
    /**
     * The wait between two tries to reach the server again, in seconds written as text ({@link
     * enumSetting#reconnectDelay}; owner, 2026-12-06).
     */
    public static final String RECONNECT_DELAY = "setting_reconnect_delay";
    /** Automatic start of the group service (boolean, {@link enumSetting#startAutoWebSocket}). */
    public static final String AUTO_START_WEB_SOCKET = "setting_auto_start_web_socket";
    /** Receive the weak alerts (boolean, {@link enumSetting#weakAlerts}). */
    public static final String WEAK_ALERTS = "setting_weak_alerts";
    /** Share my drafts between my devices (boolean, {@link enumSetting#shareDrafts}). */
    public static final String SHARE_DRAFTS = "setting_share_drafts";
    /** Shake to report a problem (boolean, {@link enumSetting#shakeReport}). */
    public static final String SHAKE_REPORT = "setting_shake_report";
    /** Dynamic time (boolean, {@link enumSetting#autoTime}). */
    public static final String AUTO_TIME = "setting_auto_time";
    /** The import size (integer, {@link enumSetting#sizeImport}). */
    public static final String SIZE_IMPORT = "setting_size_import";
    /**
     * The server called (text: the name of an {@link enumUrlBase}, {@link enumSetting#urlBase}). Written by the
     * master-server screen and the migration; no longer on the screen (owner, 2026-12-06).
     */
    public static final String SERVER = "setting_server";
    /** The address of the user's own server (text, {@link enumSetting#customServer}). */
    public static final String SERVER_CUSTOM = "setting_server_custom";

    /**
     * The period the screen displays when the kept setting is zero (« never chosen »).
     */
    static final int DEFAULT_REFRESH_SECONDS = 300;

    private static final Map<String, enumSetting> BOOLEANS = new HashMap<>();
    private static final Map<String, enumSetting> INTS = new HashMap<>();
    private static final Map<String, enumSetting> STRINGS = new HashMap<>();

    static {
        BOOLEANS.put(SOUND, enumSetting.son);
        BOOLEANS.put(COMPRESS_IMAGE, enumSetting.compressImage);
        BOOLEANS.put(AUTO_START_WEB_SOCKET, enumSetting.startAutoWebSocket);
        BOOLEANS.put(WEAK_ALERTS, enumSetting.weakAlerts);
        BOOLEANS.put(SHARE_DRAFTS, enumSetting.shareDrafts);
        BOOLEANS.put(SHAKE_REPORT, enumSetting.shakeReport);
        BOOLEANS.put(AUTO_TIME, enumSetting.autoTime);
        INTS.put(SIZE_IMPORT, enumSetting.sizeImport);
        STRINGS.put(REFRESH_PERIOD, enumSetting.timeSpinner);
        STRINGS.put(RECONNECT_DELAY, enumSetting.reconnectDelay);
        STRINGS.put(THEME_MODE, enumSetting.themeMode);
        STRINGS.put(SERVER, enumSetting.urlBase);
        STRINGS.put(SERVER_CUSTOM, enumSetting.customServer);
    }

    /**
     * What the store reads and writes: in production the user's settings, in a test a double.
     */
    public interface Source {
        boolean getBoolean(@NonNull enumSetting key);

        int getInt(@NonNull enumSetting key);

        /** The chosen theme, as {@link com.project_t48.t8.fonction.ThemeChoice#value()} writes it. */
        @NonNull
        String getThemeMode();

        /** The chosen server. */
        @NonNull
        enumUrlBase getServer();

        /** The address of the user's own server, brought down to its form; empty if they have entered none. */
        @NonNull
        String getCustomServer();

        void save(@NonNull enumSetting key, @NonNull Object value);
    }

    @NonNull
    private final Source source;

    public SettingsDataStore(@NonNull Source source) {
        this.source = source;
    }

    /**
     * The settings store of the application's user.
     */
    @NonNull
    public static SettingsDataStore create(@NonNull Context context) {
        return new SettingsDataStore(new UserSettings(context.getApplicationContext()));
    }

    /**
     * The keys the store keeps that the screen no longer shows: the master server and its address, chosen on the
     * master-server screen and changed by moving the account (owner, 2026-12-06: the list of servers doubled them).
     */
    static final Set<String> NOT_ON_SCREEN = Set.of(SERVER, SERVER_CUSTOM);

    /**
     * All the keys the settings screen may use.
     */
    @NonNull
    public static Set<String> keys() {
        final Set<String> keys = new TreeSet<>(BOOLEANS.keySet());
        keys.addAll(INTS.keySet());
        keys.addAll(STRINGS.keySet());
        keys.removeAll(NOT_ON_SCREEN);
        return keys;
    }

    /**
     * The server in service, as the settings keep it.
     */
    @NonNull
    public enumUrlBase server() {
        return source.getServer();
    }

    /**
     * The address of the user's own server, brought down to its form; empty if they have entered none.
     */
    @NonNull
    public String customServer() {
        return source.getCustomServer();
    }

    /**
     * The period the screen displays: the kept setting, or five minutes if it is zero.
     */
    static int effectiveRefreshSeconds(int stored) {
        return stored == 0 ? DEFAULT_REFRESH_SECONDS : stored;
    }

    /** The seconds the screen shows for a setting kept as seconds written as text. */
    private static int effectiveSeconds(@NonNull enumSetting setting, int stored) {
        return setting == enumSetting.reconnectDelay ? ReconnectDelay.effectiveSeconds(stored)
                : effectiveRefreshSeconds(stored);
    }

    @Override
    public boolean getBoolean(String key, boolean defValue) {
        return source.getBoolean(setting(BOOLEANS, key));
    }

    @Override
    public void putBoolean(String key, boolean value) {
        final enumSetting setting = setting(BOOLEANS, key);
        if (source.getBoolean(setting) != value) source.save(setting, value);
    }

    @Override
    public int getInt(String key, int defValue) {
        return source.getInt(setting(INTS, key));
    }

    @Override
    public void putInt(String key, int value) {
        final enumSetting setting = setting(INTS, key);
        if (source.getInt(setting) != value) source.save(setting, value);
    }

    @Nullable
    @Override
    public String getString(String key, @Nullable String defValue) {
        final enumSetting setting = setting(STRINGS, key);
        switch (setting) {
            case themeMode:
                return source.getThemeMode();
            case urlBase:
                return source.getServer().name();
            case customServer:
                return source.getCustomServer();
            default:
                return String.valueOf(effectiveSeconds(setting, source.getInt(setting)));
        }
    }

    @Override
    public void putString(String key, @Nullable String value) {
        final enumSetting setting = setting(STRINGS, key);
        if (value == null) return;

        if (setting == enumSetting.themeMode) {
            // compared with what the screen displays: reading it again to display itself writes nothing
            if (!value.equals(source.getThemeMode())) source.save(setting, value);
            return;
        }
        if (setting == enumSetting.urlBase) {
            // a name that is not that of a server is a wiring fault, not an input
            final enumUrlBase server = enumUrlBase.valueOf(value);
            if (server != source.getServer()) source.save(setting, server);
            return;
        }
        if (setting == enumSetting.customServer) {
            if (!value.trim().equals(source.getCustomServer())) source.save(setting, value);
            return;
        }
        final int seconds = Integer.parseInt(value);
        // compared with what the screen displays: a period kept at zero and displayed « 300 » is not rewritten
        if (effectiveSeconds(setting, source.getInt(setting)) != seconds) source.save(setting, seconds);
    }

    @NonNull
    private static enumSetting setting(@NonNull Map<String, enumSetting> keys, @Nullable String key) {
        final enumSetting setting = keys.get(key);
        if (setting == null) {
            throw new IllegalArgumentException("réglage inconnu, ou lu avec un autre type : " + key);
        }
        return setting;
    }

    /**
     * The user's settings, as {@code fonctionUserPreferences} reads and writes them.
     */
    private static final class UserSettings implements Source {

        private final Context context;

        UserSettings(@NonNull Context context) {
            this.context = context;
        }

        @Override
        public boolean getBoolean(@NonNull enumSetting key) {
            switch (key) {
                case son:
                    return fonctionUserPreferences.getSon();
                case compressImage:
                    return fonctionUserPreferences.getCompressImage();
                case startAutoWebSocket:
                    return fonctionUserPreferences.isStartWebSocket();
                case weakAlerts:
                    return fonctionUserPreferences.isWeakAlerts();
                case shareDrafts:
                    return fonctionUserPreferences.isShareDrafts();
                case shakeReport:
                    return fonctionUserPreferences.isShakeReport();
                case autoTime:
                    return fonctionUserPreferences.getAutoTime();
                default:
                    throw new IllegalArgumentException("pas un réglage booléen de l'écran : " + key);
            }
        }

        @NonNull
        @Override
        public String getThemeMode() {
            return fonctionUserPreferences.getThemeChoice().value();
        }

        @NonNull
        @Override
        public enumUrlBase getServer() {
            return fonctionUserPreferences.getServer();
        }

        @NonNull
        @Override
        public String getCustomServer() {
            return fonctionUserPreferences.getCustomServer();
        }

        @Override
        public int getInt(@NonNull enumSetting key) {
            switch (key) {
                case timeSpinner:
                    return fonctionUserPreferences.getTimeRefresh();
                case reconnectDelay:
                    return fonctionUserPreferences.getReconnectSeconds();
                case sizeImport:
                    return fonctionUserPreferences.getSizeImport();
                default:
                    throw new IllegalArgumentException("pas un réglage entier de l'écran : " + key);
            }
        }

        @Override
        public void save(@NonNull enumSetting key, @NonNull Object value) {
            fonctionUserPreferences.enregistrement(context, key, value);
        }
    }
}
