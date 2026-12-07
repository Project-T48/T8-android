package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The start is a state, not a chain (bug of 2026-12-06, owner: « les étapes sont linéaires, sortir du flux provoque une
 * sortie du circuit »).
 */
public class StartupFlowTest {

    private final List<StartupFlow.State> drawn = new ArrayList<>();
    private final StartupFlow flow = new StartupFlow(Runnable::run);

    @Test
    public void oneSequenceAtATime() {
        assertTrue(flow.begin());
        assertFalse("a second screen watches the one running", flow.begin());
        flow.progress("versions");
        assertEquals(new StartupFlow.Running("versions", false), flow.state());
    }

    @Test
    public void aScreenAwayFindsTheEndWhenBackAndAsOftenAsItIsDrawn() {
        flow.begin();
        flow.end(new StartupFlow.Failed(Map.of("circles", "réseau")));
        // nobody watched: the end is a state, not a message to deliver once
        flow.watch(drawn::add);
        flow.unwatch(drawn::add);
        final java.util.function.Consumer<StartupFlow.State> screen = drawn::add;
        flow.watch(screen);
        flow.unwatch(screen);
        flow.watch(screen);
        assertEquals(3, drawn.size());
        assertTrue(drawn.stream().allMatch(s -> s instanceof StartupFlow.Failed));
        assertFalse("no new sequence over an error not answered", flow.begin());
    }

    @Test
    public void leavingForGoodForgetsAnEndedStartButNotOneRunning() {
        flow.begin();
        flow.reset();
        assertTrue("a sequence that runs goes on", flow.state() instanceof StartupFlow.Running);
        flow.end(new StartupFlow.Go(StartupFlow.Destination.MAIN, null));
        flow.reset();
        assertEquals(new StartupFlow.Idle(false), flow.state());
        assertTrue(flow.begin());
    }

    @Test
    public void aLateEndAfterAResetIsIgnored() {
        flow.begin();
        flow.end(new StartupFlow.Failed(Map.of("a", "b")));
        flow.reset();
        flow.end(new StartupFlow.Go(StartupFlow.Destination.LOGIN, null));
        assertEquals(new StartupFlow.Idle(false), flow.state());
    }

    @Test
    public void theCirclesAreAskedAgainOnceOnly() {
        flow.begin();
        assertTrue(flow.reloadCircles());
        assertTrue(flow.circlesReloaded());
        assertFalse("missing again: the error", flow.reloadCircles());
    }

    @Test
    public void everyMoveIsDrawn() {
        flow.watch(drawn::add);
        flow.begin();
        flow.progress("groupes");
        flow.end(new StartupFlow.Notice("Erreur", "trop ancien"));
        assertEquals(4, drawn.size());
        assertTrue(StartupFlow.ended(drawn.get(3)));
    }

    @Test
    public void theFirstScreenDrawsTheStateAndForgetsItWhenLeaving() throws Exception {
        final String first = Files.readString(Paths.get("src", "main", "java", "com", "project_t48", "t8", "activity",
                "activityFirst.java"));
        assertTrue(first.contains("FLOW.watch(drawer)"));
        assertTrue("a closed window draws again",
                first.contains("setOnDismissListener(d -> T8Context.getHandler().post(() -> draw(FLOW.state())))"));
        assertTrue("same state, no second window", first.contains("dialogShown() && state.equals(windowFor)"));
        assertTrue(first.contains("public void finish() {\n        leave();"));
        // bug of 2026-12-07: the reset told the leaving screen its Idle, which started a second sequence whose end
        // (« vers LOGIN ») the next login's first screen then followed
        final String leave = first.substring(first.indexOf("private void leave() {"));
        assertTrue("stops drawing before the reset",
                leave.indexOf("FLOW.unwatch(drawer);") < leave.indexOf("FLOW.reset();"));
        assertTrue(leave.indexOf("shown = false;") < leave.indexOf("FLOW.reset();"));
        assertFalse("no chain left on the screen", first.contains("completeSplash"));
        // beta190 drew nothing from onStart: the lifecycle says STARTED only after onStart returns
        assertFalse(first.contains("isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)"));
        assertTrue(first.indexOf("shown = true;") < first.indexOf("FLOW.watch(drawer)"));
        final String dialog = Files.readString(Paths.get("src", "main", "java", "com", "project_t48", "t8", "fonction",
                "fonctionT8Dialog.java"));
        assertTrue("« Réessayer » forgets the error", dialog.contains("fonctionFirstActivityCallNetwork.FLOW.reset();"));
    }
}
