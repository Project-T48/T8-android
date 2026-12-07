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
        text = view.findViewById(R.id.message_user);
        list = view.findViewById(R.id.mesh_chat_messages);
        dress(view);
        final LinearLayoutManager layout = new LinearLayoutManager(requireContext());
        layout.setStackFromEnd(true);
        list.setLayoutManager(layout);
        adapter = new adapter();
        list.setAdapter(adapter);
        view.findViewById(R.id.send_message).setOnClickListener(v -> send());
        invite.setOnClickListener(v -> askInvite());
        rename.setOnClickListener(v -> askRename());
        remove.setOnClickListener(v -> askRemove());
        leave = view.findViewById(R.id.mesh_chat_leave);
        leave.setOnClickListener(v -> askLeave());
        return view;
    }

    /**
     * UI v2 part 5 (the decisions of the discussion of 2026-12-01 applied to the serverless group): the group in a glass
     * card, its actions as micro-cards (« Inviter » main, « Fermer » and « Retirer » destructive), the input capsule of
     * the discussions without « + », a serverless group carrying text only.
     */
    private void dress(@NonNull View view) {
        final com.project_t48.t8.design.Look look = com.project_t48.t8.design.Look.of(view.getContext());
        view.findViewById(R.id.mesh_chat_card).setBackground(look.card(false));
        com.project_t48.t8.design.ActionButton.dress(leave(view), WaveWindow.Kind.DESTRUCTIVE);
        com.project_t48.t8.design.ActionButton.dress(view.findViewById(R.id.mesh_chat_invite), WaveWindow.Kind.MAIN);
        com.project_t48.t8.design.ActionButton.dress(view.findViewById(R.id.mesh_chat_rename), WaveWindow.Kind.NEUTRAL);
        com.project_t48.t8.design.ActionButton.dress(view.findViewById(R.id.mesh_chat_remove), WaveWindow.Kind.DESTRUCTIVE);
        com.project_t48.t8.chat.ComposerCapsule.dress(view.findViewById(R.id.mesh_chat_composer), false);
        text.setHint(R.string.mesh_write);
        text.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(MAX_TEXT)});
    }

    @NonNull
    private static Button leave(@NonNull View view) {
        return view.findViewById(R.id.mesh_chat_leave);
    }

    /** The longest message a serverless group carries, as before part 5. */
    private static final int MAX_TEXT = 4000;

    @Override
    public void onStart() {
        super.onStart();
        MeshHost.observe(this);
        meshChanged();
    }

    @Override
    public void onResume() {
        super.onResume();
        // its texts are on screen: no notification for them meanwhile (owner, 2026-12-06)
        MeshNotice.showing(group);
    }

    @Override
    public void onPause() {
        MeshNotice.showing(null);
        super.onPause();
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
        // the members of the server the group lives on: an id of another server means nothing there
        final List<String> known = new ArrayList<>();
        for (modelUserWs user : MeshTexts.session().users().known()) known.add(user.getIdUser());
        // never the phone's own account: the directory holds its profile too (owner, 2026-12-06). Every identifier of
        // it counts: the Vigil's, the main account's, and the account on the favourite the group lives on
        final String mainId = com.project_t48.t8.fonction.fonctionUserPreferences.getIdUserCurrent();
        String serverId = null;
        if (!host.server().isEmpty()) {
            try {
                serverId = com.project_t48.t8.chat.ChatServers.of(host.server()).idUser();
            } catch (RuntimeException unknown) {
                // the favourite is no longer known: the Vigil's identifier is the account there
            }
        }
        final List<String> mine = MeshInvitees.mine(host.me(), mainId, serverId);
        final List<String> ids = MeshInvitees.of(known, charter.members(), mine);
        // a person of the same name as one of the phone's accounts is another account: its identifier says so
        final List<String> mineNames = new ArrayList<>();
        for (String id : mine) mineNames.add(MeshTexts.user(id));
        final modelUserWs mainProfile = com.project_t48.t8.T8Context.session().users().peek(mainId);
        if (mainProfile != null) mineNames.add(mainProfile.getName());
        final List<String> names = new ArrayList<>();
        for (String id : ids) {
            names.add(MeshInvitees.label(MeshTexts.user(id), id, mineNames,
                    (name, shortId) -> getString(R.string.mesh_invite_other_account, name, shortId)));
        }
        android.util.Log.i(MeshInvitees.TAG, "inviter dans " + group + " (serveur « "
                + (host.server().isEmpty() ? "principal" : host.server()) + " ») : "
                + known.size() + " profil(s) connu(s), " + charter.members().size() + " membre(s), moi " + mine
                + ", proposés " + ids + " " + names);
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
        sheet.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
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
        sheet.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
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
        sheet.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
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
        sheet.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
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
        window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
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
            final Vigil host = MeshHost.get();
            final boolean mine = host != null && host.me().equals(message.author());
            final String time = DateFormat.getTimeFormat(holder.itemView.getContext()).format(new Date(message.iat()));
            // one's own message says its time alone, as in the discussion with a server; the others their author too
            holder.author.setText(mine ? time : MeshTexts.user(message.author()) + " · " + time);
            holder.body.setText(message.body());
            holder.dress(mine);
        }

        @Override
        public int getItemCount() {
            return messages.size();
        }
    }

    private static final class holder extends RecyclerView.ViewHolder {
        final TextView author;
        final TextView body;
        final android.widget.LinearLayout row;
        final View bubble;

        holder(View view) {
            super(view);
            author = view.findViewById(R.id.mesh_message_author);
            body = view.findViewById(R.id.mesh_message_body);
            row = view.findViewById(R.id.mesh_message_row);
            bubble = view.findViewById(R.id.mesh_message_bubble);
            author.setBackground(com.project_t48.t8.design.Look.of(view.getContext()).micro(true));
        }

        /**
         * A bubble of glass (part 5, « Bulle de verre + pastilles »): one's own on the right, touched by the ambiance; the
         * others on the left; the far side keeps a margin, as in the discussion with a server.
         */
        void dress(boolean mine) {
            bubble.setBackground(com.project_t48.t8.design.Look.of(bubble.getContext()).bubble(mine));
            row.setGravity(mine ? android.view.Gravity.END : android.view.Gravity.START);
            final android.widget.LinearLayout.LayoutParams params =
                    (android.widget.LinearLayout.LayoutParams) bubble.getLayoutParams();
            final int far = bubble.getResources().getDimensionPixelSize(R.dimen.message_far_side);
            params.setMarginStart(mine ? far : 0);
            params.setMarginEnd(mine ? 0 : far);
            bubble.setLayoutParams(params);
        }
    }
}
