package com.project_t48.t8.settings;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.client.AppAccount;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.SeekBarPreference;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.T9Switch;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.design.LookChange;

/**
 * L'écran des réglages : thème, couleur d'accent, son, compression des images, période de
 * rafraîchissement, démarrage du service, temps dynamique, taille d'importation, resélection.
 *
 * <p>Les préférences sont décrites par {@code res/xml/preferences.xml} et lisent et écrivent
 * {@code setting.json} par {@link SettingsDataStore}. Chaque changement s'écrit tout de suite, une
 * préférence à la fois, sur le fil d'affichage : c'est ce que faisait chaque case de l'ancien écran, et
 * il n'y a donc ni sauvegarde à la sortie ni fil à part.
 *
 * <p>Ce que l'écran garde en propre : le thème et l'ambiance s'appliquent dès qu'ils sont choisis ({@link LookChange} ;
 * titulaire, 2026-12-06 : plus de redémarrage), et les deux titres qui disent leur valeur (la fréquence d'actualisation
 * et la taille d'importation).
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 6; owner, 2026-12-01: « Cartes par section »): each section is a glass card
 * under the pill of its title ({@link SettingsCards}), every switch is the switch of T9, a list opens as a bottom panel
 * with the wave and a text to type as a wave window; no dialog of the preference library is left.
 */
public class SettingsFragment extends PreferenceFragmentCompat {

    private SettingsDataStore store;

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        // le magasin avant les préférences : elles lisent leur valeur en s'attachant à la hiérarchie
        store = SettingsDataStore.create(requireContext());
        getPreferenceManager().setPreferenceDataStore(store);
        setPreferencesFromResource(R.xml.preferences, rootKey);

        dress(getPreferenceScreen());
        applyWhenChanged(SettingsDataStore.THEME_MODE);
        bindAmbiance();
        bindRefreshPeriod();
        bindReconnectDelay();
        bindDelivery();
        bindSizeImport();
        bindWeakAlerts();
        bindCity();
        bindHiddenFromSearch();
        bindReport();
        bindMoveAccount();
        bindExport();
    }

    /** « Exporter mes groupes » (owner, 2026-11-30; HiF EXPORT.md): the zip of the account's groups. */
    private void bindExport() {
        final Preference export = findPreference("setting_export_groups");
        if (export == null) return;
        export.setOnPreferenceClickListener(clicked -> {
            startActivity(com.project_t48.t8.export.activityGroupExport.intent(requireContext()));
            return true;
        });
    }

    /** « Serveurs » (owner, 2026-11-22): the same screen as the drawer's, the move to another main server in it. */
    private void bindMoveAccount() {
        final Preference move = findPreference("setting_move_account");
        if (move == null) return;
        move.setOnPreferenceClickListener(clicked -> {
            startActivity(com.project_t48.t8.identity.activityServers.intent(requireContext()));
            return true;
        });
    }

    /** « Signaler un problème » (owner, 2026-11-16): the report without a screenshot; a shake joins one. */
    private void bindReport() {
        final Preference report = findPreference("setting_report_problem");
        if (report == null) return;
        report.setOnPreferenceClickListener(clicked -> {
            startActivity(com.project_t48.t8.report.activityBugReport.intent(requireContext(), null));
            return true;
        });
    }

    // ------------------------------------------------------------------ the city (HiF CARTE.md §3.1)

    private static final String SHARE_CITY = "setting_share_city";
    private static final String MY_CITY = "setting_my_city";
    private static final String HIDDEN_FROM_SEARCH = "setting_hidden_from_search";

    /**
     * « Me cacher de la recherche de personnes » (HiF SUIVIS-ESPACES.md S1, S2): kept by HiF, read from it at each
     * opening; a hidden account stays found by its exact identifier. On the main server's account.
     */
    private void bindHiddenFromSearch() {
        final androidx.preference.SwitchPreferenceCompat hidden = findPreference(HIDDEN_FROM_SEARCH);
        if (hidden == null) return;
        final android.content.Context app = requireContext().getApplicationContext();
        hidden.setOnPreferenceChangeListener((changed, value) -> {
            final boolean wanted = Boolean.TRUE.equals(value);
            hidden.setEnabled(false);
            cityWorker.execute(() -> {
                final com.projectt48.T7.records.result<String> done = com.project_t48.t8.client.t8Client.get(app)
                        .users().updateProfile(com.project_t48.t8.fonction.fonctionUserPreferences.getIdUserCurrent(),
                                com.projectt48.T6.enums.enumRefUserUpdate.hiddenFromSearch, String.valueOf(wanted));
                final boolean written = done.successful() && "true".equals(done.value());
                android.util.Log.i(com.project_t48.t8.people.PeopleLook.TAG, "caché de la recherche : " + wanted + " → "
                        + (done.successful() ? done.value() : "échec " + done.reason()));
                showHidden(hidden, written ? wanted : !wanted, !written);
            });
            // written once HiF answered
            return false;
        });
        hidden.setEnabled(false);
        cityWorker.execute(() -> {
            final com.projectt48.T7.records.result<com.projectt48.T6.model.modelUserExtra> read =
                    com.project_t48.t8.client.t8Client.get(app).accounts().profile();
            if (!read.successful() || read.value() == null) {
                android.util.Log.w(com.project_t48.t8.people.PeopleLook.TAG, "réglage « caché » non lu : " + read.reason());
            }
            showHidden(hidden, read.successful() && read.value() != null && read.value().isHiddenFromSearch(),
                    false);
        });
    }

    private void showHidden(@NonNull androidx.preference.SwitchPreferenceCompat hidden, boolean on, boolean failed) {
        if (!isAdded()) return;
        requireActivity().runOnUiThread(() -> {
            if (!isAdded()) return;
            hidden.setEnabled(true);
            hidden.setChecked(on);
            hidden.setSummary(on ? R.string.setting_hidden_from_search_summary_on
                    : R.string.setting_hidden_from_search_summary_off);
            if (failed) {
                fonctionSnackBarService.make(requireContext(), R.string.setting_hidden_from_search_failed,
                        Snackbar.LENGTH_SHORT).show();
            }
        });
    }
    private final java.util.concurrent.ExecutorService cityWorker = java.util.concurrent.Executors.newSingleThreadExecutor();

    /**
     * « Partager ma ville »: kept by HiF, read from it at each opening. It needs the map offered by the HiF and the
     * right « contenus complexes »; otherwise the switch stays off and says why.
     */
    private void bindCity() {
        final androidx.preference.SwitchPreferenceCompat share = findPreference(SHARE_CITY);
        final Preference mine = findPreference(MY_CITY);
        if (share == null || mine == null) return;
        final android.content.Context app = requireContext().getApplicationContext();
        if (!com.project_t48.t8.fonction.InstanceContents.mapOffered(app)) {
            share.setEnabled(false);
            share.setSummary(R.string.setting_share_city_disabled);
            return;
        }
        if (!com.projectt48.T7.map.CityRules.allowed(AppAccount.state().rights())) {
            share.setEnabled(false);
            share.setSummary(R.string.setting_share_city_complex);
            return;
        }
        share.setOnPreferenceChangeListener((changed, value) -> {
            final boolean wanted = Boolean.TRUE.equals(value);
            share.setEnabled(false);
            cityWorker.execute(() -> {
                final com.projectt48.T7.records.result<com.projectt48.T6.model.modelCity> done = com.project_t48.t8.client.t8Client
                        .get(app).maps().shareMyCity(com.project_t48.t8.fonction.fonctionUserPreferences.getIdUserCurrent(), wanted);
                if (cityRefused(app, share, done, "updateMyCity")) return;
                showCity(share, mine, done.successful() ? done.value() : null, !done.successful());
            });
            // written once HiF answered
            return false;
        });
        share.setEnabled(false);
        cityWorker.execute(() -> {
            final com.projectt48.T7.records.result<com.projectt48.T6.model.modelCity> read = com.project_t48.t8.client.t8Client
                    .get(app).maps().myCity(com.project_t48.t8.fonction.fonctionUserPreferences.getIdUserCurrent());
            if (cityRefused(app, share, read, "selectMyCity")) return;
            showCity(share, mine, read.successful() ? read.value() : null, false);
        });
    }

    /**
     * HiF refused « Partager ma ville » for a reason of its own: its map switched off since the start ({@code disabled},
     * kept so that nothing leads to the map any more), or the purchase « contenus complexes » missing ({@code complex}).
     * The switch then stays off and says why, as when T8 knew it before asking (BUGS-2026-12-01.md §2, Logcat
     * {@code T8Location}).
     *
     * @return true when the answer was one of those refusals, shown here
     */
    private boolean cityRefused(@NonNull android.content.Context app,
                                @NonNull androidx.preference.SwitchPreferenceCompat share,
                                @NonNull com.projectt48.T7.records.result<com.projectt48.T6.model.modelCity> answer,
                                @NonNull String route) {
        if (answer.successful()) return false;
        final String reason = answer.reason();
        final int why;
        if (com.project_t48.t8.fonction.InstanceContents.REASON_DISABLED.equals(reason)) {
            com.project_t48.t8.fonction.InstanceContents.mapRefused(app, "", route);
            why = R.string.setting_share_city_disabled;
        } else if (com.projectt48.T7.api.maps.REASON_COMPLEX.equals(reason)) {
            why = R.string.setting_share_city_complex;
        } else {
            android.util.Log.w(com.project_t48.t8.fonction.InstanceContents.TAG,
                    "« " + route + " » (Partager ma ville) refusé : « " + reason + " »");
            return false;
        }
        android.util.Log.i(com.project_t48.t8.fonction.InstanceContents.TAG,
                "« " + route + " » (Partager ma ville) refusé : « " + reason + " » : l'interrupteur reste coupé");
        if (!isAdded()) return true;
        requireActivity().runOnUiThread(() -> {
            if (!isAdded()) return;
            share.setChecked(false);
            share.setEnabled(false);
            share.setSummary(why);
        });
        return true;
    }

    private void showCity(@NonNull androidx.preference.SwitchPreferenceCompat share, @NonNull Preference mine,
                          @Nullable com.projectt48.T6.model.modelCity city, boolean failed) {
        if (!isAdded()) return;
        requireActivity().runOnUiThread(() -> {
            if (!isAdded()) return;
            share.setEnabled(true);
            if (failed) {
                fonctionSnackBarService.make(requireContext(), R.string.setting_share_city_failed,
                        Snackbar.LENGTH_SHORT).show();
                return;
            }
            final boolean shared = city != null && city.isShared();
            share.setChecked(shared);
            if (!shared) {
                share.setSummary(R.string.setting_share_city_summary_off);
            } else if (city.isLocated()) {
                share.setSummary(getString(R.string.setting_share_city_summary_on,
                        com.projectt48.T7.map.CityRules.label(city)));
            } else {
                share.setSummary(R.string.setting_share_city_summary_unknown);
            }
            mine.setVisible(com.projectt48.T7.map.CityRules.shows(city));
            mine.setSummary(com.projectt48.T7.map.CityRules.label(city));
            mine.setOnPreferenceClickListener(clicked -> {
                com.project_t48.t8.map.CityDialog.show(requireContext(), getString(R.string.setting_my_city), city, null);
                return true;
            });
        });
    }

    @Override
    public void onDestroy() {
        cityWorker.shutdownNow();
        super.onDestroy();
    }

    /** Le serveur apprend tout de suite si cette session veut encore les alertes faibles. */
    private void bindWeakAlerts() {
        final Preference weak = findPreference(SettingsDataStore.WEAK_ALERTS);
        if (weak == null) return;
        weak.setOnPreferenceChangeListener((changed, value) -> {
            com.project_t48.t8.webSocket.webSocketHiF.sendAlertSubscriptions(Boolean.TRUE.equals(value));
            return true;
        });
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // the page of the web shows behind the cards, as on every v2 screen: no surface of its own any more
        setDivider(null);
        final RecyclerView list = getListView();
        list.setClipToPadding(false);
        list.addItemDecoration(new SettingsCards(view.getContext()));
        list.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
            @Override
            public void onChildViewAttachedToWindow(@NonNull View row) {
                dressRow(row);
            }

            @Override
            public void onChildViewDetachedFromWindow(@NonNull View row) {
            }
        });
    }

    /**
     * Dresses a row once (a recycled row keeps its dress): the pill of a title, the switch of T9, a slider in the
     * ambiance.
     */
    private static void dressRow(@NonNull View row) {
        if (row.getTag(R.id.settings_dressed) != null) return;
        row.setTag(R.id.settings_dressed, Boolean.TRUE);
        final Look look = Look.of(row.getContext());
        if (SettingsCards.isTitle(row)) {
            final TextView title = row.findViewById(android.R.id.title);
            if (title != null) title.setBackground(look.micro(true));
            return;
        }
        final View toggle = row.findViewById(androidx.preference.R.id.switchWidget);
        if (toggle instanceof SwitchCompat switchCompat) T9Switch.dress(switchCompat);
        final View slider = row.findViewById(androidx.preference.R.id.seekbar);
        if (slider instanceof SeekBar seekBar) {
            final ColorStateList accent = ColorStateList.valueOf(look.ambiance().accent());
            seekBar.setProgressTintList(accent);
            seekBar.setThumbTintList(accent);
        }
    }

    /**
     * Aucune ligne n'a d'icône : la place qu'une grande largeur d'écran leur réserve irait en marge vide. Each row takes
     * the layout of v2: a section its pill, a slider its own, every other row {@code pref_v2_row}.
     */
    private static void dress(@NonNull PreferenceGroup group) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            final Preference preference = group.getPreference(i);
            preference.setIconSpaceReserved(false);
            if (preference instanceof PreferenceCategory) {
                preference.setLayoutResource(R.layout.pref_v2_category);
            } else if (preference instanceof SeekBarPreference) {
                preference.setLayoutResource(R.layout.pref_v2_seekbar);
            } else {
                preference.setLayoutResource(R.layout.pref_v2_row);
            }
            if (preference instanceof PreferenceGroup) dress((PreferenceGroup) preference);
        }
    }

    /**
     * The choices of a list in a bottom panel with the wave, the current one bordered by the ambiance. The change goes
     * through the preference's listener first, as the dialogs of the library did.
     */
    @Override
    public void onDisplayPreferenceDialog(@NonNull Preference preference) {
        if (preference instanceof ListPreference list) {
            choose(list);
        } else {
            super.onDisplayPreferenceDialog(preference);
        }
    }

    private void choose(@NonNull ListPreference list) {
        final CharSequence[] entries = list.getEntries();
        final CharSequence[] values = list.getEntryValues();
        if (entries == null || values == null) return;
        final CharSequence title = list.getDialogTitle() != null ? list.getDialogTitle() : list.getTitle();
        final WaveWindow sheet = WaveWindow.sheet(requireContext()).title(title != null ? title : "");
        final String current = list.getValue();
        for (int i = 0; i < Math.min(entries.length, values.length); i++) {
            final String value = values[i].toString();
            final boolean chosen = value.equals(current);
            final Button choice = sheet.action(entries[i], chosen ? WaveWindow.Kind.MAIN : WaveWindow.Kind.NEUTRAL,
                    shown -> {
                        shown.dismiss();
                        if (!value.equals(list.getValue()) && list.callChangeListener(value)) list.setValue(value);
                    });
            if (chosen) choice.setContentDescription(getString(R.string.setting_choice_current, entries[i]));
        }
        sheet.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        sheet.show("réglages : " + list.getKey());
    }

    /**
     * The theme applies as soon as it is chosen (owner, 2026-12-06: « le rendre vraiment fonctionnel », no more restart).
     * The listener runs before the value is written: the look is applied once it is.
     */
    private void applyWhenChanged(@NonNull String key) {
        final Preference preference = findPreference(key);
        if (preference == null) return;
        preference.setOnPreferenceChangeListener((changed, value) -> {
            T8Context.getHandler().post(() -> applyLook("thème"));
            return true;
        });
    }

    private void applyLook(@NonNull String what) {
        // a window may close after the screen left: no screen to draw again, the next one reads the setting anyway
        final android.app.Activity activity = getActivity();
        if (isAdded() && activity != null) LookChange.apply(activity, what);
    }

    /**
     * « Ambiance » (part 6, owner 2026-12-01): the couple dark/light in its window; once kept, the row shows it and the
     * look applies at once (owner, 2026-12-06: no more restart).
     */
    private void bindAmbiance() {
        final AmbiancePreference ambiance = findPreference("setting_ambiance");
        if (ambiance == null) return;
        ambiance.setOnPreferenceClickListener(clicked -> {
            AmbianceWindow.show(requireContext(), () -> {
                ambiance.show();
                applyLook("ambiance");
            });
            return true;
        });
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

    /** What holds back the notifications of T8 on this phone: read again each time the screen comes back. */
    @Override
    public void onResume() {
        super.onResume();
        showDelivery();
    }

    private void bindDelivery() {
        final Preference delivery = findPreference("setting_delivery");
        if (delivery == null) return;
        delivery.setOnPreferenceClickListener(clicked -> {
            final java.util.List<com.project_t48.t8.notify.DeliveryCheck.Cause> causes =
                    com.project_t48.t8.notify.DeliveryCheck.lasting(
                            com.project_t48.t8.notify.DeliveryCheck.causes(requireContext()));
            try {
                startActivity(com.project_t48.t8.notify.DeliveryCheck.settings(requireContext(), causes));
            } catch (android.content.ActivityNotFoundException e) {
                // a phone without that page: the page of T8 in Android's settings
                startActivity(com.project_t48.t8.notify.DeliveryCheck.settings(requireContext(), java.util.List.of()));
            }
            return true;
        });
    }

    private void showDelivery() {
        final Preference delivery = findPreference("setting_delivery");
        if (delivery == null || getContext() == null) return;
        final java.util.List<com.project_t48.t8.notify.DeliveryCheck.Cause> causes =
                com.project_t48.t8.notify.DeliveryCheck.lasting(
                        com.project_t48.t8.notify.DeliveryCheck.causes(requireContext()));
        if (causes.isEmpty()) {
            delivery.setSummary(R.string.setting_delivery_ok);
            return;
        }
        final java.util.List<String> names = new java.util.ArrayList<>();
        for (com.project_t48.t8.notify.DeliveryCheck.Cause cause : causes) {
            names.add(getString(switch (cause) {
                case NOTIFICATIONS_OFF -> R.string.setting_delivery_notifications_off;
                case MESSAGES_OFF -> R.string.setting_delivery_messages_off;
                case BATTERY_OPTIMISED -> R.string.setting_delivery_battery;
                case BACKGROUND_RESTRICTED -> R.string.setting_delivery_background;
                case RARE_BUCKET -> R.string.setting_delivery_bucket;
                default -> R.string.setting_delivery_data_saver;
            }));
        }
        delivery.setSummary(getString(R.string.setting_delivery_found, String.join(", ", names)));
    }

    /** The wait between two tries to reach the server again: its title carries its value, like the period. */
    private void bindReconnectDelay() {
        final ListPreference delay = findPreference(SettingsDataStore.RECONNECT_DELAY);
        if (delay == null) return;
        showReconnect(delay, delay.getValue());
        delay.setOnPreferenceChangeListener((changed, value) -> {
            showReconnect(delay, (String) value);
            return true;
        });
    }

    private void showReconnect(@NonNull ListPreference delay, @Nullable String seconds) {
        if (seconds == null) return;
        final long value;
        try {
            value = Long.parseLong(seconds.trim());
        } catch (NumberFormatException e) {
            return;
        }
        final String text = getString(R.string.setting_label_reconnect, DateUtils.formatElapsedTime(value));
        delay.setTitle(text);
        delay.setDialogTitle(text);
    }

    private void showRefresh(@NonNull ListPreference period, @Nullable String seconds) {
        if (seconds == null) return;
        final long value;
        try {
            value = Long.parseLong(seconds.trim());
        } catch (NumberFormatException e) {
            // une valeur gardée illisible (ancien format) ne doit pas empêcher d'ouvrir les réglages
            return;
        }

        final String text = getString(R.string.setting_label_refresh, DateUtils.formatElapsedTime(value));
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
