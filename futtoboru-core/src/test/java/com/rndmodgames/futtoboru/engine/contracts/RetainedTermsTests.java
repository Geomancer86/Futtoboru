package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.RetainedTerms.Action;
import com.rndmodgames.futtoboru.engine.contracts.RetainedTerms.RowState;

/**
 * RET-02d: the open list's state table, one transition per test. Each press of the screen moves a man from one state
 * to the next through {@link ContractManager} ({@code offerAsking}, {@code retain}, {@code changeOfferedWage},
 * {@code withdraw}, {@code release}, {@code sendTerms}, {@code meetHisTerms}), and each state offers exactly its
 * presses (none while the terms are with him or settled).
 */
public class RetainedTermsTests extends BaseTest {

    private static final LocalDateTime APRIL = LocalDateTime.of(1889, 4, 20, 12, 0);

    private EngineTestWorld world;
    private ContractManager contracts;
    private Club mine;
    private PlayerContract pro;
    private Player proMan;
    private PlayerContract amateur;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        contracts = world.engine.getContractManager();
        mine = world.club(0);
        mine.getStadium().setCapacity(40000); // ARG68-09: these tests read terms inside the band, not a small club's means
        FollowAdviceTests.squad(world, mine, 12);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        world.game.setContractsSeason(1888);
        world.game.setGameDate(APRIL);
        proMan = mine.getPlayers().get(0);
        pro = mine.getContractForPlayer(proMan.getId());
        amateur = mine.getContractForPlayer(mine.getPlayers().get(10).getId());
        assertFalse(pro.isAmateur());
        assertTrue(amateur.isAmateur());
    }

    private BigDecimal asking(Player p) {
        return contracts.askingFor(mine, p); // the ask the draft reads: means band + askNear (ENG65MB/MC/C)
    }

    @Test
    void anUndecidedManOffersTheThreeFirstPresses() {
        assertEquals(RowState.UNDECIDED, RetainedTerms.stateOf(pro));
        assertEquals(List.of(Action.OFFER_ASKING, Action.OFFER_OTHER, Action.LET_GO), RetainedTerms.actions(pro, 0));
        assertEquals(List.of(Action.OFFER_ASKING, Action.LET_GO), RetainedTerms.actions(amateur, 0),
                "an amateur has no wage to set");
        assertFalse(RetainedTerms.termsEditable(pro));
    }

    @Test
    void offerWhatHeAsksDraftsHisAskAndHeWantsNothingMore() {
        assertTrue(contracts.offerAsking(mine, pro));
        assertEquals(RowState.DRAFTED, RetainedTerms.stateOf(pro));
        assertEquals(asking(proMan), pro.getOfferedWage());
        assertEquals(pro.getSummerWage(), pro.getOfferedSummerWage());
        assertEquals(0, ContractTerms.wantsMore(pro, pro.getOfferedWage(), pro.getOfferedSummerWage(), asking(proMan)));
        assertEquals(List.of(Action.CHANGE_TERMS, Action.WITHDRAW, Action.LET_GO), RetainedTerms.actions(pro, 0));
        assertTrue(RetainedTerms.termsEditable(pro));
        assertTrue(RetainedTerms.sendable(pro));
        assertNull(pro.getOfferSentDate(), "a draft only: nothing is sent");
    }

    @Test
    void offerOtherTermsDraftsHisPresentTermsAndTheStepperMovesThem() {
        contracts.retain(pro);
        assertEquals(RowState.DRAFTED, RetainedTerms.stateOf(pro));
        assertEquals(pro.getWeeklyWage(), pro.getOfferedWage());
        contracts.changeOfferedWage(mine, pro, 2);
        assertEquals(ContractBand.shillings(pro.getWeeklyWage()) + 2, ContractBand.shillings(pro.getOfferedWage()));
        assertEquals(ContractBand.ofShillings(2), RetainedTerms.weeklyChange(pro));
    }

    @Test
    void withdrawMakesHimUndecidedAgain() {
        contracts.offerAsking(mine, pro);
        assertTrue(contracts.withdraw(pro));
        assertEquals(RowState.UNDECIDED, RetainedTerms.stateOf(pro));
        assertNull(pro.getRetain());
        assertNull(pro.getOfferedWage());
    }

    @Test
    void letHimGoAndKeepHimAfterAll() {
        contracts.release(pro);
        assertEquals(RowState.NOT_RETAINED, RetainedTerms.stateOf(pro));
        assertEquals(List.of(Action.KEEP_AFTER_ALL), RetainedTerms.actions(pro, 0));
        contracts.retain(pro);
        assertEquals(RowState.DRAFTED, RetainedTerms.stateOf(pro));
    }

    @Test
    void sentTermsOfferNoPressUntilHeAnswers() {
        contracts.offerAsking(mine, pro);
        assertEquals(1, contracts.sendTerms(mine));
        assertEquals(RowState.SENT, RetainedTerms.stateOf(pro));
        assertTrue(RetainedTerms.actions(pro, 0).isEmpty());
        assertFalse(contracts.withdraw(pro), "the terms are with him");
        assertFalse(contracts.offerAsking(mine, pro));
    }

    @Test
    void acceptedIsSettled() {
        contracts.offerAsking(mine, pro);
        pro.setAnswer(PlayerContract.Answer.ACCEPTED);
        assertEquals(RowState.ACCEPTED, RetainedTerms.stateOf(pro));
        assertTrue(RetainedTerms.actions(pro, 0).isEmpty());
        assertFalse(contracts.withdraw(pro));
    }

    @Test
    void meetHisTermsAddsWhatHeWantsAndDraftsAgain() {
        contracts.retain(pro);
        contracts.changeOfferedWage(mine, pro, -10);
        contracts.sendTerms(mine);
        pro.setAnswer(PlayerContract.Answer.DECLINED);
        pro.setRefusalReason(ContractTerms.REFUSED_WAGE);
        int wants = ContractTerms.wantsMore(pro, pro.getOfferedWage(), pro.getOfferedSummerWage(), asking(proMan));
        assertTrue(wants > 0);
        assertEquals(RowState.DECLINED, RetainedTerms.stateOf(pro));
        assertEquals(List.of(Action.MEET_TERMS, Action.CHANGE_TERMS, Action.LET_GO),
                RetainedTerms.actions(pro, wants));
        int before = ContractBand.shillings(pro.getOfferedWage());
        assertEquals(wants, contracts.meetHisTerms(mine, pro));
        assertEquals(before + wants, ContractBand.shillings(pro.getOfferedWage()));
        assertEquals(RowState.DRAFTED, RetainedTerms.stateOf(pro));
        assertEquals(0, ContractTerms.wantsMore(pro, pro.getOfferedWage(), pro.getOfferedSummerWage(), asking(proMan)));
        assertEquals(0, contracts.meetHisTerms(mine, pro), "not declined any more: nothing to meet");
    }

    @Test
    void aRefusalWithNoSumOffersNoMeetHisTerms() {
        assertEquals(List.of(Action.CHANGE_TERMS, Action.LET_GO), declined(0));
    }

    private List<Action> declined(int wants) {
        contracts.offerAsking(mine, pro);
        pro.setAnswer(PlayerContract.Answer.DECLINED);
        return RetainedTerms.actions(pro, wants);
    }

    @Test
    void theCountsFollowEveryPress() {
        List<PlayerContract> ending = contracts.endingContracts(mine);
        int n = ending.size();
        assertEquals(new RetainedTerms.Counts(n, 0, 0, 0), RetainedTerms.counts(ending));
        contracts.offerAsking(mine, pro);
        assertEquals(new RetainedTerms.Counts(n - 1, 1, 0, 0), RetainedTerms.counts(ending));
        contracts.release(amateur);
        assertEquals(new RetainedTerms.Counts(n - 2, 1, 0, 1), RetainedTerms.counts(ending));
        contracts.sendTerms(mine);
        assertEquals(new RetainedTerms.Counts(n - 2, 0, 1, 1), RetainedTerms.counts(ending));
    }

    @Test
    void theBillAsTheListStandsCountsOnlyTheMenKept() {
        assertEquals(0, RetainedTerms.billAsListStands(mine, 1888).signum(), "nobody kept yet");
        contracts.offerAsking(mine, pro);
        assertEquals(pro.getOfferedWage(), RetainedTerms.billAsListStands(mine, 1888));
    }

    @Test
    void theYearCostIs35WeeksAnd17SummerWeeks() {
        contracts.retain(pro);
        pro.setOfferedWage(ContractBand.ofShillings(30));
        pro.setOfferedSummerWage(ContractBand.ofShillings(15));
        // 35 x 30s + 17 x 15s = 1305s
        assertEquals(ContractBand.shillings(RetainedTerms.yearCost(pro)), 1050 + 255 + 35
                * ContractBand.shillings(pro.getWeeklyExpenses()));
    }

    @Test
    void theLikelyAnswerWordFollowsTheChance() {
        assertEquals("retained_likely_certain", RetainedTerms.likelyKey(0.9));
        assertEquals("retained_likely_likely", RetainedTerms.likelyKey(0.7));
        assertEquals("retained_likely_doubtful", RetainedTerms.likelyKey(0.4));
        assertEquals("retained_likely_refuse", RetainedTerms.likelyKey(0.1));
        contracts.offerAsking(mine, pro);
        String asked = RetainedTerms.likelyKey(RetainedTerms.chance(world.game, mine, proMan, pro, asking(proMan),
                APRIL.toLocalDate()));
        contracts.changeOfferedWage(mine, pro, -15);
        String cut = RetainedTerms.likelyKey(RetainedTerms.chance(world.game, mine, proMan, pro, asking(proMan),
                APRIL.toLocalDate()));
        assertEquals("retained_likely_certain", asked, "what he asks: he will sign");
        assertFalse(asked.equals(cut), "a cut of 15s changes the word");
    }

    @Test
    void theBandMarksSitInsideTheBar() {
        ContractBand band = contracts.bandOf(mine, 1889);
        contracts.offerAsking(mine, pro);
        RetainedTerms.BandMarks m = RetainedTerms.marks(band, asking(proMan), pro);
        assertEquals(m.ask(), m.offer());
        assertTrue(m.share(m.ask()) >= 0f && m.share(m.ask()) <= 1f);
        assertEquals(0f, m.share(m.floor() - 5));
        assertEquals(1f, m.share(m.ceiling() + 5));
    }
}
