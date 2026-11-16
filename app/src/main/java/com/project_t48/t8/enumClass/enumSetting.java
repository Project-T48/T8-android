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
     * The Reselect.
     */
    reselect,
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
     * The Start auto web socket.
     */
    startAutoWebSocket,
    /**
     * Recevoir les alertes faibles du canal des alertes : {@code ModelSetting.weakAlerts}. Les fortes arrivent toujours.
     */
    weakAlerts,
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
     * Le serveur appelé : {@code ModelSetting.urlBase}.
     */
    urlBase,
    /**
     * L'adresse du serveur de l'utilisateur : {@code ModelSetting.customServer}.
     */
    customServer
}
