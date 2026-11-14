package com.project_t48.t8.event;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.survey.SurveyViews;

import java.nio.ByteBuffer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Reads the presence QR the author shows (HiF APRES-TESTS.md §1): the back camera, frames read by ZXing, and the first
 * QR of an event goes back to the event screen. Nothing is recorded; the frames are dropped as they are read.
 */
public class activityScanPresence extends activityBase {

    /** What the QR said, in the result. */
    public static final String EXTRA_PAYLOAD = "payload";

    private final ExecutorService analyzer = Executors.newSingleThreadExecutor();
    private final AtomicBoolean found = new AtomicBoolean();
    private PreviewView preview;

    private final ActivityResultLauncher<String> cameraPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) start();
                else finish();
            });

    @NonNull
    public static Intent intent(@NonNull Context context) {
        return new Intent(context, activityScanPresence.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final FrameLayout root = new FrameLayout(this);
        preview = new PreviewView(this);
        root.addView(preview, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        final TextView help = SurveyViews.text(this, getString(R.string.event_scan_help));
        help.setBackgroundColor(0xCCFFFFFF);
        final int padding = SurveyViews.dp(this, 12);
        help.setPadding(padding, padding, padding, padding);
        root.addView(help, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));
        setContentView(root);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) start();
        else cameraPermission.launch(Manifest.permission.CAMERA);
    }

    private void start() {
        final ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            if (isFinishing() || isDestroyed()) return;
            try {
                final ProcessCameraProvider provider = future.get();
                final Preview shown = new Preview.Builder().build();
                shown.setSurfaceProvider(preview.getSurfaceProvider());
                final ImageAnalysis analysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();
                analysis.setAnalyzer(analyzer, this::analyze);
                provider.unbindAll();
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, shown, analysis);
            } catch (Exception cameraUnavailable) {
                finish();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void analyze(@NonNull ImageProxy image) {
        try {
            if (found.get()) return;
            final ImageProxy.PlaneProxy plane = image.getPlanes()[0];
            final ByteBuffer buffer = plane.getBuffer();
            final byte[] luminance = new byte[buffer.remaining()];
            buffer.get(luminance);
            final String text = PresenceQr.decode(luminance, plane.getRowStride(), image.getWidth(), image.getHeight());
            if (text != null && found.compareAndSet(false, true)) {
                runOnUiThread(() -> {
                    setResult(RESULT_OK, new Intent().putExtra(EXTRA_PAYLOAD, text));
                    finish();
                });
            }
        } finally {
            image.close();
        }
    }

    @Override
    protected void onDestroy() {
        analyzer.shutdownNow();
        super.onDestroy();
    }
}
