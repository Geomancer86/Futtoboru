package com.rndmodgames.futtoboru.engine.fans;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.SupportersMood;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.season.AnnualMeeting;
import com.rndmodgames.futtoboru.engine.season.AnnualMeetingPage;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/** FAN-01: the supporters' mood, its causes in order of weight, its words, and that the annual meeting hears it. */
@Tag("slow") // D111: 31 s, over the 2 s of a per-merge test
class SupportersTests extends BaseTest {

    private SaveGame game;
    private Club mine;
    private Club other;
    private final LocalDateTime from = LocalDateTime.of(1888, 11, 3, 12, 0);
    private final LocalDateTime to = from.plusDays(7);

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        for (Club c : game.getAllClubs()) {
            if (!c.getId().equals(mine.getId()) && c.getStadium() != null) {
                other = c;
            }
        }
        mine.getPlayedMatches().clear();
        mine.getMatchIncomes().clear();
    }

    private Match match(long id, Club home, Club away, int hg, int ag, int type) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        m.setMatchDateTime(from.plusDays(2));
        m.setMatchType(type);
        m.setIsPlayed(true);
        return m;
    }

    @Test
    void bandsRunFromAngryToDevoted() {
        assertEquals(0, Supporters.band(0));
        assertEquals(0, Supporters.band(19));
        assertEquals(1, Supporters.band(20));
        assertEquals(2, Supporters.band(50));
        assertEquals(3, Supporters.band(60));
        assertEquals(4, Supporters.band(80));
        assertEquals(4, Supporters.band(100));
        assertEquals("supporters_mood_2", Supporters.bandKey(SupportersMood.EVEN));
    }

    @Test
    void aClubWithoutRecordReadsAsEven() {
        assertNull(mine.getSupporters());
        assertEquals(SupportersMood.EVEN, new SupportersMood().getMood());
        assertTrue(new SupportersMood().getCauses().isEmpty());
    }

    @Test
    void causesComeHeaviestFirstAndDerbiesCountOnlyInTheLeague() {
        mine.getPlayedMatches().add(match(1L, mine, other, 2, 0, Match.LEAGUE_MATCH));
        mine.getPlayedMatches().add(match(2L, other, mine, 4, 0, Match.LEAGUE_MATCH));
        mine.getPlayedMatches().add(match(3L, mine, other, 1, 0, Match.FRIENDLY_MATCH));
        MatchIncome gate = new MatchIncome();
        gate.setClubId(mine.getId());
        gate.setAttendance(mine.getStadium().getCapacity());
        gate.setMatchDate(from.plusDays(2));
        mine.getMatchIncomes().add(gate);

        List<CommitteeMover> all = Supporters.weekCauses(mine, m -> true, null, null, from, to);
        List<String> names = new ArrayList<>();
        for (CommitteeMover c : all) {
            names.add(c.getCause());
        }
        assertEquals(List.of(Supporters.HEAVY_DEFEAT, Supporters.WIN, Supporters.DERBY_WIN, Supporters.DERBY_DEFEAT,
                Supporters.WIN, Supporters.BIG_GATE), names);
        assertEquals(5, all.get(0).getWeight());
        assertEquals(1, all.get(4).getWeight(), "a friendly counts for little, and is no derby");
        assertEquals(1, count(all, Supporters.DERBY_WIN));
        assertEquals(1, count(all, Supporters.DERBY_DEFEAT));

        List<CommitteeMover> noRival = Supporters.weekCauses(mine, m -> false, null, null, from, to);
        assertEquals(0, count(noRival, Supporters.DERBY_WIN));
        assertFalse(noRival.stream().anyMatch(c -> c.getCause().startsWith("derby")));
    }

    private static int count(List<CommitteeMover> list, String cause) {
        int n = 0;
        for (CommitteeMover c : list) {
            if (c.getCause().equals(cause)) {
                n++;
            }
        }
        return n;
    }

    @Test
    void theLeaguePlaceMovesThemAtTheTopAndTheBottomOnly() {
        mine.setMatchesPlayed(5);
        assertEquals(Supporters.HIGH_PLACE,
                Supporters.weekCauses(mine, null, 1, 12, from, to).get(0).getCause());
        assertEquals(Supporters.LOW_PLACE,
                Supporters.weekCauses(mine, null, 12, 12, from, to).get(0).getCause());
        assertTrue(Supporters.weekCauses(mine, null, 6, 12, from, to).isEmpty());
        mine.setMatchesPlayed(2);
        assertTrue(Supporters.weekCauses(mine, null, 1, 12, from, to).isEmpty(), "too early in the season");
    }

    @Test
    void theMoodMovesByTheWeekDriftsBackAndStaysInRange() {
        SupportersMood s = new SupportersMood();
        Supporters.apply(s, List.of(new CommitteeMover(to, Supporters.WIN, true, 4, 1L)));
        assertEquals(54, s.getMood());
        for (int i = 0; i < 40; i++) {
            Supporters.apply(s, List.of(new CommitteeMover(to, Supporters.HEAVY_DEFEAT, false, 12, 1L)));
        }
        assertEquals(0, s.getMood());
        for (int i = 0; i < 60; i++) {
            Supporters.apply(s, new ArrayList<>());
        }
        assertTrue(Math.abs(s.getMood() - SupportersMood.EVEN) <= 3, "a quiet run of weeks leads back to the middle");
        assertEquals(SupportersMood.MAX_CAUSES, s.getCauses().size());
    }

    @Test
    void toldKeepsTheCausesOnTheMoodsSideWithoutRepeats() {
        SupportersMood s = new SupportersMood();
        s.setMood(70);
        s.getCauses().add(new CommitteeMover(to, Supporters.DEFEAT, false, 9, 1L));
        s.getCauses().add(new CommitteeMover(to, Supporters.WIN, true, 4, 2L));
        s.getCauses().add(new CommitteeMover(to, Supporters.WIN, true, 4, 3L));
        s.getCauses().add(new CommitteeMover(to, Supporters.BIG_GATE, true, 1, null));
        List<CommitteeMover> told = Supporters.told(s, 3);
        assertEquals(2, told.size());
        assertEquals(Supporters.WIN, told.get(0).getCause());
        assertEquals(Supporters.BIG_GATE, told.get(1).getCause());
        s.setMood(10);
        assertEquals(Supporters.DEFEAT, Supporters.told(s, 3).get(0).getCause());
    }

    @Test
    void theWeeklyJudgementWritesItForEveryClubAndTheLineReadsInWords() {
        mine.getPlayedMatches().add(match(1L, mine, other, 3, 0, Match.LEAGUE_MATCH));
        Supporters.weekly(game, mine, CommitteeManager.leagueOf(game, mine), from, to, new java.util.HashMap<>());
        assertNotNull(mine.getSupporters());
        assertTrue(mine.getSupporters().getMood() > SupportersMood.EVEN);
        Supporters.weekly(game, other, CommitteeManager.leagueOf(game, other), from, to, new java.util.HashMap<>());
        assertNotNull(other.getSupporters(), "AI clubs have it too");
        String line = Supporters.line(mine.getSupporters(), 2);
        assertFalse(line.startsWith("supporters_") || line.startsWith("!"), line);
        assertTrue(line.contains(LanguageModLoader.getValue("supporters_cause_win")), line);
    }

    @Test
    void theCauseLineDoesNotRepeatTheMoodWord() {
        SupportersMood s = Supporters.of(mine);
        s.setMood(85);
        String word = LanguageModLoader.getValue(Supporters.bandKey(85));
        assertFalse(Supporters.causeLine(s, 2).contains(word), "nothing yet: " + Supporters.causeLine(s, 2));
        s.getCauses().add(new CommitteeMover(to, Supporters.WIN, true, 4, 1L));
        String line = Supporters.causeLine(s, 2);
        assertFalse(line.contains(word), line);
        assertTrue(line.contains(LanguageModLoader.getValue("supporters_cause_win")), line);
    }

    @Test
    void theAnnualMeetingHearsTheSupporters() {
        SupportersMood s = Supporters.of(mine);
        s.setMood(85);
        s.getCauses().add(new CommitteeMover(to, Supporters.WIN, true, 4, 1L));
        AnnualMeetingRecord r = AnnualMeeting.build(mine, CommitteeManager.ensure(game, mine, application.random()),
                null, 3, 8, 1888, from.minusDays(300), to);
        assertEquals(85, r.getSupportersMood());
        assertEquals(List.of(Supporters.WIN), r.getSupportersCauses());
        game.getAnnualMeetings().add(r);
        AnnualMeetingPage page = AnnualMeetingPage.of(game, mine);
        assertNotNull(page.supporters);
        assertTrue(page.supporters.contains(LanguageModLoader.getValue("supporters_mood_4")), page.supporters);

        mine.setSupporters(null);
        AnnualMeetingRecord none = AnnualMeeting.build(mine, CommitteeManager.ensure(game, mine, application.random()),
                null, 3, 8, 1889, from.minusDays(300), to);
        assertNull(none.getSupportersMood(), "a club never judged says nothing");
    }
}
