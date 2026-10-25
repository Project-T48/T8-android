package com.project_t48.t8.camera;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Size;
import android.view.Surface;
import android.view.TextureView;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.enumClass.enumFlashCamera;

public class cameraPartCommon {

    @Nullable
    protected CameraDevice mCameraDevice;

    /**
     * Ce qu'il y a à faire quand le système reprend la caméra ouverte (un autre programme l'utilise,
     * l'application passe en arrière-plan, la caméra est désactivée) : l'appareil est déjà fermé, il
     * reste à retirer l'aperçu figé de l'écran. Posé par l'écran qui affiche la caméra.
     */
    @Nullable
    volatile Runnable onLost = null;
    /**
     * Ce qu'il faut reprendre quand la surface d'aperçu devient disponible : l'ouverture peut aboutir
     * avant que la vue ait sa surface, et l'aperçu attend alors qu'elle arrive.
     */
    @Nullable
    volatile Runnable onSurfaceReady = null;

    protected boolean mFlashSupported;
    /**
     * Vrai si la caméra ouverte sait faire la mise au point (une caméra frontale à focale fixe, non).
     */
    protected boolean mAutoFocusSupported;
    protected enumFlashCamera flash = enumFlashCamera.auto;
    /**
     * L'identifiant de la caméra ouverte, tel que le service le donne.
     *
     * <p>Il valait {@code String.valueOf(LENS_FACING_FRONT)} : une constante de direction prise pour
     * un identifiant. Les identifiants sont des noms propres à l'appareil, rien ne garantit que "0"
     * soit la caméra frontale — c'est même souvent la dorsale. Il se résout désormais par la
     * direction de l'objectif, voir {@link #selectCamera(int)}.
     */
    @Nullable
    protected String mCameraId = null;
    protected int mLensFacing = CameraCharacteristics.LENS_FACING_FRONT;
    protected Context context;
    protected TextureView textureView;
    protected Size mPreviewSize;
    protected final TextureView.SurfaceTextureListener mSurfaceTextureListener
            = new TextureView.SurfaceTextureListener() {

        @Override
        public void onSurfaceTextureAvailable(SurfaceTexture texture, int width, int height) {
            final Runnable ready = onSurfaceReady;
            if (ready == null) return;

            onSurfaceReady = null;
            // l'aperçu se démarre sur le fil de la caméra, comme après une ouverture
            final Handler handler = mBackgroundHandler;
            if (handler != null) handler.post(ready);
        }

        @Override
        public void onSurfaceTextureSizeChanged(SurfaceTexture texture, int width, int height) {
            configureTransform(width, height);
        }

        @Override
        public boolean onSurfaceTextureDestroyed(SurfaceTexture surfaceTexture) {
            return true;
        }

        @Override
        public void onSurfaceTextureUpdated(SurfaceTexture surfaceTexture) {
        }

    };
    @Nullable
    protected HandlerThread mBackgroundThread = null;
    @Nullable
    protected Handler mBackgroundHandler = null;

    public cameraPartCommon(Context context, TextureView textureView) {

        this.context = context;
        this.textureView = textureView;
        // le fil de la caméra ne démarre pas ici : l'écran de chaque conversation construit cet objet,
        // caméra ouverte ou non, et chaque fil resté au repos retenait son écran. openCamera() et
        // openVideo() le démarrent par ensureBackgroundThread().
    }

    /**
     * Pose ce que l'écran fait quand le système reprend la caméra ou qu'elle ne peut pas s'ouvrir.
     */
    public void setOnLost(@Nullable Runnable onLost) {
        this.onLost = onLost;
    }

    /**
     * Prévient l'écran que la caméra est perdue, sur le fil d'affichage. Le message est toujours posté,
     * jamais exécuté sur place : l'appelant tient parfois encore le permis d'ouverture, que la
     * fermeture de l'écran attendrait alors en vain.
     */
    void notifyLost() {
        final Runnable lost = onLost;
        if (lost != null) T8Context.getHandler().post(lost);
    }

    void configureTransform(int viewWidth, int viewHeight) {
        WindowManager windowManager =
                (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);

        if (null == textureView || null == mPreviewSize || windowManager == null) {
            return;
        }

        int rotation = windowManager.getDefaultDisplay().getRotation();

        Matrix matrix = new Matrix();
        RectF viewRect = new RectF(0, 0, viewWidth, viewHeight);
        RectF bufferRect = new RectF(0, 0, mPreviewSize.getHeight(), mPreviewSize.getWidth());
        float centerX = viewRect.centerX();
        float centerY = viewRect.centerY();
        if (Surface.ROTATION_90 == rotation || Surface.ROTATION_270 == rotation) {
            bufferRect.offset(centerX - bufferRect.centerX(), centerY - bufferRect.centerY());
            matrix.setRectToRect(viewRect, bufferRect, Matrix.ScaleToFit.FILL);
            float scale = Math.max(
                    (float) viewHeight / mPreviewSize.getHeight(),
                    (float) viewWidth / mPreviewSize.getWidth());
            matrix.postScale(scale, scale, centerX, centerY);
            matrix.postRotate(90 * (rotation - 2), centerX, centerY);
        } else if (Surface.ROTATION_180 == rotation) {
            matrix.postRotate(180, centerX, centerY);
        }
        textureView.setTransform(matrix);
    }

    public void closeDevice() {
        if (null != mCameraDevice) {
            mCameraDevice.close();
            mCameraDevice = null;
        }
        stopBackgroundThread();
    }

    public void getAutoFlash(@NonNull CaptureRequest.Builder requestBuilder) {
        if (mFlashSupported) {
            switch (flash) {
                case auto -> {
                    requestBuilder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH);
                }
                case on -> {
                    requestBuilder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH);
                    requestBuilder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH);
                }
                case off -> {
                    // CONTROL_AE_MODE_OFF couperait l'exposition automatique, pas seulement le flash :
                    // l'image sortirait noire ou surexposée. L'exposition reste donc active.
                    requestBuilder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON);
                    requestBuilder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF);
                }
            }

        }
    }

    public void setFlash(enumFlashCamera flash) {
        this.flash = flash;
    }

    /**
     * Cherche la caméra qui regarde dans la direction demandée ({@code LENS_FACING_FRONT} ou
     * {@code LENS_FACING_BACK}). Sur un appareil qui n'a pas de caméra de ce côté, la première
     * caméra disponible est rendue ; {@code null} si l'appareil n'en a aucune ou si le service est
     * inaccessible.
     */
    @Nullable
    String findCameraId(int lensFacing) {
        final CameraManager manager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
        if (manager == null) return null;

        try {
            final String[] ids = manager.getCameraIdList();
            for (String id : ids) {
                final Integer facing = manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING);
                if (facing != null && facing == lensFacing) return id;
            }
            return ids.length > 0 ? ids[0] : null;
        } catch (CameraAccessException | IllegalArgumentException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Choisit la caméra qui regarde dans la direction demandée.
     *
     * @return faux si aucune caméra n'a pu être trouvée ; le choix précédent est alors conservé
     */
    boolean selectCamera(int lensFacing) {
        final String id = findCameraId(lensFacing);
        if (id == null) return false;

        mLensFacing = lensFacing;
        mCameraId = id;
        return true;
    }

    /**
     * Rend l'identifiant de la caméra à ouvrir, en le résolvant à la première demande.
     *
     * @return faux si l'appareil n'a aucune caméra utilisable
     */
    boolean ensureCameraId() {
        return mCameraId != null || selectCamera(mLensFacing);
    }

    /**
     * Relance le fil de la caméra s'il a été arrêté par {@link #closeDevice()}. Sans lui, les rappels
     * d'ouverture et les images retombaient sur le fil d'affichage — ou sur un gestionnaire nul.
     */
    synchronized void ensureBackgroundThread() {
        if (mBackgroundThread == null) {
            startBackgroundThread();
        }
    }

    /**
     * Démarre le fil de traitement de la caméra.
     *
     * <p>Seul l'arrêt était synchronisé : deux appels simultanés créaient chacun leur fil, et le
     * second écrasait la référence au premier — qui continuait de tourner sans que personne ne
     * puisse plus l'arrêter.
     */
    protected synchronized void startBackgroundThread() {
        if (mBackgroundThread != null) {
            stopBackgroundThread();
        }
        mBackgroundThread = new HandlerThread("CameraBackground");
        mBackgroundThread.start();
        mBackgroundHandler = new Handler(mBackgroundThread.getLooper());
    }

    protected synchronized void stopBackgroundThread() {
        if (mBackgroundThread == null) return;

        mBackgroundThread.quitSafely();
        try {
            mBackgroundThread.join();
        } catch (InterruptedException e) {
            // le fil s'arrête de toute façon ; on repose le drapeau pour l'appelant
            Thread.currentThread().interrupt();
        } finally {
            // les références se libèrent même si l'attente a été interrompue : les garder
            // laissait croire à un fil vivant que plus rien ne pouvait relancer
            mBackgroundThread = null;
            mBackgroundHandler = null;
        }
    }
}
