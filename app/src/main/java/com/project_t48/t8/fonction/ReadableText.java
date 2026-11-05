package com.project_t48.t8.fonction;

/**
 * Le texte noir ou blanc qui se lit le mieux sur une couleur : ce que la bulle de l'utilisateur en a besoin, sa
 * couleur étant l'accent que l'utilisateur a choisi (48 couleurs possibles, de la plus claire à la plus sombre).
 *
 * <p>Les layouts posaient un texte noir : sur 37 de ces 48 couleurs il fait moins de 4,5:1, et jusqu'à 2:1 sur
 * les plus sombres. Le meilleur du noir et du blanc donne toujours au moins 4,58:1 sur une couleur opaque (c'est le
 * point où les deux se valent : le produit des deux contrastes vaut 21).
 *
 * <p>Du calcul pur, sans {@code android.graphics.Color} : il se teste sans appareil.
 */
public final class ReadableText {

    public static final int BLACK = 0xFF000000;
    public static final int WHITE = 0xFFFFFFFF;

    private ReadableText() {
    }

    /**
     * Ce que l'œil voit d'une couleur translucide : {@code color} (son opacité propre est ignorée) à l'opacité
     * {@code alpha} (0-255) devant un fond opaque. Rend une couleur opaque.
     */
    public static int over(int color, int alpha, int backdrop) {
        return BLACK
                | mix((color >> 16) & 0xFF, (backdrop >> 16) & 0xFF, alpha) << 16
                | mix((color >> 8) & 0xFF, (backdrop >> 8) & 0xFF, alpha) << 8
                | mix(color & 0xFF, backdrop & 0xFF, alpha);
    }

    private static int mix(int front, int back, int alpha) {
        return Math.round((front * alpha + back * (255 - alpha)) / 255f);
    }

    /**
     * La luminance relative WCAG d'une couleur (son opacité est ignorée).
     */
    public static double luminance(int rgb) {
        return 0.2126 * channel((rgb >> 16) & 0xFF) + 0.7152 * channel((rgb >> 8) & 0xFF) + 0.0722 * channel(rgb & 0xFF);
    }

    private static double channel(int value) {
        final double v = value / 255.0;
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    /**
     * Le contraste WCAG entre deux couleurs, de 1 à 21.
     */
    public static double contrast(int first, int second) {
        final double a = luminance(first);
        final double b = luminance(second);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    /**
     * Le noir ou le blanc, celui qui contraste le plus avec {@code background} (le noir à égalité).
     */
    public static int on(int background) {
        return contrast(BLACK, background) >= contrast(WHITE, background) ? BLACK : WHITE;
    }
}
