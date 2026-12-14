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
 * Les pièces jointes du message en cours de rédaction : la bande de vignettes au-dessus de la saisie,
 * et ce qui l'alimente — le sélecteur de médias et la caméra.
 *
 * <p>La liste des vignettes appartient à cette classe, jamais à une autre conversation ; elle ne bouge
 * que sur le fil d'affichage. Les pièces jointes ne suivent pas l'utilisateur d'un groupe à l'autre.
 */
public final class AttachmentComposer implements fonctionPickerSelect.FonctionPickerResult, fonctionT8Dialog.ActionCamera {

    /** Logcat of the forms chosen and dropped (HiF FORMATS.md). */
    private static final String TAG = "T8Formats";

    /**
     * Ce que le contrôleur fait une fois les médias d'un message annoncés et leur dépôt lancé.
     */
    public interface Listener {
        /**
         * Il reste à enregistrer le message sur le serveur ; son échec seul intéresse l'écran.
         */
        void onMediaMessageSent(@NonNull String idGroup, @NonNull String idUser, @NonNull String idMessage,
                                @NonNull java.util.List<enumRefMedia> media,
                                @Nullable com.projectt48.T6.model.format.modelMessageFormat format);
    }

    /**
     * Rendu par {@link #release()} : un rappel de la caméra qui arrive après ne touche plus l'écran.
     */
    @Nullable
    private volatile Context context;
    /**
     * La session de chat : les droits du cercle de l'utilisateur courant se lisent dans son annuaire.
     */
    private final ChatSession session;
    private final Supplier<modelGroup> currentGroup;
    private final Listener listener;
    /**
     * Le panneau du chat, où se trouvent le sélecteur et la caméra.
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
     * La règle du cercle relevée à l'ouverture du groupe : le bouton des photos la consulte au clic.
     */
    @Nullable
    private fonctionCompilCircleRule rule;
    /**
     * Vrai une fois la caméra câblée : elle l'est une seule fois, au premier groupe où le cercle l'autorise.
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
     * Les entrées du sélecteur déjà jointes.
     */
    private final PickerAttachments fromPicker =
            new PickerAttachments(() -> fonctionIdUtil.generate(enumLength.idMedium));

    /**
     * @param session      la session de chat
     * @param parent       le panneau du chat : la bande de vignettes, « + » de la capsule, le sélecteur et
     *                     la caméra s'y trouvent
     * @param currentGroup le groupe affiché, ou {@code null}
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
     * Rend le contexte : ni un rappel de la caméra ni un bandeau d'erreur ne touche plus l'écran.
     */
    public void release() {
        context = null;
    }

    /**
     * Un groupe s'ouvre : les pièces jointes de l'ancien ne le suivent pas, la bande se cache, et la règle
     * du cercle est relevée. Elle décide de la tuile de la galerie, au clic, et de la caméra, câblée une seule
     * fois au premier groupe où elle est autorisée. Sans l'autorisation, un bandeau le dit.
     */
    public void onGroupOpened() {
        final Context ctx = context;
        if (ctx == null) return;

        clear();

        final fonctionCompilCircleRule current = new fonctionCompilCircleRule(session, server.get().idUser());
        rule = current;
        if (current.infoCircleWs(R.integer.IMAGE, false) && current.getSizeRule() > 0) {
            if (!cameraWired) {
                // la caméra ne s'ouvre qu'avec son autorisation, demandée au clic
                new fonctionModificationInterface(ctx, null).camera(parent.findViewById(R.id.include_camera),
                        activityPermission.gate(cameraTrigger, activityPermission.Kind.CAMERA), null, true, this);
                cameraWired = true;
            }
        } else {
            showError(R.string.picker_image_no_authorise, Snackbar.LENGTH_LONG);
        }
    }

    /**
     * La tuile de la galerie : la galerie s'ouvre si le cercle l'autorise, avec l'accès aux photos et aux
     * vidéos demandé à ce moment-là. Rien ne se passe tant qu'aucun groupe n'a été ouvert.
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
                            .ListenerPickerMedia(parent.findViewById(R.id.include_media_picker), null, true, true, this, R.color.color_Cyan_Light, true));
        } else {
            showError(R.string.picker_image_no_authorise, Snackbar.LENGTH_LONG);
        }
    }

    /**
     * Active ou bloque « + » de la capsule : il se bloque le temps d'un envoi.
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
        final LocationOffer.ComplexRight right = LocationOffer.complexRight(here.rights());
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
        final WaveWindow menu = WaveWindow.create(ctx).title(R.string.attach_title);
        tile(menu, R.drawable.perm_media, R.string.attach_gallery, this::openPicker);
        tile(menu, R.drawable.camera_alt, R.string.attach_camera, this::openCamera);
        if (GroupContentRules.allows(group, enumGroupContent.survey)) {
            // from the bubble the screen would open underneath it: the bubble folds first (G9)
            tile(menu, R.drawable.poll, R.string.attach_survey, complex(ctx, () -> BubbleLaunch.open(ctx,
                    com.project_t48.t8.survey.activitySurveyCreate.intent(ctx, idGroup), "création d'un sondage")));
        }
        if (GroupContentRules.allows(group, enumGroupContent.event)) {
            tile(menu, R.drawable.event, R.string.attach_event, complex(ctx, () -> BubbleLaunch.open(ctx,
                    com.project_t48.t8.event.activityEventCreate.intent(ctx, idGroup), "création d'un événement")));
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
            final com.projectt48.T6.model.modelCircleRights rights = server.get().rights();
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
                LocationOffer.complexRight(here.rights()));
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
        if (maps.REASON_FORBIDDEN_LOCATION.equals(reason)) {
            return context.getString(GroupContentRules.refusal(enumGroupContent.location));
        }
        return CallFailureText.of(context.getResources(), reason, null);
    }

    /**
     * Envoie les pièces jointes dans le message {@code idMessage}, puis vide la bande. À appeler sur le
     * fil d'affichage.
     *
     * <p>Les contrôles étaient rendus après l'attente des deux appels — une attente tenue sur le fil
     * d'affichage, qui figeait l'écran le temps du réseau. Le message est déjà parti par le WebSocket :
     * rien n'oblige l'utilisateur à patienter, un échec se dira par le bandeau d'erreur.
     */
    public void send(@NonNull String idMessage) {
        final Context ctx = context;
        if (ctx == null) return;

        setEnabled(false); // on bloque les control
        // les pièces jointes affichées : celles du sélecteur comme celles de la caméra
        sendMedia(idMessage, snapshot());

        // La caméra n'est plus recâblée ici : câblée une fois à l'ouverture du premier groupe où le cercle
        // l'autorise (onGroupOpened), elle l'était à chaque envoi, même sans l'autorisation du cercle, en laissant
        // la caméra précédente allumée et en recalculant un fond flouté plein écran sur le fil d'affichage.
        new fonctionModificationInterface(ctx, null).ListenerPickerMedia(parent, null, true, true, this, R.color.color_Green, false);
        // les contrôles se rendent même sans liste de pièces jointes : sinon la saisie restait bloquée
        setEnabled(true); // on debloque les control
        clear();
    }

    /**
     * Vrai quand au moins une pièce est jointe.
     */
    public boolean hasAttachments() {
        return tiles.getItemCount() != 0;
    }

    /**
     * Une copie des pièces jointes, dans l'ordre : celles du sélecteur comme celles de la caméra.
     */
    @NonNull
    public ArrayList<modelMediaSend> snapshot() {
        return tiles.snapshot();
    }

    /**
     * Joint un média pris par la caméra. À appeler sur le fil d'affichage.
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
     * Retire toutes les pièces jointes et cache la bande.
     */
    public void clear() {
        fromPicker.clear();
        tiles.clear();
        strip.setVisibility(View.GONE);
    }

    /**
     * Le sélecteur rend sa table entière à chaque changement de sélection. Les entrées qu'on ne connaît
     * pas deviennent des pièces jointes ; une entrée décochée depuis reste jointe.
     *
     * <p>La table appartient au sélecteur : elle n'est pas modifiée ici.
     *
     * @param multipleSelect la table du sélecteur
     * @param remove         inutilisé : le sélecteur le laisse à {@code null}
     */
    @Override
    public void PickerResult(@Nullable ConcurrentHashMap<String, PickerItem> multipleSelect, Boolean remove) {
        // la liste des pièces jointes ne bouge que sur le fil d'affichage : le sélecteur répond depuis ses fils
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
     * Envoie un message qui porte ces médias : il est annoncé par le flux, les fichiers sont déposés,
     * puis le message est enregistré. À appeler sur le fil d'affichage.
     *
     * <p>L'annonce précède le dépôt et part à tous les membres du groupe : elle ne porte que l'adresse
     * distante où chaque fichier sera déposé ({@link fonctionAttachMedia#announcedMedias}), jamais le
     * chemin du fichier sur ce téléphone. Chez le destinataire la ligne montre l'image d'erreur
     * jusqu'à l'arrivée du fichier, puis se rafraîchit avec le message définitif que le dépôt envoie.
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
        // deux fichiers de même nom (deux « image.jpg » de dossiers différents) auraient le même chemin
        // distant et le second écraserait le premier : les noms deviennent distincts ICI, avant l'annonce,
        // l'enregistrement, le dépôt et le lecteur des autres membres, qui tirent tous le chemin du nom.
        // Les copies remplacent la liste de l'écran de saisie pour toute la suite de l'envoi.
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
        // une copie à l'adresse distante : les objets de l'écran de saisie portent le chemin local, que le
        // dépôt lit et que la réduction d'image modifie sur un autre fil pendant que le flux les sérialise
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
     * Un média vient d'être pris par la caméra : il est mesuré hors du fil d'affichage, jugé d'après la
     * règle du cercle, puis joint au message en cours — ou envoyé seul si la caméra l'a demandé.
     *
     * @param sendImmediately envoyer le média dans un message à lui, sans toucher aux pièces jointes
     * @param mediaType       image ou vidéo
     * @param media           le fichier, ou {@code null} si la prise a échoué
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
                // un fil brut qui lève fait tomber l'application : la prise est perdue, l'écran le dit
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
            // un fichier sans extension n'en déclare pas
            mediaSelectedBrut.setExtension(CameraMediaRules.extensionOf(path));
            mediaContentSend.setDate(System.currentTimeMillis());
            mediaContentSend.setIdSend(fonctionIdUtil.generate(enumLength.idMedium));

            if (mediaType == enumRefMedia.simpleImage) {
                // en Mo comme les médias du sélecteur (voir readImage) et la règle du cercle
                mediaSelectedBrut.setSize(fonctionCompilCircleRule.imageSizeMegabytes(media.length()));
            } else if (mediaType == enumRefMedia.simpleVideo) {
                MediaMetadataRetriever retriever = new MediaMetadataRetriever();
                // en minutes comme les médias du sélecteur (voir readVideo)
                long timeInMinute = 0;
                try {
                    retriever.setDataSource(ctx, Uri.fromFile(media));
                    final String time = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                    // une durée absente ou illisible donne une vidéo sans durée, non une exception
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

            final fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(session, server.get().idUser());
            final Long size = mediaSelectedBrut.getSize();
            final boolean video = mediaType == enumRefMedia.simpleVideo;
            // deux limites : la taille en Mo (image comme vidéo) et, pour une vidéo, la durée en minutes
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
                        // envoi immédiat : un message qui ne porte que ce média, sans toucher aux pièces
                        // jointes en cours de rédaction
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
                    // le refus dit la limite du cercle, et ce que pèse ou dure le média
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
     * Dit un échec dans le bandeau, si l'écran existe encore.
     */
    private void showError(int text, int duration) {
        final Context ctx = context;
        if (ctx == null) return;
        fonctionSnackBarService.make(ctx, ctx.getResources().getString(text), duration).show();
    }
}
