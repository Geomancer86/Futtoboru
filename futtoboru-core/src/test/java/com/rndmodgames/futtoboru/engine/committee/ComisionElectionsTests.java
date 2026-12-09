package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ComisionElection;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-12 (D73, MANAGER_CAREER §7, Q7): a comision directiva's election on its dated day (ladder.json, placeholder),
 * the notice before it, a new comision that dismisses the top post with a why line, a kept comision, AI clubs alike
 * (D31), the confidence-only setting, and English clubs untouched.
 */
@Tag("slow")
class ComisionElectionsTests extends BaseTest {

    private static final LocalDateTime MARCH_1893 = LocalDateTime.of(1893, 3, 1, 4, 0);

    private SaveGame game;
    private Club english;
    private Club lomas;
    private Club flores;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        english = game.getCurrentClub();
        game.setGameDate(MARCH_1893);
        lomas = argentine("Test Lomas");
        flores = argentine("Test Flores");
        List<Club> clubs = new ArrayList<>(game.getAllClubs());
        clubs.add(lomas);
        clubs.add(flores);
        game.setAllClubs(clubs);
        if (CommitteeManager.person(game, game.getOwner().getId()) == null) {
            game.getAllPersons().add(game.getOwner());
        }
        RandomSource root = RandomSource.seeded(5L);
        CommitteeManager.ensure(game, lomas, root);
        CommitteeManager.ensure(game, flores, root);
    }

    private Club argentine(String name) {
        Country argentina = new Country();
        argentina.setDataId("argentina");
        Club c = new Club(name);
        c.setId(game.getIdAllocator().nextId());
        c.setDataId(name.toLowerCase().replace(' ', '-'));
        c.setCountry(argentina);
        c.setClubBalance(new BigDecimal(200));
        return c;
    }

    private void takeCharge(Club club) {
        game.getOwner().setCurrentClubId(club.getId());
        ClubCommittee c = club.getCommittee();
        c.setSecretaryId(game.getOwner().getId());
        c.setSecretarySince(LocalDateTime.of(1891, 1, 1, 0, 0)); // long in the post: no new man's grace
    }

    private List<Message> letters(String type) {
        List<Message> out = new ArrayList<>();
        for (Message m : game.getAllMessages()) {
            if (m != null && type.equals(m.getMessageType())) {
                out.add(m);
            }
        }
        return out;
    }

    /** @return a seed whose vote at this confidence goes the asked way (and, for a new comision, dismisses or not) */
    private static long seedFor(Club club, LocalDate day, int confidence, boolean kept, boolean dismiss) {
        String stream = CommitteeManager.key(club) + ":" + day;
        for (long s = 1; s < 500; s++) {
            RandomSource r = RandomSource.seeded(s);
            double swing = (r.fork("comision:vote:" + stream).nextDouble() * 2 - 1) * ComisionElections.SWING;
            long share = Math.round(50 + ComisionElections.LEAD + (confidence - 50) * ComisionElections.WEIGHT + swing);
            boolean dismissed = r.fork("comision:dismiss:" + stream).nextDouble() < ComisionElections.dismissChance(confidence);
            if ((share >= 50) == kept && (kept || dismissed == dismiss)) {
                return s;
            }
        }
        throw new AssertionError("no seed");
    }

    @Test
    void theDayComesFromTheData() {
        LocalDate d = ComisionElections.dateOf(lomas, 1893);
        assertNotNull(d, "the AAFL clubs vote every year (ladder.json elections)");
        assertFalse(d.isBefore(LocalDate.of(1893, 4, 10)));
        assertFalse(d.isAfter(LocalDate.of(1893, 4, 30)), "within the club spread of the country's day");
        assertEquals(d, ComisionElections.dateOf(lomas, 1893), "draw-free: the same day every time");
        assertNull(ComisionElections.dateOf(lomas, 1890), "before the row's date");
        assertNull(ComisionElections.dateOf(english, 1893), "England holds none");
        assertTrue(ComisionElections.votes(game, lomas));
        assertFalse(ComisionElections.votes(game, english), "an English members' committee never votes here");
    }

    @Test
    void anElectionIsHeldOnItsDateOnlyAndTheAiClubVotesAlike() {
        takeCharge(lomas);
        RandomSource root = RandomSource.seeded(11L);
        int held = 0;
        int aiHeld = 0;
        for (LocalDateTime day = MARCH_1893; day.isBefore(LocalDateTime.of(1893, 7, 1, 4, 0)); day = day.plusDays(1)) {
            game.setGameDate(day);
            if (ComisionElections.day(game, lomas, lomas.getCommittee(), day, root, null)) {
                held++;
                assertEquals(ComisionElections.dateOf(lomas, 1893), day.toLocalDate(), "held on its day");
            }
            if (ComisionElections.day(game, flores, flores.getCommittee(), day, root, null)) {
                aiHeld++;
                assertEquals(ComisionElections.dateOf(flores, 1893), day.toLocalDate());
            }
        }
        assertEquals(1, held, "once a year");
        assertEquals(1, aiHeld, "the AI club's socios vote too (D31)");
        assertNotNull(flores.getCommittee().getElection());
        assertEquals(1, letters(ComisionElections.MSG_NOTICE).size(), "the player is told before");
        Message notice = letters(ComisionElections.MSG_NOTICE).get(0);
        assertEquals(ComisionElections.dateOf(lomas, 1893).minusDays(ComisionElections.NOTICE_DAYS),
                notice.getMessageTime().toLocalDate());
        assertTrue(notice.getPlainTextMessage().contains("opposition"), notice.getPlainTextMessage());
        assertFalse(notice.getPlainTextMessage().contains("{"), notice.getPlainTextMessage());
        assertEquals(1, letters(ComisionElections.MSG_RESULT).size(), "and of the result on the day");
    }

    @Test
    void aNewComisionDismissesTheTopPostWithAWhyLine() {
        takeCharge(lomas);
        ClubCommittee c = lomas.getCommittee();
        c.setConfidence(10);
        LocalDateTime day = ComisionElections.dateOf(lomas, 1893).atTime(4, 0);
        game.setGameDate(day);
        long seed = seedFor(lomas, day.toLocalDate(), 10, false, true);
        assertTrue(ComisionElections.day(game, lomas, c, day, RandomSource.seeded(seed), null));
        ComisionElection e = c.getElection();
        assertTrue(e.isNew(), "the opposition's list won");
        assertTrue(e.getShare() < 50);
        Person owner = game.getOwner();
        assertEquals(CommitteeManager.fullName(owner), e.getDismissed());
        assertEquals("comision_why_results", e.getWhy(), "low confidence: the old season blamed on him");
        assertNull(owner.getCurrentClubId(), "he is out of work");
        assertNotNull(CommitteeBodies.chair(c.getMembers()));
        assertFalse(c.getMembers().isEmpty(), "a new comision is seated");
        assertFalse(e.getPresident().isEmpty(), "the new presidente");
        Message letter = letters(ComisionElections.MSG_RESULT).get(0);
        assertEquals(MessagePriority.URGENT, letter.getPriority());
        String text = letter.getPlainTextMessage();
        assertTrue(text.contains(LanguageModLoader.getValue("comision_why_results")), text);
        assertTrue(text.contains(ComisionElections.pressLine(lomas, e)), "the paper's line on the day: " + text);
        assertFalse(text.contains("{"), text);
    }

    @Test
    void aNewComisionAfterAGoodSeasonSaysItWantsItsOwnMan() {
        takeCharge(lomas);
        ClubCommittee c = lomas.getCommittee();
        c.setConfidence(55);
        LocalDateTime day = ComisionElections.dateOf(lomas, 1893).atTime(4, 0);
        long seed = seedFor(lomas, day.toLocalDate(), 55, false, true);
        ComisionElection e = ComisionElections.hold(game, lomas, c, day, RandomSource.seeded(seed), null);
        assertTrue(e.isNew());
        assertEquals("comision_why_own_man", e.getWhy(), "whatever the results (Q7)");
    }

    @Test
    void aKeptComisionKeepsItsMan() {
        takeCharge(lomas);
        ClubCommittee c = lomas.getCommittee();
        c.setConfidence(60);
        LocalDateTime day = ComisionElections.dateOf(lomas, 1893).atTime(4, 0);
        long seed = seedFor(lomas, day.toLocalDate(), 60, true, false);
        ComisionElection e = ComisionElections.hold(game, lomas, c, day, RandomSource.seeded(seed), null);
        assertFalse(e.isNew());
        assertNull(e.getDismissed());
        assertEquals(lomas.getId(), game.getOwner().getCurrentClubId());
        assertEquals(60 + ComisionElections.KEPT_BONUS, c.getConfidence());
        assertTrue(ComisionElections.marginText(e).length() > 0);
    }

    @Test
    void theOddsFollowTheConfidence() {
        assertTrue(ComisionElections.upsetChance(80) < ComisionElections.upsetChance(50));
        assertTrue(ComisionElections.upsetChance(50) < ComisionElections.upsetChance(20));
        assertTrue(ComisionElections.upsetChance(60) > 0, "a list in good standing can still fall (Q7)");
        assertTrue(ComisionElections.dismissChance(20) > ComisionElections.dismissChance(70));
    }

    @Test
    void confidenceOnlyHoldsNoElection() {
        game.getWorld().put(ComisionElections.SETTING, ComisionElections.CONFIDENCE_ONLY);
        assertFalse(ComisionElections.votes(game, lomas));
        LocalDateTime day = ComisionElections.dateOf(lomas, 1893).atTime(4, 0);
        assertFalse(ComisionElections.day(game, lomas, lomas.getCommittee(), day, RandomSource.seeded(1L), null));
        assertNull(lomas.getCommittee().getElection());
    }

    @Test
    void englishClubsAreUnchanged() {
        ClubCommittee c = CommitteeManager.ensure(game, english, RandomSource.seeded(1L));
        int confidence = c.getConfidence();
        int members = c.getMembers().size();
        for (LocalDateTime day = MARCH_1893; day.isBefore(LocalDateTime.of(1893, 7, 1, 4, 0)); day = day.plusDays(1)) {
            assertFalse(ComisionElections.day(game, english, c, day, RandomSource.seeded(3L), null));
        }
        assertNull(c.getElection());
        assertNull(c.getElectionNotice());
        assertEquals(confidence, c.getConfidence());
        assertEquals(members, c.getMembers().size());
    }
}
