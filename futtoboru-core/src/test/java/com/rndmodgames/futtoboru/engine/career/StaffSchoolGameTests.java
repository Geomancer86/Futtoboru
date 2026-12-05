package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Difficulty;

/** CAREER-04c on a seeded game: mentors found, the 8-week memory over 60 days, the multiplier in its cap, no throws. */
@Tag("slow")
class StaffSchoolGameTests extends BaseTest {

    @Test
    void mentorsAreFoundAndCountAfterEightWeeksOnly() {
        application.setSeed(1888L);
        SaveGame g = NewGameFixture.newGame(application);
        Club mine = g.getCurrentClub();
        Person me = g.getOwner();
        StaffRoles.ensure(g, g.getGameDate(), application.random());
        if (mine.getTeamSheet() != null && mine.getTeamSheet().getCaptainId() == null && !mine.getPlayers().isEmpty()) {
            mine.getTeamSheet().setCaptainId(mine.getPlayers().get(0).getId());
        }
        List<StaffSchool.Mentor> mentors = StaffSchool.mentors(g, mine);
        assertTrue(mentors.stream().anyMatch(m -> StaffSchool.TRAINER.equals(m.kind())), "the trainer");
        assertTrue(mentors.stream().anyMatch(m -> StaffSchool.COMMITTEE.equals(m.kind())), "committee men");
        if (mine.getTeamSheet() != null && mine.getTeamSheet().getCaptainId() != null) {
            assertTrue(mentors.stream().anyMatch(m -> StaffSchool.CAPTAIN.equals(m.kind())), "the captain");
        }

        LocalDate start = g.getGameDate().toLocalDate();
        me.setCraft(null);
        double cap = StaffSchool.cap(Difficulty.NORMAL, null);
        for (int d = 0; d <= 60; d++) {
            LocalDate day = start.plusDays(d);
            CraftLearning.daily(g, day);
            Map<String, StaffSchool.Effect> school = StaffSchool.forPlayer(g, day);
            if (d < StaffSchool.TENURE_DAYS) {
                assertTrue(school.isEmpty(), "no mentor counts before day 56 (day " + d + ")");
            }
            for (StaffSchool.Effect e : school.values()) {
                assertTrue(e.multiplier() >= 1.0 && e.multiplier() <= 1 + cap + 1e-9, "within the cap");
            }
        }
        assertEquals(mentors.size(), me.craft().getMentorSince().size(), "every mentor remembered");
        for (StaffSchool.Mentor m : mentors) {
            assertTrue(StaffSchool.settled(me.craft().getMentorSince(), m, start.plusDays(60)), m.name());
            assertFalse(StaffSchool.settled(me.craft().getMentorSince(), m, start.plusDays(55)), m.name());
        }
        // the trainer leaves: he is forgotten at once, and nothing throws
        Profession trainer = DatabaseLoader.getInstance().getProfessionByDataId(Profession.TRAINER);
        mine.setStaffId(trainer.getId(), null);
        if (mine.getTeamSheet() != null) {
            mine.getTeamSheet().setCaptainId(null);
        }
        CraftLearning.daily(g, start.plusDays(61));
        assertTrue(me.craft().getMentorSince().keySet().stream().noneMatch(k -> k.equals("p" + StaffRoles.trainerOf(g, mine))));
        assertNotNull(StaffSchool.forPlayer(g, start.plusDays(61)));
    }

    @Test
    void missingPeopleAndAJoblessSecretaryDoNotThrow() {
        application.setSeed(1888L);
        SaveGame g = NewGameFixture.newGame(application);
        assertTrue(StaffSchool.mentors(g, new Club()).isEmpty(), "a bare club has no mentors");
        assertTrue(StaffSchool.mentors(null, null).isEmpty());
        assertTrue(StaffSchool.forAi(g, new Club(), new Person()).isEmpty(), "a man with no judgement learns nothing");
        assertTrue(StaffSchool.forAi(g, g.getCurrentClub(), new Person()).isEmpty());
        assertTrue(StaffSchool.forPlayer(null, LocalDate.of(1889, 1, 1)).isEmpty());
        StaffSchool.refresh(null, LocalDate.of(1889, 1, 1));
        g.setOwner(null); // jobless
        StaffSchool.refresh(g, LocalDate.of(1889, 1, 1));
        assertTrue(StaffSchool.forPlayer(g, LocalDate.of(1889, 1, 1)).isEmpty());
        CraftLearning.daily(g, LocalDate.of(1889, 1, 7));
    }
}
