package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.FixtureOffer;
import com.rndmodgames.futtoboru.data.FriendlyTerms;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.schedule.FixtureLetterActions;

/** FC-01b: the one counter to an offer: a fair one is taken next day, a greedy one refused with the reason. */
@Tag("slow") // D111: 14 s, over the 2 s of a per-merge test
public class FixtureCounterTests extends BaseTest {

    private static final LocalDate MONDAY = LocalDate.of(1888, 9, 3);

    private Message firstOffer(SaveGame game, FriendlyArranger arranger) {
        for (int week = 0; week < 12; week++) {
            game.setGameDate(MONDAY.plusWeeks(week).atStartOfDay());
            arranger.arrangeAiFriendlies();
            for (Message m : game.getAllMessages()) {
                if (FriendlyArranger.MESSAGE_INVITATION.equals(m.getMessageType())) {
                    return m;
                }
            }
        }
        return null;
    }

    private Club sender(SaveGame game, Long id) {
        return game.getClubById(FixtureOffers.of(game, id).getFromClubId());
    }

    /** The terms the counter asks: the visitors' figure times {@code factor} (or none when the figure is nil). */
    private FriendlyTerms scaled(SaveGame game, Match match, double factor) {
        Club visitor = game.getClubById(match.getAwayClubId());
        FriendlyTerms f = FixtureOffers.figureOf(game, visitor, match.getMatchDateTime().toLocalDate());
        return new FriendlyTerms((int) Math.round(f.getGuaranteeShillings() * factor),
                (int) Math.round(f.getSharePercent() * factor));
    }

    @Test
    void aFairCounterIsAnsweredNextDayAndTakenIntoTheMatch() {
        SaveGame game = NewGameFixture.newGame(application);
        FriendlyArranger arranger = new FriendlyArranger(application);
        Message letter = firstOffer(game, arranger);
        assertNotNull(letter);
        Long id = ((Number) letter.getActionData()).longValue();
        Match match = FixtureLetterActions.matchOf(game, id);
        Club proposer = sender(game, id);
        FriendlyTerms fair = scaled(game, match, 1.1);
        if (FixtureOffers.isVisitor(match, game.getCurrentClub())) {
            assertTrue(FixtureOffers.counter(game, id, fair, false));
        } else {
            assertTrue(FixtureOffers.counter(game, id, scaled(game, match, 0.9), false));
            fair = FixtureOffers.of(game, id).getCounterTerms();
        }
        assertTrue(ReplyMarks.answered(game, letter), "a counter out is a reply for now");

        arranger.answerProposals(proposer); // the same day: the letter is still in the post
        assertTrue(FixtureOffers.of(game, id).isOpen());

        game.setGameDate(game.getGameDate().plusDays(1));
        arranger.answerProposals(proposer);
        FixtureOffer offer = FixtureOffers.of(game, id);
        assertEquals(FixtureOffer.ACCEPTED, offer.getStatus());
        assertEquals(FixtureOffer.COUNTER_ACCEPTED, offer.getCounterState());
        assertEquals(fair, match.getFriendlyTerms());
        assertTrue(game.getCurrentClub().getScheduledMatches().contains(match));
    }

    @Test
    void aGreedyCounterIsRefusedWithTheReasonAndTheFirstOfferStands() {
        SaveGame game = NewGameFixture.newGame(application);
        FriendlyArranger arranger = new FriendlyArranger(application);
        Message letter = firstOffer(game, arranger);
        assertNotNull(letter);
        Long id = ((Number) letter.getActionData()).longValue();
        Match match = FixtureLetterActions.matchOf(game, id);
        Club proposer = sender(game, id);
        boolean visitor = FixtureOffers.isVisitor(match, game.getCurrentClub());
        FriendlyTerms before = match.getFriendlyTerms();
        assertTrue(FixtureOffers.counter(game, id, visitor ? scaled(game, match, 3.0) : new FriendlyTerms(0, 0),
                false));

        game.setGameDate(game.getGameDate().plusDays(1));
        int letters = game.getAllMessages().size();
        arranger.answerProposals(proposer);
        FixtureOffer offer = FixtureOffers.of(game, id);
        assertEquals(FixtureOffer.COUNTER_REFUSED, offer.getCounterState());
        assertEquals(visitor ? FixtureOffers.REFUSED_PAY : FixtureOffers.REFUSED_TRAVEL, offer.getCounterReason());
        assertTrue(offer.isOpen(), "the first offer still stands");
        assertEquals(before, match.getFriendlyTerms());
        assertFalse(ReplyMarks.answered(game, letter), "the letter needs its answer again");
        assertFalse(FixtureOffers.canCounter(game, id), "one counter only");
        assertFalse(FixtureOffers.counter(game, id, before, false));
        assertTrue(game.getAllMessages().size() > letters, "a reply letter came");
    }

    @Test
    void theGroundIsAskedOnlyAsVisitorsAndAnswersByTheSameDraw() {
        SaveGame game = NewGameFixture.newGame(application);
        FriendlyArranger arranger = new FriendlyArranger(application);
        Message letter = firstOffer(game, arranger);
        assertNotNull(letter);
        Long id = ((Number) letter.getActionData()).longValue();
        Match match = FixtureLetterActions.matchOf(game, id);
        boolean visitor = FixtureOffers.isVisitor(match, game.getCurrentClub());
        assertEquals(visitor, FixtureLetterActions.send(game, id, true), "only visitors may ask for the ground");
        if (!visitor) {
            return;
        }
        String refusal = FixtureOffers.resolveCounter(game, com.rndmodgames.futtoboru.game.Futtoboru.randomOf(application), match);
        if (refusal == null) {
            assertEquals(game.getCurrentClub().getId(), match.getHomeClubId());
        } else {
            assertEquals(FixtureOffers.REFUSED_GROUND, refusal);
            assertEquals(game.getCurrentClub().getId(), match.getAwayClubId());
        }
    }

    @Test
    void theVerdictIsOneFunctionForEitherSide() {
        FriendlyTerms figure = new FriendlyTerms(100, 40);
        assertNull(FixtureOffers.termsVerdict(figure, new FriendlyTerms(120, 45), true));
        assertEquals(FixtureOffers.REFUSED_PAY, FixtureOffers.termsVerdict(figure, new FriendlyTerms(200, 40), true));
        assertNull(FixtureOffers.termsVerdict(figure, new FriendlyTerms(80, 35), false));
        assertEquals(FixtureOffers.REFUSED_TRAVEL,
                FixtureOffers.termsVerdict(figure, new FriendlyTerms(30, 40), false));
    }

    @Test
    void aiClubsCounterEachOtherThroughTheSameFunctions() {
        SaveGame game = NewGameFixture.newGame(application);
        FriendlyArranger arranger = new FriendlyArranger(application);
        int countered = 0;
        for (int week = 0; week < 20; week++) {
            game.setGameDate(MONDAY.plusWeeks(week).atStartOfDay());
            arranger.arrangeAiFriendlies();
        }
        for (FixtureOffer o : game.getFixtureOffers()) {
            if (o.getCounterState() != null) {
                countered++;
                assertFalse(o.isCounterPending(), "AI clubs answer at once");
            }
        }
        assertTrue(countered > 0, "some AI offers were countered");
    }
}
