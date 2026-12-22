package com.project_t48.t8.camera;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.KeyguardManager;
import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.os.PowerManager;
import android.util.Log;
import android.view.View;
import android.view.ViewTreeObserver;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.CameraState;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.core.UseCase;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.FallbackStrategy;
import androidx.camera.video.FileOutputOptions;
import androidx.camera.video.PendingRecording;
import androidx.camera.video.Quality;
import androidx.camera.video.QualitySelector;
import androidx.camera.video.Recorder;
import androidx.camera.video.Recording;
import androidx.camera.video.VideoCapture;
import androidx.camera.video.VideoRecordEvent;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewTreeLifecycleOwner;

import com.google.common.util.concurrent.ListenableFuture;
import com.project_t48.t8.enumClass.enumFlashCamera;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumLength;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * The built-in camera (preview, photo, video), on CameraX.
 *
 * <p>It replaces the three classes hand-written on Camera2 (cameraPartCommon, cameraPartPhoto, cameraPartVideo):
 * opening semaphores, camera thread, preview matrix, focus and exposure sequence, stream sizes and recorder
 * orientation are now CameraX's business, which also follows the screen's life cycle (camera given back on stop,
 * taken again on return).
 *
 * <p>Everything happens on the display thread: CameraX only makes non-blocking calls there, and its callbacks are
 * received there.
 *
 * <p>What carries the camera (beta171, HiF BUGS-2026-12-01.md §2): the lifecycle of the screen around the preview (a
 * fragment, an activity) when there is one; otherwise, in the bubble (an overlay window of a service, the only place
 * where the chat lives), a lifecycle of its own ({@link PanelLifecycle}) that runs while the preview is on the
 * screen, with the bubble's service holding the foreground type « camera » meanwhile ({@link CameraForeground}).
 * Every error of the chain is named by a {@link CameraFault}, written in Logcat (tag {@link CameraFault#TAG}) and
 * handed to the panel, which tells the user why the camera is missing.
 */
public final class CameraCapture {

    private static final String TAG = CameraFault.TAG;

    /**
     * What the screen receives from the camera.
     */
    public interface Result {
        /**
         * A photo, as JPEG; its orientation is in the EXIF.
         */
        void byteCamera(@NonNull byte[] bytes);

        /**
         * A finished video, in the private captures folder.
         */
        void FileVideo(@NonNull File file);

        /**
         * The photo could not be taken (camera busy, capture interrupted): the press did nothing visible.
         */
        default void pictureFailed() {
        }
    }

    /** What the panel does when the camera is missing or stops. */
    public interface FaultListener {
        /**
         * @param fault  why, with the message for the user ({@link CameraFault#message()}, 0 when there is none)
         * @param closed true when the camera closed: the panel has to go; false when it comes back by itself
         */
        void onFault(@NonNull CameraFault fault, boolean closed);
    }

    private final Context context;
    private final PreviewView previewView;
    private final Result result;
    private final Executor mainExecutor;

    /** What the panel does when the camera is missing or stops. */
    @Nullable
    private FaultListener onFault = null;

    @Nullable
    private ProcessCameraProvider provider = null;
    @Nullable
    private Camera camera = null;
    @Nullable
    private ImageCapture imageCapture = null;
    @Nullable
    private VideoCapture<Recorder> videoCapture = null;
    @Nullable
    private Recording recording = null;
    @Nullable
    private File recordingFile = null;
    /**
     * Callback of a recording start that has not answered yet.
     */
    @Nullable
    private Consumer<Boolean> pendingStart = null;
    /**
     * True if the current recording must be thrown away when it ends (camera closed in the middle of recording).
     */
    private boolean discardRecording = false;

    private boolean frontFacing = true;
    private boolean videoMode = false;
    @NonNull
    private enumFlashCamera flash = enumFlashCamera.auto;
    /**
     * True from the requested opening until the closing: a provider that only arrives after the closing opens nothing
     * any more.
     */
    private boolean wanted = false;

    /** The camera's own lifecycle where no screen carries it (the bubble); null otherwise and once closed. */
    @Nullable
    private PanelLifecycle panel = null;
    /** True while the bubble's service holds the foreground type « camera » for this camera. */
    private boolean foregroundHeld = false;
    /** True once the service was asked for the type and refused it, for this opening. */
    private boolean foregroundRefused = false;
    /** The faults that come back by themselves, told once each until the camera opens again. */
    private final Set<CameraFault> told = EnumSet.noneOf(CameraFault.class);
    /** The last state of the camera written in Logcat. */
    @Nullable
    private CameraState.Type lastState = null;

    private final Observer<CameraState> stateObserver = this::onCameraState;

    private final Observer<PreviewView.StreamState> streamObserver = stream ->
            Log.i(TAG, stream == PreviewView.StreamState.STREAMING
                    ? "aperçu : les images arrivent" : "aperçu : en attente d'images");

    /** Follows the place of the preview on the screen while the bubble's camera is open. */
    private final ViewTreeObserver.OnGlobalLayoutListener layoutWatch = this::followScreen;
    @Nullable
    private ViewTreeObserver watchedTree = null;
    /** Follows the screen going off and on while the bubble's camera is open. */
    @Nullable
    private BroadcastReceiver screenWatch = null;
    private final Rect visibleArea = new Rect();

    public CameraCapture(@NonNull Context context, @NonNull PreviewView previewView, @NonNull Result result) {
        this.context = context;
        this.previewView = previewView;
        this.result = result;
        this.mainExecutor = ContextCompat.getMainExecutor(context);
        // the preview is animated with its panel (circular reveal, transparency): a TextureView follows these
        // effects, a SurfaceView does not
        previewView.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);
        previewView.setScaleType(PreviewView.ScaleType.FILL_CENTER);
    }

    /**
     * Sets what the panel does when the camera is missing or stops: the fault says why, and whether the camera closed.
     */
    public void setOnFault(@Nullable FaultListener onFault) {
        this.onFault = onFault;
    }

    /**
     * Opens the camera, for photo or video. The CameraX provider arrives asynchronously; a camera already open simply
     * switches to the requested mode.
     */
    @MainThread
    public void open(boolean video) {
        // during a recording, changing mode bound the camera again: the video stopped dead and left as a finished
        // video, while the screen still believed it was recording
        if (recording != null || pendingStart != null) {
            Log.i(TAG, "changement de mode ignoré : un enregistrement est en cours");
            return;
        }
        videoMode = video;
        wanted = true;
        Log.i(TAG, "ouverture demandée : " + (video ? "vidéo" : "photo") + ", caméra "
                + (frontFacing ? "frontale" : "dorsale"));
        final CameraFault before = deviceFault();
        if (before != null) {
            report(before, true, null, null);
            return;
        }
        final ProcessCameraProvider ready = provider;
        if (ready != null) {
            bind(ready);
            return;
        }
        final ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(context);
        future.addListener(() -> {
            try {
                provider = future.get();
            } catch (ExecutionException | InterruptedException e) {
                if (e instanceof InterruptedException) Thread.currentThread().interrupt();
                final Throwable cause = e instanceof ExecutionException && e.getCause() != null ? e.getCause() : e;
                final CameraFault fault = CameraFault.refine(CameraFault.ofProvider(cause), policyDisabled(), false, false);
                report(fault, true, "fournisseur de CameraX : " + chain(cause), cause);
                return;
            }
            Log.i(TAG, "fournisseur de CameraX prêt : " + cameraCount(provider) + " caméra(s)");
            if (wanted) bind(provider);
        }, mainExecutor);
    }

    /**
     * Closes the camera. A video in progress is stopped and thrown away: it would be truncated.
     */
    @MainThread
    public void close() {
        final boolean wasWanted = wanted;
        wanted = false;
        stopRecording(true);
        unbind();
        stopWatching();
        final PanelLifecycle own = panel;
        panel = null;
        if (own != null) own.destroy();
        releaseForeground();
        foregroundRefused = false;
        told.clear();
        lastState = null;
        if (wasWanted) Log.i(TAG, "caméra fermée");
    }

    /**
     * Switches camera.
     *
     * @param face true if the screen shows the front camera, which is then replaced by the back one; false for the
     *         reverse
     * @return false if the device has no camera on the other side; nothing has changed
     */
    @MainThread
    public boolean setCameraBack(boolean face) {
        final boolean next = !face;
        final ProcessCameraProvider ready = provider;
        if (ready != null && !hasCamera(ready, selector(next))) {
            Log.i(TAG, "changement de caméra refusé : aucune caméra " + (next ? "frontale" : "dorsale"));
            return false;
        }
        frontFacing = next;
        // during a recording, the new camera waits for the end of the video
        if (wanted && ready != null && recording == null) bind(ready);
        return true;
    }

    /**
     * The flash mode: for photo, that of the shot; for video, « on » lights the torch.
     */
    @MainThread
    public void setFlash(@NonNull enumFlashCamera flash) {
        this.flash = flash;
        applyFlash();
    }

    /**
     * Takes a photo; it arrives through {@link Result#byteCamera(byte[])}.
     */
    @MainThread
    public void takePicture() {
        final ImageCapture capture = imageCapture;
        if (capture == null || camera == null) {
            Log.w(TAG, "photo demandée sans caméra liée (" + (wanted ? "ouverture en cours" : "caméra fermée") + ")");
            return;
        }

        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final ImageCapture.Metadata metadata = new ImageCapture.Metadata();
        // the front photo is kept as the camera sees it, as before
        metadata.setReversedHorizontal(false);
        final ImageCapture.OutputFileOptions options =
                new ImageCapture.OutputFileOptions.Builder(out).setMetadata(metadata).build();
        capture.takePicture(options, mainExecutor, new ImageCapture.OnImageSavedCallback() {
            @Override
            public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                final byte[] bytes = out.toByteArray();
                if (bytes.length > 0) result.byteCamera(bytes);
                else Log.w(TAG, "photo vide rendue par la caméra");
            }

            @Override
            public void onError(@NonNull ImageCaptureException exception) {
                Log.w(TAG, "prise de vue : " + CameraFault.pictureError(exception.getImageCaptureError())
                        + " " + exception.getMessage(), exception.getCause());
                // a capture cancelled by the closing of the camera is not a failure to report
                if (wanted) result.pictureFailed();
            }
        });
    }

    /**
     * Starts the recording. The result arrives through {@code onStarted}, only once, on the display thread: true when
     * the recorder is really running, false if the start failed.
     */
    @SuppressLint("MissingPermission")
    @MainThread
    public void startRecordingVideo(@NonNull Consumer<Boolean> onStarted) {
        final VideoCapture<Recorder> capture = videoCapture;
        if (capture == null || camera == null || recording != null || pendingStart != null) {
            Log.w(TAG, "enregistrement refusé : " + (capture == null || camera == null
                    ? "aucune caméra vidéo liée" : "un enregistrement est déjà en cours"));
            onStarted.accept(false);
            return;
        }

        // the application's private folder: the video is not visible to any other application
        final File directory = fonctionUserPreferences.getCaptureDirectory();
        final File file = new File(directory, "T8_VID_" + fonctionIdUtil.generate(enumLength.idShort) + ".mp4");
        PendingRecording pending = capture.getOutput()
                .prepareRecording(context, new FileOutputOptions.Builder(file).build());
        // the microphone is asked for with the camera but stays optional: without it the video is silent
        final boolean audio = microphoneGranted();
        if (audio) pending = pending.withAudioEnabled();
        else Log.i(TAG, "enregistrement sans le son : autorisation RECORD_AUDIO absente");

        recordingFile = file;
        discardRecording = false;
        pendingStart = onStarted;
        try {
            recording = pending.start(mainExecutor, this::onRecordEvent);
        } catch (RuntimeException e) {
            // microphone held by a call, encoder busy
            Log.w(TAG, "démarrage de l'enregistrement : " + e, e);
            recording = null;
            recordingFile = null;
            pendingStart = null;
            delete(file);
            onStarted.accept(false);
        }
    }

    /**
     * Stops the recording; the video arrives through {@link Result#FileVideo(File)} once finalised.
     */
    @MainThread
    public void stopRecordingVideo() {
        stopRecording(false);
    }

    private void stopRecording(boolean discard) {
        final Recording current = recording;
        if (current == null) return;
        if (discard) discardRecording = true;
        current.stop();
    }

    private void onRecordEvent(@NonNull VideoRecordEvent event) {
        if (event instanceof VideoRecordEvent.Start) {
            Log.i(TAG, "enregistrement démarré");
            final Consumer<Boolean> start = pendingStart;
            pendingStart = null;
            if (start != null) start.accept(true);
        } else if (event instanceof VideoRecordEvent.Finalize finalize) {
            final File file = recordingFile;
            final boolean discard = discardRecording;
            recording = null;
            recordingFile = null;
            discardRecording = false;

            final Consumer<Boolean> start = pendingStart;
            pendingStart = null;
            if (start != null) {
                // finalised before having started: the start failed
                Log.w(TAG, "enregistrement finalisé avant d'avoir démarré : erreur " + finalize.getError(),
                        finalize.getCause());
                start.accept(false);
                delete(file);
                return;
            }

            // a video stopped by the closing of the source stays readable; the other errors leave an empty or
            // unreadable file
            final int error = finalize.getError();
            final boolean usable = error == VideoRecordEvent.Finalize.ERROR_NONE
                    || error == VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE;
            if (!usable) Log.w(TAG, "fin de l'enregistrement : erreur " + error, finalize.getCause());
            if (discard || !usable || file == null || !file.exists() || file.length() == 0) {
                delete(file);
            } else {
                result.FileVideo(file);
            }
        }
    }

    private void bind(@NonNull ProcessCameraProvider cameraProvider) {
        final LifecycleOwner lifecycleOwner = lifecycleOwner();
        if (lifecycleOwner == null) {
            report(CameraFault.NO_LIFECYCLE, true, null, null);
            return;
        }
        if (lifecycleOwner.getLifecycle().getCurrentState() == Lifecycle.State.DESTROYED) {
            report(CameraFault.SCREEN_GONE, true, null, null);
            return;
        }

        CameraSelector chosen = selector(frontFacing);
        if (!hasCamera(cameraProvider, chosen)) {
            // no camera on this side: the other side's, if there is one
            Log.i(TAG, "aucune caméra " + (frontFacing ? "frontale" : "dorsale") + " : l'autre côté est essayé");
            frontFacing = !frontFacing;
            chosen = selector(frontFacing);
            if (!hasCamera(cameraProvider, chosen)) {
                report(CameraFault.NO_CAMERA, true, "ni frontale ni dorsale parmi "
                        + cameraCount(cameraProvider) + " caméra(s) annoncée(s)", null);
                return;
            }
        }

        unbind();

        final Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());
        final UseCase capture;
        if (videoMode) {
            final Recorder recorder = new Recorder.Builder()
                    .setQualitySelector(QualitySelector.from(Quality.HD,
                            FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)))
                    .build();
            videoCapture = VideoCapture.withOutput(recorder);
            capture = videoCapture;
        } else {
            imageCapture = new ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setFlashMode(photoFlashMode())
                    .build();
            capture = imageCapture;
        }

        try {
            camera = cameraProvider.bindToLifecycle(lifecycleOwner, chosen, preview, capture);
        } catch (IllegalArgumentException | IllegalStateException e) {
            imageCapture = null;
            videoCapture = null;
            report(CameraFault.BIND, true, e.toString(), e);
            return;
        }
        camera.getCameraInfo().getCameraState().observe(lifecycleOwner, stateObserver);
        previewView.getPreviewStreamState().observe(lifecycleOwner, streamObserver);
        applyFlash();
        Log.i(TAG, "caméra liée : " + (frontFacing ? "frontale" : "dorsale") + ", " + (videoMode ? "vidéo" : "photo")
                + ", portée par " + (panel != null ? "la bulle (cycle de vie propre)" : "l'écran")
                + (previewView.isHardwareAccelerated() ? "" : ", ATTENTION aperçu sans accélération matérielle"));
        if (panel != null) {
            watchScreen();
            followScreen();
        }
    }

    private void unbind() {
        final Camera current = camera;
        if (current != null) current.getCameraInfo().getCameraState().removeObserver(stateObserver);
        previewView.getPreviewStreamState().removeObserver(streamObserver);
        camera = null;
        final ProcessCameraProvider cameraProvider = provider;
        if (cameraProvider != null) cameraProvider.unbindAll();
        imageCapture = null;
        videoCapture = null;
    }

    /** A state of the camera: written in Logcat when it changes; an error becomes a fault. */
    private void onCameraState(@NonNull CameraState state) {
        final CameraState.Type type = state.getType();
        final CameraState.StateError error = state.getError();
        if (type != lastState || error != null) {
            Log.i(TAG, "état de la caméra : " + type + (error == null ? ""
                    : ", erreur " + error.getCode() + " (" + error.getType() + ")"));
        }
        lastState = type;
        // opened again: a fault that comes back by itself may be told again next time
        if (type == CameraState.Type.OPEN && error == null) told.clear();
        if (error == null) return;
        final boolean critical = error.getType() == CameraState.ErrorType.CRITICAL;
        final CameraFault fault = CameraFault.refine(CameraFault.ofState(error.getCode(), critical),
                policyDisabled(), panel != null, foregroundHeld);
        report(fault, critical || fault.closes(),
                fault == CameraFault.BACKGROUND && foregroundRefused ? "type camera refusé au service de la bulle" : null,
                error.getCause());
    }

    /**
     * A fault: written in Logcat with its cause; the camera closes when it cannot go on, and the panel is told (a fault
     * that comes back by itself only once until the camera opens again). Always posted, never run in place: the caller
     * is sometimes binding.
     */
    private void report(@NonNull CameraFault fault, boolean closes, @Nullable String detail, @Nullable Throwable cause) {
        Log.w(TAG, fault.describe(detail), cause);
        final FaultListener listener = onFault;
        if (closes) {
            final boolean notify = wanted;
            close();
            if (notify && listener != null) mainExecutor.execute(() -> listener.onFault(fault, true));
        } else if (wanted && told.add(fault) && listener != null) {
            mainExecutor.execute(() -> listener.onFault(fault, false));
        }
    }

    /** The faults known before CameraX is asked: the permission, a camera at all, the administrator. */
    @Nullable
    private CameraFault deviceFault() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            return CameraFault.PERMISSION;
        }
        if (!context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            return CameraFault.NO_CAMERA;
        }
        if (policyDisabled()) return CameraFault.POLICY;
        return null;
    }

    /** True when the device's administrator disabled the camera. */
    private boolean policyDisabled() {
        try {
            final DevicePolicyManager policy = context.getSystemService(DevicePolicyManager.class);
            return policy != null && policy.getCameraDisabled(null);
        } catch (RuntimeException e) {
            Log.w(TAG, "règle de l'administrateur illisible : " + e);
            return false;
        }
    }

    private boolean microphoneGranted() {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }

    // ------------------------------------------------------------------ the bubble: no screen carries the camera

    /**
     * Watches the place of the preview (the bubble folds, the panel hides) and the screen (off, on) while the bubble's
     * camera is open; {@link #stopWatching()} removes both.
     */
    private void watchScreen() {
        final ViewTreeObserver tree = previewView.getViewTreeObserver();
        if (watchedTree != tree) {
            removeLayoutWatch();
            if (tree.isAlive()) {
                tree.addOnGlobalLayoutListener(layoutWatch);
                watchedTree = tree;
            }
        }
        if (screenWatch == null) {
            final BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context ignored, Intent intent) {
                    final String action = intent.getAction();
                    Log.i(TAG, Intent.ACTION_SCREEN_OFF.equals(action) ? "écran éteint"
                            : Intent.ACTION_USER_PRESENT.equals(action) ? "écran déverrouillé" : "écran allumé");
                    followScreen();
                }
            };
            final IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_OFF);
            filter.addAction(Intent.ACTION_SCREEN_ON);
            // an overlay does not show over the lock screen: the camera waits for the unlock
            filter.addAction(Intent.ACTION_USER_PRESENT);
            try {
                // the system's broadcasts reach a receiver that is not exported
                ContextCompat.registerReceiver(context.getApplicationContext(), receiver, filter,
                        ContextCompat.RECEIVER_NOT_EXPORTED);
                screenWatch = receiver;
            } catch (RuntimeException e) {
                Log.w(TAG, "écran non suivi : " + e);
            }
        }
    }

    private void stopWatching() {
        removeLayoutWatch();
        final BroadcastReceiver receiver = screenWatch;
        screenWatch = null;
        if (receiver != null) {
            try {
                context.getApplicationContext().unregisterReceiver(receiver);
            } catch (IllegalArgumentException ignored) {
                // already gone
            }
        }
    }

    private void removeLayoutWatch() {
        final ViewTreeObserver tree = watchedTree;
        watchedTree = null;
        if (tree != null && tree.isAlive()) tree.removeOnGlobalLayoutListener(layoutWatch);
        // the preview's tree may have changed (attached since): its current one is cleaned too
        final ViewTreeObserver current = previewView.getViewTreeObserver();
        if (current != tree && current.isAlive()) current.removeOnGlobalLayoutListener(layoutWatch);
    }

    /**
     * The bubble's camera runs while its preview is on the screen ({@link PanelLifecycle#shouldRun}), and waits
     * otherwise; the bubble's service holds the type « camera » while it runs.
     */
    private void followScreen() {
        final PanelLifecycle own = panel;
        if (own == null || own.destroyed()) return;
        // the preview may have joined another window's tree since the last watch
        if (watchedTree != previewView.getViewTreeObserver()) watchScreen();
        final boolean attached = previewView.isAttachedToWindow();
        final boolean run = PanelLifecycle.shouldRun(wanted, attached, previewView.isShown(),
                attached && previewView.getGlobalVisibleRect(visibleArea) && !visibleArea.isEmpty(), interactive());
        if (run == own.running()) return;
        if (run) {
            holdForeground();
            own.run(true);
            Log.i(TAG, "aperçu à l'écran : la caméra de la bulle s'ouvre");
        } else {
            own.run(false);
            releaseForeground();
            Log.i(TAG, "aperçu caché (bulle repliée, panneau masqué, écran éteint ou verrouillé) : la caméra de la bulle attend");
        }
    }

    /** The screen is on and unlocked: the bubble, an overlay, never shows over the lock screen. */
    private boolean interactive() {
        final PowerManager power = context.getSystemService(PowerManager.class);
        if (power != null && !power.isInteractive()) return false;
        final KeyguardManager keyguard = context.getSystemService(KeyguardManager.class);
        return keyguard == null || !keyguard.isKeyguardLocked();
    }

    private void holdForeground() {
        if (foregroundHeld) return;
        foregroundHeld = CameraForeground.take(microphoneGranted());
        if (!foregroundHeld) {
            foregroundRefused = true;
            Log.w(TAG, "le service de la bulle ne tient pas la caméra : Android peut la refuser (T8 n'est pas à l'écran)");
        }
    }

    private void releaseForeground() {
        if (!foregroundHeld) return;
        foregroundHeld = false;
        CameraForeground.release();
    }

    // ------------------------------------------------------------------ helpers

    private void applyFlash() {
        final ImageCapture capture = imageCapture;
        if (capture != null) capture.setFlashMode(photoFlashMode());
        final Camera current = camera;
        if (current != null && current.getCameraInfo().hasFlashUnit()) {
            current.getCameraControl().enableTorch(videoMode && flash == enumFlashCamera.on);
        }
    }

    private int photoFlashMode() {
        return switch (flash) {
            case auto -> ImageCapture.FLASH_MODE_AUTO;
            case on -> ImageCapture.FLASH_MODE_ON;
            case off -> ImageCapture.FLASH_MODE_OFF;
        };
    }

    /**
     * What carries the camera: the screen around the preview (a fragment: its view goes before the activity), the
     * screen given as context, or, with neither (the bubble), the camera's own lifecycle, created for this opening.
     */
    @Nullable
    private LifecycleOwner lifecycleOwner() {
        final LifecycleOwner fromView = ViewTreeLifecycleOwner.get(previewView);
        if (fromView != null) return fromView;
        if (context instanceof LifecycleOwner screen) return screen;
        PanelLifecycle own = panel;
        if (own == null || own.destroyed()) {
            own = new PanelLifecycle();
            panel = own;
            Log.i(TAG, "aucun écran autour de l'aperçu (la bulle) : la caméra prend son propre cycle de vie");
        }
        return own;
    }

    private static int cameraCount(@Nullable ProcessCameraProvider cameraProvider) {
        if (cameraProvider == null) return 0;
        try {
            return cameraProvider.getAvailableCameraInfos().size();
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /** « InitializationException: … ← CameraUnavailableException: … », the causes of a failure in one line. */
    @NonNull
    private static String chain(@NonNull Throwable failure) {
        final StringBuilder line = new StringBuilder(failure.toString());
        Throwable current = failure.getCause();
        for (int depth = 0; current != null && depth < 6; depth++) {
            line.append(" ← ").append(current);
            current = current.getCause();
        }
        return line.toString();
    }

    @NonNull
    private static CameraSelector selector(boolean front) {
        return front ? CameraSelector.DEFAULT_FRONT_CAMERA : CameraSelector.DEFAULT_BACK_CAMERA;
    }

    private static boolean hasCamera(@NonNull ProcessCameraProvider cameraProvider, @NonNull CameraSelector selector) {
        try {
            return cameraProvider.hasCamera(selector);
        } catch (Exception e) {
            // CameraInfoUnavailableException
            Log.w(TAG, "caméra illisible : " + e);
            return false;
        }
    }

    private static void delete(@Nullable File file) {
        if (file != null && file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }
}
