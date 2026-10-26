package com.project_t48.t8.shell;

import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.Window;

import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.project_t48.t8.fonction.fonctionUserPreferences;

/**
 * Les barres système de l'écran principal : le bord à bord que le système impose depuis Android 15,
 * l'écart que le contenu doit garder, et la couleur des icônes (RS-34). Les calculs sont dans
 * {@link SystemBarRules}.
 *
 * <p>Tout est inerte avant Android 15 : la fenêtre s'y arrête déjà aux barres, et rien n'y change.
 * Rien de cela n'a été vu sur un appareil sous Android 15 ou plus.
 */
public final class SystemBars {

    private SystemBars() {
    }

    private static boolean enforced() {
        return SystemBarRules.isEdgeToEdgeEnforced(Build.VERSION.SDK_INT);
    }

    /**
     * Déclare le bord à bord, barres transparentes. À appeler avant {@code super.onCreate}, une fois le
     * thème posé : la fenêtre se construit avec le thème qu'elle trouve alors.
     *
     * <p>Les icônes sont sombres : derrière les barres se trouve le fond blanc de l'écran principal, dans
     * les deux thèmes ({@link #followDrawer} prend le relais quand le tiroir s'ouvre).
     */
    public static void enable(@NonNull ComponentActivity activity) {
        if (!enforced()) return;
        EdgeToEdge.enable(activity,
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
    }

    /**
     * Écarte {@code content} des barres, de l'encoche et du clavier.
     *
     * <p>L'écart se calcule sur les encarts qui parviennent à {@code root}, non sur ceux de la fenêtre :
     * si le système en avait déjà tenu compte, il n'en arrive plus et rien n'est compté deux fois. Les
     * encarts repartent intacts, pour que le tiroir (un fils de {@code root}) tienne compte des siens.
     *
     * @param root    la vue qui reçoit les encarts
     * @param content la vue que l'on écarte, fille de {@code root}
     */
    public static void padContent(@NonNull View root, @NonNull View content) {
        if (!enforced()) return;
        // le remplissage que le contenu avait déjà reste en dessous de l'écart
        final int left = content.getPaddingLeft();
        final int top = content.getPaddingTop();
        final int right = content.getPaddingRight();
        final int bottom = content.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            final Insets pad = SystemBarRules.contentPadding(
                    windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()),
                    windowInsets.getInsets(WindowInsetsCompat.Type.displayCutout()),
                    windowInsets.getInsets(WindowInsetsCompat.Type.ime()));
            content.setPadding(left + pad.left, top + pad.top, right + pad.right, bottom + pad.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    /**
     * Garde les icônes des barres lisibles quand le tiroir s'ouvre : dans le thème sombre, il passe
     * derrière elles en sombre.
     */
    public static void followDrawer(@NonNull DrawerLayout layout, @NonNull Window window) {
        if (!enforced()) return;
        layout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Nullable
            private WindowInsetsControllerCompat controller;
            private boolean darkIcons = true;

            @Override
            public void onDrawerSlide(@NonNull View drawerView, float slideOffset) {
                final boolean dark = SystemBarRules.darkBarIcons(fonctionUserPreferences.isDarkTheme(), slideOffset);
                if (dark == darkIcons) return;
                darkIcons = dark;
                // créé au premier besoin : la fenêtre est alors attachée
                if (controller == null) controller = WindowCompat.getInsetsController(window, layout);
                controller.setAppearanceLightStatusBars(dark);
                controller.setAppearanceLightNavigationBars(dark);
            }
        });
    }
}
