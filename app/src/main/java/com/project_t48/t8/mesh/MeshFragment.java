package com.project_t48.t8.mesh;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.projectt48.T6.model.mesh.modelMeshCharter;
import com.projectt48.T7.part.meshNetwork;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.List;

/**
 * The serverless groups of the account (HiF SANS-SERVEUR.md): the invitations to answer, the groups held, the creation
 * of a group and the setting « direct ». A group opens its discussion ({@link MeshChatFragment}).
 */
public class MeshFragment extends Fragment implements MeshHost.Observer {

    private final List<row> rows = new ArrayList<>();
    private adapter adapter;
    private TextView state;

    /** A line: an invitation, or a group held. */
    private record row(modelMeshCharter charter, boolean invitation) {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        final View view = inflater.inflate(R.layout.fragment_mesh, container, false);
        state = view.findViewById(R.id.mesh_state);
        final SwitchCompat direct = view.findViewById(R.id.mesh_direct);
        direct.setChecked(MeshHost.allowDirect(requireContext()));
        direct.setOnCheckedChangeListener((button, checked) -> MeshHost.allowDirect(requireContext(), checked));
        view.findViewById(R.id.mesh_create).setOnClickListener(v -> askCreate());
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
        final MeshHost host = MeshHost.get();
        rows.clear();
        if (host == null) {
            show(getString(R.string.mesh_not_started));
        } else {
            for (modelMeshCharter charter : host.invitations()) rows.add(new row(charter, true));
            for (modelMeshCharter charter : host.groups()) rows.add(new row(charter, false));
            final String problem = host.takeProblem();
            show(problem == null ? null : MeshTexts.problem(requireContext(), problem));
        }
        adapter.notifyDataSetChanged();
    }

    private void show(@Nullable String text) {
        state.setVisibility(text == null ? View.GONE : View.VISIBLE);
        if (text != null) state.setText(text);
    }

    // ------------------------------------------------------------------ creating

    private void askCreate() {
        final MeshHost host = MeshHost.get();
        if (host == null) {
            Toast.makeText(requireContext(), R.string.mesh_not_started, Toast.LENGTH_LONG).show();
            return;
        }
        boolean mine = false;
        for (modelMeshCharter charter : host.groups()) mine |= charter.creator().equals(host.me());
        if (mine) {
            // one group at a time (owner, 2026-11-15): the user's group is deleted first
            new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.mesh_create)
                    .setMessage(R.string.mesh_create_delete_first)
                    .setPositiveButton(R.string.mesh_delete, (dialog, which) -> deleteThen(host, () -> askCost(host)))
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
            return;
        }
        askCost(host);
    }

    private void askCost(MeshHost host) {
        if (!isAdded()) return;
        // a message would hide the choices of the same dialog: what it costs first, then the history
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.mesh_create)
                .setMessage(R.string.mesh_create_cost)
                .setPositiveButton(R.string.mesh_continue, (dialog, which) -> askHistory(host))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** Deletes the user's group (at HiF too, even when this phone lost it), then runs {@code then}. */
    private void deleteThen(MeshHost host, Runnable then) {
        final meshNetwork network = host.network();
        if (network == null) return;
        MeshHost.background(() -> {
            final result<Boolean> deleted = network.delete();
            MeshHost.main(() -> {
                if (!isAdded()) return;
                meshChanged();
                if (deleted.successful()) {
                    then.run();
                } else {
                    Toast.makeText(requireContext(), MeshTexts.problem(requireContext(), deleted.reason()),
                            Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void askHistory(MeshHost host) {
        if (!isAdded()) return;
        final String[] choices = {getString(R.string.mesh_history_catch_up), getString(R.string.mesh_history_direct)};
        final int[] chosen = {0};
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.mesh_history_title)
                .setSingleChoiceItems(choices, 0, (dialog, which) -> chosen[0] = which)
                .setPositiveButton(R.string.mesh_create_confirm, (dialog, which) -> create(host,
                        chosen[0] == 0 ? modelMeshCharter.CATCH_UP : modelMeshCharter.DIRECT))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void create(MeshHost host, String history) {
        final meshNetwork network = host.network();
        if (network == null) return;
        MeshHost.background(() -> {
            final result<modelMeshCharter> created = network.create(history);
            MeshHost.main(() -> {
                if (!isAdded()) return;
                if (created.successful() && created.value() != null) {
                    open(created.value().group());
                } else if ("exists".equals(created.reason())) {
                    // HiF still holds a group this phone lost: deleting it is offered
                    new AlertDialog.Builder(requireContext())
                            .setTitle(R.string.mesh_create)
                            .setMessage(R.string.mesh_create_exists)
                            .setPositiveButton(R.string.mesh_delete_confirm,
                                    (dialog, which) -> deleteThen(host, () -> create(host, history)))
                            .setNegativeButton(android.R.string.cancel, null)
                            .show();
                } else {
                    Toast.makeText(requireContext(), MeshTexts.problem(requireContext(), created.reason()),
                            Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void open(String group) {
        if (!isAdded() || getParentFragmentManager().isStateSaved()) return;
        getParentFragmentManager().beginTransaction()
                .replace(R.id.content_frame, MeshChatFragment.of(group))
                .addToBackStack("mesh")
                .commit();
    }

    private void answer(modelMeshCharter charter, boolean accept) {
        final MeshHost host = MeshHost.get();
        final meshNetwork network = host == null ? null : host.network();
        if (network == null) return;
        MeshHost.background(() -> {
            if (accept) {
                final result<modelMeshCharter> joined = network.accept(charter.group());
                MeshHost.main(() -> {
                    if (joined.successful()) open(charter.group());
                    else if (isAdded()) Toast.makeText(requireContext(),
                            MeshTexts.problem(requireContext(), joined.reason()), Toast.LENGTH_LONG).show();
                });
            } else {
                network.decline(charter.group());
                MeshHost.main(this::meshChanged);
            }
        });
    }

    // ------------------------------------------------------------------ the list

    private final class adapter extends RecyclerView.Adapter<holder> {

        @NonNull
        @Override
        public holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mesh_row, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull holder holder, int position) {
            final row row = rows.get(position);
            final MeshHost host = MeshHost.get();
            final String name = host == null || row.invitation() ? null : host.name(row.charter().group());
            holder.title.setText(row.invitation()
                    ? getString(R.string.mesh_invitation_from, MeshTexts.user(row.charter().creator()))
                    : name != null ? name : getString(R.string.mesh_group_of, MeshTexts.user(row.charter().creator())));
            holder.detail.setText(getString(R.string.mesh_members_count, row.charter().members().size(),
                    getString(modelMeshCharter.CATCH_UP.equals(row.charter().history())
                            ? R.string.mesh_history_catch_up : R.string.mesh_history_direct)));
            holder.answers.setVisibility(row.invitation() ? View.VISIBLE : View.GONE);
            holder.accept.setOnClickListener(v -> answer(row.charter(), true));
            holder.decline.setOnClickListener(v -> answer(row.charter(), false));
            holder.itemView.setOnClickListener(row.invitation() ? null : v -> open(row.charter().group()));
        }

        @Override
        public int getItemCount() {
            return rows.size();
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
        }
    }
}
