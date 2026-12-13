package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.club.RoleTitles;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.topmenu.MainGameMenuTable;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * MGR-03 (D73), headless at 1280x720 and 1920x1080: the top bar's owner line names his post by his club's rung today
 * (and follows the date to a later rung), and the job board lists Wolves' top post as "Secretary-manager". Fits, no
 * error.
 */
@Tag("slow")
class RoleTitleLayoutTest extends SaveScreenHarness {

    private static final int[][] TITLE_SIZES = { { 1280, 720 }, { 1920, 1080 } };

    private static String fullName() {
        com.rndmodgames.futtoboru.data.Person p = application.getSession().getGame().getOwner();
        return ((p.getName() != null ? p.getName() : "") + " " + (p.getLastname() != null ? p.getLastname() : ""))
                .trim();
    }

    @Test
    void theTopBarNamesHisPostByTheClubsRung() {
        Club mine = game.getCurrentClub();
        LocalDateTime before = game.getGameDate();
        try {
            for (int[] size : TITLE_SIZES) {
                String where = size[0] + "x" + size[1];
                game.setGameDate(before);
                openScreen(size[0], size[1]);
                Label owner = find("topbar-owner");
                assertNotNull(owner, "the owner line at " + where);
                assertEquals(MainGameMenuTable.ownerLine(fullName(), RoleTitles.shown(game, mine)),
                        owner.getText().toString(), where);
                assertSound("top bar, 1888, at " + where);
                // long after England's manager date (1921 plus the club's delay, at most 30 years): "Manager"
                game.setGameDate(LocalDateTime.of(1960, 8, 1, 4, 0));
                ((MainGameMenuTable) screen.windowParts()[1]).setMainContainerButton();
                frame();
                assertEquals("manager", RoleTitles.of(game, mine).rung(), where);
                assertEquals(MainGameMenuTable.ownerLine(fullName(), "Manager"), owner.getText().toString(),
                        "the line follows the date at " + where);
                assertSound("top bar, 1960, at " + where);
            }
        } finally {
            game.setGameDate(before);
        }
    }

    @Test
    void theJobBoardListsThePostByTheClubsRung() {
        Club wolves = DatabaseLoader.getInstance().getClubByDataId("wolverhampton-wanderers");
        Profession secretary = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        application.getJobManager().setStaffDeparturePerDay(0.0);
        application.getClubStaffManager().leavePost(wolves, secretary);
        application.getJobManager().updateJobOpenings();
        for (int[] size : TITLE_SIZES) {
            String where = size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.JOB_BOARD);
            List<String> posts = new ArrayList<>();
            List<String> clubs = new ArrayList<>();
            collect(stage().getRoot(), posts, clubs);
            int row = clubs.indexOf(wolves.getName());
            assertTrue(row >= 0, "Wolves' post is on the board at " + where + ": " + clubs);
            assertEquals("Secretary-manager", posts.get(row), where);
            assertTrue(text(stage().getRoot()).contains(
                    com.rndmodgames.localization.LanguageModLoader.getValue("jobs_top_post_note")), where);
            assertSound("job board at " + where);
        }
    }

    /** the board's club and post cells, row by row */
    private static void collect(Group root, List<String> posts, List<String> clubs) {
        for (Actor a : root.getChildren()) {
            if (a instanceof Label && "job-row".equals(a.getName())) {
                clubs.add(((Label) a).getText().toString());
            } else if (a instanceof Label && "job-post".equals(a.getName())) {
                posts.add(((Label) a).getText().toString());
            }
            if (a instanceof Group) {
                collect((Group) a, posts, clubs);
            }
        }
    }
}
