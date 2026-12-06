package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/** ARG-AI, headless: the card of the league played abroad lists its table, champions and the real/simulated label inside 1280x720. */
@Tag("slow")
class ForeignLeagueCardLayoutTest extends BaseTest {

    private static Object dflt(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == float.class) {
            return 0f;
        }
        if (type == long.class) {
            return 0L;
        }
        return null;
    }

    private static void validate(Actor a) {
        if (a instanceof Layout) {
            ((Layout) a).validate();
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                validate(c);
            }
        }
    }

    private static boolean hasText(Actor a, String part) {
        if (a instanceof Label && ((Label) a).getText().toString().contains(part)) {
            return true;
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                if (hasText(c, part)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void theCardShowsTheRealAndTheSimulatedSeasonInTheWindow() {
        NoGl.install();
        boolean loadedVisUi = false;
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(1280, 720, true);
        try {
            if (!VisUI.isLoaded()) {
                VisUI.load(Gdx.files.internal("skin/tixel.json"));
                loadedVisUi = true;
            }
            AtomicInteger picked = new AtomicInteger();
            VisTable real = ForeignLeagueCard.build(LocalDate.of(1894, 6, 1), 7L, 1893, picked::set);
            stage.addActor(real);
            validate(stage.getRoot());
            assertEquals(ForeignLeagueCard.NAME, real.getName());
            assertTrue(hasText(real, "Lomas Athletic"));
            assertTrue(hasText(real, "Champions"), "the season is over");
            assertTrue(real.getWidth() <= 1280 && real.getHeight() <= 720, real.getWidth() + "x" + real.getHeight());
            VisTextButton next = real.findActor(ForeignLeagueCard.NEXT);
            assertNotNull(next);
            assertTrue(!next.isDisabled(), "1894 has opened");
            VisTextButton prev = real.findActor(ForeignLeagueCard.PREV);
            assertTrue(prev.isDisabled(), "1893 is the first season");

            VisTable sim = ForeignLeagueCard.build(LocalDate.of(1956, 6, 30), 7L, 1956, picked::set);
            stage.clear();
            stage.addActor(sim);
            validate(stage.getRoot());
            assertTrue(hasText(sim, "simulated"), "a generated season is labelled");
            assertTrue(sim.getWidth() <= 1280 && sim.getHeight() <= 720, sim.getWidth() + "x" + sim.getHeight());
            VisTextButton back = sim.findActor(ForeignLeagueCard.PREV);
            assertTrue(!back.isDisabled());
        } finally {
            stage.dispose();
            if (loadedVisUi) {
                VisUI.dispose(false);
            }
            NoGl.uninstall();
        }
    }
}
