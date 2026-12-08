package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.jobs.StaffHire;
import com.rndmodgames.futtoboru.engine.jobs.StaffPosts;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.club.StaffScreenTable;
import com.rndmodgames.futtoboru.tables.main.ManagerWeek;
import com.rndmodgames.futtoboru.tables.main.ManagerWeekCard;

/**
 * STAFF-HIRE (D31), headless at 960x540 and 1280x720 on the autumn save moved to 4 September 1965: the Staff page shows
 * each empty coaching post with a "Hire a man now" button; it opens a short list with a why line per man and a Hire
 * button, one click fills the post; Home's "This week" card has a Hire line while a post is empty.
 */
@Tag("slow")
class StaffHireLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 960, 540 }, { 1280, 720 } };

    @Test
    void anEmptyPostOffersAShortListAndOneClickHires() {
        for (int[] size : WINDOWS) {
            String where = "staff hire " + size[0] + "x" + size[1];
            game.setGameDate(LocalDate.of(1965, 9, 4).atTime(8, 0));
            Club club = game.getCurrentClub();
            club.setClubBalance(new BigDecimal("100000"));
            openScreen(size[0], size[1]);
            open(GameScreenId.STAFF);
            List<String> empty = StaffHire.emptyPosts(game, club);
            assertFalse(empty.isEmpty(), where + ": 1965 England has coaching posts, none filled");
            // row 0 the top post, row 1 the trainer, then the coaching posts in order
            int index = 2 + StaffPosts.offeredPosts(game, club).indexOf(empty.get(0));
            TextButton show = find(StaffScreenTable.SHORTLIST_NAME + index);
            assertNotNull(show, where + ": the post's Hire a man now button");
            assertNotNull(find(StaffScreenTable.HIRE_NAME + index), where + ": the Training page way stays");
            assertFits(where + " closed");

            pressAndFrame(show);
            Actor line = find(StaffScreenTable.CANDIDATE_NAME + index + "-0");
            assertNotNull(line, where + ": a candidate with his why line");
            String page = text(stage().getRoot());
            assertTrue(page.contains("the committee will pay it") || page.contains("more than the committee will pay"),
                    where + ": a why line\n" + page);
            assertFalse(page.contains("staff_hire_"), where + ": a raw key\n" + page);
            assertFits(where + " open");
            TextButton engage = find(StaffScreenTable.ENGAGE_NAME + index + "-0");
            assertNotNull(engage, where + ": his Hire button");

            String post = empty.get(0);
            for (int i = 0; i < 4 && StaffPosts.holderOf(game, club, post) == null; i++) {
                TextButton b = find(StaffScreenTable.ENGAGE_NAME + index + "-" + i);
                if (b == null) {
                    break;
                }
                pressAndFrame(b);
            }
            assertNotNull(StaffPosts.holderOf(game, club, post), where + ": one click hired a man for " + post);
            assertNull(find(StaffScreenTable.SHORTLIST_NAME + index), where + ": the post is no longer vacant");
            assertFits(where + " hired");
            noErrors(where);
        }
    }

    @Test
    void homesThisWeekCardLinesAnEmptyPostWithAHireButton() {
        game.setGameDate(LocalDate.of(1965, 9, 4).atTime(8, 0));
        Club club = game.getCurrentClub();
        List<ManagerWeek.Line> lines = ManagerWeek.of(game, club, game.getGameDate().toLocalDate(), null, 0);
        ManagerWeek.Line staff = lines.stream().filter(l -> "staff".equals(l.kind())).findFirst().orElse(null);
        assertNotNull(staff, "an empty coaching post is a line of the week: " + lines);
        assertEquals(GameScreenId.STAFF, staff.screen());
        assertFalse(staff.text().contains("staff_hire_"), staff.text());
        openScreen(960, 540);
        List<GameScreenId> opened = new ArrayList<>();
        ManagerWeekCard card = new ManagerWeekCard(lines, opened::add);
        stage().addActor(card);
        card.setWidth(900);
        card.pack();
        card.setWidth(Math.min(card.getWidth(), 900));
        card.validate();
        TextButton hire = card.findActor(ManagerWeekCard.NAME + "-staff");
        assertNotNull(hire, "the Hire button");
        assertEquals("Hire", hire.getText().toString());
        press(hire);
        assertEquals(List.of(GameScreenId.STAFF), opened);
        // once every post is filled the line goes
        for (String post : StaffHire.emptyPosts(game, club)) {
            for (StaffHire.Candidate c : StaffHire.candidates(game, club, post, game.getGameDate(),
                    application.random())) {
                if (StaffHire.hire(game, club, post, c.id(), game.getGameDate())
                        .result() == com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.Result.ENGAGED) {
                    break;
                }
            }
        }
        assertTrue(ManagerWeek.of(game, club, game.getGameDate().toLocalDate(), null, 0).stream()
                .noneMatch(l -> "staff".equals(l.kind())));
    }
}
