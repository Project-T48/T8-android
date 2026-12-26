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
        final int[] grounds = Ambiance.grounds(color(R.color.v2_glass_strong), color(R.color.v2_glass),
                color(R.color.v2_backdrop), Math.round(255 * Backdrop.BLOB_OPACITY), color(R.color.v2_wave_blue),
                color(R.color.v2_wave_red), color(R.color.v2_violet), color(R.color.v2_wave_green));
        this.ambiance = Ambiance.derive(chosenAmbiance(dark, color(R.color.v2_accent_default)), grounds, dark);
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
     * The colour the user chose for the ambiance of this mode (part 6, the couple decided on 2026-11-30 and
     * 2026-12-01): see {@link AmbianceCouple#resolve}. Never chosen, it is the accent of the T9 design system for this
     * mode, as on the web (owner, 2026-11-30): cobalt in light, turquoise in dark.
     */
    private static int chosenAmbiance(boolean dark, int defaultOfMode) {
        return AmbianceCouple.resolve(fonctionUserPreferences.getAmbiance(dark),
                fonctionUserPreferences.getChosenColorTheme(), defaultOfMode);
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

    /**
     * The bubble of a message (part 5, owner 2026-12-01): the translucent glass, grained, with its neutral hairline for
     * a received one; touched by the ambiance ({@link Ambiance#bubbleTint}) and bordered by it for one's own.
     */
    @NonNull
    public GlassDrawable bubble(boolean mine) {
        return new GlassDrawable(color(R.color.v2_glass), mine ? Ambiance.bubbleTint(ambiance.accent(), dark) : 0,
                grain(), mine ? ambiance.hairline() : color(R.color.v2_hairline), px(R.dimen.v2_hairline),
                px(R.dimen.v2_radius_card)).highlight(color(R.color.v2_highlight), px(R.dimen.v2_hairline));
    }

    /**
     * The input capsule of a discussion (part 5, the « Input bar » of the boards): the strong glass, read over the
     * messages, grained, its neutral hairline, round.
     */
    @NonNull
    public GlassDrawable capsule() {
        return new GlassDrawable(color(R.color.v2_glass_strong), 0, grain(), color(R.color.v2_hairline),
                px(R.dimen.v2_hairline), px(R.dimen.v2_radius_pill)).highlight(color(R.color.v2_highlight),
                px(R.dimen.v2_hairline));
    }

    /**
     * The frame of a media (part 5, « un encadrement vitré propre » of the boards): the dense glass of a micro-card,
     * its neutral hairline, {@code radiusPx}; a chosen one (in the gallery) touched by the ambiance and bordered by it,
     * thicker, so the choice never rests on the colour alone (its badge changes too).
     */
    @NonNull
    public GlassDrawable frame(float radiusPx, boolean chosen) {
        return new GlassDrawable(color(R.color.v2_micro), chosen ? ambiance.glassTint() : 0, null,
                chosen ? ambiance.hairline() : color(R.color.v2_hairline),
                px(chosen ? R.dimen.v2_edge : R.dimen.v2_hairline), radiusPx);
    }

    /**
     * A control laid on the image of the camera (part 5, « Commandes en micro-cartes »): a round micro-card of dark
     * glass, the same in both modes (it is read on a photo, not on the page); the chosen pill of the mode touched by the
     * ambiance and bordered by it.
     */
    @NonNull
    public GlassDrawable overCamera(boolean chosen) {
        return new GlassDrawable(color(R.color.v2_camera_glass), chosen ? ambiance.glassTint() : 0, null,
                chosen ? ambiance.hairline() : color(R.color.v2_camera_line),
                px(chosen ? R.dimen.v2_edge : R.dimen.v2_hairline), px(R.dimen.v2_radius_pill));
    }

    /**
     * The head of the bubble (part 5, BULLE-V2 C1): the strong glass, grained, round, ringed by the ambiance (2 dp), as
     * it floats over any application.
     */
    @NonNull
    public GlassDrawable head() {
        return new GlassDrawable(color(R.color.v2_glass_strong), ambiance.glassTint(), grain(), ambiance.hairline(),
                px(R.dimen.v2_edge), px(R.dimen.v2_radius_pill));
    }

    /**
     * The head of the bubble without its ring (part 5, BULLE-V2 C6): its ring is then the dashed one of its state
     * ({@link #dashedRing}), connecting or cut.
     */
    @NonNull
    public GlassDrawable headBare() {
        return new GlassDrawable(color(R.color.v2_glass_strong), 0, grain(), 0, 0f, px(R.dimen.v2_radius_pill));
    }

    /**
     * A dashed ring of {@code color} (part 5, BULLE-V2 C6, G6), laid over the head of the bubble: the ambiance while the
     * connection comes (it turns), the error colour when the stream is cut. The dashes say it without the colour alone.
     */
    @NonNull
    public android.graphics.drawable.GradientDrawable dashedRing(@androidx.annotation.ColorInt int color) {
        final android.graphics.drawable.GradientDrawable ring = new android.graphics.drawable.GradientDrawable();
        ring.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        ring.setColor(android.graphics.Color.TRANSPARENT);
        final float dash = px(R.dimen.v2_space_s);
        ring.setStroke((int) Math.ceil(px(R.dimen.v2_edge)), color, dash, dash / 2f);
        return ring;
    }

    /**
     * The target that closes the bubble (part 5): a round micro-card bordered by the error colour, as a destructive
     * action, since dropping the bubble there leaves every group.
     */
    @NonNull
    public GlassDrawable closingTarget() {
        return new GlassDrawable(color(R.color.v2_glass_strong), 0, grain(),
                Ambiance.withAlpha(color(R.color.v2_error), Ambiance.HAIRLINE_ALPHA), px(R.dimen.v2_edge),
                px(R.dimen.v2_radius_pill));
    }

    /**
     * A control laid on the map (part 7, the zoom, the attributions and the label of a point of T9's map, map.css): the
     * strong glass, read over the tiles, grained, its neutral hairline, the micro radius.
     */
    @NonNull
    public GlassDrawable control() {
        return new GlassDrawable(color(R.color.v2_glass_strong), 0, grain(), color(R.color.v2_hairline),
                px(R.dimen.v2_hairline), px(R.dimen.v2_radius_micro)).highlight(color(R.color.v2_highlight),
                px(R.dimen.v2_hairline));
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
     * A label of a content, as a tag of a group (part 4, after the boards of 2026-11-30): a round micro-card touched by
     * the ambiance and bordered by it; its text stays opaque, the accent alone being only 3:1 on glass.
     */
    @NonNull
    public GlassDrawable chip() {
        return new GlassDrawable(color(R.color.v2_micro), ambiance.glassTint(), null, ambiance.hairline(),
                px(R.dimen.v2_hairline), px(R.dimen.v2_radius_pill));
    }

    /** {@code surface} answering the touch: a ripple of the ambiance over it, inside its shape. */
    @NonNull
    public android.graphics.drawable.RippleDrawable pressable(@NonNull android.graphics.drawable.Drawable surface) {
        return new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(
                Ambiance.withAlpha(ambiance.accent(), PRESS_ALPHA)), surface, null);
    }

    /** The alpha of the ripple of {@link #pressable}, as the cards of part 3. */
    private static final int PRESS_ALPHA = 0x40;

    /** Clips {@code view} (an avatar) to the circle its size draws, as on the boards of 2026-11-30. */
    /**
     * Clips {@code view} and all it draws (its background: the Backdrop or a group's picture) to rounded corners of
     * {@code radiusPx}, as the glass it replaced (owner, 2026-12-06: the panel of the bubble « n'est pas rounded »).
     */
    public static void roundCorners(@NonNull android.view.View view, float radiusPx) {
        view.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(android.view.View shape, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, shape.getWidth(), shape.getHeight(), radiusPx);
            }
        });
        view.setClipToOutline(true);
    }

    public static void round(@NonNull android.view.View view) {
        view.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(android.view.View shape, android.graphics.Outline outline) {
                outline.setOval(0, 0, shape.getWidth(), shape.getHeight());
            }
        });
        view.setClipToOutline(true);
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
