package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * TRF-12, headless at 1280x720 and 960x540: the team sheet refuses a third foreigner for an Italian place in 1965-66
 * (the row's 2 a sheet, placeholder) and shows the why line inside the window, the place left as it was; under the
 * FA's residency rule a German who arrived this summer carries the Out mark and his why line.
 */
@Tag("slow")
class TeamSheetForeignLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 960, 540, 1 } };
    private static final LocalDate MATCH_DAY = LocalDate.of(1965, 10, 2);

    private SaveGame save;
    private Club mine;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        save.setGameDate(MATCH_DAY.minusDays(3).atTime(9, 0));
    }

    private static Country country(String id) {
        Country c = new Country();
        c.setDataId(id);
        return c;
    }

    private Match match(String competition) {
        if (save.getAllLeagues() == null) {
            save.setAllLeagues(new ArrayList<>());
        }
        Competition c = new Competition();
        c.setId(save.getIdAllocator().nextId());
        c.setName(competition);
        c.setDataId(competition);
        save.getAllLeagues().add(c);
        Match m = new Match();
        m.setCompetitionId(c.getId());
        m.setHomeClubId(mine.getId());
        m.setMatchDateTime(MATCH_DAY.atTime(15, 0));
        return m;
    }

    private List<Player> eleven(TeamSheet sheet) {
        List<Player> out = new ArrayList<>();
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            out.add(sheet.getPlayerId(s) != null ? TeamSheets.squadById(mine).get(sheet.getPlayerId(s)) : null);
        }
        return out;
    }

    private Player bench(TeamSheet sheet) {
        for (Player p : TeamSheets.available(mine)) {
            if (!sheet.isSelected(p.getId())) {
                return p;
            }
        }
        throw new AssertionError("no man outside the eleven");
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

    private TeamSheetEditor editor(TeamSheet sheet, Match match) {
        TeamSheetEditor editor = new TeamSheetEditor();
        editor.setLawsDate(MATCH_DAY);
        editor.setGame(save);
        editor.setBenchMatch(match);
        editor.show(mine, sheet, true, null);
        return editor;
    }

    @Test
    void theItalianSheetRefusesAThirdForeignerWithWhy() {
        mine.setCountry(country("italy"));
        for (Player p : mine.getPlayers()) {
            p.getPerson().setCountry(country("italy"));
        }
        TeamSheet sheet = TeamSheets.standing(mine);
        List<Player> men = eleven(sheet);
        men.get(0).getPerson().setCountry(country("brazil"));
        men.get(1).getPerson().setCountry(country("brazil"));
        Player third = bench(sheet);
        third.getPerson().setCountry(country("argentina"));
        Match match = match("serie-a");
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                TeamSheetEditor editor = editor(sheet, match);
                place(stage, size, editor);
                Long before = sheet.getPlayerId(5);
                assertFalse(editor.pick(5, third.getId()), "a third foreigner is refused");
                assertTrue(before.equals(sheet.getPlayerId(5)), "the place is left as it was");
                String why = editor.foreignRefusal();
                assertNotNull(why);
                rebuild(editor); // what the box's change runs after a pick
                place(stage, size, editor);
                String where = where("team sheet quota", size);
                Label line = labelWith(stage, why);
                assertNotNull(line, where + ": the why line: " + why);
                inWindow(stage, line, where);
                assertTrue(editor.pick(0, third.getId()), where + ": in a foreigner's place he may go");
                sheet.setPlayerId(0, men.get(0).getId());
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theEnglishSheetMarksAForeignerWhoseResidenceHasNotRun() {
        TeamSheet sheet = TeamSheets.standing(mine);
        Player german = eleven(sheet).get(0);
        german.getPerson().setCountry(country("west-germany"));
        german.getPerson().setResidentIn(mine.getCountry() != null ? mine.getCountry().getDataId() : "england");
        german.getPerson().setResidentSince(LocalDateTime.of(1965, 7, 1, 0, 0));
        Match match = match("football-league");
        String why = ForeignSheet.whyLine(german, mine, save, match);
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                TeamSheetEditor editor = editor(sheet, match);
                place(stage, size, editor);
                String where = where("team sheet residency", size);
                Label line = labelWith(stage, why);
                assertNotNull(line, where + ": the why line: " + why);
                inWindow(stage, line, where);
                assertNotNull(editor.findActor("trf12-foreign-mark"), where + ": the Out mark on his place");
            } finally {
                stage.dispose();
            }
        }
    }

    /** the editor's own rebuild (what changed() runs), keeping the refusal line */
    private static void rebuild(TeamSheetEditor editor) {
        try {
            java.lang.reflect.Method m = TeamSheetEditor.class.getDeclaredMethod("rebuild");
            m.setAccessible(true);
            m.invoke(editor);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
