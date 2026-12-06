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
 * Le magasin de données de l'écran des réglages : il fait lire et écrire les préférences de l'écran
 * dans {@code ModelSetting}, donc dans {@code setting.json}, par le chemin qui existait déjà
 * ({@code fonctionUserPreferences}). Les préférences ne passent jamais par les {@code SharedPreferences} :
 * le fichier, ses clés et sa forme sont ceux des versions précédentes.
 *
 * <h2>Les clés</h2>
 * Les clés de {@code res/xml/preferences.xml} sont celles de cette classe, et chacune désigne un
 * {@link enumSetting} et un type. Une clé inconnue, ou lue avec le mauvais type, lève
 * {@link IllegalArgumentException} : c'est une faute de câblage que le test de cohérence du fichier XML
 * attrape, pas une donnée d'utilisateur.
 *
 * <h2>Une valeur identique n'écrit rien</h2>
 * Une préférence réécrit sa valeur dès qu'elle la lit pour s'afficher ({@code setChecked}, {@code setValue}).
 * Sans le contrôle de {@link #putBoolean}, {@link #putInt} et {@link #putString}, ouvrir l'écran
 * réécrirait le fichier (avec un {@code fsync}), et, si le fichier n'existait pas encore, le créerait
 * avec les valeurs par défaut du modèle, qui ne sont pas celles que les lecteurs rendent alors.
 *
 * <p>Toutes les méthodes s'exécutent sur le fil d'affichage, comme l'écran qui les appelle : l'écriture
 * est immédiate, une préférence à la fois, comme le faisait chaque case de l'ancien écran.
 */
public final class SettingsDataStore extends PreferenceDataStore {

    /** Le thème : suivre le système, clair ou sombre (texte, {@link enumSetting#themeMode}). */
    public static final String THEME_MODE = "setting_theme_mode";
    /** Les notifications sonores (booléen, {@link enumSetting#son}). */
    public static final String SOUND = "setting_sound";
    /** La compression des images à l'envoi (booléen, {@link enumSetting#compressImage}). */
    public static final String COMPRESS_IMAGE = "setting_compress_image";
    /** La période de rafraîchissement, en secondes écrites en texte ({@link enumSetting#timeSpinner}). */
    public static final String REFRESH_PERIOD = "setting_refresh_period";
    /**
     * The wait between two tries to reach the server again, in seconds written as text ({@link
     * enumSetting#reconnectDelay}; owner, 2026-12-06).
     */
    public static final String RECONNECT_DELAY = "setting_reconnect_delay";
    /** Le démarrage automatique du service de groupe (booléen, {@link enumSetting#startAutoWebSocket}). */
    public static final String AUTO_START_WEB_SOCKET = "setting_auto_start_web_socket";
    /** Recevoir les alertes faibles (booléen, {@link enumSetting#weakAlerts}). */
    public static final String WEAK_ALERTS = "setting_weak_alerts";
    /** Partager mes brouillons entre mes appareils (booléen, {@link enumSetting#shareDrafts}). */
    public static final String SHARE_DRAFTS = "setting_share_drafts";
    /** Secouer pour signaler un problème (booléen, {@link enumSetting#shakeReport}). */
    public static final String SHAKE_REPORT = "setting_shake_report";
    /** Le temps dynamique (booléen, {@link enumSetting#autoTime}). */
    public static final String AUTO_TIME = "setting_auto_time";
    /** La taille d'importation (entier, {@link enumSetting#sizeImport}). */
    public static final String SIZE_IMPORT = "setting_size_import";
    /**
     * Le serveur appelé (texte : le nom d'un {@link enumUrlBase}, {@link enumSetting#urlBase}). Written by the
     * master-server screen and the migration; no longer on the screen (owner, 2026-12-06).
     */
    public static final String SERVER = "setting_server";
    /** L'adresse du serveur de l'utilisateur (texte, {@link enumSetting#customServer}). */
    public static final String SERVER_CUSTOM = "setting_server_custom";

    /**
     * La période que l'écran affiche quand le réglage conservé vaut zéro (« jamais choisi »).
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
     * Ce que le magasin lit et écrit : en production les réglages de l'utilisateur, dans un test un double.
     */
    public interface Source {
        boolean getBoolean(@NonNull enumSetting key);

        int getInt(@NonNull enumSetting key);

        /** Le thème choisi, tel que {@link com.project_t48.t8.fonction.ThemeChoice#value()} l'écrit. */
        @NonNull
        String getThemeMode();

        /** Le serveur choisi. */
        @NonNull
        enumUrlBase getServer();

        /** L'adresse du serveur de l'utilisateur, ramenée à sa forme ; vide s'il n'en a pas saisi. */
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
     * Le magasin des réglages de l'utilisateur de l'application.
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
     * Toutes les clés que l'écran des réglages peut employer.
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
     * Le serveur en service, tel que les réglages le gardent.
     */
    @NonNull
    public enumUrlBase server() {
        return source.getServer();
    }

    /**
     * L'adresse du serveur de l'utilisateur, ramenée à sa forme ; vide s'il n'en a pas saisi.
     */
    @NonNull
    public String customServer() {
        return source.getCustomServer();
    }

    /**
     * La période qu'affiche l'écran : le réglage conservé, ou cinq minutes s'il vaut zéro.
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
            // comparé à ce que l'écran affiche : le relire pour s'afficher n'écrit rien
            if (!value.equals(source.getThemeMode())) source.save(setting, value);
            return;
        }
        if (setting == enumSetting.urlBase) {
            // un nom qui n'est pas celui d'un serveur est une faute de câblage, pas une saisie
            final enumUrlBase server = enumUrlBase.valueOf(value);
            if (server != source.getServer()) source.save(setting, server);
            return;
        }
        if (setting == enumSetting.customServer) {
            if (!value.trim().equals(source.getCustomServer())) source.save(setting, value);
            return;
        }
        final int seconds = Integer.parseInt(value);
        // comparée à ce que l'écran affiche : une période conservée à zéro et affichée « 300 » n'est pas réécrite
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
     * Les réglages de l'utilisateur, tels que {@code fonctionUserPreferences} les lit et les écrit.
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
