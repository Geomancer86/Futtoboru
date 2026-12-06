package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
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
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.FoundedLeague;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * FOUND-DIV3: the Third Division is founded by its data on 1 June 1920 (22 founders: 21 Southern League clubs and
 * Grimsby Town), the Third Division North on 1 June 1921 (20) and the Third Division South takes the Third over the
 * same day (Aberdare Athletic and Charlton Athletic join). Founders not in a 1919-20 world are made from their records
 * with men signed by rule; a founder still in a higher division stays there. A 1925-26 start never founds the old
 * Third Division again.
 */
@Tag("slow")
class ThirdDivisionFoundingTests extends BaseTest {

    @AfterEach
    void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    static SaveGame start(Futtoboru app, long seed, String seasonId, String clubId) {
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
        return builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(england).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId(clubId)).seed(seed));
    }

    static void runTo(Futtoboru app, SaveGame game, LocalDateTime stop) {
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
    }

    private static FoundedLeague founded(DatabaseLoader db, String id) {
        for (FoundedLeague f : db.getFoundedLeagues()) {
            if (id.equals(f.competitionDataId())) {
                return f;
            }
        }
        return null;
    }

    @Test
    void theFoundingRecordsComeFromTheSourcedTables() {
        Futtoboru app = new Futtoboru(1920L);
        start(app, 1920L, "1919-20", "huddersfield-town");
        DatabaseLoader db = DatabaseLoader.getInstance();
        FoundedLeague third = founded(db, "football-league-third");
        FoundedLeague north = founded(db, "football-league-third-north");
        FoundedLeague south = founded(db, "football-league-third-south");
        assertEquals(LocalDateTime.of(1920, 6, 1, 0, 0), third.founded());
        assertEquals(22, third.founders().size());
        assertTrue(third.founders().contains("grimsby-town") && third.founders().contains("crystal-palace"));
        assertEquals(LocalDateTime.of(1921, 6, 1, 0, 0), north.founded());
        assertEquals(20, north.founders().size());
        assertTrue(north.founders().containsAll(List.of("grimsby-town", "stockport-county", "rochdale")));
        assertEquals("football-league-third", south.replaces());
        assertEquals(List.of("aberdare-athletic", "charlton-athletic"), south.founders());
        assertTrue(LeagueFoundingDay.replacedBy(db, "football-league-third", LocalDateTime.of(1925, 8, 1, 0, 0)));
        assertFalse(LeagueFoundingDay.replacedBy(db, "football-league-third", LocalDateTime.of(1921, 5, 31, 0, 0)));
        assertFalse(db.entersLater("southampton"), "an English club outside the League stays in the 1919-20 world");
    }

    @Test
    void the1920And1921FoundingsInA1919Career() {
        Futtoboru app = new Futtoboru(1920L);
        SaveGame g = start(app, 1920L, "1919-20", "huddersfield-town");
        runTo(app, g, LocalDateTime.of(1919, 9, 2, 0, 0)); // the leagues are made by their creation scripts
        DatabaseLoader db = DatabaseLoader.getInstance();
        LeagueFoundingDay.Context ctx = new LeagueFoundingDay.Context(g, db, Futtoboru.randomOf(app), null);
        League second = SecondDivision.of(g);
        assertNotNull(second);
        Club grimsby = db.getClubByDataId("grimsby-town");
        Club southampton = db.getClubByDataId("southampton");
        assertTrue(Leagues.lists(second, grimsby));
        assertNotNull(g.getClubById(southampton.getId()), "a Southern League club is in the 1919-20 world");
        assertNull(db.getClubByDataId("swansea-town"), "no squad in the 1919-20 data");

        g.setGameDate(LocalDateTime.of(1920, 5, 20, 0, 0));
        assertTrue(LeagueFoundingDay.holdsNextSeason(g, db, second, g.getGameDate()),
                "the Second's 1920-21 waits: a founder (Grimsby) is listed in it");
        assertFalse(LeagueFoundingDay.holdsNextSeason(g, db, Leagues.topOf(g, Leagues.ENGLAND_FL), g.getGameDate()));
        assertTrue(LeagueFoundingDay.daily(ctx, LocalDateTime.of(1920, 5, 31, 0, 0)).isEmpty(), "not before its day");

        Leagues.leave(second, grimsby); // Grimsby voted out of the Second at the 1920 meeting, as in history
        g.setGameDate(LocalDateTime.of(1920, 6, 1, 0, 0));
        int clubs = g.getAllClubs().size();
        List<League> made = LeagueFoundingDay.daily(ctx, g.getGameDate());
        assertEquals(1, made.size());
        League third = made.get(0);
        assertSame(third, Leagues.byDataId(g, "football-league-third"));
        assertEquals(3, Leagues.levelOf(g, third));
        assertEquals(22, third.getLeagueClubs().size());
        assertTrue(Leagues.lists(third, grimsby) && Leagues.lists(third, southampton));
        assertEquals(clubs + 7, g.getAllClubs().size(), "the seven founders without a 1919-20 squad enter the world");
        Club swansea = db.getClubByDataId("swansea-town");
        assertNotNull(swansea, "made from its record");
        assertSame(swansea, g.getClubById(swansea.getId()));
        assertNotNull(swansea.getStadium(), "its ground from the data");
        assertEquals("vetch-field", swansea.getStadium().getDataId());
        assertTrue(swansea.getPlayers().size() >= 11, swansea.getPlayers().size() + " men signed by the rule");
        assertEquals(swansea.getPlayers().size(), swansea.getPlayerContracts().size());
        assertNotNull(swansea.getCommittee());
        CompetitionEdition first = third.getEditions().get(0);
        assertEquals(1920, first.getStartDate().getYear());
        assertEquals(22, first.getParticipantClubsIds().size());
        assertFalse(swansea.getScheduledMatches().isEmpty(), "fixtures for 1920-21");
        assertTrue(LeagueFoundingDay.daily(ctx, LocalDateTime.of(1920, 6, 2, 0, 0)).isEmpty(), "founded once");
        assertFalse(LeagueFoundingDay.holdsNextSeason(g, db, second, g.getGameDate()));
        assertTrue(Leagues.inTwoLeagues(g).isEmpty());

        // 1921: the North founded, the South takes the Third over
        g.setGameDate(LocalDateTime.of(1921, 5, 20, 0, 0));
        assertTrue(LeagueFoundingDay.holdsNextSeason(g, db, third, g.getGameDate()), "the Third waits for the split");
        g.setGameDate(LocalDateTime.of(1921, 6, 1, 0, 0));
        made = LeagueFoundingDay.daily(ctx, g.getGameDate());
        assertEquals(2, made.size());
        League north = Leagues.byDataId(g, "football-league-third-north");
        League south = Leagues.byDataId(g, "football-league-third-south");
        assertNotNull(north);
        assertSame(third, south, "the South is the Third renamed, its editions kept");
        assertNull(Leagues.byDataId(g, "football-league-third"));
        assertEquals("Football League Third Division South", south.getName());
        assertEquals(3, Leagues.levelOf(g, north));
        assertEquals(3, Leagues.levelOf(g, south));
        assertTrue(Leagues.lists(north, grimsby), "Grimsby transferred to the North");
        Club stockport = db.getClubByDataId("stockport-county");
        assertTrue(Leagues.lists(second, stockport), "Stockport not relegated in this career: it stays");
        assertTrue(Leagues.lists(second, db.getClubByDataId("lincoln-city")), "never voted out here: it stays");
        assertEquals(18, north.getLeagueClubs().size(), "20 founders, Stockport and Lincoln still in the Second");
        assertEquals(23, south.getLeagueClubs().size(), "22, Grimsby gone, Aberdare and Charlton in");
        assertTrue(Leagues.lists(south, db.getClubByDataId("aberdare-athletic")));
        assertEquals(LocalDate.of(1921, 8, 27).getYear(), north.getEditions().get(0).getStartDate().getYear());
        assertEquals(2, ThirdDivision.sections(g).size());
        assertTrue(Leagues.inTwoLeagues(g).isEmpty());
        assertTrue(LeagueFoundingDay.daily(ctx, LocalDateTime.of(1921, 6, 2, 0, 0)).isEmpty(), "founded once");
    }

    @Test
    void aFounderInAHigherDivisionStaysAndAClubVotedOutTakesItsPlace() {
        Futtoboru app = new Futtoboru(1920L);
        SaveGame g = start(app, 1920L, "1919-20", "huddersfield-town");
        runTo(app, g, LocalDateTime.of(1919, 9, 2, 0, 0));
        DatabaseLoader db = DatabaseLoader.getInstance();
        LeagueFoundingDay.Context ctx = new LeagueFoundingDay.Context(g, db, Futtoboru.randomOf(app), null);
        League second = SecondDivision.of(g);
        Club grimsby = db.getClubByDataId("grimsby-town");
        g.setGameDate(LocalDateTime.of(1920, 6, 1, 0, 0));
        League third = LeagueFoundingDay.daily(ctx, g.getGameDate()).get(0);
        assertTrue(Leagues.lists(second, grimsby), "re-elected in this career: Grimsby stays in the Second");
        assertFalse(Leagues.lists(third, grimsby));
        assertEquals(21, third.getLeagueClubs().size(), "nobody came down from the Second here");
    }

    @Test
    void a1925StartNeverFoundsTheOldThirdDivisionAgain() {
        Futtoboru app = new Futtoboru(1926L);
        SaveGame g = start(app, 1926L, "1925-26", "stockport-county");
        runTo(app, g, LocalDateTime.of(1925, 8, 15, 0, 0));
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertNull(Leagues.byDataId(g, "football-league-third"), "taken over by the South in 1921");
        assertEquals(1, Leagues.all(g).stream()
                .filter(l -> "football-league-third-north".equals(Leagues.dataIdOf(g, l))).count());
        assertEquals(1, Leagues.all(g).stream()
                .filter(l -> "football-league-third-south".equals(Leagues.dataIdOf(g, l))).count());
        LeagueFoundingDay.Context ctx = new LeagueFoundingDay.Context(g, db, Futtoboru.randomOf(app), null);
        assertTrue(LeagueFoundingDay.atStart(ctx).isEmpty());
        assertTrue(LeagueFoundingDay.daily(ctx, LocalDateTime.of(1926, 6, 1, 0, 0)).isEmpty());
        assertEquals(22, Leagues.byDataId(g, "football-league-third-south").getLeagueClubs().size());
        assertFalse(LeagueFoundingDay.holdsNextSeason(g, db, Leagues.byDataId(g, "football-league-third-south"),
                LocalDateTime.of(1926, 5, 20, 0, 0)));
    }
}
