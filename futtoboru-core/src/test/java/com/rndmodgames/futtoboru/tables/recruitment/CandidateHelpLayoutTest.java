package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * QOL-CANDIDATES-HELP, headless (D46): the Candidates screen carries a help line, the next step and our pick (the
 * top-rated man, with the trainer's word) at 1280x720 and 2560x1440, and the pick is marked in the list.
 */
@Tag("slow")
class CandidateHelpLayoutTest extends ScreenHarness {

    private SaveGame save;
    private Club mine;
    private LocalDateTime today;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        today = save.getGameDate();
        if (CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId()).isEmpty()) {
            CandidatePools.afterDay(save, today, Futtoboru.randomOf(application));
        }
    }

    private List<CandidatesScreenTable.Row> rows() {
        List<Candidate> men = CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId());
        assertFalse(men.isEmpty());
        return CandidatesScreenTable.verdicts(application, mine, save, men, today);
    }

    @Test
    void helpAndAdviceBuildAndFitAtEverySize() {
        CandidateHelp.Advice advice = CandidateHelp.advise(rows());
        assertNotNull(advice.stepLine());
        assertFalse(advice.stepLine().isEmpty());
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("candidates help", size);
                assertFits(stage, screen, where);
                assertFalse(text(screen).contains(LanguageModLoader.getValue("candidates_help_what")),
                        where + ": the long help is folded away");
                press(screen.<com.badlogic.gdx.scenes.scene2d.ui.Button>findActor("u8-help")); // QOL2-U8: the "?"
                settle(stage);
                String shown = text(screen);
                assertTrue(shown.contains(LanguageModLoader.getValue("candidates_help_what")), where + ": what is this");
                assertTrue(shown.contains(advice.stepLine()), where + ": next step");
                if (advice.pick() != null) {
                    assertTrue(shown.contains(advice.adviceLine()), where + ": our pick");
                    assertTrue(shown.contains(LanguageModLoader.getValue("candidates_best")), where + ": marker");
                }
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theTopRatedManIsOurPickWhenAnyoneIsRecommended() {
        List<CandidatesScreenTable.Row> rows = rows();
        CandidatesScreenTable.Row pick = CandidateHelp.pick(rows);
        boolean anyRec = rows.stream().anyMatch(r -> (r.v().recommended() || r.favoured()) && r.v().trainer().seen());
        assertEquals(anyRec, pick != null, "a pick exists exactly when a seen man is recommended or favoured");
        if (pick != null) {
            assertTrue(pick.v().recommended() || pick.favoured());
            CandidateHelp.Advice a = CandidateHelp.advise(rows);
            assertTrue(a.adviceLine().contains(pick.c().getPlayer().getPerson().getLastname()));
        }
    }

    @Test
    void everyBundleHasTheHelpKeys() {
        for (String key : List.of("candidates_help_what", "candidates_help_none", "candidates_help_nopick",
                "candidates_help_pick", "candidates_help_picklisted", "candidates_advice", "candidates_best")) {
            assertFalse(LanguageModLoader.getValue(key).isEmpty(), key);
        }
    }
}
