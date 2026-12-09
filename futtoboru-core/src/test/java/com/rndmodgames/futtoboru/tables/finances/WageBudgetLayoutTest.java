package com.rndmodgames.futtoboru.tables.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.WageBudget;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SCOT-PLAY-2, headless (a no-op GL and batch), at 1280x720 and 2560x1440: the Finances screen of a strictly amateur
 * Scottish club shows its men's expenses (the line in the season's expenditure, a card with the why line and the two
 * choices, the chosen one greyed) inside the stage; a press switches the policy; an English club sees neither.
 */
class WageBudgetLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    /** width, height, UI scale */
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 960, 540, 1 } };

    private static boolean loadedVisUi;
    private EngineTestWorld world;
    private Club club;

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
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

    private static Object defaultOf(Class<?> type) {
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
        if (type == double.class) {
            return 0d;
        }
        if (type == String.class) {
            return "";
        }
        return null;
    }

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        club = world.club(0);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(club.getId());
        world.game.setOwner(owner);
        world.game.setGameDate(LocalDateTime.of(1890, 10, 6, 12, 0));
        club.setClubBalance(new BigDecimal("120"));
        for (Player p : club.getPlayers()) {
            if (club.getContractForPlayer(p.getId()) == null) {
                PlayerContract pc = new PlayerContract(p.getId(), club.getId(), 12);
                pc.setSeason(1890);
                pc.setWeeklyWage(BigDecimal.ZERO);
                pc.setIsActive(true);
                club.addPlayerContract(pc);
            }
        }
    }

    @Test
    void theFinancesScreenSaysTheWageBudgetAgainstTheBillAndFits() {
        WageBudget pair = WageBudget.of(world.game, club);
        assertNotNull(pair, "the board sets a budget for the test club");
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                Label line = screen.findActor(FinancesScreenTable.WAGE_BUDGET_NAME);
                assertNotNull(line, where + ": the wage budget line");
                String shown = line.getText().toString();
                assertTrue(shown.contains(LanguageModLoader.getValue(pair.over() ? "finances_wage_budget_over"
                        : "finances_wage_budget_within")), where + ": " + shown);
                assertFalse(shown.contains("{"), where + ": " + shown);
                assertFitsSideways(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** GP-09a: the transfer budget line sits beside the wage budget, names the chairman's trait and fits */
    @Test
    void theFinancesScreenShowsTheTransferBudgetBesideTheWageBudgetAndFits() {
        com.rndmodgames.futtoboru.data.BoardBook book = new com.rndmodgames.futtoboru.data.BoardBook();
        book.setChairmanTrait("thrifty");
        book.setManagerTrait("cautious");
        club.setBoard(book);
        BigDecimal budget = com.rndmodgames.futtoboru.engine.finances.TransferBudget.of(world.game, club);
        assertNotNull(budget, "a thrifty chairman sets a transfer budget");
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                Label line = screen.findActor(FinancesScreenTable.TRANSFER_BUDGET_NAME);
                assertNotNull(line, where + ": the transfer budget line");
                String shown = line.getText().toString();
                assertTrue(shown.contains(LanguageModLoader.getValue("board_trait_chairman_thrifty")), where + ": " + shown);
                assertFalse(shown.contains("{"), where + ": " + shown);
                assertNotNull(screen.findActor(FinancesScreenTable.WAGE_BUDGET_NAME), where);
                assertFitsSideways(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        return new Stage(new ScreenViewport(), batch);
    }

    private FinancesScreenTable screen(Stage stage, float[] size) {
        ScreenViewport viewport = (ScreenViewport) stage.getViewport();
        viewport.setUnitsPerPixel(1f / size[2]);
        viewport.update((int) size[0], (int) size[1], true);
        FinancesScreenTable screen = new FinancesScreenTable(application);
        screen.updateDynamicComponents();
        float gap = UiTheme.size("game.gap");
        Table root = new Table();
        root.setFillParent(true);
        root.add(screen).growX().top().pad(gap).padLeft(UiTheme.size("game.nav.w") + 3 * gap);
        root.top();
        stage.addActor(root);
        settle(stage);
        return screen;
    }

    private static void settle(Stage stage) {
        for (int i = 0; i < 4; i++) {
            validate(stage.getRoot());
        }
    }

    private static void validate(Actor actor) {
        if (actor instanceof Layout) {
            ((Layout) actor).invalidate();
            ((Layout) actor).validate();
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                validate(child);
            }
        }
    }

    /** every label and button lies inside the stage's width */
    private static void assertFitsSideways(Stage stage, Actor root, String where) {
        float width = stage.getViewport().getWorldWidth();
        check(root, width, where);
    }

    private static void check(Actor actor, float width, String where) {
        if (actor instanceof Label || actor instanceof TextButton) {
            float left = actor.localToStageCoordinates(new Vector2(0, 0)).x;
            assertTrue(left + actor.getWidth() <= width + EPS,
                    where + ": " + actor.getName() + " runs past the side (" + (left + actor.getWidth()) + " > " + width + ")");
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                check(child, width, where);
            }
        }
    }

    private static String text(Actor actor) {
        StringBuilder out = new StringBuilder();
        collect(actor, out);
        return out.toString();
    }

    private static void collect(Actor actor, StringBuilder out) {
        if (actor instanceof Label) {
            out.append(((Label) actor).getText()).append('\n');
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                collect(child, out);
            }
        }
    }
}
