package com.project_t48.t8.fonction;

import android.graphics.Bitmap;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.project_t48.t8.model.PickerItem;
import com.projectt48.T6.enums.enumRefMedia;

import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * The image a screen has the user choose in the gallery or with the camera: the background of a new group, the
 * profile photo at registration. It remembers the path of the chosen file and gives a reduced preview of it.
 *
 * <p>The decoding is done on the input-output thread pool ({@link UiExecutors#io()}), never on the display thread: a
 * 12 Mpx photo decoded at full size froze the screen there and could exhaust memory. Only the result is given to the
 * screen, on the display thread, and only if it is still that of the last choice (two close choices do not overtake
 * each other) and if the fragment is still attached.
 */
public final class ChosenImage implements fonctionPickerSelect.FonctionPickerResult, fonctionT8Dialog.ActionCamera {

    /**
     * The side, in pixels, of the decoded preview.
     */
    private static final int PREVIEW_PX = 200;

    @NonNull
    private final Fragment host;
    @NonNull
    private final Consumer<Bitmap> onPreview;
    @Nullable
    private volatile String path;
    /**
     * The number of the last choice: a preview arriving after a more recent choice is ignored.
     */
    private final AtomicInteger latest = new AtomicInteger();

    /**
     * @param host      the screen's fragment: the preview is only given as long as it is attached
     * @param onPreview receives, on the display thread, the preview of the chosen image, or {@code null} when there
     *         is none any more (nothing is chosen, or the file cannot be read)
     */
    public ChosenImage(@NonNull Fragment host, @NonNull Consumer<Bitmap> onPreview) {
        this.host = host;
        this.onPreview = onPreview;
    }

    /**
     * The path of the chosen file, or {@code null} when nothing is chosen.
     */
    @Nullable
    public String path() {
        return path;
    }

    /**
     * Takes back a choice already made (after a screen rotation), without giving its preview: the view does not exist
     * yet. {@link #showPreview()} gives it once the view is created.
     */
    public void restore(@Nullable String saved) {
        path = normalized(saved);
    }

    /**
     * Gives the preview of the current choice again, for instance when the screen's view is created; without a
     * choice, nothing is touched.
     */
    public void showPreview() {
        final String current = path;
        if (current != null) render(current);
    }

    @Nullable
    private static String normalized(@Nullable String candidate) {
        return candidate != null && !candidate.isEmpty() ? candidate : null;
    }

    private void choose(@Nullable String newPath) {
        path = normalized(newPath);
        final String current = path;
        if (current == null) deliver(latest.incrementAndGet(), null);
        else render(current);
    }

    private void render(@NonNull String current) {
        final int mine = latest.incrementAndGet();
        UiExecutors.io().execute(() ->
                deliver(mine, fonctionDecodeBitmap.decodeSampledBitmapFromResource(current, PREVIEW_PX, PREVIEW_PX)));
    }

    private void deliver(int mine, @Nullable Bitmap bitmap) {
        UiExecutors.runOnUiThread(() -> {
            if (mine == latest.get() && host.isAdded()) onPreview.accept(bitmap);
        });
    }

    /**
     * The gallery picker returns its table at each change: the first chosen element becomes the image, and nothing is
     * chosen when all are unchecked.
     */
    @Override
    public void PickerResult(@NonNull ConcurrentHashMap<String, PickerItem> list, Boolean remove) {
        String chosen = null;
        for (Map.Entry<String, PickerItem> entry : list.entrySet()) {
            if (entry.getValue().isSelected()) {
                chosen = entry.getValue().getMedia().getPath();
                break;
            }
        }
        choose(chosen);
    }

    /**
     * The photo taken becomes the image, like a choice in the gallery.
     */
    @Override
    public void CameraAction(boolean sendImmediately, enumRefMedia type, File media) {
        if (type != enumRefMedia.simpleImage || media == null) return;
        choose(media.getAbsolutePath());
    }
}
