package com.project_t48.t8.bubble;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

/**
 * Where the user left the closed bubble (C5 of HiF BULLE-V2.md): its edge and its height as a share of the usable
 * area, so that it comes back there when the bubble is posed again and after a rotation. It always started at the top
 * left before.
 *
 * <p>A setting of this device, not of the account: a small file of its own, as the other screen preferences
 * ({@code activityPermission}, {@code InstanceContents}); nothing in the account Store changes.
 *
 * @param right    the bubble sits against the right edge
 * @param fraction its height between the top (0) and the bottom (1) of the usable area; negative when never placed
 */
public record BubblePosition(boolean right, float fraction) {

    /** Never placed by the user: left edge, at the height the bubble always started at. */
    public static final BubblePosition NONE = new BubblePosition(false, -1f);

    private static final String FILE = "t8_bubble";
    private static final String KEY_RIGHT = "right";
    private static final String KEY_FRACTION = "fraction";

    /** True when the user placed the bubble at least once. */
    public boolean known() {
        return fraction >= 0f && !Float.isNaN(fraction);
    }

    /** The position read back from stored values ({@code fraction} negative or invalid: never placed). */
    @NonNull
    static BubblePosition of(boolean right, float fraction) {
        if (Float.isNaN(fraction) || fraction < 0f) return NONE;
        return new BubblePosition(right, Math.min(1f, fraction));
    }

    @NonNull
    public static BubblePosition load(@NonNull Context context) {
        final SharedPreferences prefs = prefs(context);
        return of(prefs.getBoolean(KEY_RIGHT, false), prefs.getFloat(KEY_FRACTION, -1f));
    }

    public void save(@NonNull Context context) {
        prefs(context).edit().putBoolean(KEY_RIGHT, right).putFloat(KEY_FRACTION, fraction).apply();
    }

    @NonNull
    private static SharedPreferences prefs(@NonNull Context context) {
        return context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
}
