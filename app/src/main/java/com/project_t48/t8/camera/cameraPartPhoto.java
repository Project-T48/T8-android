package com.project_t48.t8.camera;

import static android.view.Surface.ROTATION_0;
import static com.project_t48.t8.camera.cameraPartCommon.height;
import static com.project_t48.t8.camera.cameraPartCommon.width;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.ImageFormat;
import android.graphics.Point;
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
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionSnackBarService;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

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
    private static final int MAX_PREVIEW_WIDTH = 1920;
    private static final int MAX_PREVIEW_HEIGHT = 1080;
    @Nullable
    /**
     * Le destinataire de la photo.
     *
     * <p>Ce champ était statique : il retenait l'écran appelant pour la durée du processus, et deux
     * caméras ouvertes se le disputaient — la seconde écrasait le rappel de la première, qui
     * n'obtenait alors jamais sa photo.
     */
    private final CameraResult result;
    private static int displayRotation = ROTATION_0;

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
    private ImageReader mImageReader;
    private CaptureRequest.Builder mPreviewRequestBuilder;
    private CaptureRequest mPreviewRequest;
    private int mState = STATE_PREVIEW;
    private int mSensorOrientation;
    @Nullable
    private Surface surface;    private final CameraDevice.StateCallback mStateCallback = new CameraDevice.StateCallback() {

        @Override
        public void onOpened(@NonNull CameraDevice cameraDevice) {
            // This method is called when the camera is opened.  We start camera preview here.
            mCameraOpenCloseLock.release();
            common.mCameraDevice = cameraDevice;
            startPreviewCamera();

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
    public cameraPartPhoto(@NonNull cameraPartCommon common, CameraResult result) {
        this.common = common;

        width = common.textureView.getWidth();
        height = common.textureView.getHeight();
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

    private void showToast(@NonNull final String text) {
        fonctionCallHandlerSecure.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                fonctionSnackBarService.make(common.context, text, Toast.LENGTH_SHORT).show();
            }
        });

    }

    @SuppressWarnings("SuspiciousNameCombination")
    private void setUpCameraOutputs(int width, int height) {
        CameraManager manager = (CameraManager) common.context.getSystemService(Context.CAMERA_SERVICE);
        if (manager == null || common.mCameraId == null) return;
        try {
            CameraCharacteristics characteristics = manager.getCameraCharacteristics(common.mCameraId);

            // un lecteur resté ouvert par une ouverture précédente fuirait ses tampons
            if (mImageReader != null) {
                mImageReader.close();
                mImageReader = null;
            }

            Integer facing = characteristics.get(CameraCharacteristics.LENS_FACING);
            if (facing != null) {

                StreamConfigurationMap map = characteristics.get(
                        CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
                if (map != null) {

                    // For still image captures, we use the largest available size.
                    Size largest = Collections.max(
                            Arrays.asList(map.getOutputSizes(ImageFormat.JPEG)),
                            new CompareSizesByArea());
                    mImageReader = ImageReader.newInstance(largest.getWidth(), largest.getHeight(),
                            ImageFormat.JPEG, 20);
                    mImageReader.setOnImageAvailableListener(
                            mOnImageAvailableListener, common.mBackgroundHandler);

                    WindowManager windowManager =
                            (WindowManager) common.context.getSystemService(Context.WINDOW_SERVICE);
                    if (windowManager != null) {
                        displayRotation = windowManager.getDefaultDisplay().getRotation();
                    }
                    mSensorOrientation = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION);
                    boolean swappedDimensions = false;
                    switch (displayRotation) {
                        case ROTATION_0:
                        case Surface.ROTATION_180:
                            if (mSensorOrientation == 90 || mSensorOrientation == 270) {
                                swappedDimensions = true;
                            }
                            break;
                        case Surface.ROTATION_90:
                        case Surface.ROTATION_270:
                            if (mSensorOrientation == 0 || mSensorOrientation == 180) {
                                swappedDimensions = true;
                            }
                            break;
                        default:
                    }

                    Point displaySize = new Point();
                    if (windowManager != null) {
                        windowManager.getDefaultDisplay().getSize(displaySize);
                    }
                    int rotatedPreviewWidth = width;
                    int rotatedPreviewHeight = height;
                    int maxPreviewWidth = displaySize.x;
                    int maxPreviewHeight = displaySize.y;

                    if (swappedDimensions) {
                        rotatedPreviewWidth = height;
                        rotatedPreviewHeight = width;
                        maxPreviewWidth = displaySize.y;
                        maxPreviewHeight = displaySize.x;
                    }

                    if (maxPreviewWidth > MAX_PREVIEW_WIDTH) {
                        maxPreviewWidth = MAX_PREVIEW_WIDTH;
                    }

                    if (maxPreviewHeight > MAX_PREVIEW_HEIGHT) {
                        maxPreviewHeight = MAX_PREVIEW_HEIGHT;
                    }
                    common.mPreviewSize = chooseOptimalSize(map.getOutputSizes(SurfaceTexture.class));

                    int orientation = common.context.getResources().getConfiguration().orientation;
                    Boolean available = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                    common.mFlashSupported = available != null && available;
                    // une distance de mise au point minimale nulle désigne un objectif à focale fixe
                    Float minimumFocus = characteristics.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);
                    common.mAutoFocusSupported = minimumFocus != null && minimumFocus > 0;
                }
            }
        } catch (CameraAccessException | IllegalArgumentException e) {
            e.printStackTrace();
        } catch (NullPointerException ignored) {
        }
    }

    @SuppressLint("MissingPermission")
    public void openCamera() {
        if (!common.textureView.isAvailable()) {
            common.textureView.setSurfaceTextureListener(common.mSurfaceTextureListener);
        }
        // closeDevice() arrête le fil : sans lui les rappels tomberaient sur le fil d'affichage
        common.ensureBackgroundThread();
        if (!common.ensureCameraId()) return;
        setUpCameraOutputs(width, height);
        common.configureTransform(width, height);
        final CameraManager manager = (CameraManager) common.context.getSystemService(Context.CAMERA_SERVICE);
        if (manager == null) return;

        // même remarque que dans cameraPartVideo : un échec avant openCamera laissait le permis
        // pris, et la caméra hors service jusqu'au redémarrage de l'application
        boolean acquired = false;
        boolean opening = false;
        try {
            if (!mCameraOpenCloseLock.tryAcquire(2500, TimeUnit.MILLISECONDS)) {
                throw new RuntimeException("Time out waiting to lock camera opening.");
            }
            acquired = true;

            opening = true;
            manager.openCamera(common.mCameraId, mStateCallback, common.mBackgroundHandler);
        } catch (CameraAccessException | SecurityException | IllegalArgumentException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while trying to lock camera opening.", e);
        } finally {
            if (acquired && !opening) mCameraOpenCloseLock.release();
        }
    }

    public void closeCamera() {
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
            if (null != common.mCameraDevice) {
                common.mCameraDevice.close();
                common.mCameraDevice = null;
            }
            if (surface != null) {
                surface.release();
                surface = null;
            }
            if (null != mImageReader) {
                mImageReader.close();
                mImageReader = null;
            }

        } catch (InterruptedException e) {
            // on referme malgré tout : le drapeau est reposé pour l'appelant
            Thread.currentThread().interrupt();
        } finally {
            if (acquired) mCameraOpenCloseLock.release();
        }
    }

    private void startPreviewCamera() {
        try {
            SurfaceTexture texture = common.textureView.getSurfaceTexture();


            texture.setDefaultBufferSize(common.mPreviewSize.getWidth(), common.mPreviewSize.getHeight());

            // This is the output Surface we need to start preview.
            surface = new Surface(texture);

            // We set up a CaptureRequest.Builder with the output Surface.
            mPreviewRequestBuilder = common.mCameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            mPreviewRequestBuilder.addTarget(surface);

            // Here, we create a CameraCaptureSession for camera preview.
            common.mCameraDevice.createCaptureSession(Arrays.asList(surface, mImageReader.getSurface()),
                    new CameraCaptureSession.StateCallback() {

                        @Override
                        public void onConfigured(@NonNull CameraCaptureSession cameraCaptureSession) {
                            // The camera is already closed
                            if (null == common.mCameraDevice) {
                                Log.e("1e1", "onConfigured: ");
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
                            } catch (CameraAccessException e) {
                                e.printStackTrace();
                            }
                        }

                        @Override
                        public void onConfigureFailed(
                                @NonNull CameraCaptureSession cameraCaptureSession) {
                            showToast("Failed" + cameraCaptureSession);
                        }
                    }, null
            );
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    /**
     * Initiate a still image capture.
     */
    public void takePicture() {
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
            if (null == common.mCameraDevice || windowManager == null) {
                return;
            }
            final CameraCaptureSession session = mCaptureSession;
            final ImageReader imageReader = mImageReader;
            if (session == null || imageReader == null) {
                mState = STATE_PREVIEW;
                return;
            }
            final CaptureRequest.Builder captureBuilder =
                    common.mCameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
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

