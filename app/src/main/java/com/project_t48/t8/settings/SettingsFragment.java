package com.project_t48.t8.settings;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.client.AppAccount;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.InputType;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.preference.EditTextPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.SeekBarPreference;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.client.sessionLogout;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.T9Switch;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.enumClass.enumUrlBase;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;

/**
 * L'écran des réglages : thème, couleur d'accent, son, compression des images, période de
 * rafraîchissement, démarrage du service, temps dynamique, taille d'importation, resélection.
 *
 * <p>Les préférences sont décrites par {@code res/xml/preferences.xml} et lisent et écrivent
 * {@code setting.json} par {@link SettingsDataStore}. Chaque changement s'écrit tout de suite, une
 * préférence à la fois, sur le fil d'affichage : c'est ce que faisait chaque case de l'ancien écran, et
 * il n'y a donc ni sauvegarde à la sortie ni fil à part.
 *
 * <p>Ce que l'écran garde en propre : la fenêtre « relancer l'application » quand le thème ou l'ambiance
 * changent (ils ne s'appliquent qu'au prochain lancement), et les deux titres qui disent leur
 * valeur (la fréquence d'actualisation et la taille d'importation).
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
        askRestartWhenChanged(SettingsDataStore.THEME_MODE);
        bindAmbiance();
        bindRefreshPeriod();
        bindSizeImport();
        bindServer();
        bindWeakAlerts();
        bindCity();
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
        final com.projectt48.T6.model.modelCircleRights rights = AppAccount.state().rights();
        if (rights == null || !rights.complexContent()) {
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
                        com.project_t48.t8.map.CityRules.label(city)));
            } else {
                share.setSummary(R.string.setting_share_city_summary_unknown);
            }
            mine.setVisible(com.project_t48.t8.map.CityRules.shows(city));
            mine.setSummary(com.project_t48.t8.map.CityRules.label(city));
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
     * The choices of a list in a bottom panel with the wave, the current one bordered by the ambiance; a text to type
     * in a wave window. The change goes through the preference's listener first, as the dialogs of the library did:
     * the screen may refuse it (a change of server asks first and writes itself).
     */
    @Override
    public void onDisplayPreferenceDialog(@NonNull Preference preference) {
        if (preference instanceof ListPreference list) {
            choose(list);
        } else if (preference instanceof EditTextPreference text) {
            type(text);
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
        sheet.action(android.R.string.cancel, WaveWindow.Kind.NEUTRAL, null);
        sheet.show("réglages : " + list.getKey());
    }

    private void type(@NonNull EditTextPreference text) {
        final CharSequence title = text.getDialogTitle() != null ? text.getDialogTitle() : text.getTitle();
        final WaveWindow window = WaveWindow.create(requireContext()).title(title != null ? title : "");
        if (text.getDialogMessage() != null) window.message(text.getDialogMessage());
        // the only text of the settings is the address of a server of one's own
        final EditText field = window.field(R.string.setting_server_custom_hint, text.getText(),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        window.action(R.string.setting_text_save, WaveWindow.Kind.MAIN, shown -> {
            shown.dismiss();
            final String typed = field.getText().toString();
            if (text.callChangeListener(typed)) text.setText(typed);
        });
        window.action(android.R.string.cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("réglages : " + text.getKey());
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
        if (isAdded()) new fonctionT8Dialog(requireContext()).popupSettingReload(requireActivity());
        return true;
    }

    /**
     * « Ambiance » (part 6, owner 2026-12-01): the couple dark/light in its window; once kept, the row shows it and the
     * screen offers to restart, as for the accent colour of before.
     */
    private void bindAmbiance() {
        final AmbiancePreference ambiance = findPreference("setting_ambiance");
        if (ambiance == null) return;
        ambiance.setOnPreferenceClickListener(clicked -> {
            AmbianceWindow.show(requireContext(), () -> {
                ambiance.show();
                askRestart();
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
     * Le choix du serveur : l'un des serveurs de T8, ou celui que l'utilisateur héberge lui-même.
     *
     * <p>Changer de serveur déconnecte : un jeton de session n'a de sens que pour le serveur qui l'a émis, et
     * l'envoyer à un autre le lui remettrait. Le changement passe donc par une confirmation, et ne s'écrit
     * qu'une fois la session fermée ; les préférences ne l'écrivent jamais d'elles-mêmes (leurs écouteurs rendent
     * {@code false}) — c'est ce fragment qui écrit, dans l'ordre : déconnexion, nouveau serveur, retour à
     * l'écran de connexion.
     *
     * <p>L'adresse personnalisée se vérifie avant d'être gardée ({@link ServerAddress}) et se garde ramenée à
     * {@code https://hôte[:port]/}. Tant qu'elle n'est pas le serveur en service, elle se modifie sans rien
     * demander ; quand elle l'est, elle se change comme un changement de serveur.
     */
    private void bindServer() {
        final ListPreference server = findPreference(SettingsDataStore.SERVER);
        final EditTextPreference custom = findPreference(SettingsDataStore.SERVER_CUSTOM);
        if (server == null || custom == null) return;

        // typed in a wave window (onDisplayPreferenceDialog): an address, its hint, one line
        showCustomAddress(custom);
        server.setOnPreferenceChangeListener((changed, value) -> chooseServer((String) value));
        custom.setOnPreferenceChangeListener((changed, value) -> typeAddress(custom, (String) value));
    }

    private void showCustomAddress(@NonNull EditTextPreference custom) {
        final String address = store.customServer();
        custom.setSummary(address == null || address.isEmpty()
                ? getString(R.string.setting_server_custom_none) : ServerAddress.authority(address));
    }

    /**
     * Le serveur choisi dans la liste. Toujours {@code false} : l'écriture, s'il y en a une, est faite par
     * {@link #signOutThen}.
     */
    private boolean chooseServer(@NonNull String value) {
        final enumUrlBase target = enumUrlBase.valueOf(value);
        if (target == store.server()) return false;

        String customUrl = null;
        if (target == enumUrlBase.custom) {
            customUrl = ServerAddress.check(store.customServer()).url();
            if (customUrl == null) {
                // un serveur à soi sans adresse : on dit où la saisir, on ne change rien
                fonctionSnackBarService.make(requireContext(), R.string.setting_server_needs_address, Snackbar.LENGTH_LONG).show();
                return false;
            }
        }
        confirmSwitch(customUrl, () -> store.putString(SettingsDataStore.SERVER, target.name()));
        return false;
    }

    /**
     * L'adresse saisie pour le serveur personnalisé. Toujours {@code false} : elle est gardée ici, ramenée à sa
     * forme (le texte affiché par la boîte est mis à jour avec).
     */
    private boolean typeAddress(@NonNull EditTextPreference custom, @NonNull String typed) {
        final boolean inUse = store.server() == enumUrlBase.custom;

        if (typed.trim().isEmpty()) {
            if (inUse) {
                fonctionSnackBarService.make(requireContext(), R.string.setting_server_custom_in_use, Snackbar.LENGTH_LONG).show();
                return false;
            }
            custom.setText("");
            showCustomAddress(custom);
            return false;
        }

        final ServerAddress.Result address = ServerAddress.check(typed);
        if (!address.valid()) {
            fonctionSnackBarService.make(requireContext(), ServerProblemText.of(address.problem()), Snackbar.LENGTH_LONG).show();
            return false;
        }
        if (address.url().equals(store.customServer())) return false;

        if (inUse) {
            confirmSwitch(address.url(), () -> store.putString(SettingsDataStore.SERVER_CUSTOM, address.url()));
        } else {
            custom.setText(address.url());
            showCustomAddress(custom);
        }
        return false;
    }

    /**
     * Demande confirmation avant de changer de serveur. Le message dit qu'on sera déconnecté, et, pour un serveur
     * personnalisé ({@code customUrl} non nul), lequel et ce que cela suppose.
     */
    private void confirmSwitch(@Nullable String customUrl, @NonNull Runnable save) {
        final Activity activity = requireActivity();
        final CharSequence message = customUrl == null
                ? getString(R.string.setting_server_switch_message)
                : getString(R.string.setting_server_switch_message_custom, ServerAddress.authority(customUrl));
        fonctionModificationInterface.DisplayDialog(activity, new fonctionT8Dialog(activity).Popup_QuitteAction(
                activity, R.string.setting_server_switch_title, message, R.string.setting_server_switch_yes,
                R.string.setting_server_switch_no, () -> signOutThen(activity, save)));
    }

    /**
     * Ferme la session, écrit le réglage, puis rend la main à l'écran de connexion. Dans cet ordre : la session
     * du serveur quitté ne doit plus exister quand le suivant devient celui qu'on appelle.
     */
    private void signOutThen(@NonNull Activity activity, @NonNull Runnable save) {
        sessionLogout.run(activity);
        save.run();
        sessionLogout.returnToLogin(activity);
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
