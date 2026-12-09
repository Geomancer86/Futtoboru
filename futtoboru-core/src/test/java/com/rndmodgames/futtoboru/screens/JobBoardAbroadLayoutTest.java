package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.career.AbroadMoves;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * MGR-11 (D73): the job board headless at 1280x720 and 960x540 with a top post abroad (a club moved to Germany): its
 * advert carries the why line (his name as Germany hears it, in words and stars, and the months he needs to settle
 * for the German he lacks); a post at home carries none. Fits, no error.
 */
@Tag("slow")
class JobBoardAbroadLayoutTest extends SaveScreenHarness {

    private static final int[][] SIZES = { { 1280, 720 }, { 960, 540 } };

    @Test
    void anAdvertAbroadShowsItsWhyLineAtEverySize() {
        Profession secretary = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        Club bolton = DatabaseLoader.getInstance().getClubByDataId("bolton-wanderers");
        Country was = bolton.getCountry();
        try {
            bolton.setCountry(DatabaseLoader.getInstance().getCountryByDataId("germany"));
            application.getJobManager().setStaffDeparturePerDay(0.0);
            application.getClubStaffManager().leavePost(bolton, secretary);
            assertNotNull(application.getJobManager().createJobOpening(bolton, secretary));
            Person owner = game.getOwner();
            owner.setCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));
            owner.setReputation(50);
            owner.setLanguages(new ArrayList<>());
            String line = AbroadMoves.line(game, owner, bolton);
            assertNotNull(line, "a post abroad has a why line");
            for (int[] size : SIZES) {
                application.getSession().navigation().reset();
                openScreen(size[0], size[1]);
                open(GameScreenId.JOB_BOARD);
                String where = "job board at " + size[0] + "x" + size[1];
                String shown = text(stage().getRoot());
                assertTrue(shown.contains(line), where + ": the why line abroad\n" + shown);
                assertTrue(shown.contains("Germany") && shown.contains("months to settle"), where);
                assertFalse(shown.contains("mgr11_"), where + ": no raw key");
                assertNotNull(stage().getRoot().findActor("job-abroad"), where + ": the abroad line");
                assertSound(where);
            }
        } finally {
            bolton.setCountry(was);
        }
    }
}
