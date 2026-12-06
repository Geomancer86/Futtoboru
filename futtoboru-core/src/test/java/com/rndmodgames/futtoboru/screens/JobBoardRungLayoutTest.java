package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.club.PostAdvert;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * MGR-08 (D73): the job board's top-post adverts headless at 1280x720 and 960x540: a secretary-manager's post (Wolves)
 * and a manager's post (a club latched to the manager's rung) under their titles, each with its powers in words, and
 * the manager's post out of a low-standing secretary's reach with the reason. Fits, no error.
 */
@Tag("slow")
class JobBoardRungLayoutTest extends SaveScreenHarness {

    private static final int[][] ADVERT_SIZES = { { 1280, 720 }, { 960, 540 } };

    @Test
    void theAdvertsShowTitlesPowersAndReachAtEverySize() {
        Profession secretary = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        Club wolves = DatabaseLoader.getInstance().getClubByDataId("wolverhampton-wanderers");
        Club bolton = DatabaseLoader.getInstance().getClubByDataId("bolton-wanderers");
        bolton.setRung("manager");
        application.getJobManager().setStaffDeparturePerDay(0.0);
        application.getClubStaffManager().leavePost(wolves, secretary);
        application.getClubStaffManager().leavePost(bolton, secretary);
        // advertised at once (no other club's secretary moves in first)
        assertNotNull(application.getJobManager().createJobOpening(wolves, secretary));
        assertNotNull(application.getJobManager().createJobOpening(bolton, secretary));
        Person owner = game.getOwner();
        owner.setContractTitle("secretary");
        owner.setReputation(30);
        for (int[] size : ADVERT_SIZES) {
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.JOB_BOARD);
            String where = "job board at " + size[0] + "x" + size[1];
            String shown = text(stage().getRoot());
            assertTrue(shown.contains("Secretary-manager"), where + ": Wolves' post\n" + shown);
            assertTrue(shown.contains("Manager"), where + ": Bolton's post");
            assertTrue(shown.contains(PostAdvert.line(game, wolves)), where + ": Wolves' powers in words");
            assertTrue(shown.contains(PostAdvert.reachLine(game, owner, bolton)), where + ": out of reach, and why: " + shown);
            assertTrue(shown.contains("Decides: "), where);
            assertFalse(shown.contains("mgr08_"), where + ": no raw key");
            assertNotNull(stage().getRoot().findActor("job-powers"), where + ": the powers line");
            assertSound(where);
        }
    }
}
