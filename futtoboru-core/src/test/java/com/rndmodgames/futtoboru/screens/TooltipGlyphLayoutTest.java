package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.Tooltip;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.ui.UiTooltips;

/**
 * POL-27c (D31): a tooltip whose text holds characters the headless font may lack (curly quotes, en dash, ellipsis,
 * pound sign, accents, characters no font has) lays out without an exception, and its text keeps only glyphs the
 * skin font has.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class TooltipGlyphLayoutTest extends SaveScreenHarness {

    private static final String[] TEXTS = {
            "“Curly” and ‘single’ quotes",
            "Range 1–5 – dash — em",
            "Wait… ellipsis",
            "£10 and £5 pound, éñü accents",
            "Unknown: 中文 😀 \u0000 ￿",
            "" };

    @Test
    void theSafeTextHasOnlyGlyphsTheFontHas() {
        BitmapFont.BitmapFontData data = VisUI.getSkin().getFont("default-font").getData();
        assertEquals("\"x\" 'y' 1-5", UiTooltips.safeText("“x” ‘y’ 1–5"));
        assertEquals("a?b", UiTooltips.safeText("a中b"));
        assertEquals("", UiTooltips.safeText(null));
        for (String text : TEXTS) {
            for (char c : UiTooltips.safeText(text).toCharArray()) {
                assertTrue(c == '\n' || data.hasGlyph(c), "glyph for U+" + Integer.toHexString(c) + " in: " + text);
            }
        }
    }

    @Test
    void aTooltipWithGlyphsTheFontLacksLaysOut() {
        openScreen(1280, 720);
        for (String text : TEXTS) {
            VisLabel target = new VisLabel("target");
            stage().addActor(target);
            assertDoesNotThrow(() -> {
                UiTooltips.tipText(target, text);
                for (EventListener l : target.getListeners()) {
                    if (l instanceof Tooltip) {
                        ((Tooltip) l).pack();
                        ((Tooltip) l).validate();
                    }
                }
            }, "tooltip text: " + text);
            target.remove();
        }
        frame();
        noErrors("tooltip glyphs");
    }
}
