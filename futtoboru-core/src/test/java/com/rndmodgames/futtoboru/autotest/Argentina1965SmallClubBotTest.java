package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.Leagues;

/**
 * ARG-LONG (b): an Argentine Primera C club (Almirante Brown, in the 1965 pack's C list) played from 1 April 1965
 * through the 1967 rollover (two seasons), so a promotion or a level change crosses the digest and full-detail line
 * (PyramidRollover, DetailCrossing) if the table sends it. No exception, a sane squad and finite money each month, the
 * dated fixtures played. Prints one LONG65 line. Jenkins nightly only ({@code Jenkinsfile.long}): never run locally.
 */
@Tag("slow")
class Argentina1965SmallClubBotTest extends BaseTest {

    static final LocalDate END = LocalDate.of(1967, 1, 31);
    static final String CLUB = "club-almirante-brown";

    static Career1965 run;
    static final Set<String> levels = new LinkedHashSet<>();
    static final List<String> insane = new ArrayList<>();

    @BeforeAll
    static void play() {
        run = Career1965.start("1965", "argentina", CLUB, List.of("argentina"), false);
        levels.add(level());
        for (YearMonth m = YearMonth.of(1965, 4); !m.atEndOfMonth().isAfter(END) && run.problems.isEmpty(); m = m
                .plusMonths(1)) {
            run.playTo(m.atEndOfMonth());
            if (!run.problems.isEmpty()) {
                break; // FIX-LONG1: a lost club ("no club since ...") is a problem, not an NPE
            }
            Club own = run.game.getCurrentClub();
            int men = own.getPlayers().size();
            if (men < 14 || men > 60) {
                insane.add(m + " squad " + men);
            }
            if (own.getClubBalance() == null || own.getClubBalance().abs().compareTo(Career1965.BALANCE_LIMIT) >= 0) {
                insane.add(m + " balance " + own.getClubBalance());
            }
            levels.add(level());
        }
        run.playTo(END);
        Club own = run.game.getCurrentClub();
        System.out.println(run.longReport("Argentina1965SmallClubBot") + ", levels " + levels + ", squad "
                + (own == null ? "-" : own.getPlayers().size()) + ", balance "
                + (own == null ? "-" : own.getClubBalance()) + ", insane " + insane);
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    private static String level() {
        Club own = run.game.getCurrentClub();
        for (League l : Leagues.all(run.game)) {
            if (l.getLeagueClubs() != null && l.getLeagueClubs().contains(own)) {
                return Leagues.dataIdOf(run.game, l);
            }
        }
        return "none";
    }

    @Test
    void twoYearsRunWithoutAnExceptionOrAStall() {
        assertTrue(run.problems.isEmpty(), run.problems.toString());
        assertEquals(END.plusDays(1), run.today());
    }

    @Test
    void theClubStaysInSomeLeague() {
        assertFalse(levels.contains("none"), "levels met: " + levels);
    }

    @Test
    void squadAndMoneyStaySane() {
        assertEquals(List.of(), insane);
    }

    @Test
    void everyDatedFixtureIsPlayed() {
        assertEquals(List.of(), run.unplayedLeagueFixtures(END));
    }
}
