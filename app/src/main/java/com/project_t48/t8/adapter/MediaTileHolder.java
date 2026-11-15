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
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.project_t48.t8.R;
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
 * {@link #corners}, {@link #titled}, {@link #badged}) : la taille de la carte, ses coins et son ombre
 * appartiennent à l'écran qui l'utilise. À la liaison, elle donne la vignette, le badge, le nom et le
 * clic ; au recyclage, {@link #clearThumbnail()} rend le bitmap.
 */
public class MediaTileHolder extends RecyclerView.ViewHolder {

    @NonNull
    private final CardView tile;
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
        thumb = itemView.findViewById(R.id.media_thumb);
        badge = itemView.findViewById(R.id.media_badge);
        title = itemView.findViewById(R.id.media_title);
        progress = itemView.findViewById(R.id.media_progress);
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
     * Les coins et l'ombre de la carte, en dp. {@code compatPadding} réserve la place de l'ombre
     * autour de la carte, comme sur les anciennes versions d'Android.
     */
    @NonNull
    public MediaTileHolder corners(int radiusDp, int elevationDp, boolean compatPadding) {
        tile.setRadius(px(radiusDp));
        tile.setCardElevation(px(elevationDp));
        tile.setUseCompatPadding(compatPadding);
        tile.setPreventCornerOverlap(true);
        return this;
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
     * Montre le badge (taille ou durée) en haut de la vignette, en blanc.
     */
    @NonNull
    public MediaTileHolder badged() {
        badge.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.color_White));
        Views.setVisible(badge, true);
        return this;
    }

    /**
     * La tuile ne se touche pas : une pièce jointe se voit, elle n'a pas d'action.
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
    public CardView tile() {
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
