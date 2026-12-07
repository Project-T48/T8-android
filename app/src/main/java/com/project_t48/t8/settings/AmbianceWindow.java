package com.project_t48.t8.settings;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.widget.TextViewCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.design.AmbianceCouple;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.enumClass.enumSetting;
import com.project_t48.t8.fonction.fonctionUserPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * The window of the couple of the ambiance (HiF INTERFACE-V2-PARTIES.md, part 6; owner, 2026-12-01: « Propositions +
 * personnaliser », « La palette de 48 couleurs »): for the dark mode, then for the light mode, the T9 default and the
 * four proposals of the boards as tiles, and « Personnaliser », which opens the palette of 48 colours (no free wheel).
 * « Enregistrer » keeps the couple; nothing changes on the screens before (they read it when they open).
 */
final class AmbianceWindow {

    /** Tiles of a mode, three to a row, as the tiles of the menus of actions. */
    private static final int TILE_COLUMNS = 3;
    /** Colours of the palette, six to a row: a touch target each. */
    private static final int PALETTE_COLUMNS = 6;
    /** The names of the four proposals, in the order of {@code v2_ambiance_suggestions}. */
    private static final int[] PROPOSALS = {R.string.setting_ambiance_amber, R.string.setting_ambiance_steel,
            R.string.setting_ambiance_cyan, R.string.setting_ambiance_violet};

    @NonNull
    private final Context context;
    @NonNull
    private final Look look;
    @NonNull
    private final Runnable onSaved;
    private final int defaultDark;
    private final int defaultLight;
    @NonNull
    private final int[] proposals;
    @NonNull
    private final int[] palette;
    private final int startDark;
    private final int startLight;
    /** What the window shows for each mode, until « Enregistrer ». */
    private int dark;
    private int light;
    @Nullable
    private LinearLayout darkTiles;
    @Nullable
    private LinearLayout lightTiles;

    private AmbianceWindow(@NonNull Context context, @NonNull Runnable onSaved) {
        this.context = context;
        this.look = Look.of(context);
        this.onSaved = onSaved;
        defaultDark = context.getColor(R.color.v2_ambiance_default_dark);
        defaultLight = context.getColor(R.color.v2_ambiance_default_light);
        proposals = context.getResources().getIntArray(R.array.v2_ambiance_suggestions);
        palette = context.getResources().getIntArray(R.array.array_color_accent);
        startDark = AmbiancePreference.shown(context, true);
        startLight = AmbiancePreference.shown(context, false);
        dark = startDark;
        light = startLight;
    }

    /**
     * Opens the window.
     *
     * @param onSaved run once a new couple is kept
     */
    static void show(@NonNull Context context, @NonNull Runnable onSaved) {
        new AmbianceWindow(context, onSaved).open();
    }

    private void open() {
        final WaveWindow window = WaveWindow.create(context).title(R.string.setting_ambiance);
        darkTiles = section(window, R.string.setting_ambiance_dark);
        lightTiles = section(window, R.string.setting_ambiance_light);
        fill(true);
        fill(false);
        window.action(R.string.setting_ambiance_save, WaveWindow.Kind.MAIN, shown -> {
            shown.dismiss();
            save();
        });
        window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("réglages : ambiance");
    }

    /** The label of a mode, then the place of its tiles. */
    @NonNull
    private LinearLayout section(@NonNull WaveWindow window, @StringRes int label) {
        final TextView title = new TextView(context);
        TextViewCompat.setTextAppearance(title, R.style.TextAppearance_T8_V2_Label);
        title.setText(label);
        final int space = px(R.dimen.v2_space_s);
        title.setPadding(0, space, 0, space / 2);
        window.add(title);
        final LinearLayout tiles = new LinearLayout(context);
        tiles.setOrientation(LinearLayout.VERTICAL);
        window.add(tiles);
        return tiles;
    }

    /** Lays the tiles of a mode: the T9 default, the four proposals, « Personnaliser » (the chosen one bordered). */
    private void fill(boolean forDark) {
        final LinearLayout tiles = forDark ? darkTiles : lightTiles;
        if (tiles == null) return;
        tiles.removeAllViews();
        final int shown = forDark ? dark : light;
        final List<View> cells = new ArrayList<>();
        boolean custom = true;
        final int byDefault = forDark ? defaultDark : defaultLight;
        cells.add(tile(swatch(byDefault, false), context.getString(R.string.setting_ambiance_default),
                byDefault == shown, () -> choose(forDark, byDefault)));
        if (byDefault == shown) custom = false;
        for (int i = 0; i < Math.min(proposals.length, PROPOSALS.length); i++) {
            final int color = proposals[i];
            final boolean chosen = color == shown;
            if (chosen) custom = false;
            cells.add(tile(swatch(color, false), context.getString(PROPOSALS[i]), chosen, () -> choose(forDark, color)));
        }
        // a colour of the palette shows in its own tile; otherwise a dashed ring says there is one to pick
        final android.graphics.drawable.Drawable mark = custom ? swatch(shown, false)
                : look.dashedRing(look.color(R.color.v2_text_secondary));
        cells.add(tile(mark, context.getString(R.string.setting_ambiance_custom), custom, () -> palette(forDark)));
        grid(tiles, cells, TILE_COLUMNS);
    }

    private void choose(boolean forDark, int color) {
        if (forDark) dark = color;
        else light = color;
        fill(forDark);
    }

    /** The palette of 48 colours of a mode, in a bottom panel; a touch picks one and closes it. */
    private void palette(boolean forDark) {
        final String mode = context.getString(forDark ? R.string.setting_ambiance_dark : R.string.setting_ambiance_light);
        final WaveWindow sheet = WaveWindow.sheet(context).title(context.getString(R.string.setting_ambiance_palette, mode));
        final AlertDialog[] opened = new AlertDialog[1];
        final int shown = forDark ? dark : light;
        final List<View> cells = new ArrayList<>();
        for (int i = 0; i < palette.length; i++) {
            final int color = palette[i];
            final boolean chosen = color == shown;
            final FrameLayout cell = new FrameLayout(context);
            cell.setMinimumHeight(px(R.dimen.v2_touch));
            cell.setBackground(look.pressable(look.micro(true)));
            final View dot = new View(context);
            dot.setBackground(swatch(color, chosen));
            final int size = px(R.dimen.v2_touch) - 2 * px(R.dimen.v2_space_xs);
            cell.addView(dot, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
            final String name = context.getString(R.string.setting_ambiance_color_n, i + 1, palette.length);
            cell.setContentDescription(chosen ? context.getString(R.string.setting_choice_current, name) : name);
            cell.setOnClickListener(v -> {
                choose(forDark, color);
                if (opened[0] != null) opened[0].dismiss();
            });
            cells.add(cell);
        }
        final LinearLayout grid = new LinearLayout(context);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid(grid, cells, PALETTE_COLUMNS);
        sheet.add(grid);
        sheet.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        opened[0] = sheet.show("réglages : palette " + mode);
    }

    /** Keeps the couple if it changed: the T9 default as 0, any other colour as it is. */
    private void save() {
        if (dark == startDark && light == startLight) return;
        final Context app = context.getApplicationContext();
        fonctionUserPreferences.enregistrement(app, enumSetting.ambianceDark, AmbianceCouple.kept(dark, defaultDark));
        fonctionUserPreferences.enregistrement(app, enumSetting.ambianceLight, AmbianceCouple.kept(light, defaultLight));
        onSaved.run();
    }

    /** A tile: a square micro-card with the mark and the label, bordered by the ambiance when it is the choice. */
    @NonNull
    private View tile(@NonNull android.graphics.drawable.Drawable mark, @NonNull String label, boolean chosen,
                      @NonNull Runnable onClick) {
        final LinearLayout tile = new LinearLayout(context);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        final int padding = px(R.dimen.v2_space_s);
        tile.setPadding(padding, padding, padding, padding);
        tile.setMinimumHeight(px(R.dimen.v2_touch));
        tile.setBackground(look.pressable(look.action(chosen ? WaveWindow.Kind.MAIN : WaveWindow.Kind.NEUTRAL)));
        final View dot = new View(context);
        dot.setBackground(mark);
        final int size = px(R.dimen.v2_touch) - 2 * px(R.dimen.v2_space_s);
        tile.addView(dot, new LinearLayout.LayoutParams(size, size));
        final TextView name = new TextView(context);
        TextViewCompat.setTextAppearance(name, R.style.TextAppearance_T8_V2_Small);
        name.setTextColor(look.color(R.color.v2_text));
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(2);
        name.setText(label);
        final LinearLayout.LayoutParams under = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        under.topMargin = px(R.dimen.v2_space_xs);
        tile.addView(name, under);
        name.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        tile.setContentDescription(chosen ? context.getString(R.string.setting_choice_current, label) : label);
        tile.setOnClickListener(v -> onClick.run());
        return tile;
    }

    /** Lays {@code cells} in rows of {@code columns} equal cells; the last row keeps the same widths. */
    private void grid(@NonNull LinearLayout parent, @NonNull List<View> cells, int columns) {
        final int gap = px(R.dimen.v2_space_xs);
        LinearLayout row = null;
        for (int i = 0; i < cells.size(); i++) {
            if (i % columns == 0) {
                row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                parent.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            row.addView(cells.get(i), cell(gap));
        }
        final int left = cells.size() % columns;
        if (row != null && left != 0) {
            for (int i = left; i < columns; i++) row.addView(new Space(context), cell(gap));
        }
    }

    @NonNull
    private static LinearLayout.LayoutParams cell(int gap) {
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        params.setMargins(gap, gap, gap, gap);
        return params;
    }

    /** A round swatch; the chosen colour of the palette is ringed by the text colour of the mode. */
    @NonNull
    private GradientDrawable swatch(int color, boolean chosen) {
        final GradientDrawable swatch = AmbiancePreference.swatch(context, color);
        if (chosen) swatch.setStroke(px(R.dimen.v2_edge), look.color(R.color.v2_text));
        return swatch;
    }

    private int px(int dimen) {
        return context.getResources().getDimensionPixelSize(dimen);
    }
}
