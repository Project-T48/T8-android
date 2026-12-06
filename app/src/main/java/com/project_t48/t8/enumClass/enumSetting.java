package com.project_t48.t8.enumClass;

/**
 * The enum Enum setting.
 */
public enum enumSetting {
    /**
     * Le thème (suivre le système, clair, sombre) : {@code ModelSetting.themeMode}.
     */
    themeMode,
    /**
     * The Son.
     */
    son,
    /**
     * The Notification externe.
     */
    notificationExterne,
    /**
     * The Auto time.
     */
    autoTime,
    /**
     * The Compress image.
     */
    compressImage,
    /**
     * The Time spinner.
     */
    timeSpinner,
    /**
     * The Size import.
     */
    sizeImport,
    /**
     * The Color theme.
     */
    colorTheme,
    /**
     * The colour of the ambiance of the light mode (part 6, the couple): {@code ModelSetting.ambianceLight}.
     */
    ambianceLight,
    /**
     * The colour of the ambiance of the dark mode (part 6, the couple): {@code ModelSetting.ambianceDark}.
     */
    ambianceDark,
    /**
     * The Start auto web socket.
     */
    startAutoWebSocket,
    /**
     * Recevoir les alertes faibles du canal des alertes : {@code ModelSetting.weakAlerts}. Les fortes arrivent toujours.
     */
    weakAlerts,
    /**
     * Share the text typed between the account's devices (defect D15 of the tests of 2026-11-25): {@code
     * ModelSetting.shareDrafts}, on by default.
     */
    shareDrafts,
    /**
     * A page of the Alerts section declines its weak kind, or takes it back: {@code ModelSetting.declinedAlerts}; the
     * value is an {@code alerts.AlertChoice}.
     */
    declinedAlert,
    /**
     * « Secouer pour signaler un problème » : {@code ModelSetting.shakeReport}; on by default in debug builds only.
     */
    shakeReport,
    /**
     * The wait between two tries to reach the server again, in seconds: {@code ModelSetting.reconnectSeconds} (owner,
     * 2026-12-06); 0 is one minute.
     */
    reconnectDelay,

    /**
     * Le serveur appelé : {@code ModelSetting.urlBase}.
     */
    urlBase,
    /**
     * L'adresse du serveur de l'utilisateur : {@code ModelSetting.customServer}.
     */
    customServer
}
