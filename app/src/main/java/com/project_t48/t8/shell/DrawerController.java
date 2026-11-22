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

/**
 * Le tiroir de l'écran principal : un {@code NavigationView} dont l'en-tête est {@code header_menu} et
 * les huit entrées {@code res/menu/drawer_menu.xml}, et l'icône « hamburger » de la barre d'outils qui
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
        /** The serverless groups (HiF SANS-SERVEUR.md). */
        MESH(R.id.drawer_mesh),
        NEWS(R.id.drawer_news),
        /** The Alerts section, one page per kind of alert (owner, 2026-11-16). */
        ALERTS(R.id.drawer_alerts),
        /** The content of the other instances (HiF APRES-TESTS.md §20). */
        INSTANCES(R.id.drawer_instances),
        /** « Serveurs »: the main server and every instance, with their actions (owner, 2026-11-22). */
        SERVERS(R.id.drawer_servers),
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

        // le fond du tiroir vient du thème (t8_menu_background, activity_second_panel.xml), plus d'un « if » (AC-10)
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

    /** The title of the Alerts entry, with the alerts not seen yet: « Alertes (3) », « Alertes » for none. */
    public void showUnreadAlerts(int unread) {
        final MenuItem item = navigation.getMenu().findItem(R.id.drawer_alerts);
        if (item == null) return;
        final android.content.Context context = navigation.getContext();
        item.setTitle(unread > 0 ? context.getString(R.string.item_menu_alerts_count, unread)
                : context.getString(R.string.item_menu_alerts));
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
