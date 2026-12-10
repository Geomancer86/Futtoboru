package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.VisUI;

/**
 * FIX-FONT-LEAK: the shared shell skin was kept across a VisUI reload (every screen-test class makes a new application
 * and VisUI in the same JVM), so the in-game dress no longer found the bitmap font by identity and the second class
 * drew its labels in the bare 13 px font ("Home" 28 px instead of 37). Two screens, measured in both orders with a
 * VisUI reload between them, give the same label widths.
 */
@Tag("slow")
class SkinReloadLayoutTest extends SaveScreenHarness {

    private Map<String, Float> hub() {
        application.getSession().navigation().reset();
        openScreen(1920, 1080);
        frame();
        return widths();
    }

    private Map<String, Float> result() {
        application.getSession().navigation().reset();
        openScreen(1920, 1080);
        screen.menuManager.showLatestMatchResult();
        frame();
        frame();
        return widths();
    }

    private Map<String, Float> widths() {
        Map<String, Float> out = new TreeMap<>();
        for (Label l : visible(stage().getRoot(), Label.class)) {
            String t = l.getText().toString();
            if (!t.isEmpty()) {
                out.merge(t, l.getPrefWidth(), Math::max);
            }
        }
        return out;
    }

    private void reloadVisUi() {
        screen.dispose();
        screen = null;
        VisUI.dispose();
        VisUI.load(Gdx.files.internal("skin/tixel.json"));
    }

    @Test
    void labelWidthsDoNotDependOnWhichScreenRanBeforeAVisUiReload() {
        Map<String, Float> hubFirst = hub();
        Map<String, Float> resultSecond = result();
        reloadVisUi();
        Map<String, Float> resultFirst = result();
        Map<String, Float> hubSecond = hub();
        assertFalse(hubFirst.isEmpty(), "the hub has labels");
        assertFalse(resultFirst.isEmpty(), "the result has labels");
        assertEquals(hubFirst, hubSecond, "hub label widths before and after a VisUI reload");
        assertEquals(resultSecond, resultFirst, "result label widths before and after a VisUI reload");
    }
}
