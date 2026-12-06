package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.data.recruitment.ScotchApproach;
import com.rndmodgames.futtoboru.engine.recruitment.ScotchProfessors;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SCOT-PRO, headless: with a Scottish region in 1891 the Candidates screen of an English club shows the Scotch
 * professors block (a why line, the Scots with word and stars, one "Send a man north" each) inside the viewport;
 * pressing it books the journey and shows the answer and the journey under way. A human Scottish club's letter has
 * Find him a job / Let it ride. Not shown after May 1893.
 */
@Tag("slow")
class ScotchProfessorsCardTest extends ScreenHarness {

    private SaveGame save;
    private Club mine;
    private Club scot;
    private String scottishRegion;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        mine.setClubBalance(new BigDecimal("200"));
        save.setGameDate(LocalDateTime.of(1891, 1, 5, 4, 0));
        Country scotland = new Country();
        scotland.setDataId("scotland");
        scot = new Club("Test Thistle");
        scot.setId(save.getIdAllocator().nextId());
        scot.setCountry(scotland);
        scot.setClubBalance(new BigDecimal("100"));
        for (int i = 0; i < 12; i++) {
            Person person = new Person();
            person.setId(save.getIdAllocator().nextId());
            person.setName("Jock");
            person.setLastname("Scot" + i);
            person.setCountry(scotland);
            Player p = new Player();
            p.setId(save.getIdAllocator().nextId());
            p.setPerson(person);
            p.setPosition(i == 0 ? Position.GOALKEEPER : Position.HALF_BACK);
            scot.getPlayers().add(p);
        }
        List<Club> clubs = new ArrayList<>(save.getAllClubs());
        clubs.add(scot);
        save.setAllClubs(clubs);
        for (PoolRegion r : application.getSession().database().getRecruitmentData().getPools().values()) {
            if ("scotland".equals(r.country()) && scottishRegion == null) {
                scottishRegion = r.dataId();
            }
        }
        assertNotNull(scottishRegion, "a Scottish pool region");
        ScotchProfessorsCard.reset();
    }

    private CandidatesScreenTable screen() {
        CandidatesScreenTable screen = new CandidatesScreenTable(application);
        screen.setCurrentClub(mine);
        screen.showRegion(scottishRegion);
        screen.updateDynamicComponents();
        return screen;
    }

    @Test
    void theBlockFitsAndOneChoiceSendsAManNorth() {
        assertTrue(ScotchProfessors.isEnglishClub(mine), "the player's club is English");
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = screen();
                place(stage, size, screen);
                String where = where("scotch professors", size);
                Table card = screen.findActor("scotpro-card");
                assertNotNull(card, where + ": the block is shown with a Scottish region");
                assertNotNull(card.findActor("scotpro-why"), where + ": the why line");
                List<Actor> rows = named(card, "scotpro-row");
                assertEquals(ScotchProfessors.LISTED, rows.size(), where + ": the best Scots");
                assertFits(stage, screen, where);
                assertEveryButtonListens(card, where);
            } finally {
                stage.dispose();
            }
        }
        Stage stage = stage();
        try {
            CandidatesScreenTable screen = screen();
            place(stage, SIZES[0], screen);
            BigDecimal before = mine.getClubBalance();
            press((Button) screen.findActor("scotpro-send"));
            settle(stage);
            assertEquals(1, save.getScotchApproaches().size(), "a journey north");
            assertTrue(mine.getClubBalance().compareTo(before) < 0, "the expenses paid");
            String shown = text(screen);
            assertTrue(shown.contains(LanguageModLoader.getValue("scotpro_result_sent").split("\\{")[0].trim()),
                    "the answer of the button");
            assertTrue(shown.contains(LanguageModLoader.getValue("scotpro_pending").split("\\{")[0].trim()),
                    "the journey under way");
            assertFits(stage, screen, "after sending");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void elsewhereAHintPointsNorthAndItsButtonOpensScotland() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents(); // the club's own (English) region
                place(stage, size, screen);
                String where = where("scotch hint", size);
                assertNull(screen.findActor("scotpro-card"), where + ": no block on an English region");
                Table hint = screen.findActor("scotpro-hint");
                assertNotNull(hint, where + ": the pointer north");
                assertFits(stage, screen, where);
                assertEveryButtonListens(hint, where);
                press((Button) hint.findActor("scotpro-look-north"));
                settle(stage);
                assertNotNull(screen.findActor("scotpro-card"), where + ": Look north shows the Scots");
                assertNull(screen.findActor("scotpro-hint"), where + ": the hint is gone on Scotland");
                assertFits(stage, screen, where + " after Look north");
            } finally {
                stage.dispose();
            }
        }
        save.setGameDate(LocalDateTime.of(1893, 8, 1, 4, 0));
        CandidatesScreenTable late = new CandidatesScreenTable(application);
        late.setCurrentClub(mine);
        late.updateDynamicComponents();
        assertNull(late.findActor("scotpro-hint"), "no pointer after May 1893");
    }

    @Test
    void theBlockIsGoneOnceScotlandAllowsProfessionals() {
        save.setGameDate(LocalDateTime.of(1893, 8, 1, 4, 0));
        Table card = screen().findActor("scotpro-card");
        assertNull(card, "no Scotch professors after May 1893 when no journey was made");
    }

    @Test
    void aScottishClubsLetterOffersAJobOrLetItRide() {
        ScotchApproach a = new ScotchApproach(mine.getId(), scot.getId(), scot.getPlayers().get(1).getId(), 600,
                save.getGameDate(), save.getGameDate().plusDays(5));
        a.setId(save.getIdAllocator().nextId());
        save.getScotchApproaches().add(a);
        Stage stage = stage();
        try {
            VisTable actions = ScotchProfessorsCard.letterActions(save, a, save.getGameDate(), () -> { });
            place(stage, SIZES[0], actions);
            assertFits(stage, actions, "letter");
            assertNotNull(actions.findActor("scotpro-ride"));
            press((Button) actions.findActor("scotpro-job"));
            assertTrue(a.getCounter(), "a job found");
            VisTable done = ScotchProfessorsCard.letterActions(save, a, save.getGameDate(), () -> { });
            assertTrue(text(done).contains(LanguageModLoader.getValue("scotpro_job_found")));
            assertFalse(text(done).contains(LanguageModLoader.getValue("scotpro_let_ride")));
        } finally {
            stage.dispose();
        }
    }

    /** SCOT-PLAY-1: the letter's three answers (plead his loyalty, work in town, let him go) fit at both sizes */
    @Test
    void aScottishClubsLetterOffersAPleaWorkInTownOrLetHimGo() {
        ScotchApproach a = new ScotchApproach(mine.getId(), scot.getId(), scot.getPlayers().get(2).getId(), 600,
                save.getGameDate(), save.getGameDate().plusDays(5));
        a.setId(save.getIdAllocator().nextId());
        save.getScotchApproaches().add(a);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                VisTable actions = ScotchProfessorsCard.letterActions(save, a, save.getGameDate(), () -> { });
                place(stage, size, actions);
                String where = where("scottish letter", size);
                assertFits(stage, actions, where);
                assertNotNull(actions.findActor("scotpro-plead"), where + ": plead his loyalty");
                assertNotNull(actions.findActor("scotpro-job"), where + ": work in town");
                assertNotNull(actions.findActor("scotpro-ride"), where + ": let him go");
                assertEveryButtonListens(actions, where);
            } finally {
                stage.dispose();
            }
        }
        Stage stage = stage();
        try {
            VisTable actions = ScotchProfessorsCard.letterActions(save, a, save.getGameDate(), () -> { });
            place(stage, SIZES[0], actions);
            BigDecimal before = scot.getClubBalance();
            press((Button) actions.findActor("scotpro-plead"));
            assertTrue(a.isPlea(), "his loyalty pleaded");
            assertFalse(a.getCounter(), "no job found");
            assertEquals(0, before.compareTo(scot.getClubBalance()), "a plea costs nothing");
            VisTable done = ScotchProfessorsCard.letterActions(save, a, save.getGameDate(), () -> { });
            assertTrue(text(done).contains(LanguageModLoader.getValue("scotplay_pleaded")));
            assertNull(done.findActor("scotpro-plead"), "one answer per letter");
        } finally {
            stage.dispose();
        }
    }

    private static List<Actor> named(Table root, String name) {
        List<Actor> out = new ArrayList<>();
        for (Actor a : collect(root, Actor.class)) {
            if (name.equals(a.getName())) {
                out.add(a);
            }
        }
        return out;
    }
}
