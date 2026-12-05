package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.localization.BundleFragments;

/**
 * RULE-91: the 1891-92 laws that had no reader: the Football League's five-guinea levy on its members (meeting of 19
 * September 1891, {@code league.memberLevyPence}) is charged once on its day to every League club; the Manchester
 * meeting of February 1892 ({@code league.clubMajorityRule}) puts the League's majority rule in the minutes of a
 * club's limited-company vote.
 */
class Rule91LeagueLawsTest {

    private static final LocalDate LEVY_DAY = LocalDate.of(1891, 9, 19);
    private static final Function<String, String> EN = BundleFragments.builtIn("en_uk")::getProperty;

    @Test
    void theLevyFallsDueOnItsDayOnly() {
        assertEquals(0, EraRules.leagueLevyDuePence(null));
        assertEquals(0, EraRules.leagueLevyDuePence(LocalDate.of(1890, 9, 19)), "1890-91: no levy");
        assertEquals(0, EraRules.leagueLevyDuePence(LEVY_DAY.minusDays(1)), "the day before the meeting");
        assertEquals(1260, EraRules.leagueLevyDuePence(LEVY_DAY), "five guineas = 105 shillings = 1260d");
        assertEquals(0, EraRules.leagueLevyDuePence(LEVY_DAY.plusDays(1)), "charged once, not every day after");
        assertEquals(0, EraRules.leagueLevyDuePence(LocalDate.of(1892, 9, 19)), "not again a year later");
    }

    @Test
    void everyLeagueClubPaysOnceAndOnlyOnTheDay() {
        SaveGame game = new SaveGame();
        Club a = club(1L);
        Club b = club(2L);
        Club outside = club(3L);
        game.setAllClubs(new ArrayList<>(List.of(a, b, outside)));
        League league = new League();
        league.setId(10L);
        league.setDataId(Leagues.FOOTBALL_LEAGUE);
        league.setLeagueClubs(new ArrayList<>(List.of(a, b)));
        Authority fa = new Authority();
        fa.setLeagues(new ArrayList<>(List.of(league)));
        game.setMainAuthority(fa);
        game.setGameDate(LEVY_DAY.atTime(9, 0));

        assertEquals(0, LeagueLevy.daily(game, LEVY_DAY.minusDays(1)));
        assertEquals(2, LeagueLevy.daily(game, LEVY_DAY));
        assertEquals(0, LeagueLevy.daily(game, LEVY_DAY.plusDays(1)));
        BigDecimal fiveGuineas = new BigDecimal("5.25");
        assertEquals(0, new BigDecimal("100").subtract(fiveGuineas).compareTo(a.getClubBalance()), "" + a.getClubBalance());
        assertEquals(0, fiveGuineas.compareTo(b.getSeasonExpenditure()), "booked in the season's expenditure");
        assertEquals(0, new BigDecimal("100").compareTo(outside.getClubBalance()), "a club outside the League pays nothing");
        assertEquals(0, LeagueLevy.daily(null, LEVY_DAY));
    }

    @Test
    void theMajorityRuleHoldsFromFebruary1892() {
        assertFalse(EraRules.clubMajorityRule(null));
        assertFalse(EraRules.clubMajorityRule(LocalDate.of(1891, 12, 1)));
        assertTrue(EraRules.clubMajorityRule(LocalDate.of(1892, 5, 20)), "the 1892 annual meetings");
    }

    @Test
    void aCompanyVoteAfterTheRulingCitesIt() {
        AnnualMeetingRecord r = new AnnualMeetingRecord();
        assertNull(MeetingText.of(r, LocalDateTime.of(1892, 5, 20, 19, 0)), "no motion, no line");
        r.setCompanyMotion(AnnualMeetingRecord.MOTION_LOST, 41);
        String before = MeetingText.of(r, LocalDateTime.of(1891, 5, 20, 19, 0));
        String after = MeetingText.of(r, LocalDateTime.of(1892, 5, 20, 19, 0));
        assertFalse(before.contains("duly-constituted"), before);
        assertTrue(after.startsWith(before) && after.contains("duly-constituted"), after);
    }

    @Test
    void theEventsAreInCoreWithTheirText() {
        for (String id : List.of("press-1891-league-meeting-nets-levy-blackburn-fine",
                "press-1892-league-manchester-meeting-majority-ruling-accrington-moved")) {
            EraProfile.Event e = EraRules.loadedProfile().events().stream().filter(x -> x.id().equals(id)).findFirst()
                    .orElseThrow();
            assertEquals("E", e.activation(), id + ": a dated fact, not a vote");
            assertTrue(EN.apply("era." + id + ".title") != null && EN.apply("era." + id + ".body") != null, id);
        }
    }

    private static Club club(long id) {
        Club c = new Club("Club " + id);
        c.setId(id);
        c.setClubBalance(new BigDecimal("100"));
        return c;
    }

    /** The annual meeting's minutes line, reached from this package. */
    private static final class MeetingText {
        static String of(AnnualMeetingRecord r, LocalDateTime when) {
            return com.rndmodgames.futtoboru.engine.season.AnnualMeeting.companyMotionText(r, when);
        }
    }
}
