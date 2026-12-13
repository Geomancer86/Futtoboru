package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.recruitment.FairOfferView;
import com.rndmodgames.futtoboru.tables.recruitment.SigningForm;
import com.rndmodgames.futtoboru.tables.recruitment.SigningView;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.CardFlow;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-31, headless on the real Player page: the signing negotiation of a free man (the terms form in cards: the deal
 * with its era form and the man and the clubs as links, the terms, his view and the club's view as words with stars and
 * why lines, the offer with its consequence note and a clear walk-away) and of another club's man (the era's form of the
 * deal, the man and his club as links), in the 1888-89 save, Liverpool 1965 and Boca 1965 at 1920x1080, 2560x1440,
 * 3840x2160 and 1280x720.
 */
@Tag("slow")
class Uxp31LayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private void bind(Career1965 run) {
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
    }

    private void show(Player man) {
        EntityLink.openPlayer(screen.menuManager, man);
        frame();
        assertEquals(GameScreenId.PLAYER_DETAIL, current());
    }

    private Player freeMan() {
        Club club = game.getCurrentClub();
        String region = CandidatePools.homeRegionOf(game, club).dataId();
        for (Candidate c : CandidatePools.inRegion(game, region)) {
            Player p = c.getPlayer();
            if (p != null && p.getPerson() != null && p.getPerson().getCurrentClubId() == null) {
                return p;
            }
        }
        return null;
    }

    private Player theirs() {
        for (Club c : game.getAllClubs()) {
            if (c != game.getCurrentClub() && c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                return c.getPlayers().get(0);
            }
        }
        throw new AssertionError("another club's man");
    }

    private void use(String where, int width) {
        Actor panel = screen.contentPanel();
        float top = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
        StringBuilder gaps = new StringBuilder();
        int use = ScreenUsageTest.usePercent(stage().getRoot(), stage().getWidth(), top, gaps);
        if (width == 1920 || width == 3840) {
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT, where + ": uses " + use + "% gaps" + gaps);
        } else if (width == 2560) {
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT_1440, where + ": uses " + use + "% gaps" + gaps);
        }
    }

    private void common(String where, int[] size) {
        assertFalse(text(stage().getRoot()).contains("uxp31_"), where + ": a raw key");
        assertFits(where);
        noErrors(where);
        use(where, size[0]);
    }

    private void pass(String who) {
        Player other = theirs();
        Player free = freeMan();
        for (int[] size : WINDOWS) {
            String where = who + " " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);

            // another club's man: the era's form of the deal, and he and his club are links
            show(other);
            Actor era = find(SigningForm.ERA_FORM);
            assertNotNull(era, where + ": the era's form");
            assertTrue(text(era).length() > 20, where + ": the era's form says something");
            assertTrue(visible(stage().getRoot(), EntityLink.class).stream()
                    .anyMatch(l -> l.getText().toString().contains(other.getPerson().getLastname())), where + ": the man is a link");
            assertFalse(text(stage().getRoot()).contains("uxp31_"), where + ": a raw key"); // the Target page layout is the Player page's (UXP-03)
            common(where + " other", size); // UXP-29b: the usage floor holds on another club's man

            if (free == null) {
                continue;
            }
            // a free man: begin the talks, the terms form in cards
            show(free);
            VisTextButton begin = find(SigningView.BEGIN);
            assertNotNull(begin, where + ": begin");
            if (begin.isDisabled()) {
                continue; // the era gates say why; the form is not reachable on this date
            }
            press(begin);
            frame();
            assertNotNull(find(SigningForm.PAGE), where + ": the form page");
            assertFalse(visible(stage().getRoot(), CardFlow.class).isEmpty(), where + ": cards in a card flow");
            assertNotNull(find("signing-deal-card"), where);
            assertNotNull(find(SigningForm.ERA_FORM), where + ": the era's form in the deal");
            assertNotNull(find(SigningForm.DEAL_LINE), where + ": the deal line");
            assertNotNull(find(FairOfferView.ODDS), where + ": his view");
            assertTrue(text(find(SigningForm.VIEWS_MAN)).length() > 10, where + ": his view in words");
            assertTrue(text(find(SigningForm.VIEWS_CLUB)).length() > 10, where + ": the club's view in words");
            assertNotNull(find(SigningForm.NOTE), where + ": the consequence note");
            assertTrue(text(find(SigningForm.NOTE)).contains(free.getPerson().getName()) || text(find(SigningForm.NOTE)).length() > 20,
                    where + ": the note: " + text(find(SigningForm.NOTE)));
            assertNotNull(find(SigningForm.SEND), where + ": offer these terms");
            VisTextButton walk = find(SigningForm.WALK);
            assertNotNull(walk, where + ": walk away");
            assertEquals(LanguageModLoader.getValue("uxp31_walk"), walk.getText().toString(), where);
            assertTrue(visible(stage().getRoot(), EntityLink.class).stream().anyMatch(l -> l.getText().toString()
                    .contains(game.getCurrentClub().getName())), where + ": the club is a link");
            common(where + " free", size);
            press(walk);
            frame();
            assertNotNull(find(SigningView.BEGIN), where + ": walking away goes back to the start");
        }
    }

    @Test
    void autumn1888() {
        loadTheSave();
        pass("1888");
    }

    @Test
    void liverpool1965() {
        bind(Career1965.start());
        pass("1965 England");
    }

    @Test
    void boca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        pass("1965 Argentina");
    }
}
