package com.project_t48.t8.chat;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** The line « X écrit… » of a group, from the typists of T7's {@code MurmurBoard} (defect D15, HiF IL-ECRIT.md §6). */
public class TypingLineTest {

    private static final TypingLine.Texts TEXTS = new TypingLine.Texts() {
        @Override
        public String one(String name) {
            return name + " écrit…";
        }

        @Override
        public String two(String first, String second) {
            return first + " et " + second + " écrivent…";
        }

        @Override
        public String many(String first, String second, int others) {
            return first + ", " + second + " et " + others + " autres écrivent…";
        }

        @Override
        public String you() {
            return "Vous écrivez sur un autre appareil…";
        }

        @Override
        public String youToo(String others) {
            return others + " · vous aussi, sur un autre appareil";
        }

        @Override
        public String here() {
            return "Vous écrivez…";
        }

        @Override
        public String hereToo(String others) {
            return others + " · vous aussi";
        }
    };

    /** Owner, 2026-12-06: the device that types shows its own typing too. */
    @Test
    public void theDeviceThatTypesSeesItsOwnLine() {
        assertEquals("Vous écrivez…", TypingLine.text(Collections.emptyList(), false, true, TEXTS));
        // typing here covers the account's other devices
        assertEquals("Vous écrivez…", TypingLine.text(Collections.emptyList(), true, true, TEXTS));
        assertEquals("Ana écrit… · vous aussi", TypingLine.text(Collections.singletonList("Ana"), false, true, TEXTS));
        assertEquals("Ana écrit…", TypingLine.text(Collections.singletonList("Ana"), false, false, TEXTS));
    }

    @Test
    public void theLineNamesEveryone() {
        assertEquals(null, TypingLine.text(Collections.emptyList(), false, TEXTS));
        assertEquals("Ana écrit…", TypingLine.text(Collections.singletonList("Ana"), false, TEXTS));
        assertEquals("Ana et Ben écrivent…", TypingLine.text(Arrays.asList("Ana", "Ben"), false, TEXTS));
        assertEquals("Ana, Ben et 2 autres écrivent…",
                TypingLine.text(Arrays.asList("Ana", "Ben", "Cleo", "Dan"), false, TEXTS));
        assertEquals("Vous écrivez sur un autre appareil…", TypingLine.text(Collections.emptyList(), true, TEXTS));
        assertEquals("Ana écrit… · vous aussi, sur un autre appareil",
                TypingLine.text(Collections.singletonList("Ana"), true, TEXTS));
    }
}
