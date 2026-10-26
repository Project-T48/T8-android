package com.project_t48.t8.adapter;

import android.content.Context;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewTreeLifecycleOwner;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.ui.PlayerView;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.project_t48.t8.R;
import com.project_t48.t8.client.sessionStorageAndroid;
import com.project_t48.t8.fonction.fonctionCommonDownloadBitmap;
import com.project_t48.t8.model.modelMediaContentRead;
import com.projectt48.T6.model.modelMessageGroup;

import java.util.List;
import java.util.Map;

/**
 * Les médias d'un message, en liste horizontale dans sa ligne du chat : une image se charge à la
 * taille de l'écran, une vidéo ne démarre qu'au toucher.
 *
 * <p>La liste vient du message ({@link modelMediaContentRead#of}) ; les fichiers se lisent sur le
 * serveur de ressources, qui exige le jeton de session — Glide le porte déjà par
 * {@link fonctionCommonDownloadBitmap}, le lecteur le reçoit de la même source.
 *
 * <p>Une vidéo n'a pas de vignette : Glide ne sait pas en extraire une d'une adresse distante, et
 * préparer un lecteur par ligne affichée épuiserait les décodeurs matériels du téléphone et
 * téléchargerait toutes les vidéos qui passent. Elle montre donc un fond neutre avec un bouton de
 * lecture ; le lecteur n'existe qu'une fois lancé, et se libère dès que la ligne quitte l'écran.
 */
public class adapterInternalItemMessage extends RecyclerView.Adapter<adapterInternalItemMessage.mediaHolder> {

    /**
     * Ce qui reste visible de l'élément suivant quand le message porte plusieurs médias.
     */
    private static final int PEEK_DP = 50;
    /**
     * La hauteur de la liste dans {@code item_message_group_media_content}, tant qu'elle n'est pas mesurée.
     */
    private static final int HEIGHT_DP = 250;

    private final inflaterContentMedia inflaterContentMedia;
    private final Context context;
    private final String urlBase;
    private final List<modelMediaContentRead> itemsList;
    /**
     * La taille d'un élément, mesurée une fois à la première ligne créée.
     */
    private int itemWidth = 0, itemHeight = 0;

    /**
     * Instantiates a new Adapter internal item message.
     *
     * @param context              the context
     * @param modelMessageGroup    le message dont on affiche les médias
     * @param inflaterContentMedia ce qui se passe au toucher d'une image
     */
    public adapterInternalItemMessage(Context context, modelMessageGroup modelMessageGroup,
                                      inflaterContentMedia inflaterContentMedia) {
        this.context = context;
        this.inflaterContentMedia = inflaterContentMedia;
        this.urlBase = context.getString(R.string.url_first_contact);
        this.itemsList = modelMediaContentRead.of(modelMessageGroup);
    }

    @NonNull
    @Override
    public mediaHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        measure(parent);
        final LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        final mediaHolder holder = viewType == modelMediaContentRead.TYPE_VIDEO
                ? new itemVideo(inflater.inflate(R.layout.item_list_video_text, parent, false))
                : new itemImage(inflater.inflate(R.layout.item_list_image_text, parent, false));
        // seul le premier média remplit la liste : plusieurs, et le bord du suivant laisse deviner qu'on peut défiler
        if (itemsList.size() > 1) {
            holder.itemView.setLayoutParams(new RecyclerView.LayoutParams(itemWidth, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        return holder;
    }

    @Override
    public int getItemViewType(int position) {
        return itemsList.get(position).getType();
    }

    @Override
    public void onBindViewHolder(@NonNull mediaHolder holder, int position) {
        holder.bind(itemsList.get(position));
    }

    @Override
    public int getItemCount() {
        return itemsList.size();
    }

    @Override
    public void onViewDetachedFromWindow(@NonNull mediaHolder holder) {
        super.onViewDetachedFromWindow(holder);
        holder.detach();
    }

    @Override
    public void onViewRecycled(@NonNull mediaHolder holder) {
        super.onViewRecycled(holder);
        holder.recycle();
    }

    /**
     * Mesure l'élément avec la métrique de l'application, qui n'est pas celle du système.
     */
    private void measure(@NonNull ViewGroup parent) {
        if (itemWidth > 0) return;

        final DisplayMetrics metrics = parent.getResources().getDisplayMetrics();
        final int width = parent.getWidth() > 0 ? parent.getWidth() : metrics.widthPixels;
        itemWidth = Math.max(1, itemsList.size() > 1 ? width - Math.round(PEEK_DP * metrics.density) : width);
        itemHeight = parent.getHeight() > 0 ? parent.getHeight() : Math.round(HEIGHT_DP * metrics.density);
    }

    /**
     * The interface Inflater content media.
     */
    public interface inflaterContentMedia {
        /**
         * Interface inflater content media.
         *
         * @param mediaContentRead the media content read
         * @param parent           the parent
         */
        void InterfaceInflaterContentMedia(modelMediaContentRead mediaContentRead, View parent);
    }

    /**
     * Une ligne de la liste. Une ligne recyclée repart de zéro : tout ce qu'elle a affiché est rendu
     * dans {@link #recycle()}.
     */
    abstract class mediaHolder extends RecyclerView.ViewHolder {
        /**
         * Le média affiché, lu par l'écouteur de toucher posé une fois pour toutes à la création.
         */
        @Nullable
        modelMediaContentRead current;

        mediaHolder(@NonNull View view) {
            super(view);
        }

        void bind(@NonNull modelMediaContentRead item) {
            current = item;
        }

        /**
         * La ligne quitte l'écran sans être recyclée.
         */
        void detach() {
        }

        void recycle() {
            current = null;
        }
    }

    /**
     * Une image : chargée par Glide à la taille de l'élément, jamais à celle de la photo.
     */
    private final class itemImage extends mediaHolder {
        private final ImageView image;

        itemImage(@NonNull View view) {
            super(view);
            image = view.findViewById(R.id.img_id);
            view.setOnClickListener(v -> {
                if (current != null) inflaterContentMedia.InterfaceInflaterContentMedia(current, itemView);
            });
        }

        @Override
        void bind(@NonNull modelMediaContentRead item) {
            super.bind(item);
            // un média introuvable montre l'image d'erreur ; le fond de la vue tient lieu d'attente
            new fonctionCommonDownloadBitmap(context, urlBase).setBackgroundGlide(item.getUrl())
                    .override(itemWidth, itemHeight)
                    .into(image);
        }

        @Override
        void recycle() {
            super.recycle();
            // la requête en cours s'arrête et le bitmap est rendu : la ligne recyclée ne montre pas l'image d'une autre
            Glide.with(context.getApplicationContext()).clear(image);
            image.setImageDrawable(null);
        }
    }

    /**
     * Une vidéo : un fond neutre et un bouton de lecture, puis un lecteur qui n'existe que le temps
     * de la lecture.
     */
    private final class itemVideo extends mediaHolder {
        private final PlayerView playerView;
        private final View playIcon;
        private final TextView status;
        /**
         * Le lecteur de la ligne, présent seulement tant que la vidéo est lancée.
         */
        @Nullable
        private ExoPlayer player;
        /**
         * Le cycle de vie de l'écran qui porte le lecteur, absent dans la bulle (une fenêtre sans activité).
         */
        @Nullable
        private LifecycleOwner owner;
        private final DefaultLifecycleObserver stopWatcher = new DefaultLifecycleObserver() {
            @Override
            public void onStop(@NonNull LifecycleOwner lifecycleOwner) {
                // l'application passe en arrière-plan : la vidéo ne continue pas de jouer
                if (player != null) player.pause();
            }
        };

        itemVideo(@NonNull View view) {
            super(view);
            playerView = view.findViewById(R.id.img_id);
            playIcon = view.findViewById(R.id.play_id);
            status = view.findViewById(R.id.status_id);
            view.setOnClickListener(v -> startPlayer());
        }

        @Override
        void bind(@NonNull modelMediaContentRead item) {
            super.bind(item);
            releasePlayer();
            status.setVisibility(View.GONE);
        }

        @Override
        void detach() {
            releasePlayer();
        }

        @Override
        void recycle() {
            releasePlayer();
            super.recycle();
        }

        @OptIn(markerClass = UnstableApi.class)
        private void startPlayer() {
            if (current == null || player != null) return;

            status.setVisibility(View.GONE);
            // le serveur de ressources veut le jeton de session sur chaque appel, la vidéo comme l'image
            final DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory();
            final String token = new sessionStorageAndroid(context).sessionToken();
            if (token != null && !token.isBlank()) http.setDefaultRequestProperties(Map.of("token", token));

            final ExoPlayer started = new ExoPlayer.Builder(context)
                    .setMediaSourceFactory(new DefaultMediaSourceFactory(new DefaultDataSource.Factory(context, http)))
                    // deux vidéos lancées ensemble ne parlent pas l'une sur l'autre : la première cède
                    .setAudioAttributes(AudioAttributes.DEFAULT, true)
                    .build();
            started.addListener(new Player.Listener() {
                @Override
                public void onPlayerError(@NonNull PlaybackException error) {
                    // introuvable, refusé ou coupé : la ligne le dit, et un nouveau toucher réessaie
                    releasePlayer();
                    status.setText(R.string.message_media_unavailable);
                    status.setVisibility(View.VISIBLE);
                }
            });
            started.setMediaItem(MediaItem.fromUri(urlBase + current.getUrl()));
            playerView.setPlayer(started);
            playIcon.setVisibility(View.GONE);
            started.prepare();
            started.play();
            player = started;

            owner = ViewTreeLifecycleOwner.get(itemView);
            if (owner != null) owner.getLifecycle().addObserver(stopWatcher);
        }

        private void releasePlayer() {
            if (owner != null) {
                owner.getLifecycle().removeObserver(stopWatcher);
                owner = null;
            }
            playIcon.setVisibility(View.VISIBLE);
            if (player == null) return;

            playerView.setPlayer(null);
            player.release();
            player = null;
        }
    }

}
