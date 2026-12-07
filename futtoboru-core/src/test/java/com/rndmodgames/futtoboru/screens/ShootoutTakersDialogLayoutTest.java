package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.tables.match.preview.ShootoutTakersDialog;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * ER66-09 (D46 headless): the shoot-out takers dialog builds and fits at 1280x720 and 960x540 with the eleven, its rows
 * are texts (not keys), the arrows move a man, the trainer's list puts the advice back and Done gives the order.
 */
@Tag("slow") // a headless application
class ShootoutTakersDialogLayoutTest {

    private static final int[][] SIZES = { { 1280, 720 }, { 960, 540 } };

    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void setUp() {
        Futtoboru application = new Futtoboru();
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
        GdxNativesLoader.load();
        previousGl = Gdx.gl;
        previousGraphics = Gdx.graphics;
        GL20 gl = HeadlessGl.fineGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Gdx.graphics = graphics;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void tearDown() {
        if (loadedVisUi) {
            VisUI.dispose();
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    private static List<Player> eleven() {
        List<Player> out = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            Player p = new Player();
            p.setId(200L + i);
            out.add(p);
        }
        return out;
    }

    private static String name(Player p) {
        return "Bartholomew Featherstonehaugh " + p.getId();
    }

    @Test
    void theTakersListFitsAndOrders() {
        for (int[] size : SIZES) {
            Stage stage = stageOf(size);
            try {
                List<Player> trainer = eleven();
                List<Player> current = new ArrayList<>(trainer);
                java.util.Collections.reverse(current); // a chosen order, not the trainer's
                AtomicReference<List<Long>> got = new AtomicReference<>();
                ShootoutTakersDialog dialog = new ShootoutTakersDialog(current, trainer,
                        ShootoutTakersDialogLayoutTest::name, got::set);
                dialog.show(stage);
                stage.act(0f);
                assertTrue(dialog.getWidth() <= stage.getWidth() + 1, "fits the width at " + size[0]);
                assertTrue(dialog.getHeight() <= stage.getHeight() + 1, "fits the height at " + size[1]);
                for (int i = 0; i < 11; i++) {
                    VisLabel row = dialog.findActor(ShootoutTakersDialog.ROW + i);
                    assertNotNull(row, "row " + i);
                    String text = row.getText().toString();
                    assertFalse(text.contains("er66_09"), "a text, not a key: " + text);
                    assertTrue(text.startsWith((i + 1) + "."), text);
                }
                VisTextButton up0 = dialog.findActor(ShootoutTakersDialog.UP + 0);
                assertTrue(up0.isDisabled(), "the first man cannot go up");

                dialog.findActor(ShootoutTakersDialog.DOWN + 0).fire(new ChangeListener.ChangeEvent());
                assertEquals(209L, dialog.ids().get(0), "moved down one");
                assertEquals(210L, dialog.ids().get(1));

                dialog.findActor(ShootoutTakersDialog.RESET).fire(new ChangeListener.ChangeEvent());
                assertEquals(200L, dialog.ids().get(0), "the trainer's list back");

                dialog.findActor(ShootoutTakersDialog.DONE).fire(new ChangeListener.ChangeEvent());
                assertNotNull(got.get(), "Done gives the order");
                assertEquals(11, got.get().size());
            } finally {
                stage.dispose();
            }
        }
    }

    private static Stage stageOf(int[] size) {
        UiScale.setSetting(size[0] <= 1280 ? UiScale.AUTO : 1f);
        UiScale.setSystemScale(1f);
        graphics.set(size[0], size[1]);
        Stage stage = new Stage(UiScale.newViewport());
        stage.getViewport().update(size[0], size[1], true);
        return stage;
    }
}
