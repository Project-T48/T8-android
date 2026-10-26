package com.project_t48.t8.camera;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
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
import android.os.Handler;
import android.util.Log;
import android.util.Size;
import android.util.SparseIntArray;
import android.view.Surface;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.projectt48.T6.enums.enumLength;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.project_t48.t8.fonction.fonctionUserPreferences;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public class cameraPartVideo {

    private static final String TAG = "cameraPartVideo";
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
    private volatile boolean mRecordingStarting = false;
    /**
     * Vrai de l'instant où l'enregistreur tourne jusqu'à son arrêt : fermer la caméra à ce moment-là
     * laisse un fichier tronqué, qu'il faut supprimer.
     */
    private volatile boolean recording = false;

    @Nullable
    private Integer mSensorOrientation;
    private CaptureRequest.Builder mPreviewBuilder;

    /**
     * Vrai de l'ouverture jusqu'à la fermeture voulue. Une ouverture qui n'aboutit qu'après la
     * fermeture (celle-ci n'a pas pu attendre jusqu'au bout) referme aussitôt son appareil, au lieu de
     * le laisser ouvert pour de bon.
     */
    private volatile boolean wanted = false;
    /**
     * Vrai tant que le permis du sémaphore appartient à l'ouverture en cours : un seul rappel le rend,
     * une seule fois. {@code Semaphore.release()} ajoute un permis même quand rien n'est pris : une
     * déconnexion après une ouverture réussie en créait un second, et la fermeture n'excluait plus
     * l'ouverture.
     */
    private final AtomicBoolean openPending = new AtomicBoolean(false);

    private void releaseOpenPermit() {
        if (openPending.compareAndSet(true, false)) mCameraOpenCloseLock.release();
    }

    @NonNull
    protected CameraDevice.StateCallback mStateCallback = new CameraDevice.StateCallback() {

        @Override
        public void onOpened(@NonNull CameraDevice cameraDevice) {
            // L'appareil s'enregistre AVANT que le permis soit rendu : closeVideo() attend ce permis,
            // puis ferme l'appareil enregistré. Rendu d'abord, une fermeture passait entre les deux,
            // ne trouvait rien à fermer, et la caméra restait ouverte après la fermeture de l'écran.
            try {
                if (!wanted) {
                    cameraDevice.close();
                    return;
                }
                common.mCameraDevice = cameraDevice;
                startPreview();
            } finally {
                releaseOpenPermit();
            }
        }

        @Override
        public void onDisconnected(@NonNull CameraDevice cameraDevice) {
            lost(cameraDevice);
        }

        @Override
        public void onError(@NonNull CameraDevice cameraDevice, int error) {
            Log.w(TAG, "erreur de la caméra : " + error);
            lost(cameraDevice);
        }

    };

    /**
     * Le système a repris la caméra, ou elle est en erreur : l'appareil se ferme et l'écran, qui
     * garderait sinon un aperçu figé, en est prévenu.
     */
    private void lost(@NonNull CameraDevice cameraDevice) {
        releaseOpenPermit();
        cameraDevice.close();
        if (common.mCameraDevice == cameraDevice) common.mCameraDevice = null;
        if (wanted) common.notifyLost();
    }

    private volatile File mediaFile;

    public cameraPartVideo(@NonNull cameraPartCommon common, cameraPartVideo.VideoResult result) {
        this.common = common;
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
        if (!common.ensureCameraId()) {
            common.notifyLost();
            return;
        }

        final CameraManager manager = (CameraManager) common.context.getSystemService(Context.CAMERA_SERVICE);
        if (manager == null) return;

        boolean acquired = false;
        boolean failed = false;
        try {
            if (!mCameraOpenCloseLock.tryAcquire(2500, TimeUnit.MILLISECONDS)) {
                // lever une exception ici arrêtait l'application sur un simple clic
                Log.w(TAG, "l'ouverture précédente de la caméra ne s'est pas terminée");
                failed = true;
            } else {
                acquired = true;

                if (prepare(manager)) {
                    // à partir d'ici le permis appartient au rappel d'ouverture, qui le rendra dans
                    // tous ses cas — ouverture réussie, déconnexion ou erreur
                    wanted = true;
                    openPending.set(true);
                    manager.openCamera(common.mCameraId, mStateCallback, common.mBackgroundHandler);
                    acquired = false;
                } else {
                    failed = true;
                }
            }
        } catch (CameraAccessException | SecurityException | IllegalArgumentException | NullPointerException e) {
            Log.w(TAG, "ouverture de la caméra : " + e);
            failed = true;
        } catch (InterruptedException e) {
            // le drapeau est reposé pour l'appelant ; rien n'est ouvert
            Thread.currentThread().interrupt();
            failed = true;
        } finally {
            if (acquired) {
                openPending.set(false);
                mCameraOpenCloseLock.release();
            }
            if (failed) wanted = false;
        }
        if (failed) common.notifyLost();
    }

    /**
     * Choisit les tailles de l'aperçu et de la vidéo, et crée l'enregistreur.
     *
     * @return faux si la caméra ne donne aucune taille utilisable ; elle ne doit alors pas s'ouvrir
     */
    private boolean prepare(@NonNull CameraManager manager) throws CameraAccessException {
        // Choose the sizes for camera preview and video recording
        final CameraCharacteristics characteristics = manager.getCameraCharacteristics(common.mCameraId);
        final Boolean available = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
        common.mFlashSupported = available != null && available;
        final StreamConfigurationMap map = characteristics
                .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
        mSensorOrientation = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION);
        if (map == null) {
            Log.w(TAG, "tailles de vidéo indisponibles : aucune configuration de flux");
            return false;
        }
        final Size[] videoSizes = map.getOutputSizes(MediaRecorder.class);
        final Size[] previewSizes = map.getOutputSizes(SurfaceTexture.class);
        if (videoSizes == null || videoSizes.length == 0 || previewSizes == null || previewSizes.length == 0) {
            Log.w(TAG, "tailles de vidéo indisponibles");
            return false;
        }
        mVideoSize = chooseVideoSize(videoSizes);
        final int viewWidth = common.textureView.getWidth();
        final int viewHeight = common.textureView.getHeight();
        common.mPreviewSize = chooseOptimalSize(previewSizes, viewWidth, viewHeight, mVideoSize);

        common.configureTransform(viewWidth, viewHeight);
        final MediaRecorder previous = mMediaRecorder;
        if (previous != null) previous.release();
        final MediaRecorder recorder = new MediaRecorder();
        recorder.setOnErrorListener((mediaRecorder, what, extra) -> reopen());
        mMediaRecorder = recorder;
        return true;
    }

    private void reopen() {
        closeVideo();
        openVideo();
    }

    public void closeVideo() {
        // une ouverture qui n'aboutirait qu'après cette fermeture referme aussitôt son appareil
        wanted = false;
        common.onSurfaceReady = null;
        // un démarrage dont la session n'a jamais répondu (caméra fermée pendant sa configuration)
        // refuserait sinon tous les suivants
        mRecordingStarting = false;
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

            final CameraDevice device = common.mCameraDevice;
            if (null != device) {
                device.close();
                common.mCameraDevice = null;
            }
            final MediaRecorder recorder = mMediaRecorder;
            if (null != recorder) {
                mMediaRecorder = null;
                final boolean wasRecording = recording;
                recording = false;
                recorder.release();
                // fermée en plein enregistrement : le fichier est tronqué, il ne doit pas rester
                if (wasRecording) deleteMediaFile();
            }
        } finally {
            if (acquired) mCameraOpenCloseLock.release();
        }
    }

    /**
     * Start the camera preview.
     */
    private void startPreview() {
        final CameraDevice device = common.mCameraDevice;
        final Size previewSize = common.mPreviewSize;
        if (null == device || null == previewSize) {
            return;
        }
        if (!common.textureView.isAvailable()) {
            waitForSurface();
            return;
        }
        try {
            closePreviewSession();
            SurfaceTexture texture = common.textureView.getSurfaceTexture();
            if (texture == null) {
                waitForSurface();
                return;
            }
            texture.setDefaultBufferSize(previewSize.getWidth(), previewSize.getHeight());
            mPreviewBuilder = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            common.getAutoFlash(mPreviewBuilder);
            final Surface previewSurface = new Surface(texture);
            mPreviewBuilder.addTarget(previewSurface);

            try {
                device.createCaptureSession(Collections.singletonList(previewSurface),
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
                                Log.w(TAG, "la session d'aperçu n'a pas pu être configurée");
                                if (wanted) common.notifyLost();
                            }

                            @Override
                            public void onClosed(@NonNull CameraCaptureSession session) {
                                // la surface n'est rendue qu'une fois la session fermée
                                previewSurface.release();
                            }
                        }, common.mBackgroundHandler);
            } catch (CameraAccessException | IllegalStateException | IllegalArgumentException e) {
                previewSurface.release();
                throw e;
            }
        } catch (CameraAccessException | IllegalStateException | IllegalArgumentException e) {
            Log.w(TAG, "démarrage de l'aperçu : " + e);
            if (wanted) common.notifyLost();
        }
    }

    /**
     * La vue n'a pas encore sa surface : l'aperçu démarrera quand elle arrivera. La première ouverture
     * peut aboutir avant elle.
     */
    private void waitForSurface() {
        common.onSurfaceReady = this::startPreview;
        // la surface a pu arriver entre le test et la pose du rappel
        final Handler handler = common.mBackgroundHandler;
        if (handler != null && common.textureView.isAvailable() && common.onSurfaceReady != null) {
            common.onSurfaceReady = null;
            handler.post(this::startPreview);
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

        // le micro est demandé avec la caméra mais reste facultatif : sans lui la vidéo est muette,
        // alors que setAudioSource lèverait une exception et empêcherait tout enregistrement
        final boolean withAudio = ContextCompat.checkSelfPermission(common.context,
                Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        if (withAudio) recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
        recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);

        // le dossier privé de l'application : l'écriture dans le dossier public Movies échoue sous le
        // stockage cloisonné, et la vidéo y restait visible de toute application après l'envoi
        File mediaStorageDir = fonctionUserPreferences.getCaptureDirectory();
        mediaFile = new File(mediaStorageDir.getPath() + File.separator + "T8_VID_" + fonctionIdUtil.generate(enumLength.idShort) + ".mp4");
        recorder.setOutputFile(mediaFile);
        recorder.setVideoEncodingBitRate(10000000);
        recorder.setVideoFrameRate(30);
        recorder.setVideoSize(mVideoSize.getWidth(), mVideoSize.getHeight());
        recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
        if (withAudio) recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);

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
                                recording = true;
                                started = true;
                            } catch (RuntimeException e) {
                                Log.w(TAG, "démarrage de l'enregistreur : " + e);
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
        } catch (CameraAccessException | IOException | RuntimeException e) {
            // Les méthodes natives de MediaRecorder lèvent RuntimeException (« setAudioSource failed »
            // quand le micro est tenu par un appel ou une autre application, encodeur occupé) : l'erreur
            // remontait du clic jusqu'à l'application et la fermait.
            Log.w(TAG, "préparation de l'enregistrement : " + e);
            if (previewSurface != null) previewSurface.release();
            abandonRecording(recorder);
            // l'aperçu avait été fermé pour préparer l'enregistrement : on le rétablit
            startPreview();
            done.accept(false);
        }
    }

    /**
     * Remet l'enregistreur à zéro après un démarrage manqué, et retire le fichier vide qu'il a pu
     * créer : sans cela, la tentative suivante réglait une source sur un enregistreur déjà préparé.
     */
    private void abandonRecording(@NonNull MediaRecorder recorder) {
        recording = false;
        try {
            recorder.reset();
        } catch (RuntimeException e) {
            Log.w(TAG, "remise à zéro de l'enregistreur : " + e);
        }
        deleteMediaFile();
    }

    private void deleteMediaFile() {
        final File file = mediaFile;
        mediaFile = null;
        if (file != null && file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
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
        recording = false;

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
