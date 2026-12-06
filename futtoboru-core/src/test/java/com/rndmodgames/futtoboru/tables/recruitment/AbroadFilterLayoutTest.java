package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * TRF-11, headless at 1280x720 and 960x540: the Candidates screen's Abroad filter swaps the pool for the men of a club
 * in another country (an Argentine club in an English career), each with his club, country and the line saying how he
 * would weigh our offer, inside the window; Approach answers on the card; off again, the pool is back.
 */
@Tag("slow")
class AbroadFilterLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 960, 540, 1 } };
    private static final Position[] LINE_UP = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING, Position.CENTRE_FORWARD };

    private SaveGame save;
    private Club mine;
    private Club river;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        river = new Club();
        river.setId(save.getIdAllocator().nextId());
        river.setDataId("trf11-river");
        river.setName("River Plate");
        Country ar = new Country();
        ar.setDataId("argentina");
        ar.setCommonName("Argentina");
        river.setCountry(ar);
        river.setClubBalance(new BigDecimal("1000"));
        for (int i = 0; i < LINE_UP.length; i++) {
            Player p = new Player();
            p.setId(save.getIdAllocator().nextId());
            Person person = new Person();
            person.setId(p.getId());
            person.setName("Juan");
            person.setLastname("Abroad" + i);
            person.setBirthDate(LocalDateTime.of(1865, 1, 1, 0, 0));
            person.setCountry(ar);
            p.setPerson(person);
            p.setPosition(LINE_UP[i]);
            river.getPlayers().add(p);
            PlayerContract c = new PlayerContract();
            c.setId(save.getIdAllocator().nextId());
            c.setPlayerId(p.getId());
            c.setClubId(river.getId());
            c.setContractType(ContractType.PROFESSIONAL);
            c.setWeeklyWage(BigDecimal.ONE);
            c.setSummerWage(BigDecimal.ZERO);
            c.setIsActive(true);
            river.addPlayerContract(c);
        }
        save.getAllClubs().add(river);
        // LD-12: Argentina's league holds men in this world (Squads); at its Historical Scores the list is empty
        com.rndmodgames.futtoboru.system.newgame.WorldOptions.recordLeagueDetail(save,
                com.rndmodgames.futtoboru.system.newgame.DetailPresets.TIERS,
                java.util.Map.of("argentina", com.rndmodgames.futtoboru.system.newgame.Detail.SQUADS));
        AbroadCard.reset();
    }

    @AfterEach
    void forget() {
        AbroadCard.reset();
    }

    private CandidatesScreenTable screen() {
        CandidatesScreenTable screen = new CandidatesScreenTable(application);
        screen.setCurrentClub(mine);
        screen.updateDynamicComponents();
        return screen;
    }

    private static void inWindow(Stage stage, Label l, String where) {
        float[] b = bounds(l);
        assertTrue(b[0] >= -EPS && b[2] <= stage.getWidth() + EPS, where + ": inside the window " + b[0] + ".." + b[2]);
    }

    @Test
    void theAbroadFilterListsTheMenAbroadWithTheirAnswerLine() {
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = screen();
                place(stage, size, screen);
                String where = where("abroad filter", size);
                assertNull(screen.findActor(AbroadCard.NAME), where + ": off by default");
                VisCheckBox box = screen.findActor("filter-" + CandidatesScreenTable.ABROAD_KEY);
                assertNotNull(box, where + ": the Abroad check box");
                box.setChecked(true); // fires its change: the screen refills
                place(stage, size, screen);
                assertNotNull(screen.findActor(AbroadCard.NAME), where + ": the Abroad list");
                Label row = screen.findActor(AbroadCard.ROW);
                assertNotNull(row, where + ": a man abroad");
                Label why = screen.findActor(AbroadCard.WHY);
                assertNotNull(why, where + ": his answer line");
                String line = why.getText().toString();
                assertTrue(line.contains("River Plate") || line.contains(mine.getName()), where + ": " + line);
                assertTrue(line.contains("no English") && line.contains("across the sea"), where + ": " + line);
                assertFalse(text(screen).contains("trf11_"), where + ": no raw key");
                inWindow(stage, row, where);
                inWindow(stage, why, where);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void approachAnswersOnTheCardAndTheFilterTurnsOff() {
        Stage stage = stage();
        try {
            CandidatesScreenTable screen = screen();
            screen.showAbroad(true);
            screen.updateDynamicComponents();
            place(stage, WINDOWS[0], screen);
            TextButton approach = screen.findActor(AbroadCard.APPROACH);
            assertNotNull(approach);
            press(approach);
            place(stage, WINDOWS[0], screen);
            Label result = screen.findActor(AbroadCard.RESULT);
            assertNotNull(result, "the answer on the card");
            assertFalse(result.getText().toString().isBlank());
            assertFalse(result.getText().toString().contains("trf11_"), result.getText().toString());
            assertFits(stage, screen, "after Approach");
            VisCheckBox box = screen.findActor("filter-" + CandidatesScreenTable.ABROAD_KEY);
            box.setChecked(false);
            place(stage, WINDOWS[0], screen);
            assertNull(screen.findActor(AbroadCard.NAME), "the pool is back");
        } finally {
            stage.dispose();
        }
    }
}
