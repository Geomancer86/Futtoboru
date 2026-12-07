package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder.SeasonOption;

/**
 * START65-13, headless: the "laws of the day" line of a 1965-66 season card fits its card width inside the stage at
 * 1280x720 and 960x540 and is not clipped; a 1888 card has none (New Game lists the 1965-66 card since START65-UNHIDE).
 */
class NewCareerSeasonLawsLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static boolean loadedVisUi;

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void dropGl() {
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        Gdx.gl = null;
        Gdx.gl20 = null;
    }

    private static Object defaultOf(Class<?> type) {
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
        if (type == double.class) {
            return 0d;
        }
        if (type == String.class) {
            return "";
        }
        return null;
    }

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        return new Stage(new ScreenViewport(), batch);
    }

    private static SeasonOption option(LocalDateTime start) {
        return new SeasonOption(null, "x", null, start, null, 1, null);
    }

    @Test
    void theLawsLineFitsItsCardAndIsNotClipped() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            assertNull(screen.lawsLine(option(LocalDateTime.of(1888, 9, 8, 9, 0))), "nothing new in 1888");
            Label first = screen.lawsLine(option(LocalDateTime.of(1965, 8, 21, 9, 0)));
            assertNotNull(first);
            String text = first.getText().toString();
            assertTrue(text.startsWith("Laws of the day:") && text.contains("injured man"), text);
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                Stage stage = stage();
                VisTable card = new VisTable();
                card.setFillParent(true);
                card.top().left();
                Label copy = screen.lawsLine(option(LocalDateTime.of(1965, 8, 21, 9, 0)));
                card.add(copy).width(size[0] / 3f).left().row();
                stage.addActor(card);
                stage.getViewport().update(size[0], size[1], true);
                for (int i = 0; i < 6; i++) {
                    validate(stage.getRoot());
                }
                Vector2 low = copy.localToStageCoordinates(new Vector2(0, 0));
                Vector2 high = copy.localToStageCoordinates(new Vector2(copy.getWidth(), copy.getHeight()));
                assertTrue(low.x >= -EPS && high.x <= size[0] + EPS, size[0] + ": across " + low.x + ".." + high.x);
                assertTrue(low.y >= -EPS && high.y <= size[1] + EPS, size[0] + ": down " + low.y + ".." + high.y);
                assertTrue(copy.getPrefHeight() <= copy.getHeight() + EPS, size[0] + ": the line is not clipped");
            }
        } finally {
            screen.dispose();
        }
    }

    private static void validate(Actor actor) {
        if (actor instanceof Layout) {
            ((Layout) actor).validate();
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                validate(child);
            }
        }
    }
}
