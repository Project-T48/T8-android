package com.project_t48.t8.fragment;

import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemSelectedListener;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.project_t48.t8.R;
import com.project_t48.t8.enumClass.enumSetting;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfacePickerColor;

import java.text.MessageFormat;

/**
 * The type Fragment setting.
 */
public class fragmentSetting extends Fragment implements interfacePickerColor {
    /**
     * The Time spiner.
     */
    private int Time_spiner, /**
     * The Size spinner.
     */
    Size_spinner;
    /**
     * The Switch black theme.
     */
    private CheckBox switch_Black_Theme, /**
     * The Switch son.
     */
    switch_Son,
    /**
     * The Setting auto start web socket.
     */
    settingAutoStartWebSocket,
    /**
     * The Switch auto time.
     */
    switch_auto_time,
    /**
     * The Switch reselect.
     */
    switch_reselect,
    /**
     * The Switch resize img.
     */
    switch_resize_img;
    /**
     * The Label switch black theme.
     */
    private TextView label_switch_Black_Theme,
    /**
     * The Label switch son.
     */
    label_switch_Son,
    /**
     * The Label setting auto start web socket.
     */
    labelSettingAutoStartWebSocket,
    /**
     * The Label eco batterie.
     */
    label_eco_batterie,
    /**
     * The Titre.
     */
    titre,
    /**
     * The Label refresh.
     */
    label_refresh,
    /**
     * The Label refresh time.
     */
    label_refresh_time,
    /**
     * The Label size import.
     */
    label_Size_import,
    /**
     * The Label reselect.
     */
    label_reselect,
    /**
     * The Label resize img.
     */
    label_resize_img,
    /**
     * The Label color accent.
     */
    labelColorAccent;
    /**
     * The Spinner.
     */
    private Spinner spinner;
    /**
     * The Color theme.
     */
    private CardView colorTheme;
    /**
     * The Size message.
     */
    private SeekBar SizeMessage;
    /**
     * The Ressource.
     */
    private String Ressource;
    /**
     * The Adapter.
     */
    private ArrayAdapter<CharSequence> adapter;
    /**
     * La couleur d'accent choisie dans le dialogue ; {@code null} tant qu'aucune n'a été choisie, pour que
     * fermer le dialogue sans choisir ne réenregistre rien.
     */
    @Nullable
    private Integer color;

    /**
     * On create view view.
     *
     * @param inflater           the inflater
     * @param container          the container
     * @param savedInstanceState the saved instance state
     * @return the view
     */
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);
        return inflater.inflate(R.layout.fragment_setting, container, false);
    }

    /**
     * On resume.
     */
    @Override
    public void onResume() {
        super.onResume();
        Time_spiner = 0;
        Size_spinner = 0;

        fonctionUserPreferences.ApplyThemeForView(getView().findViewById(R.id.scrollLayoutSetting), -1);

        titre = getView().findViewById(R.id.label_titre_General);
        fonctionUserPreferences.ApplyThemeForView(titre, -1);
        titre.setText(R.string.setting_title);

        label_refresh = getView().findViewById(R.id.Label_titre_General_eco_internet);
        fonctionUserPreferences.ApplyThemeForView(label_refresh, -1);
        label_refresh.setText(R.string.setting_title_eco_internet);

        Ressource = requireContext().getResources().getString(R.string.setting_label_refresh);
        label_refresh_time = getView().findViewById(R.id.label_refresh_time);
        refreshTimeLabel();

        Ressource = requireContext().getResources().getString(R.string.setting_label_Size_import);
        label_Size_import = getView().findViewById(R.id.text_size_import_m_g);

        label_Size_import.setText(MessageFormat.format("{0}{1}", Ressource, fonctionUserPreferences.getSizeImport()));
        SizeMessage = getView().findViewById(R.id.size_import_m_g);
        // le curseur va de 5 à 100 (100 par défaut)
        SizeMessage.setMin(5);
        SizeMessage.setProgress(fonctionUserPreferences.getSizeImport());
        spinner = getView().findViewById(R.id.spinner);
        adapter.setDropDownViewResource(R.layout.item_spiner);
        spinner.setAdapter(adapter);

        switch_Black_Theme = getView().findViewById(R.id.switch_setting_black_theme);
        switch_Black_Theme.setChecked(fonctionUserPreferences.isDarkTheme());
        label_switch_Black_Theme = getView().findViewById(R.id.label_switch_setting_black_theme);
        label_switch_Black_Theme.setText(R.string.setting_label_switch_1);

        labelColorAccent = getView().findViewById(R.id.label_color_theme);
        labelColorAccent.setText(R.string.setting_label_color_theme);

        colorTheme = getView().findViewById(R.id.colorTheme);
        fonctionUserPreferences.ApplyThemeForCardView(colorTheme, fonctionUserPreferences.getColorTheme());
        colorTheme.setOnClickListener(v -> new fonctionT8Dialog(getContext()).displayPickerColor(getActivity(), getView(), colorTheme, getContext().getResources().getIntArray(R.array.array_color_accent), this));

        switch_Son = getView().findViewById(R.id.switch_setting_son);
        switch_Son.setChecked(fonctionUserPreferences.getSon());
        label_switch_Son = getView().findViewById(R.id.label_switch_setting_son);
        label_switch_Son.setText(R.string.setting_label_switch_2);
        switch_resize_img = getView().findViewById(R.id.switch_setting_compression_image);
        switch_resize_img.setChecked(fonctionUserPreferences.getCompressImage());
        label_resize_img = getView().findViewById(R.id.label_switch_setting_compression_image);
        label_resize_img.setText(R.string.setting_title_resize_img);

        label_eco_batterie = getView().findViewById(R.id.label_titre_General_eco_baterie);
        fonctionUserPreferences.ApplyThemeForView(label_eco_batterie, -1);
        label_eco_batterie.setText(R.string.setting_title_eco_time);

        switch_auto_time = getView().findViewById(R.id.switch_setting_time);
        switch_auto_time.setChecked(fonctionUserPreferences.getAutoTime());
        TextView label_auto_time = getView().findViewById(R.id.Label_switch_setting_time);
        label_auto_time.setText(R.string.setting_label_switch_auto_time);

        settingAutoStartWebSocket = getView().findViewById(R.id.settingAutoStartWebSocket);
        settingAutoStartWebSocket.setChecked(fonctionUserPreferences.isStartWebSocket());
        labelSettingAutoStartWebSocket = getView().findViewById(R.id.labelSettingAutoStartWebSocket);
        labelSettingAutoStartWebSocket.setText(R.string.setting_label_switch_webSocket);

        switch_reselect = getView().findViewById(R.id.switch_setting_reselect);
        switch_reselect.setChecked(fonctionUserPreferences.getReselect());
        label_reselect = getView().findViewById(R.id.Label_switch_setting_reselect);
        label_reselect.setText(R.string.setting_label_reselect);

        initControl();
    }

    /**
     * On create.
     *
     * @param savedInstanceState the saved instance state
     */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        adapter = ArrayAdapter.createFromResource(getContext(), R.array.spiner_setting, R.layout.item_spiner);
    }

    /**
     * Le libellé de la période de rafraîchissement, relu à chaque changement du réglage.
     */
    private void refreshTimeLabel() {
        if (label_refresh_time == null || !isAdded()) return;
        // 0 : réglage jamais choisi, la période par défaut est de cinq minutes
        final int time = fonctionUserPreferences.getTimeRefresh() == 0 ? 300 : fonctionUserPreferences.getTimeRefresh();
        final String label = requireContext().getResources().getString(R.string.setting_label_refresh);
        label_refresh_time.setText(String.format("%s %s", label, DateUtils.formatElapsedTime(time)));
    }

    /**
     * Listener spinner.
     *
     * @param position the position
     */
    private void ListenerSpinner(int position) {
        switch (position) {
            default:
                Time_spiner = fonctionUserPreferences.getTimeRefresh();
                break;
            case 1:
                Time_spiner = 30;
                break;
            case 2:
                Time_spiner = 60;
                break;
            case 3:
                Time_spiner = 90;
                break;
            case 4:
                Time_spiner = 300;
                break;

        }
        if (Time_spiner != fonctionUserPreferences.getTimeRefresh()) {
            ListenerSubmit(enumSetting.timeSpinner, Time_spiner);
            refreshTimeLabel();
        }
    }

    /**
     * Listener submit.
     *
     * @param key   the key
     * @param value the value
     */
    private void ListenerSubmit(@NonNull enumSetting key, Object value) {
        if (key == enumSetting.design && fonctionUserPreferences.isDarkTheme() != (boolean) value ||
                enumSetting.colorTheme == key && fonctionUserPreferences.getColorTheme() != (int) value) {
            new fonctionT8Dialog(getContext()).popupSettingReload(getActivity(), true);
        }
        fonctionUserPreferences.enregistrement(getContext(), key, value);
    }

    /**
     * Init control.
     */
    private void initControl() {

        switch_Black_Theme.setOnClickListener(v -> ListenerSubmit(enumSetting.design, switch_Black_Theme.isChecked()));
        // la case est lue par getSon() : elle enregistre le réglage « son », pas « notificationExterne »
        switch_Son.setOnClickListener(v -> ListenerSubmit(enumSetting.son, switch_Son.isChecked()));
        switch_auto_time.setOnClickListener(v -> ListenerSubmit(enumSetting.autoTime, switch_auto_time.isChecked()));
        switch_reselect.setOnClickListener(v -> ListenerSubmit(enumSetting.reselect, switch_reselect.isChecked()));
        settingAutoStartWebSocket.setOnClickListener(v -> ListenerSubmit(enumSetting.startAutoWebSocket, settingAutoStartWebSocket.isChecked()));
        switch_resize_img.setOnClickListener(v -> ListenerSubmit(enumSetting.compressImage, switch_resize_img.isChecked()));
        SizeMessage.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            int progressChangedValue = SizeMessage.getProgress();

            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                progressChangedValue = progress;
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                Size_spinner = progressChangedValue;
                label_Size_import.setText(MessageFormat.format("{0}{1}", Ressource, Size_spinner));
                // la taille d'import, pas la période de rafraîchissement : le curseur écrasait celle-ci
                ListenerSubmit(enumSetting.sizeImport, Size_spinner);
            }
        });
        spinner.setOnItemSelectedListener(new OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                ListenerSpinner(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {

            }
        });
    }

    /**
     * Interface picker color.
     *
     * @param color the color
     */
    @Override
    public void interfacePickerColor(int color) {
        this.color = color;
        fonctionUserPreferences.ApplyThemeForCardView(colorTheme, color);
    }

    /**
     * Interface picker close.
     */
    @Override
    public void interfacePickerClose() {
        // fermé sans choix : la couleur n'a pas changé, rien à enregistrer (ni dialogue « recharger »)
        final Integer chosen = color;
        if (chosen != null && chosen != fonctionUserPreferences.getColorTheme()) {
            ListenerSubmit(enumSetting.colorTheme, chosen);
        }
    }
}
