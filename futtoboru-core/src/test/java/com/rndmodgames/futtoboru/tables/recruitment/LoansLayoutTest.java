package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * TRF-07, headless at 1280x720 and 960x540: under a test loan allowance (2 a season, the Football League) the
 * Transfers (Candidates) screen has a Loans tab; the tab shows the season's count, men to take in and to lend out with
 * the club's word, stars and a why line, all inside the window; Take on loan makes the loan and the count and the
 * "on loan now" block follow. Before the event there is no tab.
 */
@Tag("slow")
class LoansLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 960, 540, 1 } };

    private SaveGame save;
    private Club mine;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        League fl = new League();
        fl.setId(save.getIdAllocator().nextId());
        fl.setName("Football League");
        fl.setDataId(Leagues.FOOTBALL_LEAGUE);
        fl.setLevel(1);
        fl.setLeagueClubs(new ArrayList<>());
        save.getMainAuthority().getLeagues().add(fl);
        if (save.getAllLeagues() == null) {
            save.setAllLeagues(new ArrayList<>());
        }
        Competition record = new Competition();
        record.setId(save.getIdAllocator().nextId());
        record.setName("Football League");
        record.setDataId(Leagues.FOOTBALL_LEAGUE);
        save.getAllLeagues().add(record);
        for (Club c : ContractManager.uniqueClubs(save)) {
            fl.getLeagueClubs().add(c);
        }
        save.setGameDate(LocalDateTime.of(1888, 10, 15, 9, 0));
    }

    @AfterEach
    void shippedEra() {
        EraTestOverride.clear();
    }

    private static void inWindow(Stage stage, Actor a, String where) {
        float[] b = bounds(a);
        assertTrue(b[0] >= -EPS && b[2] <= stage.getWidth() + EPS, where + ": inside the window " + b[0] + ".." + b[2]);
    }

    private static List<Actor> named(Actor root, String name) {
        List<Actor> out = new ArrayList<>();
        for (Actor a : collect(root, Actor.class)) {
            if (name.equals(a.getName())) {
                out.add(a);
            }
        }
        return out;
    }

    @Test
    void theLoansTabFitsAndMakesALoan() {
        EraTestOverride.loans(2, "1888-09-09", null);
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                assertNotNull(screen.findActor(CandidatesScreenTable.TAB_LOANS), "the Loans tab");
                screen.showLoans(true);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("loans tab", size);
                assertNotNull(screen.findActor(LoansCard.ROOT), where + ": the card");
                Label count = screen.findActor(LoansCard.COUNT);
                assertNotNull(count, where + ": the count line");
                assertTrue(count.getText().toString().contains("0 of 2"), where + ": " + count.getText());
                inWindow(stage, count, where);
                assertFalse(named(screen, LoansCard.TAKE_BUTTON).isEmpty(), where + ": men to take in");
                assertFalse(named(screen, LoansCard.LEND_BUTTON).isEmpty(), where + ": men to lend out");
                assertFalse(collect(screen, StarRating.class).isEmpty(), where + ": stars beside the words");
                for (Actor why : named(screen, LoansCard.WHY)) {
                    assertFalse(((Label) why).getText().toString().startsWith("trf07"), where + ": a bundle key");
                    inWindow(stage, why, where);
                }
                for (Actor b : named(screen, LoansCard.TAKE_BUTTON)) {
                    inWindow(stage, b, where);
                }
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
            } finally {
                stage.dispose();
            }
        }
        // the flow: Take on loan, then the count and the running block follow
        CandidatesScreenTable screen = new CandidatesScreenTable(application);
        screen.setCurrentClub(mine);
        screen.showLoans(true);
        screen.updateDynamicComponents();
        int men = mine.getPlayers().size();
        press((Button) named(screen, LoansCard.TAKE_BUTTON).get(0));
        assertEquals(1, save.getLoans().size(), "the loan is made");
        assertEquals(men + 1, mine.getPlayers().size(), "he joined our squad");
        Label count = screen.findActor(LoansCard.COUNT);
        assertTrue(count.getText().toString().contains("1 of 2"), count.getText().toString());
        assertTrue(text(screen).contains("With us from"), "the running loan says from whom and until when");
        // back to the candidates
        press((Button) screen.findActor(CandidatesScreenTable.TAB_CANDIDATES));
        assertNull(screen.findActor(LoansCard.ROOT), "the candidates tab shows the pools");
    }

    @Test
    void noTabBeforeTheEvent() {
        CandidatesScreenTable screen = new CandidatesScreenTable(application);
        screen.setCurrentClub(mine);
        screen.showLoans(true);
        screen.updateDynamicComponents();
        assertNull(screen.findActor(CandidatesScreenTable.TAB_LOANS), "no Loans tab in 1888 as shipped");
        assertNull(screen.findActor(LoansCard.ROOT));
    }
}
