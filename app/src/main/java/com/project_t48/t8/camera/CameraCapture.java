package com.project_t48.t8.camera;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Log;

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
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * La caméra intégrée (aperçu, photo, vidéo), sur CameraX.
 *
 * <p>Elle remplace les trois classes écrites à la main sur Camera2 (cameraPartCommon, cameraPartPhoto,
 * cameraPartVideo) : sémaphores d'ouverture, fil de la caméra, matrice de l'aperçu, séquence de mise au
 * point et d'exposition, tailles de flux et orientation de l'enregistreur sont désormais l'affaire de
 * CameraX, qui suit aussi le cycle de vie de l'écran (caméra rendue à l'arrêt, reprise au retour).
 *
 * <p>Tout se fait sur le fil d'affichage : CameraX n'y fait que des appels non bloquants, et ses rappels
 * y sont reçus.
 */
public final class CameraCapture {

    private static final String TAG = "CameraCapture";

    /**
     * Ce que l'écran reçoit de la caméra.
     */
    public interface Result {
        /**
         * Une photo, en JPEG ; son orientation est dans l'EXIF.
         */
        void byteCamera(@NonNull byte[] bytes);

        /**
         * Une vidéo terminée, dans le dossier privé des captures.
         */
        void FileVideo(@NonNull File file);

        /**
         * La photo n'a pas pu être prise (caméra occupée, prise interrompue) : l'appui ne faisait rien de visible.
         */
        default void pictureFailed() {
        }
    }

    private final Context context;
    private final PreviewView previewView;
    private final Result result;
    private final Executor mainExecutor;

    /**
     * Ce qu'il y a à faire quand la caméra est perdue (prise par un autre programme, désactivée, aucune
     * caméra utilisable) : retirer l'aperçu de l'écran.
     */
    @Nullable
    private Runnable onLost = null;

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
     * Rappel d'un démarrage d'enregistrement qui n'a pas encore répondu.
     */
    @Nullable
    private Consumer<Boolean> pendingStart = null;
    /**
     * Vrai si l'enregistrement en cours doit être jeté à sa fin (caméra fermée en plein enregistrement).
     */
    private boolean discardRecording = false;

    private boolean frontFacing = true;
    private boolean videoMode = false;
    @NonNull
    private enumFlashCamera flash = enumFlashCamera.auto;
    /**
     * Vrai de l'ouverture demandée jusqu'à la fermeture : un fournisseur qui n'arrive qu'après la
     * fermeture n'ouvre plus rien.
     */
    private boolean wanted = false;

    private final Observer<CameraState> stateObserver = state -> {
        final CameraState.StateError error = state.getError();
        if (error == null) return;
        Log.w(TAG, "état de la caméra : " + state.getType() + ", erreur " + error.getCode());
        // une erreur récupérable (caméra prise un instant par un autre programme) se reprend seule
        if (error.getType() == CameraState.ErrorType.CRITICAL) lost();
    };

    public CameraCapture(@NonNull Context context, @NonNull PreviewView previewView, @NonNull Result result) {
        this.context = context;
        this.previewView = previewView;
        this.result = result;
        this.mainExecutor = ContextCompat.getMainExecutor(context);
        // l'aperçu s'anime avec son panneau (révélation circulaire, transparence) : une TextureView
        // suit ces effets, une SurfaceView non
        previewView.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);
        previewView.setScaleType(PreviewView.ScaleType.FILL_CENTER);
    }

    /**
     * Pose ce que l'écran fait quand la caméra est perdue ou ne peut pas s'ouvrir.
     */
    public void setOnLost(@Nullable Runnable onLost) {
        this.onLost = onLost;
    }

    /**
     * Ouvre la caméra, en photo ou en vidéo. Le fournisseur de CameraX arrive de façon asynchrone ; une
     * caméra déjà ouverte passe simplement dans le mode demandé.
     */
    @MainThread
    public void open(boolean video) {
        // pendant un enregistrement, changer de mode reliait la caméra : la vidéo s'arrêtait net et partait
        // comme une vidéo terminée, l'écran croyant encore enregistrer
        if (recording != null || pendingStart != null) return;
        videoMode = video;
        wanted = true;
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
                Log.w(TAG, "fournisseur de caméra : " + e);
                if (e instanceof InterruptedException) Thread.currentThread().interrupt();
                lost();
                return;
            }
            if (wanted) bind(provider);
        }, mainExecutor);
    }

    /**
     * Ferme la caméra. Une vidéo en cours est arrêtée et jetée : elle serait tronquée.
     */
    @MainThread
    public void close() {
        wanted = false;
        stopRecording(true);
        unbind();
    }

    /**
     * Change de caméra.
     *
     * @param face vrai si l'écran affiche la caméra frontale, qu'on remplace alors par la dorsale ;
     *             faux pour l'inverse
     * @return faux si l'appareil n'a pas de caméra de l'autre côté ; rien n'a changé
     */
    @MainThread
    public boolean setCameraBack(boolean face) {
        final boolean next = !face;
        final ProcessCameraProvider ready = provider;
        if (ready != null && !hasCamera(ready, selector(next))) return false;
        frontFacing = next;
        // pendant un enregistrement, la nouvelle caméra attend la fin de la vidéo
        if (wanted && ready != null && recording == null) bind(ready);
        return true;
    }

    /**
     * Le mode de flash : en photo, celui de la prise de vue ; en vidéo, « activé » allume la torche.
     */
    @MainThread
    public void setFlash(@NonNull enumFlashCamera flash) {
        this.flash = flash;
        applyFlash();
    }

    /**
     * Prend une photo ; elle arrive par {@link Result#byteCamera(byte[])}.
     */
    @MainThread
    public void takePicture() {
        final ImageCapture capture = imageCapture;
        if (capture == null || camera == null) return;

        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final ImageCapture.Metadata metadata = new ImageCapture.Metadata();
        // la photo frontale se garde telle que la caméra la voit, comme avant
        metadata.setReversedHorizontal(false);
        final ImageCapture.OutputFileOptions options =
                new ImageCapture.OutputFileOptions.Builder(out).setMetadata(metadata).build();
        capture.takePicture(options, mainExecutor, new ImageCapture.OnImageSavedCallback() {
            @Override
            public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                final byte[] bytes = out.toByteArray();
                if (bytes.length > 0) result.byteCamera(bytes);
            }

            @Override
            public void onError(@NonNull ImageCaptureException exception) {
                Log.w(TAG, "prise de vue : " + exception.getImageCaptureError() + " " + exception.getMessage());
                // une prise annulée par la fermeture de la caméra n'est pas un échec à dire
                if (wanted) result.pictureFailed();
            }
        });
    }

    /**
     * Démarre l'enregistrement. Le résultat arrive par {@code onStarted}, une seule fois, sur le fil
     * d'affichage : vrai quand l'enregistreur tourne vraiment, faux si le démarrage a échoué.
     */
    @SuppressLint("MissingPermission")
    @MainThread
    public void startRecordingVideo(@NonNull Consumer<Boolean> onStarted) {
        final VideoCapture<Recorder> capture = videoCapture;
        if (capture == null || camera == null || recording != null || pendingStart != null) {
            onStarted.accept(false);
            return;
        }

        // le dossier privé de l'application : la vidéo n'est visible d'aucune autre application
        final File directory = fonctionUserPreferences.getCaptureDirectory();
        final File file = new File(directory, "T8_VID_" + fonctionIdUtil.generate(enumLength.idShort) + ".mp4");
        PendingRecording pending = capture.getOutput()
                .prepareRecording(context, new FileOutputOptions.Builder(file).build());
        // le micro est demandé avec la caméra mais reste facultatif : sans lui la vidéo est muette
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            pending = pending.withAudioEnabled();
        }

        recordingFile = file;
        discardRecording = false;
        pendingStart = onStarted;
        try {
            recording = pending.start(mainExecutor, this::onRecordEvent);
        } catch (RuntimeException e) {
            // micro tenu par un appel, encodeur occupé
            Log.w(TAG, "démarrage de l'enregistrement : " + e);
            recording = null;
            recordingFile = null;
            pendingStart = null;
            delete(file);
            onStarted.accept(false);
        }
    }

    /**
     * Arrête l'enregistrement ; la vidéo arrive par {@link Result#FileVideo(File)} une fois finalisée.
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
                // finalisé avant d'avoir démarré : le démarrage a échoué
                start.accept(false);
                delete(file);
                return;
            }

            // une vidéo arrêtée par la fermeture de la source reste lisible ; les autres erreurs
            // laissent un fichier vide ou illisible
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
            Log.w(TAG, "aucun cycle de vie pour porter la caméra");
            lost();
            return;
        }

        CameraSelector chosen = selector(frontFacing);
        if (!hasCamera(cameraProvider, chosen)) {
            // pas de caméra de ce côté : celle de l'autre côté, s'il y en a une
            frontFacing = !frontFacing;
            chosen = selector(frontFacing);
            if (!hasCamera(cameraProvider, chosen)) {
                lost();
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
            Log.w(TAG, "ouverture de la caméra : " + e);
            imageCapture = null;
            videoCapture = null;
            lost();
            return;
        }
        camera.getCameraInfo().getCameraState().observe(lifecycleOwner, stateObserver);
        applyFlash();
    }

    private void unbind() {
        final Camera current = camera;
        if (current != null) current.getCameraInfo().getCameraState().removeObserver(stateObserver);
        camera = null;
        final ProcessCameraProvider cameraProvider = provider;
        if (cameraProvider != null) cameraProvider.unbindAll();
        imageCapture = null;
        videoCapture = null;
    }

    /**
     * La caméra est perdue : elle se ferme et l'écran, qui garderait sinon un aperçu figé, en est
     * prévenu. Toujours posté, jamais exécuté sur place : l'appelant est parfois en train de lier.
     */
    private void lost() {
        final boolean notify = wanted;
        close();
        final Runnable lost = onLost;
        if (notify && lost != null) mainExecutor.execute(lost);
    }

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

    @Nullable
    private LifecycleOwner lifecycleOwner() {
        // celui de la vue d'abord (un fragment : sa vue disparaît avant l'activité), puis l'écran
        final LifecycleOwner fromView = ViewTreeLifecycleOwner.get(previewView);
        if (fromView != null) return fromView;
        return context instanceof LifecycleOwner screen ? screen : null;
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
