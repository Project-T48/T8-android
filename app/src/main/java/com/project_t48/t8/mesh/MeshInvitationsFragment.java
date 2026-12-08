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
 * The page « Demandes » of the ephemeral section (owner, 2026-12-07: « le système de demande de rejoindre mériterait
 * une section dédiée », « une liste […] avec un système de mise en attente »; 2026-12-08: « Reçues + envoyées »).
 * Every invitation received waits here, the oldest first, until it is answered or 24 h passed (T7
 * {@code meshNetwork.INVITATION_MS}); it stays while the account holds a group, and accepting then leaves that group
 * first (or deletes it, for its creator) after a confirmation. The creator of the group held also finds here the
 * people invited and not in yet, with « Annuler l'invitation ».
 */
public class MeshInvitationsFragment extends Fragment implements MeshHost.Observer {

    private static final String TAG = "T8MeshInvitations";
    /** The side of the creator's photo on a card. */
    private static final int AVATAR_DP = 40;

    private final List<modelMeshCharter> invitations = new ArrayList<>();
    /** The people the account invited to the group it created, not in yet. */
    private final List<String> sent = new ArrayList<>();
    /** The group those people are invited to. */
    @Nullable
    private String sentGroup;
    private adapter adapter;
    private sentAdapter sentAdapter;
    private TextView empty;
    private View sentBlock;
    private TextView sentEmpty;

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
        final Look look = Look.of(requireContext());
        view.findViewById(R.id.mesh_invitations_received_title).setBackground(look.micro(true));
        view.findViewById(R.id.mesh_invitations_sent_title).setBackground(look.micro(true));
        sentBlock = view.findViewById(R.id.mesh_invitations_sent_block);
        sentEmpty = view.findViewById(R.id.mesh_invitations_sent_empty);
        final RecyclerView sentList = view.findViewById(R.id.mesh_invitations_sent);
        sentList.setLayoutManager(new LinearLayoutManager(requireContext()));
        sentAdapter = new sentAdapter();
        sentList.setAdapter(sentAdapter);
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
        // the people this account invited, when it created the group it holds
        sent.clear();
        sentGroup = null;
        final List<modelMeshCharter> held = host == null ? List.of() : host.groups();
        final boolean creator = !held.isEmpty() && host.me().equals(held.get(0).creator());
        if (creator) {
            sentGroup = held.get(0).group();
            sent.addAll(host.pending(sentGroup));
            MeshTexts.request(sent);
        }
        sentBlock.setVisibility(creator ? View.VISIBLE : View.GONE);
        sentEmpty.setVisibility(creator && sent.isEmpty() ? View.VISIBLE : View.GONE);
        sentAdapter.notifyDataSetChanged();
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
                    // the group joined takes the place of « Créer » in the section, and is shown
                    MeshSectionFragment.open(this, MeshPages.Page.GROUP);
                } else {
                    fonctionSnackBarService.make(requireContext(), MeshTexts.problem(requireContext(), joined.reason()),
                            Snackbar.LENGTH_LONG).show();
                    meshChanged();
                }
            });
        });
    }

    /** Cancels the invitation of {@code member}: its place is freed and its phone no longer shows it (T7 1.28.0). */
    private void cancel(@NonNull String group, @NonNull String member) {
        final Vigil host = MeshHost.get();
        final meshNetwork network = host == null ? null : host.network();
        if (network == null) return;
        MeshHost.background(() -> {
            final result<modelMeshCharter> removed = network.remove(group, member);
            Log.i(TAG, "invitation de " + member + " à " + group + " annulée depuis « Demandes » : "
                    + (removed.successful() ? "faite" : "en échec (" + removed.reason() + ")"));
            MeshHost.main(() -> {
                if (!isAdded()) return;
                if (!removed.successful()) {
                    fonctionSnackBarService.make(requireContext(), MeshTexts.problem(requireContext(), removed.reason()),
                            Snackbar.LENGTH_LONG).show();
                }
                meshChanged();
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

    /** The people invited and not in yet: their photo, their name, the hours left, « Annuler l'invitation ». */
    private final class sentAdapter extends RecyclerView.Adapter<holder> {

        @NonNull
        @Override
        public holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            final holder holder = new holder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_mesh_row, parent, false));
            holder.accept.setVisibility(View.GONE);
            holder.decline.setText(R.string.mesh_invitation_cancel);
            return holder;
        }

        @Override
        public void onBindViewHolder(@NonNull holder holder, int position) {
            final String member = sent.get(position);
            final String group = sentGroup;
            final Vigil host = MeshHost.get();
            holder.title.setText(MeshTexts.person(member));
            final long since = host == null || group == null ? 0 : host.pendingSince(group, member);
            final int hours = MeshPeople.hoursLeft(System.currentTimeMillis(),
                    since <= 0 ? 0 : since + meshNetwork.INVITATION_MS);
            holder.detail.setText(hours > 0 ? getString(R.string.mesh_invitation_expires, hours)
                    : getString(R.string.mesh_sent_waiting));
            UserAvatarLoader.load(MeshTexts.session().avatars(), holder.avatar, MeshTexts.profile(member), AVATAR_DP);
            holder.answers.setVisibility(View.VISIBLE);
            holder.decline.setContentDescription(getString(R.string.mesh_invitation_cancel_of, MeshTexts.person(member)));
            holder.decline.setOnClickListener(v -> {
                if (group != null) cancel(group, member);
            });
        }

        @Override
        public int getItemCount() {
            return sent.size();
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
