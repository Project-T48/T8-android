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
        final String others;
        switch (names.size()) {
            case 0 -> others = null;
            case 1 -> others = texts.one(names.get(0));
            case 2 -> others = texts.two(names.get(0), names.get(1));
            default -> others = texts.many(names.get(0), names.get(1), names.size() - 2);
        }
        if (!you) return others;
        return others == null ? texts.you() : texts.youToo(others);
    }
}
