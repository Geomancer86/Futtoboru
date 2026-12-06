package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.team.Familiarity;
import com.rndmodgames.futtoboru.engine.team.SecondEleven;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/** MGR-09: the coaching staff posts open by date, are filled by TrainerHiring's path, and each does one thing. */
@org.junit.jupiter.api.Tag("slow")
class StaffPostsTests extends BaseTest {

    private SaveGame game;
    private Club mine;
    private LocalDateTime day;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        day = game.getGameDate();
        StaffRoles.ensure(game, day, application.random());
        mine.setClubBalance(new BigDecimal("500"));
    }

    private void moveTo(LocalDateTime when) {
        day = when;
        game.setGameDate(when);
    }

    private void passDays(int n) {
        for (int i = 0; i < n; i++) {
            moveTo(day.plusDays(1));
            StaffRoles.ensure(game, day, application.random());
            TrainerHiring.daily(game, day, application.random());
        }
    }

    /** a man put straight into the club's post, of the given skill in every judging group */
    private Person place(Club club, String post, int skill) {
        Profession p = DatabaseLoader.getInstance().getProfessionByDataId(post);
        Person man = StaffRoles.generate(game, club, p, day, application.random(), "test:" + post + ":" + skill);
        man.setJudgement(new StaffJudgement(skill, skill, skill, skill, null, Collections.emptyList()));
        man.setCurrentClubId(club.getId());
        club.setStaffId(p.getId(), man.getId());
        return man;
    }

    @Test
    void thePostsAreTheFiveOfTheCardAndEachIsAProfession() {
        assertEquals(5, StaffPosts.POSTS.size());
        for (String post : StaffPosts.POSTS) {
            assertNotNull(DatabaseLoader.getInstance().getProfessionByDataId(post), post);
        }
    }

    @Test
    void aPostIsNotOfferedBeforeItsDate() {
        assertTrue(StaffPosts.offeredPosts(game, mine).isEmpty(), "1888: none of the four exists yet");
        assertFalse(StaffPosts.offered(mine, Profession.COACH, LocalDate.of(1933, 12, 31)));
        assertTrue(StaffPosts.offered(mine, Profession.COACH, LocalDate.of(1934, 1, 1)), "England's coach row: 1934");
        assertFalse(StaffPosts.offered(mine, Profession.PHYSIO, LocalDate.of(1949, 12, 31)));
        assertTrue(StaffPosts.offered(mine, Profession.PHYSIO, LocalDate.of(1950, 1, 1)));
        assertFalse(StaffPosts.offered(mine, Profession.ASSISTANT_MANAGER, LocalDate.of(1954, 12, 31)));
        assertTrue(StaffPosts.offered(mine, Profession.CHIEF_SCOUT, LocalDate.of(1946, 1, 1)));
        assertFalse(StaffPosts.offered(mine, Profession.YOUTH_COACH, LocalDate.of(1949, 12, 31)), "MGR-09b");
        assertTrue(StaffPosts.offered(mine, Profession.YOUTH_COACH, LocalDate.of(1950, 1, 1)), "England's row: 1950");
        // the AI does not advertise a post that does not exist yet
        passDays(5);
        for (TrainerSearch s : game.getTrainerSearches()) {
            assertEquals(Profession.TRAINER, s.getPost(), "only the trainer is searched for in 1888");
        }
        Club rival = rival();
        assertFalse(StaffPosts.aiAdvertise(game, rival, Profession.COACH, day));
        assertFalse(StaffPosts.aiAdvertise(game, rival, Profession.YOUTH_COACH, day));
    }

    @Test
    void aiClubsHireTheOpenPostsAndBenefitTheSameWay() {
        moveTo(LocalDateTime.of(1960, 9, 1, 9, 0));
        for (Club c : ContractManager.uniqueClubs(game)) {
            c.setClubBalance(new BigDecimal("500"));
        }
        passDays(TrainerHiring.APPLICANTS_AFTER_DAYS + 2);
        for (String post : StaffPosts.POSTS) {
            int filled = 0;
            for (Club c : ContractManager.uniqueClubs(game)) {
                if (c != mine && StaffPosts.holderOf(game, c, post) != null) {
                    filled++;
                    assertNotNull(game.getTrainerWages().get(TrainerHiring.wageKey(c, post)), "he is paid the wage");
                }
            }
            assertTrue(filled > 0, "AI clubs engage a " + post);
        }
        assertNull(StaffPosts.holderOf(game, mine, Profession.COACH), "the player's club is not filled for him");
        Club hired = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != mine && StaffPosts.holderOf(game, c, Profession.PHYSIO) != null) {
                hired = c;
                break;
            }
        }
        assertTrue(StaffPosts.physioDays(game, hired, 20) < 20, "the AI club's physio works for it");
    }

    @Test
    void thePlayersAdvertBringsALetterAndHeEngagesThroughTheSamePath() {
        moveTo(LocalDateTime.of(1960, 9, 1, 9, 0));
        assertTrue(StaffPosts.offeredPosts(game, mine).contains(Profession.COACH));
        assertTrue(TrainerHiring.advertise(game, mine, Profession.COACH, day));
        passDays(TrainerHiring.APPLICANTS_AFTER_DAYS);
        TrainerSearch s = TrainerHiring.searchOf(game, mine, Profession.COACH);
        assertNotNull(s);
        assertTrue(s.isApplicantsIn());
        assertNull(TrainerHiring.searchOf(game, mine), "the trainer's search is another");
        boolean letter = false;
        for (Message m : game.getAllMessages()) {
            letter |= StaffPosts.MSG_APPLICANTS.equals(m.getMessageType());
        }
        assertTrue(letter, "the applicants arrive by letter");
        Long chosen = null;
        for (Long id : s.getApplicants()) {
            if (TrainerHiring.engage(game, mine, Profession.COACH, id, day).result() == TrainerHiring.Result.ENGAGED) {
                chosen = id;
                break;
            }
        }
        assertNotNull(chosen);
        passDays(1);
        assertEquals(chosen, StaffPosts.holderOf(game, mine, Profession.COACH).getId());
        assertNotNull(StaffRoles.trainerOf(game, mine), "the trainer keeps his post");
    }

    @Test
    void theCoachMakesTheSideLearnFaster() {
        assertEquals(1.0, StaffPosts.familiarityFactor(game, mine));
        Club other = rival();
        Familiarity.practise(game, other, 1.0);
        double without = Familiarity.reading(game, other, Familiarity.inForce(other)).overall();
        place(mine, Profession.COACH, 20);
        assertTrue(StaffPosts.familiarityFactor(game, mine) > 1.0);
        Familiarity.practise(game, mine, 1.0);
        double with = Familiarity.reading(game, mine, Familiarity.inForce(mine)).overall();
        assertTrue(with > without, "with a coach " + with + " > without " + without);
    }

    @Test
    void thePhysioCutsTheDaysOutAndABetterOneMore() {
        assertEquals(20, StaffPosts.physioDays(game, mine, 20));
        place(mine, Profession.PHYSIO, 4);
        int poor = StaffPosts.physioDays(game, mine, 20);
        place(mine, Profession.PHYSIO, 22);
        int good = StaffPosts.physioDays(game, mine, 20);
        assertTrue(poor < 20 && good < poor, "poor " + poor + ", good " + good);
        assertEquals(1, StaffPosts.physioDays(game, mine, 1), "never below a day");
    }

    @Test
    void theChiefScoutWidensThePoolsReach() {
        double before = CandidateSources.elsewhereChance(game, mine);
        place(mine, Profession.CHIEF_SCOUT, 18);
        assertTrue(CandidateSources.elsewhereChance(game, mine) > before);
    }

    @Test
    void theAssistantLiftsTheReserves() {
        assertEquals(SecondEleven.SPIRITS_LIFT, SecondEleven.liftOf(game, mine));
        place(mine, Profession.ASSISTANT_MANAGER, 18);
        assertTrue(SecondEleven.liftOf(game, mine) > SecondEleven.SPIRITS_LIFT);
    }

    @Test
    void theYouthCoachSpeedsTheYoungMensGrowthAndABetterOneMore() {
        assertEquals(1.0, StaffPosts.youthFactor(game, mine, 18), "no youth coach: nothing moves");
        place(mine, Profession.YOUTH_COACH, 4);
        double poor = StaffPosts.youthFactor(game, mine, 18);
        place(mine, Profession.YOUTH_COACH, 22);
        double good = StaffPosts.youthFactor(game, mine, 18);
        assertTrue(poor > 1.0 && good > poor, "poor " + poor + ", good " + good);
        assertEquals(1.0, StaffPosts.youthFactor(game, mine, StaffPosts.YOUTH_AGE + 1), "not the grown men");
        assertEquals(1.0, StaffPosts.youthFactor(game, rival(), 18), "another club's men are not his");
        Person man = StaffPosts.holderOf(game, mine, Profession.YOUTH_COACH);
        assertEquals("staff_post_skill_5", StaffPosts.skillKey(man, Profession.YOUTH_COACH));
        assertTrue(StaffPosts.stars(game, rival(), man, Profession.YOUTH_COACH).seen());
    }

    @Test
    void eachManIsRatedInWordsAndStarsWithTheObserversSpread() {
        Person own = place(mine, Profession.COACH, 16);
        PerceptionStars.Rating seen = StaffPosts.stars(game, mine, own, Profession.COACH);
        assertTrue(seen.seen() && seen.exact(), "his own club sees him at work");
        assertEquals("staff_post_skill_4", StaffPosts.skillKey(own, Profession.COACH));
        PerceptionStars.Rating heard = StaffPosts.stars(game, rival(), own, Profession.COACH);
        assertTrue(heard.seen() && !heard.exact(), "another club knows him by hearsay");
        // a sharper judge of men doubts less
        Person top = StaffRoles.topPostOf(game, mine);
        StaffJudgement keep = top.getJudgement();
        top.setJudgement(new StaffJudgement(10, 10, StaffJudgement.MAX, 10, null, Collections.emptyList()));
        double sharp = StaffPosts.spreadOf(game, mine);
        top.setJudgement(new StaffJudgement(10, 10, StaffJudgement.MIN, 10, null, Collections.emptyList()));
        double dull = StaffPosts.spreadOf(game, mine);
        top.setJudgement(keep);
        assertTrue(sharp < dull);
    }

    private Club rival() {
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != mine && c.getId() != null) {
                return c;
            }
        }
        throw new AssertionError("no rival");
    }
}
