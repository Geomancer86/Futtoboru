package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiFunction;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager;
import com.rndmodgames.futtoboru.engine.season.ReElectionRule;
import com.rndmodgames.futtoboru.engine.season.SecondDivision;
import com.rndmodgames.futtoboru.engine.season.TestMatches;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.LeagueZones.Kind;

/**
 * C2-17 (D73): the zone marks read from the pyramid links. The Football League's marks of 1888-89, 1893-94, 1898-99
 * and 1920-21 are those of the hand-written rule before C2-17 ({@link #legacy}, kept here as the reference), with the
 * automatic promotion and relegation places added where an {@code auto} link holds; the Scottish League and the
 * Argentine Primera show the re-election places of their own pyramids' exit links.
 */
@org.junit.jupiter.api.Tag("slow")
class LeagueZonesTests {

    private final SaveGame game = new SaveGame();
    private long nextId = 1;

    private League league(String dataId, int year, int clubs) {
        League l = new League();
        l.setId(nextId++);
        l.setName(dataId);
        l.setDataId(dataId);
        l.setPyramidId(Leagues.pyramidOfDivision(dataId));
        l.setLeagueClubs(new ArrayList<>());
        for (int i = 0; i < clubs; i++) {
            Club c = new Club(dataId + " " + i);
            c.setId(nextId++);
            game.getAllClubs().add(c);
            l.getLeagueClubs().add(c);
        }
        CompetitionEdition e = new CompetitionEdition();
        e.setId(nextId++);
        e.setStartDate(LocalDateTime.of(year, 9, 1, 0, 0));
        l.getEditions().add(e);
        if (game.getMainAuthority() == null) {
            game.setMainAuthority(new Authority());
        }
        game.getMainAuthority().getLeagues().add(l);
        game.setGameDate(LocalDateTime.of(year + 1, 4, 30, 12, 0));
        return l;
    }

    /** The zone marks as LG-1892g computed them before C2-17 (Football League rules in code), real era and data. */
    private Map<Integer, Kind> legacy(League league, int clubs) {
        Map<Integer, Kind> out = new LinkedHashMap<>();
        int year = LeagueZones.startYear(game, league);
        LocalDate opening = AuthorityManager.nextSeasonStart(year + 1).toLocalDate();
        boolean first = Leagues.isTopOf(game, league, Leagues.ENGLAND_FL);
        boolean second = league == SecondDivision.of(game);
        int pairsNow = first || second ? Math.max(0, Math.min(TestMatches.pairsFromEra(league, opening), clubs / 2)) : 0;
        int reElect = Math.max(0, Math.min(reElection(league, opening), clubs - 1));
        if (first && pairsNow > 0) {
            reElect = 0;
        }
        for (int i = 0; i < reElect; i++) {
            out.put(clubs - i, Kind.RE_ELECTION);
        }
        for (int i = 0; i < pairsNow; i++) {
            out.put(first ? clubs - i : i + 1, Kind.TEST_MATCH);
        }
        return out;
    }

    private int reElection(League league, LocalDate day) {
        String dataId = Leagues.dataIdOf(game, league);
        ReElectionRule rule = ReElectionRule.of(DatabaseLoader.getInstance().getGameData(), dataId);
        if (rule == null) {
            return 0;
        }
        rule = ReElectionManager.withEraPlaces(rule, dataId, EraRules.at(day, Leagues.FOOTBALL_LEAGUE));
        return rule.appliesTo(LeagueZones.startYear(game, league)) ? rule.getPlaces() : 0;
    }

    /** New marks keep every legacy mark; anything added is an automatic promotion or relegation place. */
    private Map<Integer, Kind> sameAsBefore(League league, int clubs) {
        Map<Integer, Kind> now = LeagueZones.marks(game, league, clubs);
        Map<Integer, Kind> before = legacy(league, clubs);
        for (Map.Entry<Integer, Kind> e : before.entrySet()) {
            assertEquals(e.getValue(), now.get(e.getKey()), league.getName() + " place " + e.getKey() + ": " + now);
        }
        for (Map.Entry<Integer, Kind> e : now.entrySet()) {
            if (!before.containsKey(e.getKey())) {
                assertTrue(e.getValue() == Kind.PROMOTION || e.getValue() == Kind.RELEGATION,
                        league.getName() + " adds only auto places: " + now);
            }
        }
        return new TreeMap<>(now);
    }

    private static Map<Integer, Kind> places(Kind kind, int... places) {
        Map<Integer, Kind> out = new TreeMap<>();
        for (int p : places) {
            out.put(p, kind);
        }
        return out;
    }

    private static Map<Integer, Kind> plus(Map<Integer, Kind> a, Map<Integer, Kind> b) {
        Map<Integer, Kind> out = new TreeMap<>(a);
        out.putAll(b);
        return out;
    }

    @Test
    void theFootballLeague188889KeepsItsBottomFourForReElection() {
        League fl = league(Leagues.FOOTBALL_LEAGUE, 1888, 12);
        assertEquals(places(Kind.RE_ELECTION, 9, 10, 11, 12), sameAsBefore(fl, 12));
    }

    @Test
    void the189394TestMatchesMarkBothDivisions() {
        League fl = league(Leagues.FOOTBALL_LEAGUE, 1893, 16);
        League second = league(SecondDivision.DATA_ID, 1893, 15);
        assertEquals(places(Kind.TEST_MATCH, 14, 15, 16), sameAsBefore(fl, 16));
        Map<Integer, Kind> two = sameAsBefore(second, 15);
        assertEquals(plus(places(Kind.TEST_MATCH, 1, 2, 3), places(Kind.RE_ELECTION, 12, 13, 14, 15)), two);
    }

    @Test
    void the189899AutomaticMovesAddPromotionAndRelegation() {
        League fl = league(Leagues.FOOTBALL_LEAGUE, 1898, 18);
        League second = league(SecondDivision.DATA_ID, 1898, 18);
        assertEquals(places(Kind.RELEGATION, 17, 18), sameAsBefore(fl, 18));
        assertEquals(plus(places(Kind.PROMOTION, 1, 2), places(Kind.RE_ELECTION, 15, 16, 17, 18)),
                sameAsBefore(second, 18));
    }

    @Test
    void the192021ThirdDivisionSendsItsChampionUp() {
        League fl = league(Leagues.FOOTBALL_LEAGUE, 1920, 22);
        League second = league(SecondDivision.DATA_ID, 1920, 22);
        League third = league("football-league-third", 1920, 22);
        assertEquals(places(Kind.RELEGATION, 21, 22), sameAsBefore(fl, 22));
        assertEquals(plus(places(Kind.PROMOTION, 1, 2), places(Kind.RELEGATION, 22)), sameAsBefore(second, 22),
                "the era ends the Second Division's vote; its bottom club goes down to the Third");
        assertEquals(plus(places(Kind.PROMOTION, 1), places(Kind.RE_ELECTION, 21, 22)), sameAsBefore(third, 22));
    }

    @Test
    void theScottishLeagueShowsItsReElectionPlacesFromItsLinks() {
        League scottish = league("scottish-league", 1890, 10);
        assertEquals("scotland-sl", Leagues.pyramidOf(game, scottish));
        assertEquals(places(Kind.RE_ELECTION, 8, 9, 10), new TreeMap<>(LeagueZones.marks(game, scottish, 10)));
        assertTrue(legacy(scottish, 10).isEmpty(), "nothing before C2-17");
    }

    @Test
    void theArgentinePrimeraShowsItsZoneFromItsLinks() {
        League primera = league("argentine-primera-division", 1893, 5);
        assertEquals("argentina-afa", Leagues.pyramidOf(game, primera));
        assertEquals(places(Kind.RE_ELECTION, 5), new TreeMap<>(LeagueZones.marks(game, primera, 5)));
    }

    @Test
    void aLinkWithoutAnEraKeyHoldsOnlyInItsSeasons() {
        League scottish = league("scottish-league", 1889, 10); // before the link's 1890-91
        assertTrue(LeagueZones.marks(game, scottish, 10).isEmpty());
    }

    @Test
    void stubbedEraWordsStillDecideEnglandsZones() {
        League fl = league(Leagues.FOOTBALL_LEAGUE, 1892, 16);
        BiFunction<League, LocalDate, Integer> none = (l, d) -> 0;
        assertEquals(places(Kind.TEST_MATCH, 14, 15, 16),
                new TreeMap<>(LeagueZones.marks(game, fl, 16, (l, d) -> 3, (l, d) -> 4, none)));
        assertEquals(places(Kind.RE_ELECTION, 13, 14, 15, 16),
                new TreeMap<>(LeagueZones.marks(game, fl, 16, none, (l, d) -> 4, none)));
        assertEquals(places(Kind.RELEGATION, 15, 16),
                new TreeMap<>(LeagueZones.marks(game, fl, 16, none, none, (l, d) -> 2)), "the era's automatic places");
        assertTrue(LeagueZones.marks(game, fl, 16, none, none, none).isEmpty());
    }
}
