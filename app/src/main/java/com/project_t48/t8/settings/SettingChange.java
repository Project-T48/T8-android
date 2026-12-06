package com.project_t48.t8.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.enumClass.enumSetting;
import com.project_t48.t8.enumClass.enumUrlBase;
import com.project_t48.t8.fonction.ThemeChoice;
import com.project_t48.t8.model.ModelSetting;

import java.util.Objects;
import com.projectt48.T7.net.ServerAddress;

/**
 * Applique un changement de réglage à {@link ModelSetting}, sans fichier ni Android : ce que
 * {@code fonctionUserPreferences.enregistrement} faisait dans un {@code switch} au milieu de la lecture
 * et de l'écriture du fichier, et que rien ne pouvait donc tester.
 *
 * <p>Une valeur absente, ou égale à celle déjà conservée, ne change rien. Un type qui ne correspond pas
 * au réglage lève {@link ClassCastException}, comme avant : l'appelant est le magasin de données de
 * l'écran des réglages, qui ne passe que des types qu'il a lui-même lus.
 */
public final class SettingChange {

    private SettingChange() {
    }

    /**
     * Met le réglage à la valeur donnée.
     *
     * @return vrai si le nouveau réglage impose de purger les médias conservés (la taille d'importation)
     */
    public static boolean apply(@NonNull ModelSetting setting, @NonNull enumSetting key, @Nullable Object value) {
        if (value == null) return false;

        switch (key) {
            case themeMode:
                // un choix égal à celui lu ne réécrit rien : un fichier d'avant le choix garde son booléen
                final ThemeChoice choice = ThemeChoice.fromValue((String) value);
                if (choice != setting.getThemeChoice()) setting.setThemeChoice(choice);
                return false;
            case son:
                if (!value.equals(setting.isSon())) setting.setSon((Boolean) value);
                return false;
            case notificationExterne:
                if (!value.equals(setting.isNotificationExterne())) setting.setNotificationExterne((Boolean) value);
                return false;
            case autoTime:
                if (!value.equals(setting.isAutoTime())) setting.setAutoTime((Boolean) value);
                return false;
            case compressImage:
                if (!value.equals(setting.isCompressImage())) setting.setCompressImage((Boolean) value);
                return false;
            case timeSpinner:
                if (!value.equals(setting.getTimeRefresh())) setting.setTimeRefresh((Integer) value);
                return false;
            case sizeImport:
                if (value.equals(setting.getSizeImport())) return false;
                setting.setSizeImport((Integer) value);
                return true;
            case colorTheme:
                if (!value.equals(setting.getColorTheme())) setting.setColorTheme((Integer) value);
                return false;
            case ambianceLight:
                if (!value.equals(setting.getAmbianceLight())) setting.setAmbianceLight((Integer) value);
                return false;
            case ambianceDark:
                if (!value.equals(setting.getAmbianceDark())) setting.setAmbianceDark((Integer) value);
                return false;
            case startAutoWebSocket:
                if (!value.equals(setting.isStartWebSocket())) setting.setStartWebSocket((Boolean) value);
                return false;
            case weakAlerts:
                if (!value.equals(setting.isWeakAlerts())) setting.setWeakAlerts((Boolean) value);
                return false;
            case shareDrafts:
                if (!value.equals(setting.isShareDrafts())) setting.setShareDrafts((Boolean) value);
                return false;
            case declinedAlert:
                final com.project_t48.t8.alerts.AlertChoice alertChoice = (com.project_t48.t8.alerts.AlertChoice) value;
                if (setting.getDeclinedAlerts().contains(alertChoice.type()) != alertChoice.declined()) {
                    setting.setDeclinedAlert(alertChoice.type(), alertChoice.declined());
                }
                return false;
            case reconnectDelay:
                if (!value.equals(setting.getReconnectSeconds())) setting.setReconnectSeconds((Integer) value);
                return false;
            case shakeReport:
                if (!value.equals(setting.isShakeReport())) setting.setShakeReport((Boolean) value);
                return false;
            case urlBase:
                if (value != setting.getUrlBase()) setting.setUrlBase((enumUrlBase) value);
                return false;
            case customServer:
                // une adresse vide efface ; une adresse qui ne se lit pas n'est jamais gardée (l'écran l'a
                // déjà refusée, ceci n'est que la dernière garde) ; une adresse lue est gardée ramenée à sa forme
                final String text = ((String) value).trim();
                final String address = text.isEmpty() ? null : ServerAddress.check(text).url();
                if (!text.isEmpty() && address == null) return false;
                if (!Objects.equals(address, setting.getCustomServer())) setting.setCustomServer(address);
                return false;
            default:
                return false;
        }
    }
}
