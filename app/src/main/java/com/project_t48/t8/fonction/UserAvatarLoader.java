package com.project_t48.t8.fonction;

import android.content.Context;
import android.graphics.Bitmap;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.media.MediaBitmap;
import com.project_t48.t8.media.MediaFailure;
import com.project_t48.t8.session.AvatarCache;
import com.projectt48.T6.model.modelUserWs;

import java.lang.ref.WeakReference;

/**
 * Shows a user's photo in a view, as a circle, with the application's avatar cache.
 *
 * <h2>Why</h2>
 * The same three-step block was copied about fifteen times (AD-17, §10.1 H1 of the report): read the cached avatar
 * ({@code getImageUser}), round it ({@code fonctionRounted}) with a hard-coded border colour, otherwise start the
 * download ({@code callDownloadImageUserWs}) passing the adapter so that it refreshes its rows. These copies had two
 * defects that this one corrects:
 * <ul>
 *   <li>a view without a profile or without a photo kept the image of the row it showed before
 *       (AD-163, FR-11): here it is emptied as soon as called;</li>
 *   <li>a download that ended after the view was recycled overwrote it with another user's photo:
 *       here the view carries the identifier it must show ({@code R.id.avatar_user_id}) and refuses
 *       a result that is no longer its own.</li>
 * </ul>
 *
 * <h2>The border</h2>
 * A single green for all avatars: {@code R.color.color_Green_Avatar}. The application had three (this green
 * hard-coded in eight adapters, {@code color_Light_Green} in the message rows, {@code color_Cyan_Light} on the
 * profile) without any screen needing a tint of its own: an avatar is an avatar. From reading {@link
 * fonctionRounted}, the colour received is not visible: the {@code Paint} keeps the photo's {@code BitmapShader}
 * there, which prevails over its colour, and the photo is drawn again on top. The choice is therefore mostly a matter
 * of consistency (to be confirmed on a device); fixing it here prevents it from becoming a matter of place again.
 *
 * <h2>Use</h2>
 * <pre>{@code UserAvatarLoader.load(session.avatars(), image, session.users().peek(idUser), 50);}</pre>
 * To be called from the display thread (which is the case of a binding): the Glide request is then tied to the
 * screen, which cancels it when it disappears. No adapter has to be passed: each view waiting for a photo makes its
 * own request, and Glide merges identical requests, so two rows of the same author only download once.
 *
 * <h2>What is kept from the old code</h2>
 * <ul>
 *   <li>the requested image is bounded to the avatar's size ({@code override}): a 4 Mpx photo does
 *       not take 16 MB to become a 50 dp circle;</li>
 *   <li>the downloaded avatar is filed in the {@link AvatarCache} the caller gives (that of the chat
 *       session);</li>
 *   <li>the error image is only filed in the cache if the server answers « not found » (404 or 410).
 *       A passing outage used to file it there for the whole life of the process, and no one tried
 *       again.</li>
 *   <li>a photo that the network or the session did not give is requested again (1, 2 then 4 s,
 *       {@link MediaBitmap}) before being declared missing; the request stops if the view has been
 *       recycled for another user.</li>
 * </ul>
 *
 * <p>Outside this class: updating an adapter's other rows when a photo arrives is no longer done (see above), and the
 * « view background » mode ({@code routed == false} of {@code callDownloadImageUserWs}) is not taken over: no place
 * needs it.
 */
public final class UserAvatarLoader {

    private UserAvatarLoader() {
    }

    /**
     * Shows the user's avatar in the view.
     *
     * <p>Without a user (profile not known yet) the view is emptied. With a user whose photo is not in the cache, it
     * is emptied too, for the time of the download.
     *
     * @param avatars the cache in which to read the avatar, and to file the one that will be downloaded
     * @param target  the view to fill
     * @param user    the profile, or {@code null} if it is not known yet
     * @param sizeDp  the side of the avatar in dp: bounds the decoding size
     */
    public static void load(@NonNull AvatarCache avatars, @NonNull ImageView target,
                            @Nullable modelUserWs user, int sizeDp) {
        load(target.getContext(), avatars, target, user, sizeDp);
    }

    /**
     * The same, the photo read through {@code context}: the context of a favourite's row reads it on that instance,
     * with the account's session there (HiF DISCUSSION.md phase 3), in a list shared with the main server's rows.
     */
    public static void load(@NonNull Context context, @NonNull AvatarCache avatars, @NonNull ImageView target,
                            @Nullable modelUserWs user, int sizeDp) {
        final String idUser = user == null ? null : user.getIdUser();
        // set before everything: even if there is nothing to show, a late result must not be displayed
        target.setTag(R.id.avatar_user_id, idUser);
        if (idUser == null) {
            target.setImageDrawable(null);
            return;
        }

        final Bitmap known = avatars.get(idUser);
        if (known != null) {
            show(target, known);
            return;
        }

        // the recycled row must not keep the previous one's avatar during the download
        target.setImageDrawable(null);
        final int px = Math.max(1, fonctionModificationInterface.convertDpToPx(context, sizeDp));
        final Download download = new Download(avatars, target, idUser, px);
        // MediaBitmap requests again a photo that the network or the session did not give (1, 2, 4 s), and gives up
        // if the view has been recycled for another user in the meantime
        MediaBitmap.load(context, user.getPhotoUser(), px, px,
                () -> isStillWanted(download.view.get(), idUser), download);
    }

    /**
     * Empties the view and takes away from it the user it was waiting for: a download in progress will no longer land
     * there. For the view of an avatar that a recycled row does not show (hidden).
     */
    public static void clear(@NonNull ImageView target) {
        target.setTag(R.id.avatar_user_id, null);
        target.setImageDrawable(null);
    }

    /**
     * Sets the rounded avatar in the view.
     */
    private static void show(@NonNull ImageView target, @NonNull Bitmap avatar) {
        new fonctionRounted(avatar, R.color.color_Green_Avatar, target.getContext(), target);
    }

    /**
     * True if the view must still show this user: it has not been recycled for another.
     */
    private static boolean isStillWanted(@Nullable ImageView target, @NonNull String idUser) {
        return target != null && idUser.equals(target.getTag(R.id.avatar_user_id));
    }

    /**
     * A request in progress. The view is only weakly held: the request may last longer than the screen, and must not
     * retain it.
     */
    private static final class Download implements MediaBitmap.Callback {

        private final AvatarCache avatars;
        final WeakReference<ImageView> view;
        private final Context appContext;
        private final String idUser;
        private final int px;

        Download(@NonNull AvatarCache avatars, @NonNull ImageView view, @NonNull String idUser, int px) {
            this.avatars = avatars;
            this.view = new WeakReference<>(view);
            this.appContext = view.getContext().getApplicationContext();
            this.idUser = idUser;
            this.px = px;
        }

        @Override
        public void onReady(@NonNull Bitmap resource) {
            final Bitmap avatar = new fonctionModificationInterface(appContext, null).getResizedBitmap(resource, px, px);
            if (avatar == null) return;
            avatars.put(idUser, avatar);
            display(avatar);
        }

        @Override
        public void onFailed(@NonNull MediaFailure failure) {
            final Bitmap fallback = MediaBitmap.missing(appContext, px, px);
            if (fallback == null) return;
            // the error image is only filed if the server said « not found »: a missing network or a refused session
            // say nothing of the photo, and filing it closed the door to a retry
            if (failure == MediaFailure.NOT_FOUND) avatars.put(idUser, fallback);
            display(fallback);
        }

        private void display(@NonNull Bitmap avatar) {
            final ImageView target = view.get();
            if (isStillWanted(target, idUser)) show(target, avatar);
        }
    }
}
