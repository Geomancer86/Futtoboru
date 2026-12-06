package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.TestMatchSeries;
import com.rndmodgames.futtoboru.data.TestMatchTie;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.SecondDivision;
import com.rndmodgames.futtoboru.engine.season.ThirdDivision;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-DIV3: fresh careers played through a season end with Third Division sections. 1925-26: both sections'
 * champions go up, the Second's bottom two go down, one to each section, the Second holds no re-election and each
 * section re-elects its bottom two; the sections are level 3 from the start and the Scottish League keeps its own 1.
 * FOUND-DIV3: 1919-20 run to June 1922: the Third Division founded in 1920, the North and South in 1921, and the
 * moves of 1920-21 (one up, one down) and 1921-22 (two and two); the Second's re-election ends with 1920-21.
 */
@Tag("slow")
class ThirdDivisionCareerTests extends BaseTest {

    @AfterEach
    void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame start(Futtoboru app, long seed, String seasonId, String clubId, boolean scotland) {
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if (seasonId.equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, seasonId + " is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1880, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        if (scotland) {
            selected.add(db.getCountryByDataId("scotland"));
        }
        return builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(england).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId(clubId)).seed(seed));
    }

    private static void runTo(Futtoboru app, SaveGame game, LocalDateTime stop) {
        FuttoboruGameEngine engine = app.getGameEngine();
        for (int step = 0; step < 4000 && game.getGameDate().isBefore(stop); step++) {
            for (Message m : game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
        }
        assertFalse(game.getGameDate().isBefore(stop), "reached " + game.getGameDate());
    }

    private static CompetitionEdition edition(League league, int year) {
        for (CompetitionEdition e : league.getEditions()) {
            if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == year
                    && DatabaseLoader.getInstance().isPlayEdition(e)) {
                return e;
            }
        }
        return null;
    }

    private static Long champion(CompetitionEdition e) {
        return e.getFinalStandings().get(0).getClubId();
    }

    private static List<Long> bottom(CompetitionEdition e, int n) {
        List<LeagueStandingRow> t = e.getFinalStandings();
        List<Long> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(t.get(t.size() - 1 - i).getClubId());
        }
        return out;
    }

    @Test
    void the1925CareerMovesClubsBetweenTheSecondAndBothSections() {
        Futtoboru app = new Futtoboru(1926L);
        SaveGame game = start(app, 1926L, "1925-26", "stockport-county", true);
        runTo(app, game, LocalDateTime.of(1925, 8, 15, 0, 0)); // the leagues are made by their creation scripts
        League second = SecondDivision.of(game);
        League north = Leagues.byDataId(game, "football-league-third-north");
        League south = Leagues.byDataId(game, "football-league-third-south");
        League scots = Leagues.byDataId(game, "scottish-league");
        assertNotNull(second);
        assertNotNull(north);
        assertNotNull(south);
        assertEquals(3, north.getLevel(), "level from the competition record at the start");
        assertEquals(3, south.getLevel());
        assertEquals(2, Leagues.levelOf(game, second));
        assertNotNull(scots, "Scotland selected");
        assertEquals(1, scots.getLevel(), "the Scottish League keeps the top of its own pyramid");
        assertEquals(Integer.valueOf(1), Leagues.pyramidLevel("scottish-league"), "C2-17: level 1 of scotland-sl, not the English pyramid's");

        runTo(app, game, LocalDateTime.of(1926, 6, 20, 0, 0));

        CompetitionEdition sd = edition(second, 1925);
        CompetitionEdition n = edition(north, 1925);
        CompetitionEdition s = edition(south, 1925);
        assertFalse(sd.getFinalStandings().isEmpty() || n.getFinalStandings().isEmpty()
                || s.getFinalStandings().isEmpty(), "the three tables are final");
        TestMatchSeries moves = sd.getTestMatches();
        assertNotNull(moves, "the Second-Third moves were made");
        assertTrue(moves.isAutomatic() && moves.isApplied());
        assertEquals(2, moves.getTies().size());
        List<Long> down = bottom(sd, 2);
        for (Long up : List.of(champion(n), champion(s))) {
            assertTrue(Leagues.lists(second, game.getClubById(up)), "a section's champion is in the Second");
        }
        List<League> went = new ArrayList<>();
        for (Long id : down) {
            Club c = game.getClubById(id);
            League now = Leagues.of(game, c);
            assertTrue(now == north || now == south, c.getName() + " went down to a section, not " + now);
            went.add(now);
        }
        assertTrue(went.contains(north) && went.contains(south), "one to each section");
        ReElection vote = sd.getReElection();
        assertTrue(vote == null || vote.getRetiringIds().isEmpty(), "no re-election for the Second from 1920-21");
        for (CompetitionEdition e : List.of(n, s)) {
            assertNotNull(e.getReElection(), "the section's bottom two seek re-election");
            assertEquals(2, e.getReElection().getRetiringIds().size());
        }
        CompetitionEdition next = edition(second, 1926);
        assertNotNull(next, "the Second's 1926-27 season");
        assertEquals(22, next.getParticipantClubsIds().size());
        assertTrue(next.getParticipantClubsIds().containsAll(List.of(champion(n), champion(s))));
        for (TestMatchTie t : moves.getTies()) {
            assertFalse(next.getParticipantClubsIds().contains(t.getFirstClubId()));
        }
        assertEquals(1, Leagues.levelOf(game, scots), "Scotland's level unchanged after the season");
        assertTrue(Leagues.inTwoLeagues(game).isEmpty());
    }

    /**
     * FOUND-DIV3: a fresh 1919-20 career founds the Third Division on 1 June 1920 (22 clubs), makes the one-up
     * one-down move after 1920-21, founds the North and turns the Third into the South on 1 June 1921, and makes the
     * two-up two-down moves after 1921-22. The Second's re-election ends with 1920-21.
     */
    @Test
    void the1919CareerFoundsTheThirdDivisionAndItsSections() {
        Futtoboru app = new Futtoboru(1920L);
        SaveGame game = start(app, 1920L, "1919-20", "huddersfield-town", false);

        runTo(app, game, LocalDateTime.of(1920, 6, 3, 0, 0));
        League second = SecondDivision.of(game);
        assertNotNull(second);
        CompetitionEdition sd19 = edition(second, 1919);
        ReElection v19 = sd19.getReElection();
        assertNotNull(v19, "the 1920 meeting still re-elected the Second's bottom clubs");
        assertEquals(4, v19.getRetiringIds().size());
        League third = Leagues.byDataId(game, "football-league-third");
        assertNotNull(third, "the Third Division founded on 1 June 1920");
        assertEquals(3, Leagues.levelOf(game, third));
        assertEquals(22, third.getLeagueClubs().size(), "22 clubs");
        CompetitionEdition t20 = edition(third, 1920);
        assertNotNull(t20, "its 1920-21 season");
        assertEquals(22, t20.getParticipantClubsIds().size());
        CompetitionEdition sd20 = edition(second, 1920);
        assertNotNull(sd20, "the Second's 1920-21, made after the founding");
        assertEquals(22, sd20.getParticipantClubsIds().size());
        for (Long id : sd20.getParticipantClubsIds()) {
            assertFalse(t20.getParticipantClubsIds().contains(id), "no club in both");
        }
        assertTrue(Leagues.inTwoLeagues(game).isEmpty());

        runTo(app, game, LocalDateTime.of(1921, 5, 31, 0, 0));
        assertFalse(sd20.getFinalStandings().isEmpty() || t20.getFinalStandings().isEmpty(), "both tables final");
        ReElection v20 = sd20.getReElection();
        assertTrue(v20 == null || v20.getRetiringIds().isEmpty(), "no re-election for the Second from 1920-21");
        TestMatchSeries moves20 = sd20.getTestMatches();
        assertNotNull(moves20, "the Second-Third moves were made");
        assertTrue(moves20.isApplied());
        assertEquals(1, moves20.getTies().size(), "1920-21: one up, one down");
        Club up20 = game.getClubById(champion(t20));
        Club down20 = game.getClubById(bottom(sd20, 1).get(0));
        assertTrue(Leagues.lists(second, up20), "the Third's champion is in the Second");
        assertTrue(Leagues.lists(third, down20), "the Second's bottom club went down to the Third");

        runTo(app, game, LocalDateTime.of(1921, 6, 20, 0, 0));
        League north = Leagues.byDataId(game, "football-league-third-north");
        League south = Leagues.byDataId(game, "football-league-third-south");
        assertNotNull(north, "the North founded on 1 June 1921");
        assertSame(third, south, "the Third became the South");
        assertNull(Leagues.byDataId(game, "football-league-third"));
        assertEquals(3, Leagues.levelOf(game, north));
        assertEquals(3, Leagues.levelOf(game, south));
        assertTrue(Leagues.lists(north, down20), "the club relegated in 1921 plays in the North (Stockport's place)");
        // a founder the career kept in a higher division (Lincoln re-elected in 1920, Grimsby promoted) stays there
        int higher = 0;
        for (String id : List.of("grimsby-town", "lincoln-city", "stockport-county")) {
            League in = Leagues.of(game, DatabaseLoader.getInstance().getClubByDataId(id));
            if (in != null && in != north && Leagues.levelOf(game, in) < 3) {
                higher++;
            }
        }
        assertTrue(north.getLeagueClubs().size() >= 20 - higher && north.getLeagueClubs().size() <= 20,
                north.getLeagueClubs().size() + " clubs in the North, " + higher + " founders kept above");
        assertEquals(22, south.getLeagueClubs().size(), "22 clubs in the South");
        CompetitionEdition n21 = edition(north, 1921);
        CompetitionEdition s21 = edition(south, 1921);
        assertNotNull(n21);
        assertNotNull(s21, "the South's 1921-22, made after the split");
        assertEquals(north.getLeagueClubs().size(), n21.getParticipantClubsIds().size());
        assertEquals(22, s21.getParticipantClubsIds().size());
        assertTrue(Leagues.inTwoLeagues(game).isEmpty());

        runTo(app, game, LocalDateTime.of(1922, 6, 20, 0, 0));
        CompetitionEdition sd21 = edition(second, 1921);
        assertFalse(sd21.getFinalStandings().isEmpty() || n21.getFinalStandings().isEmpty()
                || s21.getFinalStandings().isEmpty(), "the three tables are final");
        TestMatchSeries moves21 = sd21.getTestMatches();
        assertNotNull(moves21, "the 1921-22 moves were made");
        assertTrue(moves21.isApplied());
        assertEquals(2, moves21.getTies().size(), "two up, two down");
        for (Long up : List.of(champion(n21), champion(s21))) {
            assertTrue(Leagues.lists(second, game.getClubById(up)), "a section's champion is in the Second");
        }
        List<League> went = new ArrayList<>();
        for (Long id : bottom(sd21, 2)) {
            League now = Leagues.of(game, game.getClubById(id));
            assertTrue(now == north || now == south, "went down to a section, not " + now);
            went.add(now);
        }
        assertTrue(went.contains(north) && went.contains(south), "one to each section");
        assertEquals(2, Leagues.levelOf(game, second));
        assertTrue(Leagues.inTwoLeagues(game).isEmpty());
    }
}
