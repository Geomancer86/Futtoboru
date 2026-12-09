package com.rndmodgames.futtoboru.tables.schedule;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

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
import com.rndmodgames.futtoboru.engine.travel.Tours;
import com.rndmodgames.futtoboru.engine.travel.TravelRules;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TOUR-01, headless: the tour card on the Schedule screen fits the window at 1280x720 and 2560x1440; in May of a tour
 * year it shows the invitation with Accept, accepting books the tour and shows the friendlies, and out of the window
 * the card stays out of the way.
 */
@Tag("slow") // a new game: over 2 s
class TourCardLayoutTest extends BaseTest {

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
        application.setSeed(1904L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        club.setStature(60.0);
        club.setClubBalance(new BigDecimal("5000"));
        club.getScheduledMatches().clear();
        club.getProposedMatches().clear();
        TravelRules rules = TravelRules.CODE;
        game.setGameDate(LocalDateTime.of(1904, 11, 2, 9, 0));
        assertFalse(new TourCard(game, club, rules, null).isVisible(), "nothing to show out of the window");
        game.setGameDate(LocalDateTime.of(1904, 5, 2, 9, 0));
        Stage stage = stage(w, h);
        try {
            TourCard card = new TourCard(game, club, rules, null);
            assertTrue(card.isVisible());
            stage.addActor(card);
            card.pack();
            validate(stage.getRoot());
            assertTrue(inside(card, w), "the card inside the window at " + w + "x" + h + ": " + card.getWidth());
            assertNotNull(stage.getRoot().findActor(TourCard.OFFER_NAME), "the invitation");
            VisTextButton accept = stage.getRoot().findActor(TourCard.ACCEPT_NAME);
            assertNotNull(accept, "an Accept button");
            accept.toggle();
            card.pack();
            validate(stage.getRoot());
            assertNotNull(Tours.open(club), "booked from the card");
            assertNull(stage.getRoot().findActor(TourCard.ACCEPT_NAME), "no second Accept");
            assertNotNull(stage.getRoot().findActor(TourCard.GAMES_NAME), "the friendlies are listed");
            assertTrue(inside(card, w), "still inside after booking");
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
