package com.project_t48.t8.shell;

import android.view.MenuItem;
import android.view.View;
import android.widget.ListView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterMenu;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.model.modelMenu;

/**
 * Le tiroir de l'écran principal : son en-tête, ses six entrées, l'icône « hamburger » de la barre
 * d'outils qui l'ouvre.
 *
 * <p>Le tiroir ne sait pas ce que chaque entrée fait : il dit laquelle a été touchée, et l'écran agit.
 */
public final class DrawerController {

    /**
     * Les entrées du tiroir, dans l'ordre où elles s'affichent.
     */
    public enum Destination {
        SELECT_GROUP, NEW_GROUP, NEWS, SETTINGS, ACCOUNT, LOGOUT
    }

    /**
     * Ce que l'écran fait d'une entrée touchée.
     */
    public interface Listener {
        void onDestination(@NonNull Destination destination);
    }

    private final DrawerLayout layout;
    private final ListView list;
    private final View header;
    private final ActionBarDrawerToggle toggle;
    private final Listener listener;

    /**
     * Construit le tiroir de l'écran principal, dont les vues sont cherchées dans l'activité.
     *
     * @param toolbar la barre d'outils qui porte l'icône du tiroir
     */
    public DrawerController(@NonNull AppCompatActivity activity, @NonNull Toolbar toolbar, @NonNull Listener listener) {
        this.listener = listener;
        layout = activity.findViewById(R.id.layoutSecondPanel);
        list = activity.findViewById(R.id.left_drawer);

        if (!fonctionUserPreferences.isDarkTheme())
            fonctionUserPreferences.ApplyThemeForView(list, R.color.background_menu_clearTheme);
        else
            fonctionUserPreferences.ApplyThemeForView(list, R.color.background_menu_DarkTheme);

        header = activity.getLayoutInflater().inflate(R.layout.header_menu, list, false);
        list.addHeaderView(header, null, false);
        final modelMenu[] items = new modelMenu[6];
        items[0] = new modelMenu(ContextCompat.getDrawable(activity, R.drawable.question_answer), activity.getString(R.string.item_menu_select_group), false);
        items[1] = new modelMenu(ContextCompat.getDrawable(activity, R.drawable.build), activity.getString(R.string.item_menu_newGroup), false);
        items[2] = new modelMenu(ContextCompat.getDrawable(activity, R.drawable.news), activity.getString(R.string.item_menu_new), false);
        items[3] = new modelMenu(ContextCompat.getDrawable(activity, R.drawable.build), activity.getString(R.string.item_menu_setting), false);
        items[4] = new modelMenu(ContextCompat.getDrawable(activity, R.drawable.account_box), activity.getString(R.string.item_menu_compte), false);
        items[5] = new modelMenu(ContextCompat.getDrawable(activity, R.drawable.exit_app), activity.getString(R.string.item_menu_logout), false);
        list.setAdapter(new adapterMenu(activity, R.layout.menu, items));
        list.setOnItemClickListener((parent, view, position, id) -> select(position));

        // le basculeur est attaché une fois construit : attaché à null, l'icône ne suivait jamais le tiroir
        toggle = new ActionBarDrawerToggle(activity, layout, toolbar, R.string.drawer_open, R.string.drawer_close);
        layout.addDrawerListener(toggle);
        toggle.syncState();
    }

    /**
     * L'en-tête du tiroir (nom, points, état du service), que l'écran câble.
     */
    @NonNull
    public View getHeader() {
        return header;
    }

    /**
     * Laisse l'icône du tiroir traiter un appui sur la barre d'outils.
     *
     * @return vrai si l'appui était le sien
     */
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        return toggle.onOptionsItemSelected(item);
    }

    /**
     * Une ligne a été touchée. Le numéro compte l'en-tête, qui est la ligne 0 ; l'en-tête n'est pas
     * sélectionnable et n'arrive donc jamais ici.
     */
    private void select(int position) {
        final Destination destination = destinationAt(position);
        if (destination == null) return;
        listener.onDestination(destination);
        list.setItemChecked(position, true);
        list.setSelection(position);
        layout.closeDrawer(list);
    }

    @Nullable
    private static Destination destinationAt(int position) {
        final Destination[] all = Destination.values();
        return position >= 1 && position <= all.length ? all[position - 1] : null;
    }
}
