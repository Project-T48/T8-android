package com.project_t48.t8.shell;

import android.graphics.Color;
import android.os.Build;
import android.view.View;

import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;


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
     * <p>Les icônes suivent le thème de l'écran ({@code SystemBarStyle.auto}) : sombres sur le fond clair du
     * thème clair, claires sur le fond sombre du thème sombre. Le tiroir, clair ou sombre comme l'écran,
     * ne les rend jamais illisibles.
     */
    public static void enable(@NonNull ComponentActivity activity) {
        if (!enforced()) return;
        EdgeToEdge.enable(activity,
                SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT));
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
            journal(content, pad);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    /** Logcat tag of the space kept from the bars. */
    public static final String TAG = "T8Bars";

    /** Writes the space a screen keeps from the bars, each time it changes (the keyboard, a rotation, a notch). */
    private static void journal(@NonNull View content, @NonNull Insets pad) {
        final String now = pad.left + "/" + pad.top + "/" + pad.right + "/" + pad.bottom;
        if (now.equals(content.getTag(com.project_t48.t8.R.id.system_bars_pad))) return;
        content.setTag(com.project_t48.t8.R.id.system_bars_pad, now);
        android.util.Log.i(TAG, content.getContext().getClass().getSimpleName()
                + " : écart des barres gauche/haut/droite/bas = " + now + " px");
    }

    /**
     * Comme {@link #padContent(View, View)}, et {@code hiddenWithKeyboard} (la barre des onglets de l'écran principal)
     * se cache tant que le clavier est ouvert : elle ne prend pas sa place au-dessus du clavier. Le masquage vaut sur
     * toutes les versions ; l'écart, seulement là où le bord à bord est imposé.
     */
    public static void padContent(@NonNull View root, @NonNull View content, @NonNull View hiddenWithKeyboard) {
        final boolean enforced = enforced();
        final int left = content.getPaddingLeft();
        final int top = content.getPaddingTop();
        final int right = content.getPaddingRight();
        final int bottom = content.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            final boolean keyboard = windowInsets.isVisible(WindowInsetsCompat.Type.ime());
            hiddenWithKeyboard.setVisibility(keyboard ? View.GONE : View.VISIBLE);
            if (enforced) {
                final Insets pad = SystemBarRules.contentPadding(
                        windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()),
                        windowInsets.getInsets(WindowInsetsCompat.Type.displayCutout()),
                        windowInsets.getInsets(WindowInsetsCompat.Type.ime()));
                content.setPadding(left + pad.left, top + pad.top, right + pad.right, bottom + pad.bottom);
                journal(content, pad);
            }
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }
}
