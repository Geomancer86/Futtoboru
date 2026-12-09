package com.rndmodgames.futtoboru.tables.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.club.ClubPowers;
import com.rndmodgames.futtoboru.engine.committee.CommitteeBodies;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * MGR-05: the "Who decides" panel lists every power with its holder in words and a why line, and fits the content
 * panel at 960x540 and 1280x720 alone and on the Committee screen.
 */
@Tag("slow")
class WhoDecidesPanelLayoutTest extends ScreenHarness {

    private static final float[][] FIT_SIZES = { { 960, 540, 1 }, { 1280, 720, 1 } };

    private SaveGame save;
    private Club mine;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        assertNotNull(mine);
        save.setGameDate(LocalDateTime.of(1888, 10, 6, 12, 0));
        mine.getCommittee().setSeasonYear(1888);
        mine.getCommittee().setTargetPosition(6);
    }

    @Test
    void everyPowerHasAHolderAndAWhyLineInWords() {
        List<WhoDecidesPanel.Line> lines = WhoDecidesPanel.lines(ClubPowers.roles(save), mine,
                save.getGameDate().toLocalDate(), CommitteeBodies.MEMBERS_COMMITTEE);
        assertEquals(ClubPowers.SHOWN.size(), lines.size());
        for (WhoDecidesPanel.Line l : lines) {
            assertTrue(!l.text().isBlank() && !l.text().contains("who_"), l.text());
            assertTrue(!l.why().isBlank() && !l.why().contains("who_"), l.why());
        }
        WhoDecidesPanel.Line fee = lines.get(ClubPowers.SHOWN.indexOf(ClubPowers.FEE));
        assertTrue(fee.text().contains("committee"), fee.text());
    }

    @Test
    void thePanelFitsAloneAndOnTheCommitteeScreen() {
        for (float[] size : FIT_SIZES) {
            Stage stage = stage();
            try {
                VisTable panel = WhoDecidesPanel.card(save, mine);
                place(stage, size, panel);
                assertFits(stage, panel, where("who decides", size));
            } finally {
                stage.dispose();
            }
            stage = stage();
            try {
                CommitteeScreenTable screen = new CommitteeScreenTable(application);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                assertFits(stage, screen, where("committee with who decides", size));
                assertTrue(text(screen).contains("Who decides"));
            } finally {
                stage.dispose();
            }
        }
    }
}
