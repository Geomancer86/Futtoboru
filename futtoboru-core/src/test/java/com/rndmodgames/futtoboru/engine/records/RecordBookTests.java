package com.rndmodgames.futtoboru.engine.records;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubRecords;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;

/** AN-02: club records come from the matches played (league and cup), for every club, and nothing else. */
class RecordBookTests extends BaseTest {

    private EngineTestWorld world;
    private MatchResultRecorder recorder;
    private Club a;
    private Club b;
    private int day;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        recorder = new MatchResultRecorder(application, world.engine.getMessageManager());
        a = world.club(0);
        b = world.club(1);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(a.getId());
        world.game.setOwner(owner);
        day = 0;
    }

    private Match play(Club home, Club away, int hg, int ag, int gate, int type) {
        Match m = world.leagueMatch(home, away);
        m.setMatchType(type);
        m.setMatchDateTime(LocalDateTime.of(1888, 9, 8, 15, 0).plusDays(7L * day++));
        m.setAttendance(gate);
        EngineTestWorld.score(m, hg, ag);
        recorder.record(m);
        return m;
    }

    private long letters() {
        return world.game.getAllMessages().stream().filter(x -> RecordBook.MSG_RECORD.equals(x.getMessageType())).count();
    }

    @Test
    void theRecordsMatchTheStoredMatches() {
        play(a, b, 2, 0, 3000, Match.LEAGUE_MATCH);
        play(b, a, 1, 1, 4000, Match.LEAGUE_MATCH);
        play(a, b, 5, 1, 2500, Match.LEAGUE_MATCH);
        play(b, a, 0, 1, 3500, Match.CUP_MATCH);
        ClubRecords r = a.getRecords();
        assertEquals(5, r.getBiggestWinFor());
        assertEquals(1, r.getBiggestWinAgainst());
        assertEquals(b.getId(), r.getBiggestWinOpponentId());
        assertEquals(3000, r.getRecordGate(), "only gates at its own ground: 3000 then 2500");
        assertEquals(9, r.getBestSeasonGoals(), "2 + 1 + 5 + 1");
        assertEquals(4, r.getUnbeatenBest());
        assertEquals(4, a.getPlayedMatches().size());
        ClubRecords rb = b.getRecords();
        assertEquals(4000, rb.getRecordGate(), "an AI club keeps its book too");
        assertNull(rb.getBiggestWinFor(), "B never won");
        assertEquals(0, rb.getUnbeatenNow());
    }

    @Test
    void friendliesAndUnplayedMatchesAreNotCounted() {
        a.setClubBalance(java.math.BigDecimal.TEN);
        b.setClubBalance(java.math.BigDecimal.TEN);
        play(a, b, 9, 0, 9000, Match.FRIENDLY_MATCH);
        Match open = world.leagueMatch(a, b);
        open.setHomeGoals(7);
        open.setAwayGoals(0);
        RecordBook.afterMatch(world.game, open, null);
        assertNull(a.getRecords(), "no league or cup match played yet");
        play(a, b, 1, 0, 1000, Match.LEAGUE_MATCH);
        assertEquals(1, a.getRecords().getBiggestWinFor());
        assertEquals(1, a.getRecords().getMatches());
    }

    @Test
    void aRecordLetterIsOneShortLetterAtMostOneAMonth() {
        for (int i = 0; i < 5; i++) {
            play(a, b, 1, 0, 1000, Match.LEAGUE_MATCH);
        }
        assertEquals(0, letters(), "the first matches break every record: no letter");
        play(a, b, 4, 0, 1500, Match.LEAGUE_MATCH); // biggest win, record gate, run of 6
        assertEquals(1, letters());
        String text = world.game.getAllMessages().stream().filter(x -> RecordBook.MSG_RECORD.equals(x.getMessageType()))
                .findFirst().get().getPlainTextMessage();
        assertTrue(text.split("\n").length <= 2, text);
        assertFalse(text.contains("{"), text);
        play(a, b, 6, 0, 2000, Match.LEAGUE_MATCH); // a week later: another record, but no second letter yet
        assertEquals(1, letters());
        assertEquals(6, a.getRecords().getBiggestWinFor());
        day += 4; // a month later
        play(a, b, 8, 0, 2500, Match.LEAGUE_MATCH);
        assertEquals(2, letters());
    }

    @Test
    void anAiClubsRecordWritesNoLetter() {
        Club c = world.club(2);
        Club d = world.club(3);
        for (int i = 0; i < 8; i++) {
            play(c, d, i + 1, 0, 1000 + i, Match.LEAGUE_MATCH);
        }
        assertEquals(8, c.getRecords().getBiggestWinFor());
        assertEquals(0, letters());
    }

    @Test
    void theSeasonsGoalsStartAgainEachSeason() {
        play(a, b, 3, 0, 1000, Match.LEAGUE_MATCH);
        Match next = world.leagueMatch(a, b);
        next.setMatchType(Match.LEAGUE_MATCH);
        next.setMatchDateTime(LocalDateTime.of(1889, 9, 7, 15, 0));
        EngineTestWorld.score(next, 1, 0);
        recorder.record(next);
        assertEquals(1, a.getRecords().getSeasonGoals());
        assertEquals(3, a.getRecords().getBestSeasonGoals());
        assertEquals(1888, a.getRecords().getBestSeasonYear());
    }

    @Test
    void theCareerCountsOnlyThePlayersClub() {
        Career.seasonServed(world.game, a);
        Career.seasonServed(world.game, b);
        Career.cupWon(world.game, a);
        Career.manSigned(world.game, a);
        Career.manSigned(world.game, a);
        Career.manSigned(world.game, b);
        Career.dismissed(world.game, a);
        Career.dismissed(world.game, a);
        assertEquals(1, world.game.getCareerRecord().getSeasons());
        assertEquals(1, world.game.getCareerRecord().getCups());
        assertEquals(2, world.game.getCareerRecord().getMenSigned());
        assertEquals(1, world.game.getCareerRecord().getDismissedBy().size(), "each club once");
    }
}
