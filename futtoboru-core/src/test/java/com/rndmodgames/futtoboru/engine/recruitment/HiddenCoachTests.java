package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.recruitment.UnderTheTable;
import com.rndmodgames.futtoboru.engine.jobs.StaffPosts;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * MGR-12 (D71 Q4 lever): under the AAFL no club may pay a coach; without the lever there is no hidden coach, with it
 * an entrenador sits in the coach post to the season's end, the cost booked, the body's inquiry drawn; a verdict sends
 * him away. English clubs never can; AI clubs engage one too (D31).
 */
class HiddenCoachTests extends BaseTest {

    private static final LocalDateTime MAY_1893 = AmateurismoMarronTests.MAY_1893; // a Monday

    private static SaveGame game(Club mine, Club... others) {
        SaveGame g = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        owner.setCurrentClubId(mine.getId());
        g.setOwner(owner);
        List<Club> clubs = new ArrayList<>();
        clubs.add(mine);
        clubs.addAll(List.of(others));
        g.setAllClubs(clubs);
        g.setGameDate(MAY_1893);
        g.setContractsSeason(1893);
        return g;
    }

    private static Long coachPost() {
        return DatabaseLoader.getInstance().getProfessionByDataId(Profession.COACH).getId();
    }

    @Test
    void leverOffMeansNoHiddenCoach() {
        Club lomas = AmateurismoMarronTests.club(1, "argentina", 14, 10f);
        SaveGame g = game(lomas);
        RandomSource root = RandomSource.seeded(3L);
        for (LocalDateTime day = MAY_1893; day.isBefore(MAY_1893.plusDays(120)); day = day.plusDays(1)) {
            AmateurismoMarron.daily(g, day, root);
        }
        assertNull(HiddenCoach.coachOf(g, lomas), "the player never pulled the lever");
        assertNull(lomas.getStaffId(coachPost()));
        assertEquals(1.0, StaffPosts.familiarityFactor(g, lomas), 1e-9, "no coach, no coach's effect");
    }

    @Test
    void leverOnEngagesAHiddenCoachWithItsRisk() {
        Club lomas = AmateurismoMarronTests.club(1, "argentina", 14, 10f);
        SaveGame g = game(lomas);
        RandomSource root = RandomSource.seeded(3L);
        BigDecimal before = lomas.getClubBalance();
        assertNull(HiddenCoach.whyNot(g, lomas, MAY_1893.toLocalDate()));
        assertEquals(HiddenCoach.ENGAGED, HiddenCoach.engage(g, lomas, MAY_1893, root));
        Person coach = HiddenCoach.coachOf(g, lomas);
        assertNotNull(coach);
        assertEquals(coach.getId(), lomas.getStaffId(coachPost()), "he sits in the coach post");
        assertTrue(StaffPosts.familiarityFactor(g, lomas) > 1, "and coaches the side");
        assertTrue(lomas.getClubBalance().compareTo(before) < 0, "paid at once");
        UnderTheTable c = HiddenCoach.caseOf(g, lomas);
        assertTrue(c.isCoach());
        assertNotNull(c.getDue(), "to the season's end");
        assertEquals(HiddenCoach.HAS_ONE, HiddenCoach.whyNot(g, lomas, MAY_1893.toLocalDate()));
        assertTrue(HiddenCoach.risk() > 0, "the body may hear of it");

        // the body's inquiry rules: a fine or points, and he is sent away
        LocalDateTime ruling = MAY_1893.plusDays(20);
        c.setInquiry(ruling);
        AmateurismoMarron.inquiries(g, ruling, root);
        assertNotNull(c.getVerdict());
        assertTrue(UnderTheTable.FINE.equals(c.getVerdict()) || UnderTheTable.POINTS.equals(c.getVerdict()));
        assertNull(lomas.getStaffId(coachPost()), "the verdict sends him away");
        assertNull(HiddenCoach.coachOf(g, lomas));
        boolean letter = false;
        for (Message m : g.getAllMessages()) {
            letter |= AmateurismoMarron.MSG_INQUIRY.equals(m.getMessageType());
        }
        assertTrue(letter, "the player hears the verdict");
    }

    @Test
    void theCoachLeavesAtTheSeasonsEnd() {
        Club lomas = AmateurismoMarronTests.club(1, "argentina", 14, 10f);
        SaveGame g = game(lomas);
        RandomSource root = RandomSource.seeded(3L);
        HiddenCoach.engage(g, lomas, MAY_1893, root);
        UnderTheTable c = HiddenCoach.caseOf(g, lomas);
        c.setInquiry(null);
        HiddenCoach.daily(g, c.getDue(), root);
        assertNull(lomas.getStaffId(coachPost()));
        assertEquals(UnderTheTable.LAPSED, c.getStatus());
    }

    @Test
    void anEnglishClubNeverCan() {
        Club england = AmateurismoMarronTests.club(3, "england", 14, 10f);
        SaveGame g = game(england);
        assertEquals(HiddenCoach.CLOSED, HiddenCoach.engage(g, england, MAY_1893, RandomSource.seeded(1L)));
        assertTrue(g.getUnderTheTable().isEmpty());
        assertNull(england.getStaffId(coachPost()));
    }

    @Test
    void aiClubsEngageOneToo() {
        Club lomas = AmateurismoMarronTests.club(1, "argentina", 14, 10f);
        Club flores = AmateurismoMarronTests.club(2, "argentina", 14, 10f);
        Club quilmes = AmateurismoMarronTests.club(4, "argentina", 14, 10f);
        Club england = AmateurismoMarronTests.club(3, "england", 14, 10f);
        SaveGame g = game(lomas, flores, quilmes, england);
        RandomSource root = RandomSource.seeded(9L);
        int engaged = 0;
        for (LocalDateTime day = MAY_1893; day.isBefore(MAY_1893.plusWeeks(150)); day = day.plusWeeks(1)) {
            int before = g.getUnderTheTable().size();
            HiddenCoach.daily(g, day, root);
            engaged += g.getUnderTheTable().size() - before;
        }
        assertTrue(engaged > 0, "an AI club under the AAFL engages a hidden coach (D31)");
        for (UnderTheTable c : g.getUnderTheTable()) {
            assertTrue(!c.getClub().equals(lomas.getId()), "never for the player");
            assertTrue(!c.getClub().equals(england.getId()), "never in England");
        }
    }
}
