package com.project_t48.t8.appelReseau;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.chat.GroupBackground;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.media.MediaBitmap;
import com.project_t48.t8.media.MediaFailure;

import java.util.function.BooleanSupplier;

/**
 * Puts the background of a group behind its messages (HiF BUGS-2026-12-01.md §2). {@link MediaBitmap} asks again when
 * the network or the session did not give the picture.
 *
 * <p>Only a picture that really arrives, for the group still shown, replaces the list's own background ({@code empty}:
 * none, the ambiance of the screen shows through). A background not defined is not read at all — T7 would answer its
 * « missing » image, which used to become the background of the whole conversation — and a picture that failed leaves
 * the list's own background, never the « image introuvable » picture. Every outcome is written to Logcat
 * ({@link GroupBackground#TAG}).
 */
public class callDownloadImageUrl {

    @NonNull
    private final Context context;
    @Nullable
    private final String idGroup;
    @Nullable
    private final String urlRelative;
    private final int witch;
    private final int height;
    @NonNull
    private final View view;
    @Nullable
    private final Drawable empty;
    @NonNull
    private final BooleanSupplier stillWanted;
    @NonNull
    private final String where;

    /**
     * @param idGroup     the group whose background it is, for the log
     * @param urlRelative the background recorded for the group: a path of its server, or nothing
     * @param empty       the view's own background, shown while there is no picture
     * @param stillWanted false once another group is shown: a late picture is dropped
     * @param where       the server, for the log
     */
    public callDownloadImageUrl(@NonNull Context context, @Nullable String idGroup, @Nullable String urlRelative,
                                int witch, int height, @NonNull View view, @Nullable Drawable empty,
                                @NonNull BooleanSupplier stillWanted, @NonNull String where) {
        this.context = context;
        this.idGroup = idGroup;
        this.urlRelative = urlRelative;
        this.witch = witch;
        this.height = height;
        this.view = view;
        this.empty = empty;
        this.stillWanted = stillWanted;
        this.where = where;
    }

    /**
     * Reads the picture. The call is made on the display thread: the Glide request is bound to the screen and
     * cancelled with it, instead of being bound to the application as on a background thread.
     */
    public void executeOrder() {
        fonctionCallHandlerSecure.runOnUiThread(this::load);
    }

    private void load() {
        // the background of the group shown before must not stay while this one is read, or forever if it has none
        view.setBackground(empty);
        if (!GroupBackground.defined(urlRelative)) {
            Log.i(GroupBackground.TAG, "groupe " + idGroup + " (" + where + ") : fond non défini (« " + urlRelative
                    + " ») : pas d'image, l'ambiance de l'écran reste");
            return;
        }
        final fonctionModificationInterface resize = new fonctionModificationInterface(context, null);
        MediaBitmap.load(context, urlRelative, Math.max(1, witch), Math.max(1, height), stillWanted,
                new MediaBitmap.Callback() {
                    @Override
                    public void onReady(@NonNull Bitmap bitmap) {
                        if (!stillWanted.getAsBoolean()) {
                            Log.i(GroupBackground.TAG, "groupe " + idGroup + " : fond arrivé après l'ouverture d'un "
                                    + "autre groupe : ignoré");
                            return;
                        }
                        final Bitmap shown = resize.getResizedBitmap(bitmap, witch, height);
                        if (shown == null) {
                            Log.w(GroupBackground.TAG, "groupe " + idGroup + " : fond « " + urlRelative
                                    + " » reçu mais pas redimensionné : pas d'image, le fond de l'écran reste");
                            keepEmpty();
                            return;
                        }
                        view.setBackground(new BitmapDrawable(context.getResources(), shown));
                        Log.i(GroupBackground.TAG, "groupe " + idGroup + " (" + where + ") : fond « " + urlRelative
                                + " » affiché");
                    }

                    @Override
                    public void onFailed(@NonNull MediaFailure failure) {
                        Log.w(GroupBackground.TAG, "groupe " + idGroup + " (" + where + ") : fond « " + urlRelative
                                + " » pas affiché : " + GroupBackground.failure(failure)
                                + " ; le fond de l'écran (Backdrop de la bulle) reste");
                        keepEmpty();
                    }
                });
    }

    /**
     * A picture that did not come (an answer other than 200, a file not there, a picture not decoded) leaves the view's
     * own background — in the bubble, nothing, so that its Backdrop shows (owner, 2026-12-06: « laisser le fond
     * lorsque [l'image] est != 200 ou non présente »). Put back explicitly, in case anything drew on the view while the
     * picture was being asked again; only while this group is still shown.
     */
    private void keepEmpty() {
        if (stillWanted.getAsBoolean() && view.getBackground() != empty) view.setBackground(empty);
    }
}
