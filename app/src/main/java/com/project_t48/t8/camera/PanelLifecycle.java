package com.project_t48.t8.camera;

import androidx.annotation.NonNull;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LifecycleRegistry;

/**
 * The lifecycle of a camera panel that no screen carries: the camera of the bubble (an overlay window of a service).
 *
 * <p>CameraX opens a camera only for a lifecycle at least STARTED. A fragment or an activity gives theirs; the bubble
 * has none, and until beta171 its camera never opened (« Caméra indisponible » at each opening, HiF
 * BUGS-2026-12-01.md §2). This one is STARTED (RESUMED) while the preview is really on the screen, CREATED otherwise
 * (the bubble folded, the screen off or locked), as an activity is started while it shows; it is destroyed when the panel
 * closes, and each opening takes a new one. On the main thread, as CameraX's calls.
 */
final class PanelLifecycle implements LifecycleOwner {

    private final LifecycleRegistry registry = new LifecycleRegistry(this);

    PanelLifecycle() {
        registry.setCurrentState(Lifecycle.State.CREATED);
    }

    @NonNull
    @Override
    public Lifecycle getLifecycle() {
        return registry;
    }

    /** True while the camera may run. */
    boolean running() {
        return registry.getCurrentState().isAtLeast(Lifecycle.State.STARTED);
    }

    /** The camera runs (the preview shows) or waits (the preview is hidden); nothing once destroyed. */
    void run(boolean run) {
        if (destroyed()) return;
        registry.setCurrentState(run ? Lifecycle.State.RESUMED : Lifecycle.State.CREATED);
    }

    /** The panel closed: CameraX forgets this lifecycle. */
    void destroy() {
        if (!destroyed()) registry.setCurrentState(Lifecycle.State.DESTROYED);
    }

    boolean destroyed() {
        return registry.getCurrentState() == Lifecycle.State.DESTROYED;
    }

    /**
     * The rule of the bubble's camera: it runs only while the panel is open and its preview really on the screen.
     *
     * @param wanted      the panel is open (the camera was asked for and not closed)
     * @param attached    the preview is in a window
     * @param shown       the preview and all its parents are visible
     * @param hasArea     the preview has an area on the screen (the folded bubble shrinks it to nothing)
     * @param interactive the screen is on and unlocked (an overlay never shows over the lock screen)
     */
    static boolean shouldRun(boolean wanted, boolean attached, boolean shown, boolean hasArea, boolean interactive) {
        return wanted && attached && shown && hasArea && interactive;
    }
}
