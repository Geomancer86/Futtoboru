package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.squad.TeamSheetEditor;

/**
 * TRF-06, headless at 1280x720 and 960x540: under a test transfer deadline (17 March, the Football League) the
 * Candidates screen's calendar strip names it, inside the window; the team sheet names a man signed after it with the
 * why line and does not offer him for another place. Before the deadline's event there is no strip and no line.
 */
@Tag("slow")
class TransferDeadlineLayoutTest extends ScreenHarness {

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
        fl.setLeagueClubs(new java.util.ArrayList<>());
        save.getMainAuthority().getLeagues().add(fl);
        if (save.getAllLeagues() == null) {
            save.setAllLeagues(new java.util.ArrayList<>());
        }
        Competition record = new Competition();
        record.setId(save.getIdAllocator().nextId());
        record.setName("Football League");
        record.setDataId(Leagues.FOOTBALL_LEAGUE);
        save.getAllLeagues().add(record);
        for (Club c : ContractManager.uniqueClubs(save)) {
            fl.getLeagueClubs().add(c);
        }
        save.setGameDate(LocalDateTime.of(1889, 3, 25, 9, 0));
    }

    @AfterEach
    void shippedEra() {
        EraTestOverride.clear();
    }

    private Match nextLeagueMatch() {
        Match m = new Match();
        m.setCompetitionId(Leagues.competitionIdOf(save, Leagues.of(save, mine)));
        m.setHomeClubId(mine.getId());
        m.setMatchDateTime(LocalDateTime.of(1889, 3, 30, 15, 0));
        return m;
    }

    private static Label labelWith(Stage stage, String text) {
        for (Label l : collect(stage.getRoot(), Label.class)) {
            if (text.contentEquals(l.getText())) {
                return l;
            }
        }
        return null;
    }

    private static void inWindow(Stage stage, Actor a, String where) {
        float[] b = bounds(a);
        assertTrue(b[0] >= -EPS && b[2] <= stage.getWidth() + EPS, where + ": inside the window " + b[0] + ".." + b[2]);
    }

    @Test
    void theCandidatesStripNamesTheDeadline() {
        EraTestOverride.transferDeadline("03-17", "1888-09-09");
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("deadline strip", size);
                Label strip = screen.findActor(CandidatesScreenTable.DEADLINE_STRIP);
                assertNotNull(strip, where + ": the strip under the filters");
                assertTrue(strip.getText().toString().contains("1889"), where + ": " + strip.getText());
                inWindow(stage, strip, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void noStripBeforeTheEvent() {
        CandidatesScreenTable screen = new CandidatesScreenTable(application);
        screen.setCurrentClub(mine);
        screen.updateDynamicComponents();
        assertNull(screen.findActor(CandidatesScreenTable.DEADLINE_STRIP), "no deadline in 1889 as shipped");
    }

    @Test
    void theTeamSheetNamesTheBarredManWithWhy() {
        EraTestOverride.transferDeadline("03-17", "1888-09-09");
        TeamSheet sheet = TeamSheets.standing(mine);
        Long id = sheet.getPlayerId(0);
        Player barred = TeamSheets.squadById(mine).get(id);
        Registration r = new Registration(id, mine.getId(), 1888, LocalDateTime.of(1889, 3, 20, 10, 0));
        r.setStatus(Registration.APPROVED);
        save.getRegistrations().add(r);
        String why = TransferDeadline.whyLine(barred, LocalDate.of(1889, 3, 17));
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                TeamSheetEditor editor = new TeamSheetEditor();
                editor.setLawsDate(LocalDate.of(1889, 3, 30));
                editor.setGame(save);
                editor.setBenchMatch(nextLeagueMatch());
                editor.show(mine, sheet, true, null);
                place(stage, size, editor);
                String where = where("team sheet", size);
                Label line = labelWith(stage, why);
                assertNotNull(line, where + ": the why line");
                assertNotNull(editor.findActor("trf06-barred-mark"), where + ": the Out mark on his place");
                inWindow(stage, line, where);
                for (SelectBox<?> box : collect(editor, SelectBox.class)) {
                    if (box.getSelectedIndex() >= 0 && !String.valueOf(box.getSelected()).contains(
                            TeamSheets.nameOf(barred))) {
                        for (Object item : box.getItems()) {
                            assertFalse(String.valueOf(item).startsWith(TeamSheets.nameOf(barred) + " ("),
                                    where + ": not offered for another place: " + item);
                        }
                    }
                }
            } finally {
                stage.dispose();
            }
        }
        // a cup tie or no match: no line
        TeamSheetEditor editor = new TeamSheetEditor();
        editor.setGame(save);
        editor.show(mine, sheet, true, null);
        Stage stage = stage();
        try {
            place(stage, WINDOWS[0], editor);
            assertNull(labelWith(stage, why), "no match read: no deadline line");
        } finally {
            stage.dispose();
        }
    }
}
