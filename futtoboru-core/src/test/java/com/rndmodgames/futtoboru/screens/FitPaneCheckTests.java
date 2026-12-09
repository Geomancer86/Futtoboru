package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

/**
 * FIX-FITPANE (D31): the harness's pane check sees what a fit pane clips. A screen wider than the game's content panel
 * is cut off by the pane, never past the window, so the window check alone passed it (the committee screen, 898 wide
 * in a ~730 panel at 960x540, FIX-UI65). A screen that fits, and a wide table in a pane that scrolls sideways by
 * design, give no finding.
 */
class FitPaneCheckTests {

    private static Files previousFiles;
    private static Application previousApp;

    /** a table's cell defaults need {@code Gdx.files}, a scroll pane's gesture timer {@code Gdx.app}: stand-ins, put back after */
    @BeforeAll
    static void standIns() {
        previousFiles = Gdx.files;
        previousApp = Gdx.app;
        if (Gdx.files == null) {
            Gdx.files = new HeadlessFiles();
        }
        if (Gdx.app == null) {
            Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(),
                    new Class<?>[] { Application.class }, (proxy, method, args) -> null);
        }
    }

    @AfterAll
    static void putBack() {
        Gdx.files = previousFiles;
        Gdx.app = previousApp;
    }

    /** the game's content panel ({@code UiScale.newFitPane}) of {@code width} holding a screen whose one cell is {@code cell} wide */
    private static Table panel(float width, float cell, boolean fit) {
        Table screen = new Table();
        screen.add(new Actor()).width(cell).height(20);
        ScrollPane pane = new ScrollPane(screen);
        pane.setScrollingDisabled(fit, fit);
        Table root = new Table();
        root.setSize(width + 200, 540);
        root.add(new Actor()).width(200).height(10); // the menu column
        root.add(pane).width(width).growY();
        root.layout();
        pane.layout();
        screen.layout();
        return root;
    }

    @Test
    void aScreenWiderThanTheFitPaneIsFlagged() {
        List<String> findings = SaveScreenHarness.clippedByPanes(panel(730, 898, true));
        assertEquals(1, findings.size(), findings.toString());
        assertTrue(findings.get(0).startsWith("fit pane clips Table: wants at least 898 of 730"), findings.get(0));
        assertTrue(findings.get(0).contains("runs 84 past"), findings.get(0));
    }

    @Test
    void aScreenThatFitsGivesNoFinding() {
        assertTrue(SaveScreenHarness.clippedByPanes(panel(730, 700, true)).isEmpty());
    }

    @Test
    void aPaneThatScrollsSidewaysIsLeftToTheWindowCheck() {
        assertTrue(SaveScreenHarness.clippedByPanes(panel(730, 898, false)).isEmpty());
    }

    /** the guard: a cell fixed at a {@code text.wrap*} width carries the shared floor, so it narrows with the panel */
    @Test
    void everyFixedProseCellHasTheFloor() throws java.io.IOException {
        java.util.regex.Pattern fixed = java.util.regex.Pattern
                .compile("\\.width\\(UiTheme\\.size\\(\"text\\.wrap[a-z.]*\"\\)\\)(?!\\.minWidth)");
        java.util.List<String> found = new java.util.ArrayList<>();
        try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files
                .walk(java.nio.file.Paths.get("src", "main", "java"))) {
            for (java.nio.file.Path f : (Iterable<java.nio.file.Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                java.util.List<String> lines = java.nio.file.Files.readAllLines(f, java.nio.charset.StandardCharsets.UTF_8);
                for (int i = 0; i < lines.size(); i++) {
                    if (fixed.matcher(lines.get(i)).find()) {
                        found.add(f.getFileName() + ":" + (i + 1));
                    }
                }
            }
        }
        assertTrue(found.isEmpty(), "add .minWidth(WrapLabel.narrowest()) after these text.wrap widths: " + found);
    }

    @Test
    void aListPaneThatScrollsOnlyDownIsCheckedToo() {
        Table screen = new Table();
        screen.add(new Actor()).width(500).height(20);
        ScrollPane list = new ScrollPane(screen);
        list.setScrollingDisabled(true, false);
        Table root = new Table();
        root.setSize(400, 300);
        root.add(list).width(300).height(200);
        root.layout();
        list.layout();
        screen.layout();
        List<String> findings = SaveScreenHarness.clippedByPanes(root);
        assertEquals(1, findings.size(), findings.toString());
        assertTrue(findings.get(0).startsWith("list pane clips Table: wants at least 500 of 300"), findings.get(0));
    }
}
