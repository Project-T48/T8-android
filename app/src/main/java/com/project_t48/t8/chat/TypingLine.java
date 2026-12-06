package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

/**
 * The text of the « il écrit » line of a group (defect D15 of the tests of 2026-11-25): everyone typing there, in the
 * order they began, and the account itself when it types on another device.
 */
public final class TypingLine {

    /** The sentences of the line, from the application's strings. */
    public interface Texts {
        /** « Ana écrit… » */
        @NonNull
        String one(@NonNull String name);

        /** « Ana et Ben écrivent… » */
        @NonNull
        String two(@NonNull String first, @NonNull String second);

        /** « Ana, Ben et 3 autres écrivent… » */
        @NonNull
        String many(@NonNull String first, @NonNull String second, int others);

        /** « Vous écrivez sur un autre appareil… » */
        @NonNull
        String you();

        /** « Ana écrit… · vous aussi, sur un autre appareil » */
        @NonNull
        String youToo(@NonNull String others);

        /** « Vous écrivez… »: the account types in this very field (owner, 2026-12-06). */
        @NonNull
        String here();

        /** « Ana écrit… · vous aussi » */
        @NonNull
        String hereToo(@NonNull String others);
    }

    private TypingLine() {
    }

    /**
     * @param names the names of the others typing, in the order they began
     * @param you   the account types in that group on another device
     * @return the line, or {@code null} when nobody types
     */
    @Nullable
    public static String text(@NonNull List<String> names, boolean you, @NonNull Texts texts) {
        return text(names, you, false, texts);
    }

    /**
     * The same, the device that types showing its own typing too (owner, 2026-12-06: « l'appareil qui écrit ne voit
     * toujours pas le statut en cours d'écriture » — it replaces the decision of 2026-11-25, IL-ECRIT.md §6, where the
     * typing device never showed its own line).
     *
     * @param here the account types in the field of this screen: « Vous écrivez… », which covers its other devices too
     */
    @Nullable
    public static String text(@NonNull List<String> names, boolean you, boolean here, @NonNull Texts texts) {
        final String others;
        switch (names.size()) {
            case 0 -> others = null;
            case 1 -> others = texts.one(names.get(0));
            case 2 -> others = texts.two(names.get(0), names.get(1));
            default -> others = texts.many(names.get(0), names.get(1), names.size() - 2);
        }
        if (here) return others == null ? texts.here() : texts.hereToo(others);
        if (!you) return others;
        return others == null ? texts.you() : texts.youToo(others);
    }
}
