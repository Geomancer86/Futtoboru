package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.generators.NamePool;

/**
 * FIX-SUCCESSION-CHOICE (producer playtest 15cd879d, "the game should follow me"): the player's man is never replaced
 * without his choice; a forced retirement waits on him (the day does not move on) and is never answered by the
 * committee; a dismissal leaves him out of work; the letters go through the MessageManager, URGENT, with the why line;
 * candidates' names come from the club's country's pool.
 */
@Tag("slow") // D111: 28 s, over the 2 s of a per-merge test
class SuccessionChoiceTests extends JobGameTestBase {

    private RandomSource root;
    private LocalDateTime firstOfMonth;

    @BeforeEach
    void firstDay() {
        root = Futtoboru.randomOf(application);
        firstOfMonth = game.getGameDate().withDayOfMonth(1);
        game.setGameDate(firstOfMonth);
    }

    private void ageOwner(int years) {
        owner.setBirthDate(game.getGameDate().minusYears(years).minusDays(10));
    }

    /** a MessageManager that keeps what it is given */
    private static final class Inbox extends MessageManager {
        final List<Message> got = new ArrayList<>();

        Inbox() {
            super(null);
        }

        @Override
        public void deliverMessage(Message message) {
            got.add(message);
        }
    }

    @Test
    void aForcedRetirementWaitsForThePlayerAndIsNeverAutoPicked() {
        ageOwner(Succession.FORCED_AT + 1);
        Succession.monthly(game, root, staff);
        SuccessionOffer offer = game.getSuccession();
        assertNotNull(offer);
        assertTrue(offer.isForced());
        assertTrue(Succession.awaitsPlayer(game));
        // two years of months: the committee never names a man for him
        for (int m = 1; m <= 24; m++) {
            game.setGameDate(firstOfMonth.plusMonths(m));
            Succession.monthly(game, root, staff);
            assertSame(owner, game.getOwner(), "month " + m + ": the player's man is still the owner");
            assertSame(offer, game.getSuccession(), "month " + m + ": the offer still waits");
        }
        assertFalse(owner.isRetired());
    }

    @Test
    void theEngineStopsOnTheChoice() {
        FuttoboruGameEngine engine = application.getGameEngine();
        if (engine == null) {
            return; // no engine in this harness
        }
        ageOwner(Succession.FORCED_AT + 1);
        Succession.monthly(game, root, staff);
        assertEquals(FuttoboruGameEngine.SUCCESSION_ACTION, engine.getNextGameAction());
    }

    @Test
    void noOwnerSwapHappensWithoutChoose() {
        ageOwner(Succession.FORCED_AT + 1);
        Succession.monthly(game, root, staff);
        game.setGameDate(firstOfMonth.plusMonths(6));
        Succession.monthly(game, root, staff);
        assertSame(owner, game.getOwner());

        // the screen's path: a card from the providers, taken by the player
        List<SuccessionChoices.Choice> cards = SuccessionChoices.all(game, root);
        assertTrue(cards.size() >= Succession.CANDIDATES + SuccessionKinds.MIN_MEN, "the committee's men and 3-5 of the kinds: " + cards.size());
        Person man = cards.get(1).take(game, root, null);
        assertNotNull(man);
        assertSame(man, game.getOwner());
        assertTrue(owner.isRetired());
        assertNull(game.getSuccession());
    }

    @Test
    void endingTheCareerKeepsTheManAndLeavesTheSummary() {
        Club club = game.getCurrentClub();
        ageOwner(Succession.FORCED_AT + 1);
        Succession.monthly(game, root, staff);
        assertTrue(Succession.endCareer(game));
        assertSame(owner, game.getOwner(), "no one carries on");
        assertTrue(owner.isRetired());
        assertTrue(game.getSuccession().isEnded());
        assertTrue(Succession.awaitsPlayer(game), "the save stays on the summary");
        assertEquals(club.getId(), game.getSuccession().getClub());
        assertNull(Succession.choose(game, root, 0), "no man is taken after the end");
        assertTrue(SuccessionChoices.all(game, root).isEmpty());
    }

    @Test
    void aDismissalLeavesThePlayerUnemployed() {
        becomeJobSeeker();
        owner.setPreviousClubId(game.getAllClubs().get(0).getId());
        game.careerRecord().getDismissedBy().add(owner.getPreviousClubId());
        Succession.monthly(game, root, staff);
        for (int m = 1; m <= 30; m++) {
            game.setGameDate(firstOfMonth.plusMonths(m));
            Succession.monthly(game, root, staff);
        }
        assertNull(game.getSuccession(), "never offered a successor");
        assertSame(owner, game.getOwner());
        assertNull(owner.getCurrentClubId(), "out of work, on the job market");
        assertFalse(owner.isRetired());
    }

    @Test
    void anOlderSavesJoblessOfferIsWithdrawn() {
        becomeJobSeeker();
        owner.setPreviousClubId(game.getAllClubs().get(0).getId());
        game.setSuccession(new SuccessionOffer(SuccessionOffer.JOBLESS, game.getGameDate(), owner.getId(),
                owner.getPreviousClubId(), true));
        Succession.monthly(game, root, staff);
        assertNull(game.getSuccession());
        assertSame(owner, game.getOwner());
    }

    @Test
    void theOfferLetterGoesThroughTheMessageManagerUrgentWithItsWhyLine() {
        Inbox inbox = new Inbox();
        ageOwner(Succession.FORCED_AT + 1);
        Succession.monthly(game, root, staff, inbox);
        assertEquals(1, inbox.got.size());
        Message letter = inbox.got.get(0);
        assertEquals(MessagePriority.URGENT, letter.getPriority());
        assertEquals(Succession.MSG_TYPE, letter.getMessageType());
        assertTrue(letter.getPlainTextMessage().contains(String.valueOf(Succession.FORCED_AT + 1)), "the why line: his age");
    }

    @Test
    void anArgentineCandidateIsNamedFromTheArgentinePool() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country argentina = db.getCountryByDataId("argentina");
        NamePool pool = db.getNamePool(argentina);
        assertNotNull(argentina);
        assertNotNull(pool);
        assertEquals("argentina", pool.getCountry());
        Club club = game.getCurrentClub();
        Country before = club.getCountry();
        try {
            club.setCountry(argentina);
            game.setGameDate(LocalDateTime.of(1965, 9, 1, 9, 0));
            ageOwner(Succession.FORCED_AT + 1);
            Succession.offer(game, SuccessionOffer.RETIRED, true);
            for (Person man : Succession.candidates(game, root)) {
                assertSame(argentina, man.getCountry());
                assertTrue(pool.holds(man.getName(), man.getLastname()),
                        man.getName() + " " + man.getLastname() + " is not from the Argentine pool");
            }
        } finally {
            club.setCountry(before);
        }
    }
}
