package com.project_t48.t8.design;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Matrix;
import android.graphics.Shader;

import androidx.annotation.ColorRes;
import androidx.annotation.DimenRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.ReadableText;
import com.project_t48.t8.fonction.fonctionUserPreferences;

/**
 * The v2 surfaces for one context (HiF INTERFACE-V2-PARTIES.md, part 1): its mode (dark or light, as its configuration
 * says: the user's choice for an activity, {@code NightMode.themed} for a service), its ambiance, and the glass
 * surfaces drawn with them. Every v2 view takes its glass here, never a colour of its own.
 */
public final class Look {

    /** The grain tile, built once for the process: the same on every surface. */
    @Nullable
    private static Bitmap grainTile;

    private final Context context;
    private final boolean dark;
    private final Ambiance.Tokens ambiance;

    private Look(@NonNull Context context) {
        this.context = context;
        this.dark = isDark(context);
        final int glass = ReadableText.over(color(R.color.v2_glass_strong), alphaOf(color(R.color.v2_glass_strong)),
                color(R.color.v2_backdrop));
        this.ambiance = Ambiance.derive(chosenAmbiance(color(R.color.v2_accent_default)), glass, dark);
    }

    /** The look of {@code context}, read now (a change of mode or of ambiance is read by the next window). */
    @NonNull
    public static Look of(@NonNull Context context) {
        return new Look(context);
    }

    /** True when the screens of this context are dark. */
    public static boolean isDark(@NonNull Context context) {
        return (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    /**
     * The colour the user chose for the ambiance. Until the settings offer the dark/light couple decided on 2026-11-30
     * (part 6), it is the accent colour of today, for both modes. Never chosen, it is the accent of the T9 design
     * system for this mode, as on the web (owner, 2026-11-30): cobalt in light, turquoise in dark.
     */
    private static int chosenAmbiance(int defaultOfMode) {
        final int chosen = fonctionUserPreferences.getChosenColorTheme();
        return chosen != 0 ? chosen : defaultOfMode;
    }

    public boolean dark() {
        return dark;
    }

    @NonNull
    public Ambiance.Tokens ambiance() {
        return ambiance;
    }

    public int color(@ColorRes int id) {
        return context.getColor(id);
    }

    private float px(@DimenRes int id) {
        return context.getResources().getDimension(id);
    }

    private static int alphaOf(int color) {
        return color >>> 24;
    }

    /**
     * The grain, as a repeated shader. One speck is about half a dp: the tile is drawn larger on dense screens, so the
     * grain looks the same on every device.
     */
    @NonNull
    public Shader grain() {
        final BitmapShader shader = new BitmapShader(tile(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        final float scale = Math.max(1f, context.getResources().getDisplayMetrics().density / 2f);
        final Matrix matrix = new Matrix();
        matrix.setScale(scale, scale);
        shader.setLocalMatrix(matrix);
        return shader;
    }

    @NonNull
    private static synchronized Bitmap tile() {
        if (grainTile == null) {
            grainTile = Bitmap.createBitmap(Grain.pixels(Grain.SIZE, Grain.SEED, Grain.MAX_ALPHA), Grain.SIZE,
                    Grain.SIZE, Bitmap.Config.ARGB_8888);
        }
        return grainTile;
    }

    /** A window or a panel: the strong glass, grained, its neutral hairline, the window radius. */
    @NonNull
    public GlassDrawable window() {
        return new GlassDrawable(color(R.color.v2_glass_strong), 0, grain(), color(R.color.v2_hairline),
                px(R.dimen.v2_hairline), px(R.dimen.v2_radius_window)).highlight(color(R.color.v2_highlight),
                px(R.dimen.v2_hairline));
    }

    /**
     * A short message or a state banner: the strong glass (it is read over anything), grained, its neutral hairline,
     * the card radius.
     */
    @NonNull
    public GlassDrawable notice() {
        return notice(false);
    }

    /** The same, bordered by the error colour when it tells an error. */
    @NonNull
    public GlassDrawable notice(boolean error) {
        final int stroke = error ? Ambiance.withAlpha(color(R.color.v2_error), Ambiance.HAIRLINE_ALPHA)
                : color(R.color.v2_hairline);
        return new GlassDrawable(color(R.color.v2_glass_strong), 0, grain(), stroke, px(R.dimen.v2_hairline),
                px(R.dimen.v2_radius_card)).highlight(color(R.color.v2_highlight), px(R.dimen.v2_hairline));
    }

    /** A card laid over a list: the translucent glass, grained, its neutral hairline. */
    @NonNull
    public GlassDrawable card(boolean selected) {
        return new GlassDrawable(color(R.color.v2_glass), selected ? ambiance.glassTint() : 0, grain(),
                selected ? ambiance.hairline() : color(R.color.v2_hairline), px(R.dimen.v2_hairline),
                px(R.dimen.v2_radius_card)).highlight(color(R.color.v2_highlight), px(R.dimen.v2_hairline));
    }

    /** A micro-card: a title pill, a label, an identifier. Dense, without grain (too small to show it). */
    @NonNull
    public GlassDrawable micro(boolean pill) {
        return new GlassDrawable(color(R.color.v2_micro), 0, null, color(R.color.v2_hairline), px(R.dimen.v2_hairline),
                px(pill ? R.dimen.v2_radius_pill : R.dimen.v2_radius_micro));
    }

    /**
     * The chosen one of a set of pills (the tabs of the entry, {@link PillTabs}): the strong glass touched by the
     * ambiance, bordered by it, round.
     */
    @NonNull
    public GlassDrawable chosenPill() {
        return new GlassDrawable(color(R.color.v2_glass_strong), ambiance.glassTint(), null, ambiance.hairline(),
                px(R.dimen.v2_hairline), px(R.dimen.v2_radius_pill));
    }

    /**
     * An action of a window, as a micro-card: the main one bordered and tinted by the ambiance, a destructive one
     * bordered by the error colour (its text is that colour too), the others neutral.
     */
    @NonNull
    public GlassDrawable action(@NonNull WaveWindow.Kind kind) {
        final int stroke = switch (kind) {
            case MAIN -> ambiance.hairline();
            case DESTRUCTIVE -> Ambiance.withAlpha(color(R.color.v2_error), Ambiance.HAIRLINE_ALPHA);
            default -> color(R.color.v2_hairline);
        };
        return new GlassDrawable(color(R.color.v2_micro), kind == WaveWindow.Kind.MAIN ? ambiance.glassTint() : 0, null,
                stroke, px(R.dimen.v2_hairline), px(R.dimen.v2_radius_micro));
    }

    /**
     * The veil laid over the frozen screen behind a window: the scrim, a touch of the ambiance, the grain. Alone (no
     * frozen screen), it is what the bubble has behind it over other applications (owner, BULLE-V2.md Q3).
     */
    @NonNull
    public GlassDrawable veil() {
        return new GlassDrawable(color(R.color.v2_scrim), ambiance.glassTint(), grain(), 0, 0f, 0f);
    }
}
