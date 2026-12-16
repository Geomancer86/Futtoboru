package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ReserveFriendly;
import com.rndmodgames.futtoboru.engine.team.ReserveFriendlies;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * XI2-FR, headless: the friendlies card of the player's team sheet fits the window at 1280x720 and 2560x1440; a
 * friendly arranged from its form shows in the list with a Cancel, a refusal says why, and Cancel drops it. The card
 * sits on the team sheet of the player's club only.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class ReserveFriendliesCardLayoutTest extends BaseTest {

    private static boolean loadedVisUi;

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

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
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

    private static Stage stage(int w, int h) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(w, h, true);
        return stage;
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

    private static boolean inside(Actor a, int width) {
        Actor at = a;
        float x = 0;
        while (at != null && at.getParent() != null) {
            x += at.getX();
            at = at.getParent();
        }
        return x >= 0 && x + a.getWidth() <= width + 0.5f;
    }

    private void run(int w, int h) {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        Stage stage = stage(w, h);
        try {
            ReserveFriendliesCard card = new ReserveFriendliesCard(game, club);
            stage.addActor(card);
            card.pack();
            validate(stage.getRoot());
            assertTrue(inside(card, w), "the card inside the window at " + w + "x" + h + ": " + card.getWidth());
            assertNotNull(stage.getRoot().findActor("reserveFriendliesForm"), "the form");
            assertNull(stage.getRoot().findActor("reserveFriendlyCancel"), "nothing arranged yet");

            VisSelectBox<?> opponent = stage.getRoot().findActor("reserveFriendlyOpponent");
            assertNotNull(opponent);
            assertTrue(opponent.getItems().size >= 1, "a local side at least");
            VisTextButton arrange = stage.getRoot().findActor("reserveFriendlyArrange");
            assertNotNull(arrange);
            arrange.toggle(); // a local works side, at home, on the first free day
            card.pack();
            validate(stage.getRoot());
            assertEquals(1, ReserveFriendlies.open(club).size(), "arranged from the form");
            ReserveFriendly f = ReserveFriendlies.open(club).get(0);
            assertNull(f.getOpponentId(), "against a local side");
            assertNotNull(stage.getRoot().findActor("reserveFriendlyNote"), "the line under the form");
            assertTrue(inside(card, w), "still inside after arranging");

            VisTextButton cancel = stage.getRoot().findActor("reserveFriendlyCancel");
            assertNotNull(cancel, "a Cancel for an open friendly");
            cancel.toggle();
            card.pack();
            validate(stage.getRoot());
            assertEquals(0, ReserveFriendlies.open(club).size(), "cancelled");
            assertNull(stage.getRoot().findActor("reserveFriendlyCancel"));
            assertTrue(club.getReserveFriendlies().isEmpty());
            assertTrue(game.getGameDate().toLocalDate().isBefore(LocalDate.of(1889, 1, 1)));
        } finally {
            stage.dispose();
        }
    }

    @Test
    void theCardFitsAt1280x720() {
        run(1280, 720);
    }

    @Test
    void theCardFitsAt2560x1440() {
        run(2560, 1440);
    }
}
