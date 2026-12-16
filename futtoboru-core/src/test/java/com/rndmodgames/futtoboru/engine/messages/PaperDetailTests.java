package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.DetailPresets;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * LD-12 (LEAGUE_DETAIL 3.6, paper row): the paper prints another league by its detail: a Full league its table, a
 * Squads or Scores league only the week's result lines (capped), a Names league nothing.
 */
@Tag("slow") // D111: 2.5 s, over the 2 s of a per-merge test
class PaperDetailTests {

    private static final LocalDate MONDAY = LocalDate.of(1890, 9, 15);
    private static final LocalDate SATURDAY = LocalDate.of(1890, 9, 13);

    private SaveGame game;
    private final List<Club> scots = new ArrayList<>();

    @BeforeEach
    void world() {
        game = new SaveGame();
        game.setSeed(1890L);
        Club preston = club("Preston North End");
        Club burnley = club("Burnley");
        League fl = league("Football League", null, preston, burnley);
        play(preston, burnley, 2, 1);
        scots.clear();
        for (String name : List.of("Celtic", "Rangers", "Hearts", "Dumbarton", "Third Lanark", "St Mirren",
                "Abercorn", "Cowlairs", "Vale of Leven", "Cambuslang")) {
            scots.add(club(name));
        }
        League sl = league("Scottish League", "scotland", scots.toArray(new Club[0]));
        for (int i = 0; i < scots.size(); i += 2) {
            play(scots.get(i), scots.get(i + 1), 3, 0);
        }
        Authority authority = new Authority();
        authority.getLeagues().add(fl);
        authority.getLeagues().add(sl);
        game.setMainAuthority(authority);
        Person owner = new Person();
        owner.setCurrentClubId(burnley.getId());
        game.setOwner(owner);
        game.setAllMessages(new ArrayList<>());
        game.setGameDate(MONDAY.atTime(9, 0));
    }

    private Club club(String name) {
        Club c = new Club(name);
        c.setId(game.getIdAllocator().nextId());
        game.getAllClubs().add(c);
        return c;
    }

    private League league(String name, String country, Club... clubs) {
        League l = new League();
        l.setId(game.getIdAllocator().nextId());
        l.setName(name);
        l.setCountryDataId(country);
        l.setLeagueClubs(new ArrayList<>(List.of(clubs)));
        return l;
    }

    private void play(Club home, Club away, int hg, int ag) {
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(SATURDAY.atTime(15, 30));
        m.setIsPlayed(true);
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        home.getPlayedMatches().add(m);
        away.getPlayedMatches().add(m);
        home.setMatchesPlayed(1);
        away.setMatchesPlayed(1);
        home.setPoints(hg > ag ? 2 : 0);
        away.setPoints(ag > hg ? 2 : 0);
    }

    private String paper(Detail scotland) {
        WorldOptions.recordLeagueDetail(game, DetailPresets.TIERS, Map.of("scotland", scotland));
        Properties p = com.rndmodgames.localization.BundleFragments.builtIn("en_uk");
        Function<String, String> text = key -> p.getProperty(key, key);
        Message m = WeeklyPaper.build(game, MONDAY, text);
        assertNotNull(m, "the paper is due");
        return m.getPlainTextMessage();
    }

    @Test
    void theShareFollowsTheDetail() {
        assertEquals(WeeklyPaper.OtherShare.TABLE, WeeklyPaper.otherShare(Detail.FULL));
        assertEquals(WeeklyPaper.OtherShare.TABLE, WeeklyPaper.otherShare(Detail.QUICK));
        assertEquals(WeeklyPaper.OtherShare.RESULTS, WeeklyPaper.otherShare(Detail.SQUADS));
        assertEquals(WeeklyPaper.OtherShare.RESULTS, WeeklyPaper.otherShare(Detail.SCORES));
        assertEquals(WeeklyPaper.OtherShare.NONE, WeeklyPaper.otherShare(Detail.NAMES));
        assertEquals(WeeklyPaper.OtherShare.NONE, WeeklyPaper.otherShare(Detail.OFF));
    }

    @Test
    void aFullLeaguePrintsItsTable() {
        String body = paper(Detail.FULL);
        assertTrue(body.contains("Scottish League"), body);
        assertFalse(body.contains("Results: Scottish League"), "a table, not result lines:\n" + body);
        assertTrue(body.contains("Celtic"), "its leader printed:\n" + body);
    }

    @Test
    void aSquadsOrScoresLeaguePrintsCappedResultLinesOnly() {
        for (Detail d : List.of(Detail.SQUADS, Detail.SCORES)) {
            String body = paper(d);
            assertTrue(body.contains("Results: Scottish League"), d + ":\n" + body);
            long lines = body.lines().filter(l -> l.startsWith("- Scottish League:")).count();
            assertEquals(Math.min(5, ForeignLeagues.PAPER_LINES), lines, d + ": five games, capped:\n" + body);
            assertTrue(body.contains("Celtic 3-0 Rangers"), d + ":\n" + body);
        }
    }

    @Test
    void aNamesLeaguePrintsNothing() {
        String body = paper(Detail.NAMES);
        assertFalse(body.contains("Scottish League"), body);
        assertFalse(body.contains("Celtic"), body);
    }
}
