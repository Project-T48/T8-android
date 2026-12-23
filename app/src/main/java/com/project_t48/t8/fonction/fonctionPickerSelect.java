package com.project_t48.t8.fonction;

import androidx.annotation.Nullable;
import android.content.Context;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.PickerSelectionListener;
import com.project_t48.t8.adapter.adapterPicker;
import com.project_t48.t8.chat.CameraMediaRules;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.enums.enumRefMedia;
import com.project_t48.t8.model.PickerItem;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelMedia;

import java.util.ArrayList;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The type Fonction picker select.
 */
public class fonctionPickerSelect implements PickerSelectionListener {

    /**
     * The chat session of the process: the picker reads the rights of the current user's circle. It is created on
     * demand, in a window's template; this is where the session is given to it.
     */
    private final ChatSession session = T8Context.session();

    /**
     * The Olds position.
     */
    private final ArrayList<String> oldsPosition = new ArrayList<String>();
    @NonNull
    ConcurrentHashMap<String, PickerItem> list = new ConcurrentHashMap<>();

    /**
     * The Old position.
     */
    private int oldPosition = -1;
    /**
     * The Image adapter.
     */
    private adapterPicker imageAdapter;
/**
 * The Multiple select.
 */
    /**
     * The Context.
     */
    private Context context;
    /**
     * The Parent.
     */
    private RecyclerView parent;

    /**
     * The Is multiple select.
     */
    private boolean IsMultipleSelect;
    /**
     * The Result.
     */
    private FonctionPickerResult result;
    private int maxSize;
    /**
     * The Size.
     */
    private double Size;
    /**
     * The Number.
     */
    private int number;

    /**
     * Gets type select.
     *
     * @param context             the context
     * @param parent              the parent
     * @param IsMultipleSelect    the is multiple select
     * @param displayNoImageMedia the display no image media
     * @param result              the result
     * @param returnView          the return view
     */
    void getTypeSelect(@NonNull Context context, @NonNull RecyclerView parent,
                       boolean IsMultipleSelect, boolean displayNoImageMedia, FonctionPickerResult result, @NonNull ReturnView returnView) {
        this.context = context;
        this.parent = parent;
        this.IsMultipleSelect = IsMultipleSelect;
        this.result = result;
        new Thread(() -> {
            try {
                load(context, parent, displayNoImageMedia, returnView);
            } catch (RuntimeException e) {
                // the gallery unreadable (permission withdrawn, corrupt media): a raw thread that throws crashes the
                // application, the picker simply stays empty
                Log.w("fonctionPickerSelect", "galerie illisible : " + e);
            }
        }, "t8PickerLoad").start();
    }

    private void load(@NonNull Context context, @NonNull RecyclerView parent, boolean displayNoImageMedia,
                      @NonNull ReturnView returnView) {
        {
            boolean[] newReward = new boolean[2];
            fonctionUserPreferences.getIdUserCurrent();
            if (!fonctionUserPreferences.getIdUserCurrent().isEmpty()
                    && session.users().await(fonctionUserPreferences.getIdUserCurrent()) != null) {
                fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(session,
                        fonctionUserPreferences.getIdUserCurrent(), group());
                newReward[0] = circleRule.infoCircleWs(R.integer.IMAGE, true);
                newReward[1] = circleRule.infoCircleWs(R.integer.VIDEO, false);

            } else {
                newReward[0] = true;
                newReward[1] = false;
            }

            ArrayList<modelMedia> arrayList = new ArrayList<>();
            imageAdapter = new adapterPicker(new ArrayList<>(), this);

            ArrayList<PickerItem> selecteds = new ArrayList<>();
            if (newReward[0]) {
                arrayList.addAll(fonctionUser.readImage(Objects.requireNonNull(context)));
                for (modelMedia item : arrayList) {
                    selecteds.add(new PickerItem(item, fonctionIdUtil.generate(enumLength.idShort)));
                }
            }
            arrayList.clear();
            arrayList = new ArrayList<>();

            if (newReward[1] && displayNoImageMedia) {
                arrayList.addAll(fonctionUser.readVideo(Objects.requireNonNull(context)));
                for (modelMedia item : arrayList) {
                    // the table of chosen elements is indexed by the identifier: a video receives one like a photo
                    selecteds.add(new PickerItem(item, fonctionIdUtil.generate(enumLength.idShort)));
                }
            }
            int parentWidth = Math.max(parent.getWidth(), 1);
            parentWidth =
                    parentWidth / (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 95, context.getResources().getDisplayMetrics());

            if (parentWidth == 0) {
                parentWidth = 3;
            }
            int finalParentWidth = parentWidth;
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                // on the display thread, like any modification of a view. No more cache of one view per media nor
                // drawing cache: on a gallery of thousands of photos, all the tiles stayed in memory
                parent.setHasFixedSize(true);
                if (!selecteds.isEmpty()) {
                    imageAdapter.add(selecteds);
                    GridLayoutManager gridLayoutManager = new GridLayoutManager(context, finalParentWidth, GridLayoutManager.VERTICAL, false);
                    parent.setLayoutManager(gridLayoutManager);
                    parent.setAdapter(imageAdapter);
                    returnView.DisplayView();
                } else {
                    if (!newReward[1] && !newReward[0])
                        fonctionSnackBarService.make(context, context.getResources().getString(R.string.picker_image_no_authorise), Snackbar.LENGTH_LONG).show();
                    else
                        fonctionSnackBarService.make(context, context.getResources().getString(R.string.picker_no_media_error), Snackbar.LENGTH_LONG).show();
                }
            });
        }
    }

    /**
     * The number of elements currently chosen. {@code list} also keeps the unchecked elements (with {@code selected =
     * false}): its size never went down, and after some checking and unchecking the limit was reached without any
     * element being chosen, with a false « déjà choisis » in the message.
     */
    private int selectedCount() {
        int count = 0;
        for (PickerItem entry : list.values()) {
            if (entry.isSelected()) count++;
        }
        return count;
    }

    /**
     * What the circle rules say of a touched media: read off the display thread (the user's profile may have to be
     * waited for), then applied on it.
     *
     * @param anonymous no known user (registration): a single photo, whatever its size
     * @param allowed   the media may be chosen
     * @param resize    a photo too large, admitted because it will be reduced
     */
    private record Verdict(boolean anonymous, boolean allowed, boolean resize, int number, int maxSize, double size,
                           String refusal) {
    }

    /** A single thread to judge the touches, in order: two quick touches no longer overtake each other. */
    private static final ExecutorService JUDGE = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8Picker");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * A tile is touched. The rules are read on a separate thread; the selection only changes on the display thread:
     * {@code oldPosition}, {@code oldsPosition} and {@code list} are only touched by it. Each touch used to start up
     * to five threads that modified them without order: two quick touches could check two photos in a single choice,
     * or throw a concurrent modification exception.
     */
    @Override
    public void onMediaClicked(@NonNull modelMedia item, int position, @NonNull View tile, @NonNull TextView size) {
        JUDGE.execute(() -> {
            final Verdict verdict;
            try {
                verdict = judge(item);
            } catch (RuntimeException e) {
                // a raw thread that throws crashes the application: the touch is simply ignored
                Log.w("fonctionPickerSelect", "règles du cercle illisibles : " + e);
                return;
            }
            fonctionCallHandlerSecure.runOnUiThread(() -> apply(position, verdict));
        });
    }

    @Nullable
    private com.projectt48.T6.model.modelGroup group() {
        final FonctionPickerResult asked = result;
        return asked == null ? null : asked.group();
    }

    private Verdict judge(@NonNull modelMedia item) {
        final String current = fonctionUserPreferences.getIdUserCurrent();
        final boolean image = item.getMediaType() == enumRefMedia.simpleImage;
        if (current == null || current.isEmpty() || session.users().await(current) == null) {
            return new Verdict(true, image, false, 1, 0, item.getSize(), "");
        }
        final boolean compressImages = fonctionUserPreferences.getCompressImage();
        final fonctionCompilCircleRule rule = new fonctionCompilCircleRule(session, current, group());
        final boolean video = item.getMediaType() == enumRefMedia.simpleVideo;
        // a photo's size is in MB (see readImage), a video's duration in minutes (see readVideo); a video is weighed
        // too, on the file: two limits, the size and the duration (decision of 2026-11-13)
        final long size = item.getSize() != null ? item.getSize() : 0L;
        final long sizeMb = video ? fonctionCompilCircleRule.imageSizeMegabytes(fileLength(item.getPath())) : size;
        final long durationMin = video ? size : 0L;
        final long sizeLimitMb = rule.getSizeRule();
        final long durationLimitMin = rule.getMediaDurationRuleMinutes();
        final CameraMediaRules.Verdict verdict = CameraMediaRules.check(item.getMediaType(), sizeMb, durationMin,
                rule.infoCircleWs(R.integer.IMAGE, false), rule.infoCircleWs(R.integer.VIDEO, false),
                sizeLimitMb, durationLimitMin, compressImages);
        final boolean allowed = verdict == CameraMediaRules.Verdict.ACCEPTED;
        final boolean resize = image && sizeMb > sizeLimitMb && compressImages;
        final String refusal;
        if (verdict == CameraMediaRules.Verdict.NOT_ALLOWED) {
            refusal = context == null ? "" : context.getString(R.string.picker_camera_media_no_authorise);
        } else if (verdict == CameraMediaRules.Verdict.TOO_LARGE && context != null) {
            refusal = video
                    ? context.getString(R.string.media_video_too_large, durationLimitMin, sizeLimitMb, durationMin, sizeMb)
                    : context.getString(R.string.media_image_too_large, sizeLimitMb, sizeMb);
        } else {
            refusal = "";
        }
        return new Verdict(false, allowed, resize, rule.getNumberRule(), (int) (video ? durationLimitMin : sizeLimitMb),
                size, refusal);
    }

    /** A file's size in bytes, 0 if it cannot be read (HiF will refuse what exceeds anyway). */
    private static long fileLength(String path) {
        if (path == null) return 0L;
        try {
            return new java.io.File(path).length();
        } catch (SecurityException unreadable) {
            return 0L;
        }
    }

    /** Applies the verdict to the selection; on the display thread. */
    private void apply(int position, @NonNull Verdict verdict) {
        if (imageAdapter == null || context == null) return;
        Size = verdict.size();
        maxSize = verdict.maxSize();
        number = verdict.number();

        if (verdict.anonymous()) {
            // without an account, a single photo
            if (verdict.allowed()) chooseSingle(position);
            return;
        }
        if (!verdict.allowed()) {
            final String text = verdict.refusal() == null || verdict.refusal().isEmpty()
                    ? context.getString(R.string.picker_max_size_error, verdict.maxSize(), String.valueOf(verdict.size()))
                    : verdict.refusal();
            fonctionSnackBarService.make(context, text, Snackbar.LENGTH_LONG).show();
            return;
        }
        if (!IsMultipleSelect) {
            if (verdict.resize() && oldPosition != position) showResizeNotice();
            chooseSingle(position);
            return;
        }
        final String key = String.valueOf(position);
        if (oldsPosition.contains(key)) {
            oldsPosition.remove(key);
            select(position, false, true);
        } else if (verdict.number() > selectedCount()) {
            if (verdict.resize()) showResizeNotice();
            oldsPosition.add(key);
            select(position, true, true);
        } else {
            fonctionSnackBarService.make(context, context.getString(R.string.picker_max_number_error, verdict.number(),
                    selectedCount()), Snackbar.LENGTH_LONG).show();
        }
    }

    /** Single choice: the touched tile is checked, or unchecked if it was that one; the former one is unchecked. */
    private void chooseSingle(int position) {
        if (oldPosition == position) {
            select(position, false, true);
            oldPosition = -1;
            return;
        }
        if (oldPosition != -1) select(oldPosition, false, false);
        select(position, true, true);
        oldPosition = position;
    }

    private void select(int position, boolean value, boolean announce) {
        final PickerItem selected = imageAdapter.getItem(position);
        if (selected == null) return;
        selected.setSelected(value);
        list.remove(selected.getIdItem());
        list.put(selected.getIdItem(), selected);
        if (announce && result != null) result.PickerResult(list, null);
        imageAdapter.notifyItemChanged(position);
    }

    private void showResizeNotice() {
        if (parent == null) return;
        // the one short message of T8, in the v2 glass (part 1 of HiF INTERFACE-V2-PARTIES.md)
        fonctionSnackBarService.make(context, R.string.picker_camera_resize_image, Snackbar.LENGTH_SHORT).show();
    }

    /**
     * The interface Return view.
     */
    public interface ReturnView {
        /**
         * Display view.
         */
        void DisplayView();
    }

    /**
     * The interface Fonction picker result.
     */
    public interface FonctionPickerResult {
        /**
         * Picker result.
         *
         * @param remove the remove
         */
        void PickerResult(ConcurrentHashMap<String, PickerItem> list, Boolean remove);

        /** The group the media are chosen for, {@code null} for none. */
        @Nullable
        default com.projectt48.T6.model.modelGroup group() {
            return null;
        }
    }
}
