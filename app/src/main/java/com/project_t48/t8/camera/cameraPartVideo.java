package com.project_t48.t8.camera;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CameraMetadata;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.MediaRecorder;
import android.os.Environment;
import android.os.HandlerThread;
import android.util.Size;
import android.util.SparseIntArray;
import android.view.Surface;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumLength;
import com.project_t48.t8.fonction.fonctionIdUtil;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

public class cameraPartVideo {

    private static final int SENSOR_ORIENTATION_DEFAULT_DEGREES = 90;
    private static final int SENSOR_ORIENTATION_INVERSE_DEGREES = 270;
    private static final SparseIntArray DEFAULT_ORIENTATIONS = new SparseIntArray();
    private static final SparseIntArray INVERSE_ORIENTATIONS = new SparseIntArray();
    @Nullable
    /** Même remarque que dans cameraPartPhoto : un rappel n'a pas à être statique. */
    private final cameraPartVideo.VideoResult result;

    static {
        DEFAULT_ORIENTATIONS.append(Surface.ROTATION_0, 90);
        DEFAULT_ORIENTATIONS.append(Surface.ROTATION_90, 0);
        DEFAULT_ORIENTATIONS.append(Surface.ROTATION_180, 270);
        DEFAULT_ORIENTATIONS.append(Surface.ROTATION_270, 180);
    }

    static {
        INVERSE_ORIENTATIONS.append(Surface.ROTATION_0, 270);
        INVERSE_ORIENTATIONS.append(Surface.ROTATION_90, 180);
        INVERSE_ORIENTATIONS.append(Surface.ROTATION_180, 90);
        INVERSE_ORIENTATIONS.append(Surface.ROTATION_270, 0);
    }

    private final Semaphore mCameraOpenCloseLock = new Semaphore(1);
    cameraPartCommon common;
    @Nullable
    private CameraCaptureSession mPreviewSession;

    private Size mVideoSize;
    @Nullable
    private MediaRecorder mMediaRecorder;

    @Nullable
    private Integer mSensorOrientation;
    private CaptureRequest.Builder mPreviewBuilder;
    @NonNull
    protected CameraDevice.StateCallback mStateCallback = new CameraDevice.StateCallback() {

        @Override
        public void onOpened(@NonNull CameraDevice cameraDevice) {
            mCameraOpenCloseLock.release();
            common.mCameraDevice = cameraDevice;
            startPreview();

        }

        @Override
        public void onDisconnected(@NonNull CameraDevice cameraDevice) {
            mCameraOpenCloseLock.release();
            cameraDevice.close();
            common.mCameraDevice = null;
        }

        @Override
        public void onError(@NonNull CameraDevice cameraDevice, int error) {
            mCameraOpenCloseLock.release();
            cameraDevice.close();
            common.mCameraDevice = null;
        }

    };
    private File mediaFile;

    public cameraPartVideo(@NonNull cameraPartCommon common, cameraPartVideo.VideoResult result) {
        this.common = common;
        cameraPartCommon.width = common.textureView.getWidth();
        cameraPartCommon.height = common.textureView.getHeight();
        this.result = result;
    }

    private static Size chooseVideoSize(@NonNull Size[] choices) {
        for (Size size : choices) {
            if (size.getWidth() == size.getHeight() * 4 / 3 && size.getWidth() <= 1080) {
                return size;
            }
        }
        return choices[choices.length - 1];
    }

    private static Size chooseOptimalSize(@NonNull Size[] choices, int width, int height, @NonNull Size aspectRatio) {
        // Collect the supported resolutions that are at least as big as the preview Surface
        List<Size> bigEnough = new ArrayList<>();
        int w = aspectRatio.getWidth();
        int h = aspectRatio.getHeight();
        for (Size option : choices) {
            if (option.getHeight() == option.getWidth() * h / w &&
                    option.getWidth() >= width && option.getHeight() >= height) {
                bigEnough.add(option);
            }
        }

        // Pick the smallest of those, assuming we found any
        if (bigEnough.size() > 0) {
            return Collections.min(bigEnough, new CompareSizesByArea());
        } else {
            return choices[0];
        }
    }

    public void setCameraBack(boolean face) {
        if (face) {
            common.mCameraId = String.valueOf(CameraCharacteristics.LENS_FACING_BACK);
            reopen();
        } else {
            common.mCameraId = String.valueOf(CameraCharacteristics.LENS_FACING_FRONT);
            reopen();
        }
    }

    @SuppressLint("MissingPermission")
    /**
     * Ouvre la caméra pour la vidéo.
     *
     * <p>Le permis du sémaphore n'était rendu que par {@link CameraDevice.StateCallback}, donc
     * uniquement lorsque l'ouverture aboutissait. La moindre erreur avant {@code openCamera} —
     * caractéristiques illisibles, tailles indisponibles, service absent — le laissait pris pour
     * de bon : les ouvertures suivantes expiraient toutes, et {@code closeVideo}, qui attend sans
     * délai, ne rendait plus la main. La caméra restait inutilisable jusqu'au redémarrage.
     */
    public void openVideo() {

        if (!common.textureView.isAvailable()) {
            common.textureView.setSurfaceTextureListener(common.mSurfaceTextureListener);
        }

        final CameraManager manager = (CameraManager) common.context.getSystemService(Context.CAMERA_SERVICE);
        if (manager == null) return;

        boolean acquired = false;
        boolean opening = false;
        try {
            if (!mCameraOpenCloseLock.tryAcquire(2500, TimeUnit.MILLISECONDS)) {
                throw new RuntimeException("Time out waiting to lock camera opening.");
            }
            acquired = true;

            // Choose the sizes for camera preview and video recording
            CameraCharacteristics characteristics = manager.getCameraCharacteristics(common.mCameraId);
            Boolean available = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
            common.mFlashSupported = available != null && available;
            StreamConfigurationMap map = characteristics
                    .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            mSensorOrientation = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION);
            if (map == null) {
                throw new RuntimeException("Cannot get available preview/video sizes");
            }
            mVideoSize = chooseVideoSize(map.getOutputSizes(MediaRecorder.class));
            common.mPreviewSize = chooseOptimalSize(map.getOutputSizes(SurfaceTexture.class),
                    cameraPartCommon.width, cameraPartCommon.height, mVideoSize);

            common.configureTransform(cameraPartCommon.width, cameraPartCommon.height);
            mMediaRecorder = new MediaRecorder();
            mMediaRecorder.setOnErrorListener((mediaRecorder, i, i1) -> reopen());

            // à partir d'ici le permis appartient au rappel d'ouverture, qui le rendra dans tous
            // ses cas — ouverture réussie, déconnexion ou erreur
            opening = true;
            manager.openCamera(common.mCameraId, mStateCallback, null);
        } catch (CameraAccessException | SecurityException | NullPointerException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while trying to lock camera opening.");
        } finally {
            if (acquired && !opening) mCameraOpenCloseLock.release();
        }
    }

    private void reopen() {
        closeVideo();
        openVideo();
    }

    public void closeVideo() {
        try {
            mCameraOpenCloseLock.acquire();
            closePreviewSession();

            if (null != common.mCameraDevice) {
                common.mCameraDevice.close();
                common.mCameraDevice = null;
            }
            if (null != mMediaRecorder) {
                mMediaRecorder.release();
                mMediaRecorder = null;
            }

        } catch (InterruptedException e) {
            throw new RuntimeException("Interrupted while trying to lock camera closing.");
        } finally {
            mCameraOpenCloseLock.release();
        }
    }

    /**
     * Start the camera preview.
     */
    private void startPreview() {
        if (null == common.mCameraDevice || !common.textureView.isAvailable() || null == common.mPreviewSize) {
            return;
        }
        try {
            closePreviewSession();
            SurfaceTexture texture = common.textureView.getSurfaceTexture();
            assert texture != null;
            texture.setDefaultBufferSize(common.mPreviewSize.getWidth(), common.mPreviewSize.getHeight());
            mPreviewBuilder = common.mCameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            common.getAutoFlash(mPreviewBuilder);
            Surface previewSurface = new Surface(texture);
            mPreviewBuilder.addTarget(previewSurface);

            common.mCameraDevice.createCaptureSession(Collections.singletonList(previewSurface),
                    new CameraCaptureSession.StateCallback() {

                        @Override
                        public void onConfigured(@NonNull CameraCaptureSession session) {
                            mPreviewSession = session;
                            updatePreview();
                        }

                        @Override
                        public void onConfigureFailed(@NonNull CameraCaptureSession session) {

                        }
                    }, common.mBackgroundHandler);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    /**
     * Update the camera preview. {@link #startPreview()} needs to be called in advance.
     */
    private void updatePreview() {
        if (null == common.mCameraDevice) {
            return;
        }
        try {
            setUpCaptureRequestBuilder(mPreviewBuilder);
            HandlerThread thread = new HandlerThread("VideoPreview");
            thread.start();
            mPreviewSession.setRepeatingRequest(mPreviewBuilder.build(), null, common.mBackgroundHandler);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    private void setUpCaptureRequestBuilder(@NonNull CaptureRequest.Builder builder) {
        builder.set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO);
    }

    private synchronized void setUpMediaRecorder() throws IOException {
        mMediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
        mMediaRecorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
        mMediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);

        File mediaStorageDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES).getAbsolutePath());
        if (!mediaStorageDir.exists()) {
            mediaStorageDir.mkdirs();
        }
        mediaFile = new File(mediaStorageDir.getPath() + File.separator + "T8_VID_" + fonctionIdUtil.generate(enumLength.idShort) + ".mp4");
        mMediaRecorder.setOutputFile(mediaFile);
        mMediaRecorder.setVideoEncodingBitRate(10000000);
        mMediaRecorder.setVideoFrameRate(30);
        mMediaRecorder.setVideoSize(mVideoSize.getWidth(), mVideoSize.getHeight());
        mMediaRecorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
        mMediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);

        WindowManager windowManager =
                (WindowManager) common.context.getSystemService(Context.WINDOW_SERVICE);

        int rotation = windowManager.getDefaultDisplay().getRotation();
        switch (mSensorOrientation) {
            case SENSOR_ORIENTATION_DEFAULT_DEGREES ->
                    mMediaRecorder.setOrientationHint(DEFAULT_ORIENTATIONS.get(rotation));
            case SENSOR_ORIENTATION_INVERSE_DEGREES ->
                    mMediaRecorder.setOrientationHint(INVERSE_ORIENTATIONS.get(rotation));
        }
        mMediaRecorder.prepare();
    }

    public synchronized boolean startRecordingVideo() {

        final boolean[] result = {true};
        if (null == common.mCameraDevice || !common.textureView.isAvailable() || null == common.mPreviewSize) {
            return false;
        }
        try {
            closePreviewSession();
            setUpMediaRecorder();
            SurfaceTexture texture = common.textureView.getSurfaceTexture();
            assert texture != null;
            texture.setDefaultBufferSize(common.mPreviewSize.getWidth(), common.mPreviewSize.getHeight());
            mPreviewBuilder = common.mCameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_RECORD);
            List<Surface> surfaces = new ArrayList<>();

            // Set up Surface for the camera preview
            Surface previewSurface = new Surface(texture);
            surfaces.add(previewSurface);
            mPreviewBuilder.addTarget(previewSurface);

            // Set up Surface for the MediaRecorder
            Surface recorderSurface = mMediaRecorder.getSurface();
            surfaces.add(recorderSurface);
            mPreviewBuilder.addTarget(recorderSurface);
            common.mCameraDevice.createCaptureSession(surfaces, new CameraCaptureSession.StateCallback() {

                @Override
                public void onConfigured(@NonNull CameraCaptureSession cameraCaptureSession) {
                    mPreviewSession = cameraCaptureSession;
                    updatePreview();
                    mMediaRecorder.start();
                }

                @Override
                public void onConfigureFailed(@NonNull CameraCaptureSession cameraCaptureSession) {
                    result[0] = false;
                }
            }, common.mBackgroundHandler);
        } catch (CameraAccessException | IOException e) {
            e.printStackTrace();
            return false;
        }
        return result[0];
    }

    private void closePreviewSession() {
        if (mPreviewSession != null) {
            mPreviewSession.close();
            mPreviewSession = null;
        }
    }

    public synchronized void stopRecordingVideo() {
        mMediaRecorder.stop();
        mMediaRecorder.reset();
        common.mBackgroundHandler.post(new videoSaver(mediaFile, result));
        startPreview();
    }


    public interface VideoResult {

        void FileVideo(File file);
    }

    private static class videoSaver implements Runnable {

        /**
         * The JPEG image
         */
        private final File mediaFile;
        private final VideoResult result;

        videoSaver(File mediaFile, VideoResult result) {
            this.mediaFile = mediaFile;
            this.result = result;
        }

        @Override
        public void run() {
            if (mediaFile != null) {
                result.FileVideo(mediaFile);
            }
        }
    }

    /**
     * Compares two {@code Size}s based on their areas.
     */
    static class CompareSizesByArea implements Comparator<Size> {

        @Override
        public int compare(@NonNull Size lhs, @NonNull Size rhs) {
            // We cast here to ensure the multiplications won't overflow
            return Long.signum((long) lhs.getWidth() * lhs.getHeight() -
                    (long) rhs.getWidth() * rhs.getHeight());
        }

    }
}
