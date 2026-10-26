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
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.text.Html;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.Display;
import android.view.TextureView;
import android.view.View;
import android.view.ViewAnimationUtils;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.camera.cameraPartCommon;
import com.project_t48.t8.camera.cameraPartPhoto;
import com.project_t48.t8.camera.cameraPartVideo;
import com.project_t48.t8.enumClass.enumFlashCamera;
import com.project_t48.t8.interfaces.interfaceCircleAnimFinish;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.Objects;

/**
 * The type Fonction modification interface.
 */
public class fonctionModificationInterface implements cameraPartPhoto.CameraResult, cameraPartVideo.VideoResult {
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
     * The Fonction capture camera.
     */
    private cameraPartPhoto fonctionCaptureCamera;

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
     * Le dialogue affiché par {@link #DisplayDialog} hors de l'écran de démarrage, remplacé par le suivant.
     */
    @Nullable
    private static AlertDialog shownElsewhere;

    /**
     * Display dialog.
     *
     * @param context the context
     * @param source  the source
     */
    public static void DisplayDialog(@NonNull Context context, AlertDialog source) {
        try {
            if (!((Activity) context).isFinishing() && !((Activity) context).isDestroyed()) {
                if (context instanceof activityFirst first) {
                    if (first.alert != null && first.alert.isShowing()) {
                        first.alert.dismiss();
                    }
                    first.alert = source;
                    first.alert.show();
                } else if (source != null) {
                    // les autres écrans (activitySecond…) n'avaient aucun dialogue : celui de sortie et celui
                    // de nouvelle version n'apparaissaient jamais
                    if (shownElsewhere != null && shownElsewhere.isShowing()) shownElsewhere.dismiss();
                    shownElsewhere = source;
                    source.show();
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
        FrameLayout frameRoot = root.findViewById(R.id.font_texture_view);
        ImageButton MainAction = root.findViewById(R.id.selected_media_button);
        ImageButton other_media_button = root.findViewById(R.id.other_media_button);
        ImageButton other_media_position = root.findViewById(R.id.selected_media_button_return);
        other_media_position.setBackground(context.getDrawable(R.drawable.camera_front));
        ImageButton other_media_flash = root.findViewById(R.id.selected_media_buttonlight);
        TextureView fonctionCircularCamera = frameRoot.findViewById(R.id.TextureCamera);
        TextView timeRecord = frameRoot.findViewById(R.id.action_text);
        cameraPartCommon common = new cameraPartCommon(context, fonctionCircularCamera);
        fonctionCaptureCamera = new cameraPartPhoto(common, this);
        cameraPartVideo captureVideo = new cameraPartVideo(common, this);

        timeRecord.setTextColor(context.getResources().getColor(R.color.color_Blue_Grey_var_4, null));
        timeRecord.setText(context.getResources().getString(R.string.CameraFonctionCapture));

        root.findViewById(R.id.font_texture_view).setAlpha(1);
        Display display = null;
        WindowManager windowManager =
                (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        if (windowManager != null) {
            display = windowManager.getDefaultDisplay();
        }
        Point size = new Point();
        display.getSize(size);
        int width = size.x;
        int height = size.y;
        Bitmap font = fastBlur(convertToBitmap(context.getResources().getDrawable(R.drawable.compte, null), width, height), 0.5f, 20);
        root.setBackground(new BitmapDrawable(context.getResources(), font));

        // Le retour au mode photo : la caméra qui se rouvre ouvre la photo, l'écran doit la montrer.
        // Il restait en mode vidéo après une fermeture, icône « rec » comprise, et le bouton principal
        // ne faisait plus rien (l'enregistreur n'existe qu'une fois la partie vidéo ouverte).
        final Runnable photoMode = () -> {
            referenceAction = false;
            VideoTurn = false;
            startingVideo = false;
            timeRecord.setText(context.getResources().getString(R.string.CameraFonctionCapture));
            MainAction.setBackground(context.getDrawable(R.drawable.camera_alt));
            other_media_button.setBackground(context.getDrawable(R.drawable.videocam));
        };
        // La fermeture complète, par le bouton « fermer », à la disparition de l'écran ou quand le
        // système reprend la caméra.
        final Runnable shutDown = () -> {
            fonctionCaptureCamera.closeCamera();
            captureVideo.closeVideo();
            common.closeDevice();
            photoMode.run();
        };
        final View overlay = root;
        final View closeButton = close;
        common.setOnLost(() -> {
            final boolean shown = overlay.isShown();
            shutDown.run();
            overlay.setVisibility(View.GONE);
            closeButton.setVisibility(View.GONE);
            if (shown) {
                fonctionSnackBarService.make(context, context.getString(R.string.camera_unavailable), Snackbar.LENGTH_SHORT).show();
            }
        });
        // Rien ne fermait la caméra quand l'écran qui la porte disparaît (page quittée, conversation
        // fermée) : elle restait ouverte, avec son fil, jusqu'à la fin du processus.
        overlay.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(@NonNull View v) {
            }

            @Override
            public void onViewDetachedFromWindow(@NonNull View v) {
                shutDown.run();
                overlay.setVisibility(View.GONE);
                closeButton.setVisibility(View.GONE);
            }
        });

        close.setOnClickListener(v -> {
            shutDown.run();
            playCircleAnimation(root, root.getBackground(), null, false, false, () -> {
                root.setVisibility(View.GONE);
                close.setVisibility(View.GONE);
            });
        });
        MainAction.setOnClickListener(v -> {
            if (!referenceAction) {
                try {
                    fonctionCaptureCamera.takePicture();
                } catch (Exception ignored) {
                    ignored.printStackTrace();
                }
            } else {
                if (!VideoTurn) {
                    // un second appui avant la réponse ne relance rien, et n'annonce pas d'échec
                    if (startingVideo) return;
                    startingVideo = true;
                    // la session de capture se configure sur le fil de la caméra : l'écran ne passe en
                    // enregistrement que lorsque l'enregistreur tourne vraiment
                    captureVideo.startRecordingVideo(started -> fonctionCallHandlerSecure.runOnUiThread(() -> {
                        startingVideo = false;
                        if (started) {
                            MainAction.setBackground(context.getDrawable(R.drawable.rec));
                            VideoTurn = true;
                        } else {
                            // le micro tenu par un appel ou une autre application fait échouer
                            // l'enregistreur : l'écran restait muet
                            fonctionSnackBarService.make(context, context.getString(R.string.camera_record_failed),
                                    Snackbar.LENGTH_SHORT).show();
                        }
                    }));
                } else {
                    captureVideo.stopRecordingVideo();
                    MainAction.setBackground(context.getResources().getDrawable(R.drawable.videocam, null));
                    VideoTurn = false;
                }
            }
        });
        if (displayNoImageMedia) {
            other_media_button.setOnClickListener(v -> {
                if (!referenceAction) {
                    timeRecord.setText(context.getResources().getString(R.string.CameraFonctionVideo));
                    MainAction.setBackground(context.getDrawable(R.drawable.videocam));
                    other_media_button.setBackground(context.getDrawable(R.drawable.camera_alt));
                    fonctionCaptureCamera.closeCamera();
                    captureVideo.openVideo();
                    referenceAction = true;
                } else {
                    timeRecord.setText(context.getResources().getString(R.string.CameraFonctionCapture));
                    MainAction.setBackground(context.getDrawable(R.drawable.camera_alt));
                    other_media_button.setBackground(context.getDrawable(R.drawable.videocam));
                    captureVideo.closeVideo();
                    fonctionCaptureCamera.openCamera();
                    referenceAction = false;
                }
            });
        } else {
            other_media_button.setVisibility(View.GONE);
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
            other_media_flash.setBackground(context.getDrawable(icon));
            common.setFlash(flashCamera);
        });

        other_media_position.setOnClickListener(v -> {
            // en mode vidéo c'est la caméra de la vidéo qu'on change : rouvrir celle de la photo
            // ouvrirait un second aperçu par-dessus
            if (!frontCamera) {
                other_media_position.setBackground(context.getDrawable(R.drawable.camera_front));
                if (referenceAction) captureVideo.setCameraBack(frontCamera);
                else fonctionCaptureCamera.setCameraBack(frontCamera);
                frontCamera = true;
            } else {
                other_media_position.setBackground(context.getDrawable(R.drawable.camera_rear));
                if (referenceAction) captureVideo.setCameraBack(frontCamera);
                else fonctionCaptureCamera.setCameraBack(frontCamera);
                frontCamera = false;
            }
        });

        viewParentListener.setOnClickListener(v -> {
            if (!root.isShown()) {
                root.setVisibility(View.VISIBLE);
                close.setVisibility(View.VISIBLE);
                playCircleAnimation(root, root.getBackground(), null, true,
                        true, () -> fonctionCaptureCamera.openCamera());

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
        Log.e("pix", w + " " + h + " " + pix.length);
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
        close = root.findViewById(R.id.close_picker);
        parent = root.findViewById(R.id.mediaContentView);
        close.setOnClickListener(v -> {
            if (root.isShown()) {
                playCircleAnimation(root, root.getBackground(), null, false, false, new interfaceCircleAnimFinish() {
                    @Override
                    public void animateFinish() {
                        root.setVisibility(View.GONE);
                        close.setVisibility(View.GONE);
                    }
                });

            }
        });
        if (!root.isShown() && displayIfClose) {
            new fonctionPickerSelect().getTypeSelect(context, parent, IsMultipleSelect,
                    displayNoImageMedia, result, () -> {

                        if (root != null && close != null)
                            playCircleAnimation(root, root.getBackground(), null, false,
                                    true, () -> close.setVisibility(View.VISIBLE));
                    });
        }
        if (root.isShown()) {
            playCircleAnimation(root, root.getBackground(), null, false, false, () -> {
                root.setVisibility(View.GONE);
                close.setVisibility(View.GONE);
            });

        }
    }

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
                            if (activity != null) {
                                activity.runOnUiThread(() -> {
                                    circularReveal[0].start();
                                    root.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                                });
                            } else {
                                fonctionCallHandlerSecure.runOnUiThread(() -> {
                                    circularReveal[0].start();
                                    root.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                                });
                            }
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
     * Replace fragment with animation.
     *
     * @param menuLayout     the menu layout
     * @param menuList       the menu list
     * @param fragment       the fragment
     * @param id_key         the id key
     * @param AnimationStart the animation start
     * @param AnimationEnd   the animation end
     */
    public void replaceFragmentWithAnimation(@Nullable DrawerLayout menuLayout, @Nullable ListView menuList, @NonNull Fragment fragment, String id_key, int AnimationStart, int AnimationEnd) {
        Activity activity = (Activity) context;
        FragmentActivity fragmentActivity = (FragmentActivity) activity;

        if (menuLayout != null && menuList != null) {
            menuLayout.closeDrawer(menuList);
        }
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
     * Sets toolbar.
     *
     * @param Logo            the logo
     * @param LogoListener    the logo listener
     * @param backgroudColor  the backgroud color
     * @param Title           the title
     * @param subTitle        the sub title
     * @param logoEnabled     the logo enabled
     * @param listenerEnable  the listener enable
     * @param onClickListener the on click listener
     * @return the toolbar
     */
    @Nullable
    public Toolbar setupToolbar(int Logo, int LogoListener, int backgroudColor, String Title, @Nullable String subTitle, boolean logoEnabled, boolean listenerEnable, View.OnClickListener onClickListener) {
        AppCompatActivity activity = (AppCompatActivity) context;
        Toolbar toolbar = null;
        if (activity != null) {
            toolbar = activity.findViewById(R.id.toolbar);
            activity.setSupportActionBar(toolbar);
            toolbar.setBackgroundTintList(ColorStateList.valueOf(backgroudColor));
            Toolbar finalToolbar = toolbar;

            ActionBar actionBar = activity.getSupportActionBar();
            assert actionBar != null;
            actionBar.setDisplayShowHomeEnabled(true);
            actionBar.setDisplayShowTitleEnabled(true);
            actionBar.setDisplayHomeAsUpEnabled(true);
            actionBar.setTitle(Title);
            if (subTitle != null) {
                actionBar.setSubtitle(subTitle);
            }
            if (logoEnabled) {
                actionBar.setLogo(Logo);
                actionBar.setDisplayUseLogoEnabled(true);
            }
            if (listenerEnable) {
                finalToolbar.setNavigationOnClickListener(onClickListener);
                if (LogoListener != 0) {
                    finalToolbar.setNavigationIcon(LogoListener);
                }
            }
            playCircleAnimation(toolbar, toolbar.getBackground(), null, true,
                    true, new interfaceCircleAnimFinish() {
                        @Override
                        public void animateFinish() {

                        }
                    });

        }
        return toolbar;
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
        fonctionCallHandlerSecure.runOnUiThread(() -> new fonctionT8Dialog(context, null).actionPhotoCamera(bytes,
                actionCamera).show());

    }

    /**
     * File video.
     *
     * @param file the file
     */
    @Override
    public void FileVideo(@NonNull File file) {
        fonctionCallHandlerSecure.runOnUiThread(() -> new fonctionT8Dialog(context, null).actionVideoCamera(file, actionCamera).show());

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


