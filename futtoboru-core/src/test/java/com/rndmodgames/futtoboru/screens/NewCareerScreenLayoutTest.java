package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.components.DateOfBirthSelectBox;
import com.rndmodgames.components.FlowGrid;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;

/**
 * PT1-01 / PT1-02, headless (no window, no GL: a no-op GL and batch stand in): the New career screen at 1280x720 and
 * 1920x1080 (and the 960x540 a 1920x1080 window gives at 2x) with the longest country and town names of the data.
 * Nothing scrolls sideways, the root's children and the "Your career" panel stay inside the stage, and the form's
 * select boxes stay left of the panel.
 */
@Tag("slow")
class NewCareerScreenLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final int[][] SIZES = { { 1280, 720 }, { 1920, 1080 }, { 960, 540 }, { 2560, 1440 } };

    private static boolean loadedVisUi;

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

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        return new Stage(new ScreenViewport(), batch);
    }

    @Test
    void longNamesNeverScrollSideways() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            List<Country> countries = application.getSession().database().getCountries();
            NewCareerBuilder builder = new NewCareerBuilder(application);
            Country longestCountry = null;
            Country longestTownCountry = null;
            String longestTown = "";
            Country argentina = null;
            for (Country country : countries) {
                if (longestCountry == null
                        || country.getCommonName().length() > longestCountry.getCommonName().length()) {
                    longestCountry = country;
                }
                for (String town : builder.towns(country)) {
                    if (town.length() > longestTown.length()) {
                        longestTown = town;
                        longestTownCountry = country;
                    }
                }
                if ("Argentina".equals(country.getCommonName())) {
                    argentina = country;
                }
            }
            assertNotNull(longestCountry);

            List<Runnable> picks = new ArrayList<>();
            final Country c1 = longestCountry;
            picks.add(() -> screen.placeOfBirth().selectCountry(c1));
            if (longestTownCountry != null) {
                final Country c2 = longestTownCountry;
                final String town = longestTown;
                picks.add(() -> {
                    screen.placeOfBirth().selectCountry(c2);
                    assertTrue(screen.placeOfBirth().selectPlace(town));
                });
            }
            if (argentina != null) {
                final Country c3 = argentina;
                picks.add(() -> {
                    screen.placeOfBirth().selectCountry(c3);
                    screen.placeOfBirth().selectPlace("Córdoba");
                });
            }

            for (int[] size : SIZES) {
                for (Runnable pick : picks) {
                    screen.buildStepNow(NewCareerScreen.MANAGER, true);
                    pick.run();
                    String where = size[0] + "x" + size[1] + " " + screen.placeOfBirth().getSelectedCountry() + " / "
                            + screen.placeOfBirth().getSelectedState();
                    assertFits(screen.stage(), size, where, true);
                }
                for (int step = 0; step < NewCareerScreen.STEPS; step++) {
                    screen.buildStepNow(step, step == NewCareerScreen.MANAGER);
                    String where = size[0] + "x" + size[1] + " step " + step;
                    assertFits(screen.stage(), size, where, false);
                    if (step != NewCareerScreen.MANAGER) {
                        assertCardsInsideStep(screen.stage(), where);
                    }
                }
            }
        } finally {
            screen.dispose();
        }
    }

    /** HON-c: the season details and every pickable country card carry the honesty card (word, stars, shares) and fit */
    @Test
    void honestyCardsShowHowMuchIsHistoryAndFit() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                screen.stage().getViewport().update(size[0], size[1], true);
                for (int pick : new int[] { 0, 6, 12 }) { // the first season, an Argentine one, a 1965 one
                    screen.pickSeasonAt(pick);
                    screen.buildStepNow(0, false);
                    String where = size[0] + "x" + size[1] + " season " + pick;
                    assertFits(screen.stage(), size, where, false);
                    Group details = screen.stage().getRoot().findActor("season-details");
                    Group card = details.findActor("honesty-card");
                    assertNotNull(card, where + ": honesty card");
                    com.badlogic.gdx.scenes.scene2d.ui.Label men = card.findActor("honesty-men");
                    assertNotNull(men, where);
                    assertTrue(men.getText().toString().contains("from the record"), men.getText().toString());
                    assertTrue(card.getWidth() > 0f && card.getHeight() > 0f, where);
                    screen.buildStepNow(NewCareerScreen.WORLD, false);
                    where = size[0] + "x" + size[1] + " world step " + pick;
                    assertFits(screen.stage(), size, where, false);
                    assertCardsInsideStep(screen.stage(), where);
                    Group grid = screen.stage().getRoot().findActor("card-grid");
                    int shown = 0;
                    for (Actor c : grid.getChildren()) {
                        Actor h = ((Group) c).findActor("honesty-word");
                        if (h != null) {
                            shown++;
                            assertTrue(h.getWidth() > 0f && h.getHeight() > 0f, where);
                        }
                    }
                    assertTrue(shown > 0, where + ": a country card carries the honesty card");
                }
            }
            screen.pickSeasonAt(0);
        } finally {
            screen.dispose();
        }
    }

    /** CAREER-07 (D46): the manager step's background pick shows words and stars for each choice and still fits */
    @Test
    void backgroundPickShowsWordsAndStarsAndFits() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            screen.buildStepNow(NewCareerScreen.MANAGER, true);
            assertEquals(0, screen.backgroundBox().getSelectedIndex(), "clerk is the default");
            for (int[] size : SIZES) {
                screen.buildStepNow(NewCareerScreen.MANAGER, true);
                assertEquals(5, screen.backgroundBox().getItems().size);
                for (int i = 0; i < 5; i++) {
                    screen.backgroundBox().setSelectedIndex(i);
                    String text = screen.backgroundInfo().getText().toString();
                    String where = size[0] + "x" + size[1] + " background " + i;
                    assertTrue(text.contains("stars)"), where + ": " + text);
                    assertTrue(text.contains("\n"), where);
                    assertFits(screen.stage(), size, where, true);
                }
            }
        } finally {
            screen.dispose();
        }
    }

    /** ALL-01f2 (D46): the club step tags the clubs the Alliance will ask, with a why line, and the cards still fit */
    @Test
    void combinationClubsCarryATagAndAWhyLine() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            com.rndmodgames.futtoboru.engine.season.FoundingRule rule = com.rndmodgames.futtoboru.engine.season.FoundingRule
                    .alliance(com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData());
            assertNotNull(rule);
            for (int[] size : SIZES) {
                screen.buildStepNow(NewCareerScreen.START, false);
                String where = size[0] + "x" + size[1] + " club step";
                assertFits(screen.stage(), size, where, false);
                assertCardsInsideStep(screen.stage(), where);
                Group grid = screen.stage().getRoot().findActor("card-grid");
                LocalDate start = screen.choices().season().getStartDate().toLocalDate();
                int tagged = 0;
                for (Actor card : grid.getChildren()) {
                    String id = card.getName() != null && card.getName().startsWith("club:")
                            ? card.getName().substring(5) : null;
                    if (id == null) {
                        continue;
                    }
                    boolean expected = start.isBefore(rule.from()) && rule.invitations().contains(id);
                    Actor tag = ((Group) card).findActor("combination-tag");
                    assertEquals(expected, tag != null, where + ": tag of " + id);
                    assertEquals(expected, ((Group) card).findActor("combination-why") != null,
                            where + ": why of " + id);
                    if (tag != null) {
                        tagged++;
                        assertTrue(card.getWidth() > 0f && card.getHeight() > 0f, where + ": " + id);
                    }
                }
                if (start.isBefore(rule.from())) {
                    assertTrue(tagged > 0, where + ": no Combination club in the 1888 world");
                }
            }
        } finally {
            screen.dispose();
        }
    }

    /**
     * START-89: the season step offers 1888-89 and 1889-90 (two cards that fit at 1280x720 and 2560x1440); picking
     * 1889-90 builds its world, so the club step lists that season's clubs (Preston first among them) and still fits.
     */
    @Test
    void seasonStepOffers1889AndItsClubsFit() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            List<String> ids = new ArrayList<>();
            for (NewCareerBuilder.SeasonOption o : screen.seasonOptions()) {
                ids.add(o.season().getDataId());
            }
            assertEquals(List.of("1888-89", "1889-90", "1890", "1890-91", "1891", "1892-93", "1893", "1893-94", "1898-99", "1905-06", "1919-20", "1925-26", "1965", "1965-66", "1967"), ids); // ARG-PLAY-8; PACK-92, PACK-98, PACK-05, PACK-19, PACK-25, START65-UNHIDE, PACK-AR93
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 }, { 2560, 1440 } }) { // START65-UNHIDE: 960x540 too
                screen.stage().getViewport().update(size[0], size[1], true);
                screen.buildStepNow(0, false);
                String where = size[0] + "x" + size[1] + " season step";
                assertFits(screen.stage(), size, where, false);
                assertCardsInsideStep(screen.stage(), where);
                Group grid = screen.stage().getRoot().findActor("card-grid");
                assertEquals(12, grid.getChildren().size, where + ": a card per start year"); // ARG67-08: Argentina 1967 listed // FIX-SEASON-YEARS // ARG-PLAY-8: Argentina 1890; ARG65-09: Argentina 1965 listed; START65-UNHIDE: 1965-66 listed // SCOT-PLAY-1 // PACK-98, PACK-05, PACK-19, PACK-25, PACK-AR93, ARG-PLAY-7
                // ARG-PLAY-5: the Argentine card reads as Buenos Aires in the 1890s (the AAFL, British clubs, amateur)
                screen.pickSeasonAt(6);
                screen.buildStepNow(0, false);
                String line = descriptionOf(screen);
                assertEquals(com.rndmodgames.localization.LanguageModLoader.getValue("newcareer_season_desc_1893"), line, where);
                assertTrue(line.contains("Argentine Association Football League") && line.contains("amateur"), where + ": " + line);
                // ARG-PLAY-8: the pre-league card reads as Buenos Aires before any league
                screen.pickSeasonAt(2);
                screen.buildStepNow(0, false);
                assertEquals(com.rndmodgames.localization.LanguageModLoader.getValue("newcareer_season_desc_1890"),
                        descriptionOf(screen), where);
                screen.pickSeasonAt(0);
                screen.buildStepNow(0, false);
                assertEquals(screen.seasonOptions().get(0).description(), descriptionOf(screen),
                        where + ": England's cards keep their data line");
            }
            screen.pickSeasonAt(1);
            assertEquals("1889-90", screen.choices().season().getDataId());
            assertEquals("1889-90", com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getStartSeason());
            assertNotNull(screen.choices().season().getSeasonScripts(), "the picked season is the built one");
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                screen.buildStepNow(NewCareerScreen.START, false);
                String where = size[0] + "x" + size[1] + " club step 1889-90";
                assertFits(screen.stage(), size, where, false);
                assertCardsInsideStep(screen.stage(), where);
                Group grid = screen.stage().getRoot().findActor("card-grid");
                assertNotNull(grid.findActor("club:preston-north-end"), where + ": Preston can be picked");
            }
            screen.pickSeasonAt(5); // PACK-92: 1892-93, two divisions of clubs on the club step (SCOT-PLAY-1: 1890-91 first)
            assertEquals("1892-93", com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getStartSeason());
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                screen.stage().getViewport().update(size[0], size[1], true);
                screen.buildStepNow(NewCareerScreen.START, false);
                String where = size[0] + "x" + size[1] + " club step 1892-93";
                assertFits(screen.stage(), size, where, false);
                assertCardsInsideStep(screen.stage(), where);
                Group grid = screen.stage().getRoot().findActor("card-grid");
                assertNotNull(grid.findActor("club:sunderland"), where + ": Sunderland can be picked");
            }
            screen.pickSeasonAt(8); // PACK-98: 1898-99, two divisions of eighteen on the club step
            assertEquals("1898-99", com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getStartSeason());
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                screen.stage().getViewport().update(size[0], size[1], true);
                screen.buildStepNow(NewCareerScreen.START, false);
                String where = size[0] + "x" + size[1] + " club step 1898-99";
                assertFits(screen.stage(), size, where, false);
                assertCardsInsideStep(screen.stage(), where);
                Group grid = screen.stage().getRoot().findActor("card-grid");
                // the season's own country is the starting one (not Austria, whose Vienna clubs load first)
                assertNotNull(grid.findActor("club:sheffield-united"), where + ": Sheffield United can be picked");
            }
            screen.pickSeasonAt(9); // PACK-05: 1905-06, two divisions of twenty on the club step
            assertEquals("1905-06", com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getStartSeason());
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                screen.stage().getViewport().update(size[0], size[1], true);
                screen.buildStepNow(NewCareerScreen.START, false);
                String where = size[0] + "x" + size[1] + " club step 1905-06";
                assertFits(screen.stage(), size, where, false);
                assertCardsInsideStep(screen.stage(), where);
                Group grid = screen.stage().getRoot().findActor("card-grid");
                assertNotNull(grid.findActor("club:chelsea"), where + ": Chelsea (elected 1905) can be picked");
            }
            screen.pickSeasonAt(10); // PACK-19: 1919-20, two divisions of twenty-two on the club step
            assertEquals("1919-20", com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getStartSeason());
            assertEquals("england", screen.choices().startingCountry().getDataId(), "the season's own country starts");
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                screen.stage().getViewport().update(size[0], size[1], true);
                screen.buildStepNow(NewCareerScreen.START, false);
                String where = size[0] + "x" + size[1] + " club step 1919-20";
                assertFits(screen.stage(), size, where, false);
                assertCardsInsideStep(screen.stage(), where);
                Group grid = screen.stage().getRoot().findActor("card-grid");
                assertNotNull(grid.findActor("club:huddersfield-town"), where + ": Huddersfield Town (new in 1919) can be picked");
            }
            screen.pickSeasonAt(11); // PACK-25: 1925-26, four divisions (two Third sections) on the club step
            assertEquals("1925-26", com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getStartSeason());
            assertEquals("england", screen.choices().startingCountry().getDataId(), "the season's own country starts");
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                screen.stage().getViewport().update(size[0], size[1], true);
                screen.buildStepNow(NewCareerScreen.START, false);
                String where = size[0] + "x" + size[1] + " club step 1925-26";
                assertFits(screen.stage(), size, where, false);
                assertCardsInsideStep(screen.stage(), where);
                Group grid = screen.stage().getRoot().findActor("card-grid");
                assertNotNull(grid.findActor("club:charlton-athletic"), where + ": Charlton Athletic (Third South) can be picked");
            }
            screen.pickSeasonAt(6); // PACK-AR93 (START65-UNHIDE: 1965-66 is card 9): Argentina 1893, a calendar-year season, its five clubs on the club step
            assertEquals("1893", com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getStartSeason());
            assertEquals("argentina", screen.choices().startingCountry().getDataId(), "the season's own country starts");
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                screen.stage().getViewport().update(size[0], size[1], true);
                screen.buildStepNow(NewCareerScreen.START, false);
                String where = size[0] + "x" + size[1] + " club step 1893";
                assertFits(screen.stage(), size, where, false);
                assertCardsInsideStep(screen.stage(), where);
                Group grid = screen.stage().getRoot().findActor("card-grid");
                for (String club : List.of("lomas-athletic", "flores-athletic", "quilmes-club",
                        "buenos-aires-english-high-school", "buenos-aires-and-rosario-railway")) {
                    assertNotNull(grid.findActor("club:" + club), where + ": " + club + " can be picked");
                }
            }
            screen.pickSeasonAt(0); // the next test meets the default world again
            assertEquals("1888-89", com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getStartSeason());
        } finally {
            screen.dispose();
        }
    }

    /**
     * CARRY-89b: the 1889-90 card carries "Fresh start", "Carry on my 1888-89 career" and the why line inside the card;
     * the save picker (one 1888-89 save, then none) fits at 1280x720 and 2560x1440 with its rows inside the window.
     */
    @Test
    void carryOnChoiceAndSavePickerFit() throws java.io.IOException {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        java.io.File previous = com.rndmodgames.futtoboru.system.SaveLoadSystem.getGameFolder();
        java.io.File folder = java.nio.file.Files.createTempDirectory("futtoboru-carry-layout").toFile();
        try {
            int index = 1; // PACK-92: 1892-93 and 1893-94 follow on the season step
            assertEquals("1889-90", screen.seasonOptions().get(index).season().getDataId());
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                screen.stage().getViewport().update(size[0], size[1], true);
                screen.pickSeasonAt(index);
                screen.buildStepNow(0, false);
                String where = size[0] + "x" + size[1] + " season step";
                assertFits(screen.stage(), size, where, false);
                assertCardsInsideStep(screen.stage(), where);
                Group card = screen.stage().getRoot().findActor("season-details"); // FIX-SEASON-YEARS: the picked row's details
                for (String name : new String[] { "carry-fresh", "carry-on", "carry-why" }) {
                    Actor a = card.findActor(name);
                    assertNotNull(a, where + ": " + name);
                    assertTrue(a.getWidth() > 0f && a.getHeight() > 0f, where + ": " + name + " laid out");
                    assertTrue(left(a) >= left(card) - EPS && left(a) + a.getWidth() <= left(card) + card.getWidth() + EPS,
                            where + ": " + name + " inside its card");
                    float bottom = a.localToStageCoordinates(new Vector2(0, 0)).y;
                    float cardBottom = card.localToStageCoordinates(new Vector2(0, 0)).y;
                    assertTrue(bottom >= cardBottom - EPS, where + ": " + name + " below its card");
                }
                com.badlogic.gdx.scenes.scene2d.ui.Label why = card.findActor("carry-why");
                assertTrue(why.getText().toString().contains("1888-89") && why.getText().toString().contains("1889-90"),
                        why.getText().toString());
            }

            com.rndmodgames.futtoboru.system.SaveLoadSystem.setGameFolder(folder);
            java.io.File saves = com.rndmodgames.futtoboru.system.SaveLoadSystem.getSavesFolder();
            assertTrue(saves.mkdirs());
            for (boolean withSave : new boolean[] { true, false }) {
                java.io.File file = new java.io.File(saves, "autumn.json");
                if (withSave) {
                    try (java.io.InputStream raw = getClass().getClassLoader()
                            .getResourceAsStream("saves/v0.6.1_1888-89_autumn.json.gz");
                            java.io.InputStream in = new java.util.zip.GZIPInputStream(raw)) {
                        java.nio.file.Files.write(file.toPath(), in.readAllBytes());
                    }
                } else {
                    assertTrue(file.delete());
                }
                CarryOverSavePicker picker = screen.carryOnPicker(index, stage());
                try {
                    assertEquals(withSave ? 1 : 0, picker.saves().size());
                    for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                        String where = size[0] + "x" + size[1] + " picker " + (withSave ? "one save" : "empty");
                        assertPickerFits(picker.stage(), size, where);
                        Actor row = picker.stage().getRoot().findActor("carry-save-0");
                        assertEquals(withSave, row != null, where + ": the save's row");
                        assertEquals(!withSave, picker.stage().getRoot().findActor("carry-empty") != null,
                                where + ": the empty line");
                        assertNotNull(picker.stage().getRoot().findActor("carry-go"), where);
                        assertNotNull(picker.stage().getRoot().findActor("carry-back"), where);
                    }
                } finally {
                    picker.dispose();
                }
            }
        } finally {
            com.rndmodgames.futtoboru.system.SaveLoadSystem.setGameFolder(previous);
            for (java.io.File f : java.util.Objects.requireNonNull(folder.listFiles())) {
                for (java.io.File g : java.util.Objects.requireNonNull(f.listFiles())) {
                    g.delete();
                }
                f.delete();
            }
            folder.delete();
            screen.dispose();
        }
    }

    /** the picker at this size: nothing scrolls sideways, every actor of the root inside the window */
    private static void assertPickerFits(Stage stage, int[] size, String where) {
        stage.getViewport().update(size[0], size[1], true);
        for (int i = 0; i < 6; i++) {
            validate(stage.getRoot());
        }
        ScrollPane overflow = null;
        for (Actor child : stage.getRoot().getChildren()) {
            if (child instanceof ScrollPane) {
                overflow = (ScrollPane) child;
            }
        }
        assertNotNull(overflow, where);
        assertEquals(0f, overflow.getMaxX(), EPS, where + ": the screen scrolls sideways");
        List<Actor> all = new ArrayList<>();
        collectAll(overflow.getActor(), all);
        for (Actor a : all) {
            if (a.isVisible() && a.getWidth() > 0f) {
                assertTrue(left(a) >= -EPS && left(a) + a.getWidth() <= size[0] + EPS,
                        where + ": " + a + " " + left(a) + ".." + (left(a) + a.getWidth()));
            }
        }
    }

    private static void collectAll(Actor actor, List<Actor> out) {
        out.add(actor);
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                collectAll(child, out);
            }
        }
    }

    /** DESK-PRESET: the Your start step carries the desk dial (Secretary's desk first) and its why line, fitting */
    @Test
    void deskPresetDialFitsAndFollowsThePick() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            assertEquals(com.rndmodgames.futtoboru.engine.inbox.DeskPreset.SECRETARY, screen.choices().deskPreset());
            // POL-18: untouched, the dial shows the preset of the start rung; a pick wins
            com.rndmodgames.futtoboru.engine.inbox.DeskPreset manager = com.rndmodgames.futtoboru.engine.inbox.DeskPreset.MANAGER;
            assertEquals(manager, NewCareerScreen.shownDesk(screen.choices(),
                    new com.rndmodgames.futtoboru.engine.club.StartPost.Card("manager", "Manager", "")));
            assertEquals(com.rndmodgames.futtoboru.engine.inbox.DeskPreset.SECRETARY, NewCareerScreen.shownDesk(
                    screen.choices(), new com.rndmodgames.futtoboru.engine.club.StartPost.Card("secretary", "Secretary", "")));
            // FIX-DEV7: the manager's desk is offered on the manager rung only; a stale pick falls back to the rung's
            assertFalse(com.rndmodgames.futtoboru.engine.inbox.DeskPreset.offered("secretary").contains(manager));
            assertTrue(com.rndmodgames.futtoboru.engine.inbox.DeskPreset.offered("manager").contains(manager));
            assertFalse(screen.offeredDesks().contains(manager), "the 1888-89 default start is a secretary's");
            screen.choices().deskPreset(manager);
            assertEquals(com.rndmodgames.futtoboru.engine.inbox.DeskPreset.SECRETARY, NewCareerScreen.shownDesk(
                    screen.choices(), new com.rndmodgames.futtoboru.engine.club.StartPost.Card("secretary", "Secretary", "")));
            screen.choices().deskPreset(null);
            screen.buildStepNow(NewCareerScreen.START, false);
            assertEquals(com.rndmodgames.localization.LanguageModLoader.getValue(
                    com.rndmodgames.futtoboru.engine.inbox.DeskPreset.SECRETARY.whyKey()),
                    ((com.badlogic.gdx.scenes.scene2d.ui.Label) screen.stage().getRoot().findActor("desk-why")).getText().toString());
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                List<com.rndmodgames.futtoboru.engine.inbox.DeskPreset> offered = screen.offeredDesks();
                for (int i = 0; i < offered.size(); i++) {
                    com.rndmodgames.futtoboru.engine.inbox.DeskPreset p = offered.get(i);
                    screen.pickDesk(i);
                    screen.buildStepNow(NewCareerScreen.START, false);
                    String where = size[0] + "x" + size[1] + " desk " + p.id();
                    assertFits(screen.stage(), size, where, false);
                    assertCardsInsideStep(screen.stage(), where);
                    Actor dial = screen.stage().getRoot().findActor("desk-dial");
                    assertNotNull(dial, where + ": desk dial");
                    Actor scroll = screen.stage().getRoot().findActor("step-scroll");
                    assertTrue(left(dial) + dial.getWidth() <= left(scroll) + scroll.getWidth() + EPS,
                            where + ": the dial ends past the step column");
                    com.badlogic.gdx.scenes.scene2d.ui.Label why = screen.stage().getRoot().findActor("desk-why");
                    assertNotNull(why, where + ": desk why line");
                    assertEquals(com.rndmodgames.localization.LanguageModLoader.getValue(p.whyKey()),
                            why.getText().toString(), where);
                    assertFalse(why.getText().toString().isBlank(), where);
                    assertEquals(p, screen.choices().deskPreset(), where);
                }
            }
        } finally {
            screen.dispose();
        }
    }

    /** START-AUG (D57 Q-G6): the Your start step carries the start dial (1 April first) and its why line, fitting */
    @Test
    void startDialFitsAndFollowsThePick() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            assertEquals(com.rndmodgames.futtoboru.system.newgame.StartDate.APRIL, screen.choices().startDate());
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                for (com.rndmodgames.futtoboru.system.newgame.StartDate s : screen.startOptions()) {
                    screen.pickStart(screen.startOptions().indexOf(s));
                    screen.buildStepNow(NewCareerScreen.START, false);
                    String where = size[0] + "x" + size[1] + " start " + s.id();
                    assertFits(screen.stage(), size, where, false);
                    assertCardsInsideStep(screen.stage(), where);
                    Actor dial = screen.stage().getRoot().findActor("start-dial");
                    assertNotNull(dial, where + ": start dial");
                    Actor scroll = screen.stage().getRoot().findActor("step-scroll");
                    assertTrue(left(dial) + dial.getWidth() <= left(scroll) + scroll.getWidth() + EPS,
                            where + ": the dial ends past the step column");
                    com.badlogic.gdx.scenes.scene2d.ui.Label why = screen.stage().getRoot().findActor("start-why");
                    assertNotNull(why, where + ": start why line");
                    assertEquals(com.rndmodgames.localization.LanguageModLoader.getValue(s.whyKey()),
                            why.getText().toString(), where);
                    assertFalse(why.getText().toString().isBlank(), where);
                    assertEquals(s, screen.choices().startDate(), where);
                }
            }
            screen.pickStart(screen.startOptions().indexOf(com.rndmodgames.futtoboru.system.newgame.StartDate.APRIL));
        } finally {
            screen.dispose();
        }
    }

    /**
     * POL-14: a 1965-66 career defaults to the opening Saturday on the start step, April one click away; the dial and
     * its why line fit at 960x540 and 1280x720; a season without the flag offers no opening choice.
     */
    @Test
    void openingStartIsTheDefaultOf1965AndFits() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            int at = -1;
            for (int i = 0; i < screen.seasonOptions().size(); i++) {
                if ("1965-66".equals(screen.seasonOptions().get(i).season().getDataId())) {
                    at = i;
                }
            }
            assertTrue(at >= 0);
            screen.pickSeasonAt(at);
            for (int[] size : new int[][] { { 960, 540 }, { 1280, 720 } }) {
                screen.stage().getViewport().update(size[0], size[1], true);
                screen.buildStepNow(NewCareerScreen.START, false);
                String where = size[0] + "x" + size[1] + " 1965-66 start";
                assertEquals(com.rndmodgames.futtoboru.system.newgame.StartDate.OPENING, screen.choices().startDate(), where);
                assertEquals(com.rndmodgames.futtoboru.system.newgame.StartDate.OPENING, screen.startOptions().get(0), where);
                assertFits(screen.stage(), size, where, false);
                assertCardsInsideStep(screen.stage(), where);
                Actor dial = screen.stage().getRoot().findActor("start-dial");
                assertNotNull(dial, where);
                Actor scroll = screen.stage().getRoot().findActor("step-scroll");
                assertTrue(left(dial) + dial.getWidth() <= left(scroll) + scroll.getWidth() + EPS, where + ": dial too wide");
                com.badlogic.gdx.scenes.scene2d.ui.Label why = screen.stage().getRoot().findActor("start-why");
                assertEquals(com.rndmodgames.localization.LanguageModLoader.getValue("newcareer_start_opening_why"),
                        why.getText().toString(), where);
            }
            screen.pickStart(screen.startOptions().indexOf(com.rndmodgames.futtoboru.system.newgame.StartDate.APRIL));
            screen.buildStepNow(NewCareerScreen.START, false);
            assertEquals(com.rndmodgames.futtoboru.system.newgame.StartDate.APRIL, screen.choices().startDate(),
                    "April stays picked");
            screen.pickSeasonAt(0);
            screen.buildStepNow(NewCareerScreen.START, false);
            assertFalse(screen.startOptions().contains(com.rndmodgames.futtoboru.system.newgame.StartDate.OPENING));
        } finally {
            screen.pickSeasonAt(0);
            screen.dispose();
        }
    }

    /**
     * WORD-PASS (FUT-04 M7): the period words are longer than the modern ones they replace ("Supporters" for "Fans",
     * "Supporters' regard" for "Fan love"): the squad column header (with its sort arrow) and the player card's label
     * still fit their fixed cells. The UI draws at one pixel per unit at every window size, so one check covers
     * 1280x720 and 2560x1440.
     */
    @Test
    void periodWordsFitTheirFixedCells() {
        String[][] cells = { { "squad_col_fan", " v", "table.squad.fan" }, { "player_fan_tier", "", "col.label" },
                { "player_fan_meter", "", "col.label" } };
        for (String[] cell : cells) {
            String text = com.rndmodgames.localization.LanguageModLoader.getValue(cell[0]) + cell[1];
            float width = new com.kotcrab.vis.ui.widget.VisLabel(text).getPrefWidth();
            float room = com.rndmodgames.futtoboru.ui.UiTheme.size(cell[2]);
            assertTrue(width > text.length(), "\"" + text + "\" measured " + width + ": the font did not load");
            assertTrue(width <= room + EPS, "\"" + text + "\" is " + width + " wide in a " + room + " cell (" + cell[2] + ")");
        }
    }

    @Test
    void gridColumnsComeFromTheWidth() {
        assertEquals(1, FlowGrid.columns(0f, 190f, 8f)); // at least one
        assertEquals(1, FlowGrid.columns(100f, 190f, 8f));
        assertEquals(2, FlowGrid.columns(388f, 190f, 8f));
        assertEquals(1, FlowGrid.columns(387f, 190f, 8f));
        assertEquals(4, FlowGrid.columns(800f, 190f, 8f));
    }

    @Test
    void dateBoxesOfferOnlyRealDatesInTheLanguageOrder() {
        DateOfBirthSelectBox us = new DateOfBirthSelectBox(Locale.US, 1888);
        assertEquals(3, us.getChildren().size);
        assertTrue(us.getChildren().get(1) instanceof SelectBox);
        assertEquals("month", us.order().get(0));
        assertEquals("day", new DateOfBirthSelectBox(Locale.UK, 1888).order().get(0));

        assertEquals(1828, us.years()[0]);
        assertEquals(1867, us.years()[1]); // FIX-OWNER-AGE: start - MIN_AGE - 1
        assertEquals(LocalDate.of(1853, 1, 1), us.getDate()); // DEFAULT_AGE (35) at the start

        us.setDate(LocalDate.of(1860, 2, 29));
        assertEquals(29, us.dayCount());
        assertEquals("29/02/1860", us.getText()); // what NewCareerBuilder parses
        us.setDate(LocalDate.of(1861, 2, 1));
        assertEquals(28, us.dayCount());
        us.setDate(LocalDate.of(1861, 1, 31));
        us.setDate(LocalDate.of(1861, 4, 1));
        assertEquals(30, us.dayCount());
        assertEquals(LocalDate.of(1861, 4, 1), us.getDate());
        assertTrue(NewCareerBuilder.parseBirthDate(us.getText()) != null);

        us.setCareerStartYear(1891); // 1861 still offered: kept
        assertEquals(1831, us.years()[0]);
        assertEquals(LocalDate.of(1861, 4, 1), us.getDate());
        us.reset();
        assertEquals(LocalDate.of(1856, 1, 1), us.getDate()); // first year 1831 + MAX_AGE - DEFAULT_AGE
    }

    /** NAT-24: the club step lists the national sides of the 1965 start with their why lines, and fits at both sizes */
    @Test
    void nationalPostListFitsAndSaysWhySourcedSidesAreNotOffered() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            int at = -1;
            for (int i = 0; i < screen.seasonOptions().size(); i++) {
                if ("1965-66".equals(screen.seasonOptions().get(i).season().getDataId())) {
                    at = i;
                }
            }
            assertTrue(at >= 0);
            screen.pickSeasonAt(at);
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                screen.stage().getViewport().update(size[0], size[1], true);
                screen.buildStepNow(NewCareerScreen.START, false);
                String where = size[0] + "x" + size[1] + " national posts";
                assertFits(screen.stage(), size, where, false);
                Group grid = screen.stage().getRoot().findActor("national-grid");
                assertNotNull(grid, where + ": the list");
                int open = 0;
                int off = 0;
                Actor scroll = screen.stage().getRoot().findActor("step-scroll");
                for (Actor card : grid.getChildren()) {
                    assertTrue(card.getWidth() > 0f && card.getHeight() > 0f, where);
                    assertTrue(left(card) + card.getWidth() <= left(scroll) + scroll.getWidth() + EPS, where);
                    if (card.getName().startsWith("national:")) {
                        open++;
                    } else {
                        off++;
                        Actor why = ((Group) card).findActor("national-why");
                        assertNotNull(why, where);
                    }
                }
                assertTrue(open > 0 && off > 0, where + ": open " + open + ", held back " + off);
                assertNotNull(grid.findActor("national-off:scotland"), where + ": Stein's side is not offered");
            }
        } finally {
            screen.pickSeasonAt(0);
            screen.dispose();
        }
    }

    /** lays the stage out at this size and checks nothing reaches past its right edge or scrolls sideways */
    private static void assertFits(Stage stage, int[] size, String where, boolean form) {
        stage.getViewport().update(size[0], size[1], true);
        assertEquals(size[0], stage.getWidth(), EPS);
        for (int i = 0; i < 6; i++) { // the card grids ask for their height once they know their width
            validate(stage.getRoot());
        }
        ScrollPane overflow = null;
        for (Actor child : stage.getRoot().getChildren()) {
            if (child instanceof ScrollPane) {
                overflow = (ScrollPane) child;
            }
        }
        assertNotNull(overflow, where);
        assertEquals(0f, overflow.getMaxX(), EPS, where + ": the screen scrolls sideways");
        assertFalse(overflow.isScrollX(), where + ": horizontal scroll bar");
        Group root = (Group) overflow.getActor();
        assertTrue(root.getWidth() <= stage.getWidth() + EPS, where + ": root " + root.getWidth());
        for (Actor child : root.getChildren()) {
            assertTrue(child.getX() + child.getWidth() <= root.getWidth() + EPS,
                    where + ": " + child + " ends at " + (child.getX() + child.getWidth()));
        }
        Actor summary = root.findActor("summary");
        assertNotNull(summary, where);
        float summaryLeft = left(summary);
        assertTrue(summaryLeft + summary.getWidth() <= stage.getWidth() + EPS,
                where + ": Your career ends at " + (summaryLeft + summary.getWidth()));
        if (form) {
            List<SelectBox<?>> boxes = new ArrayList<>();
            collect(root, boxes);
            assertTrue(boxes.size() >= 4, where + ": date and place boxes");
            for (SelectBox<?> box : boxes) {
                if (box.isVisible()) {
                    assertTrue(left(box) + box.getWidth() <= summaryLeft + EPS,
                            where + ": " + box.getSelected() + " box ends at " + (left(box) + box.getWidth()));
                }
            }
        }
    }

    /** FIX-SEASON-YEARS: the description line in the season step's details area */
    private static String descriptionOf(NewCareerScreen screen) {
        Group details = screen.stage().getRoot().findActor("season-details");
        assertNotNull(details, "the details area");
        com.badlogic.gdx.scenes.scene2d.ui.Label about = details.findActor("season-description");
        assertNotNull(about, "the picked season's description");
        return about.getText().toString();
    }

    /** the season, world or club grid reflows: every card lies fully inside the step column (sideways) */
    private static void assertCardsInsideStep(Stage stage, String where) {
        Actor scroll = stage.getRoot().findActor("step-scroll");
        assertNotNull(scroll, where);
        Group grid = stage.getRoot().findActor("card-grid");
        assertNotNull(grid, where + ": card grid");
        assertTrue(grid.getChildren().size > 0, where + ": no cards");
        float columnLeft = left(scroll);
        float columnRight = columnLeft + scroll.getWidth();
        for (Actor card : grid.getChildren()) {
            float cardLeft = left(card);
            assertTrue(card.getWidth() > 0f, where + ": card without width");
            assertTrue(cardLeft >= columnLeft - EPS && cardLeft + card.getWidth() <= columnRight + EPS,
                    where + ": card " + cardLeft + ".." + (cardLeft + card.getWidth()) + " outside the step column "
                            + columnLeft + ".." + columnRight);
        }
    }

    private static float left(Actor actor) {
        return actor.localToStageCoordinates(new Vector2(0, 0)).x;
    }

    private static void validate(Actor actor) {
        if (actor instanceof Layout) {
            ((Layout) actor).validate();
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                validate(child);
            }
        }
    }

    private static void collect(Actor actor, List<SelectBox<?>> out) {
        if (actor instanceof SelectBox) {
            out.add((SelectBox<?>) actor);
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                collect(child, out);
            }
        }
    }
}
