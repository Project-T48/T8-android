package com.project_t48.t8.shell;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.widget.ImageViewCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.shell.MainNavigation.Tab;

import java.util.EnumMap;
import java.util.Map;

/**
 * The bar of the tabs at the bottom of the main screen (HiF INTERFACE-V2-PARTIES.md, part 3; owner, 2026-11-30),
 * instead of the drawer: a glass bar, the chosen tab a pill of glass in the ambiance, its icon in the ambiance, the
 * others in the secondary text. The tab of the alerts carries the count of what was not seen; the tab of the
 * ephemeral group shows only while the account holds one.
 *
 * <p>The bar only says which tab was touched; the screen shows it. Everything happens on the UI thread.
 */
public final class MainTabs {

    /** What the screen does with a touched tab (touched again: its root again). */
    public interface Listener {
        void onTab(@NonNull Tab tab);
    }

    /** A tab: its view, its name and its icon. */
    private record Item(@NonNull View view, @NonNull ImageView icon, @NonNull TextView label, @NonNull TextView count,
                        @StringRes int name) {
    }

    private final Map<Tab, Item> items = new EnumMap<>(Tab.class);
    private final Look look;

    public MainTabs(@NonNull Activity activity, @NonNull Listener listener) {
        look = Look.of(activity);
        final View bar = activity.findViewById(R.id.main_tabs);
        bar.setBackground(look.notice());
        add(activity, Tab.GROUPS, R.id.main_tab_groups, R.drawable.question_answer, R.string.tab_groups, listener);
        add(activity, Tab.EPHEMERAL, R.id.main_tab_ephemeral, R.drawable.hourglass, R.string.tab_ephemeral, listener);
        ephemeral(false, 0);
        add(activity, Tab.NEWS, R.id.main_tab_news, R.drawable.news, R.string.tab_news, listener);
        add(activity, Tab.ALERTS, R.id.main_tab_alerts, R.drawable.alerts, R.string.tab_alerts, listener);
        add(activity, Tab.ME, R.id.main_tab_me, R.drawable.account_box, R.string.tab_me, listener);
    }

    private void add(@NonNull Activity activity, @NonNull Tab tab, int id, @DrawableRes int icon,
                     @StringRes int name, @NonNull Listener listener) {
        final View view = activity.findViewById(id);
        final Item item = new Item(view, view.findViewById(R.id.main_tab_icon), view.findViewById(R.id.main_tab_label),
                view.findViewById(R.id.main_tab_count), name);
        item.icon().setImageResource(icon);
        item.label().setText(name);
        item.count().setBackground(look.action(WaveWindow.Kind.MAIN));
        view.setOnClickListener(v -> listener.onTab(tab));
        items.put(tab, item);
        describe(item, 0);
    }

    /** Shows {@code chosen} as the chosen tab. */
    public void select(@NonNull Tab chosen) {
        final int accent = look.ambiance().accent();
        final int secondary = look.color(R.color.v2_text_secondary);
        for (Map.Entry<Tab, Item> entry : items.entrySet()) {
            final boolean on = entry.getKey() == chosen;
            final Item item = entry.getValue();
            item.view().setSelected(on);
            item.view().setBackground(on ? look.chosenPill() : null);
            ImageViewCompat.setImageTintList(item.icon(), ColorStateList.valueOf(on ? accent : secondary));
            item.label().setTextColor(on ? look.color(R.color.v2_text) : secondary);
        }
    }

    /**
     * The tab of the ephemeral section: shown whenever the server offers the ephemeral groups, or while the account
     * holds one or has invitations waiting (owner, 2026-12-06, 2026-12-07 and 2026-12-08); it carries the count of the
     * invitations waiting.
     */
    public void ephemeral(boolean shown, int waiting) {
        final Item item = items.get(Tab.EPHEMERAL);
        if (item == null) return;
        item.view().setVisibility(shown ? View.VISIBLE : View.GONE);
        item.count().setVisibility(waiting > 0 ? View.VISIBLE : View.GONE);
        item.count().setText(waiting > 99 ? "99+" : String.valueOf(waiting));
        final android.content.Context context = item.view().getContext();
        item.view().setContentDescription(waiting > 0
                ? context.getString(R.string.tab_waiting, context.getString(item.name()), waiting)
                : context.getString(item.name()));
    }

    /** The alerts and errors not seen yet, on the tab of the alerts. */
    public void unread(int count) {
        final Item item = items.get(Tab.ALERTS);
        if (item == null) return;
        item.count().setVisibility(count > 0 ? View.VISIBLE : View.GONE);
        item.count().setText(count > 99 ? "99+" : String.valueOf(count));
        describe(item, count);
    }

    /** What a screen reader says of a tab: its name, and what waits on it. */
    private static void describe(@NonNull Item item, int unread) {
        final android.content.Context context = item.view().getContext();
        item.view().setContentDescription(unread > 0
                ? context.getString(R.string.tab_unread, context.getString(item.name()), unread)
                : context.getString(item.name()));
    }

    /** The name of a tab, for the title of the screen. */
    @StringRes
    public static int name(@NonNull Tab tab) {
        return switch (tab) {
            case GROUPS -> R.string.tab_groups;
            case EPHEMERAL -> R.string.tab_ephemeral;
            case NEWS -> R.string.tab_news;
            case ALERTS -> R.string.tab_alerts;
            case ME -> R.string.tab_me;
        };
    }
}
