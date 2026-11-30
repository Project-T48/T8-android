package com.project_t48.t8.mesh;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.projectt48.T7.vigil.Vigil;
import android.os.Bundle;
import android.text.InputType;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.design.WaveWindow;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.projectt48.T6.model.modelUserWs;
import com.projectt48.T6.model.mesh.modelMeshCharter;
import com.projectt48.T6.model.mesh.modelMeshMessage;
import com.projectt48.T7.part.meshNetwork;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.function.Function;

/**
 * The discussion of a serverless group: the messages go from phone to phone (relayed by HiF's TURN by default, which
 * sees only encrypted bytes). The creator invites, takes out, names and deletes; a member leaves. « Fermer la
 * connexion », next to the title, is both (owner, 2026-11-15): the page is the account's only group.
 */
public class MeshChatFragment extends Fragment implements MeshHost.Observer {

    private static final String GROUP = "group";

    private String group;
    private final List<modelMeshMessage> messages = new ArrayList<>();
    private adapter adapter;
    private RecyclerView list;
    private TextView title;
    private TextView members;
    private View invite;
    private View rename;
    private View remove;
    private Button leave;
    private EditText text;

    static MeshChatFragment of(String group) {
        final MeshChatFragment fragment = new MeshChatFragment();
        final Bundle arguments = new Bundle();
        arguments.putString(GROUP, group);
        fragment.setArguments(arguments);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        group = requireArguments().getString(GROUP);
        final View view = inflater.inflate(R.layout.fragment_mesh_chat, container, false);
        title = view.findViewById(R.id.mesh_chat_title);
        members = view.findViewById(R.id.mesh_chat_members);
        invite = view.findViewById(R.id.mesh_chat_invite);
        rename = view.findViewById(R.id.mesh_chat_rename);
        remove = view.findViewById(R.id.mesh_chat_remove);
        text = view.findViewById(R.id.mesh_chat_text);
        list = view.findViewById(R.id.mesh_chat_messages);
        final LinearLayoutManager layout = new LinearLayoutManager(requireContext());
        layout.setStackFromEnd(true);
        list.setLayoutManager(layout);
        adapter = new adapter();
        list.setAdapter(adapter);
        view.findViewById(R.id.mesh_chat_send).setOnClickListener(v -> send());
        invite.setOnClickListener(v -> askInvite());
        rename.setOnClickListener(v -> askRename());
        remove.setOnClickListener(v -> askRemove());
        leave = view.findViewById(R.id.mesh_chat_leave);
        leave.setOnClickListener(v -> askLeave());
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
        final modelMeshCharter charter = host == null ? null : host.group(group);
        if (host == null || charter == null) {
            // the group is gone (closed, taken out, deleted): the page becomes the creation of an ephemeral group
            final String problem = host == null ? null : host.takeProblem();
            if (problem != null) fonctionSnackBarService.make(requireContext(), MeshTexts.problem(requireContext(), problem),
                    Snackbar.LENGTH_LONG).show();
            if (!getParentFragmentManager().isStateSaved()) {
                getParentFragmentManager().beginTransaction()
                        .replace(R.id.content_frame, new MeshFragment())
                        .commit();
            }
            return;
        }
        final String name = host.name(group);
        title.setText(name != null ? name : getString(R.string.mesh_group_of, MeshTexts.user(charter.creator())));
        final StringBuilder line = new StringBuilder();
        for (String member : charter.members()) {
            if (line.length() > 0) line.append(", ");
            line.append(MeshTexts.user(member));
            if (!member.equals(host.me())) line.append(host.linked(group, member) ? " ●" : " ○");
        }
        members.setText(line);
        final boolean creator = host.me().equals(charter.creator());
        invite.setVisibility(creator ? View.VISIBLE : View.GONE);
        rename.setVisibility(creator ? View.VISIBLE : View.GONE);
        remove.setVisibility(creator ? View.VISIBLE : View.GONE);
        messages.clear();
        messages.addAll(host.texts(group));
        adapter.notifyDataSetChanged();
        if (!messages.isEmpty()) list.scrollToPosition(messages.size() - 1);
        final String problem = host.takeProblem();
        if (problem != null) fonctionSnackBarService.make(requireContext(), MeshTexts.problem(requireContext(), problem),
                Snackbar.LENGTH_SHORT).show();
    }

    // ------------------------------------------------------------------ actions

    private void send() {
        final String written = text.getText().toString().trim();
        if (written.isEmpty()) return;
        run(network -> network.send(group, written), () -> text.setText(""));
    }

    private void askInvite() {
        final Vigil host = MeshHost.get();
        final modelMeshCharter charter = host == null ? null : host.group(group);
        if (charter == null) return;
        // the people the application met (members of the groups shown), then an identifier typed by hand
        final List<String> ids = new ArrayList<>();
        final List<String> names = new ArrayList<>();
        // the members of the server the group lives on: an id of another server means nothing there
        for (modelUserWs user : MeshTexts.session().users().known()) {
            if (user.getIdUser() == null || charter.members().contains(user.getIdUser())) continue;
            ids.add(user.getIdUser());
            names.add(MeshTexts.user(user.getIdUser()));
        }
        // a bottom panel of choices (part 1 of HiF INTERFACE-V2-PARTIES.md): each person met, then an identifier
        final WaveWindow sheet = WaveWindow.sheet(requireContext()).title(R.string.mesh_invite);
        for (int i = 0; i < ids.size(); i++) {
            final String id = ids.get(i);
            sheet.action(names.get(i), WaveWindow.Kind.NEUTRAL, dialog -> {
                dialog.dismiss();
                invite(id);
            });
        }
        sheet.action(R.string.mesh_invite_by_id, WaveWindow.Kind.NEUTRAL, dialog -> {
            dialog.dismiss();
            askIdentifier();
        });
        sheet.action(android.R.string.cancel, WaveWindow.Kind.NEUTRAL, null);
        sheet.show("Vigil : inviter");
    }

    private void askIdentifier() {
        // a bottom panel with its field: the keyboard comes up with it
        final WaveWindow sheet = WaveWindow.sheet(requireContext()).title(R.string.mesh_invite_by_id);
        final EditText field = sheet.field(R.string.mesh_invite_id_hint, null, InputType.TYPE_CLASS_TEXT);
        sheet.action(R.string.mesh_invite, WaveWindow.Kind.MAIN, dialog -> {
            final String id = field.getText().toString().trim();
            dialog.dismiss();
            if (!id.isEmpty()) invite(id);
        });
        sheet.action(android.R.string.cancel, WaveWindow.Kind.NEUTRAL, null);
        sheet.show("Vigil : inviter par identifiant");
    }

    private void invite(String account) {
        run(network -> network.invite(group, account),
                () -> fonctionSnackBarService.make(requireContext(), R.string.mesh_invited, Snackbar.LENGTH_SHORT).show());
    }

    private void askRename() {
        final Vigil host = MeshHost.get();
        final String current = host == null ? null : host.name(group);
        // a bottom panel with its field, holding the current name
        final WaveWindow sheet = WaveWindow.sheet(requireContext()).title(R.string.mesh_rename);
        final EditText field = sheet.field(0, current,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        sheet.action(android.R.string.ok, WaveWindow.Kind.MAIN, dialog -> {
            final String name = field.getText().toString().trim();
            dialog.dismiss();
            if (!name.isEmpty()) run(network -> network.rename(group, name), null);
        });
        sheet.action(android.R.string.cancel, WaveWindow.Kind.NEUTRAL, null);
        sheet.show("Vigil : renommer");
    }

    private void askRemove() {
        final Vigil host = MeshHost.get();
        final modelMeshCharter charter = host == null ? null : host.group(group);
        if (charter == null) return;
        final List<String> ids = new ArrayList<>();
        final List<String> names = new ArrayList<>();
        for (String member : charter.members()) {
            if (member.equals(host.me())) continue;
            ids.add(member);
            names.add(MeshTexts.user(member));
        }
        if (ids.isEmpty()) return;
        // a bottom panel of choices: each member, removed at once (destructive)
        final WaveWindow sheet = WaveWindow.sheet(requireContext()).title(R.string.mesh_remove);
        for (int i = 0; i < ids.size(); i++) {
            final String member = ids.get(i);
            sheet.action(names.get(i), WaveWindow.Kind.DESTRUCTIVE, dialog -> {
                dialog.dismiss();
                run(network -> network.remove(group, member), null);
            });
        }
        sheet.action(android.R.string.cancel, WaveWindow.Kind.NEUTRAL, null);
        sheet.show("Vigil : retirer un membre");
    }

    private void askLeave() {
        final Vigil host = MeshHost.get();
        final modelMeshCharter charter = host == null ? null : host.group(group);
        if (charter == null) return;
        final boolean creator = host.me().equals(charter.creator());
        // for the creator, leaving is deleting the group (one at a time: deleted before another is created)
        final WaveWindow window = WaveWindow.create(requireContext())
                .title(creator ? R.string.mesh_delete : R.string.mesh_leave)
                .message(creator ? R.string.mesh_delete_creator : R.string.mesh_leave_member);
        window.action(creator ? R.string.mesh_delete_confirm : R.string.mesh_leave, WaveWindow.Kind.DESTRUCTIVE,
                dialog -> {
                    dialog.dismiss();
                    run(network -> network.leave(group), null);
                });
        window.action(android.R.string.cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show(creator ? "Vigil : supprimer" : "Vigil : quitter");
    }

    /** Runs a call away from the main thread; a failure is said, a success runs {@code then}. */
    private void run(Function<meshNetwork, result<?>> call, @Nullable Runnable then) {
        final Vigil host = MeshHost.get();
        final meshNetwork network = host == null ? null : host.network();
        if (network == null) return;
        MeshHost.background(() -> {
            final result<?> done = call.apply(network);
            MeshHost.main(() -> {
                if (!isAdded()) return;
                if (done.successful()) {
                    if (then != null) then.run();
                    meshChanged();
                } else {
                    fonctionSnackBarService.make(requireContext(), MeshTexts.problem(requireContext(), done.reason()),
                            Snackbar.LENGTH_LONG).show();
                }
            });
        });
    }

    // ------------------------------------------------------------------ messages

    private final class adapter extends RecyclerView.Adapter<holder> {

        @NonNull
        @Override
        public holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new holder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_mesh_message, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull holder holder, int position) {
            final modelMeshMessage message = messages.get(position);
            holder.author.setText(MeshTexts.user(message.author()) + " · "
                    + DateFormat.getTimeFormat(holder.itemView.getContext()).format(new Date(message.iat())));
            holder.body.setText(message.body());
        }

        @Override
        public int getItemCount() {
            return messages.size();
        }
    }

    private static final class holder extends RecyclerView.ViewHolder {
        final TextView author;
        final TextView body;

        holder(View view) {
            super(view);
            author = view.findViewById(R.id.mesh_message_author);
            body = view.findViewById(R.id.mesh_message_body);
        }
    }
}
