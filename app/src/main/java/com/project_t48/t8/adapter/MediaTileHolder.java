package com.project_t48.t8.adapter;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewStub;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.fonction.fonctionCommonDownloadBitmap;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.media.MediaImage;

import java.io.File;

/**
 * La tuile d'un média : une vignette, un badge facultatif (la taille d'une image, la durée d'une
 * vidéo) et un nom facultatif sous la vignette. Le sélecteur de médias, les médias d'un message et les
 * pièces jointes en cours de rédaction en dessinaient chacun une avec leur layout et leur code de
 * vignette ; la tuile s'écrit maintenant une fois.
 *
 * <p>Chaque liste règle sa tuile à la création, par les méthodes qui se chaînent ({@link #size},
 * {@link #corners}, {@link #titled}, {@link #badged}) : la taille de la carte et ses coins
 * appartiennent à l'écran qui l'utilise. UI v2 part 5: the card is a frame of glass ({@link Look#frame}),
 * without shadow, the media clipped inside it to the same curve; a chosen tile of the gallery is bordered
 * by the ambiance ({@link #showChosen}). À la liaison, elle donne la vignette, le badge, le nom et le
 * clic ; au recyclage, {@link #clearThumbnail()} rend le bitmap.
 */
public class MediaTileHolder extends RecyclerView.ViewHolder {

    @NonNull
    private final ViewGroup tile;
    /** What the frame holds (the media, its badge, its name), clipped to the frame's inner curve. */
    @NonNull
    private final View frame;
    /** The radius of the frame, in pixels: the micro-card's until {@link #corners} says otherwise. */
    private int radiusPx;
    /** The glass shown around the media, in pixels: none until {@link #corners} asks for a frame. */
    private int insetPx;
    private boolean chosen;
    @NonNull
    private final ImageView thumb;
    @NonNull
    private final TextView badge;
    @NonNull
    private final TextView title;
    @NonNull
    private final ProgressBar progress;

    public MediaTileHolder(@NonNull ViewGroup parent) {
        super(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_media_tile, parent, false));
        tile = itemView.findViewById(R.id.media_tile);
        frame = itemView.findViewById(R.id.media_frame);
        radiusPx = itemView.getResources().getDimensionPixelSize(R.dimen.v2_radius_micro);
        thumb = itemView.findViewById(R.id.media_thumb);
        badge = itemView.findViewById(R.id.media_badge);
        title = itemView.findViewById(R.id.media_title);
        progress = itemView.findViewById(R.id.media_progress);
        dressFrame();
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(
                Look.of(itemView.getContext()).ambiance().accent()));
    }

    /**
     * Lays the frame: its glass (chosen or not), answering the touch, and the media clipped to the inner curve.
     */
    private void dressFrame() {
        final Look look = Look.of(itemView.getContext());
        tile.setBackground(look.pressable(look.frame(radiusPx, chosen)));
        tile.setClipToOutline(true);
        tile.setPadding(insetPx, insetPx, insetPx, insetPx);
        final int inner = Math.max(0, radiusPx - insetPx);
        frame.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), inner);
            }
        });
        frame.setClipToOutline(true);
    }

    private int px(int dp) {
        return fonctionModificationInterface.convertDpToPx(itemView.getContext(), dp);
    }

    /**
     * La taille de la carte, en dp ; {@link ViewGroup.LayoutParams#MATCH_PARENT} et
     * {@link ViewGroup.LayoutParams#WRAP_CONTENT} laissent la liste décider.
     */
    @NonNull
    public MediaTileHolder size(int widthDp, int heightDp) {
        final ViewGroup.LayoutParams params = itemView.getLayoutParams();
        params.width = widthDp > 0 ? px(widthDp) : widthDp;
        params.height = heightDp > 0 ? px(heightDp) : heightDp;
        return this;
    }

    /**
     * Les coins de la carte, en dp. {@code framed} montre le verre autour du média (les médias d'un
     * message : « un encadrement vitré propre » des planches) ; sans lui, le média touche le liseré.
     * There is no shadow any more (v2: clean contours, no halo).
     */
    @NonNull
    public MediaTileHolder corners(int radiusDp, boolean framed) {
        radiusPx = px(radiusDp);
        insetPx = framed ? px(FRAME_DP) : 0;
        dressFrame();
        return this;
    }

    /** The side of the tick of a chosen tile, in dp. */
    private static final int TICK_DP = 12;

    /** The glass shown around a framed media, in dp. */
    private static final int FRAME_DP = 4;

    /**
     * Shows whether the tile is chosen (the gallery): the frame bordered by the ambiance and its badge a chip of the
     * ambiance when it is, the neutral glass otherwise. One look per binding, a recycled tile included.
     */
    public void showChosen(boolean chosen) {
        this.chosen = chosen;
        dressFrame();
        final Look look = Look.of(itemView.getContext());
        badge.setBackground(chosen ? look.chip() : look.micro(true));
        // a tick says the choice too: never the colour alone
        android.graphics.drawable.Drawable tick = null;
        if (chosen) {
            tick = androidx.appcompat.content.res.AppCompatResources.getDrawable(itemView.getContext(), R.drawable.check);
            if (tick != null) {
                tick = tick.mutate();
                tick.setTint(look.color(R.color.v2_text));
                final int side = px(TICK_DP);
                tick.setBounds(0, 0, side, side);
            }
        }
        badge.setCompoundDrawablesRelative(tick, null, null, null);
        badge.setCompoundDrawablePadding(px(2));
    }

    /**
     * Montre le nom du média sous la vignette, sur une ligne de cette hauteur.
     */
    @NonNull
    public MediaTileHolder titled(int heightDp) {
        title.getLayoutParams().height = px(heightDp);
        Views.setVisible(title, true);
        return this;
    }

    /**
     * Montre le badge (taille ou durée) en haut de la vignette, dans une micro-carte ronde.
     */
    @NonNull
    public MediaTileHolder badged() {
        badge.setBackground(Look.of(itemView.getContext()).micro(true));
        Views.setVisible(badge, true);
        return this;
    }

    /**
     * Shows the ✕ of an attachment not sent yet (part 5, owner 2026-12-01: « Vignettes avec ✕ pour retirer »), a
     * round micro-card in the corner of the frame; {@code onRemove} withdraws the attachment.
     */
    @NonNull
    public MediaTileHolder removable(@NonNull View.OnClickListener onRemove) {
        final android.widget.ImageButton remove = itemView.findViewById(R.id.media_remove);
        final Look look = Look.of(itemView.getContext());
        remove.setBackground(look.pressable(look.micro(true)));
        remove.setImageTintList(android.content.res.ColorStateList.valueOf(look.color(R.color.v2_text)));
        remove.setOnClickListener(onRemove);
        Views.setVisible(remove, true);
        return this;
    }

    /**
     * La tuile ne se touche pas : une pièce jointe se voit, elle n'a pas d'action (sinon son ✕).
     */
    @NonNull
    public MediaTileHolder inert() {
        tile.setClickable(false);
        tile.setFocusable(false);
        return this;
    }

    /**
     * Décrit la vignette aux lecteurs d'écran ; sans description elle reste muette.
     */
    @NonNull
    public MediaTileHolder describeThumb(@StringRes int description) {
        thumb.setContentDescription(itemView.getContext().getString(description));
        thumb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        return this;
    }

    /**
     * Décrit la tuile entière aux lecteurs d'écran (une vidéo se lit d'un toucher sur la tuile).
     */
    @NonNull
    public MediaTileHolder describeTile(@StringRes int description) {
        tile.setContentDescription(itemView.getContext().getString(description));
        return this;
    }

    /**
     * Fait de la tuile celle d'une vidéo à lire : le dessus (fond, bouton de lecture, lecteur, état)
     * est gonflé, et la vignette cède la place. Les autres tuiles ne le gonflent jamais.
     *
     * @return la racine du dessus, où se trouvent {@code media_player}, {@code media_play} et
     * {@code media_status}
     */
    @NonNull
    public View inflateVideoLayer() {
        thumb.setVisibility(View.GONE);
        return ((ViewStub) itemView.findViewById(R.id.media_video_stub)).inflate();
    }

    @NonNull
    public View tile() {
        return tile;
    }

    @NonNull
    public ImageView thumb() {
        return thumb;
    }

    @NonNull
    public TextView title() {
        return title;
    }

    @NonNull
    public TextView badge() {
        return badge;
    }

    public void setTitle(@Nullable CharSequence text) {
        title.setText(text);
    }

    public void setBadge(@Nullable CharSequence text) {
        badge.setText(text);
    }

    /**
     * L'avancement d'un envoi, en pour cent : la barre couvre la vignette tant que l'envoi avance, et
     * disparaît quand il n'a pas commencé.
     */
    public void setProgress(int percent) {
        final boolean sending = percent > 0;
        Views.setVisible(progress, sending);
        if (sending) progress.setProgress(percent);
    }

    /**
     * Ce que fait le toucher de la tuile.
     */
    public void setOnTileClick(@Nullable View.OnClickListener listener) {
        tile.setOnClickListener(listener);
    }

    /**
     * Ce que Glide reçoit pour un média du téléphone. Un chemin de fichier n'est pas une Uri pour lui :
     * il est donné comme fichier ; une adresse de contenu reste une chaîne.
     */
    @Nullable
    static Object localSource(@Nullable String path) {
        return path != null && path.startsWith("/") ? new File(path) : path;
    }

    /**
     * La vignette d'un média du téléphone, une photo ou une vidéo (Glide en tire une image), décodée
     * au côté demandé et non à la taille de l'original. Glide annule le chargement d'une vue réutilisée :
     * la vignette d'une autre ligne ne s'y pose plus.
     *
     * @param sizePx le côté, en pixels, du décodage
     * @param error  l'image si le média ne se lit pas, ou 0 pour garder le fond
     */
    public void showLocalThumbnail(@Nullable String path, int sizePx, @DrawableRes int error) {
        RequestBuilder<Drawable> request = Glide.with(thumb).load(localSource(path))
                .override(sizePx, sizePx)
                .centerCrop();
        if (error != 0) request = request.error(error);
        request.into(thumb);
    }

    /**
     * L'image d'un média du serveur de ressources, qui exige le jeton de session : {@link MediaImage} la
     * demande (jeton et délais de {@link fonctionCommonDownloadBitmap}) et la redemande si le réseau ou la
     * session ne sont pas prêts. Seul un média réellement introuvable montre l'image d'erreur ; le fond de la
     * vignette tient lieu d'attente.
     *
     * @param url le chemin du média sur le serveur de ressources, tel qu'il est enregistré
     */
    public void showRemoteThumbnail(@NonNull Context context, @Nullable String url,
                                    int widthPx, int heightPx) {
        MediaImage.show(thumb, url, widthPx, heightPx);
    }

    /**
     * Un toucher sur une vignette que {@link MediaImage} a abandonnée (l'image « introuvable » est montrée)
     * relance sa lecture plutôt que d'ouvrir l'aperçu d'un média absent.
     *
     * @return vrai si la lecture a été relancée, faux si la vignette n'était pas abandonnée (le toucher garde
     * son sens habituel)
     */
    public boolean retryThumbnail(@NonNull Context context, @Nullable String url, int widthPx, int heightPx) {
        if (!MediaImage.gaveUp(thumb)) return false;
        showRemoteThumbnail(context, url, widthPx, heightPx);
        return true;
    }

    /**
     * La tuile rend sa vignette : la requête en cours et sa reprise s'arrêtent et le bitmap est libéré, la
     * ligne recyclée ne montre pas l'image d'une autre.
     */
    public void clearThumbnail() {
        MediaImage.clear(thumb);
        thumb.setImageDrawable(null);
    }
}
