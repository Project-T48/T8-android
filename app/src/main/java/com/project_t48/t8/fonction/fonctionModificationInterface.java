package com.project_t48.t8.fonction;

import android.animation.Animator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.text.Html;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewAnimationUtils;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.view.PreviewView;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.camera.CameraCapture;
import com.project_t48.t8.enumClass.enumFlashCamera;
import com.project_t48.t8.interfaces.interfaceCircleAnimFinish;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.Objects;

/**
 * The type Fonction modification interface.
 */
public class fonctionModificationInterface implements CameraCapture.Result {
    /**
     * The Context.
     */
    private final Context context;
    @Nullable
    private final Activity activity;
    /**
     * The Reference event.
     */
    @NonNull
    private enumFlashCamera flashCamera = enumFlashCamera.auto;
    /**
     * The Root.
     */
    private View root;
    /**
     * The Close.
     */
    private View close;
    /**
     * The Parent.
     */
    private RecyclerView parent;
    /**
     * The Action camera.
     */
    private fonctionT8Dialog.ActionCamera actionCamera;
    /**
     * The Color.
     */
    private int color;
    /**
     * The Visible.
     */
    private boolean visible;
    /**
     * The Reference action.
     */
    private boolean referenceAction = false;
    /**
     * The Front camera.
     */
    @NonNull
    private Boolean frontCamera = true;
    /**
     * The Video turn.
     */
    private boolean VideoTurn = false;
    /**
     * Vrai entre l'appui sur le bouton d'enregistrement et la réponse de la caméra.
     */
    private boolean startingVideo = false;
    /**
     * La caméra du panneau.
     */
    private CameraCapture cameraCapture;

    /**
     * Instantiates a new Fonction modification interface.
     *
     * @param context the context
     */
    public fonctionModificationInterface(Context context, @Nullable Activity activity) {
        this.context = context;
        this.activity = activity;
    }

    /**
     * Calculate in sample size int.
     *
     * @param options   the options
     * @param reqWidth  the req width
     * @param reqHeight the req height
     * @return the int
     */
    public static int calculateInSampleSize(
            @NonNull BitmapFactory.Options options, int reqWidth, int reqHeight) {
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {

            final int heightRatio = Math.round((float) height / (float) reqHeight);
            final int widthRatio = Math.round((float) width / (float) reqWidth);

            inSampleSize = Math.min(heightRatio, widthRatio);
        }

        return inSampleSize;
    }

    /**
     * Convert dp to px int.
     *
     * @param context the context
     * @param dp      the dp
     * @return the int
     */
    public static int convertDpToPx(@NonNull Context context, int dp) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, context.getResources().getDisplayMetrics());
    }

    public static int convertPxToDp(@NonNull Context context, float px) {
        return (int) (px / ((float) context.getResources().getDisplayMetrics().densityDpi / DisplayMetrics.DENSITY_DEFAULT));
    }

    /**
     * Montre le dialogue sur l'écran qui l'a demandé. L'écran le garde (démarrage, principal) pour le
     * remplacer par le suivant et le fermer quand il se met en pause ou se détruit.
     *
     * <p>Les dialogues des autres écrans étaient rangés dans un champ statique d'ici, qui retenait la
     * dernière activité tant qu'un autre dialogue ne le remplaçait pas, et que personne ne fermait à
     * la pause : les écrans les gardent maintenant eux-mêmes.
     *
     * @param context l'écran
     * @param source  le dialogue ; {@code null} n'affiche rien
     */
    public static void DisplayDialog(@NonNull Context context, @Nullable AlertDialog source) {
        try {
            if (!((Activity) context).isFinishing() && !((Activity) context).isDestroyed() && source != null) {
                if (context instanceof activityBase screen) {
                    screen.showDialog(source);
                } else {
                    SafeDialog.show(source);
                }
            }
        } catch (IllegalArgumentException e) {
            ((Activity) context).finishActivity(0);
            ((Activity) context).finish();
            Intent intent = new Intent(context, activityFirst.class);
            context.startActivity(intent);

        }
    }

    /**
     * Locate view rect.
     *
     * @param v the v
     * @return the rect
     */
    public static Rect locateView(@Nullable View v) {
        int[] loc_int = new int[2];
        if (v == null) return null;
        try {
            v.getLocationOnScreen(loc_int);
        } catch (NullPointerException npe) {
            //Happens when the view doesn't exist on screen anymore.
            return null;
        }
        Rect location = new Rect();
        location.left = loc_int[0];
        location.top = loc_int[1];
        location.right = location.left + v.getWidth();
        location.bottom = location.top + v.getHeight();
        return location;
    }

    /**
     * Listener picker media.
     *
     * @param root                the root
     * @param popupWindow         the popup window
     * @param IsMultipleSelect    the is multiple select
     * @param displayNoImageMedia the display no image media
     * @param result              the result
     * @param color               the color
     * @param displayIfClose      the display if close
     */
    public void ListenerPickerMedia(@NonNull View root, @Nullable PopupWindow popupWindow,
                                    boolean IsMultipleSelect, boolean displayNoImageMedia, fonctionPickerSelect.FonctionPickerResult result, int color, boolean displayIfClose) {

        IncludePickerMedia(root, IsMultipleSelect, displayNoImageMedia, result, color, displayIfClose
        );
        if (popupWindow != null) {
            popupWindow.dismiss();
        }
    }

    @NonNull
    public Bitmap convertToBitmap(@NonNull Drawable drawable, int widthPixels, int heightPixels) {
        Bitmap mutableBitmap = Bitmap.createBitmap(widthPixels, heightPixels, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(mutableBitmap);
        drawable.setBounds(0, 0, widthPixels, heightPixels);
        drawable.draw(canvas);

        return mutableBitmap;
    }

    /**
     * Include camera.
     *
     * @param parent              the parent
     * @param displayNoImageMedia the display no image media
     * @param actionCamera        the action camera
     */
    public synchronized void camera(@NonNull View parent,
                                    @NonNull View viewParentListener,
                                    @Nullable PopupWindow popupWindow,
                                    boolean displayNoImageMedia,
                                    fonctionT8Dialog.ActionCamera actionCamera) {
        if (popupWindow != null) {
            popupWindow.dismiss();
        }
        VideoTurn = false;
        this.actionCamera = actionCamera;

        root = parent.findViewById(R.id.include_camera);
        close = root.findViewById(R.id.close_camera);
        ImageButton MainAction = root.findViewById(R.id.selected_media_button);
        // the pills Photo / Vidéo replace the button that switched the mode (UI v2 part 5)
        final View photoPill = root.findViewById(R.id.camera_mode_photo);
        final View videoPill = root.findViewById(R.id.camera_mode_video);
        ImageButton other_media_position = root.findViewById(R.id.selected_media_button_return);
        other_media_position.setImageResource(R.drawable.camera_front);
        ImageButton other_media_flash = root.findViewById(R.id.selected_media_buttonlight);
        PreviewView preview = root.findViewById(R.id.camera_preview);
        cameraCapture = new CameraCapture(context, preview, this);

        // the controls of UI v2 part 5 (owner, 2026-12-01: « Commandes en micro-cartes »), in photo mode
        final View controls = root;
        com.project_t48.t8.camera.CameraControls.dress(controls, displayNoImageMedia);

        root.findViewById(R.id.camera_header).setAlpha(1);
        // Le fond flouté se calcule une fois par panneau : il est gardé par la vue et repris quand le panneau
        // est câblé de nouveau.
        if (!(root.getTag(R.id.camera_header) instanceof BitmapDrawable)) {
            final DisplayMetrics metrics = context.getResources().getDisplayMetrics();
            final Bitmap font = fastBlur(convertToBitmap(context.getResources().getDrawable(R.drawable.compte, null),
                    Math.max(1, metrics.widthPixels), Math.max(1, metrics.heightPixels)), 0.5f, 20);
            root.setTag(R.id.camera_header, new BitmapDrawable(context.getResources(), font));
        }
        root.setBackground((Drawable) root.getTag(R.id.camera_header));

        // Le retour au mode photo : la caméra qui se rouvre ouvre la photo, l'écran doit la montrer.
        // Il restait en mode vidéo après une fermeture, icône « rec » comprise, et le bouton principal
        // ne faisait plus rien (l'enregistreur n'existe qu'une fois la partie vidéo ouverte).
        final Runnable photoMode = () -> {
            referenceAction = false;
            VideoTurn = false;
            startingVideo = false;
            com.project_t48.t8.camera.CameraControls.mode(controls, false);
            com.project_t48.t8.camera.CameraControls.recording(controls, false);
        };
        // La fermeture complète, par le bouton « fermer », à la disparition de l'écran ou quand le
        // système reprend la caméra.
        final Runnable shutDown = () -> {
            cameraCapture.close();
            photoMode.run();
        };
        final View overlay = root;
        final View closeButton = close;
        // the camera says why it is missing (HiF BUGS-2026-12-01.md §2): every fault had the same « Caméra
        // indisponible » before; a fault that comes back by itself (taken by another application) leaves the panel open
        cameraCapture.setOnFault((fault, closed) -> {
            final boolean shown = overlay.isShown();
            if (closed) {
                shutDown.run();
                overlay.setVisibility(View.GONE);
                closeButton.setVisibility(View.GONE);
            }
            if (shown && fault.message() != 0) {
                fonctionSnackBarService.make(context, context.getString(fault.message()),
                        closed ? Snackbar.LENGTH_LONG : Snackbar.LENGTH_SHORT).show();
            }
        });
        // Rien ne fermait la caméra quand l'écran qui la porte disparaît (page quittée, conversation
        // fermée) : elle restait ouverte, avec son fil, jusqu'à la fin du processus.
        final View.OnAttachStateChangeListener detach = new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(@NonNull View v) {
            }

            @Override
            public void onViewDetachedFromWindow(@NonNull View v) {
                shutDown.run();
                overlay.setVisibility(View.GONE);
                closeButton.setVisibility(View.GONE);
            }
        };
        // Un panneau câblé une seconde fois gardait sa première caméra : liée à l'écran, elle restait allumée
        // derrière le panneau fermé (le bouton « fermer » ne connaissait plus que la nouvelle), et chaque câblage
        // ajoutait un écouteur. L'ancien câblage est défait d'abord.
        final Object previous = overlay.getTag(R.id.include_camera);
        if (previous instanceof CameraWiring old) old.dispose(overlay);
        overlay.addOnAttachStateChangeListener(detach);
        overlay.setTag(R.id.include_camera, new CameraWiring(cameraCapture, detach));

        close.setOnClickListener(v -> {
            shutDown.run();
            playCircleAnimation(root, root.getBackground(), null, false, false, () -> {
                root.setVisibility(View.GONE);
                close.setVisibility(View.GONE);
            });
        });
        MainAction.setOnClickListener(v -> {
            if (!referenceAction) {
                cameraCapture.takePicture();
            } else {
                if (!VideoTurn) {
                    // un second appui avant la réponse ne relance rien, et n'annonce pas d'échec
                    if (startingVideo) return;
                    startingVideo = true;
                    // l'écran ne passe en enregistrement que lorsque l'enregistreur tourne vraiment ;
                    // la réponse arrive sur le fil d'affichage
                    cameraCapture.startRecordingVideo(started -> {
                        startingVideo = false;
                        if (started) {
                            com.project_t48.t8.camera.CameraControls.recording(controls, true);
                            VideoTurn = true;
                        } else {
                            // le micro tenu par un appel ou une autre application fait échouer
                            // l'enregistreur : l'écran restait muet
                            fonctionSnackBarService.make(context, context.getString(R.string.camera_record_failed),
                                    Snackbar.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    cameraCapture.stopRecordingVideo();
                    com.project_t48.t8.camera.CameraControls.recording(controls, false);
                    VideoTurn = false;
                }
            }
        });
        if (displayNoImageMedia) {
            final Runnable switchMode = () -> {
                // pendant un enregistrement (ou son démarrage), le mode ne change pas : la vidéo se couperait
                if (VideoTurn || startingVideo) return;
                if (!referenceAction) {
                    com.project_t48.t8.camera.CameraControls.mode(controls, true);
                    cameraCapture.open(true);
                    referenceAction = true;
                } else {
                    com.project_t48.t8.camera.CameraControls.mode(controls, false);
                    cameraCapture.open(false);
                    referenceAction = false;
                }
            };
            // a pill changes the mode only when it is not the mode shown
            photoPill.setOnClickListener(v -> {
                if (referenceAction) switchMode.run();
            });
            videoPill.setOnClickListener(v -> {
                if (!referenceAction) switchMode.run();
            });
        }

        other_media_flash.setOnClickListener(v -> {
            // le mode suivant d'abord, puis son icône et son application : l'état initial est « auto »
            // et le premier appui rejouait « auto », sans rien changer à l'écran
            flashCamera = switch (flashCamera) {
                case auto -> enumFlashCamera.on;
                case on -> enumFlashCamera.off;
                case off -> enumFlashCamera.auto;
            };
            final int icon = switch (flashCamera) {
                case auto -> R.drawable.flash_auto;
                case on -> R.drawable.flash_on;
                case off -> R.drawable.flash_off;
            };
            other_media_flash.setImageResource(icon);
            cameraCapture.setFlash(flashCamera);
        });

        other_media_position.setOnClickListener(v -> {
            // la caméra garde son mode (photo ou vidéo) ; pendant un enregistrement le changement
            // attend la fin de la vidéo
            if (!cameraCapture.setCameraBack(frontCamera)) return;
            frontCamera = !frontCamera;
            other_media_position.setImageResource(frontCamera ? R.drawable.camera_front : R.drawable.camera_rear);
        });

        viewParentListener.setOnClickListener(v -> {
            if (!root.isShown()) {
                root.setVisibility(View.VISIBLE);
                close.setVisibility(View.VISIBLE);
                playCircleAnimation(root, root.getBackground(), null, true,
                        true, () -> cameraCapture.open(false));

            }
        });
    }

    /**
     * Fast blur bitmap.
     *
     * @param sentBitmap the sent bitmap
     * @param scale      the scale
     * @param radius     the radius
     * @return the bitmap
     */
    @Nullable
    public Bitmap fastBlur(@Nullable Bitmap sentBitmap, float scale, int radius) {
        if (sentBitmap == null) {
            sentBitmap = BitmapFactory.decodeResource(context.getResources(),
                    R.drawable.delete);
        }
        int width = Math.round(sentBitmap.getWidth() * scale);
        int height = Math.round(sentBitmap.getHeight() * scale);
        sentBitmap = Bitmap.createScaledBitmap(sentBitmap, width, height, false);

        Bitmap bitmap = sentBitmap.copy(sentBitmap.getConfig(), true);

        if (radius < 1) {
            return (null);
        }

        int w = bitmap.getWidth();
        int h = bitmap.getHeight();

        int[] pix = new int[w * h];
        bitmap.getPixels(pix, 0, w, 0, 0, w, h);

        int wm = w - 1;
        int hm = h - 1;
        int wh = w * h;
        int div = radius + radius + 1;

        int[] r = new int[wh];
        int[] g = new int[wh];
        int[] b = new int[wh];
        int rsum, gsum, bsum, x, y, i, p, yp, yi, yw;
        int[] vmin = new int[Math.max(w, h)];

        int divsum = (div + 1) >> 1;
        divsum *= divsum;
        int[] dv = new int[256 * divsum];
        for (i = 0; i < 256 * divsum; i++) {
            dv[i] = (i / divsum);
        }

        yw = yi = 0;

        int[][] stack = new int[div][3];
        int stackpointer;
        int stackstart;
        int[] sir;
        int rbs;
        int r1 = radius + 1;
        int routsum, goutsum, boutsum;
        int rinsum, ginsum, binsum;

        for (y = 0; y < h; y++) {
            rinsum = ginsum = binsum = routsum = goutsum = boutsum = rsum = gsum = bsum = 0;
            for (i = -radius; i <= radius; i++) {
                p = pix[yi + Math.min(wm, Math.max(i, 0))];
                sir = stack[i + radius];
                sir[0] = (p & 0xff0000) >> 16;
                sir[1] = (p & 0x00ff00) >> 8;
                sir[2] = (p & 0x0000ff);
                rbs = r1 - Math.abs(i);
                rsum += sir[0] * rbs;
                gsum += sir[1] * rbs;
                bsum += sir[2] * rbs;
                if (i > 0) {
                    rinsum += sir[0];
                    ginsum += sir[1];
                    binsum += sir[2];
                } else {
                    routsum += sir[0];
                    goutsum += sir[1];
                    boutsum += sir[2];
                }
            }
            stackpointer = radius;

            for (x = 0; x < w; x++) {

                r[yi] = dv[rsum];
                g[yi] = dv[gsum];
                b[yi] = dv[bsum];

                rsum -= routsum;
                gsum -= goutsum;
                bsum -= boutsum;

                stackstart = stackpointer - radius + div;
                sir = stack[stackstart % div];

                routsum -= sir[0];
                goutsum -= sir[1];
                boutsum -= sir[2];

                if (y == 0) {
                    vmin[x] = Math.min(x + radius + 1, wm);
                }
                p = pix[yw + vmin[x]];

                sir[0] = (p & 0xff0000) >> 16;
                sir[1] = (p & 0x00ff00) >> 8;
                sir[2] = (p & 0x0000ff);

                rinsum += sir[0];
                ginsum += sir[1];
                binsum += sir[2];

                rsum += rinsum;
                gsum += ginsum;
                bsum += binsum;

                stackpointer = (stackpointer + 1) % div;
                sir = stack[(stackpointer) % div];

                routsum += sir[0];
                goutsum += sir[1];
                boutsum += sir[2];

                rinsum -= sir[0];
                ginsum -= sir[1];
                binsum -= sir[2];

                yi++;
            }
            yw += w;
        }
        for (x = 0; x < w; x++) {
            rinsum = ginsum = binsum = routsum = goutsum = boutsum = rsum = gsum = bsum = 0;
            yp = -radius * w;
            for (i = -radius; i <= radius; i++) {
                yi = Math.max(0, yp) + x;

                sir = stack[i + radius];

                sir[0] = r[yi];
                sir[1] = g[yi];
                sir[2] = b[yi];

                rbs = r1 - Math.abs(i);

                rsum += r[yi] * rbs;
                gsum += g[yi] * rbs;
                bsum += b[yi] * rbs;

                if (i > 0) {
                    rinsum += sir[0];
                    ginsum += sir[1];
                    binsum += sir[2];
                } else {
                    routsum += sir[0];
                    goutsum += sir[1];
                    boutsum += sir[2];
                }

                if (i < hm) {
                    yp += w;
                }
            }
            yi = x;
            stackpointer = radius;
            for (y = 0; y < h; y++) {
                // Preserve alpha channel: ( 0xff000000 & pix[yi] )
                pix[yi] = (0xff000000 & pix[yi]) | (dv[rsum] << 16) | (dv[gsum] << 8) | dv[bsum];

                rsum -= routsum;
                gsum -= goutsum;
                bsum -= boutsum;

                stackstart = stackpointer - radius + div;
                sir = stack[stackstart % div];

                routsum -= sir[0];
                goutsum -= sir[1];
                boutsum -= sir[2];

                if (x == 0) {
                    vmin[y] = Math.min(y + r1, hm) * w;
                }
                p = x + vmin[y];

                sir[0] = r[p];
                sir[1] = g[p];
                sir[2] = b[p];

                rinsum += sir[0];
                ginsum += sir[1];
                binsum += sir[2];

                rsum += rinsum;
                gsum += ginsum;
                bsum += binsum;

                stackpointer = (stackpointer + 1) % div;
                sir = stack[stackpointer];

                routsum += sir[0];
                goutsum += sir[1];
                boutsum += sir[2];

                rinsum -= sir[0];
                ginsum -= sir[1];
                binsum -= sir[2];

                yi += w;
            }
        }

        bitmap.setPixels(pix, 0, w, 0, 0, w, h);
        return (bitmap);
    }

    /**
     * Include picker media.
     *
     * @param parentView          the parent view
     * @param IsMultipleSelect    the is multiple select
     * @param displayNoImageMedia the display no image media
     * @param result              the result
     * @param color               the color
     * @param displayIfClose      the display if close
     */
    private synchronized void IncludePickerMedia(@NonNull View parentView,
                                                 boolean IsMultipleSelect, boolean displayNoImageMedia, fonctionPickerSelect.FonctionPickerResult result, int color, boolean displayIfClose) {

        this.color = color;
        root = parentView.findViewById(R.id.include_media_picker);
        // the sheet of glass of UI v2 part 5 (owner, 2026-12-01: « Panneau du bas en verre »)
        com.project_t48.t8.chat.PickerSheet.dress(root);
        close = root.findViewById(R.id.close_picker);
        parent = root.findViewById(R.id.mediaContentView);
        close.setOnClickListener(v -> {
            if (root.isShown()) closeSheet(root, close);
        });
        if (!root.isShown() && displayIfClose) {
            new fonctionPickerSelect().getTypeSelect(context, parent, IsMultipleSelect,
                    displayNoImageMedia, result, () -> {

                        if (root != null && close != null) openSheet(root, close);
                    });
        }
        if (root.isShown()) closeSheet(root, close);
    }

    /**
     * Opens the gallery: its frame takes the place at once, the dimmed screen fades in, and the circle plays on the
     * sheet of glass itself, from its own centre (owner, 2026-12-06: « le système de la galerie joue son animation sur la
     * parent View au lieu de racine view » — since part 5 the circle played on the frame that holds the scrim and the
     * sheet, the whole place, from its middle). The sheet is measured first: a circle on a sheet never laid out has no
     * size.
     */
    private void openSheet(@NonNull View frame, @NonNull View closeButton) {
        final View sheet = frame.findViewById(R.id.picker_sheet);
        final View scrim = frame.findViewById(R.id.picker_scrim);
        if (sheet == null || scrim == null) {
            // an older layout: the frame is the gallery
            playCircleAnimation(frame, frame.getBackground(), null, false, true,
                    () -> closeButton.setVisibility(View.VISIBLE));
            return;
        }
        sheet.setVisibility(View.INVISIBLE);
        scrim.setAlpha(0f);
        frame.setVisibility(View.VISIBLE);
        scrim.animate().alpha(1f).setDuration(SCRIM_MS).start();
        sheet.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                if (sheet.getWidth() == 0 || sheet.getHeight() == 0) return;
                sheet.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                Log.i(GALLERY_TAG, "galerie ouverte : cercle sur le panneau " + sheet.getWidth() + "×"
                        + sheet.getHeight() + " px, dans un cadre de " + frame.getWidth() + "×" + frame.getHeight());
                playCircleAnimation(sheet, sheet.getBackground(), null, false, true,
                        () -> closeButton.setVisibility(View.VISIBLE));
            }
        });
        frame.requestLayout();
    }

    /** Closes the gallery: the circle closes on the sheet, the dimmed screen fades out, then the frame goes. */
    private void closeSheet(@NonNull View frame, @NonNull View closeButton) {
        final View sheet = frame.findViewById(R.id.picker_sheet);
        final View scrim = frame.findViewById(R.id.picker_scrim);
        if (sheet == null || scrim == null) {
            playCircleAnimation(frame, frame.getBackground(), null, false, false, () -> {
                frame.setVisibility(View.GONE);
                closeButton.setVisibility(View.GONE);
            });
            return;
        }
        scrim.animate().alpha(0f).setDuration(SCRIM_MS).start();
        playCircleAnimation(sheet, sheet.getBackground(), null, false, false, () -> {
            frame.setVisibility(View.GONE);
            closeButton.setVisibility(View.GONE);
            // ready for the next opening
            sheet.setVisibility(View.VISIBLE);
            scrim.setAlpha(1f);
        });
    }

    /** How long the dimmed screen takes to come or go. */
    private static final long SCRIM_MS = 300;
    /** Logcat tag of the gallery. */
    private static final String GALLERY_TAG = "T8Gallery";

    /**
     * Play circle animation animator.
     *
     * @param root          the root
     * @param drawable      the drawable
     * @param activityCheck the activity check
     * @param open          the open
     * @return the animator
     */
    public void playCircleAnimation(@NonNull View root,
                                    @NonNull Drawable drawable,
                                    @Nullable Integer animationColor,
                                    boolean activityCheck, boolean open,
                                    @NonNull interfaceCircleAnimFinish animFinish) {
        int AnimationColor = fonctionUserPreferences.getColorTheme();
        if (animationColor != null) AnimationColor = animationColor;
        final Animator[] circularReveal = {null};
        final int finalAnimationColor = AnimationColor;
        Animator.AnimatorListener animatorListenerOpen = new Animator.AnimatorListener() {
            @Override
            public void onAnimationStart(Animator animation) {

                if (activity != null) activity.runOnUiThread(() -> {
                    root.setVisibility(View.VISIBLE);
                });
                else {
                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        root.setVisibility(View.VISIBLE);
                    });
                }
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (activity != null) activity.runOnUiThread(() -> {
                    animFinish.animateFinish();
                    root.setBackgroundColor(finalAnimationColor);
                    root.setBackground(drawable);
                });
                else {
                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        animFinish.animateFinish();
                        root.setBackgroundColor(finalAnimationColor);
                        root.setBackground(drawable);
                    });
                }
            }

            @Override
            public void onAnimationCancel(Animator animation) {

                if (activity != null) activity.runOnUiThread(() -> {
                    animFinish.animateFinish();
                    root.setBackgroundColor(finalAnimationColor);
                    root.setBackground(drawable);
                });
                else {
                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        animFinish.animateFinish();
                        root.setBackgroundColor(finalAnimationColor);
                        root.setBackground(drawable);
                    });
                }

            }

            @Override
            public void onAnimationRepeat(Animator animation) {

            }
        };
        final Animator.AnimatorListener animatorListenerClose = new Animator.AnimatorListener() {
            @Override
            public void onAnimationStart(Animator animation) {
            }

            @Override
            public void onAnimationEnd(Animator animation) {

                if (activity != null) activity.runOnUiThread(() -> {
                    animFinish.animateFinish();
                    root.setBackgroundColor(finalAnimationColor);
                    root.setBackground(drawable);
                    root.setVisibility(View.GONE);
                });
                else {

                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        animFinish.animateFinish();
                        root.setBackgroundColor(finalAnimationColor);
                        root.setBackground(drawable);
                        root.setVisibility(View.GONE);
                    });
                }
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                if (activity != null) activity.runOnUiThread(() -> {
                    animFinish.animateFinish();
                    root.setBackgroundColor(finalAnimationColor);
                    root.setBackground(drawable);
                    root.setVisibility(View.GONE);
                });
                else {

                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        animFinish.animateFinish();
                        root.setBackgroundColor(finalAnimationColor);
                        root.setBackground(drawable);
                        root.setVisibility(View.GONE);
                    });
                }
            }

            @Override
            public void onAnimationRepeat(Animator animation) {

            }
        };

        try { // si une exception est generer on joue une animation par defaut

            if (!activityCheck) {
                if (root.isAttachedToWindow()) {
                    final ViewTreeObserver[] viewTreeObserver = {root.getViewTreeObserver()};
                    if (viewTreeObserver[0].isAlive()) {

                        int cx = root.getWidth() / 2;
                        int cy = root.getHeight() / 2;
                        float finalRadius = Math.max(root.getWidth(), root.getHeight());
                        if (open) {
                            circularReveal[0] = ViewAnimationUtils.createCircularReveal(root, cx, cy, 0, finalRadius);

                        } else {
                            circularReveal[0] = ViewAnimationUtils.createCircularReveal(root, cx, cy, finalRadius, 0);

                        }
                        // create the animator for this view (the start radius is zero)
                        circularReveal[0].setInterpolator(new AccelerateDecelerateInterpolator());
                        circularReveal[0].setDuration(1500);
                        // make the view visible1 and start the animation
                        if (open) {
                            circularReveal[0].addListener(animatorListenerOpen);
                        } else {
                            circularReveal[0].addListener(animatorListenerClose);
                        }
                        if (activity != null) {
                            activity.runOnUiThread(() -> {
                                circularReveal[0].start();
                            });
                        } else {
                            fonctionCallHandlerSecure.runOnUiThread(() -> {
                                circularReveal[0].start();
                            });
                        }
                    } else {
                        if (activity != null) {
                            activity.runOnUiThread(animFinish::animateFinish);
                        } else {
                            fonctionCallHandlerSecure.runOnUiThread(animFinish::animateFinish);
                        }
                    }
                } else {
                    if (activity != null) {
                        activity.runOnUiThread(animFinish::animateFinish);
                    } else {
                        fonctionCallHandlerSecure.runOnUiThread(animFinish::animateFinish);
                    }
                }
            } else {
                ViewTreeObserver viewTreeObserver = root.getViewTreeObserver();
                if (viewTreeObserver.isAlive()) {
                    viewTreeObserver.addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                        @Override
                        public void onGlobalLayout() {
                            // retiré tout de suite : retiré plus tard (dans un runOnUiThread), un second passage de
                            // mise en page lançait une seconde animation, et rouvrait la caméra une seconde fois
                            root.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                            if (!root.isAttachedToWindow()) {
                                animFinish.animateFinish();
                                return;
                            }
                            int cx = root.getWidth() / 2;
                            int cy = root.getHeight() / 2;
                            float finalRadius = Math.max(root.getWidth(), root.getHeight());
                            if (open) {
                                circularReveal[0] = ViewAnimationUtils.createCircularReveal(root, cx, cy, 0, finalRadius);
                            } else {
                                circularReveal[0] = ViewAnimationUtils.createCircularReveal(root, cx, cy, finalRadius, 0);

                            }
                            // create the animator for this view (the start radius is zero)
                            circularReveal[0].setInterpolator(new AccelerateDecelerateInterpolator());
                            circularReveal[0].setDuration(1500);
                            // make the view visible and start the animation
                            if (open) {
                                circularReveal[0].addListener(animatorListenerOpen);

                            } else {
                                circularReveal[0].addListener(animatorListenerClose);
                            }
                            // déjà sur le fil d'affichage : la mise en page s'y fait
                            circularReveal[0].start();
                        }
                    });
                } else {
                    Log.e("playCircleAnimation", "playCircleAnimation: ");
                    if (activity != null) {
                        activity.runOnUiThread(animFinish::animateFinish);
                    } else {
                        fonctionCallHandlerSecure.runOnUiThread(animFinish::animateFinish);
                    }
                }

            }
        } catch (IllegalStateException ignored) {
            ignored.fillInStackTrace();
            if (activity != null) {
                activity.runOnUiThread(animFinish::animateFinish);
            } else {
                fonctionCallHandlerSecure.runOnUiThread(animFinish::animateFinish);
            }
        }
    }

    /**
     * Remplace le fragment de l'écran principal.
     *
     * @param fragment       the fragment
     * @param id_key         the id key
     * @param AnimationStart the animation start
     * @param AnimationEnd   the animation end
     */
    public void replaceFragmentWithAnimation(@NonNull Fragment fragment, String id_key, int AnimationStart, int AnimationEnd) {
        Activity activity = (Activity) context;
        FragmentActivity fragmentActivity = (FragmentActivity) activity;

        FragmentManager fragmentManager = fragmentActivity.getSupportFragmentManager();
        fragmentManager.popBackStack();
        if (fragmentActivity.getSupportFragmentManager().findFragmentById(R.id.content_frame) != null) {
            fragmentManager.beginTransaction().remove(Objects.requireNonNull(fragmentActivity.getSupportFragmentManager()
                    .findFragmentById(R.id.content_frame))).commit();
        }
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.setCustomAnimations(AnimationStart, AnimationEnd);
        transaction.replace(R.id.content_frame, fragment);
        transaction.addToBackStack(id_key);
        transaction.commit();
    }

    /**
     * Get pourcentage of display int [ ].
     *
     * @param parent the parent
     * @param witch  the witch
     * @param height the height
     * @return the int [ ]
     */
    int[] getPourcentageOfDisplay(@NonNull View parent, double witch, double height) {
        int[] dimension = new int[2];
        DisplayMetrics ecran = parent.getResources().getDisplayMetrics();
        if (witch > 1) {
            witch = 1;
        }
        if (witch <= 0) {
            witch = 0.1;
        }
        if (height > 1) {
            height = 1;
        }
        if (height <= 0) {
            height = 0.1;
        }
        double hauteur = ecran.heightPixels * height;
        double largeur = ecran.widthPixels * witch;

        dimension[0] = (int) largeur;
        dimension[1] = (int) hauteur;
        return dimension;
    }

    /**
     * Rend une copie de l'image aux dimensions demandées, recadrée au centre.
     *
     * <p>L'image était recompressée en JPEG (qualité 50) puis relue avant d'être mise à l'échelle :
     * perte visible, et un PNG transparent devenait noir. Les échelles horizontale et verticale étaient
     * en outre indépendantes, et toute image non carrée se déformait. Une seule échelle est appliquée
     * désormais, et ce qui dépasse est coupé.
     *
     * @return toujours une nouvelle image, que l'appelant peut garder : l'image reçue appartient à
     * Glide, qui la reprend
     */
    @Nullable
    public Bitmap getResizedBitmap(@Nullable Bitmap bm, int newWidth, int newHeight) {
        if (bm == null) return null;
        if (newWidth <= 0 || newHeight <= 0 || bm.getWidth() <= 0 || bm.getHeight() <= 0) return bm;

        final float scale = Math.max((float) newWidth / bm.getWidth(), (float) newHeight / bm.getHeight());
        final Matrix matrix = new Matrix();
        matrix.setScale(scale, scale);
        matrix.postTranslate((newWidth - bm.getWidth() * scale) / 2F, (newHeight - bm.getHeight() * scale) / 2F);

        final Bitmap resized = Bitmap.createBitmap(newWidth, newHeight, Bitmap.Config.ARGB_8888);
        new Canvas(resized).drawBitmap(bm, matrix, new Paint(Paint.FILTER_BITMAP_FLAG));
        return resized;
    }

    /**
     * Byte camera.
     *
     * @param bytes the bytes
     */
    @Override
    public void byteCamera(@NonNull byte[] bytes) {
        // l'aperçu se décode hors du fil d'affichage : une photo de plusieurs dizaines de Mpx le figeait
        final int maxSide = Math.max(context.getResources().getDisplayMetrics().widthPixels,
                context.getResources().getDisplayMetrics().heightPixels);
        UiExecutors.io().execute(() -> {
            final Bitmap preview = fonctionUser.previewOf(bytes, maxSide);
            fonctionCallHandlerSecure.runOnUiThread(() -> showCameraDialog(
                    new fonctionT8Dialog(context, null).actionPhotoCamera(bytes, preview, actionCamera)));
        });
    }

    @Override
    public void pictureFailed() {
        fonctionSnackBarService.make(context, context.getString(R.string.camera_picture_failed), Snackbar.LENGTH_SHORT).show();
    }

    /**
     * Montre la boîte d'une prise de vue. Sur un écran, seulement s'il est encore là ; dans la bulle (fenêtre
     * superposée d'un service), une fenêtre refusée par le système ne fait pas tomber l'application.
     */
    private void showCameraDialog(@NonNull AlertDialog dialog) {
        if (SafeDialog.activityOf(context) != null) {
            SafeDialog.show(dialog);
            return;
        }
        try {
            dialog.show();
        } catch (WindowManager.BadTokenException | IllegalStateException e) {
            Log.w("fonctionModificationInterface", "boîte de la caméra non montrée : " + e);
        }
    }

    /**
     * Le câblage d'un panneau de caméra, gardé par sa vue pour être défait si le panneau est câblé de nouveau.
     */
    private record CameraWiring(@NonNull CameraCapture capture, @NonNull View.OnAttachStateChangeListener detach) {
        void dispose(@NonNull View panel) {
            panel.removeOnAttachStateChangeListener(detach);
            capture.close();
        }
    }

    /**
     * File video.
     *
     * @param file the file
     */
    @Override
    public void FileVideo(@NonNull File file) {
        fonctionCallHandlerSecure.runOnUiThread(() -> showCameraDialog(
                new fonctionT8Dialog(context, null).actionVideoCamera(file, actionCamera)));
    }

    @NonNull
    public TabLayout.Tab setTab(String name, String tag, @NonNull TabLayout tabLayout) {
        TabLayout.Tab tab = tabLayout.newTab(); // Create a new Tab names "First Tab"
        tab.setText(name); // set the Text for the first Tab
        tab.setTag(tag);
        return tab;
    }

    /**
     * Create dot.
     *
     * @param position the position
     */
    public void createDot(int position, int size, @NonNull LinearLayout dotContainer) {
        TextView[] dot = new TextView[size];
        dotContainer.removeAllViews();
        for (int i = 0; i < size; i++) {
            dot[i] = new TextView(context);
            dot[i].setText(Html.fromHtml("&#8226;"));
            dot[i].setTextSize(45);
            dot[i].setBackgroundColor(Color.TRANSPARENT);
            dotContainer.addView(dot[i]);
        }
        dot[position].setTextColor(context.getResources().getColor(R.color.color_Red_Light));
    }

}


