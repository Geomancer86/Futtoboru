package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.data.TestMatchSeries;
import com.rndmodgames.futtoboru.data.TestMatchTie;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.season.FoundingRule;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager.Divisions;
import com.rndmodgames.futtoboru.engine.season.SecondDivision;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.save.GameFingerprint;

/**
 * LG-1892h: {@link PlayerBot} at Nottingham Forest from the 1888-89 new game to the end of May 1893, with the 1892
 * era stubbed as LG-1892a will ship it (topDivisionClubs 16 and secondDivisionClubs 12 from 1892-93, Cup holder
 * excused in 1892, testMatchPairs 3 after 1892-93; secondDivisionReElection 4 is the Second Division's rule file
 * already). Every daily and weekly invariant of {@link GameplayRun}; then the 1892 meeting's two ballots, the two
 * divisions' sizes and fixtures, the April 1893 test matches and their swaps, the Alliance's fate, and determinism
 * (the same seed twice gives the same 1893 membership).
 */
@Tag("slow")
class League1892CareerBotTest extends BaseTest {

    private static final LocalDate ERA_1892 = LocalDate.of(1892, 9, 1);
    private static final LocalDate STOP = LocalDate.of(1893, 6, 1);
    /** Determinism: a second run of the same seed to this day must give the first run's fingerprint of that day. */
    private static final LocalDate PROBE = LocalDate.of(1888, 10, 1);

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** The 1892 event as LG-1892a ships it, through the managers' era hooks (the core pack stays frozen, D42). */
    static void stub1892(PlayerBot bot) {
        AuthorityManager am = bot.app.getGameEngine().getAuthorityManager();
        ReElectionManager rm = am.getReElectionManager();
        rm.setSizes((l, d) -> {
            SaveGame g = bot.app.getCurrentGame();
            if (d == null || !Leagues.isTopOf(g, l, Leagues.ENGLAND_FL)) {
                return null;
            }
            if (!d.isBefore(ERA_1892)) {
                return 16;
            }
            EraProfile.Resolved era = EraRules.at(d, Leagues.dataIdOf(g, l));
            return era.has(ReElectionManager.TOP_DIVISION_CLUBS) ? era.getInt(ReElectionManager.TOP_DIVISION_CLUBS) : null;
        });
        rm.setDivisions((l, d) -> {
            if (d == null || d.isBefore(ERA_1892) || !Leagues.isTopOf(bot.app.getCurrentGame(), l, Leagues.ENGLAND_FL)) {
                return Divisions.NONE;
            }
            return new Divisions(12, d.getYear() == 1892);
        });
        am.getTestMatches().setPairs((l, d) -> d != null && !d.isBefore(ERA_1892) ? 3 : 0);
    }

    /** CAL-PROBE: the first career run's tally (the determinism rerun has none). */
    private static CalibrationProbe calProbe;

    private static String engine() {
        return PlayerBot.onEcs() ? "ecs" : "instant";
    }

    static GameplayRun career(long seed, LocalDate until, String[] probe) {
        GameplayRun.Plan p = GameplayRun.Plan.of(seed);
        p.strategy.clubDataId = "nottingham-forest";
        // FIX-REG-GAP (D80): the British game, Scotland and Ireland ticked (DC-03c made the default England-only)
        p.strategy.alsoCountries = java.util.List.of("scotland", "ireland");
        p.until = until;
        // 27 League clubs from 1892 (was 12-14), and the 1893 rollover waits for the Second Division's meeting
        // (test-match replays: 12 May), so the clubs' May annual meetings fall inside 1892-93; seed 1888: 6
        p.dismissalsPerSeason = 7;
        p.setup = League1892CareerBotTest::stub1892;
        long t0 = System.currentTimeMillis();
        CalibrationProbe cal = probe != null ? new CalibrationProbe() : null;
        calProbe = cal;
        p.afterDay = r -> {
            if (cal != null && r.bot.today().getDayOfWeek() == java.time.DayOfWeek.MONDAY) {
                cal.scan(r.bot.game()); // CAL-PROBE: each League match once, weekly
            }
            if (probe != null && r.bot.today().equals(PROBE)) {
                probe[0] = GameFingerprint.of(r.bot.game()).toString();
            }
            SaveSizeProbe.afterDay(r); // SAVE-93: size and load time of the save on each 1 May
            if (r.bot.today().getDayOfMonth() == 1) {
                // ECS-CAREER2: the run's progress (wall time per month; the ECS career runs ~10 min a season)
                System.out.println("LG-1892h " + r.bot.today() + " " + (System.currentTimeMillis() - t0) + " ms");
            }
        };
        p.onFailure = r -> {
            StringBuilder sb = new StringBuilder("FAILED on ").append(r.bot.today()).append(": ").append(r.failure)
                    .append('\n').append("dismissals by season ").append(r.dismissalsBySeason).append('\n');
            for (String line : r.seasonLines) {
                sb.append(line).append('\n');
            }
            League fl = Leagues.topOf(r.bot.game(), Leagues.ENGLAND_FL);
            if (fl != null) {
                sb.append(elections(r.bot.game(), fl)).append(membership(r.bot.game())).append('\n');
            }
            System.out.println(sb);
            try {
                if (cal != null) {
                    cal.scan(r.bot.game());
                    cal.write(engine());
                }
                write(sb.toString());
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        };
        return GameplayRun.play(p);
    }

    @Test
    void theCareerReachesMay1893ThroughTheTwoDivisionLeague() throws IOException {
        long t0 = System.currentTimeMillis();
        String[] probe = new String[1];
        GameplayRun run = career(1888L, STOP, probe);
        long first = System.currentTimeMillis() - t0;
        SaveGame g = run.bot.game();
        if (calProbe != null) {
            calProbe.scan(g);
            calProbe.write(engine());
        }
        if (Leagues.topOf(g, Leagues.ENGLAND_FL) != null) {
            write(elections(g, Leagues.topOf(g, Leagues.ENGLAND_FL))); // FIX-APPLICANTS: the meetings, even when a check fails
        }
        assertEquals(STOP, run.bot.today());
        SaveSizeProbe.assertMay1893Within(SaveSizeProbe.LIMIT_BYTES); // SAVE-93: info line only (no save-size gate)
        GameInvariants.reElectionFillsPlaces("end", g);
        assertTrue(Leagues.inTwoLeagues(g).isEmpty(), "a club in two leagues: " + Leagues.inTwoLeagues(g));

        League fl = Leagues.topOf(g, Leagues.ENGLAND_FL);
        League second = SecondDivision.of(g);
        assertNotNull(fl);
        assertNotNull(second, "the Second Division was formed at the 1892 meeting");

        // the 1892 meeting: two ballots
        CompetitionEdition fl91 = edition(fl, 1891);
        assertNotNull(fl91);
        ReElection v92 = fl91.getReElection();
        assertNotNull(v92, "the 1892 meeting");
        assertTrue(v92.isHeld(), "the 1892 meeting was held");
        assertTrue(v92.hasSecondBallot(), "the 1892 meeting held a second ballot");
        assertEquals(12, (int) v92.getSecondPlaces());
        assertFalse(v92.getSecondCandidateIds().isEmpty(), "ballot two had candidates");

        // 1892-93: First 16, Second at most 12; n(n-1) fixtures each, all played
        CompetitionEdition fl92 = edition(fl, 1892);
        CompetitionEdition sd92 = edition(second, 1892);
        assertNotNull(fl92, "the First Division's 1892-93");
        assertNotNull(sd92, "the Second Division's 1892-93");
        int n1 = fl92.getParticipantClubsIds().size();
        int n2 = sd92.getParticipantClubsIds().size();
        assertEquals(16, n1, "the First Division of 1892-93");
        assertTrue(n2 >= 8 && n2 <= 12, n2 + " clubs in the Second Division of 1892-93");
        assertEquals(n1 * (n1 - 1), leagueMatches(g, fl92), "First Division fixtures played");
        assertEquals(n2 * (n2 - 1), leagueMatches(g, sd92), "Second Division fixtures played");
        assertFalse(fl92.getFinalStandings().isEmpty(), "the First Division's table is final");
        assertFalse(sd92.getFinalStandings().isEmpty(), "the Second Division's table is final");

        // the test matches: three ties decided (replays allowed), before the 1893 meetings, winners in the First
        TestMatchSeries series = fl92.getTestMatches();
        assertNotNull(series, "the 1893 test matches");
        assertEquals(3, series.getTies().size());
        assertTrue(series.allDecided() && series.isApplied(), "every tie decided and applied");
        Set<Long> played = GameInvariants.playedById(g).keySet();
        for (TestMatchTie t : series.getTies()) {
            assertFalse(t.getMatchIds().isEmpty());
            for (Long id : t.getMatchIds()) {
                assertTrue(played.contains(id), "test match " + id + " played");
            }
            Club winner = g.getClubById(t.getWinnerId());
            Club loser = g.getClubById(t.loserId());
            assertTrue(Leagues.lists(fl, winner), winner.getName() + " won its test match and sits in the First");
            assertTrue(Leagues.lists(second, loser), loser.getName() + " lost its test match and sits in the Second");
            Match last = GameInvariants.playedById(g).get(t.lastMatchId());
            for (CompetitionEdition e : List.of(fl92, sd92)) {
                if (e.getReElection() != null && e.getReElection().getMeeting() != null) {
                    assertTrue(last.getMatchDateTime().isBefore(e.getReElection().getMeeting()),
                            "the tie was decided before the " + e.getName() + " meeting");
                }
            }
        }
        assertEquals(16, fl.getLeagueClubs().size(), "1893-94 First Division members");
        assertTrue(second.getLeagueClubs().size() <= 12, "1893-94 Second Division members");

        // the Alliance: lapsed (absorbed) or carrying on with its own season
        League alliance = Leagues.byDataId(g, FoundingRule.ALLIANCE);
        String allianceFate = "never founded";
        if (alliance != null) {
            if (alliance.isLapsed()) {
                allianceFate = "lapsed";
                assertTrue(alliance.getLeagueClubs().isEmpty(), "a lapsed Alliance lists no clubs");
                assertTrue(edition(alliance, 1892) == null, "a lapsed Alliance played 1892-93");
            } else {
                CompetitionEdition a92 = edition(alliance, 1892);
                assertNotNull(a92, "the Alliance carried on into 1892-93");
                assertTrue(a92.getParticipantClubsIds().size() >= 6, "a surviving Alliance has six clubs or more");
                allianceFate = "carried on with " + a92.getParticipantClubsIds().size() + " clubs";
            }
        }

        String membership = membership(g);
        StringBuilder report = new StringBuilder();
        report.append("first run ").append(first).append(" ms, ").append(run.days).append(" days, slowest ")
                .append(run.slowestDay).append(" ms on ").append(run.slowestDate).append('\n');
        report.append("dismissals by season ").append(run.dismissalsBySeason).append('\n');
        report.append("1892 meeting: ballot one elected ").append(names(g, v92.getElectedIds())).append(" from retiring ")
                .append(names(g, v92.getRetiringIds())).append(", Cup holder excused ")
                .append(names(g, v92.getCupHolderExcusedId() == null ? List.of() : List.of(v92.getCupHolderExcusedId())))
                .append("; ballot two elected ").append(names(g, v92.getSecondElectedIds())).append('\n');
        report.append("Alliance: ").append(allianceFate).append('\n');
        report.append(elections(g, fl));
        report.append(ties(g, series)).append('\n');
        for (CompetitionEdition e : List.of(fl92, sd92)) {
            ReElection v = e.getReElection();
            report.append(e.getName()).append(" meeting: ").append(v == null ? "none" : "retiring "
                    + names(g, v.getRetiringIds()) + ", elected " + names(g, v.getElectedIds())).append('\n');
        }
        report.append(membership).append('\n');
        for (String line : run.seasonLines) {
            report.append(line).append('\n');
        }

        // determinism: the same seed again gives the same game on the probe day (a full second career is ~5 min more;
        // the 1893 membership is printed for a by-hand comparison across runs)
        long t1 = System.currentTimeMillis();
        GameplayRun again = career(1888L, PROBE, null);
        report.append("second run to ").append(PROBE).append(": ").append(System.currentTimeMillis() - t1).append(" ms").append('\n');
        write(report.toString());
        assertNotNull(probe[0], "the first run passed the probe day");
        assertEquals(probe[0], again.fingerprint, "the same seed, the same game on " + PROBE);
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static void write(String text) throws IOException {
        Path out = Paths.get("target", "lg-1892h-career.txt");
        Files.createDirectories(out.getParent());
        Files.write(out, text.getBytes(StandardCharsets.UTF_8));
    }

    /** The League matches of an edition's clubs among themselves from its first day to the end of the run. */
    private static int leagueMatches(SaveGame g, CompetitionEdition e) {
        Set<Long> clubs = new HashSet<>(e.getParticipantClubsIds());
        int n = 0;
        for (Match m : GameInvariants.playedById(g).values()) {
            if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && m.getMatchDateTime() != null
                    && !m.getMatchDateTime().toLocalDate().isBefore(e.getStartDate().toLocalDate())
                    && clubs.contains(m.getHomeClubId()) && clubs.contains(m.getAwayClubId())) {
                n++;
            }
        }
        return n;
    }

    /** FIX-APPLICANTS: every League meeting of the career: applicants, ballot one's elected, ballot two's elected. */
    static String elections(SaveGame g, League fl) {
        StringBuilder sb = new StringBuilder();
        for (CompetitionEdition e : fl.getEditions()) {
            ReElection v = e == null ? null : e.getReElection();
            if (v == null || !v.isHeld() || e.getStartDate() == null) {
                continue;
            }
            List<Long> cands = v.candidates();
            List<String> polled = new ArrayList<>();
            for (int i = 0; i < cands.size(); i++) {
                Club c = g.getClubById(cands.get(i));
                polled.add((c != null ? c.getName() : String.valueOf(cands.get(i)))
                        + (i < v.getVotes().size() ? " " + v.getVotes().get(i) : ""));
            }
            sb.append(e.getStartDate().getYear() + 1).append(" meeting: retiring ").append(names(g, v.getRetiringIds()))
                    .append(" | applicants ").append(names(g, v.getApplicantIds())).append(" | votes ")
                    .append(String.join(", ", polled)).append(" | elected ").append(names(g, v.getElectedIds()));
            if (v.hasSecondBallot()) {
                sb.append(" | second ").append(names(g, v.getSecondElectedIds()));
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    /** Each league's members (in list order) and the test-match winners: the save's 1893 outcome. */
    static String membership(SaveGame g) {
        StringBuilder sb = new StringBuilder();
        for (League l : g.getMainAuthority().getLeagues()) {
            List<Long> ids = new ArrayList<>();
            for (Club c : l.getLeagueClubs()) {
                ids.add(c.getId());
            }
            sb.append(l.getName()).append(l.isLapsed() ? " (lapsed)" : "").append(": ").append(names(g, ids))
                    .append('\n');
        }
        return sb.toString().trim();
    }

    private static String ties(SaveGame g, TestMatchSeries s) {
        StringBuilder sb = new StringBuilder("test matches:");
        java.util.Map<Long, Match> played = GameInvariants.playedById(g);
        for (TestMatchTie t : s.getTies()) {
            sb.append("\n  ").append(g.getClubById(t.getFirstClubId()).getName()).append(" (").append(t.getFirstPlace())
                    .append(") v ").append(g.getClubById(t.getSecondClubId()).getName()).append(" (")
                    .append(t.getSecondPlace()).append(") at ").append(t.getVenue()).append(":");
            for (Long id : t.getMatchIds()) {
                Match m = played.get(id);
                sb.append(' ').append(m.getMatchDateTime().toLocalDate()).append(' ')
                        .append(g.getClubById(m.getHomeClubId()).getName()).append(' ').append(m.getHomeGoals())
                        .append('-').append(m.getAwayGoals()).append(';');
            }
            sb.append(" winner ").append(g.getClubById(t.getWinnerId()).getName())
                    .append(t.isDecidedByCommittee() ? " (committee)" : "");
        }
        return sb.toString();
    }

    private static String names(SaveGame g, List<Long> ids) {
        List<String> out = new ArrayList<>();
        for (Long id : ids) {
            Club c = g.getClubById(id);
            out.add(c != null ? c.getName() : String.valueOf(id));
        }
        return String.join(", ", out);
    }

    private static CompetitionEdition edition(League league, int year) {
        for (CompetitionEdition e : league.getEditions()) {
            if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == year) {
                return e;
            }
        }
        return null;
    }
}
