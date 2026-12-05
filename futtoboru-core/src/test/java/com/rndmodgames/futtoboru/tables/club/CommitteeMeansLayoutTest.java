package com.rndmodgames.futtoboru.tables.club;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.committee.Motions;
import com.rndmodgames.futtoboru.engine.contracts.WageRelief;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MEANS-01, headless (D46): the Committee screen's "More for wages this season" motion at 1280x720 and 2560x1440: the
 * row, its leaning and the means line show, the screen fits, every button listens; once granted, the line says so.
 */
@Tag("slow")
class CommitteeMeansLayoutTest extends ScreenHarness {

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
        mine.getCommittee().setSeasonYear(1888); // its first day's review, as the season's committee has it
        mine.getCommittee().setTargetPosition(6);
    }

    @Test
    void theWagesMotionShowsWithItsLeaningAndMeansAndFitsAtEverySize() {
        WageRelief.grant(mine, 1888);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                CommitteeScreenTable screen = new CommitteeScreenTable(application);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("committee, more for wages", size);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                String shown = text(screen);
                assertTrue(shown.contains(LanguageModLoader.getValue("motion_kind_wage_means")), where + ": the motion");
                String line = CommitteeScreenTable.meansLine(save, mine, save.getGameDate());
                assertNotNull(line, where + ": a League club's wages have a limit");
                assertTrue(shown.contains(line), where + ": the means line");
                assertTrue(line.contains(LanguageModLoader.format("means_grant_line",
                        com.rndmodgames.localization.GameFormat.integer(WageRelief.GRANT_PERCENT))), where + ": the grant");
                String why = Motions.whyNot(save, mine, com.rndmodgames.futtoboru.data.CommitteeMotion.WAGE_MEANS,
                        save.getGameDate());
                String leaning = why != null ? LanguageModLoader.getValue(why)
                        : LanguageModLoader.getValue(Motions.forecast(save, mine,
                                com.rndmodgames.futtoboru.data.CommitteeMotion.WAGE_MEANS, save.getGameDate()));
                assertTrue(shown.contains(leaning), where + ": why it can or cannot be put");
                assertTrue(!shown.contains("motion_kind_") && !shown.contains("means_"), where + ": no raw key");
            } finally {
                stage.dispose();
            }
        }
    }
}
