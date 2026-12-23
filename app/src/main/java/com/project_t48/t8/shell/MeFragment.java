package com.project_t48.t8.shell;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.widget.ImageViewCompat;
import androidx.fragment.app.Fragment;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.design.Ambiance;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.projectt48.T6.model.modelUserUpdate;

/**
 * The tab « Moi » (HiF INTERFACE-V2-PARTIES.md, part 3; owner, 2026-11-30): the header of the account, then what the
 * drawer held besides the groups, the news and the alerts — the account, the other instances, the servers, the
 * settings, the logout (in red).
 *
 * <p>The fragment only says which entry was touched; the main screen opens it ({@link Host}).
 */
public class MeFragment extends Fragment {

    /** The entries of « Moi », in their order. */
    public enum Entry {
        ACCOUNT(R.drawable.account_box, R.string.item_menu_compte),
        /** « Mon espace », the account's personal space (owner, 2026-12-13: « Espace plutôt dans mon compte »). */
        SPACE(R.drawable.perm_media, R.string.item_menu_space),
        /** « Personnes »: find people, whom the account follows and who follows it (HiF SUIVIS-ESPACES.md). */
        PEOPLE(R.drawable.message_friend, R.string.item_menu_people),
        /** « Bannissements »: the history of the bans (HiF BANNISSEMENTS.md, owner 2026-12-23). */
        EXCLUSIONS(R.drawable.lock, R.string.item_menu_exclusions),
        INSTANCES(R.drawable.favorite, R.string.item_menu_instances),
        SERVERS(R.drawable.device_information, R.string.item_menu_servers),
        SETTINGS(R.drawable.build, R.string.item_menu_setting),
        /** « Dépendances de T8 », under the settings (owner, 2026-12-06: « un button sous settings dans mon compte »). */
        DEPENDENCIES(R.drawable.info, R.string.setting_dependencies),
        LOGOUT(R.drawable.exit_app, R.string.item_menu_logout);

        @DrawableRes
        final int icon;
        @StringRes
        public final int label;

        Entry(@DrawableRes int icon, @StringRes int label) {
            this.icon = icon;
            this.label = label;
        }
    }

    /** The screen that opens an entry. */
    public interface Host {
        void onMeEntry(@NonNull Entry entry);
    }

    @Nullable
    private UserHeader header;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        final View view = inflater.inflate(R.layout.fragment_me, container, false);
        final Look look = Look.of(view.getContext());
        view.findViewById(R.id.me_header).setBackground(look.card(false));
        header = new UserHeader(view, T8Context.session());
        final LinearLayout entries = view.findViewById(R.id.me_entries);
        for (Entry entry : Entry.values()) entries.addView(row(inflater, entries, look, entry));
        return view;
    }

    @Override
    public void onDestroyView() {
        header = null;
        super.onDestroyView();
    }

    @NonNull
    private View row(@NonNull LayoutInflater inflater, @NonNull LinearLayout parent, @NonNull Look look,
                     @NonNull Entry entry) {
        final Context context = parent.getContext();
        final View row = inflater.inflate(R.layout.item_me_entry, parent, false);
        final boolean logout = entry == Entry.LOGOUT;
        final ImageView icon = row.findViewById(R.id.me_entry_icon);
        final TextView label = row.findViewById(R.id.me_entry_label);
        icon.setImageResource(entry.icon);
        ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(logout ? look.color(R.color.v2_error)
                : look.ambiance().accent()));
        label.setText(entry.label);
        if (logout) label.setTextColor(look.color(R.color.v2_error));
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(Ambiance.withAlpha(look.ambiance().accent(), 0x40)),
                look.action(logout ? WaveWindow.Kind.DESTRUCTIVE : WaveWindow.Kind.NEUTRAL), null));
        row.setOnClickListener(v -> {
            if (getActivity() instanceof Host host) host.onMeEntry(entry);
        });
        final LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) row.getLayoutParams();
        if (parent.getChildCount() > 0) {
            params.topMargin = context.getResources().getDimensionPixelSize(logout ? R.dimen.v2_space_l
                    : R.dimen.v2_space_s);
        }
        row.setLayoutParams(params);
        return row;
    }

    /** A change of profile from the stream. */
    public void onUserUpdate(@NonNull modelUserUpdate update) {
        if (header != null) header.onUserUpdate(update);
    }

    /** The points read again. */
    public void refreshPoints() {
        if (header != null) header.refreshPoints();
    }

    /** The circle changed: it and the points are read again. */
    public void refreshCircle() {
        if (header == null) return;
        header.refreshCircle();
        header.refreshPoints();
    }
}
