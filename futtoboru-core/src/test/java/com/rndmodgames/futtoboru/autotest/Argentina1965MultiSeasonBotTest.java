package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ComisionElection;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.save.GameFingerprint;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * ARG-LONG (a): an Argentine career as Boca Juniors from 1 April 1965 through the 1968 rollover (three calendar-year
 * seasons), sampled at every month end: no exception or stall, every dated League fixture played, the Primera 18 then 20,
 * the 1966 Copa Libertadores played, a comision election each year, the m$n books finite and the wage bill running, a
 * save, encode, decode and rebind at the end of 1966 with the same {@link GameFingerprint}, and every AI League squad of
 * 16 men or more at the end. Whatever 1967 format the data gives is accepted. Prints one LONG65 line.
 * Jenkins nightly only ({@code Jenkinsfile.long}): never run locally.
 */
@Tag("slow")
class Argentina1965MultiSeasonBotTest extends BaseTest {

    static final LocalDate ROLLOVER = LocalDate.of(1968, 1, 31);
    static final LocalDate SAVE_DAY = LocalDate.of(1966, 12, 31);
    static final LocalDateTime STAMP = LocalDateTime.of(2000, 1, 1, 0, 0);
    static final String PRIMERA = "argentine-primera-division";

    static Career1965 run;
    static int primeraAtStart;
    static int primera1966;
    static int libertadoresBy1966End;
    static final TreeSet<Integer> electionYears = new TreeSet<>();
    static final List<String> noWages = new ArrayList<>();
    static final List<String> shortSquads = new ArrayList<>();
    static String saveCheck = "not reached";

    @BeforeAll
    static void play() {
        run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
        for (YearMonth m = YearMonth.of(1965, 4); !m.atEndOfMonth().isAfter(ROLLOVER) && run.problems.isEmpty(); m = m
                .plusMonths(1)) {
            run.playTo(m.atEndOfMonth());
            if (!run.problems.isEmpty()) {
                break;
            }
            sample(m);
            if (m.atEndOfMonth().equals(SAVE_DAY)) {
                roundTrip();
            }
        }
        // the 1968 rollover itself
        run.playTo(ROLLOVER);
        sampleSquads();
        System.out.println(run.longReport("Argentina1965MultiSeasonBot") + ", Primera " + primeraAtStart + "->"
                + primera1966 + ", libertadores by end 1966 " + libertadoresBy1966End + ", elections " + electionYears
                + ", save " + saveCheck + ", short AI squads " + shortSquads + ", no-wage months " + noWages);
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    private static void sample(YearMonth m) {
        League primera = Leagues.byDataId(run.game, PRIMERA);
        int size = primera == null || primera.getLeagueClubs() == null ? 0 : primera.getLeagueClubs().size();
        if (m.equals(YearMonth.of(1965, 4))) {
            primeraAtStart = size;
        } else if (m.equals(YearMonth.of(1966, 4))) {
            primera1966 = size;
        }
        Club own = run.game.getCurrentClub();
        if (own == null) {
            return; // FIX-LONG1: a comision that voted him out (MGR-12) is already a problem ("no club since ...")
        }
        ComisionElection e = own.getCommittee() == null ? null : own.getCommittee().getElection();
        if (e != null && e.getDay() != null) {
            electionYears.add(e.getDay().getYear());
        }
        BigDecimal bill = BigDecimal.ZERO;
        if (own.getPlayerContracts() != null) {
            for (PlayerContract pc : own.getPlayerContracts()) {
                if (pc != null && pc.getWeeklyWage() != null) {
                    bill = bill.add(pc.getWeeklyWage());
                }
            }
        }
        if (bill.signum() <= 0) {
            noWages.add(m.toString());
        }
        if (m.equals(YearMonth.of(1966, 12))) {
            libertadoresBy1966End = libertadores();
        }
    }

    private static int libertadores() {
        int n = 0;
        for (String k : run.playedByCompetition.keySet()) {
            if (k.contains("libertadores")) {
                n += run.played(k);
            }
        }
        return n;
    }

    private static void sampleSquads() {
        for (League l : Leagues.all(run.game)) {
            if (l.getLeagueClubs() == null) {
                continue;
            }
            for (Club c : l.getLeagueClubs()) {
                if (c.getCountry() != null && "argentina".equals(c.getCountry().getDataId())
                        && c != run.game.getCurrentClub() && c.getPlayers().size() < 16) {
                    shortSquads.add(c.getDataId() + "=" + c.getPlayers().size());
                }
            }
        }
    }

    private static void roundTrip() {
        String text = SaveCodec.encode(run.game, "ARG-LONG round trip", STAMP);
        String live = GameFingerprint.of(run.game).toString();
        LoadResult back = SaveCodec.decode(text);
        // the decode bound the database to the copy; the bot plays on with the live game (FIX-CLUBREF)
        SaveCodec.rebind(run.game);
        if (!back.isLoaded()) {
            saveCheck = "did not load: " + back;
            return;
        }
        saveCheck = live.equals(GameFingerprint.of(back.getGame()).toString()) ? "identical" : "DIFFERS";
    }

    @Test
    void threeYearsRunThroughTheRolloverWithoutAnExceptionOrAStall() {
        assertTrue(run.problems.isEmpty(), run.problems.toString());
        assertEquals(ROLLOVER.plusDays(1), run.today());
    }

    @Test
    void everyDatedFixtureIsPlayed() {
        assertEquals(List.of(), run.unplayedLeagueFixtures(ROLLOVER));
    }

    @Test
    void thePrimeraGrowsFrom18To20ForTheFirstFullSeasonAfter() {
        assertEquals(18, primeraAtStart);
        assertEquals(20, primera1966);
    }

    @Test
    void theCopaLibertadores1966IsPlayed() {
        assertTrue(libertadoresBy1966End > 0, "libertadores matches played by the end of 1966: " + run.playedByCompetition);
    }

    @Test
    void aComisionElectionIsHeldEachYear() {
        assertTrue(electionYears.containsAll(List.of(1965, 1966, 1967)), "election years: " + electionYears);
    }

    @Test
    void theBooksAreFiniteAndWagesAreWaged() {
        assertTrue(noWages.isEmpty(), "months with no wage bill: " + noWages);
        assertEquals(List.of(), run.problems);
    }

    @Test
    void aSaveAtTheEndOf1966LoadsIdenticalAndTheCareerContinues() {
        assertEquals("identical", saveCheck);
    }

    @Test
    void theAiSquadsStayAtSixteenOrMore() {
        assertTrue(shortSquads.isEmpty(), "short AI squads after three years: " + shortSquads);
    }
}
