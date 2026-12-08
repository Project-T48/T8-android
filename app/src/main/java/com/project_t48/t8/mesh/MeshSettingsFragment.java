package com.project_t48.t8.mesh;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.project_t48.t8.R;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.PillTabs;
import com.project_t48.t8.design.StateBanner;
import com.project_t48.t8.design.T9Switch;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.notify.Channels;
import com.project_t48.t8.notify.T8Channel;
import com.projectt48.T6.model.mesh.modelMeshCharter;
import com.projectt48.T7.part.meshNetwork;
import com.projectt48.T7.vigil.Vigil;

/**
 * The page « Réglages » of the ephemeral section (owner, 2026-12-08: « Autoriser le direct, Notifications, Qui peut
 * m'inviter »). Every setting is this phone's, kept by {@link MeshHost}: the direct links (here only now, no longer on
 * « Créer » nor on the group), who may invite (T7 1.31.0: no one declines every new invitation at once), and what the
 * notification bar tells; the sound and the vibration stay those of the Android channel « Messages » (part 10: five
 * channels and the permanent one, the ephemeral group shares « Messages » with the groups).
 */
public class MeshSettingsFragment extends Fragment {

    private static final String TAG = "T8MeshSettings";
    /** The pill « Tout le monde »; the second is « Personne ». */
    private static final int EVERYONE = 0;

    private StateBanner channelState;
    private android.widget.CheckBox fallback;
    private TextView inviteNote;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        final View view = inflater.inflate(R.layout.fragment_mesh_settings, container, false);
        final Look look = Look.of(requireContext());
        view.findViewById(R.id.mesh_settings_direct_card).setBackground(look.card(false));
        view.findViewById(R.id.mesh_settings_invite_card).setBackground(look.card(false));
        view.findViewById(R.id.mesh_settings_notify_card).setBackground(look.card(false));

        final SwitchCompat direct = view.findViewById(R.id.mesh_settings_direct);
        T9Switch.dress(direct);
        final boolean directOn = MeshHost.allowDirect(requireContext());
        direct.setChecked(directOn);
        // the small box under the direct (owner, 2026-12-08): the relay when the direct cannot be made, else never
        fallback = view.findViewById(R.id.mesh_settings_fallback);
        com.project_t48.t8.design.CheckChip.dress(fallback);
        fallback.setChecked(MeshHost.relayFallback(requireContext()));
        fallback.setVisibility(directOn ? View.VISIBLE : View.GONE);
        fallback.setOnCheckedChangeListener((button, checked) -> fallbackChanged(checked));
        direct.setOnCheckedChangeListener((button, checked) -> {
            fallback.setVisibility(checked ? View.VISIBLE : View.GONE);
            directChanged(checked);
        });

        final TabLayout invite = view.findViewById(R.id.mesh_settings_invite);
        inviteNote = view.findViewById(R.id.mesh_settings_invite_note);
        PillTabs.dress(invite);
        invite.addTab(invite.newTab().setText(R.string.mesh_settings_invite_everyone), false);
        invite.addTab(invite.newTab().setText(R.string.mesh_settings_invite_no_one), false);
        final boolean everyone = MeshHost.acceptInvitations(requireContext());
        final TabLayout.Tab chosen = invite.getTabAt(everyone ? EVERYONE : 1);
        if (chosen != null) chosen.select();
        sayInvite(everyone);
        invite.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                inviteChanged(tab.getPosition() == EVERYONE);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        notifySwitch(view.findViewById(R.id.mesh_settings_notify_texts), MeshHost.NOTIFY_TEXTS);
        notifySwitch(view.findViewById(R.id.mesh_settings_notify_invitations), MeshHost.NOTIFY_INVITATIONS);
        channelState = view.findViewById(R.id.mesh_settings_channel_state);
        final android.widget.Button channel = view.findViewById(R.id.mesh_settings_channel);
        ActionButton.dress(channel, WaveWindow.Kind.NEUTRAL);
        channel.setOnClickListener(v -> openChannel());
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // the channel may have been changed in Android meanwhile
        if (Channels.on(requireContext(), T8Channel.Kind.EPHEMERAL_MESSAGE)) channelState.hide();
        else channelState.show(StateBanner.Kind.ERROR, getString(R.string.mesh_settings_channel_off));
    }

    // ------------------------------------------------------------------ the direct links

    /**
     * The setting « direct » changed: it holds for the next links. The links open now stay as they are; the members
     * of the group held that are not linked are knocked at again, so that the new setting is tried at once.
     */
    private void directChanged(boolean allow) {
        MeshHost.allowDirect(requireContext(), allow);
        knockAgain("direct " + (allow ? "autorisé" : "refusé"));
        fonctionSnackBarService.make(requireContext(), allow ? R.string.mesh_direct_on : R.string.mesh_direct_off,
                Snackbar.LENGTH_LONG).show();
    }

    /** The box under the direct: the relay in reserve, or never the relay. */
    private void fallbackChanged(boolean fallback) {
        MeshHost.relayFallback(requireContext(), fallback);
        knockAgain("relais en secours " + (fallback ? "permis" : "refusé"));
        fonctionSnackBarService.make(requireContext(), fallback ? R.string.mesh_fallback_on : R.string.mesh_fallback_off,
                Snackbar.LENGTH_LONG).show();
    }

    /** The members of the group held that are not linked are knocked at again, with the new setting. */
    private void knockAgain(@NonNull String why) {
        final Vigil host = MeshHost.get();
        final java.util.List<modelMeshCharter> groups = host == null ? java.util.List.of() : host.groups();
        final meshNetwork network = host == null ? null : host.network();
        int waiting = 0;
        if (!groups.isEmpty()) {
            final String group = groups.get(0).group();
            for (String member : groups.get(0).members()) {
                if (!member.equals(host.me()) && !host.pending(group).contains(member) && !host.linked(group, member)) {
                    waiting++;
                }
            }
        }
        Log.i(TAG, why + " : " + waiting + " membre(s) non relié(s) à qui on frappe de nouveau");
        if (network != null && waiting > 0) MeshHost.background(network::online);
    }

    // ------------------------------------------------------------------ who may invite

    private void inviteChanged(boolean everyone) {
        MeshHost.acceptInvitations(requireContext(), everyone);
        Log.i(TAG, "qui peut m'inviter : " + (everyone ? "tout le monde" : "personne"));
        sayInvite(everyone);
        fonctionSnackBarService.make(requireContext(), everyone ? R.string.mesh_settings_invite_on
                : R.string.mesh_settings_invite_off, Snackbar.LENGTH_LONG).show();
    }

    private void sayInvite(boolean everyone) {
        inviteNote.setText(everyone ? R.string.mesh_settings_invite_note_everyone
                : R.string.mesh_settings_invite_note_no_one);
    }

    // ------------------------------------------------------------------ the notifications

    private void notifySwitch(@NonNull SwitchCompat view, @NonNull String what) {
        T9Switch.dress(view);
        view.setChecked(MeshHost.notifies(requireContext(), what));
        view.setOnCheckedChangeListener((button, checked) -> {
            MeshHost.notifies(requireContext(), what, checked);
            Log.i(TAG, what + " : " + (checked ? "annoncé" : "pas annoncé"));
        });
    }

    /** The settings of the Android channel « Messages »: its sound, its vibration, whether it shows. */
    private void openChannel() {
        final String channel = Channels.id(requireContext(), T8Channel.Kind.EPHEMERAL_MESSAGE);
        final Intent open = new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName())
                .putExtra(Settings.EXTRA_CHANNEL_ID, channel);
        try {
            startActivity(open);
        } catch (android.content.ActivityNotFoundException missing) {
            Log.w(TAG, "réglages du canal " + channel + " introuvables : réglages des notifications de T8");
            startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName()));
        }
    }
}
