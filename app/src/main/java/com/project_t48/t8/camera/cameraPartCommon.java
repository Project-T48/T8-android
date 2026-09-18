package com.project_t48.t8.camera;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CaptureRequest;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Size;
import android.view.Surface;
import android.view.TextureView;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.enumClass.enumFlashCamera;

public class cameraPartCommon {

    public static int width = -1;
    static int height = -1;
    @Nullable
    protected CameraDevice mCameraDevice;

    protected boolean mFlashSupported;
    protected enumFlashCamera flash = enumFlashCamera.auto;
    @NonNull
    protected String mCameraId = String.valueOf(CameraCharacteristics.LENS_FACING_FRONT);
    protected Context context;
    protected TextureView textureView;
    protected Size mPreviewSize;
    protected final TextureView.SurfaceTextureListener mSurfaceTextureListener
            = new TextureView.SurfaceTextureListener() {

        @Override
        public void onSurfaceTextureAvailable(SurfaceTexture texture, int width, int height) {
            cameraPartCommon.width = width;
            cameraPartCommon.height = height;
        }

        @Override
        public void onSurfaceTextureSizeChanged(SurfaceTexture texture, int width, int height) {
            cameraPartCommon.width = width;
            cameraPartCommon.height = height;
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
        startBackgroundThread();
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
                    requestBuilder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF);
                    requestBuilder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF);
                }
            }

        }
    }

    public void setFlash(enumFlashCamera flash) {
        this.flash = flash;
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
