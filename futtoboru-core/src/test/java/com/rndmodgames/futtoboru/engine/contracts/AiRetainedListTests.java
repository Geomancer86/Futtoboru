package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Verdict;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RET-02g: an AI club's April list goes through {@link RetainedAdvice}: a secretary the committee doubts does as the
 * committee says (the old 1 May rule, unchanged), a trusted one follows his trainer (the committee still holds the
 * numbers). Every choice carries the voice followed and its reason codes, and the men let go read in words in the
 * close-season letter's "Not retained elsewhere", with no raw key.
 */
class AiRetainedListTests extends BaseTest {

    private static final LocalDate MAY_DAY = LocalDate.of(1889, 5, 1);

    private EngineTestWorld world;
    private Club mine;
    private Club ai;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        mine = world.club(0);
        ai = world.club(1);
        FollowAdviceTests.squad(world, mine, 24);
        FollowAdviceTests.squad(world, ai, 24);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
    }

    private void confidence(Club club, int confidence) {
        ClubCommittee c = new ClubCommittee();
        c.setConfidence(confidence);
        club.setCommittee(c);
    }

    private AiRetainedList.Decision decide(Club club) {
        return AiRetainedList.decide(world.game, Futtoboru.randomOf(application), club,
                ContractManager.endingOf(club, 1888), 1888, MAY_DAY);
    }

    private CommitteeView view(Club club) {
        return CommitteeView.of(world.game, Futtoboru.randomOf(application), club, ContractManager.endingOf(club, 1888),
                1888, MAY_DAY);
    }

    /** The choice is what the voice said: let go = not retained, keep (or keep if cheap) = retained with terms */
    private static void assertFollowed(AiRetainedList.Choice choice) {
        PlayerContract c = choice.advice().contract();
        String who = ContractManager.nameOf(choice.advice().player());
        if (choice.voice().verdict() == Verdict.LET_GO) {
            assertEquals(PlayerContract.Retain.NOT_RETAINED, c.getRetain(), who);
        } else {
            assertEquals(PlayerContract.Retain.RETAINED, c.getRetain(), who);
            assertNotNull(c.getOfferedWage(), who + ": terms to answer");
        }
        assertFalse(choice.reasons().isEmpty(), who + ": every AI choice has its reasons");
    }

    @Test
    void aDoubtedSecretaryDoesAsTheCommitteeSays() {
        confidence(ai, AiRetainedList.TRUST_FROM - 10);
        CommitteeView before = view(ai);
        AiRetainedList.Decision d = decide(ai);
        assertEquals(AiRetainedList.Followed.COMMITTEE, d.followed());
        assertEquals(24, d.choices().size(), "every man decided");
        for (AiRetainedList.Choice choice : d.choices()) {
            assertEquals(AiRetainedList.Followed.COMMITTEE, choice.followed());
            assertFollowed(choice);
            CommitteeView.Choice rule = before.of(choice.advice().contract());
            // the 1 May rule itself: same keep, same offer
            assertEquals(rule.keep(), choice.advice().contract().getRetain() == PlayerContract.Retain.RETAINED);
            if (rule.keep()) {
                assertEquals(0, rule.wage().compareTo(choice.advice().contract().getOfferedWage()));
            }
        }
        assertFalse(d.letGo().isEmpty(), "24 men: some are let go");
    }

    @Test
    void aTrustedSecretaryFollowsHisTrainerButTheCommitteeHoldsTheNumbers() {
        confidence(ai, AiRetainedList.TRUST_FROM + 10);
        CommitteeView before = view(ai);
        AiRetainedList.Decision d = decide(ai);
        assertEquals(AiRetainedList.Followed.TRAINER, d.followed());
        int trainer = 0;
        int differs = 0;
        for (AiRetainedList.Choice choice : d.choices()) {
            assertFollowed(choice);
            // the committee's: the men it lets go for numbers, and those the trainer has nothing to say of
            boolean committees = before.of(choice.advice().contract()).release() == CommitteeView.Release.SQUAD_FULL
                    || choice.advice().trainer().reasons().isEmpty();
            assertEquals(committees ? AiRetainedList.Followed.COMMITTEE : AiRetainedList.Followed.TRAINER,
                    choice.followed());
            if (!committees) {
                trainer++;
                differs += choice.advice().disagree() ? 1 : 0;
            }
        }
        assertTrue(trainer > 0);
        assertTrue(differs > 0, "the trainer's list is not the committee's");
    }

    /**
     * FIX-DEBT (D31): a club whose last year lost money offers less, whichever voice it follows: next season's bill as
     * the list stands fits what its books carry (or every professional is down to the least wage).
     */
    @Test
    void aClubThatLostMoneyTrimsItsOffersToItsBooks() {
        for (int trust : new int[] { AiRetainedList.TRUST_FROM + 10, AiRetainedList.TRUST_FROM - 10 }) {
            setUp();
            confidence(ai, trust);
            double bill = ContractTerms.wageBill(ai, false).doubleValue();
            // a year that cost the men their bill every playing week and lost half of what they were paid
            com.rndmodgames.futtoboru.engine.finances.ClubBooksTests.booked(ai, 300,
                    -com.rndmodgames.futtoboru.engine.finances.ClubBooksTests.paid(bill, 0) / 2, bill, 0);
            ai.setClubBalance(java.math.BigDecimal.ONE);
            java.math.BigDecimal means = com.rndmodgames.futtoboru.engine.finances.ClubBooks.means(ai, MAY_DAY);
            assertTrue(means.doubleValue() < bill * 0.6, "the books carry about half: " + means + " of " + bill);
            decide(ai);
            java.math.BigDecimal next = java.math.BigDecimal.ZERO;
            boolean allAtLeast = true;
            for (PlayerContract c : ContractManager.endingOf(ai, 1888)) {
                if (c.getRetain() != PlayerContract.Retain.RETAINED) {
                    continue;
                }
                next = next.add(c.getOfferedWage()).add(c.getWeeklyExpenses());
                if (!c.isAmateur() && ContractBand.shillings(c.getOfferedWage()) > StartingTerms.MIN_WAGE_SHILLINGS) {
                    allAtLeast = false;
                }
            }
            assertTrue(next.compareTo(means.add(java.math.BigDecimal.ONE)) <= 0 || allAtLeast,
                    "trust " + trust + ": next bill " + next + " within the means " + means);
        }
    }

    /**
     * FIX-DEBT (D31): a club with nothing left to pay fills its squad at 1 May without paying asking wages; a short club
     * (MEANS-01 rule 1) engages professionals at the least wage (FIX-SOAK4), anyone else as an amateur
     */
    @Test
    void aClubWithNoMeansLeftSignsAmateurs() {
        Club poor = world.club(2);
        FollowAdviceTests.squad(world, poor, 6); // short of men: the committee must sign some
        confidence(poor, AiRetainedList.TRUST_FROM - 10);
        com.rndmodgames.futtoboru.engine.finances.ClubBooksTests.booked(poor, 0, -400, 5, 0);
        poor.setClubBalance(new java.math.BigDecimal("-400"));
        assertEquals(0, java.math.BigDecimal.ZERO.compareTo(
                com.rndmodgames.futtoboru.engine.finances.ClubBooks.means(poor, MAY_DAY)));
        java.util.Set<Long> before = new java.util.HashSet<>();
        for (PlayerContract c : poor.getPlayerContracts()) {
            before.add(c.getPlayerId());
        }
        LocalDateTime may = LocalDateTime.of(1889, 5, 1, 4, 0);
        world.game.setGameDate(may);
        world.engine.getContractManager().afterDay(may);
        int signed = 0;
        for (PlayerContract c : poor.getPlayerContracts()) {
            if (!before.contains(c.getPlayerId())) {
                signed++;
                // MEANS-01 rule 1 + FIX-SOAK4: a short club is never turned amateur; with no means left a professional
                // is engaged at the least wage, never at his asking
                assertTrue(c.isAmateur()
                        || ContractBand.shillings(c.getWeeklyWage()) == StartingTerms.MIN_WAGE_SHILLINGS,
                        "a man signed with no means left is an amateur or on the least wage: " + c.getWeeklyWage());
            }
        }
        assertTrue(signed > 0, "the committee signed men: " + poor.getPlayerContracts().size());
    }

    @Test
    void theMenLetGoReadInWordsWithNoRawKey() {
        confidence(ai, AiRetainedList.TRUST_FROM + 10);
        AiRetainedList.Decision d = decide(ai);
        assertFalse(d.letGo().isEmpty());
        for (AiRetainedList.Choice choice : d.letGo()) {
            String name = ContractManager.nameOf(choice.advice().player());
            String line = AdviceWords.elsewhere(name, "half-back", ai.getName(), choice);
            assertTrue(line.contains(name) && line.contains(ai.getName()), line);
            assertRaw(line);
        }
    }

    @Test
    void theCloseSeasonLetterNamesNotableMenNotRetainedElsewhere() {
        confidence(ai, AiRetainedList.TRUST_FROM - 10);
        LocalDateTime may = LocalDateTime.of(1889, 5, 1, 4, 0);
        world.game.setGameDate(may);
        world.engine.getContractManager().afterDay(may);
        String body = null;
        for (Message m : world.game.getAllMessages()) {
            if (ContractManager.MESSAGE_CLOSE_SEASON.equals(m.getMessageType())) {
                body = m.getPlainTextMessage();
            }
        }
        assertNotNull(body, "the close-season letter");
        String header = LanguageModLoader.getValue("contracts_close_season_body");
        header = header.substring(header.lastIndexOf("\n\n") + 2, header.lastIndexOf("{4}")).trim();
        assertTrue(body.contains(header), body);
        String elsewhere = body.substring(body.indexOf(header) + header.length());
        assertTrue(elsewhere.contains(ai.getName()), "names the AI club's men: " + elsewhere);
        int named = elsewhere.split(ai.getName(), -1).length - 1;
        assertTrue(named >= 1 && named <= ContractManager.NOTABLE_ELSEWHERE, elsewhere);
        assertRaw(body);
    }

    private static void assertRaw(String text) {
        assertFalse(text.contains("{") || text.contains("}"), "no placeholder: " + text);
        assertFalse(text.contains("retained_") || text.contains("contracts_"), "no raw key: " + text);
    }

    @Test
    void trustNeedsACommittee() {
        assertFalse(AiRetainedList.followsTrainer(null));
        ClubCommittee c = new ClubCommittee();
        c.setConfidence(AiRetainedList.TRUST_FROM);
        assertTrue(AiRetainedList.followsTrainer(c));
        c.setConfidence(AiRetainedList.TRUST_FROM - 1);
        assertFalse(AiRetainedList.followsTrainer(c));
        assertEquals(List.of(), new AiRetainedList.Decision(AiRetainedList.Followed.TRAINER, List.of()).letGo());
    }
}
