package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.TacticBoard;
import com.rndmodgames.futtoboru.ui.TokenActor;

/** TB-01: the tactics board's slots come from the shape data, and it fits every size in 1888 and 1965. */
@Tag("slow") // D111: 42 s, over the 2 s of a per-merge test
class TacticBoardTest extends ScreenHarness {

    private static final float[][] BOARD_SIZES = { { 1280, 720, 1 }, { 1920, 1080, 1.5f }, { 2560, 1440, 2 } };

    private static SaveGame game(LocalDate date) {
        SaveGame game = NewGameFixture.newGame(application);
        TeamSheets.standing(game.getCurrentClub());
        game.setGameDate(date.atTime(8, 0));
        return game;
    }

    @Test
    void slotsComeFromTheShapeData() {
        SaveGame game = game(LocalDate.of(1888, 9, 8));
        Club club = game.getCurrentClub();
        for (TeamShape shape : TeamShape.values()) {
            Shape engine = TacticBoardModel.engineShape(shape);
            TacticBoard.Model model = TacticBoardModel.of(new Tactic("t", null, shape, null), null, club,
                    LocalDate.of(1888, 9, 8));
            assertEquals(TeamShape.SLOTS, model.slots().size(), shape.label());
            for (TacticBoard.Slot s : model.slots()) {
                assertEquals(engine.slot(s.index()).depth(), s.depth(), shape.label() + " depth " + s.index());
                assertEquals(engine.slot(s.index()).lateral(), s.lateral(), shape.label() + " lateral " + s.index());
                assertTrue(!s.place().isBlank(), shape.label() + " place word " + s.index());
            }
        }
    }

    @Test
    void placeWordsFollowTheEra() {
        Tactic old = new Tactic("t", null, TeamShape.TWO_THREE_FIVE, null);
        Tactic modern = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        Club club = game(LocalDate.of(1888, 9, 8)).getCurrentClub();
        String half = TacticBoardModel.of(old, null, club, LocalDate.of(1888, 9, 8)).slots().get(3).place();
        String back = TacticBoardModel.of(modern, null, club, LocalDate.of(1965, 9, 4)).slots().get(1).place();
        assertTrue(half.toLowerCase().contains("half"), half);
        assertTrue(back.toLowerCase().contains("back"), back);
    }

    @Test
    void fitsEverySizeInTheTwoEras(@TempDir Path dir) {
        Object[][] cases = { { LocalDate.of(1888, 9, 8), TeamShape.TWO_THREE_FIVE },
                { LocalDate.of(1965, 9, 4), TeamShape.FOUR_TWO_FOUR } };
        for (Object[] c : cases) {
            LocalDate day = (LocalDate) c[0];
            TeamShape shape = (TeamShape) c[1];
            SaveGame game = game(day);
            Club club = game.getCurrentClub();
            for (float[] size : BOARD_SIZES) {
                Stage stage = stage();
                try {
                    Tactic t = new Tactic("t", null, shape, null);
                    TacticBoard board = new TacticBoard(TacticBoardModel.of(t, TeamSheets.standing(club), club, day));
                    VisTable screen = new VisTable();
                    screen.top().left();
                    screen.add(board).left().top();
                    place(stage, size, screen);
                    String where = where(day.getYear() + " " + shape.label(), size);
                    assertFits(stage, screen, where);
                    List<Actor> discs = new ArrayList<>();
                    for (int i = 0; i < TeamShape.SLOTS; i++) {
                        Actor disc = board.findActor(TacticBoard.DISC + i);
                        assertNotNull(disc, where + " disc " + i);
                        discs.add(disc);
                        assertTrue(disc.getX() >= -EPS && disc.getY() >= -EPS
                                && disc.getRight() <= board.getWidth() + EPS && disc.getTop() <= board.getHeight() + EPS,
                                where + ": disc " + i + " outside the board");
                        TokenActor token = (TokenActor) disc;
                        assertTrue(token.getWidth() > 10f && !token.fitWord().isEmpty(),
                                where + ": fit word of disc " + i + " unreadable");
                        assertTrue(!token.plateText().isEmpty() && token.getWidth() > 10f,
                                where + ": name of disc " + i + " has no room");
                        assertTrue(!token.placeWord().isEmpty(), where + ": place word of disc " + i);
                    }
                    for (int i = 0; i < discs.size(); i++) {
                        for (int j = i + 1; j < discs.size(); j++) {
                            assertTrue(!overlap(discs.get(i), discs.get(j)), where + ": disc " + i + " overlaps " + j);
                        }
                    }
                } finally {
                    stage.dispose();
                }
            }
        }
    }

    @Test
    void theTacticsScreenShowsTheBoardInThePickedShape(@TempDir Path dir) {
        SaveGame game = game(LocalDate.of(1888, 9, 8));
        TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
        sheet.setFilesDir(dir.toFile());
        sheet.show(game, game.getCurrentClub(), null);
        TacticBoard board = sheet.findActor(TacticBoard.NAME);
        assertNotNull(board);
        assertEquals("2-3-5", board.model().shape());
    }

    @Test
    void marksShowCaptainAndTakersAndStayInsideTheDisc() {
        for (LocalDate day : new LocalDate[] { LocalDate.of(1888, 9, 8), LocalDate.of(1965, 9, 4) }) {
            Club club = game(day).getCurrentClub();
            com.rndmodgames.futtoboru.data.TeamSheet sheet = TeamSheets.standing(club);
            Long a = sheet.getPlayerId(1), b = sheet.getPlayerId(2);
            sheet.setCaptainId(a);
            sheet.setPenaltyTakerId(a);
            sheet.setSetPieceTakers(new com.rndmodgames.futtoboru.data.SetPieceTakers(b, a, b, null, null));
            Tactic t = new Tactic("t", null, sheet.getShape(), null);
            TacticBoard.Model model = TacticBoardModel.of(t, sheet, club, day);
            List<String> first = model.slots().get(1).marks().stream().map(TacticBoard.Mark::id).toList();
            boolean kick = day.getYear() > 1900;
            assertEquals(kick ? List.of("captain", "penalty", "freekick") : List.of("captain", "freekick"), first,
                    "marks of the first man " + day);
            assertEquals(List.of("corner", "longthrow"),
                    model.slots().get(2).marks().stream().map(TacticBoard.Mark::id).toList());
            assertTrue(model.slots().get(0).marks().isEmpty() || sheet.getPlayerId(0).equals(a));
            Stage stage = stage();
            try {
                TacticBoard board = new TacticBoard(model);
                VisTable screen = new VisTable();
                screen.top().left();
                screen.add(board).left().top();
                place(stage, new float[] { 960, 540, 1 }, screen);
                for (int i = 1; i <= 2; i++) {
                    Actor disc = board.findActor(TacticBoard.DISC + i);
                    for (TacticBoard.Mark m : model.slots().get(i).marks()) {
                        Actor g = board.findActor(TacticBoard.MARK + i + "-" + m.id());
                        assertNotNull(g, m.id());
                        Vector2 p = g.localToActorCoordinates(disc, new Vector2(0, 0));
                        assertTrue(p.x >= -EPS && p.x + g.getWidth() <= disc.getWidth() + EPS,
                                m.id() + " leaves disc " + i);
                    }
                }
            } finally {
                stage.dispose();
            }
        }
    }

    private static boolean overlap(Actor a, Actor b) {
        Vector2 pa = a.localToStageCoordinates(new Vector2(0, 0));
        Vector2 pb = b.localToStageCoordinates(new Vector2(0, 0));
        Rectangle ra = new Rectangle(pa.x, pa.y, a.getWidth(), a.getHeight());
        Rectangle rb = new Rectangle(pb.x, pb.y, b.getWidth(), b.getHeight());
        float w = Math.min(ra.x + ra.width, rb.x + rb.width) - Math.max(ra.x, rb.x);
        float h = Math.min(ra.y + ra.height, rb.y + rb.height) - Math.max(ra.y, rb.y);
        return w > 1 && h > 1;
    }

    @Test
    void theModelBandsComeFromTheSharedFitCode() {
        LocalDate day = LocalDate.of(1965, 9, 4);
        Club club = game(day).getCurrentClub();
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        com.rndmodgames.futtoboru.data.TeamSheet sheet = TeamSheets.standing(club);
        TacticBoard.Model model = TacticBoardModel.of(t, sheet, club, day);
        assertEquals(club.getPlayers().size(), model.squad().size());
        for (TacticBoard.Man m : model.squad()) {
            com.rndmodgames.futtoboru.data.Player p = club.getPlayers().stream().filter(x -> x.getId().equals(m.id()))
                    .findFirst().orElseThrow();
            for (int i = 0; i < TeamShape.SLOTS; i++) {
                assertEquals(com.rndmodgames.futtoboru.engine.team.SlotFit.band(p.getPosition(),
                        TeamShape.FOUR_TWO_FOUR.slots().get(i)), m.band(i), m.name() + " slot " + i);
            }
        }
        for (TacticBoard.Slot s : model.slots()) {
            assertTrue(s.fit() >= 0 && s.fit() <= 5);
        }
    }

    @Test
    void aPoorlyKnownManShowsAStarRangeAndTheBoardGlowsForAPickedMan(@TempDir Path dir) {
        LocalDate day = LocalDate.of(1965, 9, 4);
        SaveGame game = game(day);
        Club club = game.getCurrentClub();
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        TacticBoard.Model known = TacticBoardModel.of(t, TeamSheets.standing(club), club, day);
        TacticBoard.Model doubtful = TacticBoardModel.of(t, TeamSheets.standing(club), club, day, p -> 6.0);
        boolean sawRange = false;
        for (int i = 0; i < known.squad().size(); i++) {
            int slot = known.squad().get(i).bestSlot();
            assertTrue(known.squad().get(i).rating(slot).exact());
            sawRange |= !doubtful.squad().get(i).rating(slot).exact();
        }
        assertTrue(sawRange, "a poorly scouted man's stars carry a spread");
        for (float[] size : BOARD_SIZES) {
        Stage stage = stage();
        try {
            List<com.rndmodgames.futtoboru.ui.TacticBoardPanel.Man> rows = new ArrayList<>();
            for (TacticBoard.Man m : doubtful.squad()) {
                rows.add(new com.rndmodgames.futtoboru.ui.TacticBoardPanel.Man(m.id(), m.name(),
                        m.placedSlot() >= 0, null));
            }
            com.rndmodgames.futtoboru.ui.TacticBoardPanel.Content content =
                    new com.rndmodgames.futtoboru.ui.TacticBoardPanel.Content(doubtful, rows, true, null);
            com.rndmodgames.futtoboru.ui.TacticBoardPanel panel = new com.rndmodgames.futtoboru.ui.TacticBoardPanel(
                    new com.rndmodgames.futtoboru.ui.TacticBoardPanel.Controller() {
                        public com.rndmodgames.futtoboru.ui.TacticBoardPanel.Content content() { return content; }
                        public String place(long man, int slot) { return "no"; }
                        public String swap(int a, int b) { return "no"; }
                        public String remove(int slot) { return "no"; }
                        public boolean canUndo() { return false; }
                        public String undo() { return ""; }
                        public String lastDone() { return ""; }
                    }, null);
            TacticBoard board = panel.board();
            VisTable screen = new VisTable();
            screen.top().left();
            screen.add(panel).top().left();
            place(stage, size, screen);
            assertFits(stage, screen, where("board and squad list", size));
            for (TacticBoard.Man m : doubtful.squad()) {
                assertNotNull(panel.findActor(com.rndmodgames.futtoboru.ui.TacticBoardPanel.STARS + m.id()),
                        "stars beside every name");
            }
            // the keyboard picks the first man of the squad: the board glows for him
            panel.key(com.badlogic.gdx.Input.Keys.TAB, false);
            panel.key(com.badlogic.gdx.Input.Keys.ENTER, false);
            assertTrue(panel.holding());
            for (int i = 0; i < TeamShape.SLOTS; i++) {
                assertEquals(doubtful.squad().get(0).band(i), board.bandAt(i));
                assertTrue(!board.token(i).fitWord().isEmpty(), "band word shown with the glow");
            }
            panel.key(com.badlogic.gdx.Input.Keys.ESCAPE, false);
            panel.key(com.badlogic.gdx.Input.Keys.TAB, false);
            board.focus(null);
            assertEquals(doubtful.slots().get(0).fit(), board.bandAt(0));
        } finally {
            stage.dispose();
        }
        }
    }
}
