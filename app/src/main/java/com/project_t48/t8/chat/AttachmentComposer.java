package com.project_t48.t8.chat;

import android.content.Context;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityPermission;
import com.project_t48.t8.adapter.adapterSendMediaContent;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.event.PreciseLocation;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.bubble.BubbleLaunch;
import com.project_t48.t8.fonction.InstanceContents;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionAttachMedia;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionPickerSelect;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.map.LocationMessages;
import com.project_t48.t8.map.LocationOffer;
import com.project_t48.t8.model.PickerItem;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelMessageLocation;
import com.projectt48.T6.model.format.enumMessageFormat;
import com.projectt48.T7.api.maps;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * The attachments of the message being written: the strip of thumbnails above the input, and what feeds it — the
 * media picker and the camera.
 *
 * <p>The list of thumbnails belongs to this class, never to another conversation; it only moves on the display
 * thread. The attachments do not follow the user from one group to another.
 */
public final class AttachmentComposer implements fonctionPickerSelect.FonctionPickerResult, fonctionT8Dialog.ActionCamera {

    /** Logcat of the forms chosen and dropped (HiF FORMATS.md). */
    private static final String TAG = "T8Formats";

    /**
     * What the controller does once a message's media are announced and their upload started.
     */
    public interface Listener {
        /**
         * The message remains to be recorded on the server; only its failure interests the screen.
         */
        void onMediaMessageSent(@NonNull String idGroup, @NonNull String idUser, @NonNull String idMessage,
                                @NonNull java.util.List<enumRefMedia> media,
                                @Nullable com.projectt48.T6.model.format.modelMessageFormat format);
    }

    /**
     * Given back by {@link #release()}: a camera callback arriving afterwards no longer touches the screen.
     */
    @Nullable
    private volatile Context context;
    /**
     * The chat session: the rights of the current user's circle are read from its directory.
     */
    private final ChatSession session;
    private final Supplier<modelGroup> currentGroup;
    private final Listener listener;
    /**
     * The chat panel, where the picker and the camera are.
     */
    private final View parent;
    private final RecyclerView strip;
    /** « + » of the input capsule: the window of the gallery, the camera and the complex contents. */
    private final ImageView addContent;
    /**
     * What the tile of the camera touches: never on screen, the camera is wired to it once (with the permission
     * asked first), as it was to the camera button of the row that the capsule replaced.
     */
    private final View cameraTrigger;
    private final adapterSendMediaContent tiles;
    /**
     * The circle rule read when the group opened: the photos button consults it on click.
     */
    @Nullable
    private fonctionCompilCircleRule rule;
    /**
     * True once the camera is wired: it is wired only once, at the first group where the circle allows it.
     */
    private boolean cameraWired = false;
    /** The server of the group shown (HiF DISCUSSION.md): announcements and locations go to it. */
    @NonNull
    private final Supplier<ChatServer> server;

    /** The form chosen for the next message (HiF FORMATS.md); {@code null} until the chat gives it. */
    @Nullable
    private FormatDraft formats;

    /** Opens the wall of the group (HiF FORMATS.md); {@code null} until the chat gives it. */
    @Nullable
    private Runnable wall;

    /** The way to the wall of the group, offered in the window of « + ». */
    public void useWall(@NonNull Runnable opener) {
        wall = opener;
    }

    /** Shares the form of the next message with the field. */
    public void useFormats(@NonNull FormatDraft draft) {
        formats = draft;
    }

    /** The kinds of the media, in the order they leave: HiF checks a form against them. */
    @NonNull
    private static java.util.List<enumRefMedia> kinds(@NonNull java.util.List<modelMediaSend> medias) {
        final java.util.List<enumRefMedia> kinds = new ArrayList<>();
        for (modelMediaSend media : medias) {
            final modelMedia raw = media.getMediaSelectedBrut();
            kinds.add(raw == null || raw.getMediaType() == null ? enumRefMedia.simpleImage : raw.getMediaType());
        }
        return kinds;
    }
    /**
     * The picker entries already attached.
     */
    private final PickerAttachments fromPicker =
            new PickerAttachments(() -> fonctionIdUtil.generate(enumLength.idMedium));

    /**
     * @param session      the chat session
     * @param parent       the chat panel: the strip of thumbnails, the capsule's « + », the picker and the camera are
     *         there
     * @param currentGroup the displayed group, or {@code null}
     */
    public AttachmentComposer(@NonNull Context context, @NonNull ChatSession session, @NonNull View parent,
                              @NonNull Supplier<modelGroup> currentGroup, @NonNull Supplier<ChatServer> server,
                              @NonNull Listener listener) {
        this.context = context;
        this.server = server;
        this.session = session;
        this.parent = parent;
        this.currentGroup = currentGroup;
        this.listener = listener;
        this.strip = parent.findViewById(R.id.recyclerSendMediaContentMessage);
        this.addContent = parent.findViewById(R.id.include).findViewById(R.id.add_content);
        this.cameraTrigger = new View(context);
        this.tiles = new adapterSendMediaContent(context);
        strip.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
        strip.setAdapter(tiles);
        tiles.setOnRemove(this::withdraw);
        addContent.setOnClickListener(view -> askAttachment());
    }

    /**
     * Gives the context back: neither a camera callback nor an error banner touches the screen any more.
     */
    public void release() {
        context = null;
    }

    /**
     * A group opens: the old one's attachments do not follow it, the strip hides, and the circle rule is read. It
     * decides on the gallery tile, on click, and on the camera, wired only once at the first group where it is
     * allowed. Without the authorisation, a banner says so.
     */
    public void onGroupOpened() {
        final Context ctx = context;
        if (ctx == null) return;

        clear();

        // nothing is attached in a frozen group (HiF UNDERGROUND.md §6.4)
        final modelGroup opened = currentGroup.get();
        addContent.setVisibility(opened != null && opened.isFrozen() ? View.GONE : View.VISIBLE);

        final fonctionCompilCircleRule current = new fonctionCompilCircleRule(session, server.get().idUser(), currentGroup.get());
        rule = current;
        if (current.infoCircleWs(R.integer.IMAGE, false) && current.getSizeRule() > 0) {
            if (!cameraWired) {
                // the camera only opens with its permission, asked for on click
                new fonctionModificationInterface(ctx, null).camera(parent.findViewById(R.id.include_camera),
                        activityPermission.gate(cameraTrigger, activityPermission.Kind.CAMERA), true, this);
                cameraWired = true;
            }
        } else {
            showError(R.string.picker_image_no_authorise, Snackbar.LENGTH_LONG);
        }
    }

    /** The account only reads the conversation shown (HiF UNDERGROUND.md §6.4): nothing is attached there either. */
    void onSide(@NonNull com.projectt48.T7.chat.ConversationSide side) {
        final modelGroup opened = currentGroup.get();
        addContent.setVisibility(opened != null && opened.isFrozen() || !side.writes() ? View.GONE : View.VISIBLE);
    }

    /** The group the picker chooses for: its media follow the rights of the account there. */
    @Nullable
    @Override
    public modelGroup group() {
        return currentGroup.get();
    }

    /**
     * The gallery tile: the gallery opens if the circle allows it, with access to photos and videos asked for at that
     * moment. Nothing happens as long as no group has been opened.
     */
    private void openPicker() {
        final Context ctx = context;
        final fonctionCompilCircleRule current = rule;
        if (ctx == null || current == null) return;

        // the content restriction of the group (HiF APRES-TESTS.md §3): the gallery holds images and videos
        final modelGroup group = currentGroup.get();
        if (!GroupContentRules.allows(group, enumGroupContent.image) && !GroupContentRules.allows(group, enumGroupContent.video)) {
            showError(R.string.group_content_forbidden_media, Snackbar.LENGTH_LONG);
            return;
        }
        if (current.infoCircleWs(R.integer.IMAGE, false) && current.getSizeRule() > 0) {
            activityPermission.ensure(ctx, activityPermission.Kind.MEDIA, () ->
                    new fonctionModificationInterface(ctx, null)
                            .ListenerPickerMedia(parent.findViewById(R.id.include_media_picker), true, true, this, R.color.color_Cyan_Light, true));
        } else {
            showError(R.string.picker_image_no_authorise, Snackbar.LENGTH_LONG);
        }
    }

    /**
     * Enables or blocks the capsule's « + »: it is blocked for the time of a sending.
     */
    public void setEnabled(boolean enabled) {
        addContent.setEnabled(enabled);
    }

    // ------------------------------------------------------------------ the location (HiF CARTE.md §4.1)

    /**
     * A location may be sent where the group's own server offers the map, the group allows locations and the account
     * holds « contenus complexes » there ({@link LocationOffer}; owner, 2026-12-06: without the purchase the tile is
     * hidden); HiF checks it again. The verdict and what it was made of go to Logcat ({@code T8Location}): the owner's
     * rule of 2026-11-23, every step of the chain journalised.
     */
    private boolean offersLocation(@NonNull Context context, @Nullable modelGroup group) {
        final ChatServer here = server.get();
        final boolean mapOffered = InstanceContents.mapOffered(context, here.address());
        final LocationOffer.ComplexRight right = LocationOffer.complexRight(here.rightsIn(group));
        final LocationOffer.Verdict verdict = LocationOffer.of(group, mapOffered, right);
        android.util.Log.i(InstanceContents.TAG, "« + » du groupe " + (group == null ? "?" : group.getIdGroup())
                + " sur " + serverName(here) + " : localisation " + LocationOffer.describe(verdict)
                + " (carte du serveur " + (mapOffered ? "proposée" : "coupée") + ", achat « contenus complexes » "
                + right + ")");
        return verdict.offered();
    }

    /** A server for the log: « le serveur principal » or the instance's address. */
    @NonNull
    private static String serverName(@NonNull ChatServer server) {
        return server.address().isEmpty() ? "le serveur principal" : "l'instance " + server.address();
    }

    // ------------------------------------------------------------------ the complex contents (G8)

    /**
     * « + » of the input capsule (UI v2 part 5, owner 2026-12-01: « +, champ, envoi seulement »): one window of tiles,
     * the gallery and the camera, then what the group allows of the complex contents (a survey, an event, a location).
     * A survey or an event without the purchase « contenus complexes » (owner's rule of 2026-11-14) shows its price and
     * the way to the purchases instead; the location is not offered at all without it (owner, 2026-12-06). From the
     * bubble the window is an overlay, or Android kills T8 (defect D20).
     */
    private void askAttachment() {
        final Context ctx = context;
        final modelGroup group = currentGroup.get();
        if (ctx == null || group == null || group.getIdGroup() == null) return;
        final String idGroup = group.getIdGroup();
        final boolean ownSpace = com.projectt48.T7.account.SpaceRights.ownedBy(server.get().idUser(), group);
        final WaveWindow menu = WaveWindow.create(ctx).title(R.string.attach_title);
        tile(menu, R.drawable.perm_media, R.string.attach_gallery, this::openPicker);
        tile(menu, R.drawable.camera_alt, R.string.attach_camera, this::openCamera);
        if (GroupContentRules.allows(group, enumGroupContent.survey)) {
            // from the bubble the screen would open underneath it: the bubble folds first (G9)
            tile(menu, R.drawable.poll, R.string.attach_survey, complex(ctx, () -> BubbleLaunch.open(ctx,
                    com.project_t48.t8.survey.activitySurveyCreate.intent(ctx, idGroup, ownSpace), "création d'un sondage")));
        }
        if (GroupContentRules.allows(group, enumGroupContent.event)) {
            tile(menu, R.drawable.event, R.string.attach_event, complex(ctx, () -> BubbleLaunch.open(ctx,
                    com.project_t48.t8.event.activityEventCreate.intent(ctx, idGroup, ownSpace), "création d'un événement")));
        }
        if (offersLocation(ctx, group)) {
            tile(menu, R.drawable.location_on, R.string.attach_location, complex(ctx, this::askLocation));
        }
        // the forms of the message (HiF FORMATS.md): a card for the text, a veil or a single view for the media
        final FormatDraft draft = formats;
        if (draft != null) {
            tile(menu, R.drawable.text_fields, R.string.format_card, () -> draft.setCard(!draft.card()));
            tile(menu, R.drawable.visibility_off, R.string.format_veil, () -> {
                if (hasAttachments()) askVeil(ctx, draft);
                else showError(R.string.format_need_media, Snackbar.LENGTH_SHORT);
            });
            tile(menu, R.drawable.looks_one, R.string.format_view_once, () -> {
                if (hasAttachments()) draft.setViewOnce(true);
                else showError(R.string.format_need_media, Snackbar.LENGTH_SHORT);
            });
            mediaTiles(ctx, menu, group, draft);
        }
        final Runnable openWall = wall;
        if (openWall != null) tile(menu, R.drawable.grid_view, R.string.format_wall, openWall);
        menu.action(R.string.complex_content_close, WaveWindow.Kind.NEUTRAL, null);
        menu.show("pièces jointes : choix");
    }

    // ------------------------------------------------------------------ the media batch (HiF FORMATS.md step 3)

    /**
     * The tiles of the media forms the author's circle opens ({@code MessageFormats.open}) and the group allows: before
     * / after, annotated photo, voice note, sound slideshow, short loop. Each says what is missing among the
     * attachments rather than staying hidden.
     */
    private void mediaTiles(@NonNull Context ctx, @NonNull WaveWindow menu, @NonNull modelGroup group,
                            @NonNull FormatDraft draft) {
        final fonctionCompilCircleRule current = rule;
        final java.util.List<enumMessageFormat> open = current == null ? java.util.List.of() : current.openFormats();
        final boolean sounds = GroupContentRules.allowsMedia(group, enumRefMedia.simpleSound);
        if (open.contains(enumMessageFormat.beforeAfter)) {
            tile(menu, R.drawable.compare, R.string.format_before_after,
                    () -> choose(draft, enumMessageFormat.beforeAfter, () -> draft.setKind(enumMessageFormat.beforeAfter)));
        }
        if (open.contains(enumMessageFormat.annotated)) {
            tile(menu, R.drawable.edit, R.string.format_annotated,
                    () -> choose(draft, enumMessageFormat.annotated, () -> annotate(ctx, draft)));
        }
        if (open.contains(enumMessageFormat.voiceNote) && sounds) {
            tile(menu, R.drawable.mic, R.string.format_voice, () -> recordVoiceNote(ctx));
        }
        if (open.contains(enumMessageFormat.soundSlideshow) && sounds) {
            tile(menu, R.drawable.slideshow, R.string.format_slideshow,
                    () -> choose(draft, enumMessageFormat.soundSlideshow, () -> recordSlideshowSound(ctx, draft)));
        }
        if (open.contains(enumMessageFormat.shortLoop)) {
            tile(menu, R.drawable.loop, R.string.format_loop,
                    () -> choose(draft, enumMessageFormat.shortLoop, () -> makeLoop(ctx, draft)));
        }
    }

    /** {@code then} when the attachments fit {@code kind}; otherwise what is missing. */
    private void choose(@NonNull FormatDraft draft, @NonNull enumMessageFormat kind, @NonNull Runnable then) {
        final fonctionCompilCircleRule current = rule;
        final int circleMedia = current == null ? 0 : current.getNumberRule();
        final MediaFormats.Need need = MediaFormats.need(kind, kinds(snapshot()), circleMedia);
        if (need == null) {
            then.run();
            return;
        }
        android.util.Log.i(TAG, "format " + kind + " refusé avant l'envoi : il manque " + need);
        showError(switch (need) {
            case TWO_PHOTOS -> R.string.format_need_two_photos;
            case ONE_PHOTO -> R.string.format_need_one_photo;
            case ONE_VIDEO -> R.string.format_need_one_video;
            case PHOTOS -> 0;
        }, Snackbar.LENGTH_LONG, MediaFormats.slideshowPhotos(circleMedia));
    }

    /** The only attached photo, drawn on, then sent in its place. */
    private void annotate(@NonNull Context ctx, @NonNull FormatDraft draft) {
        final java.util.List<modelMediaSend> attached = snapshot();
        if (attached.isEmpty()) return;
        final modelMediaSend photo = attached.get(0);
        final modelMedia raw = photo.getMediaSelectedBrut();
        if (raw == null || raw.getPath() == null) return;
        AnnotateWindow.open(ctx, raw.getPath(), file -> {
            replaceFile(photo, file, enumRefMedia.simpleImage,
                    fonctionCompilCircleRule.imageSizeMegabytes(file.length()));
            draft.setKind(enumMessageFormat.annotated);
        });
    }

    /** The only attached video, measured (3 s to the master's longest), then copied without its sound in its place. */
    private void makeLoop(@NonNull Context ctx, @NonNull FormatDraft draft) {
        final java.util.List<modelMediaSend> attached = snapshot();
        if (attached.isEmpty()) return;
        final modelMediaSend video = attached.get(0);
        final modelMedia raw = video.getMediaSelectedBrut();
        if (raw == null || raw.getPath() == null) return;
        final String path = raw.getPath();
        new Thread(() -> {
            final long duration = ShortLoops.durationMs(path);
            final int longest = com.project_t48.t8.fonction.InstanceContents.shortLoopSeconds(ctx);
            if (!MediaFormats.loopFits(duration, longest)) {
                android.util.Log.i(ShortLoops.TAG, "vidéo de " + duration + " ms : pas une boucle courte");
                fonctionCallHandlerSecure.runOnUiThread(() -> {
                    final Context shown = context;
                    if (shown == null) return;
                    fonctionSnackBarService.make(shown, shown.getString(R.string.format_loop_length,
                            MediaFormats.clock(duration), longest), Snackbar.LENGTH_LONG).show();
                });
                return;
            }
            final File silent = ShortLoops.withoutSound(new File(path), FormatFiles.dir(ctx));
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                if (silent == null) {
                    showError(R.string.format_loop_failed, Snackbar.LENGTH_LONG);
                    return;
                }
                replaceFile(video, silent, enumRefMedia.simpleVideo, fonctionCompilCircleRule.videoDurationMinutes(duration));
                draft.setKind(enumMessageFormat.shortLoop);
            });
        }, "t8ShortLoop").start();
    }

    /** The longest sound this circle lets the author record; 0 (with why on screen) when none. */
    private long soundLimit() {
        final fonctionCompilCircleRule current = rule;
        final Context ctx = context;
        // the circle's duration, under the longest note the master HiF sets (read on its card at start)
        final long limit = ctx == null || current == null || !current.infoCircleWs(R.integer.SON, false) ? 0
                : MediaFormats.voiceLimitMs(current.getMediaDurationRuleMinutes(),
                InstanceContents.voiceNoteSeconds(ctx));
        if (limit <= 0) showError(R.string.format_sound_not_allowed, Snackbar.LENGTH_LONG);
        return limit;
    }

    /** A voice note: recorded here, then sent at once in a message of its own, with its wave. */
    private void recordVoiceNote(@NonNull Context ctx) {
        final long limit = soundLimit();
        if (limit <= 0) return;
        VoiceWindow.open(ctx, limit, R.string.format_voice_title, R.string.format_voice_send, note -> {
            if (!soundFits(note)) return;
            final ArrayList<modelMediaSend> alone = new ArrayList<>();
            alone.add(soundMedia(note));
            final com.projectt48.T6.model.format.modelMessageFormat format =
                    new com.projectt48.T6.model.format.modelMessageFormat(enumMessageFormat.voiceNote, null,
                            new com.projectt48.T6.model.format.modelVoiceWave(note.durationMs(), note.peaks()),
                            null, false, com.projectt48.T6.model.format.modelMessageFormat.VERSION);
            if (currentGroup.get() == null) return;
            sendMedia(fonctionIdUtil.generate(enumLength.idMedium), alone, format);
        });
    }

    /** The sound of a slideshow: recorded here, then joined after the photos. */
    private void recordSlideshowSound(@NonNull Context ctx, @NonNull FormatDraft draft) {
        final long limit = soundLimit();
        if (limit <= 0) return;
        VoiceWindow.open(ctx, limit, R.string.format_slideshow_title, R.string.format_slideshow_join, note -> {
            if (!soundFits(note)) return;
            strip.setVisibility(View.VISIBLE);
            final modelMediaSend sound = soundMedia(note);
            sound.setPosition(tiles.getItemCount());
            tiles.add(sound);
            draft.setKind(enumMessageFormat.soundSlideshow);
        });
    }

    /** A recorded sound heavier than the circle allows is not sent (HiF would refuse it). */
    private boolean soundFits(@NonNull VoiceRecorder.Note note) {
        final fonctionCompilCircleRule current = rule;
        final long sizeMb = fonctionCompilCircleRule.imageSizeMegabytes(note.file().length());
        if (current != null && sizeMb > current.getSizeRule()) {
            android.util.Log.i(VoiceRecorder.TAG, "son de " + sizeMb + " Mo au-dessus du cercle (" + current.getSizeRule() + " Mo)");
            showError(R.string.format_sound_too_large, Snackbar.LENGTH_LONG);
            //noinspection ResultOfMethodCallIgnored
            note.file().delete();
            return false;
        }
        return true;
    }

    /** A recorded sound as an attachment. */
    @NonNull
    private static modelMediaSend soundMedia(@NonNull VoiceRecorder.Note note) {
        final modelMedia media = new modelMedia();
        media.setPath(note.file().getAbsolutePath());
        media.setName(note.file().getName());
        media.setExtension(CameraMediaRules.extensionOf(note.file().getAbsolutePath()));
        media.setMediaType(enumRefMedia.simpleSound);
        // in minutes, as a video: the circle's duration rule
        media.setSize(fonctionCompilCircleRule.videoDurationMinutes(note.durationMs()));
        final modelMediaSend send = new modelMediaSend();
        send.setIdSend(fonctionIdUtil.generate(enumLength.idMedium));
        send.setDate(System.currentTimeMillis());
        send.setPourcent(0);
        send.setMediaSelectedBrut(media);
        return send;
    }

    /** An attachment takes a new file of this phone (annotated, without its sound). */
    private void replaceFile(@NonNull modelMediaSend media, @NonNull File file, @NonNull enumRefMedia type, long size) {
        final modelMedia raw = media.getMediaSelectedBrut();
        if (raw == null) return;
        raw.setPath(file.getAbsolutePath());
        raw.setName(file.getName());
        raw.setExtension(CameraMediaRules.extensionOf(file.getAbsolutePath()));
        raw.setMediaType(type);
        raw.setSize(size);
        tiles.changed(media);
    }

    /** Why the media are veiled: three reasons, or the author's own words (owner, 2026-12-13). */
    private static void askVeil(@NonNull Context ctx, @NonNull FormatDraft draft) {
        final WaveWindow window = WaveWindow.create(ctx).title(R.string.format_veil_title);
        tile(window, R.drawable.visibility_off, R.string.format_veil_spoiler,
                () -> draft.setVeil(new com.projectt48.T6.model.format.modelVeil(
                        com.projectt48.T6.model.format.modelVeil.SPOILER, "")));
        tile(window, R.drawable.visibility_off, R.string.format_veil_sensitive,
                () -> draft.setVeil(new com.projectt48.T6.model.format.modelVeil(
                        com.projectt48.T6.model.format.modelVeil.SENSITIVE, "")));
        tile(window, R.drawable.visibility_off, R.string.format_veil_other, () -> askVeilLabel(ctx, draft));
        window.action(R.string.format_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("format : motif du flou");
    }

    /** The author's own warning, 60 characters at most. */
    private static void askVeilLabel(@NonNull Context ctx, @NonNull FormatDraft draft) {
        final WaveWindow window = WaveWindow.create(ctx).title(R.string.format_veil_title);
        final android.widget.EditText field = window.field(R.string.format_veil_label, null,
                android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setFilters(new android.text.InputFilter[]{
                new android.text.InputFilter.LengthFilter(com.projectt48.T6.model.format.modelVeil.MAX_LABEL)});
        window.action(R.string.format_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.action(R.string.format_veil_ok, WaveWindow.Kind.MAIN, shown -> {
            final String label = field.getText().toString().trim();
            if (label.isEmpty()) return;
            shown.dismiss();
            draft.setVeil(new com.projectt48.T6.model.format.modelVeil(
                    com.projectt48.T6.model.format.modelVeil.OTHER, label));
        });
        window.show("format : avertissement libre");
    }

    /** A tile of the window of « + »: the window closes, then {@code action} runs. */
    private static void tile(@NonNull WaveWindow menu, int icon, int label, @NonNull Runnable action) {
        menu.tile(icon, label, WaveWindow.Kind.NEUTRAL, shown -> {
            shown.dismiss();
            action.run();
        });
    }

    /**
     * {@code action}, when the account holds the purchase « contenus complexes »; its price and the purchases if not,
     * or why there is nothing to buy when the account's circle sells nothing (HiF would refuse the purchase).
     */
    @NonNull
    private Runnable complex(@NonNull Context ctx, @NonNull Runnable action) {
        return () -> {
            final com.projectt48.T6.model.modelCircleRights rights = server.get().rightsIn(currentGroup.get());
            final LocationOffer.ComplexRight right = LocationOffer.complexRight(rights);
            if (right == LocationOffer.ComplexRight.HELD) {
                action.run();
                return;
            }
            android.util.Log.i(InstanceContents.TAG, "contenu complexe demandé sur " + serverName(server.get())
                    + " sans l'achat « contenus complexes » : " + right);
            if (right == LocationOffer.ComplexRight.CLOSED) showClosed(ctx);
            else askPurchase(ctx, rights);
        };
    }

    /** The account's circle sells nothing (a fallen account): no price, no way to the purchases, only why. */
    private static void showClosed(@NonNull Context ctx) {
        final WaveWindow window = WaveWindow.create(ctx).title(R.string.complex_content_title)
                .message(R.string.complex_content_closed);
        window.action(R.string.complex_content_close, WaveWindow.Kind.NEUTRAL, null);
        window.show("contenu complexe : le cercle ne vend rien");
    }

    /**
     * The tile of the camera: it opens where the circle allows images (it was wired when the group opened) and the
     * group allows photos or videos, as the gallery; otherwise a short message says why.
     */
    private void openCamera() {
        final modelGroup group = currentGroup.get();
        if (!GroupContentRules.allows(group, enumGroupContent.image) && !GroupContentRules.allows(group, enumGroupContent.video)) {
            showError(R.string.group_content_forbidden_media, Snackbar.LENGTH_LONG);
            return;
        }
        if (!cameraWired) {
            showError(R.string.picker_image_no_authorise, Snackbar.LENGTH_LONG);
            return;
        }
        // the trigger asks for the camera permission first, then opens the camera over the messages
        cameraTrigger.callOnClick();
    }

    /** The purchase « contenus complexes » is missing: its price, and the purchases tab of the profile. */
    private static void askPurchase(@NonNull Context ctx, @Nullable com.projectt48.T6.model.modelCircleRights rights) {
        final double cost = rights == null ? -1 : rights.cost("complex_content");
        final String text = cost < 0 ? ctx.getString(R.string.complex_content_unknown)
                : ctx.getString(R.string.complex_content_offer,
                com.project_t48.t8.fonction.PointsText.number(ctx.getResources(), cost));
        final WaveWindow window = WaveWindow.create(ctx).title(R.string.complex_content_title).message(text);
        window.action(R.string.complex_content_open_purchases, WaveWindow.Kind.MAIN, dialog -> {
            dialog.dismiss();
            BubbleLaunch.open(ctx, com.project_t48.t8.activity.activitySecond.purchases(ctx), "achats");
        });
        window.action(R.string.complex_content_close, WaveWindow.Kind.NEUTRAL, null);
        window.show("contenu complexe : achat manquant" + (rights == null ? " (droits pas encore lus)" : ""));
    }

    /**
     * Asks what to send: always the city HiF reads from the address of the phone, and, when the user ticks it, the
     * precise position, asked for this message only. Where the server found no city for the phone's address during
     * this run ({@code located}), the precise position comes ticked, and the window says why.
     */
    private void askLocation() {
        final Context ctx = context;
        final modelGroup group = currentGroup.get();
        if (ctx == null || group == null) return;
        final ChatServer here = server.get();
        // the map may have been switched off since « + » opened (a « disabled » heard in between); the purchase was
        // checked by the tile itself (complex)
        final LocationOffer.Verdict verdict = LocationOffer.of(group, InstanceContents.mapOffered(ctx, here.address()),
                LocationOffer.complexRight(here.rightsIn(group)));
        if (verdict == LocationOffer.Verdict.MAP_OFF) {
            android.util.Log.i(InstanceContents.TAG, "localisation " + LocationOffer.describe(verdict));
            showError(R.string.map_disabled, Snackbar.LENGTH_LONG);
            return;
        }
        if (!GroupContentRules.allows(group, enumGroupContent.location)) {
            showError(GroupContentRules.refusal(enumGroupContent.location), Snackbar.LENGTH_LONG);
            return;
        }
        final boolean preciseFirst = LocationOffer.preciseFirst(here.address());
        final WaveWindow window = WaveWindow.create(ctx).title(R.string.location_send_title)
                .message(preciseFirst ? R.string.location_send_message_precise_first : R.string.location_send_message);
        // the box takes the v2 theme of the window (its texts, its tint)
        final CheckBox fine = new CheckBox(window.inflater().getContext());
        fine.setText(R.string.location_send_fine);
        fine.setChecked(preciseFirst);
        androidx.core.widget.TextViewCompat.setTextAppearance(fine, R.style.TextAppearance_T8_V2_Body);
        window.add(fine);
        window.action(R.string.location_send, WaveWindow.Kind.MAIN, dialog -> {
            dialog.dismiss();
            if (fine.isChecked()) sendFineLocation(ctx);
            else sendLocation(null, null);
        });
        window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("localisation");
    }

    private void sendFineLocation(@NonNull Context ctx) {
        activityPermission.ensure(ctx, activityPermission.Kind.LOCATION, () -> PreciseLocation.current(ctx, location -> {
            if (location == null) {
                android.util.Log.w(InstanceContents.TAG, "position précise introuvable (GPS) : rien n'est envoyé");
                showError(R.string.event_place_failed, Snackbar.LENGTH_LONG);
                return;
            }
            sendLocation(location.getLatitude(), location.getLongitude());
        }));
    }

    /**
     * Announces a message whose only media is a location ({@code complexMap}, no file), has it recorded, then has HiF
     * keep its location: HiF reads the city from the address of this call itself.
     */
    private void sendLocation(@Nullable Double latitude, @Nullable Double longitude) {
        final Context ctx = context;
        final modelGroup group = currentGroup.get();
        if (ctx == null || group == null) return;
        final String idGroup = group.getIdGroup();
        final ChatServer here = server.get();
        final String userId = here.idUser();
        final modelKeyGroupUser key = here.groupKey(idGroup);
        if (key == null) {
            showError(R.string.error_text_insert_message, Snackbar.LENGTH_SHORT);
            return;
        }
        final String idMessage = fonctionIdUtil.generate(enumLength.idMedium);
        final String idMedia = fonctionIdUtil.generate(enumLength.idMedium);

        final modelMedia media = new modelMedia();
        media.setName("location");
        media.setExtension(com.project_t48.t8.map.MessageLocationRules.EXTENSION);
        media.setPath("");
        media.setSize(0L);
        media.setMediaType(enumRefMedia.complexMap);
        final modelMediaSend send = new modelMediaSend();
        send.setIdSend(idMedia);
        send.setPosition(0);
        send.setPourcent(0);
        send.setDate(System.currentTimeMillis());
        send.setMediaSelectedBrut(media);
        final ArrayList<modelMediaSend> medias = new ArrayList<>();
        medias.add(send);

        final modelMessageGroup message = new modelMessageGroup();
        message.setIdGroup(idGroup);
        message.setIdMessage(idMessage);
        message.setMediaSends(medias);
        message.setIdUser(userId);
        message.setDate(System.currentTimeMillis());
        message.setMessage(null);
        message.setKeyMessage(key.getPresCall());
        here.relay(message);
        listener.onMediaMessageSent(idGroup, userId, idMessage, java.util.List.of(enumRefMedia.complexMap), null);

        final boolean fine = latitude != null;
        here.call(client -> client.maps().sendLocation(userId, idGroup, idMessage, idMedia, latitude, longitude),
                new t8Call.onResult<>() {
                    @Override
                    public void onSuccess(modelMessageLocation location) {
                        LocationMessages.keep(here.address(), location);
                        final boolean changed = LocationOffer.heard(here.address(), fine, null);
                        android.util.Log.i(InstanceContents.TAG, "localisation " + idMessage + " gardée par "
                                + serverName(here) + (fine ? " (position précise)" : " (ville lue d'après l'adresse)")
                                + (changed ? " ; la position précise n'est plus cochée d'office" : ""));
                    }

                    @Override
                    public void onFailure(@Nullable String reason) {
                        final boolean changed = LocationOffer.heard(here.address(), fine, reason);
                        android.util.Log.w(InstanceContents.TAG, "localisation " + idMessage + " refusée par "
                                + serverName(here) + " : « " + reason + " »" + (fine ? " (position précise)" : "")
                                + (changed ? " ; la position précise sera cochée d'office" : ""));
                        final Context current = context;
                        if (current == null) return;
                        if (maps.REASON_DISABLED.equals(reason)) {
                            InstanceContents.mapRefused(current, here.address(), "insertMessageLocation");
                        }
                        fonctionSnackBarService.make(current, locationRefusal(current, reason), Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    @NonNull
    private static String locationRefusal(@NonNull Context context, @Nullable String reason) {
        if (maps.REASON_LOCATED.equals(reason)) return context.getString(R.string.location_send_located);
        if (maps.REASON_COMPLEX.equals(reason)) return context.getString(R.string.location_send_complex);
        if (maps.REASON_DISABLED.equals(reason)) return context.getString(R.string.map_disabled);
        if (maps.REASON_CONVERSATION_LOCKED.equals(reason)) return context.getString(R.string.conversation_locked_refused);
        if (maps.REASON_FORBIDDEN_LOCATION.equals(reason)) {
            return context.getString(GroupContentRules.refusal(enumGroupContent.location));
        }
        return CallFailureText.of(context.getResources(), reason, null);
    }

    /**
     * Sends the attachments in the message {@code idMessage}, then empties the strip. To be called on the display
     * thread.
     *
     * <p>The controls used to be given back after waiting for both calls — a wait held on the display thread, which
     * froze the screen for as long as the network took. The message has already left through the WebSocket: nothing
     * forces the user to wait, a failure will be told by the error banner.
     */
    public void send(@NonNull String idMessage) {
        final Context ctx = context;
        if (ctx == null) return;

        setEnabled(false); // block the controls
        // the displayed attachments: the picker's as well as the camera's
        sendMedia(idMessage, snapshot());

        // The camera is no longer wired again here: wired once when opening the first group where the circle allows
        // it (onGroupOpened), it used to be wired at each sending, even without the circle's authorisation, leaving
        // the previous camera on and recomputing a full-screen blurred background on the display thread.
        new fonctionModificationInterface(ctx, null).ListenerPickerMedia(parent, true, true, this, R.color.color_Green, false);
        // the controls are given back even without a list of attachments: otherwise the input stayed blocked
        setEnabled(true); // unblock the controls
        clear();
    }

    /**
     * True when at least one item is attached.
     */
    public boolean hasAttachments() {
        return tiles.getItemCount() != 0;
    }

    /**
     * A copy of the attachments, in order: the picker's as well as the camera's.
     */
    @NonNull
    public ArrayList<modelMediaSend> snapshot() {
        return tiles.snapshot();
    }

    /**
     * Attaches a media taken by the camera. To be called on the display thread.
     */
    public void addFromCamera(@NonNull modelMediaSend media) {
        strip.setVisibility(View.VISIBLE);
        media.setPosition(tiles.getItemCount());
        tiles.add(media);
    }

    /**
     * Withdraws one attachment, by its ✕ (UI v2 part 5): it leaves the strip, which hides once empty, and its entry of
     * the gallery is forgotten (the same opening of the gallery does not attach it again).
     */
    private void withdraw(@NonNull modelMediaSend media) {
        tiles.remove(media);
        fromPicker.forget(media.getIdSend());
        // a touch runs on the display thread: the strip has already shortened
        android.util.Log.i("T8Attachments", "pièce jointe retirée par sa croix, " + tiles.getItemCount() + " restante(s)");
        if (tiles.getItemCount() == 0) strip.setVisibility(View.GONE);
    }

    /**
     * Removes all attachments and hides the strip.
     */
    public void clear() {
        fromPicker.clear();
        tiles.clear();
        strip.setVisibility(View.GONE);
    }

    /**
     * The picker returns its whole table at each selection change. The entries that are not known become attachments;
     * an entry unchecked since then stays attached.
     *
     * <p>The table belongs to the picker: it is not modified here.
     *
     * @param multipleSelect the picker's table
     * @param remove         unused: the picker leaves it {@code null}
     */
    @Override
    public void PickerResult(@Nullable ConcurrentHashMap<String, PickerItem> multipleSelect, Boolean remove) {
        // the list of attachments only moves on the display thread: the picker answers from its own threads
        fonctionCallHandlerSecure.runOnUiThread(() -> applyPickerResult(multipleSelect));
    }

    private void applyPickerResult(@Nullable ConcurrentHashMap<String, PickerItem> multipleSelect) {
        if (multipleSelect == null || multipleSelect.isEmpty()) return;

        final modelGroup group = currentGroup.get();
        final Map<String, modelMedia> table = new LinkedHashMap<>();
        enumGroupContent refused = null;
        for (Map.Entry<String, PickerItem> entry : multipleSelect.entrySet()) {
            final modelMedia media = entry.getValue().getMedia();
            // the content restriction of the group (HiF APRES-TESTS.md §3): a kind it forbids is not attached
            if (media != null && !GroupContentRules.allowsMedia(group, media.getMediaType())) {
                refused = GroupContentRules.of(media.getMediaType());
                continue;
            }
            table.put(entry.getKey(), media);
        }
        if (refused != null) showError(GroupContentRules.refusal(refused), Snackbar.LENGTH_LONG);
        for (modelMediaSend added : fromPicker.added(table)) {
            tiles.add(added);
        }
        strip.setVisibility(View.VISIBLE);
    }

    /**
     * Sends a message that carries these media: it is announced through the stream, the files are uploaded, then the
     * message is recorded. To be called on the display thread.
     *
     * <p>The announcement comes before the upload and goes to all members of the group: it only carries the remote
     * address where each file will be uploaded ({@link fonctionAttachMedia#announcedMedias}), never the file's path
     * on this phone. On the recipient's side the row shows the error image until the file arrives, then refreshes
     * with the final message that the upload sends.
     */
    private void sendMedia(@NonNull String idMessage, @NonNull ArrayList<modelMediaSend> medias) {
        sendMedia(idMessage, medias, null);
    }

    /** @param explicit the form of a message made whole here (a voice note); {@code null}: the one of the draft */
    private void sendMedia(@NonNull String idMessage, @NonNull ArrayList<modelMediaSend> medias,
                           @Nullable com.projectt48.T6.model.format.modelMessageFormat explicit) {
        final Context ctx = context;
        final modelGroup group = currentGroup.get();
        if (ctx == null || group == null) return;

        final String idGroup = group.getIdGroup();
        final ChatServer here = server.get();
        final String userId = here.idUser();
        final modelKeyGroupUser key = here.groupKey(idGroup);
        if (key == null) {
            showError(R.string.error_text_insert_message, Snackbar.LENGTH_SHORT);
            return;
        }
        final String subDir = fonctionAttachMedia.subDir(idGroup, idMessage);
        // two files with the same name (two « image.jpg » from different folders) would have the same remote path and
        // the second would overwrite the first: the names are made distinct HERE, before the announcement, the
        // recording, the upload and the other members' player, which all derive the path from the name. The copies
        // replace the input screen's list for the rest of the sending.
        final ArrayList<modelMediaSend> named = fonctionAttachMedia.withUniqueNames(medias);

        // an instance takes its files on its own resource server, each in a message of its own (HiF DISCUSSION.md
        // phase 3): no announcement on the main stream, nothing uploaded to the main server
        final java.util.List<java.io.File> files = new ArrayList<>();
        final java.util.List<String> names = new ArrayList<>();
        for (modelMediaSend chosen : named) {
            final modelMedia raw = chosen.getMediaSelectedBrut();
            if (raw == null || raw.getPath() == null || raw.getPath().isEmpty()) continue;
            final java.io.File file = new java.io.File(raw.getPath());
            files.add(file);
            names.add(raw.getName() != null && !raw.getName().isEmpty() ? raw.getName() : file.getName());
        }
        if (here.sendFiles(idGroup, files, names,
                reason -> showError(R.string.error_text_insert_message, Snackbar.LENGTH_SHORT))) {
            return;
        }

        modelMessageGroup message = new modelMessageGroup();
        message.setIdGroup(idGroup);
        message.setIdMessage(idMessage);
        // a copy at the remote address: the input screen's objects carry the local path, which the upload reads and
        // which image reduction modifies on another thread while the stream serialises them
        message.setMediaSends(fonctionAttachMedia.announcedMedias(userId, idGroup, idMessage, named));
        message.setIdUser(userId);
        message.setDate(System.currentTimeMillis());
        message.setMessage(null);
        message.setKeyMessage(key.getPresCall());
        // the form (HiF FORMATS.md) leaves with the media, then is off for the next message; one the media no longer
        // fit (one withdrawn, one added) is dropped and said, the message leaving as classic
        final java.util.List<enumRefMedia> kinds = kinds(named);
        final com.projectt48.T6.model.format.modelMessageFormat format;
        if (explicit != null) {
            format = explicit;
        } else {
            if (formats != null && formats.dropsKind(kinds)) {
                android.util.Log.i(TAG, "format " + formats.kind() + " retiré : les médias joints ne le portent plus " + kinds);
                showError(R.string.format_kind_dropped, Snackbar.LENGTH_LONG);
            }
            format = formats == null ? null : formats.forMedia(kinds);
            if (formats != null) formats.mediaSent();
        }
        message.setFormat(format);
        here.relay(message);

        // the upload goes to the main server's resources (an instance's own upload: DISCUSSION.md phases 3 and 4)
        new fonctionAttachMedia(ctx, session, message, subDir, named).send();
        listener.onMediaMessageSent(idGroup, userId, idMessage, kinds, format);
    }

    /**
     * A media has just been taken by the camera: it is measured off the display thread, judged against the circle
     * rule, then attached to the current message — or sent alone if the camera asked for it.
     *
     * @param sendImmediately send the media in a message of its own, without touching the attachments
     * @param mediaType       image or video
     * @param media           the file, or {@code null} if the capture failed
     */
    @Override
    public void CameraAction(boolean sendImmediately, enumRefMedia mediaType, @Nullable File media) {
        final Context ctx = context;
        if (ctx == null) return;
        // the content restriction of the group (HiF APRES-TESTS.md §3): a photo or a video it forbids is dropped
        if (!GroupContentRules.allowsMedia(currentGroup.get(), mediaType)) {
            final enumGroupContent kind = GroupContentRules.of(mediaType);
            if (kind != null) showError(GroupContentRules.refusal(kind), Snackbar.LENGTH_LONG);
            return;
        }

        new Thread(() -> {
            try {
                judgeCameraMedia(ctx, sendImmediately, mediaType, media);
            } catch (RuntimeException e) {
                // a raw thread that throws crashes the application: the capture is lost, the screen says so
                android.util.Log.w("AttachmentComposer", "média de la caméra illisible : " + e);
                fonctionCallHandlerSecure.runOnUiThread(() -> showError(R.string.picker_camera_media_no_authorise, Snackbar.LENGTH_SHORT));
            }
        }, "t8CameraMedia").start();
    }

    private void judgeCameraMedia(@NonNull Context ctx, boolean sendImmediately, enumRefMedia mediaType,
                                  @Nullable File media) {
        {
            if (media == null) return;

            modelMediaSend mediaContentSend = new modelMediaSend();
            modelMedia mediaSelectedBrut = new modelMedia();

            final String path = media.getAbsolutePath();
            mediaSelectedBrut.setPath(path);
            mediaSelectedBrut.setName(media.getName());
            mediaSelectedBrut.setMediaType(mediaType);
            // a file without an extension declares none
            mediaSelectedBrut.setExtension(CameraMediaRules.extensionOf(path));
            mediaContentSend.setDate(System.currentTimeMillis());
            mediaContentSend.setIdSend(fonctionIdUtil.generate(enumLength.idMedium));

            if (mediaType == enumRefMedia.simpleImage) {
                // in MB like the picker's media (see readImage) and the circle rule
                mediaSelectedBrut.setSize(fonctionCompilCircleRule.imageSizeMegabytes(media.length()));
            } else if (mediaType == enumRefMedia.simpleVideo) {
                MediaMetadataRetriever retriever = new MediaMetadataRetriever();
                // in minutes like the picker's media (see readVideo)
                long timeInMinute = 0;
                try {
                    retriever.setDataSource(ctx, Uri.fromFile(media));
                    final String time = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                    // a missing or unreadable duration gives a video without a duration, not an exception
                    if (time != null) timeInMinute = fonctionCompilCircleRule.videoDurationMinutes(Long.parseLong(time));
                } catch (RuntimeException ignored) {
                } finally {
                    try {
                        retriever.release();
                    } catch (IOException ignored) {
                    }
                }
                mediaSelectedBrut.setSize(timeInMinute);
            }
            mediaContentSend.setMediaSelectedBrut(mediaSelectedBrut);

            final fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(session, server.get().idUser(), currentGroup.get());
            final Long size = mediaSelectedBrut.getSize();
            final boolean video = mediaType == enumRefMedia.simpleVideo;
            // two limits: the size in MB (image and video alike) and, for a video, the duration in minutes
            final long sizeMb = fonctionCompilCircleRule.imageSizeMegabytes(media.length());
            final long durationMin = video && size != null ? size : 0L;
            final long sizeLimitMb = circleRule.getSizeRule();
            final long durationLimitMin = circleRule.getMediaDurationRuleMinutes();
            final CameraMediaRules.Verdict verdict = CameraMediaRules.check(mediaType, sizeMb, durationMin,
                    circleRule.infoCircleWs(R.integer.IMAGE, false), circleRule.infoCircleWs(R.integer.VIDEO, false),
                    sizeLimitMb, durationLimitMin, fonctionUserPreferences.getCompressImage());

            switch (verdict) {
                case ACCEPTED -> {
                    if (sendImmediately) {
                        // immediate sending: a message that only carries this media, without touching the attachments
                        // being written
                        final ArrayList<modelMediaSend> alone = new ArrayList<>();
                        alone.add(mediaContentSend);
                        fonctionCallHandlerSecure.runOnUiThread(() -> {
                            if (currentGroup.get() == null) return;
                            sendMedia(fonctionIdUtil.generate(enumLength.idMedium), alone);
                        });
                    } else {
                        fonctionCallHandlerSecure.runOnUiThread(() -> addFromCamera(mediaContentSend));
                    }
                }
                case TOO_LARGE -> fonctionCallHandlerSecure.runOnUiThread(() -> {
                    final Context shown = context;
                    if (shown == null) return;
                    // the refusal tells the circle's limit, and what the media weighs or lasts
                    final String text = video
                            ? shown.getString(R.string.media_video_too_large, durationLimitMin, sizeLimitMb, durationMin, sizeMb)
                            : shown.getString(R.string.media_image_too_large, sizeLimitMb, sizeMb);
                    fonctionSnackBarService.make(shown, text, Snackbar.LENGTH_LONG).show();
                });
                case NOT_ALLOWED -> fonctionCallHandlerSecure.runOnUiThread(
                        () -> showError(R.string.picker_camera_media_no_authorise, Snackbar.LENGTH_SHORT));
            }
        }
    }

    /** What is missing for a form; the slideshow says how many photos the circle allows. */
    private void showError(int text, int duration, int photos) {
        final Context ctx = context;
        if (ctx == null) return;
        final String said = text != 0 ? ctx.getString(text) : ctx.getString(R.string.format_need_photos, photos);
        fonctionSnackBarService.make(ctx, said, duration).show();
    }

    /**
     * Tells a failure in the banner, if the screen still exists.
     */
    private void showError(int text, int duration) {
        final Context ctx = context;
        if (ctx == null) return;
        fonctionSnackBarService.make(ctx, ctx.getResources().getString(text), duration).show();
    }
}
