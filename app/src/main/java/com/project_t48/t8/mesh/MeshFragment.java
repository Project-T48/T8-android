package com.project_t48.t8.mesh;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.design.ActionButton;
import com.google.android.material.tabs.TabLayout;
import com.project_t48.t8.design.PillTabs;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.StateBanner;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.projectt48.T7.vigil.Vigil;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.mesh.modelMeshCharter;
import com.projectt48.T7.part.meshNetwork;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.List;

/**
 * The serverless group of the account (HiF SANS-SERVEUR.md; owner, 2026-11-15): one group per account, created or
 * joined. An account that holds one opens its discussion at once ({@link MeshChatFragment}); otherwise this view
 * creates an ephemeral group (history, the optional law-level rule, the server it lives on) or joins one it is invited
 * to.
 */
public class MeshFragment extends Fragment implements MeshHost.Observer {

    private static final String TAG = "T8Mesh";

    /** The pill of the history « Direct seulement »; the first one is the catching up between members. */
    private static final int HISTORY_DIRECT = 1;

    private final List<modelMeshCharter> invitations = new ArrayList<>();
    private adapter adapter;
    private StateBanner state;
    private TextView invitationsTitle;
    private TabLayout history;
    private SwitchCompat level;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        final View view = inflater.inflate(R.layout.fragment_mesh, container, false);
        state = view.findViewById(R.id.mesh_state);
        invitationsTitle = view.findViewById(R.id.mesh_invitations_title);
        history = view.findViewById(R.id.mesh_history);
        level = view.findViewById(R.id.mesh_level);
        final TextView server = view.findViewById(R.id.mesh_server);
        server.setText(getString(R.string.mesh_server, serverName()));
        final SwitchCompat direct = view.findViewById(R.id.mesh_direct);
        // the switch of T9, as everywhere (part 6)
        com.project_t48.t8.design.T9Switch.dress(direct);
        direct.setChecked(MeshHost.allowDirect(requireContext()));
        direct.setOnCheckedChangeListener((button, checked) -> MeshHost.allowDirect(requireContext(), checked));
        final Button create = view.findViewById(R.id.mesh_create);
        create.setOnClickListener(v -> askCreate());
        // v2 (HiF INTERFACE-V2-PARTIES.md, part 4): the form in a glass card, the server in a micro-card, « Créer le
        // groupe » main, the title of the invitations in a micro-card; part 8 (owner, 2026-12-01: « Comme les
        // événements »): the history in pills, the level rule as the T9 switch
        final Look look = Look.of(requireContext());
        view.findViewById(R.id.mesh_card).setBackground(look.card(false));
        server.setBackground(look.micro(true));
        PillTabs.dress(history);
        history.removeAllTabs();
        history.addTab(history.newTab().setText(R.string.mesh_history_catch_up));
        history.addTab(history.newTab().setText(R.string.mesh_history_direct));
        com.project_t48.t8.design.T9Switch.dress(level);
        ActionButton.dress(create, WaveWindow.Kind.MAIN);
        invitationsTitle.setBackground(look.micro(true));
        final RecyclerView list = view.findViewById(R.id.mesh_list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new adapter();
        list.setAdapter(adapter);
        return view;
    }

    @Override
    public void onStart() {
        super.onStart();
        MeshHost.observe(this);
        meshChanged();
    }

    @Override
    public void onStop() {
        MeshHost.forget(this);
        super.onStop();
    }

    @Override
    public void meshChanged() {
        if (!isAdded()) return;
        final Vigil host = MeshHost.get();
        invitations.clear();
        if (host == null) {
            show(getString(R.string.mesh_not_started));
        } else {
            final List<modelMeshCharter> groups = host.groups();
            if (!groups.isEmpty()) {
                // the account holds its group: the page is that group
                open(groups.get(0).group());
                return;
            }
            invitations.addAll(host.invitations());
            final String problem = host.takeProblem();
            show(problem == null ? null : MeshTexts.problem(requireContext(), problem));
        }
        invitationsTitle.setVisibility(invitations.isEmpty() ? View.GONE : View.VISIBLE);
        adapter.notifyDataSetChanged();
    }

    /** What stops the creation (the Vigil not started, a problem it told), in the state banner of part 1. */
    private void show(@Nullable String text) {
        if (text == null) state.hide();
        else state.show(StateBanner.Kind.ERROR, text);
    }

    /** The server the group lives on: the main server or the favourite it was moved to (one group per account). */
    private String serverName() {
        final Vigil running = MeshHost.get();
        final String server = running != null ? running.server() : MeshHost.chosen(requireContext());
        if (!server.isEmpty()) return com.project_t48.t8.instances.InstanceIdentityView.title(server);
        final String url = fonctionUserPreferences.getBaseUrl();
        final String host = Uri.parse(url).getHost();
        return host != null ? host : url;
    }

    // ------------------------------------------------------------------ creating

    private void askCreate() {
        final Vigil host = MeshHost.get();
        if (host == null) {
            fonctionSnackBarService.make(requireContext(), R.string.mesh_not_started, Snackbar.LENGTH_LONG).show();
            return;
        }
        final String chosen = history.getSelectedTabPosition() == HISTORY_DIRECT
                ? modelMeshCharter.DIRECT : modelMeshCharter.CATCH_UP;
        final boolean levelRule = level.isChecked();
        // creating spends points: said once more before it is done
        // the price HiF takes (2026-12-07: the confirmation gave the rule, not the number): the price of an event of
        // the server the group lives on, read from its circle rights
        final WaveWindow window = WaveWindow.create(requireContext()).title(R.string.mesh_create_ephemeral)
                .message(priceText(host.server()));
        window.action(R.string.mesh_create_confirm, WaveWindow.Kind.MAIN, dialog -> {
            dialog.dismiss();
            create(host, chosen, levelRule);
        });
        window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("Vigil : créer");
    }

    /** The words of the price: the number when the server's circle rights say it, else the rule. */
    private String priceText(String server) {
        final com.projectt48.T6.model.modelCircleRights rights =
                com.project_t48.t8.chat.ChatServers.of(server).rights();
        final double cost = rights == null ? -1 : rights.cost("event");
        android.util.Log.i(TAG, "créer : prix lu " + (cost < 0 ? "inconnu" : cost) + " sur « "
                + (server.isEmpty() ? "serveur principal" : server) + " »");
        return cost < 0 ? getString(R.string.mesh_create_cost)
                : getString(R.string.mesh_create_cost_known,
                com.project_t48.t8.fonction.PointsText.number(getResources(), cost));
    }

    private void create(Vigil host, String history, boolean levelRule) {
        final meshNetwork network = host.network();
        if (network == null) return;
        MeshHost.background(() -> {
            final result<modelMeshCharter> created = network.create(history, levelRule);
            MeshHost.main(() -> {
                if (!isAdded()) return;
                if (created.successful() && created.value() != null) {
                    android.util.Log.i(TAG, "groupe éphémère créé : " + created.value().group());
                    open(created.value().group());
                } else if ("exists".equals(created.reason())) {
                    // HiF answers the same group to the same request (T7 1.23.0): « exists » is another creation
                    android.util.Log.w(TAG, "création refusée : HiF tient déjà un groupe de ce compte, créé ailleurs");
                    // HiF still holds a group this phone lost: deleting it is offered
                    final WaveWindow window = WaveWindow.create(requireContext())
                            .title(R.string.mesh_create_ephemeral).message(R.string.mesh_create_exists);
                    window.action(R.string.mesh_delete_confirm, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
                        dialog.dismiss();
                        deleteThen(host, () -> create(host, history, levelRule));
                    });
                    window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
                    window.show("Vigil : groupe déjà là, le supprimer");
                } else {
                    // a network failure or a 500: the next try sends the same request, HiF gives the group back if
                    // it made it (nothing to delete)
                    android.util.Log.w(TAG, "création du groupe éphémère en échec : " + created.reason());
                    fonctionSnackBarService.make(requireContext(), MeshTexts.problem(requireContext(), created.reason()),
                            Snackbar.LENGTH_LONG).show();
                }
            });
        });
    }

    /** Deletes the user's group (at HiF too, even when this phone lost it), then runs {@code then}. */
    private void deleteThen(Vigil host, Runnable then) {
        final meshNetwork network = host.network();
        if (network == null) return;
        MeshHost.background(() -> {
            final result<Boolean> deleted = network.delete();
            android.util.Log.i(TAG, "suppression du groupe éphémère : "
                    + (deleted.successful() ? "faite" : "en échec (" + deleted.reason() + ")"));
            MeshHost.main(() -> {
                if (!isAdded()) return;
                if (deleted.successful()) {
                    then.run();
                } else {
                    fonctionSnackBarService.make(requireContext(), MeshTexts.problem(requireContext(), deleted.reason()),
                            Snackbar.LENGTH_LONG).show();
                }
            });
        });
    }

    /** Shows the group in place of this view: no way back to the creation while the group stands. */
    private void open(String group) {
        if (!isAdded() || getParentFragmentManager().isStateSaved()) return;
        getParentFragmentManager().beginTransaction()
                .replace(R.id.content_frame, MeshChatFragment.of(group))
                .commit();
    }

    private void answer(modelMeshCharter charter, boolean accept) {
        final Vigil host = MeshHost.get();
        final meshNetwork network = host == null ? null : host.network();
        if (network == null) return;
        MeshHost.background(() -> {
            if (accept) {
                final result<modelMeshCharter> joined = network.accept(charter.group());
                MeshHost.main(() -> {
                    if (joined.successful()) open(charter.group());
                    else if (isAdded()) fonctionSnackBarService.make(requireContext(),
                            MeshTexts.problem(requireContext(), joined.reason()), Snackbar.LENGTH_LONG).show();
                });
            } else {
                network.decline(charter.group());
                MeshHost.main(this::meshChanged);
            }
        });
    }

    // ------------------------------------------------------------------ the invitations

    private final class adapter extends RecyclerView.Adapter<holder> {

        @NonNull
        @Override
        public holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mesh_row, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull holder holder, int position) {
            final modelMeshCharter charter = invitations.get(position);
            holder.title.setText(getString(R.string.mesh_invitation_from, MeshTexts.user(charter.creator())));
            holder.detail.setText(getString(R.string.mesh_members_count, charter.members().size(),
                    getString(modelMeshCharter.CATCH_UP.equals(charter.history())
                            ? R.string.mesh_history_catch_up : R.string.mesh_history_direct)));
            holder.answers.setVisibility(View.VISIBLE);
            holder.accept.setOnClickListener(v -> answer(charter, true));
            holder.decline.setOnClickListener(v -> answer(charter, false));
        }

        @Override
        public int getItemCount() {
            return invitations.size();
        }
    }

    private static final class holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView detail;
        final View answers;
        final Button accept;
        final Button decline;

        holder(View view) {
            super(view);
            title = view.findViewById(R.id.mesh_row_title);
            detail = view.findViewById(R.id.mesh_row_detail);
            answers = view.findViewById(R.id.mesh_row_answers);
            accept = view.findViewById(R.id.mesh_row_accept);
            decline = view.findViewById(R.id.mesh_row_decline);
            // v2: an invitation is a glass card, its two answers micro-cards
            view.setBackground(Look.of(view.getContext()).card(false));
            ActionButton.dress(accept, WaveWindow.Kind.MAIN);
            ActionButton.dress(decline, WaveWindow.Kind.DESTRUCTIVE);
        }
    }
}
