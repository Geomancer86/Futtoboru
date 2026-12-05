package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * CAREER-12: succession. Retirement is offered by age; continuing switches the player to the new man and keeps the club
 * and the save; the predecessor is in history; a successful one leaves a legacy bonus (not his skills); an AI
 * secretary retires by the same rule and his post is filled by another man; a save keeps it all.
 */
class SuccessionTests extends JobGameTestBase {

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

    @Test
    void aSecretaryBelowSixtyIsNotOffered() {
        ageOwner(59);
        Succession.monthly(game, root, staff);
        assertNull(game.getSuccession());
        assertFalse(Succession.mayRetire(game));
        assertTrue(game.getAllMessages().stream().noneMatch(m -> Succession.MSG_TYPE.equals(m.getMessageType())));
    }

    @Test
    void retirementIsOfferedByAge() {
        ageOwner(61);
        Succession.monthly(game, root, staff);
        assertEquals(1, owner.getRetirementLetter(), "a letter at 60: he may retire");
        assertTrue(Succession.mayRetire(game));

        ageOwner(71);
        Succession.monthly(game, root, staff);
        assertEquals(2, owner.getRetirementLetter(), "asked to at 70");
        assertNull(game.getSuccession(), "but not forced yet");

        ageOwner(74);
        Succession.monthly(game, root, staff);
        SuccessionOffer offer = game.getSuccession();
        assertNotNull(offer, "the committee ends it at 73");
        assertTrue(offer.isForced());
        assertEquals(game.getCurrentClub().getId(), offer.getClub());
    }

    @Test
    void aForcedOfferLeftUnansweredIsAnsweredByTheCommittee() {
        ageOwner(74);
        Succession.monthly(game, root, staff);
        assertNotNull(game.getSuccession());
        game.setGameDate(firstOfMonth.plusMonths(2).withDayOfMonth(1));
        Succession.monthly(game, root, staff);
        assertNull(game.getSuccession());
        assertNotSame(owner, game.getOwner());
    }

    private static void assertNotSame(Object a, Object b) {
        assertTrue(a != b);
    }

    @Test
    void continuingSwitchesToTheNewManAndKeepsClubHistoryAndSave() {
        Club club = game.getCurrentClub();
        int persons = game.getAllPersons().size();
        owner.craft().setNegotiating(18);
        owner.setReputation(50);
        ageOwner(65);
        Succession.offer(game, SuccessionOffer.RETIRED, false);
        List<Person> men = Succession.candidates(game, root);
        assertEquals(Succession.CANDIDATES, men.size());
        assertEquals(men.get(0).getLastname(), Succession.candidates(game, root).get(0).getLastname(), "the same three");

        Person man = Succession.choose(game, root, 1);

        assertNotNull(man);
        assertSame(man, game.getOwner());
        assertSame(club, game.getCurrentClub(), "the same club");
        assertEquals(club.getId(), man.getCurrentClubId());
        assertEquals(persons + 1, game.getAllPersons().size(), "the old man stays in the world");
        assertTrue(game.getAllPersons().contains(owner));
        assertTrue(owner.isRetired());
        assertNull(owner.getCurrentClubId());
        assertEquals(man.getId(), owner.getSuccessorId());
        assertEquals(owner.getId(), man.getPredecessorId());
        assertNull(game.getSuccession());
        assertEquals(1, game.getPredecessors().size(), "the predecessor is in history");
        assertEquals(owner.getId(), game.getPredecessors().get(0).getPerson());
        assertNotNull(man.getJudgement());
        assertTrue(man.craft().getNegotiating() < 18, "his skills are his own");
        assertEquals(com.rndmodgames.futtoboru.data.SecretaryCraft.DEFAULT_OTHER, man.craft().getNegotiating());
        assertNotEquals(owner.getId(), man.getId());
    }

    @Test
    void aSuccessfulPredecessorLeavesAWhyLineAndTrust() {
        ageOwner(66);
        owner.setReputation(80);
        Succession.offer(game, SuccessionOffer.RETIRED, false);
        int base = Succession.candidates(game, root).get(0).getReputation();
        Person man = Succession.choose(game, root, 0);

        assertEquals(Succession.LEGACY_FAME_MAX, Succession.legacyFame(owner));
        assertEquals(Math.min(100, base + Succession.LEGACY_FAME_MAX), man.getReputation());
        assertEquals(Succession.legacyTrust(Succession.LEGACY_FAME_MAX), man.getLegacyTrust());
        List<FameLog.Entry> log = FameLog.entries(man);
        assertEquals(1, log.size());
        assertEquals(List.of(Succession.FAME_PREDECESSOR), log.get(0).reasons(), "shown as a why line");
    }

    @Test
    void anUnsuccessfulPredecessorOrADismissedMansEndLeavesNoBonus() {
        ageOwner(66);
        owner.setReputation(50);
        Succession.offer(game, SuccessionOffer.RETIRED, false);
        int base = Succession.candidates(game, root).get(0).getReputation();
        Person man = Succession.choose(game, root, 0);
        assertEquals(base, man.getReputation());
        assertEquals(0, man.getLegacyTrust());
        assertTrue(FameLog.entries(man).isEmpty());
    }

    @Test
    void aDismissedManWithNoPostForAYearIsOfferedSuccession() {
        becomeJobSeeker();
        owner.setPreviousClubId(game.getAllClubs().get(0).getId());
        Succession.monthly(game, root, staff);
        assertNotNull(owner.getJoblessSince());
        assertNull(game.getSuccession());
        game.setGameDate(firstOfMonth.plusDays(Succession.JOBLESS_DAYS + 31).withDayOfMonth(1));
        Succession.monthly(game, root, staff);
        SuccessionOffer offer = game.getSuccession();
        assertNotNull(offer);
        assertEquals(SuccessionOffer.JOBLESS, offer.getReason());
        Person man = Succession.choose(game, root, 0);
        assertNull(man.getCurrentClubId(), "the job hunt goes on, as a new man");
        assertEquals(0, man.getLegacyTrust(), "no legacy from a man who found no post");
    }

    @Test
    void aJobSeekerWhoWasNeverDismissedIsNotOffered() {
        becomeJobSeeker();
        owner.setPreviousClubId(null);
        Succession.monthly(game, root, staff);
        game.setGameDate(firstOfMonth.plusDays(Succession.JOBLESS_DAYS + 31).withDayOfMonth(1));
        Succession.monthly(game, root, staff);
        assertNull(game.getSuccession());
    }

    @Test
    void anAiSecretaryRetiresByAgeAndHisPostIsFilledByAnotherMan() {
        Club club = null;
        for (Club c : new java.util.LinkedHashSet<>(game.getAllClubs())) {
            if (c != game.getCurrentClub()) {
                club = c;
                break;
            }
        }
        assertNotNull(club);
        Person old = staff.appointCandidate(club, manager, root.fork("seat"));
        old.setBirthDate(game.getGameDate().minusYears(Succession.FORCED_AT + 2));
        assertEquals(club.getId(), old.getCurrentClubId());

        Succession.monthly(game, root, staff);

        assertTrue(old.isRetired());
        assertNull(club.getStaffId(manager.getId()), "the post is vacant");
        assertNull(old.getCurrentClubId());
        Person next = staff.appointCandidate(club, manager, root.fork("next"));
        assertNotNull(next);
        assertNotSame(old, next);
        assertEquals(next.getId(), club.getStaffId(manager.getId()), "the club has a successor");
        assertFalse(next.isRetired());
    }

    @Test
    void theSuccessionSurvivesASave() {
        ageOwner(66);
        owner.setReputation(70);
        Succession.offer(game, SuccessionOffer.RETIRED, false);
        SaveGame pending = SaveCodec.decode(SaveCodec.encode(game, "succession", LocalDateTime.now())).getGame();
        assertNotNull(pending.getSuccession(), "a pending offer is saved");
        assertEquals(SuccessionOffer.RETIRED, pending.getSuccession().getReason());

        Person man = Succession.choose(game, root, 2);
        SaveGame back = SaveCodec.decode(SaveCodec.encode(game, "succession", LocalDateTime.now())).getGame();

        assertNull(back.getSuccession());
        assertEquals(man.getId(), back.getOwner().getId());
        assertEquals(man.getLastname(), back.getOwner().getLastname());
        assertEquals(owner.getId(), back.getOwner().getPredecessorId());
        assertEquals(1, back.getPredecessors().size());
        assertEquals(owner.getId(), back.getPredecessors().get(0).getPerson());
        assertEquals(game.getCurrentClub().getId(), back.getCurrentClub().getId());
        Person oldBack = back.getAllPersons().stream().filter(p -> owner.getId().equals(p.getId())).findFirst()
                .orElse(null);
        assertNotNull(oldBack);
        assertTrue(oldBack.isRetired());
        assertEquals(man.getLegacyTrust(), back.getOwner().getLegacyTrust());
    }
}
