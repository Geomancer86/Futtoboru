package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.BoardBook;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/** GP-09b: the transfer purse by the chairman's trait, the warning and refusal of a bid, sales giving back, asks, AI rates. */
class TransferPurseTest extends BaseTest {

    private EngineTestWorld world;
    private Club club;
    private Club other;

    private static GameData data() {
        return DatabaseLoader.getInstance().getGameData();
    }

    @BeforeEach
    void world() {
        application.setSeed(1965L);
        world = new EngineTestWorld(application, 2);
        club = world.club(0);
        other = world.club(1);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(club.getId());
        world.game.setOwner(owner);
        world.game.setGameDate(LocalDateTime.of(1890, 10, 6, 12, 0));
        club.setClubBalance(new BigDecimal("120"));
        for (Club c : new Club[] { club, other }) {
            for (Player p : c.getPlayers()) {
                if (c.getContractForPlayer(p.getId()) == null) {
                    PlayerContract pc = new PlayerContract(p.getId(), c.getId(), 12);
                    pc.setSeason(1890);
                    pc.setWeeklyWage(BigDecimal.ZERO);
                    pc.setIsActive(true);
                    c.addPlayerContract(pc);
                }
            }
        }
    }

    private BoardBook board(Club c, String chairman, String manager) {
        BoardBook b = new BoardBook();
        b.setChairmanTrait(chairman);
        b.setManagerTrait(manager);
        c.setBoard(b);
        return b;
    }

    @Test
    void theBudgetFollowsTheChairmanAndABidIsWarnedThenRefusedAndASaleGivesBack() {
        board(club, "thrifty", "cautious");
        BigDecimal thrifty = TransferBudget.of(world.game, club, data());
        assertNotNull(thrifty);
        board(club, "ambitious", "cautious");
        BigDecimal ambitious = TransferBudget.of(world.game, club, data());
        assertTrue(ambitious.compareTo(thrifty) > 0, "an ambitious chairman sets aside more: " + ambitious + " v " + thrifty);

        BigDecimal budget = TransferBudget.purse(world.game, club, data()).left();
        assertEquals(TransferBudget.Verdict.OK, TransferBudget.verdict(world.game, club, budget, data()));
        // an ambitious chairman lets a fee past the purse by his leeway (a warning), not by far (refused)
        assertEquals(TransferBudget.Verdict.WARN,
                TransferBudget.verdict(world.game, club, budget.add(BigDecimal.ONE), data()));
        assertEquals(TransferBudget.Verdict.REFUSE,
                TransferBudget.verdict(world.game, club, budget.multiply(BigDecimal.TEN), data()));
        // a thrifty one lets none
        board(club, "thrifty", "cautious");
        BigDecimal t = TransferBudget.purse(world.game, club, data()).left();
        assertEquals(TransferBudget.Verdict.REFUSE,
                TransferBudget.verdict(world.game, club, t.add(BigDecimal.ONE), data()));

        // an agreed fee spends the buyer's purse; the seller gets a share of it back
        board(other, "patient", "cautious");
        BigDecimal otherBefore = TransferBudget.purse(world.game, other, data()).left();
        BigDecimal fee = new BigDecimal("40");
        TransferBudget.settle(world.game, club, other, fee, data());
        assertEquals(0, t.subtract(fee).compareTo(TransferBudget.purse(world.game, club, data()).left()));
        assertTrue(TransferBudget.purse(world.game, other, data()).left().compareTo(otherBefore) > 0,
                "the seller's purse grows by a share of the fee");
    }

    @Test
    void theManagerAsksForMoneyOnceAYearAndTheChairmanAnswersByHisTraitAndTheBoardsConfidence() {
        board(club, "ambitious", "cautious");
        club.setCommittee(new ClubCommittee());
        club.getCommittee().setConfidence(10);
        assertEquals("no", TransferBudget.request(world.game, club, TransferBudget.MONEY, data()));
        assertEquals("already", TransferBudget.request(world.game, club, TransferBudget.MONEY, data()));
        club.getBoard().setMoneyAskedSeason(0);
        club.getCommittee().setConfidence(90);
        BigDecimal before = TransferBudget.purse(world.game, club, data()).left();
        assertEquals("yes", TransferBudget.request(world.game, club, TransferBudget.MONEY, data()));
        assertTrue(TransferBudget.purse(world.game, club, data()).left().compareTo(before) > 0);
        assertEquals("yes", TransferBudget.request(world.game, club, TransferBudget.GROUND, data()));
    }

    @Test
    void aSpendingManagerBidsMoreOftenThanACautiousOne() {
        board(club, "patient", "wheeler-dealer");
        board(other, "patient", "cautious");
        double spender = TransferBudget.bidRate(world.game, club, data());
        double cautious = TransferBudget.bidRate(world.game, other, data());
        assertTrue(spender > cautious, spender + " v " + cautious);
    }
}
