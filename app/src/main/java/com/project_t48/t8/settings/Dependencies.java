package com.project_t48.t8.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The libraries T8 carries, for the screen « Dépendances de T8 » of the settings (owner, 2026-12-06: the dependencies
 * with their version, their copyright when there is one, and a short description, in cards that unfold).
 *
 * <p>The versions are never written here: Gradle gives them ({@code BuildConfig.DEPENDENCY_VERSIONS}, built from the
 * same variables as the dependencies of {@code app/build.gradle}), so the screen always says what the build used. Only
 * what goes into the application is listed; the libraries of the tests are not. Pure: tested on the JVM.
 *
 * @see activityDependencies
 */
public final class Dependencies {

    /** Logcat tag of the screen. */
    static final String TAG = "T8Dependencies";

    /** Who wrote a library of Project-T48 (no other notice is published for them). */
    static final String PROJECT_T48 = "© Project-T48";
    static final String AOSP = "© The Android Open Source Project";
    static final String APACHE = "Apache License 2.0";

    /**
     * One library.
     *
     * @param key         its key in {@code BuildConfig.DEPENDENCY_VERSIONS}
     * @param name        its name
     * @param coordinates its Maven coordinates, without the version (several artefacts: the first one, « … »)
     * @param copyright   its copyright notice, or {@code null} when none is published
     * @param licence     its licence, or {@code null} when none is published
     * @param description what it does in T8 (a text of the screen)
     */
    public record Dependency(@NonNull String key, @NonNull String name, @NonNull String coordinates,
                             @Nullable String copyright, @Nullable String licence,
                             @StringRes int description) {
    }

    /** One library and the version the build used ({@code null}: the build did not say it). */
    public record Shown(@NonNull Dependency dependency, @Nullable String version) {
    }

    /** Every library of the application, the ones of Project-T48 first. */
    public static final List<Dependency> ALL = List.of(
            new Dependency("t7", "T7", "com.projectt48:T7", PROJECT_T48, null, R.string.dependency_t7),
            new Dependency("t6", "T6", "com.projectt48:T6", PROJECT_T48, null, R.string.dependency_t6),
            new Dependency("globalModel", "globalModel", "com.projectt48:globalModel", PROJECT_T48, null,
                    R.string.dependency_global_model),
            new Dependency("vector", "globalEncrypt-vector", "com.projectt48:globalEncrypt-vector", PROJECT_T48, null,
                    R.string.dependency_vector),
            new Dependency("encryptCore", "globalEncrypt-core", "com.projectt48:globalEncrypt-core", PROJECT_T48, null,
                    R.string.dependency_encrypt_core),
            new Dependency("okhttp", "OkHttp", "com.squareup.okhttp3:okhttp", "© Square, Inc.", APACHE,
                    R.string.dependency_okhttp),
            new Dependency("webrtc", "WebRTC Android (Stream)", "io.getstream:stream-webrtc-android",
                    "© Stream.io Inc. ; WebRTC © The WebRTC project authors", APACHE + " ; WebRTC : BSD 3-Clause",
                    R.string.dependency_webrtc),
            new Dependency("appcompat", "AndroidX AppCompat", "androidx.appcompat:appcompat", AOSP, APACHE,
                    R.string.dependency_appcompat),
            new Dependency("material", "Material Components for Android", "com.google.android.material:material",
                    "© Google LLC", APACHE, R.string.dependency_material),
            new Dependency("constraintlayout", "AndroidX ConstraintLayout",
                    "androidx.constraintlayout:constraintlayout", AOSP, APACHE, R.string.dependency_constraintlayout),
            new Dependency("recyclerview", "AndroidX RecyclerView", "androidx.recyclerview:recyclerview", AOSP, APACHE,
                    R.string.dependency_recyclerview),
            new Dependency("viewpager2", "AndroidX ViewPager2", "androidx.viewpager2:viewpager2", AOSP, APACHE,
                    R.string.dependency_viewpager2),
            new Dependency("cardview", "AndroidX CardView", "androidx.cardview:cardview", AOSP, APACHE,
                    R.string.dependency_cardview),
            new Dependency("swiperefreshlayout", "AndroidX SwipeRefreshLayout",
                    "androidx.swiperefreshlayout:swiperefreshlayout", AOSP, APACHE,
                    R.string.dependency_swiperefreshlayout),
            new Dependency("preference", "AndroidX Preference", "androidx.preference:preference", AOSP, APACHE,
                    R.string.dependency_preference),
            new Dependency("lifecycle", "AndroidX Lifecycle", "androidx.lifecycle:lifecycle-viewmodel", AOSP, APACHE,
                    R.string.dependency_lifecycle),
            new Dependency("work", "AndroidX WorkManager", "androidx.work:work-runtime", AOSP, APACHE,
                    R.string.dependency_work),
            new Dependency("exifinterface", "AndroidX ExifInterface", "androidx.exifinterface:exifinterface", AOSP,
                    APACHE, R.string.dependency_exifinterface),
            new Dependency("glide", "Glide", "com.github.bumptech.glide:glide, …", "© Google, Inc.",
                    "BSD, en partie MIT et Apache License 2.0", R.string.dependency_glide),
            new Dependency("media3", "AndroidX Media3", "androidx.media3:media3-exoplayer, …", AOSP, APACHE,
                    R.string.dependency_media3),
            new Dependency("camerax", "AndroidX CameraX", "androidx.camera:camera-camera2, …", AOSP, APACHE,
                    R.string.dependency_camerax),
            new Dependency("maplibre", "MapLibre Native Android", "org.maplibre.gl:android-sdk",
                    "© MapLibre contributors", "BSD 2-Clause", R.string.dependency_maplibre),
            new Dependency("zxing", "ZXing", "com.google.zxing:core", "© ZXing authors", APACHE,
                    R.string.dependency_zxing));

    private Dependencies() {
    }

    /** The versions Gradle wrote ({@code key=version;key=version…}); a malformed piece is skipped. */
    @NonNull
    static Map<String, String> versions(@Nullable String written) {
        final Map<String, String> versions = new LinkedHashMap<>();
        if (written == null) return versions;
        for (String piece : written.split(";")) {
            final int equals = piece.indexOf('=');
            if (equals <= 0 || equals == piece.length() - 1) continue;
            versions.put(piece.substring(0, equals).trim(), piece.substring(equals + 1).trim());
        }
        return Collections.unmodifiableMap(versions);
    }

    /** Every library with the version the build used, in the order of {@link #ALL}. */
    @NonNull
    static List<Shown> shown(@Nullable String written) {
        final Map<String, String> versions = versions(written);
        return ALL.stream().map(dependency -> new Shown(dependency, versions.get(dependency.key()))).toList();
    }
}
