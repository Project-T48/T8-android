package com.project_t48.t8.design;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** The theme and the ambiance apply without a restart (owner, 2026-12-06). */
public class LookChangeTest {

    @Test
    public void aScreenDrawnAtTheCurrentGenerationIsNotStale() {
        assertFalse(LookChange.stale(LookChange.generation()));
        assertTrue("drawn before a change", LookChange.stale(LookChange.generation() - 1));
    }

    @Test
    public void appCompatRecreatesOnlyAScreenWhoseModeChanges() {
        assertFalse("clair → sombre : AppCompat", LookChange.recreateByHand(false, true));
        assertFalse("sombre → clair : AppCompat", LookChange.recreateByHand(true, false));
        assertTrue("l'ambiance seule : T8", LookChange.recreateByHand(true, true));
        assertTrue("« système » → le mode déjà montré : T8", LookChange.recreateByHand(false, false));
    }

    @Test
    public void theRestartWindowIsGone() throws Exception {
        final Path main = Paths.get("src", "main");
        assertFalse(Files.exists(main.resolve("res/layout/content_block_setting_reload.xml")));
        assertFalse(Files.readString(main.resolve("res/values/strings.xml")).contains("setting_reload_"));
        final String settings = Files.readString(main.resolve("java/com/project_t48/t8/settings/SettingsFragment.java"));
        assertFalse(settings.contains("popupSettingReload"));
        assertTrue("le thème et l'ambiance passent par LookChange", settings.contains("LookChange.apply"));
        final String base = Files.readString(main.resolve("java/com/project_t48/t8/activity/activityBase.java"));
        assertTrue("un écran derrière se redessine en revenant", base.contains("LookChange.stale(lookDrawn)"));
    }
}
