package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.tables.country.CountryScreenTable;
import com.rndmodgames.futtoboru.tables.draw.DrawTie;
import com.rndmodgames.futtoboru.tables.jobs.JobOfferScreenTable;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.CardFlow;
import com.rndmodgames.futtoboru.ui.EmptyState;

/**
 * UXP-29, headless: the job offer (the board's expectation in words, the club a link with its standing in words and
 * stars, the primary and the note saying what accepting does), the country page (the league he plays in as the primary,
 * leagues and clubs as links in a card flow) and the league and cup draws (the competition a link, the primary with its
 * why line, his own tie with the opponent's standing) in the 1888 save, Liverpool 1965 and Boca 1965 at 1920x1080,
 * 2560x1440, 3840x2160 and 1280x720.
 */
@Tag("slow")
class Uxp29LayoutTest extends SaveScreenHarness {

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

    /** the draw pages: the usage floor holds with the fixture list in columns of ties (UXP-29b) */
    private void noUse(String where, int[] size) {
        common(where, size);
    }

    private void common(String where, int[] size) {
        assertFalse(text(stage().getRoot()).contains("uxp29_"), where + ": a raw key");
        assertFits(where);
        noErrors(where);
        use(where, size[0]);
    }

    // ------------------------------------------------------------------------------------------ job offer

    private JobOffer offerFromAnotherClub() {
        Club own = game.getCurrentClub();
        Profession secretary = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        for (Club c : game.getAllClubs()) {
            if (c == own || c.getPlayers() == null || c.getPlayers().isEmpty()) {
                continue;
            }
            application.getClubStaffManager().leavePost(c, secretary);
            JobOpening opening = application.getJobManager().createJobOpening(c, secretary);
            if (opening != null) {
                return application.getJobManager().makeOffer(opening, game.getOwner());
            }
        }
        return null;
    }

    private void jobOfferPass(String who) {
        for (int[] size : WINDOWS) {
            String where = who + " empty offers " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.setActiveMainScreen(GameScreenId.JOB_OFFER);
            frame();
            assertNotNull(find(EmptyState.NAME), where + ": the empty state");
            assertNotNull(find(EmptyState.ACTION_NAME), where + ": it sends him to the job board");
        }
        JobOffer offer = offerFromAnotherClub();
        assertNotNull(offer, who + ": an offer");
        for (int[] size : WINDOWS) {
            String where = who + " offer " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.setActiveMainScreen(GameScreenId.JOB_OFFER);
            frame();
            VisTextButton accept = find(JobOfferScreenTable.NAME_ACCEPT);
            assertNotNull(accept, where + ": the primary");
            assertTrue(accept.getText().length() > 6 && !accept.getText().toString().startsWith("uxp29"), where);
            assertNotNull(find(JobOfferScreenTable.NAME_NOTE), where + ": what accepting does");
            assertTrue(text(find(JobOfferScreenTable.NAME_NOTE)).length() > 20, where + ": the note");
            assertNotNull(find(JobOfferScreenTable.NAME_EXPECT), where + ": the board's expectation");
            assertTrue(text(find(JobOfferScreenTable.NAME_EXPECT)).length() > 10, where + ": in words");
            assertTrue(find(JobOfferScreenTable.NAME_FLOW) instanceof CardFlow, where + ": cards in a flow");
            assertFalse(visible(stage().getRoot(), EntityLink.class).isEmpty(), where + ": the club is a link");
            common(where, size); // UXP-29b: the usage floor holds on the offers page
        }
    }

    // ------------------------------------------------------------------------------------------ country

    private void countryPass(String who) {
        Country country = game.getCurrentClub().getCountry();
        assertNotNull(country, who + ": his club's country");
        for (int[] size : WINDOWS) {
            String where = who + " country " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.setSelectedCountry(country);
            screen.menuManager.setActiveMainScreen(GameScreenId.COUNTRY);
            frame();
            assertNotNull(find(CountryScreenTable.LEAGUE_CARD_NAME), where + ": the league card");
            VisTextButton primary = find(CountryScreenTable.PRIMARY_NAME);
            assertNotNull(primary, where + ": the primary opens the league");
            assertNotNull(find(CountryScreenTable.WHY_NAME), where + ": why");
            assertTrue(find(CountryScreenTable.FLOW_NAME) instanceof CardFlow, where + ": cards in a flow");
            assertTrue(visible(stage().getRoot(), EntityLink.class).size() >= 3, where + ": leagues and clubs are links");
            common(where, size);
            if (size[0] == 1920) {
                press(primary);
                frame();
                assertTrue(current() == GameScreenId.LEAGUE_DETAIL
                        || current() != GameScreenId.COUNTRY, where + ": it opened the league: " + current());
            }
        }
    }

    // ------------------------------------------------------------------------------------------ draws

    private void leagueDrawPass(String who) {
        com.rndmodgames.futtoboru.data.League league = com.rndmodgames.futtoboru.engine.committee.CommitteeManager
                .leagueOf(game, game.getCurrentClub());
        assertNotNull(league, who + ": his league");
        for (int[] size : WINDOWS) {
            String where = who + " league draw " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.setSelectedLeague(league);
            screen.menuManager.setActiveMainScreen(GameScreenId.LEAGUE_DRAW);
            frame();
            assertNotNull(find(DrawTie.COMPETITION_NAME), where + ": the league is a link");
            assertNotNull(find(DrawTie.WHY_NAME), where + ": the why line");
            VisTextButton primary = find(DrawTie.PRIMARY_NAME);
            if (primary != null) {
                assertNull(find(DrawTie.TIE_NAME), where + ": no tie before the bag is opened");
                // UXP-29b: the bag card (clubs as links, the first match day) fills the page before the draw is made
                assertNotNull(find(com.rndmodgames.futtoboru.tables.draw.LeagueDrawScreenTable.BAG_NAME), where + ": the bag");
                assertTrue(visible(stage().getRoot(), EntityLink.class).size() >= 3, where + ": the clubs are links");
                assertFits(where);
                noErrors(where);
                use(where + " before the draw", size[0]);
                press(primary);
                frame();
            }
            if (find(EmptyState.NAME) == null) {
                assertNotNull(find(DrawTie.TIE_NAME), where + ": his own tie: " + text(stage().getRoot()));
                assertTrue(text(find(DrawTie.TIE_NAME)).contains(league.getName()) || text(find(DrawTie.TIE_NAME)).length() > 20,
                        where + ": the tie");
            }
            noUse(where, size);
        }
    }

    private void cupDrawPass(String who) {
        for (int[] size : WINDOWS) {
            String where = who + " cup draw " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.setActiveMainScreen(GameScreenId.CUP_DRAW);
            frame();
            if (current() != GameScreenId.CUP_DRAW) {
                return; // this world has no cup to draw: the menu sent him to the inbox
            }
            assertNotNull(find(DrawTie.COMPETITION_NAME), where + ": the cup is a link");
            VisTextButton primary = find(DrawTie.PRIMARY_NAME);
            if (primary != null) {
                assertNotNull(find(DrawTie.WHY_NAME), where + ": the why line");
                press(primary);
                frame();
            }
            noUse(where, size);
        }
    }

    private void all(String who) {
        jobOfferPass(who);
        countryPass(who);
        leagueDrawPass(who);
        cupDrawPass(who);
    }

    @Test
    void liverpool1965() {
        bind(Career1965.start());
        all("1965 England");
    }

    @Test
    void boca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        all("1965 Argentina");
    }

    @Test
    void autumn1888() {
        all("1888");
    }
}
