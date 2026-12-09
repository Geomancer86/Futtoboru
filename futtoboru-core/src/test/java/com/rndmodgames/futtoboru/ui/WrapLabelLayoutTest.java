package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * Playtest 4 Dec, sitting 3: (3) the match hub's Travel strip and (4) the committee's minute book read one word per
 * line: a wrapped label in a cell with no width. Both shapes, headless, at every size: the text keeps a readable width.
 * And (2): the wheel goes to the innermost pane under the pointer that can scroll.
 */
class WrapLabelLayoutTest extends ScreenHarness {

    private static final String LONG = "Second-class railway, there and back the same day: 3.5 hours, 1 pound 4s, "
            + "the men should arrive tired but fit to play";

    private static void assertReadable(WrapLabel l, String where) {
        assertTrue(l.getWidth() >= 150f, where + ": only " + l.getWidth() + " wide");
        float line = l.getStyle().font.getLineHeight() * l.getFontScaleY();
        assertTrue(l.getHeight() <= line * 4 + 1, where + ": " + l.getHeight() + " high, " + line + " a line");
    }

    @Test
    void aWrappedLineInAStripWithNoWidthStaysReadable() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                VisTable screen = new VisTable();
                screen.top();
                VisTable strip = new VisTable(); // the Travel strip's shape: button, a growX wrapped line, a word
                strip.add(new VisTextButton("Travel")).left();
                WrapLabel line = WrapLabel.wrapped(LONG);
                strip.add(line).left().growX();
                strip.add(new WrapLabel("Fresh")).left();
                screen.add(strip).center();
                place(stage, size, screen);
                assertReadable(line, where("travel strip", size));
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aMinuteBookLineInAColspanCellStaysReadable() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                VisTable screen = new VisTable();
                screen.top().left();
                VisTable card = new VisTable(); // the committee card: two columns, prose across both, no width
                card.add(new WrapLabel("Motion")).left();
                card.add(new VisTextButton("Put to the vote")).left().row();
                WrapLabel minute = WrapLabel.wrapped("4 Jan 1889: Enlarge the ground carried, 5 for and 2 against. "
                        + LONG);
                card.add(minute).colspan(2).left().row();
                screen.add(card).left();
                place(stage, size, screen);
                assertReadable(minute, where("minute book", size));
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aShortWrappedLabelAsksOnlyForItsText() {
        WrapLabel l = WrapLabel.wrapped("Yes");
        assertTrue(l.getPrefWidth() < 100f && l.getPrefWidth() > 0f, "pref " + l.getPrefWidth());
        assertTrue(l.getMinWidth() <= l.getPrefWidth());
        WrapLabel plain = new WrapLabel(LONG);
        WrapLabel wrapped = WrapLabel.wrapped(LONG);
        assertTrue(plain.getPrefWidth() + 2f >= wrapped.getPrefWidth(), "without wrap it is a plain label: one line, "
                + plain.getPrefWidth() + " vs wrapped " + wrapped.getPrefWidth());
        assertTrue(wrapped.getPrefWidth() <= WrapLabel.DEFAULT_MAX + 1f, "wrapped asks at most text.wrap");
    }

    @Test
    void theWheelGoesToTheInnermostPaneThatCanScroll() {
        Stage stage = stage();
        try {
            VisTable rows = new VisTable();
            for (int i = 0; i < 60; i++) {
                rows.add(new WrapLabel("A row of a wide table, number " + i + " ".repeat(40) + "end")).row();
            }
            ScrollPane inner = new ScrollPane(rows);
            inner.setScrollingDisabled(false, false);
            VisTable page = new VisTable();
            page.add(inner).width(300).height(200);
            ScrollPane outer = new ScrollPane(page);
            outer.setScrollingDisabled(true, false);
            outer.setBounds(0, 0, 800, 600);
            stage.addActor(outer);
            settle(stage);
            WrapLabel row = (WrapLabel) rows.getChildren().get(3);
            stage.setScrollFocus(outer); // the stale state: the outer page held the wheel
            UiStage.routeWheel(stage, row);
            assertSame(inner, stage.getScrollFocus(), "the sideways table under the pointer takes the wheel");
            UiStage.routeWheel(stage, page);
            assertSame(outer, stage.getScrollFocus(), "nothing scrollable inside: the page pane");
        } finally {
            stage.dispose();
        }
    }
}
