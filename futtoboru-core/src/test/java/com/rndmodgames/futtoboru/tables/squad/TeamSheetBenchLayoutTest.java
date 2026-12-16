package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SUB-02, headless: the Squad screen's team sheet shows bench slots only when the era names substitutes (none in 1888;
 * a test-only era override shows them), the slots sit inside the window at 1280x720, the default pick fills them,
 * choosing a man names him, and under the keeper-only rule only keepers are offered.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class TeamSheetBenchLayoutTest extends BaseTest {

    private static boolean loadedVisUi;

    private static Object dflt(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == float.class) {
            return 0f;
        }
        if (type == long.class) {
            return 0L;
        }
        return null;
    }

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void dropGl() {
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        Gdx.gl = null;
        Gdx.gl20 = null;
    }

    @AfterEach
    void shippedEra() {
        EraTestOverride.clear();
    }

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(1280, 720, true);
        return stage;
    }

    private static void validate(Actor a) {
        if (a instanceof Layout) {
            ((Layout) a).validate();
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                validate(c);
            }
        }
    }

    private static void inWindow(Actor box) {
        TeamSheetHost.reveal(box);
        Actor at = box;
        float x = 0;
        float y = 0;
        while (at != null && at.getParent() != null) {
            x += at.getX();
            y += at.getY();
            at = at.getParent();
        }
        assertTrue(x >= 0 && x + box.getWidth() <= 1280 + 0.5f && y >= -0.5f && y + box.getHeight() <= 720.5f,
                "inside the window: " + x + "," + y);
    }

    private static Long idOf(Object item) {
        return ((BenchSlots.Choice) item).id();
    }

    @Test
    void aEuropeanTieSaysItsCompetitionAllowsNoSubstitute() {
        // CONT-12: the next match is a 1965-66 European Cup tie: no bench slots, the competition's why in their place
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        com.rndmodgames.futtoboru.data.Competition cup = new com.rndmodgames.futtoboru.data.Competition();
        cup.setId(990_001L);
        cup.setDataId("european-cup");
        cup.setName("European Champion Clubs' Cup");
        cup.setCompetitionType(com.rndmodgames.futtoboru.data.Competition.COMPETITION_CUP);
        cup.setKind(com.rndmodgames.futtoboru.data.CompetitionKind.CONTINENTAL);
        game.getAllCups().add(cup);
        Stage stage = stage();
        try {
            TeamSheetEditor editor = new TeamSheetEditor();
            TeamSheetHost.host(stage, editor);
            editor.setLawsDate(LocalDate.of(1965, 10, 20));
            editor.setGame(game);
            com.rndmodgames.futtoboru.data.Match tie = new com.rndmodgames.futtoboru.data.Match();
            tie.setCompetitionId(cup.getId());
            tie.setMatchDateTime(java.time.LocalDateTime.of(1965, 10, 20, 19, 30));
            editor.setBenchMatch(tie);
            editor.show(club, sheet, true, null);
            validate(stage.getRoot());
            assertEquals(0, editor.benchSize(), "no substitute in the tie");
            assertNull(stage.getRoot().findActor(BenchSlots.TABLE_NAME));
            com.kotcrab.vis.ui.widget.VisLabel why = stage.getRoot().findActor(TeamSheetEditor.BENCH_RULE_NAME);
            assertNotNull(why, "the competition's why where the bench would be");
            assertTrue(String.valueOf(why.getText()).contains("European Champion Clubs' Cup"), "" + why.getText());
            inWindow(why);
        } finally {
            game.getAllCups().remove(cup);
            stage.dispose();
        }
    }

    @Test
    void benchSlotsShowOnlyWhenTheEraNamesSubstitutes() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        Stage stage = stage();
        try {
            TeamSheetEditor editor = new TeamSheetEditor();
            TeamSheetHost.host(stage, editor);
            editor.setLawsDate(LocalDate.of(1888, 12, 8));
            editor.setGame(game);
            com.rndmodgames.futtoboru.data.Match next = new com.rndmodgames.futtoboru.data.Match();
            next.setMatchDateTime(java.time.LocalDateTime.of(1888, 12, 8, 15, 0));
            editor.setBenchMatch(next); // the club's next match, as the Squad screen passes it

            editor.show(club, sheet, true, null);
            validate(stage.getRoot());
            assertEquals(0, editor.benchSize());
            assertNull(stage.getRoot().findActor(BenchSlots.TABLE_NAME), "no bench in 1888");
            assertEquals(0, sheet.benchCount());

            EraTestOverride.substitutes(2, "INJURY", "1888-09-09");
            editor.show(club, sheet, true, null);
            validate(stage.getRoot());
            assertEquals(2, editor.benchSize());
            assertNotNull(stage.getRoot().findActor(BenchSlots.TABLE_NAME), "the bench under the override");
            assertEquals(2, sheet.benchCount(), "the default pick fills both slots");
            VisSelectBox<?> second = stage.getRoot().findActor(BenchSlots.BOX_NAME + 1);
            assertNotNull(second, "slot 2 is a picker on our own sheet");
            inWindow(second);

            // choosing a man for slot 2 names him there
            @SuppressWarnings("unchecked")
            VisSelectBox<Object> b = (VisSelectBox<Object>) second;
            Object other = null;
            for (Object item : b.getItems()) {
                if (!sheet.isOnBench(idOf(item))) {
                    other = item;
                }
            }
            assertNotNull(other, "a reserve not yet named");
            b.setSelected(other);
            assertEquals(idOf(other), sheet.getBench().get(1));
            awaitHeadlessCreate();

            // keeper-only: only keepers are offered
            EraTestOverride.substitutes(1, "GOALKEEPER_INJURY", "1888-09-09");
            editor.show(club, sheet, true, null);
            validate(stage.getRoot());
            Actor slot = stage.getRoot().findActor(BenchSlots.BOX_NAME + 0);
            assertNotNull(slot);
            if (slot instanceof VisSelectBox) {
                for (Object item : ((VisSelectBox<?>) slot).getItems()) {
                    Player p = TeamSheets.squadById(club).get(idOf(item));
                    assertEquals(Position.GOALKEEPER, p.getPosition(), "a keeper only: " + item);
                }
            }
            for (Long id : sheet.getBench()) {
                assertEquals(Position.GOALKEEPER, TeamSheets.squadById(club).get(id).getPosition());
            }

            // a read-only sheet names its men in labels
            editor.show(club, sheet, false, null);
            validate(stage.getRoot());
            assertTrue(!(stage.getRoot().findActor(BenchSlots.BOX_NAME + 0) instanceof VisSelectBox));
        } finally {
            stage.dispose();
        }
    }
}
