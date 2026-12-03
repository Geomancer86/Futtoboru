package com.rndmodgames.futtoboru.engine.recruitment;

import org.junit.jupiter.api.Tag;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * AIP-03 (D31): an AI club rewards a deserving regular through {@link BetterTerms#raise}, the player's own function,
 * only when it can carry the new wage; the player's club is never raised by the club's own pass.
 */
@Tag("slow")
class AiRewardRaiseTests extends BaseTest {

    private static final LocalDateTime MON = LocalDateTime.of(1888, 11, 5, 4, 0); // a Monday, mid-season

    private SaveGame game;
    private RandomSource root;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        root = RandomSource.seeded(1888L);
    }

    private List<Club> aiClubs() {
        return ContractManager.uniqueClubs(game).stream().filter(c -> !Shortlists.isHuman(game, c)).toList();
    }

    private static int wageBill(Club c) {
        int sum = 0;
        for (Player p : c.getPlayers()) {
            sum += ContractBand.shillings(c.getContractForPlayer(p.getId()).getWeeklyWage());
        }
        return sum;
    }

    private void inGoodHeart(Club c) {
        for (Player p : c.getPlayers()) {
            p.setSpirits(80.0);
        }
    }

    /** @return the raises over {@code weeks} Mondays */
    private int run(int weeks) {
        int n = 0;
        for (int w = 0; w < weeks; w++) {
            n += BetterTerms.aiDaily(game, MON.plusWeeks(w), root);
        }
        return n;
    }

    @Test
    void anAiClubWithMoneyAndMenInGoodHeartRaisesADeservingManBySharedRule() {
        Club club = null;
        Player man = null;
        for (Club c : aiClubs()) { // one whose man's raised wage is within the club's band (the era's means)
            inGoodHeart(c);
            c.setClubBalance(new BigDecimal("1000000"));
            Player m = BetterTerms.deserving(game, c, root, MON.toLocalDate());
            if (club == null && m != null && Poaching.canPay(game, c,
                    BetterTerms.proposedPence(c.getContractForPlayer(m.getId())) / 12, MON.toLocalDate())) {
                club = c;
                man = m;
            }
        }
        assertTrue(man != null, "a regular high in spirits, under the eleven's mean wage, within the band");
        int before = wageBill(club);
        int raised = run(40);
        assertTrue(raised >= 1, "at 15% a week over 40 Mondays");
        assertTrue(wageBill(club) > before);
        long marked = club.getPlayerContracts().stream().filter(c -> c.getTermsRaised() != null).count();
        assertTrue(marked >= 1, "the raise is the player's: termsRaised is set");
    }

    @Test
    void aClubThatCannotCarryTheWageRefusesAndNoWageMoves() {
        Club club = aiClubs().get(0);
        inGoodHeart(club);
        club.setClubBalance(BigDecimal.ZERO);
        int before = wageBill(club);
        for (int w = 0; w < 40; w++) {
            assertEquals(0, BetterTerms.aiDaily(game, MON.plusWeeks(w), root));
        }
        assertEquals(before, wageBill(club), "no raise without the money in hand: debt does not grow");
    }

    @Test
    void menNotHighInSpiritsAreNotRewardedAndTheHumanClubIsNeverTouched() {
        Club mine = game.getCurrentClub();
        inGoodHeart(mine);
        mine.setClubBalance(new BigDecimal("1000000"));
        int mineBefore = wageBill(mine);
        for (Club c : aiClubs()) {
            for (Player p : c.getPlayers()) {
                p.setSpirits(40.0);
            }
            c.setClubBalance(new BigDecimal("1000000"));
        }
        assertEquals(0, run(40), "low spirits: no reward");
        assertEquals(mineBefore, wageBill(mine), "the player's club decides its own raises");
        // not a Monday: nothing
        inGoodHeart(aiClubs().get(0));
        assertEquals(0, BetterTerms.aiDaily(game, MON.plusDays(1), root));
    }

    @Test
    void measuredRateWithMenInGoodHeartAndMoney() {
        for (Club c : aiClubs()) {
            inGoodHeart(c);
            c.setClubBalance(new BigDecimal("1000000"));
        }
        int weeks = 26;
        int raised = run(weeks);
        double perClubWeek = raised / (double) (aiClubs().size() * weeks);
        System.out.println("AIP-03 rate: " + raised + " raises, " + perClubWeek + " per club-week");
        assertTrue(raised > 0 && perClubWeek <= BetterTerms.AI_REWARD_A_WEEK + 1e-9);
    }
}
