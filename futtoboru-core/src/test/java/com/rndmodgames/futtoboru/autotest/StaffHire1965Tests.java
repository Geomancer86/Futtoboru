package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.jobs.StaffHire;
import com.rndmodgames.futtoboru.engine.jobs.StaffPosts;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * STAFF-HIRE (D31, playtest 15cd879d): an Argentine 1965 club (River Plate) with an empty post gets a short list of
 * men from its own country and date, each with a why line, and one click hires; an AI club fills its empty post by the
 * same search.
 */
@Tag("slow")
class StaffHire1965Tests extends BaseTest {

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void anArgentineClubWithAnEmptyPostGetsCandidatesAndHiresOne() {
        Career1965 run = Career1965.start("1965", "argentina", "river-plate-buenos-aires", List.of("argentina"), false);
        Club river = run.game.getCurrentClub();
        LocalDateTime today = run.game.getGameDate();
        river.setClubBalance(new BigDecimal("100000000"));

        // FIX-ARGREV-01 (ARGREV-12, e21e1915c): the player's club starts with every open post filled; the coach and
        // the trainer leave, and their posts are the empty ones
        assertFalse(StaffPosts.offeredPosts(run.game, river).isEmpty(), "1965 Argentina keeps coaching posts");
        for (String post : List.of(Profession.COACH, Profession.TRAINER)) {
            river.setStaffId(DatabaseLoader.getInstance().getProfessionByDataId(post).getId(), null);
        }
        List<String> empty = StaffHire.emptyPosts(run.game, river);
        assertTrue(empty.contains(Profession.COACH), "the coach's post is empty once he leaves: " + empty);

        // the coach, and the trainer once his post is empty
        for (String post : List.of(Profession.COACH, Profession.TRAINER)) {
            assertNull(StaffPosts.holderOf(run.game, river, post), post + " is empty");
            List<StaffHire.Candidate> men = StaffHire.candidates(run.game, river, post, today, run.app.random());
            assertFalse(men.isEmpty(), post + ": a short list");
            for (StaffHire.Candidate c : men) {
                assertFalse(c.why().isBlank() || c.why().contains("staff_hire_"), "a why line, not a key: " + c.why());
                assertTrue(c.stars().seen());
            }
            // the men come from the club's own country, and no Englishman is drawn for an Argentine club
            assertEquals("argentina", run.game.getAllPersons().stream().filter(p -> p.getId().equals(men.get(0).id()))
                    .findFirst().get().getCountry().getDataId());
            TrainerHiring.Outcome out = null;
            for (StaffHire.Candidate c : men) { // one click each until the committee agrees
                out = StaffHire.hire(run.game, river, post, c.id(), today);
                if (out.result() == TrainerHiring.Result.ENGAGED) {
                    break;
                }
            }
            assertEquals(TrainerHiring.Result.ENGAGED, out.result(), post + ": the committee pays one of them");
            assertNotNull(StaffPosts.holderOf(run.game, river, post), post + " is filled today");
        }
        assertFalse(StaffHire.emptyPosts(run.game, river).contains(Profession.COACH));
    }

    @Test
    void anAiClubFillsItsEmptyPostBySameSearch() {
        Career1965 run = Career1965.start("1965", "argentina", "river-plate-buenos-aires", List.of("argentina"), false);
        Club ai = null;
        for (Club c : run.game.getAllClubs()) {
            if (c != run.game.getCurrentClub() && c.getCountry() != null
                    && "argentina".equals(c.getCountry().getDataId()) && c.getId() != null) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
        ai.setClubBalance(new BigDecimal("100000000"));
        LocalDateTime day = run.game.getGameDate();
        assertNull(StaffPosts.holderOf(run.game, ai, Profession.COACH));
        for (int i = 0; i < 40 && StaffPosts.holderOf(run.game, ai, Profession.COACH) == null; i++) {
            day = day.plusDays(1);
            run.game.setGameDate(day);
            TrainerHiring.daily(run.game, day, run.app.random());
        }
        assertNotNull(StaffPosts.holderOf(run.game, ai, Profession.COACH), "the AI club engaged a coach");
    }
}
