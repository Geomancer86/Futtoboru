package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.system.save.SavePruning;

/**
 * TAC-10: the tactics ledger. The aggregates and their splits, a change of shape during a match splitting its minutes
 * and goals, an edited tactic starting a new row with its "edited from" link, the ledger surviving the pruning of the
 * old matches and the save round trip, the rebuild from the matches that still hold their sheets, the recorder filling
 * every club's ledger, and the League papers' column on the systems of play.
 */
class TacticLedgerTest extends BaseTest {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 9, 22, 15, 0);
    private static final long PER_MINUTE = 60L * 30;

    private static Club club(SaveGame game, String dataId) {
        for (Club c : game.getAllClubs()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        throw new AssertionError("no club " + dataId);
    }

    private static Match match(Club home, Club away, long id, int week, int hg, int ag) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(DAY.plusDays(7L * week));
        m.setIsPlayed(true);
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        m.setHomeSheet(TeamSheets.standing(home).copy());
        m.setAwaySheet(TeamSheets.standing(away).copy());
        return m;
    }

    private static void file(Match m, Club home, Club away) {
        home.getPlayedMatches().add(m);
        away.getPlayedMatches().add(m);
    }

    private static final MatchWeather WET_GALE = new MatchWeather(Surface.WET, 0.5, MatchWeather.Wind.GALE, false);

    @Test
    void aMatchCountsForBothClubsWithItsSplits() {
        SaveGame game = NewGameFixture.newGame(application);
        Club home = club(game, "preston-north-end");
        Club away = club(game, "aston-villa");
        Match m = match(home, away, 971_001L, 0, 3, 1);
        m.setHomeGoalMinutes(List.of(10, 40, 70));
        m.setAwayGoalMinutes(List.of(50));
        TacticLedger.afterMatch(game, m, WET_GALE);

        List<TacticLedger.Row> rows = TacticLedger.rows(game, home);
        assertEquals(1, rows.size());
        TacticLedger.Row r = rows.get(0);
        assertEquals(1888, r.season());
        assertEquals("2-3-5", r.shape());
        assertEquals("", r.from(), "nothing to be edited from");
        long[] t = r.bucket("t");
        assertEquals(1, t[TacticLedger.N]);
        assertEquals(90, t[TacticLedger.MIN]);
        assertEquals(1, t[TacticLedger.W]);
        assertEquals(3, t[TacticLedger.GF]);
        assertEquals(1, t[TacticLedger.GA]);
        assertEquals(1, r.bucket("v:H")[TacticLedger.W]);
        assertEquals(0, r.bucket("v:A")[TacticLedger.N]);
        assertEquals(1, r.bucket("g:WET")[TacticLedger.N]);
        assertEquals(3, r.bucket("w:GALE")[TacticLedger.GF]);
        assertEquals(1, r.bucket("m:L")[TacticLedger.N]);
        assertEquals(1, r.bucket("s:2-3-5")[TacticLedger.N], "against the other side's shape");
        assertEquals(1, r.bucket("p:" + m.getAwaySheet().getTactic().legacyStyle().name())[TacticLedger.N],
                "against its passing game");
        long[] half = r.bucket("f");
        assertEquals(2, half[0], "two goals for in the first half");
        assertEquals(0, half[1]);
        assertEquals(1, half[2]);
        assertEquals(1, half[3], "the one against came at 50");
        assertEquals(3.0, TacticLedger.per90(t, TacticLedger.GF), 1e-9, "3 goals in 90 minutes");

        TacticLedger.Row ar = TacticLedger.rows(game, away).get(0);
        assertEquals(1, ar.bucket("t")[TacticLedger.L]);
        assertEquals(1, ar.bucket("v:A")[TacticLedger.L]);
        assertEquals(3, ar.bucket("t")[TacticLedger.GA]);
        assertEquals(100.0, TacticLedger.share(r.bucket("t")), 1e-9);
        assertEquals(0.0, TacticLedger.share(ar.bucket("t")), 1e-9);

        // a draw and a defeat later for the home side, on the same tactic: the same row, three matches
        Match d = match(home, away, 971_002L, 1, 1, 1);
        TacticLedger.afterMatch(game, d, null);
        Match l = match(home, away, 971_003L, 2, 0, 2);
        TacticLedger.afterMatch(game, l, null);
        assertEquals(1, TacticLedger.rows(game, home).size());
        long[] three = TacticLedger.rows(game, home).get(0).bucket("t");
        assertEquals(3, three[TacticLedger.N]);
        assertEquals(1, three[TacticLedger.W]);
        assertEquals(1, three[TacticLedger.D]);
        assertEquals(1, three[TacticLedger.L]);
        assertEquals(1, TacticLedger.rows(game, home).get(0).bucket("g:WET")[TacticLedger.N],
                "no weather given: those splits are left alone");
    }

    @Test
    void aChangeOfShapeDuringTheMatchSplitsMinutesAndGoals() {
        SaveGame game = NewGameFixture.newGame(application);
        Club home = club(game, "preston-north-end");
        Club away = club(game, "aston-villa");
        Match m = match(home, away, 971_010L, 0, 2, 0);
        m.setHomeGoalMinutes(List.of(20, 80));
        m.setAwayGoalMinutes(List.of());
        // at minute 30 the manager ordered the home side to 2-2-6; the away side took no order
        m.setOrders(MatchCommand.encode(List.of(MatchCommand.shape(30 * PER_MINUTE, Team.HOME, Shape.TWO_TWO_SIX))));
        TacticLedger.afterMatch(game, m, null);

        List<TacticLedger.Row> rows = TacticLedger.rows(game, home);
        assertEquals(2, rows.size(), "the two tactics in force");
        TacticLedger.Row first = null;
        TacticLedger.Row second = null;
        for (TacticLedger.Row r : rows) {
            if ("2-3-5".equals(r.shape())) {
                first = r;
            } else if ("2-2-6".equals(r.shape())) {
                second = r;
            }
        }
        assertNotNull(first);
        assertNotNull(second);
        assertEquals(30, first.bucket("t")[TacticLedger.MIN]);
        assertEquals(60, second.bucket("t")[TacticLedger.MIN]);
        assertEquals(1, first.bucket("t")[TacticLedger.GF], "the goal at 20");
        assertEquals(1, second.bucket("t")[TacticLedger.GF], "the goal at 80");
        assertEquals(0, first.bucket("t")[TacticLedger.N], "the match counts for the tactic in force longest");
        assertEquals(1, second.bucket("t")[TacticLedger.N]);
        assertEquals(1, second.bucket("t")[TacticLedger.W]);
        assertEquals(first.hash(), second.from(), "the changed tactic names the one it was changed from");
        assertEquals(90, TacticLedger.rows(game, away).get(0).bucket("t")[TacticLedger.MIN], "the other side kept its own");
    }

    @Test
    void anEditedTacticStartsANewRowThatNamesItsOrigin() {
        SaveGame game = NewGameFixture.newGame(application);
        Club home = club(game, "preston-north-end");
        Club away = club(game, "aston-villa");
        Tactic a = new Tactic("t1", "The passers", TeamShape.TWO_THREE_FIVE, null);
        TeamSheet sheet = TeamSheets.standing(home).copy();
        sheet.applyTactic(a);
        Match one = match(home, away, 971_020L, 0, 1, 0);
        one.setHomeSheet(sheet.copy());
        TacticLedger.afterMatch(game, one, null);

        Tactic b = a.copy();
        b.setStep(Tactic.PASSING, "longShort");
        b.setName("The passers, long and short"); // the name is no part of the content
        assertNotEquals(TacticLedger.hash(a), TacticLedger.hash(b));
        Tactic renamed = a.copy();
        renamed.setName("Another name");
        assertEquals(TacticLedger.hash(a), TacticLedger.hash(renamed), "a name alone starts no new row");
        sheet.applyTactic(b);
        Match two = match(home, away, 971_021L, 1, 0, 0);
        two.setHomeSheet(sheet.copy());
        TacticLedger.afterMatch(game, two, null);
        sheet.applyTactic(renamed);
        Match three = match(home, away, 971_022L, 2, 2, 0);
        three.setHomeSheet(sheet.copy());
        TacticLedger.afterMatch(game, three, null);

        List<TacticLedger.Row> rows = TacticLedger.rows(game, home);
        assertEquals(2, rows.size(), "the original and the edit; the renamed one is the original");
        TacticLedger.Row edit = rows.stream().filter(r -> r.hash().equals(TacticLedger.hash(b))).findFirst().orElseThrow();
        TacticLedger.Row origin = rows.stream().filter(r -> r.hash().equals(TacticLedger.hash(a))).findFirst().orElseThrow();
        assertEquals(origin.hash(), edit.from());
        assertEquals("", origin.from());
        assertEquals(2, origin.bucket("t")[TacticLedger.N]);
        assertEquals("longShort", edit.passing());
        assertEquals(1, edit.bucket("t")[TacticLedger.D]);
        List<TacticLedger.Row> merged = TacticLedger.grouped(rows, -1);
        assertEquals(2, merged.size());
        assertEquals(origin.hash(), merged.get(0).hash(), "most matches first");
    }

    @Test
    void theLedgerSurvivesPruningAndTheSaveRoundTrip() {
        SaveGame game = NewGameFixture.newGame(application);
        Club home = club(game, "preston-north-end");
        Club away = club(game, "aston-villa");
        for (int i = 0; i < 4; i++) {
            Match m = match(home, away, 971_030L + i, i, i, 1);
            m.setHomeGoalMinutes(new ArrayList<>(java.util.Collections.nCopies(i, 33)));
            m.setAwayGoalMinutes(new ArrayList<>(List.of(60)));
            m.setOrders(MatchCommand.encode(List.of(MatchCommand.shape(50 * PER_MINUTE, Team.HOME, Shape.ONE_TWO_SEVEN))));
            file(m, home, away);
            TacticLedger.afterMatch(game, m, WET_GALE);
        }
        String before = game.getTacticLedger().get(String.valueOf(home.getId()));
        assertNotNull(before);

        // a year on: the old matches lose their orders and replays, and the save sheds what it sheds
        LocalDateTime later = DAY.plusDays(400);
        SavePruning.prune(game, later);
        for (Match m : home.getPlayedMatches()) {
            m.setOrders(null);
            m.setEventLog(null);
            m.setStats(null);
        }
        assertEquals(before, game.getTacticLedger().get(String.valueOf(home.getId())), "pruning leaves the ledger alone");

        String text = SaveCodec.encode(game, "tac10", later);
        LoadResult back = SaveCodec.decode(text);
        assertTrue(back.isLoaded(), back.getMessage());
        assertEquals(game.getTacticLedger(), back.getGame().getTacticLedger(), "the packed ledgers round-trip");
        Club again = back.getGame().getClubById(home.getId());
        assertEquals(TacticLedger.rows(game, home).size(), TacticLedger.rows(back.getGame(), again).size());
        LoadResult twice = SaveCodec.decode(SaveCodec.encode(back.getGame(), "tac10", later));
        assertEquals(game.getTacticLedger(), twice.getGame().getTacticLedger(), "save, load, save: the same");
    }

    @Test
    void anOldSaveIsRebuiltFromTheMatchesThatStillHoldTheirSheets() {
        SaveGame live = NewGameFixture.newGame(application);
        Club home = club(live, "preston-north-end");
        Club away = club(live, "aston-villa");
        for (int i = 0; i < 3; i++) {
            Match m = match(home, away, 971_040L + i, i, 2 - i, i);
            m.setHomeGoalMinutes(new ArrayList<>(java.util.Collections.nCopies(2 - i, 12)));
            m.setAwayGoalMinutes(new ArrayList<>(java.util.Collections.nCopies(i, 77)));
            file(m, home, away);
            TacticLedger.afterMatch(live, m, null);
        }
        java.util.Map<String, String> recorded = new java.util.TreeMap<>(live.getTacticLedger());
        assertFalse(recorded.isEmpty());

        // the same game as a save from before the ledger: no ledger, the matches still on the clubs
        live.getTacticLedger().clear();
        int counted = TacticLedger.backfill(live, null);
        assertEquals(6, counted, "three matches, two clubs");
        for (Club c : List.of(home, away)) {
            TacticLedger.Row r = TacticLedger.rows(live, c).get(0);
            long[] t = r.bucket("t");
            // the rebuilt row is the recorded one, apart from the understanding (not known after the fact)
            assertEquals(3, t[TacticLedger.N]);
            assertEquals(270, t[TacticLedger.MIN]);
            assertFalse(r.has("c"));
        }
        assertEquals(1, TacticLedger.rows(live, home).size());
        assertEquals(0, TacticLedger.backfill(live, null), "a save that has a ledger is left as it is");
    }

    @Test
    void theRecorderFillsEveryClubsLedger() {
        SaveGame game = NewGameFixture.newGame(application);
        Club home = club(game, "preston-north-end");
        Club away = club(game, "aston-villa");
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(1888L));
        MatchResultRecorder recorder = new MatchResultRecorder(application, null);
        for (int n = 0; n < 3; n++) {
            Match m = new Match();
            m.setId(971_050L + n);
            m.setMatchType(Match.FRIENDLY_MATCH);
            m.setHomeClubId(home.getId());
            m.setAwayClubId(away.getId());
            m.setMatchDateTime(DAY.plusDays(7L * n));
            m.setIsPlayed(false);
            home.getScheduledMatches().add(m);
            away.getScheduledMatches().add(m);
            assertTrue(recorder.play(m, sim), "played and recorded");
        }
        for (Club c : List.of(home, away)) {
            List<TacticLedger.Row> rows = TacticLedger.rows(game, c);
            assertFalse(rows.isEmpty(), "the recorder wrote the ledger of " + c.getName());
            long total = 0;
            for (TacticLedger.Row r : rows) {
                total += r.bucket("t")[TacticLedger.N];
                assertTrue(r.has("m:F"), "friendlies are told apart from League matches");
                assertTrue(r.has("c"), "with the understanding of the eleven at the time");
            }
            assertEquals(3, total);
        }
        // the AI clubs of the other matches are not touched by this one
        assertEquals(2, game.getTacticLedger().size());
    }

    @Test
    void theLeaguePapersPrintTheSystemsThatAreWinning() throws IOException {
        SaveGame game = NewGameFixture.newGame(application);
        Club own = game.getCurrentClub();
        Club other = game.getAllClubs().stream().filter(c -> c != null && !own.getId().equals(c.getId())).findFirst()
                .orElseThrow();
        League league = new League();
        league.setId(game.getIdAllocator().nextId());
        league.setName("Football League");
        league.setLeagueClubs(new ArrayList<>(List.of(own, other)));
        if (game.getMainAuthority() == null) {
            game.setMainAuthority(new com.rndmodgames.futtoboru.data.Authority());
        }
        game.getMainAuthority().getLeagues().add(league);
        // Monday 1 October 1888 is the first Monday of the month; the week before it holds the matches
        LocalDate monday = LocalDate.of(1888, 10, 1);
        TeamSheet longGame = TeamSheets.standing(own).copy();
        Tactic t = new Tactic("t9", "Long and short", TeamShape.TWO_THREE_FIVE, null);
        t.setStep(Tactic.PASSING, "longShort");
        longGame.applyTactic(t);
        for (int i = 0; i < 6; i++) {
            Match m = match(own, other, 971_060L + i, 0, 3, 0);
            m.setMatchDateTime(LocalDateTime.of(1888, 9, 24 + i, 15, 0));
            m.setHomeSheet(longGame.copy());
            file(m, own, other);
            TacticLedger.afterMatch(game, m, null);
        }
        List<TacticLedger.SystemLine> lines = TacticLedger.leagueSystems(game, league, 1888);
        assertEquals(2, lines.size(), "the long-and-short game and the plain one");
        assertEquals("longShort", lines.get(0).passing(), "the winners first");
        assertEquals(6, lines.get(0).won());
        assertEquals(18, lines.get(0).goalsFor());
        assertEquals(0, TacticLedger.leagueSystems(game, league, 1887).size());

        for (String locale : List.of("en_uk", "en_us", "sp_sp", "sp_la")) {
            Properties base = bundle("/mods/language/BaseBundle_" + locale + ".properties");
            Properties fragment = bundle("/mods/language/fragments/" + locale + "/TAC-10.properties");
            Message paper = WeeklyPaper.build(game, monday, key -> fragment.getProperty(key, base.getProperty(key, key)));
            assertNotNull(paper, locale);
            String body = paper.getPlainTextMessage();
            assertTrue(body.contains(fragment.getProperty("paper_systems").replace("{0}", league.getName())),
                    locale + ": the column's heading: " + body);
            assertFalse(body.contains("paper_system"), locale + ": every key resolves: " + body);
            assertTrue(body.contains("18") && body.contains("2-3-5"), locale + ": the line names the system: " + body);
        }
        // not on the other Mondays of the month
        Message later = WeeklyPaper.build(game, LocalDate.of(1888, 10, 15), key -> key);
        assertTrue(later == null || !later.getPlainTextMessage().contains("paper_systems"), "monthly, not weekly");
    }

    private static Properties bundle(String path) throws IOException {
        Properties p = new Properties();
        try (InputStream in = TacticLedgerTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return p;
    }

    @Test
    void theFragmentsAreAsciiAndComplete() throws IOException {
        Properties en = bundle("/mods/language/fragments/en_uk/TAC-10.properties");
        assertFalse(en.isEmpty());
        for (String locale : List.of("en_us", "sp_sp", "sp_la")) {
            Properties p = bundle("/mods/language/fragments/" + locale + "/TAC-10.properties");
            assertEquals(en.keySet(), p.keySet(), locale + " has the same keys");
            for (Object value : p.values()) {
                for (char c : value.toString().toCharArray()) {
                    assertTrue(c < 128, locale + ": plain ASCII, no accents: " + value);
                }
            }
        }
    }
}
