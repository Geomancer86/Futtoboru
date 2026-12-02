package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SQD-02: better terms. A raise within the committee's band is agreed alone, above it the committee votes; a raise
 * lifts his spirits, is kept for the next approach, is not repeated for {@link BetterTerms#COOLDOWN_DAYS} days, and
 * AI clubs answer a rival's call by the same function (own stream, same seed same answer).
 */
class BetterTermsTests extends BaseTest {

    private static final LocalDateTime MON = LocalDateTime.of(1888, 10, 8, 4, 0); // a Monday

    private SaveGame game;
    private Club mine;
    private Club ai;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        game = new SaveGame();
        mine = club("preston-north-end", 0);
        ai = club("bolton-wanderers", 12);
        Person owner = new Person();
        game.assignId(owner);
        owner.setCurrentClubId(mine.getId());
        game.setOwner(owner);
        game.setGameDate(MON);
    }

    private Club club(String dataId, int men) {
        Club c = new Club();
        c.setId(game.getIdAllocator().nextId());
        c.setDataId(dataId);
        c.setName(dataId);
        c.setClubBalance(new BigDecimal("100000"));
        game.getAllClubs().add(c);
        for (int i = 0; i < men; i++) {
            man(c, 20 + i);
        }
        return c;
    }

    private Player man(Club club, int shillings) {
        Person person = new Person();
        game.assignId(person);
        person.setName("Man");
        person.setLastname(club.getName() + club.getPlayers().size());
        person.setCurrentClubId(club.getId());
        Player p = new Player();
        p.setPerson(person);
        p.setId(person.getId());
        club.getPlayers().add(p);
        PlayerContract c = new PlayerContract();
        c.setId(game.getIdAllocator().nextId());
        c.setPlayerId(p.getId());
        c.setClubId(club.getId());
        c.setContractType(ContractType.PROFESSIONAL);
        c.setSeason(1888);
        c.setStartDate(LocalDateTime.of(1888, 5, 1, 4, 0));
        c.setEndDate(ContractCalendar.seasonEnd(1889));
        c.setWeeklyWage(ContractBand.ofShillings(shillings));
        c.setSummerWage(ContractBand.ofShillings(0));
        club.addPlayerContract(c);
        return p;
    }

    private static int shillings(Club club, Player p) {
        return ContractBand.shillings(club.getContractForPlayer(p.getId()).getWeeklyWage());
    }

    @Test
    void aRaiseWithinTheBandIsAgreedAloneAndLiftsHisSpirits() {
        Player p = man(mine, 30);
        assertEquals(35 * 12, BetterTerms.proposedPence(mine.getContractForPlayer(p.getId())));
        double before = Spirits.of(p);
        assertNull(BetterTerms.whyNot(mine, p, MON.toLocalDate()));
        assertEquals(BetterTerms.RAISED, BetterTerms.raise(game, mine, p, MON));
        assertEquals(35, shillings(mine, p));
        assertTrue(Spirits.of(p) > before, "spirits lift");
        assertEquals(MON, mine.getContractForPlayer(p.getId()).getTermsRaised());
        assertEquals(ContractCalendar.seasonEnd(1889), mine.getContractForPlayer(p.getId()).getEndDate());
    }

    @Test
    void notTwiceInTheCooldownAndNotAnAmateurOrAStranger() {
        Player p = man(mine, 30);
        assertEquals(BetterTerms.RAISED, BetterTerms.raise(game, mine, p, MON));
        assertEquals(BetterTerms.TOO_SOON, BetterTerms.raise(game, mine, p, MON.plusDays(10)));
        assertEquals(35, shillings(mine, p));
        assertNull(BetterTerms.whyNot(mine, p, MON.plusDays(BetterTerms.COOLDOWN_DAYS).toLocalDate()));
        Player stranger = man(ai, 30);
        assertEquals(BetterTerms.NOT_HIS, BetterTerms.raise(game, mine, stranger, MON));
        Player amateur = man(mine, 0);
        mine.getContractForPlayer(amateur.getId()).setContractType(ContractType.AMATEUR);
        assertEquals(BetterTerms.AMATEUR, BetterTerms.whyNot(mine, amateur, MON.toLocalDate()));
    }

    @Test
    void aWageOverTheBandWithoutAVoteInHandIsVotedDownAndNothingChanges() {
        Player p = man(mine, 90); // 90s raised to 104s: far over the band, no committee to carry it
        double before = Spirits.of(p);
        assertEquals(BetterTerms.VOTED_DOWN, BetterTerms.raise(game, mine, p, MON));
        assertEquals(90, shillings(mine, p));
        assertNull(mine.getContractForPlayer(p.getId()).getTermsRaised());
        assertEquals(before, Spirits.of(p));
    }

    @Test
    void aRaisedWageWeighsAgainstTheRivalsApproach() {
        Player p = man(mine, 30);
        Approach a = new Approach(ai.getId(), mine.getId(), p.getId(), 40 * 12, MON, MON.plusDays(7));
        double stayingPut = Poaching.goes(a, 30 * 12);
        BetterTerms.raise(game, mine, p, MON);
        double raised = Poaching.goes(a, shillings(mine, p) * 12);
        assertTrue(raised < stayingPut, raised + " < " + stayingPut);
    }

    @Test
    void anAiClubRaisesAManWhenARivalCallsAndTheSameSeedGivesTheSameAnswer() {
        int[] first = aiWagesAfterMondays(5L);
        int[] again = aiWagesAfterMondays(5L);
        assertEquals(java.util.Arrays.toString(first), java.util.Arrays.toString(again));
        int raised = 0;
        for (int i = 0; i < first.length; i++) {
            assertTrue(first[i] >= 20 + i);
            raised += first[i] > 20 + i ? 1 : 0;
        }
        assertTrue(raised > 0, "somebody was raised in a hundred weeks");
    }

    @Test
    void theHumanClubIsNeverRaisedByTheAiPass() {
        Player p = man(mine, 30);
        for (int w = 0; w < 100; w++) {
            BetterTerms.aiDaily(game, MON.plusWeeks(w), RandomSource.seeded(5L));
        }
        assertEquals(30, shillings(mine, p));
    }

    private int[] aiWagesAfterMondays(long seed) {
        setUp();
        RandomSource root = RandomSource.seeded(seed);
        for (int w = 0; w < 100; w++) {
            BetterTerms.aiDaily(game, MON.plusWeeks(w), root);
        }
        int[] out = new int[ai.getPlayers().size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = shillings(ai, ai.getPlayers().get(i));
        }
        return out;
    }
}
