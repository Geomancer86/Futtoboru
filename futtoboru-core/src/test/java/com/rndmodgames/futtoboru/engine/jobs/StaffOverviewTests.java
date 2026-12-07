package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.jobs.StaffOverview.Row;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/** POL-10: the staff overview lists the posts of the era, their holders, words and stars, and the vacancies. */
@org.junit.jupiter.api.Tag("slow")
class StaffOverviewTests extends BaseTest {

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

    private Person place(Club club, String post, int skill) {
        Profession p = DatabaseLoader.getInstance().getProfessionByDataId(post);
        Person man = StaffRoles.generate(game, club, p, day, application.random(), "ov:" + post + ":" + skill);
        man.setJudgement(new StaffJudgement(skill, skill, skill, skill, null, Collections.emptyList()));
        man.setCurrentClubId(club.getId());
        club.setStaffId(p.getId(), man.getId());
        return man;
    }

    private static Row row(List<Row> rows, String post) {
        return rows.stream().filter(r -> r.post().equals(post)).findFirst().orElse(null);
    }

    @Test
    void anOldClubHasATopPostAndATrainerAndNoCoachingPosts() {
        List<Row> rows = StaffOverview.rows(game, mine);
        assertEquals(List.of(StaffOverview.TOP, Profession.TRAINER), rows.stream().map(Row::post).toList(),
                "1888: no coach, physio, scout, assistant or youth coach exists yet");
        Row top = rows.get(0);
        assertFalse(top.vacant(), "the player holds his own club's top post");
        assertEquals("Secretary", top.label());
        assertNotNull(top.effect());
        assertFalse(top.effect().contains("who_power_"), top.effect());
        Row trainer = rows.get(1);
        if (trainer.vacant()) {
            assertNotNull(trainer.vacancy());
            assertEquals(GameScreenId.TRAINING, trainer.hireScreen());
        } else {
            assertTrue(trainer.stars().seen(), "the club's own trainer is rated");
            assertNotNull(trainer.skillWords());
        }
    }

    @Test
    void aMultiPostClubOf1965ListsEachPostWithItsManWordsAndStars() {
        moveTo(LocalDateTime.of(1965, 9, 1, 9, 0));
        Person coach = place(mine, Profession.COACH, 20);
        Person physio = place(mine, Profession.PHYSIO, 6);
        List<Row> rows = StaffOverview.rows(game, mine);
        assertEquals(List.of(StaffOverview.TOP, Profession.TRAINER), rows.subList(0, 2).stream().map(Row::post).toList());
        assertEquals(StaffPosts.offeredPosts(game, mine), rows.subList(2, rows.size()).stream().map(Row::post).toList(),
                "the coaching posts are the ones the country has by the date, in StaffPosts' order");
        assertTrue(rows.size() >= 7, "top, trainer and the five coaching posts of 1965: " + rows.size());
        Row c = row(rows, Profession.COACH);
        assertFalse(c.vacant());
        assertEquals(coach.getId(), c.holderId());
        assertEquals(StaffPosts.stars(game, mine, coach, Profession.COACH), c.stars(), "the stars are StaffPosts'");
        assertEquals(10, c.stars().lo(), "a skill of 20 is five stars");
        assertEquals(com.rndmodgames.localization.LanguageModLoader.getValue(StaffPosts.skillKey(coach, Profession.COACH)),
                c.skillWords());
        Row p = row(rows, Profession.PHYSIO);
        assertEquals(StaffPosts.stars(game, mine, physio, Profession.PHYSIO), p.stars());
        assertTrue(p.stars().lo() < c.stars().lo(), "a poor physio shows fewer stars than a first-rate coach");
        assertNull(p.vacancy());
        assertFalse(c.effect().isBlank());
    }

    @Test
    void anEmptyPostIsVacantAndSaysHowToFillItAndFollowsTheSearch() {
        moveTo(LocalDateTime.of(1965, 9, 1, 9, 0));
        Row r = row(StaffOverview.rows(game, mine), Profession.CHIEF_SCOUT);
        assertTrue(r.vacant());
        assertNull(r.holder());
        assertFalse(r.stars().seen());
        assertEquals(GameScreenId.TRAINING, r.hireScreen(), "the hiring flow is the Training page's");
        assertTrue(r.vacancy().contains("Advertise"), r.vacancy());
        assertTrue(TrainerHiring.advertise(game, mine, Profession.CHIEF_SCOUT, day));
        Row waiting = row(StaffOverview.rows(game, mine), Profession.CHIEF_SCOUT);
        assertTrue(waiting.vacancy().contains("replies are due"), waiting.vacancy());
    }

    @Test
    void anAiClubReadsTheSameWay() {
        moveTo(LocalDateTime.of(1965, 9, 1, 9, 0));
        Club rival = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != mine) {
                rival = c;
                break;
            }
        }
        place(rival, Profession.PHYSIO, 15);
        List<Row> rows = StaffOverview.rows(game, rival);
        assertEquals(StaffOverview.TOP, rows.get(0).post());
        assertFalse(row(rows, Profession.PHYSIO).vacant());
        assertTrue(rows.size() >= 3);
    }
}
