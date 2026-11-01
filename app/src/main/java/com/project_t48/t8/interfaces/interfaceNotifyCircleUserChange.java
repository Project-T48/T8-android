package com.project_t48.t8.interfaces;

/**
 * Tells a screen that the circles of the connected user changed. Called by
 * {@code CircleChangeWatcher} when the profile delivered by the stream has other circles than the one
 * known; it may come from any thread, the implementer moves to the display thread itself.
 */
public interface interfaceNotifyCircleUserChange {
    /**
     * The circles of the connected user changed.
     */
    void notifyCircleChange();
}
