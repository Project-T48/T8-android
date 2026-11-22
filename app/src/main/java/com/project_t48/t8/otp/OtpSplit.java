package com.project_t48.t8.otp;

import java.util.ArrayList;
import java.util.List;

/** The text rules of {@link OtpCodeView}, apart from the view so that the JVM tests reach them. */
final class OtpSplit {

    private OtpSplit() {
    }

    /** What the boxes keep of a text: its digits, or every character but spaces when all are accepted. */
    static String accepted(String text, boolean anyCharacter) {
        if (text == null) return "";
        return anyCharacter ? text.replaceAll("\\s", "") : text.replaceAll("\\D", "");
    }

    /**
     * The text cut for {@code boxes} boxes of {@code perBox} characters, first box first; what does not fit is
     * dropped, and no box is listed past the end of the text.
     */
    static List<String> spread(String text, int boxes, int perBox) {
        final List<String> parts = new ArrayList<>();
        if (text == null || perBox < 1) return parts;
        int at = 0;
        for (int box = 0; box < boxes && at < text.length(); box++) {
            final int end = Math.min(at + perBox, text.length());
            parts.add(text.substring(at, end));
            at = end;
        }
        return parts;
    }
}
