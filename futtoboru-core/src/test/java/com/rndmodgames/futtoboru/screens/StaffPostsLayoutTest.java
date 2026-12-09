package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.jobs.StaffPosts;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.tables.club.TrainingScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-09 (D46 headless): the Training page's coaching staff at 1280x720 and 960x540. In 1888 one line says no post
 * exists yet; in 1960 the four posts are listed, a coach in his post in words, a physio's applicants with Engage.
 * The whole page is sound at both sizes (FIX-TRAIN960: the week's plan and the regime stack and narrow to a 960 panel).
 */
@Tag("slow")
class StaffPostsLayoutTest extends SaveScreenHarness {

    private static final int[][] STAFF_SIZES = { { 1280, 720 }, { 960, 540 } };

    @Test
    void theNewPostsShowByDateAndFitAtEverySize() {
        Club mine = game.getCurrentClub();
        openScreen(STAFF_SIZES[0][0], STAFF_SIZES[0][1]);
        open(GameScreenId.TRAINING);
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(LanguageModLoader.getValue("staff_posts_none")), "1888: no post yet\n" + shown);
        assertFalse(shown.contains(LanguageModLoader.getValue("staff_posts_vacant")), "1888: none offered");

        LocalDateTime day = LocalDateTime.of(1960, 9, 1, 9, 0);
        game.setGameDate(day);
        mine.setClubBalance(new BigDecimal("500"));
        Profession coachPost = DatabaseLoader.getInstance().getProfessionByDataId(Profession.COACH);
        Person coach = StaffRoles.generate(game, mine, coachPost, day, application.random(), "test:mgr09:coach");
        coach.setJudgement(new StaffJudgement(12, 16, 12, 10, null, Collections.emptyList()));
        coach.setCurrentClubId(mine.getId());
        mine.setStaffId(coachPost.getId(), coach.getId());
        assertTrue(TrainerHiring.advertise(game, mine, Profession.PHYSIO, day));
        for (int i = 0; i < 4; i++) {
            day = day.plusDays(1);
            game.setGameDate(day);
            TrainerHiring.daily(game, day, application.random());
        }
        TrainerSearch s = TrainerHiring.searchOf(game, mine, Profession.PHYSIO);
        assertNotNull(s);
        assertTrue(s.isApplicantsIn());
        Person first = null;
        for (Person p : game.getAllPersons()) {
            if (p != null && p.getId() != null && p.getId().equals(s.getApplicants().get(0))) {
                first = p;
            }
        }
        for (int[] size : STAFF_SIZES) {
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.TRAINING);
            String where = "training at " + size[0] + "x" + size[1];
            shown = text(stage().getRoot());
            assertTrue(shown.contains(LanguageModLoader.getValue("staff_posts_heading")), where);
            for (String post : StaffPosts.POSTS) {
                assertTrue(shown.contains(StaffPosts.label(game, mine, post)), where + ": " + post + "\n" + shown);
            }
            assertTrue(shown.contains(coach.getLastname()), where + ": the coach by name");
            assertTrue(shown.contains(LanguageModLoader.getValue(StaffPosts.skillKey(coach, Profession.COACH))),
                    where + ": his words");
            assertTrue(shown.contains(StaffPosts.describe(game, first, Profession.PHYSIO, s.getAsks().get(0))),
                    where + ": the physio's applicant");
            assertFalse(shown.contains("staff_post"), where + ": no raw key");
            for (String post : StaffPosts.POSTS) { // MGR65-DESK: each empty post says what it costs
                if (StaffPosts.holderOf(game, mine, post) == null) {
                    assertTrue(shown.contains(LanguageModLoader.getValue("staff_posts_why_" + post.replace('-', '_'))),
                            where + ": the why line of the empty " + post);
                }
            }
            Actor section = stage().getRoot().findActor("staff-posts");
            assertNotNull(section, where);
            Actor page = section;
            while (page != null && !(page instanceof TrainingScreenTable)) {
                page = page.getParent();
            }
            assertNotNull(page, where);
            float min = ((Layout) section).getMinWidth();
            assertTrue(min <= page.getWidth(), where + ": the section wants " + min + " of " + page.getWidth());
            assertSound(where); // FIX-TRAIN960: the whole page fits at both sizes, not the coaching section alone
        }
    }
}
