package com.rndmodgames.futtoboru.review;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/** TACUI-SHOT: the wireframe writer draws a laid-out table's labels and buttons where the layout put them, headless. */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class WireframeSvgTest extends ScreenHarness {

    @Test
    void aTableIsDrawnWithItsTextAndButtons() {
        Stage stage = stage();
        try {
            VisTable t = new VisTable();
            t.add(new VisLabel("Shape")).left().row();
            VisTextButton pick = new VisTextButton("Four-two-four");
            pick.setChecked(true);
            t.add(pick).growX();
            place(stage, SIZES[0], t);
            String svg = WireframeSvg.of(stage, 1280, 720, "#222");
            assertTrue(svg.startsWith("<svg") && svg.trim().endsWith("</svg>"), svg);
            assertTrue(svg.contains(">Shape</text>"), "the label text");
            assertTrue(svg.contains(">Four-two-four</text>"), "the button's text");
            assertTrue(svg.contains("#5d83b8"), "the checked button is filled");
        } finally {
            stage.dispose();
        }
    }
}
