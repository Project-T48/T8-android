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

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityPermission;
import com.project_t48.t8.adapter.adapterSendMediaContent;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.event.PreciseLocation;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.bubble.BubbleLaunch;
import com.project_t48.t8.fonction.InstanceContents;
import com.project_t48.t8.fonction.WindowDialogs;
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

    /**
     * Ce que le contrôleur fait une fois les médias d'un message annoncés et leur dépôt lancé.
     */
    public interface Listener {
        /**
         * Il reste à enregistrer le message sur le serveur ; son échec seul intéresse l'écran.
         */
        void onMediaMessageSent(@NonNull String idGroup, @NonNull String idUser, @NonNull String idMessage);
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
    private final ImageView addMedia, addCamera, addLocation;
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
    /**
     * Les entrées du sélecteur déjà jointes.
     */
    private final PickerAttachments fromPicker =
            new PickerAttachments(() -> fonctionIdUtil.generate(enumLength.idMedium));

    /**
     * @param session      la session de chat
     * @param parent       le panneau du chat : la bande de vignettes, les boutons photos et caméra, le
     *                     sélecteur et la caméra s'y trouvent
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
        final View mediaInclude = parent.findViewById(R.id.include_media);
        this.addMedia = mediaInclude.findViewById(R.id.add_media_content_by_gallery);
        this.addCamera = mediaInclude.findViewById(R.id.add_media_content_by_camera);
        this.addLocation = mediaInclude.findViewById(R.id.add_media_content_by_location);
        this.tiles = new adapterSendMediaContent(context);
        strip.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
        strip.setAdapter(tiles);
        addMedia.setOnClickListener(view -> openPicker());
        // G8 (tests of 2026-11-24): the button of the location became the one of every complex content
        addLocation.setOnClickListener(view -> askComplex());
    }

    /**
     * Rend le contexte : ni un rappel de la caméra ni un bandeau d'erreur ne touche plus l'écran.
     */
    public void release() {
        context = null;
    }

    /**
     * Un groupe s'ouvre : les pièces jointes de l'ancien ne le suivent pas, la bande se cache, et la règle
     * du cercle est relevée. Elle décide du bouton des photos, au clic, et de la caméra, câblée une seule
     * fois au premier groupe où elle est autorisée. Sans l'autorisation, un bandeau le dit.
     */
    public void onGroupOpened() {
        final Context ctx = context;
        if (ctx == null) return;

        clear();
        addLocation.setVisibility(offersComplex(ctx, currentGroup.get()) ? View.VISIBLE : View.GONE);

        final fonctionCompilCircleRule current = new fonctionCompilCircleRule(session, server.get().idUser());
        rule = current;
        if (current.infoCircleWs(R.integer.IMAGE, false) && current.getSizeRule() > 0) {
            if (!cameraWired) {
                // la caméra ne s'ouvre qu'avec son autorisation, demandée au clic
                new fonctionModificationInterface(ctx, null).camera(parent.findViewById(R.id.include_camera),
                        activityPermission.gate(addCamera, activityPermission.Kind.CAMERA), null, true, this);
                cameraWired = true;
            }
        } else {
            showError(R.string.picker_image_no_authorise, Snackbar.LENGTH_LONG);
        }
    }

    /**
     * Le bouton des photos : la galerie s'ouvre si le cercle l'autorise, avec l'accès aux photos et aux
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
     * Active ou bloque les boutons photos et caméra : ils se bloquent le temps d'un envoi.
     */
    public void setEnabled(boolean enabled) {
        addMedia.setEnabled(enabled);
        addCamera.setEnabled(enabled);
        addLocation.setEnabled(enabled);
    }

    // ------------------------------------------------------------------ the location (HiF CARTE.md §4.1)

    /** A location may be sent where HiF offers the map and the group allows locations. HiF checks it again. */
    private static boolean offersLocation(@NonNull Context context, @Nullable modelGroup group) {
        return group != null && InstanceContents.mapOffered(context)
                && GroupContentRules.allows(group, enumGroupContent.location);
    }

    // ------------------------------------------------------------------ the complex contents (G8)

    /**
     * The button of the complex contents shows wherever the group allows one of them (a survey, an event, a location),
     * with or without the purchase « contenus complexes » (G8, tests of 2026-11-24: no action of the chat led to them,
     * and the location button hid itself without the purchase, without saying why).
     */
    private static boolean offersComplex(@NonNull Context context, @Nullable modelGroup group) {
        return group != null && (GroupContentRules.allows(group, enumGroupContent.survey)
                || GroupContentRules.allows(group, enumGroupContent.event) || offersLocation(context, group));
    }

    /**
     * What may be created in the group shown: a survey, an event, a location. Without the purchase « contenus
     * complexes » (owner's rule of 2026-11-14), its price and the way to the purchases instead.
     */
    private void askComplex() {
        final Context ctx = context;
        final modelGroup group = currentGroup.get();
        if (ctx == null || group == null || group.getIdGroup() == null) return;
        final com.projectt48.T6.model.modelCircleRights rights = server.get().rights();
        if (rights == null || !rights.complexContent()) {
            askPurchase(ctx, rights);
            return;
        }
        final String idGroup = group.getIdGroup();
        final java.util.List<Integer> labels = new ArrayList<>();
        final java.util.List<Integer> icons = new ArrayList<>();
        final java.util.List<Runnable> actions = new ArrayList<>();
        if (GroupContentRules.allows(group, enumGroupContent.survey)) {
            labels.add(R.string.survey_new);
            icons.add(R.drawable.poll);
            // from the bubble the screen would open underneath it: the bubble folds first (G9)
            actions.add(() -> BubbleLaunch.open(ctx, com.project_t48.t8.survey.activitySurveyCreate.intent(ctx, idGroup),
                    "création d'un sondage"));
        }
        if (GroupContentRules.allows(group, enumGroupContent.event)) {
            labels.add(R.string.event_new);
            icons.add(R.drawable.event);
            actions.add(() -> BubbleLaunch.open(ctx, com.project_t48.t8.event.activityEventCreate.intent(ctx, idGroup),
                    "création d'un événement"));
        }
        if (offersLocation(ctx, group)) {
            labels.add(R.string.location_send_title);
            icons.add(R.drawable.location_on);
            actions.add(this::askLocation);
        }
        if (labels.isEmpty()) {
            showError(R.string.complex_content_none, Snackbar.LENGTH_LONG);
            return;
        }
        // a menu of actions as tiles (« New Chat / Action » of the boards, part 1 of HiF INTERFACE-V2-PARTIES.md); from
        // the bubble it is an overlay window, or Android kills T8 (defect D20)
        final WaveWindow menu = WaveWindow.create(ctx).title(R.string.complex_content_title);
        for (int i = 0; i < labels.size(); i++) {
            final Runnable action = actions.get(i);
            menu.tile(icons.get(i), labels.get(i), WaveWindow.Kind.NEUTRAL, shown -> {
                shown.dismiss();
                action.run();
            });
        }
        menu.action(R.string.complex_content_close, WaveWindow.Kind.NEUTRAL, null);
        menu.show("contenu complexe : choix");
    }

    /** The purchase « contenus complexes » is missing: its price, and the purchases tab of the profile. */
    private static void askPurchase(@NonNull Context ctx, @Nullable com.projectt48.T6.model.modelCircleRights rights) {
        final double cost = rights == null ? -1 : rights.cost("complex_content");
        final String text = cost < 0 ? ctx.getString(R.string.complex_content_unknown)
                : ctx.getString(R.string.complex_content_offer,
                com.project_t48.t8.fonction.PointsText.number(ctx.getResources(), cost));
        WindowDialogs.show(new MaterialAlertDialogBuilder(ctx)
                .setTitle(R.string.complex_content_title)
                .setMessage(text)
                .setPositiveButton(R.string.complex_content_open_purchases, (dialog, which) ->
                        BubbleLaunch.open(ctx, com.project_t48.t8.activity.activitySecond.purchases(ctx), "achats"))
                .setNegativeButton(R.string.complex_content_close, null),
                "contenu complexe : achat manquant" + (rights == null ? " (droits pas encore lus)" : ""));
    }

    /**
     * Asks what to send: always the city HiF reads from the address of the phone, and, when the user ticks it, the
     * precise position, asked for this message only.
     */
    private void askLocation() {
        final Context ctx = context;
        final modelGroup group = currentGroup.get();
        if (ctx == null || group == null) return;
        if (!GroupContentRules.allows(group, enumGroupContent.location)) {
            showError(GroupContentRules.refusal(enumGroupContent.location), Snackbar.LENGTH_LONG);
            return;
        }
        final CheckBox fine = new CheckBox(ctx);
        fine.setText(R.string.location_send_fine);
        final int padding = fonctionModificationInterface.convertDpToPx(ctx, 20);
        fine.setPadding(fine.getPaddingLeft(), padding / 2, fine.getPaddingRight(), 0);
        final android.widget.FrameLayout holder = new android.widget.FrameLayout(ctx);
        holder.setPadding(padding, 0, padding, 0);
        holder.addView(fine);
        WindowDialogs.show(new MaterialAlertDialogBuilder(ctx)
                .setTitle(R.string.location_send_title)
                .setMessage(R.string.location_send_message)
                .setView(holder)
                .setPositiveButton(R.string.location_send, (dialog, which) -> {
                    if (fine.isChecked()) sendFineLocation(ctx);
                    else sendLocation(null, null);
                })
                .setNegativeButton(android.R.string.cancel, null), "localisation");
    }

    private void sendFineLocation(@NonNull Context ctx) {
        activityPermission.ensure(ctx, activityPermission.Kind.LOCATION, () -> PreciseLocation.current(ctx, location -> {
            if (location == null) {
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
        listener.onMediaMessageSent(idGroup, userId, idMessage);

        here.call(client -> client.maps().sendLocation(userId, idGroup, idMessage, idMedia, latitude, longitude),
                new t8Call.onResult<>() {
                    @Override
                    public void onSuccess(modelMessageLocation location) {
                        LocationMessages.keep(here.address(), location);
                    }

                    @Override
                    public void onFailure(@Nullable String reason) {
                        final Context current = context;
                        if (current == null) return;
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
        here.relay(message);

        // the upload goes to the main server's resources (an instance's own upload: DISCUSSION.md phases 3 and 4)
        new fonctionAttachMedia(ctx, session, message, subDir, named).send();
        listener.onMediaMessageSent(idGroup, userId, idMessage);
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

    /**
     * Dit un échec dans le bandeau, si l'écran existe encore.
     */
    private void showError(int text, int duration) {
        final Context ctx = context;
        if (ctx == null) return;
        fonctionSnackBarService.make(ctx, ctx.getResources().getString(text), duration).show();
    }
}
