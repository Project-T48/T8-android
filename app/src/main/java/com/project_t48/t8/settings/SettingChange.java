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
 * Applies a settings change to {@link ModelSetting}, without a file or Android: what {@code
 * fonctionUserPreferences.enregistrement} did in a {@code switch} in the middle of reading and writing the file, and
 * that nothing could therefore test.
 *
 * <p>A missing value, or one equal to that already kept, changes nothing. A type that does not match the setting
 * throws {@link ClassCastException}, as before: the caller is the data store of the settings screen, which only
 * passes types it has itself read.
 */
public final class SettingChange {

    private SettingChange() {
    }

    /**
     * Sets the setting to the given value.
     *
     * @return true if the new setting requires purging the kept media (the import size)
     */
    public static boolean apply(@NonNull ModelSetting setting, @NonNull enumSetting key, @Nullable Object value) {
        if (value == null) return false;

        switch (key) {
            case themeMode:
                // a choice equal to the one read rewrites nothing: a file from before the choice keeps its boolean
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
                // an empty address erases; an address that cannot be read is never kept (the screen has already
                // refused it, this is only the last guard); an address read is kept brought down to its form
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
