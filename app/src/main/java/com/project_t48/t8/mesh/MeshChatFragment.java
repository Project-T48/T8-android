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
    private android.widget.LinearLayout people;
    private Button invitations;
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
        people = view.findViewById(R.id.mesh_chat_people);
        invitations = view.findViewById(R.id.mesh_chat_invitations);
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
        invitations.setOnClickListener(v -> {
            if (requireActivity() instanceof com.project_t48.t8.activity.activitySecond) {
                ((com.project_t48.t8.activity.activitySecond) requireActivity()).showEphemeralInvitations();
            }
        });
        rename.setOnClickListener(v -> askRename());
        remove.setOnClickListener(v -> askRemove());
        leave = view.findViewById(R.id.mesh_chat_leave);
        leave.setOnClickListener(v -> askLeave());
        // owner, 2026-12-07: « Oui, ajoute-le » — the direct links set without making a new group
        final androidx.appcompat.widget.SwitchCompat direct = view.findViewById(R.id.mesh_chat_direct);
        com.project_t48.t8.design.T9Switch.dress(direct);
        direct.setChecked(MeshHost.allowDirect(requireContext()));
        direct.setOnCheckedChangeListener((button, checked) -> directChanged(checked));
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
        com.project_t48.t8.design.ActionButton.dress(view.findViewById(R.id.mesh_chat_invitations),
                WaveWindow.Kind.NEUTRAL);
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
        title.setText(name != null ? name : getString(R.string.mesh_group_of, MeshTexts.person(charter.creator())));
        // the members, then the people invited and not in yet, apart (owner, 2026-12-07)
        final List<String> waiting = host.pending(group);
        members.setText(getString(R.string.mesh_members_summary, charter.members().size() - waiting.size(),
                waiting.size()));
        MeshTexts.request(charter.members());
        showPeople(host, charter, waiting);
        final int invited = host.invitations().size();
        invitations.setText(getString(R.string.mesh_invitations_entry, invited));
        invitations.setVisibility(invited > 0 ? View.VISIBLE : View.GONE);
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

    // ------------------------------------------------------------------ the people (owner, 2026-12-07)

    /** The side of a photo on the strip of the people. */
    private static final int CHIP_AVATAR_DP = 28;
    /** The side of the photo on a member's sheet. */
    private static final int SHEET_AVATAR_DP = 56;

    /** One chip per member, then one per person waiting: the photo, the name and the start of the identifier. */
    private void showPeople(@NonNull Vigil host, @NonNull modelMeshCharter charter, @NonNull List<String> waiting) {
        people.removeAllViews();
        final List<String> ordered = new ArrayList<>();
        for (String member : charter.members()) if (!waiting.contains(member)) ordered.add(member);
        ordered.addAll(waiting);
        final com.project_t48.t8.design.Look look = com.project_t48.t8.design.Look.of(requireContext());
        final int gap = getResources().getDimensionPixelSize(R.dimen.v2_space_xs);
        final int avatar = com.project_t48.t8.fonction.fonctionModificationInterface.convertDpToPx(requireContext(),
                CHIP_AVATAR_DP);
        for (String member : ordered) {
            final android.widget.LinearLayout chip = new android.widget.LinearLayout(requireContext());
            chip.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            chip.setGravity(android.view.Gravity.CENTER_VERTICAL);
            chip.setPadding(gap, gap, gap * 2, gap);
            chip.setBackground(look.micro(!waiting.contains(member)));
            final android.widget.ImageView photo = new android.widget.ImageView(requireContext());
            photo.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            com.project_t48.t8.design.Look.round(photo);
            photo.setBackground(look.micro(true));
            chip.addView(photo, new android.widget.LinearLayout.LayoutParams(avatar, avatar));
            com.project_t48.t8.fonction.UserAvatarLoader.load(MeshTexts.session().avatars(), photo,
                    MeshTexts.profile(member), CHIP_AVATAR_DP);
            final TextView label = new TextView(requireContext());
            label.setTextAppearance(R.style.TextAppearance_T8_V2_Small);
            label.setTextColor(look.color(R.color.v2_text));
            label.setText(chipText(host, charter, member, waiting.contains(member)));
            final android.widget.LinearLayout.LayoutParams text = new android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            text.setMarginStart(gap);
            chip.addView(label, text);
            chip.setOnClickListener(v -> showMember(member));
            chip.setContentDescription(label.getText());
            final android.widget.LinearLayout.LayoutParams place = new android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            place.setMarginEnd(gap);
            people.addView(chip, place);
        }
    }

    /** The words of a chip: the person, then its state (linked ●, not linked ○, invited). */
    @NonNull
    private String chipText(@NonNull Vigil host, @NonNull modelMeshCharter charter, @NonNull String member,
                            boolean waiting) {
        final String person = MeshTexts.person(member);
        if (waiting) return getString(R.string.mesh_chip_invited, person);
        if (member.equals(host.me())) return person;
        return person + (host.linked(group, member) ? " ●" : " ○");
    }

    /**
     * The sheet of a person of the group (owner, 2026-12-07: « aucun moyen de connaître les informations des
     * différents utilisateurs »): its photo, its name, the start of its identifier, its circle, its state; « Retirer du
     * groupe » or « Annuler l'invitation » for the creator.
     */
    private void showMember(@NonNull String member) {
        final Vigil host = MeshHost.get();
        final modelMeshCharter charter = host == null ? null : host.group(group);
        if (charter == null) return;
        final boolean waiting = host.pending(group).contains(member);
        final boolean creator = host.me().equals(charter.creator());
        final WaveWindow window = WaveWindow.create(requireContext()).title(MeshTexts.user(member));
        final android.widget.ImageView photo = new android.widget.ImageView(window.inflater().getContext());
        photo.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        photo.setContentDescription(getString(R.string.profile_photo));
        window.portrait(photo, com.project_t48.t8.fonction.fonctionModificationInterface.convertDpToPx(requireContext(),
                SHEET_AVATAR_DP));
        com.project_t48.t8.fonction.UserAvatarLoader.load(MeshTexts.session().avatars(), photo,
                MeshTexts.profile(member), 100);
        final StringBuilder lines = new StringBuilder();
        lines.append(getString(R.string.mesh_member_id, MeshPeople.shortId(member)));
        final com.projectt48.T6.model.modelCircle circle = circleOf(member);
        lines.append('\n').append(getString(R.string.info_user_circle, circle != null ? circle.getName() : "—"));
        lines.append('\n');
        if (member.equals(charter.creator())) {
            lines.append(getString(R.string.mesh_member_creator));
        } else if (waiting) {
            final int hours = MeshPeople.hoursLeft(System.currentTimeMillis(),
                    host.pendingSince(group, member) <= 0 ? 0
                            : host.pendingSince(group, member) + meshNetwork.INVITATION_MS);
            lines.append(hours > 0 ? getString(R.string.mesh_member_pending_expires, hours)
                    : getString(R.string.mesh_member_pending));
        } else {
            lines.append(getString(R.string.mesh_member_in));
        }
        if (member.equals(host.me())) {
            lines.append('\n').append(getString(R.string.mesh_member_me));
        } else if (!waiting) {
            lines.append('\n').append(getString(host.linked(group, member) ? R.string.mesh_member_linked
                    : R.string.mesh_member_not_linked));
        }
        window.message(lines.toString());
        if (creator && !member.equals(host.me())) {
            window.action(waiting ? R.string.mesh_invitation_cancel : R.string.mesh_member_remove,
                    WaveWindow.Kind.DESTRUCTIVE, dialog -> {
                        dialog.dismiss();
                        android.util.Log.i(MeshInvitees.TAG, (waiting ? "annuler l'invitation de " : "retirer ")
                                + member + " de " + group + " depuis sa fiche");
                        run(network -> network.remove(group, member), null);
                    });
        }
        window.action(R.string.close, WaveWindow.Kind.NEUTRAL, null);
        window.show("Vigil : fiche d'un membre");
    }

    /** The circle of a person, as the public sheet reads it; {@code null} when not known. */
    @Nullable
    private com.projectt48.T6.model.modelCircle circleOf(@NonNull String member) {
        try {
            return new com.project_t48.t8.fonction.fonctionCompilCircleRule(MeshTexts.session(), member)
                    .getActualCircle();
        } catch (RuntimeException unknown) {
            return null;
        }
    }

    /**
     * The setting « direct » changed from the group: it holds for the next links. The links open now stay as they are;
     * the members not linked are knocked at again, so that the new setting is tried at once.
     */
    private void directChanged(boolean allow) {
        MeshHost.allowDirect(requireContext(), allow);
        final Vigil host = MeshHost.get();
        final modelMeshCharter charter = host == null ? null : host.group(group);
        final meshNetwork network = host == null ? null : host.network();
        int waiting = 0;
        if (charter != null) {
            for (String member : charter.members()) {
                if (!member.equals(host.me()) && !host.linked(group, member)) waiting++;
            }
        }
        android.util.Log.i("T8Mesh", "direct " + (allow ? "autorisé" : "refusé") + " depuis le groupe " + group
                + " : " + waiting + " membre(s) non relié(s) à qui on frappe de nouveau");
        if (network != null && waiting > 0) MeshHost.background(network::online);
        fonctionSnackBarService.make(requireContext(), allow ? R.string.mesh_direct_on : R.string.mesh_direct_off,
                Snackbar.LENGTH_LONG).show();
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
        // the start of the identifier next to every name (owner, 2026-12-07), the phone's own names said apart
        for (String id : ids) {
            final String label = MeshInvitees.label(MeshTexts.user(id), id, mineNames,
                    (name, shortId) -> getString(R.string.mesh_invite_other_account, name, shortId));
            names.add(label.equals(MeshTexts.user(id)) ? MeshTexts.person(id) : label);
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
        final List<String> waiting = host.pending(group);
        for (String member : charter.members()) {
            if (member.equals(host.me())) continue;
            ids.add(member);
            names.add(waiting.contains(member) ? getString(R.string.mesh_invitation_cancel_of, MeshTexts.person(member))
                    : MeshTexts.person(member));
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
            holder.author.setText(mine ? time : MeshTexts.person(message.author()) + " · " + time);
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
