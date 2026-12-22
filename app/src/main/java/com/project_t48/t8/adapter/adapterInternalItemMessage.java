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
 * The media of a message, as a horizontal list in its chat row: an image loads at the screen's size, a video or a
 * sound only starts when touched.
 *
 * <p>The list comes from the message ({@link modelMediaContentRead#of}); the files are read from the resource server,
 * which requires the session token — Glide already carries it through {@link fonctionCommonDownloadBitmap}, the
 * player receives it from the same source ({@link ResourceAccess}).
 *
 * <p>A video has no thumbnail: Glide cannot extract one from a remote address, and preparing one player per displayed
 * row would exhaust the phone's hardware decoders and download every video that goes by. It therefore shows a neutral
 * background with a play button; the player only exists once started, and is released as soon as the row leaves the
 * screen.
 */
public class adapterInternalItemMessage extends RecyclerView.Adapter<adapterInternalItemMessage.mediaHolder> {

    /**
     * What stays visible of the next element when the message carries several media.
     */
    private static final int PEEK_DP = 50;
    /**
     * The height of the list in {@code item_message_group_media_content}, as long as it is not measured.
     */
    private static final int HEIGHT_DP = 250;
    /**
     * How far a video must have played for its loop to count as a success, and so for a connection dropped
     * later to start a new loop: a stream that stops as soon as it starts, every time, spends the tries of one
     * loop (three retries) and is given up, instead of reconnecting for ever.
     */
    private static final long PROGRESS_MS = 1_000;
    /**
     * The corners and the shadow of a media tile, in dp.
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
     * The size of an element, measured once when the first row is created.
     */
    private int itemWidth = 0, itemHeight = 0;

    /**
     * Instantiates a new Adapter internal item message.
     *
     * @param context              the context
     * @param modelMessageGroup    the message whose media are displayed
     * @param inflaterContentMedia what happens when an image is touched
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
        // a single media fills the list: with several, the edge of the next one hints that it can be scrolled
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
     * Measures the element with the application's metrics, which are not the system's.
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
     * A row of the list. A recycled row starts from scratch: everything it displayed is given back in {@link
     * #recycle()}.
     */
    abstract class mediaHolder extends MediaTileHolder {
        /**
         * The displayed media, read by the touch listener set once and for all at creation.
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
         * The row leaves the screen without being recycled.
         */
        void detach() {
        }

        /** The row comes on screen. */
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
     * An image: loaded by Glide at the element's size, never at the photo's.
     */
    private final class itemImage extends mediaHolder {
        itemImage(@NonNull ViewGroup parent) {
            super(parent);
            describeThumb(R.string.message_media_image);
            setOnTileClick(v -> {
                if (current == null) return;
                // an image given up on after its attempts: touching it requests it again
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
            // the recycled row does not show another's image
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
     * A video or a sound: a neutral background and a play button, then a player that only exists while playing. The
     * sound goes through the same player, the same attempts and the same HTTP source as the video; it only differs by
     * a note displayed permanently (the player has no image to show) and by the tile's description.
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
         * The file name of a sound; hidden for a video.
         */
        private final TextView name;
        private final boolean sound;
        /**
         * The row's player, present only while the video is started.
         */
        @Nullable
        private ExoPlayer player;
        /**
         * The playing attempts of the current start: {@code null} when nothing is started.
         */
        @Nullable
        private RetryLoop loop;
        /**
         * Where the next player resumes, in ms: 0 at start, the position of the cut after a failure.
         */
        private long resumeAtMs;
        /**
         * The life cycle of the screen that carries the player, absent in the bubble (a window without an activity).
         */
        @Nullable
        private LifecycleOwner owner;
        private final DefaultLifecycleObserver stopWatcher = new DefaultLifecycleObserver() {
            @Override
            public void onStop(@NonNull LifecycleOwner lifecycleOwner) {
                // the application goes to the background: the video does not keep playing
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
                // the player has no image to show: the note and the file name say what the tile is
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
                // anything playing stops at a touch, a short loop too (owner 2026-12-14: it never starts by itself)
                if (player != null) {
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
                    // two videos started together do not speak over one another: the first gives way; a silent loop
                    // never takes over from the phone's music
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
