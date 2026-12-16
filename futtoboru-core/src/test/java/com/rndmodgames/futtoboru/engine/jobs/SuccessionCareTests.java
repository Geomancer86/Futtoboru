package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;

/** SUCC-11: the old man on the committee backs his successor; the doctor's letter a season before the seeded death. */
@Tag("slow") // D111: 21 s, over the 2 s of a per-merge test
class SuccessionCareTests extends JobGameTestBase {

    private RandomSource root;

    @BeforeEach
    void firstDay() {
        root = Futtoboru.randomOf(application);
        game.setGameDate(game.getGameDate().withDayOfMonth(1));
    }

    private void ageOwner(int years) {
        owner.setBirthDate(game.getGameDate().minusYears(years).minusDays(10));
    }

    private Person handOverWithFate(int fame, String fate) {
        ageOwner(55);
        owner.setReputation(fame);
        Succession.handOver(game);
        assertTrue(Succession.setFate(game, fate));
        return Succession.choose(game, root, 0);
    }

    @Test
    void aGoodOldManOnTheCommitteeRaisesTheSuccessorsTrustAndShowsWhy() {
        Person man = handOverWithFate(80, SuccessionOffer.FATE_COMMITTEE);

        assertTrue(man.getLegacyTrust() >= 3, "his start trust holds the old man's backing (placeholder 2) and the seat");
        assertTrue(man.getBackingWeekly() > 0);
        String why = SuccessionCare.backingWhy(man, game.getGameDate());
        assertNotNull(why);
        assertTrue(why.contains(Succession.fullName(owner)), why);

        List<CommitteeMover> movers = new ArrayList<>();
        int w = SuccessionCare.backingWeekly(man, game.getGameDate(), movers);
        assertEquals(man.getBackingWeekly(), w);
        assertEquals(SuccessionCare.MOVER_BACKS, movers.get(0).getCause());
        assertTrue(movers.get(0).isUp());
        assertEquals(0, SuccessionCare.backingWeekly(man, man.getBackingUntil().plusDays(1), null), "it runs out");
        assertNull(SuccessionCare.backingWhy(man, man.getBackingUntil().plusDays(1)));
    }

    @Test
    void anOldManWhoRetiresFullyLeavesNoBacking() {
        Person man = handOverWithFate(80, SuccessionOffer.FATE_RETIRED);

        assertEquals(0, man.getBackingWeekly());
        assertNull(SuccessionCare.backingWhy(man, game.getGameDate()));
    }

    @Test
    void aDisgracedOldManOnTheCommitteeWeighsOnTheSuccessor() {
        Person man = handOverWithFate(10, SuccessionOffer.FATE_COMMITTEE);

        assertTrue(man.getBackingWeekly() < 0);
        List<CommitteeMover> movers = new ArrayList<>();
        assertTrue(SuccessionCare.backingWeekly(man, game.getGameDate(), movers) < 0);
        assertEquals(SuccessionCare.MOVER_STAIN, movers.get(0).getCause());
        assertFalse(movers.get(0).isUp());
        assertNotNull(SuccessionCare.backingWhy(man, game.getGameDate()));
    }

    /** the month index (from the owner at 65, a month a step) of his seeded death, or -1 within the years to 73 */
    private int seededDeathMonth(RandomSource r, LocalDateTime start) {
        for (int m = 0; m < 96; m++) {
            if (Succession.deathDraw(r, owner, start.plusMonths(m))) {
                return m;
            }
        }
        return -1;
    }

    private long doctorLetters() {
        return game.getAllMessages().stream().filter(m -> SuccessionCare.MSG_DOCTOR.equals(m.getMessageType())).count();
    }

    @Test
    void theDoctorWritesASeasonBeforeTheSeededDeathAndNeverAfter() {
        ageOwner(65);
        LocalDateTime start = game.getGameDate();
        RandomSource r = null;
        int death = -1;
        for (long seed = 1; seed < 400 && death < 14; seed++) {
            r = RandomSource.seeded(seed);
            death = seededDeathMonth(r, start);
        }
        assertTrue(death >= 14, "a seed with a death after the first season");

        Message letter = null;
        int letterMonth = -1;
        for (int m = 0; m <= death + 3 && game.getSuccession() == null; m++) {
            game.setGameDate(start.plusMonths(m));
            long before = doctorLetters();
            Succession.monthly(game, r, staff);
            if (doctorLetters() > before) {
                letterMonth = m;
                letter = game.getAllMessages().stream()
                        .filter(x -> SuccessionCare.MSG_DOCTOR.equals(x.getMessageType())).findFirst().orElse(null);
            }
        }

        assertNotNull(game.getSuccession(), "he dies on the seeded month");
        assertEquals(SuccessionOffer.DIED, game.getSuccession().getReason());
        assertEquals(start.plusMonths(death), game.getGameDate(), "the letter did not move the date");
        assertEquals(death - 12, letterMonth, "the letter came a season ahead");
        assertEquals(1, doctorLetters(), "one letter, none after");
        assertEquals(MessagePriority.URGENT, letter.getPriority());
        assertTrue(letter.getPlainTextMessage().contains(String.valueOf(Succession.age(owner, start.plusMonths(letterMonth)))));
    }

    @Test
    void theLettersDrawDoesNotChangeTheSeededDeathDate() {
        ageOwner(65);
        LocalDateTime start = game.getGameDate();
        RandomSource r = RandomSource.seeded(7);
        List<Integer> before = new ArrayList<>();
        for (int m = 0; m < 96; m++) {
            before.add(Succession.deathDraw(r, owner, start.plusMonths(m)) ? m : -1);
        }
        for (int m = 0; m < 96; m++) { // the doctor reads ahead every month
            SuccessionCare.doctor(game, owner, start.plusMonths(m), r, null);
        }
        for (int m = 0; m < 96; m++) {
            assertEquals(before.get(m).intValue(), Succession.deathDraw(r, owner, start.plusMonths(m)) ? m : -1);
        }
    }

    @Test
    void theDoctorsLetterOpensTheHandOver() {
        ageOwner(66);
        assertTrue(SuccessionCare.canHandOver(game));
        assertTrue(SuccessionCare.handOver(game));
        assertNotNull(game.getSuccession());
        assertEquals(SuccessionOffer.HANDOVER, game.getSuccession().getReason());
        assertFalse(SuccessionCare.canHandOver(game), "answered once");
    }
}
