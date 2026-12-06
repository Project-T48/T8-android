package com.project_t48.t8.settings;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.project_t48.t8.enumClass.enumSetting;
import com.project_t48.t8.enumClass.enumUrlBase;
import com.project_t48.t8.model.ModelSetting;

import java.util.ArrayList;
import java.util.List;

/**
 * Les réglages en mémoire : les mêmes lectures que {@code fonctionUserPreferences}, et la même écriture
 * ({@link SettingChange}), sans fichier.
 */
final class FakeSettings implements SettingsDataStore.Source {
    final ModelSetting model = new ModelSetting();
    final List<String> saves = new ArrayList<>();

    @Override
    public boolean getBoolean(@NonNull enumSetting key) {
        switch (key) {
            case son:
                return model.isSon();
            case compressImage:
                return model.isCompressImage();
            case startAutoWebSocket:
                return model.isStartWebSocket();
            case weakAlerts:
                return model.isWeakAlerts();
            case shareDrafts:
                return model.isShareDrafts();
            case shakeReport:
                return model.isShakeReport();
            case autoTime:
                return model.isAutoTime();
            default:
                throw new AssertionError(key);
        }
    }

    @NonNull
    @Override
    public String getThemeMode() {
        return model.getThemeChoice().value();
    }

    @NonNull
    @Override
    public enumUrlBase getServer() {
        return model.getUrlBase();
    }

    @NonNull
    @Override
    public String getCustomServer() {
        return model.getCustomServer() == null ? "" : model.getCustomServer();
    }

    @Override
    public int getInt(@NonNull enumSetting key) {
        switch (key) {
            case colorTheme:
                return model.getColorTheme();
            case timeSpinner:
                return model.getTimeRefresh();
            case reconnectDelay:
                return model.getReconnectSeconds();
            case sizeImport:
                return model.getSizeImport();
            default:
                throw new AssertionError(key);
        }
    }

    @Override
    public void save(@NonNull enumSetting key, @NonNull Object value) {
        saves.add(key + "=" + value);
        SettingChange.apply(model, key, value);
    }

    JsonObject file() {
        return new Gson().toJsonTree(model).getAsJsonObject();
    }
}

