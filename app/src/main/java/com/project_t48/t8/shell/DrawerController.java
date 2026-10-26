package com.project_t48.t8.shell;

import android.view.MenuItem;
import android.view.View;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;
import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionUserPreferences;

/**
 * Le tiroir de l'écran principal : un {@code NavigationView} dont l'en-tête est {@code header_menu} et
 * les six entrées {@code res/menu/drawer_menu.xml}, et l'icône « hamburger » de la barre d'outils qui
 * l'ouvre.
 *
 * <p>Le tiroir ne sait pas ce que chaque entrée fait : il dit laquelle a été touchée, et l'écran agit.
 * Avant, une {@code ListView} dont un en-tête décalait d'un cran les numéros de ligne ; les entrées
 * se reconnaissent maintenant par leur identifiant de menu.
 */
public final class DrawerController {

    /**
     * Les entrées du tiroir, dans l'ordre où elles s'affichent.
     */
    public enum Destination {
        SELECT_GROUP(R.id.drawer_select_group),
        NEW_GROUP(R.id.drawer_new_group),
        NEWS(R.id.drawer_news),
        SETTINGS(R.id.drawer_settings),
        ACCOUNT(R.id.drawer_account),
        LOGOUT(R.id.drawer_logout);

        /**
         * L'identifiant de l'entrée dans {@code drawer_menu.xml}.
         */
        @IdRes
        final int menuItemId;

        Destination(@IdRes int menuItemId) {
            this.menuItemId = menuItemId;
        }

        /**
         * L'entrée qui porte cet identifiant de menu, ou {@code null} s'il n'en est aucune.
         */
        @Nullable
        static Destination ofMenuItem(@IdRes int menuItemId) {
            for (Destination destination : values()) {
                if (destination.menuItemId == menuItemId) return destination;
            }
            return null;
        }
    }

    /**
     * Ce que l'écran fait d'une entrée touchée.
     */
    public interface Listener {
        void onDestination(@NonNull Destination destination);
    }

    private final DrawerLayout layout;
    private final NavigationView navigation;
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
        navigation = activity.findViewById(R.id.left_drawer);

        if (!fonctionUserPreferences.isDarkTheme())
            fonctionUserPreferences.ApplyThemeForView(navigation, R.color.background_menu_clearTheme);
        else
            fonctionUserPreferences.ApplyThemeForView(navigation, R.color.background_menu_DarkTheme);
        // les icônes portent leur propre teinte (colorControlNormal) : le tiroir ne la remplace pas
        navigation.setItemIconTintList(null);
        navigation.setNavigationItemSelectedListener(this::onItemSelected);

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
        return navigation.getHeaderView(0);
    }

    /**
     * Laisse l'icône du tiroir traiter un appui sur la barre d'outils.
     *
     * @return vrai si l'appui était le sien
     */
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        return toggle.onOptionsItemSelected(item);
    }

    private boolean onItemSelected(@NonNull MenuItem item) {
        final Destination destination = Destination.ofMenuItem(item.getItemId());
        if (destination == null) return false;
        listener.onDestination(destination);
        layout.closeDrawer(navigation);
        return true;
    }
}
