package com.project_t48.t8.mesh;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.projectt48.T6.model.mesh.modelMeshCharter;
import com.projectt48.T7.part.meshNetwork;
import com.projectt48.T7.records.result;
import com.projectt48.T7.vigil.Vigil;

import java.util.ArrayList;
import java.util.List;

/**
 * The section « Invitations » of the ephemeral tab (owner, 2026-12-07: « le système de demande de rejoindre mériterait
 * une section dédiée », « une liste […] avec un système de mise en attente »). Every invitation waits here, the oldest
 * first, until it is answered or 24 h passed (T7 {@code meshNetwork.INVITATION_MS}); it stays while the account holds
 * a group, and accepting then leaves that group first (or deletes it, for its creator) after a confirmation.
 */
public class MeshInvitationsFragment extends Fragment implements MeshHost.Observer {

    private static final String TAG = "T8MeshInvitations";
    /** The side of the creator's photo on a card. */
    private static final int AVATAR_DP = 40;

    private final List<modelMeshCharter> invitations = new ArrayList<>();
    private adapter adapter;
    private TextView empty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        final View view = inflater.inflate(R.layout.fragment_mesh_invitations, container, false);
        empty = view.findViewById(R.id.mesh_invitations_empty);
        view.findViewById(R.id.mesh_invitations_intro).setBackground(Look.of(requireContext()).micro(false));
        final RecyclerView list = view.findViewById(R.id.mesh_invitations_list);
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
        if (host != null) invitations.addAll(host.invitations());
        final List<String> creators = new ArrayList<>();
        for (modelMeshCharter charter : invitations) creators.add(charter.creator());
        MeshTexts.request(creators);
        empty.setVisibility(invitations.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
        final String problem = host == null ? null : host.takeProblem();
        if (problem != null) fonctionSnackBarService.make(requireContext(), MeshTexts.problem(requireContext(), problem),
                Snackbar.LENGTH_LONG).show();
    }

    // ------------------------------------------------------------------ answering

    private void accept(@NonNull modelMeshCharter charter) {
        final Vigil host = MeshHost.get();
        if (host == null || host.network() == null) return;
        final List<modelMeshCharter> held = host.groups();
        if (held.isEmpty()) {
            run(network -> network.accept(charter.group()), charter, "acceptée");
            return;
        }
        // one group per account: the group held is left first (deleted, for its creator), once confirmed
        final modelMeshCharter current = held.get(0);
        final boolean mine = host.me().equals(current.creator());
        final String currentName = host.name(current.group()) != null ? host.name(current.group())
                : getString(R.string.mesh_group_of, MeshTexts.person(current.creator()));
        final WaveWindow window = WaveWindow.create(requireContext()).title(R.string.mesh_accept)
                .message(getString(mine ? R.string.mesh_accept_instead_message_creator
                        : R.string.mesh_accept_instead_message, currentName, MeshTexts.person(charter.creator())));
        window.action(mine ? R.string.mesh_accept_instead_creator : R.string.mesh_accept_instead,
                mine ? WaveWindow.Kind.DESTRUCTIVE : WaveWindow.Kind.MAIN, dialog -> {
                    dialog.dismiss();
                    run(network -> network.acceptInstead(charter.group()), charter,
                            mine ? "acceptée après la suppression de " + current.group()
                                    : "acceptée après le départ de " + current.group());
                });
        window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("Vigil : rejoindre à la place");
    }

    private void decline(@NonNull modelMeshCharter charter) {
        final Vigil host = MeshHost.get();
        final meshNetwork network = host == null ? null : host.network();
        if (network == null) return;
        MeshHost.background(() -> {
            network.decline(charter.group());
            Log.i(TAG, "invitation à " + charter.group() + " refusée");
            MeshHost.main(this::meshChanged);
        });
    }

    /** Joins away from the main thread; success opens the group, a failure is said. */
    private void run(java.util.function.Function<meshNetwork, result<modelMeshCharter>> call,
                     @NonNull modelMeshCharter charter, @NonNull String what) {
        final Vigil host = MeshHost.get();
        final meshNetwork network = host == null ? null : host.network();
        if (network == null) return;
        MeshHost.background(() -> {
            final result<modelMeshCharter> joined = call.apply(network);
            Log.i(TAG, "invitation à " + charter.group() + " : " + (joined.successful() ? what
                    : "en échec (" + joined.reason() + ")"));
            MeshHost.main(() -> {
                if (!isAdded()) return;
                if (joined.successful()) {
                    if (requireActivity() instanceof com.project_t48.t8.activity.activitySecond) {
                        ((com.project_t48.t8.activity.activitySecond) requireActivity()).showEphemeral();
                    }
                } else {
                    fonctionSnackBarService.make(requireContext(), MeshTexts.problem(requireContext(), joined.reason()),
                            Snackbar.LENGTH_LONG).show();
                    meshChanged();
                }
            });
        });
    }

    // ------------------------------------------------------------------ the cards

    private final class adapter extends RecyclerView.Adapter<holder> {

        @NonNull
        @Override
        public holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mesh_row, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull holder holder, int position) {
            final modelMeshCharter charter = invitations.get(position);
            final Vigil host = MeshHost.get();
            holder.title.setText(getString(R.string.mesh_invitation_from, MeshTexts.person(charter.creator())));
            final String members = getString(R.string.mesh_members_count, charter.members().size(),
                    getString(modelMeshCharter.CATCH_UP.equals(charter.history())
                            ? R.string.mesh_history_catch_up : R.string.mesh_history_direct));
            final int hours = MeshPeople.hoursLeft(System.currentTimeMillis(),
                    host == null ? 0 : host.invitationExpiresAt(charter.group()));
            holder.detail.setText(hours > 0 ? members + "\n" + getString(R.string.mesh_invitation_expires, hours)
                    : members);
            UserAvatarLoader.load(MeshTexts.session().avatars(), holder.avatar, MeshTexts.profile(charter.creator()),
                    AVATAR_DP);
            holder.answers.setVisibility(View.VISIBLE);
            holder.accept.setOnClickListener(v -> accept(charter));
            holder.decline.setOnClickListener(v -> decline(charter));
        }

        @Override
        public int getItemCount() {
            return invitations.size();
        }
    }

    private static final class holder extends RecyclerView.ViewHolder {
        final ImageView avatar;
        final TextView title;
        final TextView detail;
        final View answers;
        final Button accept;
        final Button decline;

        holder(View view) {
            super(view);
            avatar = view.findViewById(R.id.mesh_row_avatar);
            title = view.findViewById(R.id.mesh_row_title);
            detail = view.findViewById(R.id.mesh_row_detail);
            answers = view.findViewById(R.id.mesh_row_answers);
            accept = view.findViewById(R.id.mesh_row_accept);
            decline = view.findViewById(R.id.mesh_row_decline);
            final Look look = Look.of(view.getContext());
            view.setBackground(look.card(false));
            Look.round(avatar);
            avatar.setBackground(look.micro(true));
            ActionButton.dress(accept, WaveWindow.Kind.MAIN);
            ActionButton.dress(decline, WaveWindow.Kind.DESTRUCTIVE);
        }
    }
}
