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
    /** The gallery's photo picker and the sound picker (owner, 2026-12-13: media from phone to phone). */
    private androidx.activity.result.ActivityResultLauncher<androidx.activity.result.PickVisualMediaRequest> photoPicker;
    private androidx.activity.result.ActivityResultLauncher<String> soundPicker;
    /** The sound playing from a message sheet, released when the screen stops. */
    @Nullable
    private android.media.MediaPlayer player;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        photoPicker = registerForActivityResult(
                new androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
                uri -> { if (uri != null) sendPhoto(uri); });
        soundPicker = registerForActivityResult(
                new androidx.activity.result.contract.ActivityResultContracts.GetContent(),
                uri -> { if (uri != null) sendSound(uri); });
    }
    private adapter adapter;
    private RecyclerView list;
    private TextView title;
    private TextView members;
    private android.widget.LinearLayout people;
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
        view.findViewById(R.id.add_content).setOnClickListener(v -> askMedia());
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
        // « + » since 2026-12-13: a photo or a sound, from phone to phone
        com.project_t48.t8.chat.ComposerCapsule.dress(view.findViewById(R.id.mesh_chat_composer), true);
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
        stopSound();
        super.onStop();
    }

    @Override
    public void meshChanged() {
        if (!isAdded()) return;
        final Vigil host = MeshHost.get();
        final modelMeshCharter charter = host == null ? null : host.group(group);
        if (host == null || charter == null) {
            // the group is gone (closed, taken out, deleted): the section shows « Créer » in place of « Groupe »
            final String problem = host == null ? null : host.takeProblem();
            if (problem != null) fonctionSnackBarService.make(requireContext(), MeshTexts.problem(requireContext(), problem),
                    Snackbar.LENGTH_LONG).show();
            MeshSectionFragment.refresh(this);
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
            // the path of an open link (owner, 2026-12-08: « ainsi on couvre tous les cas »)
            final String route = host.linked(group, member) ? host.route(group, member) : null;
            lines.append('\n').append(getString(!host.linked(group, member) ? R.string.mesh_member_not_linked
                    : com.projectt48.T7.interfaces.rtcEngine.ROUTE_DIRECT.equals(route) ? R.string.mesh_member_linked_direct
                    : com.projectt48.T7.interfaces.rtcEngine.ROUTE_RELAY.equals(route) ? R.string.mesh_member_linked_relay
                    : R.string.mesh_member_linked));
            // why it is not linked (2026-12-08): the direct that failed, or two phones that ask different paths
            final String trouble = host.linked(group, member) ? null : host.trouble(group, member);
            if (trouble != null) lines.append('\n').append(MeshTexts.problem(requireContext(), trouble));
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
     * The sheet of a message (owner, 2026-12-13: « sélectionner un message n'affiche rien », chosen « Modifier +
     * historique »): its author, its date, its text and every earlier version with its date; « Modifier » for its
     * author, a signed edit caught up like the messages (T7 {@code meshNetwork.edit}). No vote and no report in a Vigil.
     */
    private void showMessage(@NonNull modelMeshMessage message) {
        final Vigil host = MeshHost.get();
        if (host == null) return;
        final boolean mine = host.me().equals(message.author());
        final MeshMedia.Info media = "media".equals(message.kind()) ? MeshMedia.info(message.body()) : null;
        if (media != null) {
            showMedia(host, message, media, mine);
            return;
        }
        final List<modelMeshMessage> versions = host.history(group, message.author(), message.seq());
        final WaveWindow window = WaveWindow.create(requireContext()).title(R.string.mesh_message_sheet);
        final StringBuilder lines = new StringBuilder();
        lines.append(getString(R.string.mesh_message_author, mine ? getString(R.string.mesh_member_me)
                : MeshTexts.person(message.author())));
        lines.append('\n').append(getString(R.string.mesh_message_date, when(message.iat())));
        lines.append("\n\n").append(message.body());
        if (versions.size() > 1) {
            lines.append("\n\n").append(getResources().getQuantityString(R.plurals.mesh_message_edited,
                    versions.size() - 1, versions.size() - 1));
            // newest first, as the sheet of a message of a server shows its history
            for (int i = versions.size() - 1; i >= 0; i--) {
                final modelMeshMessage version = versions.get(i);
                lines.append("\n• ").append(when(version.iat()))
                        .append(i == 0 ? " · " + getString(R.string.mesh_message_original) : "")
                        .append("\n   ").append(version.body());
            }
        }
        window.message(lines.toString());
        // the text is no longer selectable in its bubble (a touch opens this sheet): it is copied from here
        window.action(R.string.mesh_message_copy, WaveWindow.Kind.NEUTRAL, dialog -> {
            dialog.dismiss();
            final android.content.ClipboardManager clipboard = (android.content.ClipboardManager)
                    requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Vigil", message.body()));
            }
        });
        if (mine) {
            window.action(R.string.mesh_message_edit, WaveWindow.Kind.MAIN, dialog -> {
                dialog.dismiss();
                askEdit(message);
            });
        }
        window.action(R.string.close, WaveWindow.Kind.NEUTRAL, null);
        window.show("Vigil : fiche d'un message");
    }

    /** The sheet of a media message: its author, its date, the photo whole or « Écouter »; no edit, no copy. */
    private void showMedia(@NonNull Vigil host, @NonNull modelMeshMessage message, @NonNull MeshMedia.Info media,
                           boolean mine) {
        final byte[] bytes = host.media(group, message.author(), message.seq());
        final boolean allowed = mine || allows(message.author(), media.image() ? R.integer.IMAGE : R.integer.SON, true);
        final WaveWindow window = WaveWindow.create(requireContext()).title(media.image() ? R.string.mesh_media_photo
                : R.string.mesh_media_sound);
        final StringBuilder lines = new StringBuilder();
        lines.append(getString(R.string.mesh_message_author, mine ? getString(R.string.mesh_member_me)
                : MeshTexts.person(message.author())));
        lines.append('\n').append(getString(R.string.mesh_message_date, when(message.iat())));
        final String line = mediaLine(media, bytes != null, allowed);
        if (!line.isEmpty()) lines.append("\n\n").append(line);
        window.message(lines.toString());
        if (allowed && bytes != null && media.image()) {
            final android.graphics.Bitmap whole = MeshMedia.full(bytes);
            if (whole != null) {
                final android.widget.ImageView image = new android.widget.ImageView(window.inflater().getContext());
                image.setAdjustViewBounds(true);
                image.setImageBitmap(whole);
                image.setContentDescription(getString(R.string.mesh_media_photo));
                window.add(image);
            }
        }
        if (allowed && bytes != null && !media.image()) {
            window.action(R.string.mesh_media_listen, WaveWindow.Kind.MAIN, dialog -> play(message, bytes));
        }
        window.action(R.string.close, WaveWindow.Kind.NEUTRAL, dialog -> {
            stopSound();
            dialog.dismiss();
        });
        window.show("Vigil : fiche d'un média");
    }

    /** A bottom panel holding the text as it reads now; the change is published as a signed edit. */
    private void askEdit(@NonNull modelMeshMessage message) {
        final WaveWindow sheet = WaveWindow.sheet(requireContext()).title(R.string.mesh_message_edit);
        final EditText field = sheet.field(0, message.body(),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        sheet.action(android.R.string.ok, WaveWindow.Kind.MAIN, dialog -> {
            final String written = field.getText().toString().trim();
            dialog.dismiss();
            if (written.isEmpty() || written.equals(message.body())) return;
            android.util.Log.i(MeshInvitees.TAG, "modifier le message n°" + message.seq() + " de " + group);
            run(network -> network.edit(group, message.seq(), written), null);
        });
        sheet.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        sheet.show("Vigil : modifier un message");
    }

    // ------------------------------------------------------------------ media (owner, 2026-12-13)

    /** Does the circle of {@code idUser} allow this kind of media ({@code R.integer.IMAGE} or {@code SON})? */
    private boolean allows(@NonNull String idUser, int kind, boolean whenUnknown) {
        try {
            return new com.project_t48.t8.fonction.fonctionCompilCircleRule(MeshTexts.session(), idUser)
                    .infoCircleWs(kind, whenUnknown);
        } catch (RuntimeException unknown) {
            return whenUnknown;
        }
    }

    /** « + »: a photo or a sound, as the circle of this account allows (the same rewards as in the server's groups). */
    private void askMedia() {
        final Vigil host = MeshHost.get();
        if (host == null || host.group(group) == null) return;
        // the circle of this account, and what this HiF offers in its ephemeral groups (section contents)
        final meshNetwork network = host.network();
        final meshNetwork.mediaRules rules = network == null ? meshNetwork.mediaRules.DEFAULTS : network.mediaRules();
        final boolean photo = rules.images() && allows(host.me(), R.integer.IMAGE, false);
        final boolean sound = rules.sounds() && allows(host.me(), R.integer.SON, false);
        final WaveWindow sheet = WaveWindow.sheet(requireContext()).title(R.string.mesh_media_add);
        if (!photo && !sound) sheet.message(R.string.mesh_media_circle);
        if (photo) {
            sheet.action(R.string.mesh_media_photo, WaveWindow.Kind.MAIN, dialog -> {
                dialog.dismiss();
                photoPicker.launch(new androidx.activity.result.PickVisualMediaRequest.Builder()
                        .setMediaType(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build());
            });
        }
        if (sound) {
            sheet.action(R.string.mesh_media_sound, WaveWindow.Kind.NEUTRAL, dialog -> {
                dialog.dismiss();
                soundPicker.launch("audio/*");
            });
        }
        sheet.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        sheet.show("Vigil : joindre un média");
    }

    private void sendPhoto(@NonNull android.net.Uri uri) {
        final android.content.ContentResolver resolver = requireContext().getContentResolver();
        run(network -> {
            final byte[] bytes = MeshMedia.photo(resolver, uri, network.mediaRules().maxBytes());
            return bytes == null ? result.failure("media-photo")
                    : network.sendMedia(group, "image", "image/jpeg", bytes);
        }, null);
    }

    private void sendSound(@NonNull android.net.Uri uri) {
        final android.content.ContentResolver resolver = requireContext().getContentResolver();
        run(network -> {
            final byte[] bytes = MeshMedia.sound(resolver, uri, network.mediaRules().maxBytes());
            return bytes == null ? result.failure("media-sound")
                    : network.sendMedia(group, "sound", MeshMedia.soundMime(resolver, uri), bytes);
        }, null);
    }

    /** Plays the sound of a message; a second one stops the first. */
    private void play(@NonNull modelMeshMessage message, @NonNull byte[] bytes) {
        stopSound();
        final java.io.File file = MeshMedia.playable(requireContext(),
                message.author() + "-" + message.seq(), bytes);
        if (file == null) return;
        final android.media.MediaPlayer playing = new android.media.MediaPlayer();
        try {
            playing.setDataSource(file.getPath());
            playing.setOnCompletionListener(done -> stopSound());
            playing.prepare();
            playing.start();
            player = playing;
        } catch (java.io.IOException | RuntimeException unplayable) {
            playing.release();
            fonctionSnackBarService.make(requireContext(), R.string.mesh_media_unplayable, Snackbar.LENGTH_LONG).show();
        }
    }

    private void stopSound() {
        final android.media.MediaPlayer playing = player;
        player = null;
        if (playing == null) return;
        try {
            playing.stop();
        } catch (IllegalStateException alreadyStopped) {
            // it ended by itself
        }
        playing.release();
    }

    /** The text a media message shows in the list and on its sheet. */
    @NonNull
    private String mediaLine(@NonNull MeshMedia.Info info, boolean arrived, boolean allowed) {
        if (!allowed) return getString(R.string.mesh_media_not_allowed);
        final int kilo = Math.max(1, info.size() / 1024);
        if (info.image()) return arrived ? "" : getString(R.string.mesh_media_photo_coming, kilo);
        return getString(arrived ? R.string.mesh_media_sound_line : R.string.mesh_media_sound_coming, kilo);
    }

    /** A date with its time, in the device's formats. */
    @NonNull
    private String when(long millis) {
        final Date date = new Date(millis);
        return DateFormat.getDateFormat(requireContext()).format(date) + " "
                + DateFormat.getTimeFormat(requireContext()).format(date);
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
        final List<MeshInviteSearch.person> people = new ArrayList<>();
        // the start of the identifier next to every name (owner, 2026-12-07), the phone's own names said apart
        for (String id : ids) {
            final String label = MeshInvitees.label(MeshTexts.user(id), id, mineNames,
                    (name, shortId) -> getString(R.string.mesh_invite_other_account, name, shortId));
            people.add(new MeshInviteSearch.person(id, label.equals(MeshTexts.user(id)) ? MeshTexts.person(id) : label));
        }
        android.util.Log.i(MeshInvitees.TAG, "inviter dans " + group + " (serveur « "
                + (host.server().isEmpty() ? "principal" : host.server()) + " ») : "
                + known.size() + " profil(s) connu(s), " + charter.members().size() + " membre(s), moi " + mine
                + ", " + people.size() + " proposé(s)");
        showInviteSheet(people, charter.members(), mine);
    }

    /**
     * The sheet « Inviter » (owner, 2026-12-08: « que se passe-t-il s'il y a 60 connus ? »): a search field, then the
     * people found in a list that scrolls — their photo, their name and the start of their identifier — at most
     * {@link MeshInviteSearch#MAX_ROWS} at once; a whole identifier pasted that the phone does not know is offered as
     * it is. « Annuler » stays at the bottom, out of the list.
     */
    private void showInviteSheet(@NonNull List<MeshInviteSearch.person> people, @NonNull List<String> members,
                                 @NonNull List<String> mine) {
        final WaveWindow sheet = WaveWindow.sheet(requireContext()).title(R.string.mesh_invite);
        final android.content.Context context = sheet.inflater().getContext();
        final EditText search = new androidx.appcompat.widget.AppCompatEditText(context);
        com.project_t48.t8.design.EdgeField.dress(search);
        search.setSingleLine(true);
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setHint(R.string.mesh_invite_search_hint);
        sheet.add(search);
        final TextView note = new TextView(context);
        note.setTextAppearance(R.style.TextAppearance_T8_V2_Small);
        sheet.add(note);
        final android.widget.LinearLayout rows = new android.widget.LinearLayout(context);
        rows.setOrientation(android.widget.LinearLayout.VERTICAL);
        sheet.add(rows);
        sheet.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        final androidx.appcompat.app.AlertDialog[] shown = new androidx.appcompat.app.AlertDialog[1];
        final Runnable fill = () -> fillInviteRows(rows, note, people, members, mine,
                search.getText() == null ? "" : search.getText().toString(), id -> {
                    if (shown[0] != null) shown[0].dismiss();
                    android.util.Log.i(MeshInvitees.TAG, "invité depuis la feuille : " + id);
                    invite(id);
                });
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                fill.run();
            }
        });
        fill.run();
        shown[0] = sheet.show("Vigil : inviter");
    }

    /** The side of a photo in the list of the sheet « Inviter ». */
    private static final int INVITE_AVATAR_DP = 36;

    /** Lays the rows matching {@code query}; a touch on one invites its person. */
    private void fillInviteRows(@NonNull android.widget.LinearLayout rows, @NonNull TextView note,
                                @NonNull List<MeshInviteSearch.person> people, @NonNull List<String> members,
                                @NonNull List<String> mine, @NonNull String query,
                                @NonNull java.util.function.Consumer<String> chosen) {
        rows.removeAllViews();
        final List<MeshInviteSearch.person> found = MeshInviteSearch.filter(people, query);
        final String unknown = MeshInviteSearch.unknownIdentifier(query, people, members, mine);
        if (unknown != null) {
            addInviteRow(rows, unknown, getString(R.string.mesh_invite_unknown_id, MeshPeople.shortId(unknown)), chosen);
        }
        final int laid = Math.min(found.size(), MeshInviteSearch.MAX_ROWS);
        for (int i = 0; i < laid; i++) addInviteRow(rows, found.get(i).id(), found.get(i).label(), chosen);
        if (found.size() > laid) {
            note.setText(getString(R.string.mesh_invite_more, found.size() - laid));
        } else if (found.isEmpty() && unknown != null) {
            note.setText(R.string.mesh_invite_unknown_note);
        } else if (found.isEmpty()) {
            note.setText(people.isEmpty() ? R.string.mesh_invite_nobody_known : R.string.mesh_invite_nobody_found);
        } else {
            note.setText(getString(R.string.mesh_invite_count, found.size()));
        }
    }

    private void addInviteRow(@NonNull android.widget.LinearLayout rows, @NonNull String id, @NonNull String label,
                              @NonNull java.util.function.Consumer<String> chosen) {
        final android.content.Context context = rows.getContext();
        final com.project_t48.t8.design.Look look = com.project_t48.t8.design.Look.of(context);
        final int gap = getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        final android.widget.LinearLayout row = new android.widget.LinearLayout(context);
        row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(getResources().getDimensionPixelSize(R.dimen.v2_touch));
        row.setPadding(gap, gap / 2, gap, gap / 2);
        row.setBackground(look.micro(false));
        final android.widget.ImageView photo = new android.widget.ImageView(context);
        photo.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        com.project_t48.t8.design.Look.round(photo);
        photo.setBackground(look.micro(true));
        final int side = com.project_t48.t8.fonction.fonctionModificationInterface.convertDpToPx(context,
                INVITE_AVATAR_DP);
        row.addView(photo, new android.widget.LinearLayout.LayoutParams(side, side));
        com.project_t48.t8.fonction.UserAvatarLoader.load(MeshTexts.session().avatars(), photo, MeshTexts.profile(id),
                INVITE_AVATAR_DP);
        final TextView text = new TextView(context);
        text.setTextAppearance(R.style.TextAppearance_T8_V2_Body);
        text.setTextColor(look.color(R.color.v2_text));
        text.setText(label);
        final android.widget.LinearLayout.LayoutParams words = new android.widget.LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        words.setMarginStart(gap);
        row.addView(text, words);
        row.setContentDescription(getString(R.string.mesh_invite_person, label));
        row.setOnClickListener(v -> chosen.accept(id));
        final android.widget.LinearLayout.LayoutParams place = new android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        place.topMargin = gap / 2;
        rows.addView(row, place);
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
            final MeshMedia.Info media = "media".equals(message.kind()) ? MeshMedia.info(message.body()) : null;
            holder.image.setVisibility(View.GONE);
            holder.image.setImageDrawable(null);
            holder.body.setVisibility(View.VISIBLE);
            if (media == null) {
                holder.body.setText(message.body());
            } else {
                final byte[] bytes = host == null ? null : host.media(group, message.author(), message.seq());
                // the circle of its author must allow it, as HiF checks it in the server's groups
                final boolean allowed = mine || allows(message.author(),
                        media.image() ? R.integer.IMAGE : R.integer.SON, true);
                final String line = mediaLine(media, bytes != null, allowed);
                holder.body.setText(line);
                holder.body.setVisibility(line.isEmpty() ? View.GONE : View.VISIBLE);
                if (allowed && bytes != null && media.image()) {
                    final android.graphics.Bitmap thumb = MeshMedia.thumb(group + "/" + message.author() + "/"
                            + message.seq(), bytes);
                    if (thumb != null) {
                        holder.image.setImageBitmap(thumb);
                        holder.image.setVisibility(View.VISIBLE);
                    }
                }
            }
            holder.dress(mine);
            holder.bubble.setOnClickListener(v -> showMessage(message));
            holder.body.setOnClickListener(v -> showMessage(message));
        }

        @Override
        public int getItemCount() {
            return messages.size();
        }
    }

    private static final class holder extends RecyclerView.ViewHolder {
        final TextView author;
        final TextView body;
        final android.widget.ImageView image;
        final android.widget.LinearLayout row;
        final View bubble;

        holder(View view) {
            super(view);
            author = view.findViewById(R.id.mesh_message_author);
            body = view.findViewById(R.id.mesh_message_body);
            image = view.findViewById(R.id.mesh_message_image);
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
