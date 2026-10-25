package com.project_t48.t8.camera;

import static android.view.Surface.ROTATION_0;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.ImageFormat;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CameraMetadata;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.TotalCaptureResult;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.util.Log;
import android.util.Size;
import android.util.SparseIntArray;
import android.view.Surface;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Compares two {@code Size}s based on their areas.
 */
class CompareSizesByArea implements Comparator<Size> {

    @Override
    public int compare(@NonNull Size lhs, @NonNull Size rhs) {
        return Long.signum((long) lhs.getWidth() * lhs.getHeight() -
                (long) rhs.getWidth() * rhs.getHeight());
    }

}

/**
 * The type Fonction capture camera.
 */
public class cameraPartPhoto {
    /**
     * Conversion from screen rotation to JPEG orientation.
     */
    private static final SparseIntArray ORIENTATIONS = new SparseIntArray();

    private static final int STATE_PREVIEW = 0;
    private static final int STATE_WAITING_LOCK = 1;
    private static final int STATE_WAITING_PRECAPTURE = 2;
    private static final int STATE_WAITING_NON_PRECAPTURE = 3;
    private static final int STATE_PICTURE_TAKEN = 4;
    private static final String TAG = "cameraPartPhoto";
    @Nullable
    /**
     * Le destinataire de la photo.
     *
     * <p>Ce champ était statique : il retenait l'écran appelant pour la durée du processus, et deux
     * caméras ouvertes se le disputaient — la seconde écrasait le rappel de la première, qui
     * n'obtenait alors jamais sa photo.
     */
    private final CameraResult result;

    static {
        ORIENTATIONS.append(ROTATION_0, 90);
        ORIENTATIONS.append(Surface.ROTATION_90, 0);
        ORIENTATIONS.append(Surface.ROTATION_180, 270);
        ORIENTATIONS.append(Surface.ROTATION_270, 180);
    }

    private final Semaphore mCameraOpenCloseLock = new Semaphore(1);
    private final cameraPartCommon common;
    private final ImageReader.OnImageAvailableListener mOnImageAvailableListener
            = new ImageReader.OnImageAvailableListener() {

        @Override
        public void onImageAvailable(@Nullable ImageReader reader) {

            if (reader == null) return;

            final Image image;
            try {
                image = reader.acquireLatestImage();
            } catch (IllegalStateException e) {
                // trop d'images détenues à la fois : celle-ci est perdue, le lecteur reste utilisable
                e.printStackTrace();
                return;
            }
            if (image == null) return;

            // le gestionnaire peut disparaître entre deux lignes (fermeture de la caméra) : on le lit
            // une fois, et si le fil ne prend plus rien l'image est traitée ici plutôt que perdue
            final ImageSaver saver = new ImageSaver(image, result);
            final Handler handler = common.mBackgroundHandler;
            if (handler == null || !handler.post(saver)) saver.run();
        }

    };
    @Nullable
    private volatile CameraCaptureSession mCaptureSession;
    @Nullable
    private volatile ImageReader mImageReader;
    private CaptureRequest.Builder mPreviewRequestBuilder;
    private CaptureRequest mPreviewRequest;
    /**
     * Écrit par le fil d'affichage (le déclencheur) et par celui de la caméra (les rappels).
     */
    private volatile int mState = STATE_PREVIEW;
    private int mSensorOrientation;
    @Nullable
    private Surface surface;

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

    private final CameraDevice.StateCallback mStateCallback = new CameraDevice.StateCallback() {

        @Override
        public void onOpened(@NonNull CameraDevice cameraDevice) {
            // L'appareil s'enregistre AVANT que le permis soit rendu : closeCamera() attend ce permis,
            // puis ferme l'appareil enregistré. Rendu d'abord, une fermeture passait entre les deux,
            // ne trouvait rien à fermer, et la caméra restait ouverte après la fermeture de l'écran.
            try {
                if (!wanted) {
                    cameraDevice.close();
                    return;
                }
                common.mCameraDevice = cameraDevice;
                startPreviewCamera();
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

    public cameraPartPhoto(@NonNull cameraPartCommon common, CameraResult result) {
        this.common = common;
        this.result = result;
    }

    protected Size chooseOptimalSize(@NonNull Size[] choices) {
        List<Size> smallEnough = new ArrayList<>();

        for (Size size : choices) {
            if (size.getWidth() == size.getHeight() * 4 / 3 && size.getWidth() <= 1080) {
                smallEnough.add(size);
            }
        }
        if (smallEnough.size() > 0) {
            return Collections.max(smallEnough, new CompareSizesByArea());
        }

        return choices[choices.length - 1];
    }

    /**
     * Prépare le lecteur d'images et les tailles pour la caméra choisie.
     *
     * <p>Les erreurs s'avalaient ici ({@code printStackTrace}, {@code NullPointerException} ignorée) :
     * {@code onOpened} déréférençait ensuite des champs restés nuls, sur le fil de la caméra, ce qui
     * arrête l'application sans écran d'erreur.
     *
     * @return faux si la caméra ne fournit pas de quoi faire l'aperçu et la prise de vue ; rien ne
     * doit alors s'ouvrir
     */
    private boolean setUpCameraOutputs() {
        final CameraManager manager = (CameraManager) common.context.getSystemService(Context.CAMERA_SERVICE);
        final String cameraId = common.mCameraId;
        if (manager == null || cameraId == null) return false;
        try {
            final CameraCharacteristics characteristics = manager.getCameraCharacteristics(cameraId);

            // un lecteur resté ouvert par une ouverture précédente fuirait ses tampons
            final ImageReader previous = mImageReader;
            if (previous != null) {
                previous.close();
                mImageReader = null;
            }

            final StreamConfigurationMap map = characteristics.get(
                    CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            if (map == null) return false;
            final Size[] jpegSizes = map.getOutputSizes(ImageFormat.JPEG);
            final Size[] previewSizes = map.getOutputSizes(SurfaceTexture.class);
            if (jpegSizes == null || jpegSizes.length == 0 || previewSizes == null || previewSizes.length == 0) {
                return false;
            }

            // For still image captures, we use the largest available size.
            final Size largest = Collections.max(Arrays.asList(jpegSizes), new CompareSizesByArea());
            final ImageReader reader = ImageReader.newInstance(largest.getWidth(), largest.getHeight(),
                    ImageFormat.JPEG, 20);
            reader.setOnImageAvailableListener(mOnImageAvailableListener, common.mBackgroundHandler);
            mImageReader = reader;

            final Integer sensorOrientation = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION);
            mSensorOrientation = sensorOrientation != null ? sensorOrientation : 0;
            common.mPreviewSize = chooseOptimalSize(previewSizes);

            final Boolean available = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
            common.mFlashSupported = available != null && available;
            // une distance de mise au point minimale nulle désigne un objectif à focale fixe
            final Float minimumFocus = characteristics.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);
            common.mAutoFocusSupported = minimumFocus != null && minimumFocus > 0;
            return true;
        } catch (CameraAccessException | IllegalArgumentException e) {
            Log.w(TAG, "préparation de la caméra " + cameraId + " : " + e);
            return false;
        }
    }

    @SuppressLint("MissingPermission")
    public void openCamera() {
        if (!common.textureView.isAvailable()) {
            common.textureView.setSurfaceTextureListener(common.mSurfaceTextureListener);
        }
        // closeDevice() arrête le fil : sans lui les rappels tomberaient sur le fil d'affichage
        common.ensureBackgroundThread();
        if (!common.ensureCameraId()) {
            common.notifyLost();
            return;
        }
        if (!setUpCameraOutputs()) {
            Log.w(TAG, "caméra inutilisable : aucune configuration de flux");
            common.notifyLost();
            return;
        }
        common.configureTransform(common.textureView.getWidth(), common.textureView.getHeight());
        final CameraManager manager = (CameraManager) common.context.getSystemService(Context.CAMERA_SERVICE);
        if (manager == null) return;

        // même remarque que dans cameraPartVideo : un échec avant openCamera laissait le permis
        // pris, et la caméra hors service jusqu'au redémarrage de l'application
        boolean acquired = false;
        boolean failed = false;
        try {
            if (!mCameraOpenCloseLock.tryAcquire(2500, TimeUnit.MILLISECONDS)) {
                // lever une exception ici arrêtait l'application sur un simple clic
                Log.w(TAG, "l'ouverture précédente de la caméra ne s'est pas terminée");
                failed = true;
            } else {
                acquired = true;

                wanted = true;
                openPending.set(true);
                manager.openCamera(common.mCameraId, mStateCallback, common.mBackgroundHandler);
                // à partir d'ici le permis appartient au rappel d'ouverture, qui le rendra dans tous ses cas
                acquired = false;
            }
        } catch (CameraAccessException | SecurityException | IllegalArgumentException e) {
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

    public void closeCamera() {
        // une ouverture qui n'aboutirait qu'après cette fermeture referme aussitôt son appareil
        wanted = false;
        common.onSurfaceReady = null;
        boolean acquired = false;
        try {
            // appelé depuis le fil d'affichage : une attente sans limite le figerait si l'ouverture ne
            // se termine jamais. Au-delà du délai on referme quand même, sans le permis.
            acquired = mCameraOpenCloseLock.tryAcquire(2500, TimeUnit.MILLISECONDS);
            final CameraCaptureSession session = mCaptureSession;
            if (null != session) {
                session.close();
                mCaptureSession = null;
            }
            final CameraDevice device = common.mCameraDevice;
            if (null != device) {
                device.close();
                common.mCameraDevice = null;
            }
            if (surface != null) {
                surface.release();
                surface = null;
            }
            final ImageReader reader = mImageReader;
            if (null != reader) {
                reader.close();
                mImageReader = null;
            }

        } catch (InterruptedException e) {
            // on referme malgré tout : le drapeau est reposé pour l'appelant
            Thread.currentThread().interrupt();
        } finally {
            if (acquired) mCameraOpenCloseLock.release();
        }
    }

    /**
     * La vue n'a pas encore sa surface : l'aperçu démarrera quand elle arrivera. La première ouverture
     * peut aboutir avant elle, et {@code startPreviewCamera} déréférençait alors {@code null} sur le
     * fil de la caméra, ce qui arrêtait l'application.
     */
    private void waitForSurface() {
        common.onSurfaceReady = this::startPreviewCamera;
        // la surface a pu arriver entre la lecture et la pose du rappel
        final Handler handler = common.mBackgroundHandler;
        if (handler != null && common.textureView.isAvailable() && common.onSurfaceReady != null) {
            common.onSurfaceReady = null;
            handler.post(this::startPreviewCamera);
        }
    }

    private void startPreviewCamera() {
        final CameraDevice device = common.mCameraDevice;
        final ImageReader reader = mImageReader;
        final Size previewSize = common.mPreviewSize;
        if (device == null || reader == null || previewSize == null) {
            // fermée entre-temps, ou mal préparée : il n'y a plus d'aperçu à démarrer
            return;
        }
        final SurfaceTexture texture = common.textureView.getSurfaceTexture();
        if (texture == null) {
            waitForSurface();
            return;
        }
        try {
            texture.setDefaultBufferSize(previewSize.getWidth(), previewSize.getHeight());

            // This is the output Surface we need to start preview.
            surface = new Surface(texture);

            // We set up a CaptureRequest.Builder with the output Surface.
            mPreviewRequestBuilder = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            mPreviewRequestBuilder.addTarget(surface);

            // Here, we create a CameraCaptureSession for camera preview.
            device.createCaptureSession(Arrays.asList(surface, reader.getSurface()),
                    new CameraCaptureSession.StateCallback() {

                        @Override
                        public void onConfigured(@NonNull CameraCaptureSession cameraCaptureSession) {
                            // The camera is already closed
                            if (null == common.mCameraDevice) {
                                cameraCaptureSession.close();
                                return;
                            }

                            // When the session is ready, we start displaying the preview.
                            mCaptureSession = cameraCaptureSession;
                            try {
                                mPreviewRequestBuilder.set(CaptureRequest.CONTROL_AF_MODE,
                                        CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
                                common.getAutoFlash(mPreviewRequestBuilder);

                                mPreviewRequest = mPreviewRequestBuilder.build();
                                mCaptureSession.setRepeatingRequest(mPreviewRequest,
                                        mCaptureCallback, common.mBackgroundHandler);
                            } catch (CameraAccessException | IllegalStateException e) {
                                // session fermée entre-temps : il n'y a plus d'aperçu à lancer
                                Log.w(TAG, "aperçu : " + e);
                            }
                        }

                        @Override
                        public void onConfigureFailed(
                                @NonNull CameraCaptureSession cameraCaptureSession) {
                            Log.w(TAG, "la session de capture n'a pas pu être configurée");
                            common.notifyLost();
                        }
                    }, common.mBackgroundHandler
            );
        } catch (CameraAccessException | IllegalStateException | IllegalArgumentException e) {
            Log.w(TAG, "démarrage de l'aperçu : " + e);
            common.notifyLost();
        }
    }

    /**
     * Initiate a still image capture.
     */
    public void takePicture() {
        // Tant que l'aperçu n'est pas prêt il n'y a ni session ni requête : lockFocus() levait alors une
        // exception, et son rattrapage fermait puis rouvrait toute la caméra.
        if (mCaptureSession == null || mPreviewRequestBuilder == null) return;

        // la mise au point ne se verrouille que sur un objectif qui sait la faire
        if (common.mAutoFocusSupported) {
            lockFocus();
        } else {
            captureStillPicture();
        }
    }

    private void lockFocus() {
        try {
            // This is how to tell the camera to lock focus.
            mPreviewRequestBuilder.set(CaptureRequest.CONTROL_AF_TRIGGER,
                    CameraMetadata.CONTROL_AF_TRIGGER_START);
            mState = STATE_WAITING_LOCK;
            mCaptureSession.capture(mPreviewRequestBuilder.build(), mCaptureCallback,
                    common.mBackgroundHandler);
        } catch (CameraAccessException | IllegalStateException | NullPointerException e) {
            reopenCamera();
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
            reopenCamera();
        }
    }

    private void reopenCamera() {
        closeCamera();
        openCamera();
    }

    private void runPrecaptureSequence() {
        try {
            // This is how to tell the camera to trigger.
            mPreviewRequestBuilder.set(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER,
                    CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER_START);
            // Tell #mCaptureCallback to wait for the precapture sequence to be set.
            mState = STATE_WAITING_PRECAPTURE;
            mCaptureSession.capture(mPreviewRequestBuilder.build(), mCaptureCallback, common.mBackgroundHandler);
        } catch (CameraAccessException | IllegalStateException | NullPointerException e) {
            // la session s'est fermée sous nos pieds : plus rien à attendre
            mState = STATE_PREVIEW;
            e.printStackTrace();
        }
    }

    private void captureStillPicture() {
        try {

            WindowManager windowManager =
                    (WindowManager) common.context.getSystemService(Context.WINDOW_SERVICE);
            final CameraDevice device = common.mCameraDevice;
            if (null == device || windowManager == null) {
                return;
            }
            final CameraCaptureSession session = mCaptureSession;
            final ImageReader imageReader = mImageReader;
            if (session == null || imageReader == null) {
                mState = STATE_PREVIEW;
                return;
            }
            final CaptureRequest.Builder captureBuilder =
                    device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            captureBuilder.addTarget(imageReader.getSurface());

            // Use the same AE and AF modes as the preview.
            captureBuilder.set(CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            common.getAutoFlash(captureBuilder);

            // Orientation
            int rotation = windowManager.getDefaultDisplay().getRotation();
            captureBuilder.set(CaptureRequest.JPEG_ORIENTATION, getOrientation(rotation));

            CameraCaptureSession.CaptureCallback CaptureCallback = new CameraCaptureSession.CaptureCallback() {

                @Override
                public void onCaptureCompleted(@NonNull CameraCaptureSession session,
                                               @NonNull CaptureRequest request,
                                               @NonNull TotalCaptureResult result) {
                    unlockFocus();
                }
            };
            session.stopRepeating();
            session.capture(captureBuilder.build(), CaptureCallback, null);

        } catch (CameraAccessException | IllegalStateException e) {
            mState = STATE_PREVIEW;
            e.printStackTrace();
        }
    }

    private int getOrientation(int rotation) {
        return (ORIENTATIONS.get(rotation) + mSensorOrientation + 270) % 360;
    }

    private void unlockFocus() {
        try {
            mPreviewRequestBuilder.set(CaptureRequest.CONTROL_AF_TRIGGER,
                    CameraMetadata.CONTROL_AF_TRIGGER_CANCEL);
            common.getAutoFlash(mPreviewRequestBuilder);
            mCaptureSession.capture(mPreviewRequestBuilder.build(), mCaptureCallback, common.mBackgroundHandler);
            mState = STATE_PREVIEW;
            mCaptureSession.setRepeatingRequest(mPreviewRequest, mCaptureCallback,
                    common.mBackgroundHandler);
        } catch (CameraAccessException | IllegalStateException | NullPointerException e) {
            // caméra fermée pendant la prise de vue : il n'y a plus d'aperçu à relancer
            mState = STATE_PREVIEW;
            e.printStackTrace();
        }
    }

    public interface CameraResult {
        /**
         * Byte camera.
         *
         * @param bytes the bytes
         */
        void byteCamera(byte[] bytes);
    }

    private static class ImageSaver implements Runnable {

        /**
         * The JPEG image
         */
        private final Image mImage;
        private final CameraResult result;

        /**
         * The file we save the image into.
         */

        ImageSaver(Image image, CameraResult result) {
            mImage = image;
            this.result = result;
        }

        @Override
        public void run() {
            if (mImage == null) return;

            byte[] bytes = null;
            try {
                final Image.Plane[] planes = mImage.getPlanes();
                if (planes != null && planes.length > 0) {
                    final ByteBuffer buffer = planes[0].getBuffer();
                    bytes = new byte[buffer.remaining()];
                    buffer.get(bytes);
                }
            } finally {
                // l'image doit toujours repartir au lecteur, sans quoi il se bloque une fois plein
                mImage.close();
            }
            if (bytes != null && result != null) result.byteCamera(bytes);
        }
    }




    private final CameraCaptureSession.CaptureCallback mCaptureCallback
            = new CameraCaptureSession.CaptureCallback() {

        private void process(@NonNull CaptureResult result) {
            switch (mState) {
                case STATE_PREVIEW -> {
                    break;
                }
                case STATE_WAITING_LOCK -> {
                    Integer afState = result.get(CaptureResult.CONTROL_AF_STATE);
                    if (afState == null) {
                        // pas d'état de mise au point (objectif à focale fixe) : on photographie. L'état
                        // doit avancer dans tous les cas — il ne le faisait que pour l'une des deux caméras,
                        // et chaque rappel suivant déclenchait alors une photo de plus.
                        mState = STATE_PICTURE_TAKEN;
                        captureStillPicture();

                    } else if (CaptureResult.CONTROL_AF_STATE_FOCUSED_LOCKED == afState ||
                            CaptureResult.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED == afState) {
                        // CONTROL_AE_STATE can be null on some devices
                        Integer aeState = result.get(CaptureResult.CONTROL_AE_STATE);
                        if (aeState == null ||
                                aeState == CaptureResult.CONTROL_AE_STATE_CONVERGED) {
                            mState = STATE_PICTURE_TAKEN;
                            captureStillPicture();
                        } else {
                            runPrecaptureSequence();
                        }
                    }
                }
                case STATE_WAITING_PRECAPTURE -> {
                    // CONTROL_AE_STATE can be null on some devices
                    Integer aeState = result.get(CaptureResult.CONTROL_AE_STATE);
                    if (aeState == null ||
                            aeState == CaptureResult.CONTROL_AE_STATE_PRECAPTURE ||
                            aeState == CaptureRequest.CONTROL_AE_STATE_FLASH_REQUIRED) {
                        mState = STATE_WAITING_NON_PRECAPTURE;
                    }
                }
                case STATE_WAITING_NON_PRECAPTURE -> {
                    // CONTROL_AE_STATE can be null on some devices
                    Integer aeState = result.get(CaptureResult.CONTROL_AE_STATE);
                    if (aeState == null || aeState != CaptureResult.CONTROL_AE_STATE_PRECAPTURE) {
                        mState = STATE_PICTURE_TAKEN;
                        captureStillPicture();
                    }
                }
            }
        }

        @Override
        public void onCaptureProgressed(@NonNull CameraCaptureSession session,
                                        @NonNull CaptureRequest request,
                                        @NonNull CaptureResult partialResult) {
            process(partialResult);
        }

        @Override
        public void onCaptureCompleted(@NonNull CameraCaptureSession session,
                                       @NonNull CaptureRequest request,
                                       @NonNull TotalCaptureResult result) {
            process(result);
        }

    };
}

