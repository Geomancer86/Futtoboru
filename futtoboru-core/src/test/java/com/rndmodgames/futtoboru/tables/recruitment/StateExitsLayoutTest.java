package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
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
 * TRF-15, headless at 1280x720 and 960x540: in 1965 a Soviet club's men are never listed by the Candidates screen's
 * Abroad filter, and the card says why in the exit gate's words (state football lets no man go), inside the window.
 */
@Tag("slow")
class StateExitsLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 960, 540, 1 } };
    private static final String WHY = "The Soviet football federation lets no player sign for a club abroad.";

    private SaveGame save;
    private Club mine;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        save.setGameDate(LocalDateTime.of(1965, 10, 1, 9, 0));
        Club dynamo = new Club();
        dynamo.setId(save.getIdAllocator().nextId());
        dynamo.setDataId("trf15-dynamo");
        dynamo.setName("Dynamo Moscow");
        Country su = new Country();
        su.setDataId("soviet-union");
        su.setCommonName("Soviet Union");
        dynamo.setCountry(su);
        dynamo.setClubBalance(new BigDecimal("1000"));
        for (int i = 0; i < 12; i++) {
            Player p = new Player();
            p.setId(save.getIdAllocator().nextId());
            Person person = new Person();
            person.setId(p.getId());
            person.setName("Lev");
            person.setLastname("State" + i);
            person.setBirthDate(LocalDateTime.of(1935, 1, 1, 0, 0));
            person.setCountry(su);
            p.setPerson(person);
            p.setPosition(Position.CENTRE_FORWARD);
            dynamo.getPlayers().add(p);
            PlayerContract c = new PlayerContract();
            c.setId(save.getIdAllocator().nextId());
            c.setPlayerId(p.getId());
            c.setClubId(dynamo.getId());
            c.setContractType(ContractType.PROFESSIONAL);
            c.setWeeklyWage(BigDecimal.ONE);
            c.setSummerWage(BigDecimal.ZERO);
            c.setIsActive(true);
            dynamo.addPlayerContract(c);
        }
        save.getAllClubs().add(dynamo);
        AbroadCard.reset();
    }

    @AfterEach
    void forget() {
        AbroadCard.reset();
    }

    @Test
    void theAbroadListSaysStateFootballLetsNoManGo() {
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(mine);
                screen.showAbroad(true);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("state exits", size);
                assertNotNull(screen.findActor(AbroadCard.NAME), where + ": the Abroad list");
                Label closed = screen.findActor(AbroadCard.CLOSED);
                assertNotNull(closed, where + ": the refusal why line");
                assertEquals(WHY, closed.getText().toString(), where);
                assertFalse(text(screen).contains("Lev State"), where + ": no Soviet man listed");
                assertFalse(text(screen).contains("trf15_") || text(screen).contains("trf10_"), where + ": no raw key");
                float[] b = bounds(closed);
                assertTrue(b[0] >= -EPS && b[2] <= stage.getWidth() + EPS, where + ": inside the window");
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }
}
