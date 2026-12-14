package com.project_t48.t8.adapter;

import android.content.Context;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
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
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.ui.PlayerView;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.ResourceAccess;
import com.project_t48.t8.media.MediaAccess;
import com.project_t48.t8.media.MediaFailure;
import com.project_t48.t8.media.MediaLog;
import com.project_t48.t8.media.RetryLoop;
import com.project_t48.t8.media.RetryPolicy;
import com.project_t48.t8.model.modelMediaContentRead;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.records.resourceLocation;

import java.util.List;
import java.util.Map;

/**
 * Les médias d'un message, en liste horizontale dans sa ligne du chat : une image se charge à la
 * taille de l'écran, une vidéo ou un son ne démarre qu'au toucher.
 *
 * <p>La liste vient du message ({@link modelMediaContentRead#of}) ; les fichiers se lisent sur le
 * serveur de ressources, qui exige le jeton de session — Glide le porte déjà par
 * {@link fonctionCommonDownloadBitmap}, le lecteur le reçoit de la même source ({@link ResourceAccess}).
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
    /**
     * How far a video must have played for its loop to count as a success, and so for a connection dropped
     * later to start a new loop: a stream that stops as soon as it starts, every time, spends the tries of one
     * loop (three retries) and is given up, instead of reconnecting for ever.
     */
    private static final long PROGRESS_MS = 1_000;
    /**
     * Les coins et l'ombre de la tuile d'un média, en dp.
     */
    private static final int CORNER_DP = 12;

    /** The rows of the forms of the media batch (HiF FORMATS.md), apart from the types of {@link modelMediaContentRead}. */
    private static final int TYPE_BEFORE_AFTER = 100;
    private static final int TYPE_SLIDESHOW = 101;
    private static final int TYPE_VOICE = 102;
    private static final int TYPE_LOOP = 103;

    /** How a sound or a video of a form plays. */
    private enum Shape { PLAIN, VOICE, SLIDESHOW, LOOP }

    private final inflaterContentMedia inflaterContentMedia;
    private final Context context;
    private final List<modelMediaContentRead> itemsList;
    /** The form the media are shown in: one unknown to this version is the classic one. */
    private final com.projectt48.T6.model.format.enumMessageFormat format;
    /** The wave of a voice note, or {@code null}. */
    @Nullable
    private final com.projectt48.T6.model.format.modelVoiceWave wave;
    /** The photos of a slideshow, in order; empty for any other form. */
    private final List<String> slides = new java.util.ArrayList<>();
    /**
     * True when the media are drawn as one tile (before/after, slideshow): the list holds one row whatever the number
     * of its files.
     */
    private final boolean single;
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
        this.itemsList = modelMediaContentRead.of(modelMessageGroup);
        final com.projectt48.T6.model.format.modelMessageFormat sent = modelMessageGroup == null ? null
                : modelMessageGroup.getFormat();
        this.format = com.projectt48.T7.chat.MessageFormats.shown(sent);
        this.wave = sent == null ? null : sent.wave();
        this.single = shapedAsOne();
    }

    /**
     * Before/after with its two photos, a slideshow with its photos then its sound: one tile. A form whose media did
     * not all arrive (one refused, not uploaded yet) shows them as classic.
     */
    private boolean shapedAsOne() {
        final int count = itemsList.size();
        if (format == com.projectt48.T6.model.format.enumMessageFormat.beforeAfter) {
            return count == 2 && itemsList.get(0).getType() == modelMediaContentRead.TYPE_IMAGE
                    && itemsList.get(1).getType() == modelMediaContentRead.TYPE_IMAGE;
        }
        if (format == com.projectt48.T6.model.format.enumMessageFormat.soundSlideshow && count >= 2
                && itemsList.get(count - 1).getType() == modelMediaContentRead.TYPE_SOUND) {
            for (int i = 0; i < count - 1; i++) {
                if (itemsList.get(i).getType() != modelMediaContentRead.TYPE_IMAGE) return false;
            }
            for (int i = 0; i < count - 1; i++) slides.add(itemsList.get(i).getUrl());
            return true;
        }
        return false;
    }

    @NonNull
    @Override
    public mediaHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        measure(parent);
        final mediaHolder holder;
        if (viewType == TYPE_BEFORE_AFTER) holder = new itemBeforeAfter(parent);
        else if (viewType == TYPE_SLIDESHOW) holder = new itemPlayer(parent, true, Shape.SLIDESHOW);
        else if (viewType == TYPE_VOICE) holder = new itemPlayer(parent, true, Shape.VOICE);
        else if (viewType == TYPE_LOOP) holder = new itemPlayer(parent, false, Shape.LOOP);
        else if (viewType == modelMediaContentRead.TYPE_VIDEO) holder = new itemPlayer(parent, false, Shape.PLAIN);
        else if (viewType == modelMediaContentRead.TYPE_SOUND) holder = new itemPlayer(parent, true, Shape.PLAIN);
        else if (viewType == modelMediaContentRead.TYPE_LOCATION) holder = new itemLocation(parent);
        else holder = new itemImage(parent);
        // seul le premier média remplit la liste : plusieurs, et le bord du suivant laisse deviner qu'on peut défiler
        if (getItemCount() > 1) {
            holder.itemView.setLayoutParams(new RecyclerView.LayoutParams(itemWidth, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        return holder;
    }

    @Override
    public int getItemViewType(int position) {
        if (single) {
            return format == com.projectt48.T6.model.format.enumMessageFormat.beforeAfter ? TYPE_BEFORE_AFTER : TYPE_SLIDESHOW;
        }
        final int type = itemsList.get(position).getType();
        if (format == com.projectt48.T6.model.format.enumMessageFormat.voiceNote && type == modelMediaContentRead.TYPE_SOUND) {
            return TYPE_VOICE;
        }
        if (format == com.projectt48.T6.model.format.enumMessageFormat.shortLoop && type == modelMediaContentRead.TYPE_VIDEO) {
            return TYPE_LOOP;
        }
        return type;
    }

    @Override
    public void onBindViewHolder(@NonNull mediaHolder holder, int position) {
        // the slideshow's row is its sound (the last media), its photos come from slides
        holder.bind(single && format == com.projectt48.T6.model.format.enumMessageFormat.soundSlideshow
                ? itemsList.get(itemsList.size() - 1) : itemsList.get(position));
    }

    @Override
    public int getItemCount() {
        return single ? 1 : itemsList.size();
    }

    @Override
    public void onViewAttachedToWindow(@NonNull mediaHolder holder) {
        super.onViewAttachedToWindow(holder);
        holder.attach();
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
        itemWidth = Math.max(1, getItemCount() > 1 ? width - Math.round(PEEK_DP * metrics.density) : width);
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
    abstract class mediaHolder extends MediaTileHolder {
        /**
         * Le média affiché, lu par l'écouteur de toucher posé une fois pour toutes à la création.
         */
        @Nullable
        modelMediaContentRead current;

        mediaHolder(@NonNull ViewGroup parent) {
            super(parent);
            // the media of a message in a frame of glass (v2 part 5), without shadow
            corners(CORNER_DP, true);
        }

        void bind(@NonNull modelMediaContentRead item) {
            current = item;
        }

        /**
         * La ligne quitte l'écran sans être recyclée.
         */
        void detach() {
        }

        /** The row comes on screen (a short loop starts by itself). */
        void attach() {
        }

        void recycle() {
            current = null;
        }
    }

    /**
     * A location sent in the group (HiF CARTE.md §4.1): the mini-map of HiF's map, centred on the precise position
     * when the sender added it (closer, with a pin), on the city read from the IP otherwise, and the words under it.
     * Read from HiF; a message announced before its location is recorded waits a few seconds for it.
     */
    private final class itemLocation extends mediaHolder {
        itemLocation(@NonNull ViewGroup parent) {
            super(parent);
            titled(40);
            describeThumb(R.string.location_tile_description);
        }

        @Override
        void bind(@NonNull modelMediaContentRead item) {
            super.bind(item);
            final String idMessage = item.getUrl();
            setTitle(context.getString(R.string.location_loading));
            thumb().setImageDrawable(null);
            com.project_t48.t8.map.LocationMessages.load(context, idMessage, (location, reason) -> {
                // the line may show another message by now
                if (current == null || !idMessage.equals(current.getUrl())) return;
                if (!com.project_t48.t8.map.MessageLocationRules.shows(location)) {
                    setTitle(context.getString(com.projectt48.T7.api.maps.REASON_DISABLED.equals(reason)
                            ? R.string.map_disabled : R.string.location_unavailable));
                    return;
                }
                final String fine = context.getString(R.string.location_fine);
                com.project_t48.t8.map.MiniMap.show(thumb(), title(),
                        com.project_t48.t8.map.MessageLocationRules.asCity(location, fine), null,
                        com.project_t48.t8.map.MessageLocationRules.zoomOf(location), location.isFine());
            });
        }

        @Override
        void recycle() {
            super.recycle();
            thumb().setImageDrawable(null);
            thumb().setTag(null);
        }
    }

    /**
     * Une image : chargée par Glide à la taille de l'élément, jamais à celle de la photo.
     */
    private final class itemImage extends mediaHolder {
        itemImage(@NonNull ViewGroup parent) {
            super(parent);
            describeThumb(R.string.message_media_image);
            setOnTileClick(v -> {
                if (current == null) return;
                // une image abandonnée après ses essais : le toucher la redemande
                if (retryThumbnail(context, current.getUrl(), itemWidth, itemHeight)) return;
                inflaterContentMedia.InterfaceInflaterContentMedia(current, itemView);
            });
        }

        @Override
        void bind(@NonNull modelMediaContentRead item) {
            super.bind(item);
            showRemoteThumbnail(context, item.getUrl(), itemWidth, itemHeight);
        }

        @Override
        void recycle() {
            super.recycle();
            // la ligne recyclée ne montre pas l'image d'une autre
            clearThumbnail();
        }
    }

    /**
     * Before then after (HiF FORMATS.md): the two photos one over the other and the slider between them; each photo is
     * read like any other ({@code MediaImage}: the session token, the retries).
     */
    private final class itemBeforeAfter extends mediaHolder {
        private final com.project_t48.t8.chat.BeforeAfterView pair;

        itemBeforeAfter(@NonNull ViewGroup parent) {
            super(parent);
            pair = new com.project_t48.t8.chat.BeforeAfterView(context,
                    com.project_t48.t8.design.Look.of(context).ambiance().accent());
            ((ViewGroup) thumb().getParent()).addView(pair, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            thumb().setVisibility(View.GONE);
        }

        @Override
        void bind(@NonNull modelMediaContentRead item) {
            super.bind(item);
            pair.reset();
            com.project_t48.t8.media.MediaImage.show(pair.before(), itemsList.get(0).getUrl(), itemWidth, itemHeight);
            com.project_t48.t8.media.MediaImage.show(pair.after(), itemsList.get(1).getUrl(), itemWidth, itemHeight);
        }

        @Override
        void recycle() {
            super.recycle();
            com.project_t48.t8.media.MediaImage.clear(pair.before());
            com.project_t48.t8.media.MediaImage.clear(pair.after());
            pair.before().setImageDrawable(null);
            pair.after().setImageDrawable(null);
        }
    }

    /**
     * Une vidéo ou un son : un fond neutre et un bouton de lecture, puis un lecteur qui n'existe que le temps
     * de la lecture. Le son passe par le même lecteur, les mêmes essais et la même source HTTP que la vidéo ;
     * il ne s'en distingue que par une note affichée en permanence (le lecteur n'a pas d'image à montrer) et
     * par la description de la tuile.
     */
    private final class itemPlayer extends mediaHolder {
        /** How often the wave and the slideshow follow the sound. */
        private static final long TICK_MS = 100;
        private final Shape shape;
        /** The wave of a voice note; {@code null} for any other shape. */
        @Nullable
        private final com.project_t48.t8.chat.WaveBars bars;
        /** The photo of a slideshow shown; {@code null} for any other shape. */
        @Nullable
        private final android.widget.ImageView slide;
        /** The photo of the slideshow on screen, -1 before the first. */
        private int slideShown = -1;
        private final Runnable ticker = new Runnable() {
            @Override
            public void run() {
                final ExoPlayer playing = player;
                if (playing == null) return;
                follow(playing.getCurrentPosition(), playing.getDuration());
                itemView.postDelayed(this, TICK_MS);
            }
        };
        private final PlayerView playerView;
        private final View playIcon;
        private final TextView status;
        /**
         * Le nom du fichier d'un son ; caché pour une vidéo.
         */
        private final TextView name;
        private final boolean sound;
        /**
         * Le lecteur de la ligne, présent seulement tant que la vidéo est lancée.
         */
        @Nullable
        private ExoPlayer player;
        /**
         * Les essais de lecture du lancement en cours : {@code null} quand rien n'est lancé.
         */
        @Nullable
        private RetryLoop loop;
        /**
         * Où le prochain lecteur reprend, en ms : 0 au lancement, la position de la coupure après un échec.
         */
        private long resumeAtMs;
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

        itemPlayer(@NonNull ViewGroup parent, boolean sound, @NonNull Shape shape) {
            super(parent);
            this.shape = shape;
            describeTile(shape == Shape.SLIDESHOW ? R.string.format_slideshow_play
                    : sound ? R.string.message_media_sound_play : R.string.message_media_video_play);
            final View layer = inflateVideoLayer();
            playerView = layer.findViewById(R.id.media_player);
            playIcon = layer.findViewById(R.id.media_play);
            status = layer.findViewById(R.id.media_status);
            name = layer.findViewById(R.id.media_name);
            this.sound = sound;
            if (sound && shape != Shape.SLIDESHOW) {
                // le lecteur n'a pas d'image à montrer : la note et le nom du fichier disent ce qu'est la tuile
                layer.findViewById(R.id.media_kind).setVisibility(View.VISIBLE);
                name.setVisibility(View.VISIBLE);
            }
            final ViewGroup frame = (ViewGroup) layer;
            final int accent = com.project_t48.t8.design.Look.of(context).ambiance().accent();
            if (shape == Shape.VOICE) {
                // the wave between the note and the duration (HiF FORMATS.md)
                bars = new com.project_t48.t8.chat.WaveBars(context, accent);
                final android.widget.FrameLayout.LayoutParams params = new android.widget.FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(56), android.view.Gravity.BOTTOM);
                params.setMargins(dp(20), 0, dp(20), dp(84));
                frame.addView(bars, 1, params);
            } else {
                bars = null;
            }
            if (shape == Shape.SLIDESHOW) {
                // the photos over the player, under the play button
                slide = new android.widget.ImageView(context);
                slide.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                slide.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                frame.addView(slide, 1, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
            } else {
                slide = null;
            }
            if (shape == Shape.LOOP) playerView.setUseController(false);
            setOnTileClick(v -> {
                // a slideshow or a voice note playing stops at a touch; anything else starts
                if (player != null && shape != Shape.LOOP) {
                    releasePlayer();
                    return;
                }
                startPlayer();
            });
        }

        private int dp(int value) {
            return Math.round(value * context.getResources().getDisplayMetrics().density);
        }

        /** The wave and the slideshow follow the sound. */
        private void follow(long positionMs, long durationMs) {
            final long known = durationMs > 0 ? durationMs : wave != null ? wave.durationMs() : 0;
            if (bars != null && known > 0) bars.setProgress((float) positionMs / known);
            if (slide != null) showSlide(com.project_t48.t8.chat.MediaFormats.slideAt(positionMs, known, slides.size(),
                    com.project_t48.t8.fonction.InstanceContents.slideSeconds(context)));
        }

        private void showSlide(int index) {
            if (slide == null || slides.isEmpty() || index == slideShown) return;
            slideShown = index;
            com.project_t48.t8.media.MediaImage.show(slide, slides.get(Math.min(index, slides.size() - 1)),
                    itemWidth, itemHeight);
        }

        @Override
        void attach() {
            // a short loop plays by itself, without sound, as long as it is on screen
            if (shape == Shape.LOOP) startPlayer();
        }

        @Override
        void bind(@NonNull modelMediaContentRead item) {
            super.bind(item);
            releasePlayer();
            status.setVisibility(View.GONE);
            if (shape == Shape.VOICE && wave != null) {
                bars.setPeaks(wave.peaks());
                bars.setProgress(0);
                name.setText(com.project_t48.t8.chat.MediaFormats.clock(wave.durationMs()));
                itemView.setContentDescription(context.getString(R.string.format_voice_play,
                        com.project_t48.t8.chat.MediaFormats.clock(wave.durationMs())));
            } else if (sound) {
                name.setText(item.getName());
            }
            slideShown = -1;
            showSlide(0);
        }

        @Override
        void detach() {
            releasePlayer();
        }

        @Override
        void recycle() {
            releasePlayer();
            if (slide != null) {
                com.project_t48.t8.media.MediaImage.clear(slide);
                slide.setImageDrawable(null);
                slideShown = -1;
            }
            super.recycle();
        }

        private void startPlayer() {
            // already playing, or waiting for the next try of a read that failed
            if (current == null || player != null || (loop != null && !loop.isFinished())) return;

            status.setVisibility(View.GONE);
            resumeAtMs = 0;
            startLoop();
        }

        /**
         * One loop per start of the video: a failure that is worth another try (a slow server, a connection
         * lost, a session that is not open yet) makes a new player after a delay, from where the previous one
         * stopped; a file that is not there, or that cannot be read, ends it at once.
         */
        private void startLoop() {
            final RetryLoop started = new RetryLoop(RetryPolicy.STANDARD,
                    (task, delay) -> itemView.postDelayed(task, delay),
                    retriesDone -> play(),
                    new RetryLoop.Listener() {
                        @Override
                        public void onRetry(@NonNull MediaFailure failure, int retriesDone, long delayMillis) {
                            MediaLog.retry(sound ? "son" : "vidéo", failure, retriesDone, delayMillis);
                        }

                        @Override
                        public void onGiveUp(@NonNull MediaFailure failure) {
                            MediaLog.giveUp(sound ? "son" : "vidéo", failure);
                            giveUp();
                        }
                    });
            loop = started;
            started.start();
        }

        /** No more tries: the row says so, and a new touch starts again. */
        private void giveUp() {
            releasePlayer();
            status.setText(R.string.message_media_unavailable);
            status.setVisibility(View.VISIBLE);
        }

        @OptIn(markerClass = UnstableApi.class)
        private void play() {
            final modelMediaContentRead media = current;
            final RetryLoop running = loop;
            if (media == null || running == null) return;

            // The resource server wants the session token on every read of a user file, the video as the
            // image (and the player adds its own Range header to these defaults). The token comes from the
            // same place as Glide's, and only a user file gets it.
            final resourceLocation location = ResourceAccess.locate(context, media.getUrl());
            if (MediaAccess.waitsForSession(context, location)) {
                // no session token yet: a request now would be refused and read as a missing file
                running.failed(MediaFailure.TRANSIENT);
                return;
            }
            final Map<String, String> headers = ResourceAccess.headersFor(context, location);

            final ExoPlayer started = new ExoPlayer.Builder(context)
                    .setMediaSourceFactory(new DefaultMediaSourceFactory(
                            new DefaultDataSource.Factory(context, MediaAccess.httpDataSource(headers))))
                    // deux vidéos lancées ensemble ne parlent pas l'une sur l'autre : la première cède ; une boucle
                    // muette ne prend jamais la main sur la musique du téléphone
                    .setAudioAttributes(AudioAttributes.DEFAULT, shape != Shape.LOOP)
                    .build();
            if (shape == Shape.LOOP) {
                started.setVolume(0f);
                started.setRepeatMode(Player.REPEAT_MODE_ONE);
            }
            started.addListener(new Player.Listener() {
                @Override
                public void onPlaybackStateChanged(int state) {
                    // a clip shorter than PROGRESS_MS never reaches the position message below: its end is the proof
                    if (state == Player.STATE_ENDED && player == started && !running.isFinished()) running.succeeded();
                }

                @Override
                public void onPlayerError(@NonNull PlaybackException error) {
                    if (player != started) return;
                    final MediaFailure failure = MediaFailure.ofPlayback(error.errorCode, error.getCause());
                    final long position = Math.max(0, started.getCurrentPosition());
                    // the next player starts where this one stopped
                    final boolean progressed = position - resumeAtMs >= PROGRESS_MS;
                    resumeAtMs = position;
                    discardPlayer();
                    if (!running.isFinished()) {
                        running.failed(failure);
                    } else if (progressed && failure == MediaFailure.TRANSIENT) {
                        // it was playing, and the connection dropped: a new loop, unless it never gets anywhere
                        startLoop();
                    } else {
                        giveUp();
                    }
                }
            });
            started.setMediaItem(MediaItem.fromUri(location.url()), resumeAtMs);
            // The loop is over once the media has PLAYED for PROGRESS_MS, not once the first frame is ready: a
            // stream cut within that first second is a failure of this same series, retried after 1, 2, 4 s
            // like any other (it used to be given up at once). What fails after it is a new loop.
            started.createMessage((type, payload) -> {
                        if (player == started && !running.isFinished()) running.succeeded();
                    })
                    .setLooper(Looper.getMainLooper())
                    .setPosition(resumeAtMs + PROGRESS_MS)
                    .send();
            playerView.setPlayer(started);
            playIcon.setVisibility(View.GONE);
            started.prepare();
            started.play();
            player = started;
            if (bars != null || slide != null) {
                itemView.removeCallbacks(ticker);
                itemView.postDelayed(ticker, TICK_MS);
            }

            if (owner == null) {
                owner = ViewTreeLifecycleOwner.get(itemView);
                if (owner != null) owner.getLifecycle().addObserver(stopWatcher);
            }
        }

        /** Frees the player only: a try that follows makes another, and the row keeps its waiting state. */
        private void discardPlayer() {
            if (player == null) return;

            playerView.setPlayer(null);
            player.release();
            player = null;
        }

        private void releasePlayer() {
            itemView.removeCallbacks(ticker);
            if (bars != null) bars.setProgress(0);
            if (slide != null && slideShown > 0) {
                slideShown = -1;
                showSlide(0);
            }
            if (loop != null) {
                loop.cancel();
                loop = null;
            }
            if (owner != null) {
                owner.getLifecycle().removeObserver(stopWatcher);
                owner = null;
            }
            playIcon.setVisibility(View.VISIBLE);
            discardPlayer();
        }
    }

}
