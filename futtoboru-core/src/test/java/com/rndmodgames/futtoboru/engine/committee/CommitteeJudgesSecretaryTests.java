package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.jobs.ClubStaffManager;
import com.rndmodgames.futtoboru.engine.jobs.JobManager;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MenuEntries;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * BUG-11: the committee judged only the holder of the MANAGER post, so a new career (D36-9a: the player is the
 * club's secretary) was never judged, warned or dismissed. Now it judges the club's secretary: the player at his own
 * club whatever his post is called (a new career's secretary, an old save's director), an AI club's secretary.
 */
class CommitteeJudgesSecretaryTests extends BaseTest {

    private SaveGame game;
    private JobManager jobs;
    private ClubStaffManager staff;
    private Person owner;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        jobs = application.getJobManager();
        staff = application.getClubStaffManager();
        owner = game.getOwner();
        jobs.setStaffDeparturePerDay(0.0);
    }

    private static Profession profession(String dataId) {
        return DatabaseLoader.getInstance().getProfessionByDataId(dataId);
    }

    /** The player's career becomes {@code dataId} at his club (the fixture starts as manager). */
    private void careerAs(String dataId) {
        Club mine = game.getCurrentClub();
        staff.vacatePostsOf(mine, owner);
        owner.setPrimaryProfession(profession(dataId));
        jobs.updateJobOpenings(); // a job-market post (director) is his own again
    }

    private void passDays(int days) {
        for (int i = 0; i < days; i++) {
            game.setGameDate(game.getGameDate().plusDays(1));
            application.getScriptsManager().checkGameScripts();
            CommitteeManager.daily(game, Futtoboru.randomOf(application), staff,
                    application.getGameEngine().getMessageManager());
            jobs.updateJobOpenings();
            StaffRoles.ensure(game, game.getGameDate(), Futtoboru.randomOf(application));
        }
    }

    private void untilTheCommitteeMeets() {
        for (int i = 0; i < 120 && (game.getCurrentClub().getCommittee() == null
                || game.getCurrentClub().getCommittee().getSeasonYear() == null); i++) {
            passDays(1);
        }
        assertNotNull(game.getCurrentClub().getCommittee().getSeasonYear(), "the committee met");
    }

    private List<Message> letters(String type) {
        return game.getAllMessages().stream().filter(m -> type.equals(m.getMessageType())).collect(Collectors.toList());
    }

    /** Warning, final warning, dismissal: the player's club's committee judges him. */
    private void judgedAndDismissed(Club mine) {
        ClubCommittee c = mine.getCommittee();
        assertEquals(owner.getId(), c.getSecretaryId(), "the committee judges the player");
        c.setConfidence(12);
        passDays(7);
        assertEquals(1, c.getWarnings());
        assertEquals(1, letters(CommitteeManager.MSG_WARNING).size(), "warned");
        c.setConfidence(12);
        passDays(CommitteeManager.FINAL_WARNING_AFTER_DAYS);
        assertEquals(1, letters(CommitteeManager.MSG_FINAL_WARNING).size(), "a final warning");
        c.setConfidence(12);
        passDays(CommitteeManager.DISMISS_AFTER_DAYS);
        assertEquals(1, letters(CommitteeManager.MSG_DISMISSAL).size(), "dismissed");
        assertNull(owner.getCurrentClubId(), "a job seeker");
        assertFalse(MenuEntries.hasClub(game));
        assertFalse(mine.getStaff().containsValue(owner.getId()), "no post left at the club");
        assertTrue(c.getDismissedIds().contains(owner.getId()));
    }

    @Test
    void aNewSecretaryCareerIsJudgedNotTheClubsManager() {
        careerAs(Profession.SECRETARY);
        Club mine = game.getCurrentClub();
        untilTheCommitteeMeets();
        passDays(43); // the job market fills the club's empty manager post (J-01 deadlines 21-42 days)
        Long aiManager = mine.getStaffId(profession(Profession.MANAGER).getId());
        assertNotNull(aiManager, "an AI manager at the player's club");
        assertNotEquals(owner.getId(), aiManager);
        assertEquals(owner.getId(), mine.getCommittee().getSecretaryId(), "the player is judged, not that manager");

        judgedAndDismissed(mine);
        // the club has a secretary of its own again the next day, judged from the day after
        passDays(2);
        Person next = StaffRoles.secretaryOf(game, mine);
        assertNotNull(next);
        assertNotEquals(owner, next);
        assertEquals(next.getId(), mine.getCommittee().getSecretaryId(), "the committee judges the new man");
    }

    @Test
    void anOldSaveThatBeganAsADirectorIsJudgedLikeAnyoneElse() {
        careerAs(Profession.DIRECTOR);
        Club mine = game.getCurrentClub();
        assertEquals(owner.getId(), mine.getStaffId(profession(Profession.DIRECTOR).getId()), "his own post");
        untilTheCommitteeMeets();
        judgedAndDismissed(mine);
        assertNull(mine.getStaffId(profession(Profession.DIRECTOR).getId()), "the director post is vacant");
    }

    @Test
    void anAiCommitteeJudgesItsSecretaryNotTheManager() {
        untilTheCommitteeMeets();
        passDays(43);
        Club bolton = DatabaseLoader.getInstance().getClubByDataId("bolton-wanderers");
        Long secretary = bolton.getStaffId(profession(Profession.SECRETARY).getId());
        assertNotNull(secretary);
        assertNotNull(bolton.getStaffId(profession(Profession.MANAGER).getId()), "a manager appointed too");
        assertEquals(secretary, bolton.getCommittee().getSecretaryId(), "the secretary is judged");
        assertEquals(secretary, StaffRoles.secretaryOf(game, bolton).getId(), "the same man recruitment uses");
    }
}
