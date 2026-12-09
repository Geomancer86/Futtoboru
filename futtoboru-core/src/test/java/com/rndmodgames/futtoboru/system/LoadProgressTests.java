package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** FIX-LOADING: the steps of a load reach their total, in order, a budget at a time. */
class LoadProgressTests {

    @Test
    void progressReachesItsTotalStepByStep() {
        List<String> order = new ArrayList<>();
        LoadProgress p = new LoadProgress().add("a", () -> order.add("a")).add("b", () -> order.add("b"))
                .add("c", () -> order.add("c"));
        assertEquals(3, p.total());
        assertEquals(0f, p.fraction());
        assertEquals("a", p.currentKey());
        assertTrue(p.step());
        assertEquals("b", p.currentKey());
        assertEquals(1f / 3f, p.fraction(), 1e-6);
        assertFalse(p.finished());
        p.runAll();
        assertEquals(List.of("a", "b", "c"), order);
        assertEquals(3, p.done());
        assertEquals(1f, p.fraction());
        assertNull(p.currentKey());
        assertFalse(p.step(), "nothing left");
    }

    @Test
    void aFrameBudgetRunsAtLeastOneStepAndStopsWhenSpent() {
        LoadProgress p = new LoadProgress();
        for (int i = 0; i < 5; i++) {
            p.add("s", () -> {
                try {
                    Thread.sleep(10);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        assertFalse(p.runFor(0), "a zero budget still runs one step");
        assertEquals(1, p.done());
        assertFalse(p.runFor(15_000_000L));
        assertTrue(p.done() >= 2 && p.done() < 5, "a budget of 15 ms: " + p.done());
        while (!p.runFor(15_000_000L)) {
            // frames
        }
        assertEquals(5, p.done());
    }

    @Test
    void anEmptyLoadIsFinished() {
        LoadProgress p = new LoadProgress();
        assertTrue(p.finished());
        assertEquals(1f, p.fraction());
        assertTrue(p.runFor(1));
    }

    @Test
    @Tag("slow")
    void theDatabaseBuildsInStepsAndReportsEachFinishedList() {
        DatabaseLoader.getInstance();
        List<String> notes = new ArrayList<>();
        LoadProgress.setNoteListener(notes::add);
        try {
            LoadProgress steps = DatabaseLoader.loadSteps();
            assertTrue(steps.total() >= 6, "the build is cut into steps: " + steps.total());
            int frames = 0;
            while (!steps.runFor(1_000_000L)) {
                frames++;
                assertTrue(DatabaseLoader.isRebuilding(), "half built between the steps");
            }
            assertTrue(frames >= 1, "more than one frame");
            assertFalse(DatabaseLoader.isRebuilding());
            assertEquals(steps.total(), steps.done());
            assertTrue(notes.stream().anyMatch(n -> n.endsWith("CONTINENTS")), notes.toString());
            assertTrue(notes.stream().anyMatch(n -> n.endsWith("SEASONS")), notes.toString());
            assertTrue(DatabaseLoader.getInstance().getClubs().size() > 0);
        } finally {
            LoadProgress.setNoteListener(null);
        }
    }
}
