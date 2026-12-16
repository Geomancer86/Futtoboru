package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.fans.Derbies;
import com.rndmodgames.futtoboru.engine.morale.DressingRoomWord;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RIV-01b: the derby week. A letter three days before a derby; the committee weighs a derby result more (a win lifts,
 * a defeat costs), the same for every club; the derby word is offered on a derby only and says what it does.
 */
@Tag("slow") // D111: 19 s, over the 2 s of a per-merge test
class DerbyWeekTests extends BaseTest {

    private final LocalDateTime from = LocalDateTime.of(1888, 11, 3, 12, 0);
    private SaveGame game;
    private Club mine;
    private Club rival;
    private Club stranger;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = DatabaseLoader.getInstance().getClubByDataId("preston-north-end");
        rival = DatabaseLoader.getInstance().getClubByDataId("burnley");
        stranger = DatabaseLoader.getInstance().getClubByDataId("stoke");
    }

    private Match played(long id, Club home, Club away, int hg, int ag) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        m.setMatchDateTime(from.plusDays(2));
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setIsPlayed(true);
        return m;
    }

    private int delta(Club club, Match m, boolean derbyAware, List<CommitteeMover> movers) {
        club.getPlayedMatches().clear();
        club.getPlayedMatches().add(m);
        ClubCommittee c = CommitteeManager.ensure(game, club, Futtoboru.randomOf(application));
        c.setTargetPosition(null);
        return CommitteeManager.weeklyDelta(club, null, c, from, from.plusDays(7), new HashMap<>(), movers,
                derbyAware ? x -> Derbies.isDerby(game, x) : null);
    }

    @Test
    void aDerbyWinLiftsMoreAndADerbyDefeatCostsMore() {
        int plainWin = delta(mine, played(1L, mine, stranger, 2, 0), true, null);
        List<CommitteeMover> movers = new ArrayList<>();
        int derbyWin = delta(mine, played(2L, mine, rival, 2, 0), true, movers);
        assertEquals(2, derbyWin - plainWin, "derby-win-weight on top of the win");
        assertTrue(movers.stream().anyMatch(x -> CommitteeMover.DERBY_WIN.equals(x.getCause()) && x.isUp()));

        int plainLoss = delta(mine, played(3L, mine, stranger, 0, 1), true, null);
        movers.clear();
        int derbyLoss = delta(mine, played(4L, mine, rival, 0, 1), true, movers);
        assertEquals(3, plainLoss - derbyLoss, "derby-defeat-weight on top of the defeat");
        assertTrue(movers.stream().anyMatch(x -> CommitteeMover.DERBY_DEFEAT.equals(x.getCause()) && !x.isUp()));
    }

    @Test
    void theSameRuleHoldsForAnAiClubAndANonDerbyIsUnchanged() {
        int aiPlain = delta(rival, played(5L, rival, stranger, 1, 0), true, null);
        int aiDerby = delta(rival, played(6L, rival, mine, 1, 0), true, null);
        assertEquals(2, aiDerby - aiPlain);
        Match plain = played(7L, mine, stranger, 3, 1);
        assertEquals(delta(mine, plain, false, null), delta(mine, plain, true, null), "no derby, no change");
        Match derby = played(8L, mine, rival, 3, 1);
        assertEquals(delta(mine, derby, false, null) + 2, delta(mine, derby, true, null));
        Match friendly = played(9L, mine, rival, 3, 1);
        friendly.setMatchType(Match.FRIENDLY_MATCH);
        assertEquals(delta(mine, friendly, false, null), delta(mine, friendly, true, null), "a friendly is no derby");
    }

    private List<Message> letters() {
        return game.getAllMessages().stream().filter(m -> CommitteeManager.MSG_DERBY.equals(m.getMessageType()))
                .collect(Collectors.toList());
    }

    private Match scheduled(Club home, Club away, int daysAhead) {
        Match m = new Match();
        m.setId(99L);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(game.getGameDate().plusDays(daysAhead).withHour(15));
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setIsPlayed(false);
        mine.getScheduledMatches().clear();
        mine.getScheduledMatches().add(m);
        return m;
    }

    @Test
    void theDerbyLetterComesThreeDaysBeforeAndOnlyThen() {
        ClubCommittee c = CommitteeManager.ensure(game, mine, Futtoboru.randomOf(application));
        var messages = application.getGameEngine().getMessageManager();
        LocalDateTime today = game.getGameDate();
        scheduled(mine, rival, 3);
        CommitteeManager.derbyLetter(game, mine, c, today, messages);
        assertEquals(1, letters().size());
        String text = letters().get(0).getPlainTextMessage();
        assertTrue(text.contains(rival.getName()), text);
        assertTrue(text.contains("our own ground"), text);
        assertFalse(text.contains("{") || text.contains("msg_"), text);
        for (int ahead : new int[] { 0, 1, 2, 4 }) {
            scheduled(mine, rival, ahead);
            CommitteeManager.derbyLetter(game, mine, c, today, messages);
        }
        scheduled(mine, stranger, 3);
        CommitteeManager.derbyLetter(game, mine, c, today, messages);
        assertEquals(1, letters().size(), "no letter for another day or a match that is no derby");
    }

    @Test
    void theDerbyWordIsOfferedOnADerbyOnlyAndSaysItsRisk() {
        assertFalse(DressingRoomWord.kindsFor(false).contains(DressingRoomWord.DERBY));
        assertTrue(DressingRoomWord.kindsFor(true).contains(DressingRoomWord.DERBY));
        Match derby = scheduled(mine, rival, 1);
        assertTrue(DressingRoomWord.chooseIn(game, derby, mine, DressingRoomWord.DERBY));
        assertEquals(DressingRoomWord.DERBY, DressingRoomWord.wordOf(derby, mine));
        Match plain = scheduled(mine, stranger, 1);
        assertFalse(DressingRoomWord.chooseIn(game, plain, mine, DressingRoomWord.DERBY), "not on a plain match");
        assertTrue(DressingRoomWord.chooseIn(game, plain, mine, DressingRoomWord.TOWN));
        double win = DressingRoomWord.effect(DressingRoomWord.DERBY, 1, 0, 0, 0);
        double draw = DressingRoomWord.effect(DressingRoomWord.DERBY, 1, 1, 0, 0);
        double loss = DressingRoomWord.effect(DressingRoomWord.DERBY, 0, 1, 0, 0);
        assertTrue(win > DressingRoomWord.effect(DressingRoomWord.TOWN, 1, 0, 0, 0), "a bigger lift");
        assertTrue(draw < 0 && loss < DressingRoomWord.effect(DressingRoomWord.TOWN, 0, 1, 0, 0), "a bigger sting");
        assertEquals(4.0, DressingRoomWord.effect(DressingRoomWord.TOWN, 1, 0, 0, 0), 1e-9, "other words unchanged");
    }

    /** FIX-REV88-D (REV88-13): a friendly thrashing costs the committee one point, not a League defeat's three plus. */
    @Test
    void aHeavyFriendlyDefeatWeighsLikeAnyFriendlyDefeat() {
        Match narrow = played(10L, mine, stranger, 0, 1);
        narrow.setMatchType(Match.FRIENDLY_MATCH);
        Match heavy = played(11L, mine, stranger, 0, 10);
        heavy.setMatchType(Match.FRIENDLY_MATCH);
        List<CommitteeMover> movers = new ArrayList<>();
        assertEquals(delta(mine, narrow, false, null), delta(mine, heavy, false, movers), "0-10 friendly v 0-1");
        assertFalse(movers.stream().anyMatch(x -> CommitteeMover.HEAVY_DEFEAT.equals(x.getCause())));
        Match league = played(12L, mine, stranger, 0, 10);
        assertTrue(delta(mine, league, false, null) < delta(mine, heavy, false, null), "the League one still hurts");
    }
}
