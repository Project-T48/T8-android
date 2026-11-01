package com.project_t48.t8.settings;

import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.SeekBarPreference;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.interfaces.interfacePickerColor;

/**
 * L'écran des réglages : thème, couleur d'accent, son, compression des images, période de
 * rafraîchissement, démarrage du service, temps dynamique, taille d'importation, resélection.
 *
 * <p>Les préférences sont décrites par {@code res/xml/preferences.xml} et lisent et écrivent
 * {@code setting.json} par {@link SettingsDataStore}. Chaque changement s'écrit tout de suite, une
 * préférence à la fois, sur le fil d'affichage : c'est ce que faisait chaque case de l'ancien écran, et
 * il n'y a donc ni sauvegarde à la sortie ni fil à part.
 *
 * <p>Ce que l'écran garde en propre : la fenêtre « relancer l'application » quand le thème ou la couleur
 * d'accent changent (ils ne s'appliquent qu'au prochain lancement), et les deux titres qui disent leur
 * valeur (la fréquence d'actualisation et la taille d'importation).
 */
public class SettingsFragment extends PreferenceFragmentCompat {

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        // le magasin avant les préférences : elles lisent leur valeur en s'attachant à la hiérarchie
        getPreferenceManager().setPreferenceDataStore(SettingsDataStore.create(requireContext()));
        setPreferencesFromResource(R.xml.preferences, rootKey);

        dropIconSpace(getPreferenceScreen());
        askRestartWhenChanged(SettingsDataStore.DARK_THEME);
        bindAccentColor();
        bindRefreshPeriod();
        bindSizeImport();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // l'écran principal est blanc dans les deux thèmes (backround_round) : sans surface à lui, le texte clair
        // du thème sombre s'y lirait blanc sur blanc ; l'ancien écran posait une surface teintée sous ses cases
        view.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.t8_surface));
    }

    /**
     * Aucune ligne n'a d'icône : la place qu'une grande largeur d'écran leur réserve irait en marge vide.
     */
    private static void dropIconSpace(@NonNull PreferenceGroup group) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            final Preference preference = group.getPreference(i);
            preference.setIconSpaceReserved(false);
            if (preference instanceof PreferenceGroup) dropIconSpace((PreferenceGroup) preference);
        }
    }

    /**
     * Le thème et la couleur d'accent ne s'appliquent qu'au lancement suivant : le changement propose de
     * relancer, avant d'être écrit (l'écran peut aussi être quitté sans suite).
     */
    private void askRestartWhenChanged(@NonNull String key) {
        final Preference preference = findPreference(key);
        if (preference != null) preference.setOnPreferenceChangeListener((changed, value) -> askRestart());
    }

    private boolean askRestart() {
        // le sélecteur de couleurs peut se fermer après que l'écran est parti : plus d'activité où poser la fenêtre
        if (isAdded()) new fonctionT8Dialog(requireContext()).popupSettingReload(requireActivity(), true);
        return true;
    }

    private void bindAccentColor() {
        final AccentColorPreference accent = findPreference(SettingsDataStore.ACCENT_COLOR);
        if (accent == null) return;

        accent.setOpener(anchor -> {
            final int[] palette = getResources().getIntArray(R.array.array_color_accent);
            new fonctionT8Dialog(requireContext()).displayPickerColor(requireActivity(), requireView(), anchor, palette,
                    new interfacePickerColor() {
                        /** La dernière couleur touchée ; {@code null} tant que le sélecteur n'a rien reçu. */
                        @Nullable
                        private Integer touched;

                        @Override
                        public void interfacePickerColor(int color) {
                            touched = color;
                            accent.preview(color);
                        }

                        @Override
                        public void interfacePickerClose() {
                            accent.choose(touched);
                        }
                    });
        });
        accent.setOnPreferenceChangeListener((changed, value) -> askRestart());
    }

    /**
     * Le titre de la période est la phrase « Fréquence d'actualisation définie sur … » : il se relit à chaque
     * changement (FR-42). Les libellés et les valeurs viennent de deux tableaux de ressources parallèles
     * (FR-43), et la boîte de choix coche la période actuelle.
     */
    private void bindRefreshPeriod() {
        final ListPreference period = findPreference(SettingsDataStore.REFRESH_PERIOD);
        if (period == null) return;

        showRefresh(period, period.getValue());
        period.setOnPreferenceChangeListener((changed, value) -> {
            showRefresh(period, (String) value);
            return true;
        });
    }

    private void showRefresh(@NonNull ListPreference period, @Nullable String seconds) {
        if (seconds == null) return;

        final String text = getString(R.string.setting_label_refresh, DateUtils.formatElapsedTime(Long.parseLong(seconds)));
        period.setTitle(text);
        // la boîte de choix a été créée sans titre, avant que la phrase existe
        period.setDialogTitle(text);
    }

    /**
     * Le titre de la taille d'importation dit sa valeur actuelle ; le curseur ne l'écrit qu'au relâchement.
     */
    private void bindSizeImport() {
        final SeekBarPreference size = findPreference(SettingsDataStore.SIZE_IMPORT);
        if (size == null) return;

        size.setTitle(getString(R.string.setting_label_size_import, size.getValue()));
        size.setOnPreferenceChangeListener((changed, value) -> {
            size.setTitle(getString(R.string.setting_label_size_import, (Integer) value));
            return true;
        });
    }
}
