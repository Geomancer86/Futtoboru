package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.FixtureOffer;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyReach;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData;

/**
 * FIX-ARG-MATCHDAY: the Lomas Athletic secretary of an Argentina 1893 career started on the default New Career path
 * plays day by day from January into late May: every match day has a match the preview opens and the day goes on after
 * it (the real-UI tour stood still on 15 April), and no friendly or fixture offer of any club crosses the ocean (Lomas
 * wrote to Celtic; Celtic accepted).
 */
@Tag("slow")
class ArgentinaMatchDayTests extends BaseTest {

    private static final long SEED = 1893L;

    static final List<String> stuck = new ArrayList<>();
    static final List<String> foreign = new ArrayList<>();
    static int matchDays;
    static LocalDate reached;
    static List<Club> lomasOpponents = new ArrayList<>();

    @BeforeAll
    static void play() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if ("1893".equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, "1893 is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        List<Country> selected = builder.defaultCountries(season, builder.countries(season));
        NewCareerChoices choices = new NewCareerChoices().season(season).countries(selected);
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1860, 7, 14, 0, 0));
        owner.setCountry(choices.startingCountry());
        SaveGame game = builder.start(choices.manager(owner).profession(db.getProfessionByDataId(Profession.SECRETARY))
                .club(db.getClubByDataId("lomas-athletic")).seed(SEED));
        FuttoboruGameEngine engine = app.getGameEngine();
        Club lomas = game.getCurrentClub();
        LocalDate stop = LocalDate.of(1893, 5, 25);
        for (int step = 0; step < 300 && game.getGameDate().toLocalDate().isBefore(stop); step++) {
            for (Message m : game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            LocalDateTime before = game.getGameDate();
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                matchDays++;
                Match open = MatchPreviewData.previewMatch(lomas, before.toLocalDate(), null);
                if (open == null || game.getClubById(open.getHomeClubId()) == null
                        || game.getClubById(open.getAwayClubId()) == null) {
                    stuck.add(before + ": match day, no match the preview opens");
                }
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
            if (!game.getGameDate().isAfter(before) && engine.getNextGameAction() != FuttoboruGameEngine.DRAW_ACTION) {
                stuck.add(before + ": the day did not move (action " + engine.getNextGameAction() + ")");
                break;
            }
        }
        reached = game.getGameDate().toLocalDate();
        for (Club c : game.getAllClubs()) {
            if (c == null || c.getScheduledMatches() == null) {
                continue;
            }
            for (Match m : c.getScheduledMatches()) {
                if (!FriendlyArranger.isFriendly(m)) {
                    continue;
                }
                Club h = game.getClubById(m.getHomeClubId());
                Club a = game.getClubById(m.getAwayClubId());
                if (!FriendlyReach.withinReach(h, a)) {
                    foreign.add(m.getMatchDateTime() + " " + h.getName() + " v " + a.getName());
                }
                if (c == lomas) {
                    lomasOpponents.add(h == lomas ? a : h);
                }
            }
        }
        for (FixtureOffer o : game.getFixtureOffers()) {
            Club from = game.getClubById(o.getFromClubId());
            Club to = game.getClubById(o.getToClubId());
            if (!FriendlyReach.withinReach(from, to)) {
                foreign.add("offer " + from.getName() + " to " + to.getName());
            }
        }
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void everyMatchDayOpensAndTheSeasonRunsIntoMay() {
        assertTrue(stuck.isEmpty(), "stuck: " + stuck);
        assertTrue(matchDays >= 3, "Lomas plays its April friendlies and May league matches: " + matchDays);
        assertTrue(!reached.isBefore(LocalDate.of(1893, 5, 25)), "past 15 April into late May: " + reached);
    }

    @Test
    void noFriendlyCrossesTheOcean() {
        assertTrue(foreign.isEmpty(), "friendlies and offers out of reach: " + foreign);
        for (Club c : lomasOpponents) {
            assertTrue("argentina".equals(c.getCountry().getDataId()) || "uruguay".equals(c.getCountry().getDataId()),
                    "Lomas's friendly partner " + c.getName() + " of " + c.getCountry().getDataId());
        }
    }
}
