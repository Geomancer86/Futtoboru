package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.finances.Budget;
import com.rndmodgames.futtoboru.system.SaveGame;

/** WHY-01a: the committee keeps what moved it in each weekly judgement, heaviest first, for every club. */
@Tag("slow") // D111: 15 s, over the 2 s of a per-merge test
class CommitteeMoversTests extends BaseTest {

    private SaveGame game;
    private Club mine;
    private Club other;
    private final LocalDateTime from = LocalDateTime.of(1888, 11, 3, 12, 0);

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
    }

    private List<CommitteeMover> week(Club club, ClubCommittee c) {
        List<CommitteeMover> movers = new ArrayList<>();
        int delta = CommitteeManager.weeklyDelta(club, CommitteeManager.leagueOf(game, club), c, from,
                from.plusDays(7), new HashMap<>(), movers);
        assertEquals(CommitteeManager.weeklyDelta(club, CommitteeManager.leagueOf(game, club), c, from,
                from.plusDays(7), new HashMap<>()), delta, "recording never changes the judgement");
        return CommitteeManager.byWeight(movers);
    }

    private static Match match(Long id, Club home, Club away, int hg, int ag, LocalDateTime when) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        m.setMatchDateTime(when);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setIsPlayed(true);
        return m;
    }

    @Test
    void aHeavyDefeatAndABigGateAppearInOrderOfWeight() {
        for (Club club : new Club[] { mine, other }) {
            club.getPlayedMatches().clear();
            club.getMatchIncomes().clear();
            club.getPlayedMatches().add(match(901L, club, mine == club ? other : mine, 0, 4, from.plusDays(2)));
            MatchIncome gate = new MatchIncome();
            gate.setClubId(club.getId());
            gate.setAttendance(club.getStadium().getCapacity());
            gate.setMatchDate(from.plusDays(2));
            club.getMatchIncomes().add(gate);
            club.setClubBalance(BigDecimal.valueOf(100));

            List<CommitteeMover> movers = week(club, new ClubCommittee());
            // FIX-AIMONEY: £100 in hand above the season's start (none set) pleases them too, after the gate
            assertEquals(3, movers.size(), club.getName() + ": " + movers.size());
            assertEquals(CommitteeMover.HEAVY_DEFEAT, movers.get(0).getCause());
            assertFalse(movers.get(0).isUp());
            assertEquals(5, movers.get(0).getWeight());
            assertEquals(901L, movers.get(0).getMatchId());
            assertEquals(CommitteeMover.BIG_GATE, movers.get(1).getCause());
            assertTrue(movers.get(1).isUp());
            assertEquals(CommitteeMover.MONEY_IN_HAND, movers.get(2).getCause());
            assertTrue(movers.get(2).isUp());
        }
    }

    @Test
    void theDebtIsRecordedWheneverItsLevelWeighs() {
        mine.getPlayedMatches().clear();
        mine.getMatchIncomes().clear();
        Budget b = new Budget();
        b.setFacilityLimit(BigDecimal.valueOf(1000));
        mine.setBudget(b);
        mine.setClubBalance(BigDecimal.valueOf(-1500));
        List<CommitteeMover> movers = week(mine, new ClubCommittee());
        assertEquals(CommitteeMover.DEBT, movers.get(0).getCause());
        assertEquals(CommitteeManager.debtWeight(mine), movers.get(0).getWeight());

        mine.setClubBalance(BigDecimal.valueOf(-10));
        ClubCommittee promised = new ClubCommittee();
        promised.setKeepBalancePositive(true);
        movers = week(mine, promised);
        assertEquals(CommitteeMover.BROKEN_PROMISE, movers.get(0).getCause(), "in the red, not yet a debt level");
    }

    @Test
    void theReadoutMirrorsTheJudgementsLines() {
        assertEquals(CommitteeManager.WARNING_BELOW, com.rndmodgames.futtoboru.tables.club.CommitteeReadout.WARNING_BELOW);
        assertEquals(CommitteeManager.FINAL_WARNING_BELOW,
                com.rndmodgames.futtoboru.tables.club.CommitteeReadout.FINAL_WARNING_BELOW);
        assertEquals(CommitteeManager.DISMISS_BELOW, com.rndmodgames.futtoboru.tables.club.CommitteeReadout.DISMISS_BELOW);
    }

    @Test
    void theLastSixAreKeptNewestFirst() {
        ClubCommittee c = new ClubCommittee();
        for (int w = 0; w < 4; w++) {
            List<CommitteeMover> week = new ArrayList<>();
            week.add(new CommitteeMover(from.plusDays(7L * w), CommitteeMover.WIN, true, 3, null));
            week.add(new CommitteeMover(from.plusDays(7L * w), CommitteeMover.BIG_GATE, true, 1, null));
            c.addMovers(week);
        }
        assertEquals(ClubCommittee.MAX_MOVERS, c.getMovers().size());
        assertEquals(from.plusDays(21), c.getMovers().get(0).getWeek());
        assertEquals(CommitteeMover.WIN, c.getMovers().get(0).getCause());
        assertEquals(from.plusDays(7), c.getMovers().get(5).getWeek());
    }
}
