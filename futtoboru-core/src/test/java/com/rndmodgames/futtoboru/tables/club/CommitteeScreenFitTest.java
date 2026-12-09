package com.rndmodgames.futtoboru.tables.club;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.committee.CommitteeBodies;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * FIX-UI65 (D46): the Committee screen in the screen-only harness fits the content panel at 960x540 and 1280x720 under
 * every kind of body (members' committee, board, comision directiva), every button listens.
 */
@Tag("slow")
class CommitteeScreenFitTest extends ScreenHarness {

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
        assertNotNull(mine.getCommittee());
        mine.getCommittee().setSeasonYear(1888);
        mine.getCommittee().setTargetPosition(6);
    }

    @Test
    void theCommitteeScreenFitsAt960x540And1280x720() {
        for (String kind : new String[] { CommitteeBodies.MEMBERS_COMMITTEE, CommitteeBodies.BOARD,
                CommitteeBodies.COMISION_DIRECTIVA }) {
            mine.getCommittee().setKind(kind);
            for (float[] size : FIT_SIZES) {
                Stage stage = stage();
                try {
                    CommitteeScreenTable screen = new CommitteeScreenTable(application);
                    screen.updateDynamicComponents();
                    place(stage, size, screen);
                    String where = where("committee as " + kind, size);
                    assertFits(stage, screen, where);
                    assertEveryButtonListens(screen, where);
                } finally {
                    stage.dispose();
                }
            }
        }
    }
}
