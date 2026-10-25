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
import android.os.Handler;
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
import java.util.function.Consumer;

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
    private volatile MediaRecorder mMediaRecorder;
    /**
     * Vrai entre la demande d'enregistrement et la fin de la configuration de la session : une
     * seconde demande dans l'intervalle fermerait la session que la première attend.
     */
    private boolean mRecordingStarting = false;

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

    /**
     * Change de caméra.
     *
     * @param face vrai si l'écran affiche la caméra frontale, qu'on remplace alors par la dorsale ;
     *             faux pour l'inverse
     */
    public void setCameraBack(boolean face) {
        if (common.selectCamera(face ? CameraCharacteristics.LENS_FACING_BACK : CameraCharacteristics.LENS_FACING_FRONT)) {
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

        // closeDevice() arrête le fil de la caméra ; les rappels d'ouverture y sont reçus, de sorte
        // que closeVideo(), qui attend sur le fil d'affichage, ne les bloque plus
        common.ensureBackgroundThread();
        if (!common.ensureCameraId()) return;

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
            final MediaRecorder previous = mMediaRecorder;
            if (previous != null) previous.release();
            mMediaRecorder = new MediaRecorder();
            mMediaRecorder.setOnErrorListener((mediaRecorder, i, i1) -> reopen());

            // à partir d'ici le permis appartient au rappel d'ouverture, qui le rendra dans tous
            // ses cas — ouverture réussie, déconnexion ou erreur
            opening = true;
            manager.openCamera(common.mCameraId, mStateCallback, common.mBackgroundHandler);
        } catch (CameraAccessException | SecurityException | IllegalArgumentException | NullPointerException e) {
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
        // appelé depuis le fil d'affichage : une attente sans limite le figerait si l'ouverture ne se
        // termine jamais. Au-delà du délai on referme quand même, sans le permis.
        boolean acquired = false;
        try {
            acquired = mCameraOpenCloseLock.tryAcquire(2500, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            // on referme malgré tout : le drapeau est reposé pour l'appelant
            Thread.currentThread().interrupt();
        }

        try {
            closePreviewSession();

            if (null != common.mCameraDevice) {
                common.mCameraDevice.close();
                common.mCameraDevice = null;
            }
            final MediaRecorder recorder = mMediaRecorder;
            if (null != recorder) {
                mMediaRecorder = null;
                recorder.release();
            }
        } finally {
            if (acquired) mCameraOpenCloseLock.release();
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
            if (texture == null) return;
            texture.setDefaultBufferSize(common.mPreviewSize.getWidth(), common.mPreviewSize.getHeight());
            mPreviewBuilder = common.mCameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            common.getAutoFlash(mPreviewBuilder);
            final Surface previewSurface = new Surface(texture);
            mPreviewBuilder.addTarget(previewSurface);

            try {
                common.mCameraDevice.createCaptureSession(Collections.singletonList(previewSurface),
                        new CameraCaptureSession.StateCallback() {

                            @Override
                            public void onConfigured(@NonNull CameraCaptureSession session) {
                                if (null == common.mCameraDevice) {
                                    // la caméra s'est fermée pendant la configuration
                                    session.close();
                                    return;
                                }
                                mPreviewSession = session;
                                updatePreview();
                            }

                            @Override
                            public void onConfigureFailed(@NonNull CameraCaptureSession session) {
                                previewSurface.release();
                            }

                            @Override
                            public void onClosed(@NonNull CameraCaptureSession session) {
                                // la surface n'est rendue qu'une fois la session fermée
                                previewSurface.release();
                            }
                        }, common.mBackgroundHandler);
            } catch (CameraAccessException | IllegalStateException e) {
                previewSurface.release();
                throw e;
            }
        } catch (CameraAccessException | IllegalStateException e) {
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
            mPreviewSession.setRepeatingRequest(mPreviewBuilder.build(), null, common.mBackgroundHandler);
        } catch (CameraAccessException | IllegalStateException | NullPointerException e) {
            // session fermée entre-temps : il n'y a plus d'aperçu à rafraîchir
            e.printStackTrace();
        }
    }

    private void setUpCaptureRequestBuilder(@NonNull CaptureRequest.Builder builder) {
        builder.set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO);
    }

    private synchronized void setUpMediaRecorder() throws IOException {
        final MediaRecorder recorder = mMediaRecorder;
        if (recorder == null || mVideoSize == null) {
            throw new IllegalStateException("Camera closed");
        }

        recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
        recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);

        File mediaStorageDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES).getAbsolutePath());
        if (!mediaStorageDir.exists()) {
            mediaStorageDir.mkdirs();
        }
        mediaFile = new File(mediaStorageDir.getPath() + File.separator + "T8_VID_" + fonctionIdUtil.generate(enumLength.idShort) + ".mp4");
        recorder.setOutputFile(mediaFile);
        recorder.setVideoEncodingBitRate(10000000);
        recorder.setVideoFrameRate(30);
        recorder.setVideoSize(mVideoSize.getWidth(), mVideoSize.getHeight());
        recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
        recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);

        WindowManager windowManager =
                (WindowManager) common.context.getSystemService(Context.WINDOW_SERVICE);

        int rotation = windowManager.getDefaultDisplay().getRotation();
        final Integer sensorOrientation = mSensorOrientation;
        if (sensorOrientation != null) {
            switch (sensorOrientation) {
                case SENSOR_ORIENTATION_DEFAULT_DEGREES ->
                        recorder.setOrientationHint(DEFAULT_ORIENTATIONS.get(rotation));
                case SENSOR_ORIENTATION_INVERSE_DEGREES ->
                        recorder.setOrientationHint(INVERSE_ORIENTATIONS.get(rotation));
            }
        }
        recorder.prepare();
    }

    /**
     * Démarre l'enregistrement.
     *
     * <p>La session de capture ne se configure que quelques instants plus tard, sur le fil de la
     * caméra, et l'enregistreur ne démarre qu'à ce moment-là. La méthode rendait pourtant vrai
     * aussitôt : l'écran passait en « enregistrement » avant que rien n'enregistre, et un arrêt dans
     * l'intervalle faisait échouer {@code stop()}. Le résultat arrive donc par {@code onStarted},
     * une seule fois : sur le fil de la caméra, ou sur celui de l'appelant si l'échec est immédiat.
     * L'appelant revient sur le fil d'affichage s'il en a besoin.
     *
     * @param onStarted vrai si l'enregistreur tourne, faux si le démarrage a échoué
     */
    public synchronized void startRecordingVideo(@NonNull Consumer<Boolean> onStarted) {
        final MediaRecorder recorder = mMediaRecorder;
        if (mRecordingStarting || recorder == null
                || null == common.mCameraDevice || !common.textureView.isAvailable() || null == common.mPreviewSize) {
            onStarted.accept(false);
            return;
        }

        mRecordingStarting = true;
        // le drapeau retombe, puis l'appelant est prévenu : dans cet ordre, il peut relancer aussitôt
        final Consumer<Boolean> done = started -> {
            synchronized (cameraPartVideo.this) {
                mRecordingStarting = false;
            }
            onStarted.accept(started);
        };

        Surface previewSurface = null;
        try {
            closePreviewSession();
            setUpMediaRecorder();
            SurfaceTexture texture = common.textureView.getSurfaceTexture();
            if (texture == null) {
                abandonRecording(recorder);
                done.accept(false);
                return;
            }
            texture.setDefaultBufferSize(common.mPreviewSize.getWidth(), common.mPreviewSize.getHeight());
            mPreviewBuilder = common.mCameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_RECORD);
            List<Surface> surfaces = new ArrayList<>();

            // Set up Surface for the camera preview
            previewSurface = new Surface(texture);
            final Surface sessionSurface = previewSurface;
            surfaces.add(previewSurface);
            mPreviewBuilder.addTarget(previewSurface);

            // Set up Surface for the MediaRecorder
            Surface recorderSurface = recorder.getSurface();
            surfaces.add(recorderSurface);
            mPreviewBuilder.addTarget(recorderSurface);
            common.mCameraDevice.createCaptureSession(surfaces, new CameraCaptureSession.StateCallback() {

                @Override
                public void onConfigured(@NonNull CameraCaptureSession cameraCaptureSession) {
                    boolean started = false;
                    synchronized (cameraPartVideo.this) {
                        // la caméra a pu être fermée, ou l'enregistreur remplacé, pendant la configuration
                        if (mMediaRecorder == recorder && null != common.mCameraDevice) {
                            mPreviewSession = cameraCaptureSession;
                            updatePreview();
                            try {
                                recorder.start();
                                started = true;
                            } catch (RuntimeException e) {
                                e.printStackTrace();
                            }
                        }
                        if (!started) {
                            cameraCaptureSession.close();
                            if (mPreviewSession == cameraCaptureSession) mPreviewSession = null;
                            abandonRecording(recorder);
                        }
                    }
                    done.accept(started);
                }

                @Override
                public void onConfigureFailed(@NonNull CameraCaptureSession cameraCaptureSession) {
                    sessionSurface.release();
                    synchronized (cameraPartVideo.this) {
                        abandonRecording(recorder);
                    }
                    done.accept(false);
                }

                @Override
                public void onClosed(@NonNull CameraCaptureSession cameraCaptureSession) {
                    sessionSurface.release();
                }
            }, common.mBackgroundHandler);
        } catch (CameraAccessException | IOException | IllegalStateException e) {
            e.printStackTrace();
            if (previewSurface != null) previewSurface.release();
            abandonRecording(recorder);
            done.accept(false);
        }
    }

    /**
     * Remet l'enregistreur à zéro après un démarrage manqué, et retire le fichier vide qu'il a pu
     * créer : sans cela, la tentative suivante réglait une source sur un enregistreur déjà préparé.
     */
    private void abandonRecording(@NonNull MediaRecorder recorder) {
        try {
            recorder.reset();
        } catch (RuntimeException e) {
            e.printStackTrace();
        }
        final File file = mediaFile;
        if (file != null && file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
        mediaFile = null;
    }

    private void closePreviewSession() {
        // les surfaces de l'aperçu sont rendues par le rappel onClosed de leur session
        if (mPreviewSession != null) {
            mPreviewSession.close();
            mPreviewSession = null;
        }
    }

    public synchronized void stopRecordingVideo() {
        final MediaRecorder recorder = mMediaRecorder;
        final File file = mediaFile;
        boolean recorded = false;

        if (recorder != null) {
            try {
                recorder.stop();
                recorded = true;
            } catch (RuntimeException e) {
                // arrêt trop tôt après le démarrage, ou enregistreur jamais démarré : stop() lève alors
                // une exception et le fichier est vide, il ne doit pas partir
                e.printStackTrace();
                if (file != null) {
                    //noinspection ResultOfMethodCallIgnored
                    file.delete();
                }
            }
            try {
                recorder.reset();
            } catch (RuntimeException e) {
                e.printStackTrace();
            }
        }

        if (recorded && file != null && result != null) {
            final videoSaver saver = new videoSaver(file, result);
            final Handler handler = common.mBackgroundHandler;
            if (handler == null || !handler.post(saver)) saver.run();
        }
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
            if (mediaFile != null && result != null) {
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
