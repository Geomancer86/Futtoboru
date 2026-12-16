package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.TacticBoard;
import com.rndmodgames.futtoboru.ui.TokenActor;

/** TB-R2: the tokens carry the club's shirt, the plate reads "E. Marsland", states and drags show, and a swap slides. */
@Tag("slow") // D111: 18 s, over the 2 s of a per-merge test
class TacticBoardTokenTest extends ScreenHarness {

    private static final float[] SIZE = { 1280, 720, 1 };

    private static TacticBoard.Model model(LocalDate day) {
        SaveGame game = NewGameFixture.newGame(application);
        TeamSheets.standing(game.getCurrentClub());
        game.setGameDate(day.atTime(8, 0));
        Club club = game.getCurrentClub();
        return TacticBoardModel.of(new Tactic("t", null, TeamShape.TWO_THREE_FIVE, null), TeamSheets.standing(club), club, day);
    }

    private static TacticBoard board(Stage stage, TacticBoard.Model model) {
        TacticBoard board = new TacticBoard(model);
        VisTable screen = new VisTable();
        screen.top().left();
        screen.add(board).left().top();
        place(stage, SIZE, screen);
        return board;
    }

    @Test
    void theModelCarriesTheShirtAndTheInitialPlates() {
        TacticBoard.Model m = model(LocalDate.of(1888, 9, 8));
        assertNotNull(m.shirt(), "the club's shirt colour from the kit data");
        boolean initial = false;
        for (TacticBoard.Slot s : m.slots()) {
            assertTrue(s.man().matches("(\\p{L}\\. )?\\S.*"), s.man());
            initial |= s.man().matches("\\p{L}\\. .+");
        }
        assertTrue(initial, "men with a first name read as initial and surname");
    }

    @Test
    void aTokenIsTintedInTheShirtAndFadedOnChalk() {
        Stage stage = stage();
        try {
            TacticBoard.Model m = model(LocalDate.of(1965, 9, 4));
            TacticBoard board = board(stage, m);
            board.setSkin(com.rndmodgames.futtoboru.ui.TacticBoardSkins.shipped().byId("magnetic"));
            assertEquals(m.shirt().toIntBits(), board.look().shirt().toIntBits(), "the kit colour as it is");
            board.setSkin(com.rndmodgames.futtoboru.ui.TacticBoardSkins.shipped().byId("chalkboard"));
            assertFalse(m.shirt().toIntBits() == board.look().shirt().toIntBits(), "chalk fades the shirt into the slate");
            assertEquals(board.look().shirt().toIntBits(), board.token(0).look().shirt().toIntBits());
        } finally {
            stage.dispose();
        }
    }

    @Test
    void theKeyboardPlaceIsLiftedAndTheHeldManHasItsOwnState() {
        Stage stage = stage();
        try {
            TacticBoard board = board(stage, model(LocalDate.of(1888, 9, 8)));
            board.mark(3, 5);
            assertTrue(board.token(3).selected() && !board.token(3).held());
            assertTrue(board.token(5).held() && !board.token(5).selected());
            assertFalse(board.token(0).selected() || board.token(0).held());
            board.mark(-1, -1);
            assertFalse(board.token(3).selected() || board.token(5).held());
        } finally {
            stage.dispose();
        }
    }

    @Test
    void aGhostIsABiggerCopyWithATag() {
        Stage stage = stage();
        try {
            TacticBoard board = board(stage, model(LocalDate.of(1888, 9, 8)));
            TokenActor t = board.token(4);
            TokenActor g = t.ghost();
            assertTrue(g.isGhost() && g.getWidth() > t.getWidth() && g.diameter() >= t.diameter());
            assertEquals(t.plateText(), g.plateText());
            assertEquals(t.placeWord(), g.placeWord());
            g.setTag("Swap with E. Marsland: Fair");
            assertEquals("Swap with E. Marsland: Fair", g.tag());
            t.setTag("no ghost, no tag");
            assertEquals("", t.tag());
            t.setDropHint(true);
            assertTrue(t.dropHint());
        } finally {
            stage.dispose();
        }
    }

    @Test
    void aSwapSlidesTheTwoTokensAboutFifteenHundredthsOfASecond() {
        Stage stage = stage();
        try {
            TacticBoard.Model before = model(LocalDate.of(1888, 9, 8));
            TacticBoard first = board(stage, before);
            int a = 2, b = 3;
            float ax = first.token(a).getX(), ay = first.token(a).getY(), bx = first.token(b).getX(),
                    by = first.token(b).getY();
            assertTrue(Math.abs(ax - bx) > 1f || Math.abs(ay - by) > 1f, "two places apart");
            java.util.List<TacticBoard.Slot> swapped = new java.util.ArrayList<>(before.slots());
            TacticBoard.Slot sa = swapped.get(a), sb = swapped.get(b);
            swapped.set(a, new TacticBoard.Slot(a, sa.depth(), sa.lateral(), sa.place(), sb.man(), sb.role(), sb.manId(),
                    sb.fit(), sb.marks()));
            swapped.set(b, new TacticBoard.Slot(b, sb.depth(), sb.lateral(), sb.place(), sa.man(), sa.role(), sa.manId(),
                    sa.fit(), sa.marks()));
            TacticBoard second = new TacticBoard(new TacticBoard.Model(before.shape(), swapped, before.squad(),
                    List.of(), before.shirt()));
            second.slideFrom(first); // before the first layout
            stage.getRoot().clearChildren();
            VisTable screen = new VisTable();
            screen.top().left();
            screen.add(second).left().top();
            place(stage, SIZE, screen);
            // the man now in b stood in a: he starts there; the man now in a starts in b
            assertEquals(ax, second.token(b).getX(), 0.6f);
            assertEquals(ay, second.token(b).getY(), 0.6f);
            assertEquals(bx, second.token(a).getX(), 0.6f);
            assertEquals(0.15f, TacticBoard.SWAP_SECONDS, 0f);
            second.act(0.01f);
            assertTrue(second.token(b).getActions().size > 0, "he is sliding");
            second.act(1f);
            assertEquals(0, second.token(b).getActions().size);
            second.validate();
            assertEquals(ax, second.token(a).getX(), 0.6f, "the places stay where the shape puts them");
            assertEquals(ay, second.token(a).getY(), 0.6f);
            assertEquals(bx, second.token(b).getX(), 0.6f);
            assertEquals(by, second.token(b).getY(), 0.6f);
        } finally {
            stage.dispose();
        }
    }
}
