package com.rndmodgames.futtoboru.tables.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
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
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.committee.CommitteeBodies;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.MemberClubs;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ECO-15, headless (a no-op GL and batch), at 1280x720 and 960x540: an Argentine member club's Finances screen shows
 * the socio dues line in the season's income and the members' card (socios, election risk with its why) inside the
 * stage; a board club sees the board's loans and dividend cap; an English club before its board date sees neither.
 */
class MemberClubsLayoutTest extends BaseTest {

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
        club.setClubBalance(new BigDecimal("120"));
        if (club.getCommittee() == null) {
            club.setCommittee(new ClubCommittee());
        }
    }

    @AfterEach
    void noDay() {
        BookMoney.useDay(null);
    }

    @Test
    void anArgentineClubSeesItsDuesAndSocios() {
        club.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        club.setBookCurrency("ars-mn");
        club.getCommittee().setKind(CommitteeBodies.COMISION_DIRECTIVA);
        LocalDate first = LocalDate.of(1894, 10, 1);
        world.game.setGameDate(first.atTime(12, 0));
        assertTrue(MemberClubs.monthly(world.game, club, first), "the month's dues are booked");
        world.game.setGameDate(LocalDateTime.of(1894, 10, 6, 12, 0));
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                assertTrue(text(screen).contains(LanguageModLoader.getValue("eco15_finances_dues")),
                        where + ": the dues line in the season's income");
                Label dues = screen.findActor(FinancesScreenTable.DUES_ROW);
                assertNotNull(dues, where + ": the dues amount");
                assertFalse(dues.getText().toString().isBlank());
                Table card = screen.findActor(FinancesScreenTable.MEMBERS_NAME);
                assertNotNull(card, where + ": the members' card");
                Label socios = card.findActor(FinancesScreenTable.MEMBERS_SOCIOS);
                assertNotNull(socios, where);
                assertTrue(socios.getText().toString().contains(
                        com.rndmodgames.localization.GameFormat.integer(club.getMembership().getSocios())),
                        where + ": the socios counted: " + socios.getText());
                Label risk = card.findActor(FinancesScreenTable.MEMBERS_RISK);
                assertNotNull(risk, where + ": the election risk in words");
                assertNotNull(card.findActor(FinancesScreenTable.MEMBERS_RISK + "-why"), where + ": its why line");
                assertFitsSideways(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aBoardClubSeesItsLoansAndDividendCap() {
        club.setCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));
        club.getCommittee().setKind(CommitteeBodies.BOARD);
        world.game.setGameDate(LocalDateTime.of(1905, 10, 6, 12, 0));
        Stage stage = stage();
        try {
            FinancesScreenTable screen = screen(stage, SIZES[1]);
            Label board = screen.findActor(FinancesScreenTable.MEMBERS_BOARD);
            assertNotNull(board, "the board's money");
            assertTrue(board.getText().toString().contains("5%"), board.getText().toString());
            assertNull(screen.findActor(FinancesScreenTable.DUES_ROW), "no dues for a board club");
            assertFitsSideways(stage, screen, "board");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void anEnglishClubBeforeItsBoardDateSeesNothingNew() {
        club.setCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));
        world.game.setGameDate(LocalDateTime.of(1890, 10, 6, 12, 0));
        Stage stage = stage();
        try {
            FinancesScreenTable screen = screen(stage, SIZES[0]);
            assertNull(screen.findActor(FinancesScreenTable.MEMBERS_NAME), "no card");
            assertNull(screen.findActor(FinancesScreenTable.DUES_ROW), "no dues line");
            assertEquals(-1, text(screen).indexOf(LanguageModLoader.getValue("eco15_finances_dues")));
        } finally {
            stage.dispose();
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
        check(root, stage.getViewport().getWorldWidth(), where);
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
