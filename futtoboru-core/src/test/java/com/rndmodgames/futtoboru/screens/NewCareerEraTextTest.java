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

/** MENU-ERA (D31): a 1965 start card shows no 1888 text on any New Career step (headless). */
class NewCareerEraTextTest extends BaseTest {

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

    @Test
    void a1965CardShowsNo1888OnAnyStep() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            int pick = -1;
            for (int i = 0; i < screen.seasonOptions().size(); i++) {
                if ("1965-66".equals(screen.seasonOptions().get(i).season().getDataId())) {
                    pick = i;
                }
            }
            org.junit.jupiter.api.Assertions.assertTrue(pick >= 0, "the 1965-66 card");
            screen.pickSeasonAt(pick);
            java.util.List<String> found = new java.util.ArrayList<>();
            for (int step = 0; step < NewCareerScreen.STEPS; step++) {
                for (boolean newManager : new boolean[] { false, true }) {
                    screen.buildStepNow(step, newManager);
                    for (String line : SaveScreenHarness.text(screen.stage().getRoot()).split("\n")) {
                        if (line.contains("1888") && !line.matches("[0-9]+")) { // a bare number is the world seed
                            found.add("step " + step + (newManager ? " (new manager)" : "") + ": " + line);
                        }
                    }
                }
            }
            // the season step lists every card, 1888 included: only the steps after it are checked for the card's own text
            found.removeIf(f -> f.startsWith("step 0"));
            org.junit.jupiter.api.Assertions.assertTrue(found.isEmpty(), String.join("\n", found));
        } finally {
            screen.dispose();
        }
    }
}
