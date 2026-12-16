package com.rndmodgames.futtoboru.tables.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.FollowAdviceTests;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RET-02c, headless (a no-op GL and batch): the retained list in its open (20 April) and closed (1 March) states, in
 * the game's content panel (the stage less the menu column and the gaps) at 1280x720 and 2560x1440 (UI scale 1 and
 * 2). Every row fits inside the panel, nothing reaches past an edge, every button has a listener; the open list shows
 * the advice part and the two bulk presses (which draft the undecided men and say so), the closed register the
 * trainer's word only. RET-02d: from each state of the table every control is named, enabled and listening, and every
 * press changes what the screen shows (a press with no visible effect fails).
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class RetainedListScreenLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    /** width, height, UI scale */
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 }, { 2560, 1440, 1 } };

    private static boolean loadedVisUi;

    private EngineTestWorld world;
    private Club mine;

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
        world = new EngineTestWorld(application, 4);
        mine = world.club(0);
        FollowAdviceTests.squad(world, mine, 24);
        mine.getStadium().setCapacity(80000); // ARG68-09: a ground that carries their pay, or every ask stops at 5 shillings
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        world.game.setContractsSeason(1888);
    }

    private RetainedListScreenTable screen(Stage stage, float[] size) {
        ScreenViewport viewport = (ScreenViewport) stage.getViewport();
        viewport.setUnitsPerPixel(1f / size[2]);
        viewport.update((int) size[0], (int) size[1], true);
        RetainedListScreenTable screen = new RetainedListScreenTable(application);
        screen.setCurrentClub(mine);
        screen.updateDynamicComponents();
        // the game's content panel: the stage less the menu column and the window gaps
        float gap = UiTheme.size("game.gap");
        Table root = new Table();
        root.setFillParent(true);
        root.add(screen).grow().pad(gap).padLeft(UiTheme.size("game.nav.w") + 3 * gap);
        stage.addActor(root);
        settle(stage);
        return screen;
    }

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        return new Stage(new ScreenViewport(), batch);
    }

    private static void settle(Stage stage) {
        for (int i = 0; i < 4; i++) { // wrapped labels ask for their height once they know their width
            validate(stage.getRoot());
        }
    }

    @Test
    void theOpenListShowsTheAdviceAndFitsAtBothSizes() {
        world.game.setGameDate(LocalDateTime.of(1889, 4, 20, 12, 0));
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                RetainedListScreenTable screen = screen(stage, size);
                String where = "open " + (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                List<Actor> advice = named(screen, "advice");
                assertEquals(24, advice.size(), where + ": an advice part on each man");
                assertTrue(text(screen).contains(LanguageModLoader.getValue("retained_voice_trainer")), where);
                assertTrue(text(screen).contains(LanguageModLoader.getValue("retained_voice_committee")), where);
                assertFalse(collect(screen, StarRating.class).isEmpty(), where + ": the trainer's stars");
                assertNotNull(screen.findActor("follow-trainer"), where);
                assertNotNull(screen.findActor("follow-committee"), where);
                assertNull(screen.findActor("wage-cap"), where + ": no maximum wage before 1901");
                assertNull(screen.findActor("retain-rule"), where + ": RULE-FEE: no retain and transfer before 1893");
            } finally {
                stage.dispose();
            }
        }
    }

    /**
     * ROLL-FLOW: an undecided man's presses stack in the decision column, one a row (three side by side ran past the
     * right edge of the 1280-wide game screen, "Offer what he asks" cut off).
     */
    @Test
    void anUndecidedMansPressesStackInTheirColumn() {
        world.game.setGameDate(LocalDateTime.of(1889, 4, 20, 12, 0));
        Stage stage = stage();
        try {
            RetainedListScreenTable screen = screen(stage, SIZES[0]);
            List<Actor> actions = named(screen, "actions");
            assertFalse(actions.isEmpty(), "the rows have presses");
            for (Actor a : actions) {
                Table t = (Table) a;
                assertEquals(t.getChildren().size, t.getRows(), "one press a row: " + t.getChildren().size);
            }
        } finally {
            stage.dispose();
        }
    }

    /** RULE-WAGE: the open list for 1901-02 names the League's maximum wage (£4) and still fits at both sizes */
    @Test
    void theOpenListFor1901NamesTheMaximumWageAndFits() {
        world.game.setContractsSeason(1900);
        world.game.setGameDate(LocalDateTime.of(1901, 4, 20, 12, 0));
        for (PlayerContract c : mine.getPlayerContracts()) {
            c.setSeason(1900);
            c.setEndDate(com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonEnd(1900));
        }
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                RetainedListScreenTable screen = screen(stage, size);
                String where = "1901 " + (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                Label cap = screen.findActor("wage-cap");
                assertNotNull(cap, where + ": the maximum wage line");
                assertTrue(cap.getText().toString().contains(com.rndmodgames.futtoboru.engine.finances.Money.format(
                        com.rndmodgames.futtoboru.data.ContractBand.ofShillings(80))), where + ": " + cap.getText());
                // RULE-FEE: after 1893 the list also says a retained man is held (retain and transfer); still fits
                assertNotNull(screen.findActor("retain-rule"), where + ": the retain and transfer line");
            } finally {
                stage.dispose();
            }
        }
    }

    /** TRF-04: the squad moved to 1964-65 (men born 1936-45), the Eastham era of engagements up to three seasons */
    private void to1964() {
        world.game.setContractsSeason(1964);
        for (int i = 0; i < mine.getPlayers().size(); i++) {
            mine.getPlayers().get(i).getPerson().setBirthDate(LocalDateTime.of(1936 + i % 10, 1 + i % 12, 1, 0, 0));
        }
        for (PlayerContract c : mine.getPlayerContracts()) {
            c.setSeason(1964);
            c.setStartDate(LocalDateTime.of(1964, 5, 1, 4, 0));
            c.setEndDate(com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonEnd(1964));
        }
    }

    /** TRF-04: the open list of 1965 offers a term stepper on a retained man; a press changes the seasons; it fits */
    @Test
    void theOpenListOf1965OffersATermAndFits() {
        to1964();
        world.game.setGameDate(LocalDateTime.of(1965, 4, 20, 12, 0));
        com.rndmodgames.futtoboru.engine.contracts.ContractManager m = world.engine.getContractManager();
        PlayerContract first = null;
        for (PlayerContract c : m.endingContracts(mine)) {
            if (!c.isAmateur()) {
                first = c;
                break;
            }
        }
        assertNotNull(first);
        m.offerAsking(mine, first);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                RetainedListScreenTable screen = screen(stage, size);
                String where = "1965 " + (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                assertNotNull(screen.findActor("term-offer"), where + ": the term stepper");
                String before = labelText(screen, "term-offer");
                ((Button) screen.findActor("term-less")).toggle();
                settle(stage);
                assertNotEquals(before, labelText(screen, "term-offer"), where + ": a shorter term is shown");
                assertFits(stage, screen, where + " after the press");
            } finally {
                stage.dispose();
            }
            first.setOfferedSeasons(null);
        }
    }

    /**
     * TRF-05: the open list of 1965 (after Eastham) offers "Put on the transfer list" on an undecided professional; the
     * press makes his row say he is listed at a fee and the terms panel says why his terms are fixed; a drafted man's
     * panel says his terms may not be worse than his present ones. It fits at both sizes.
     */
    @Test
    void theOpenListOf1965OffersTheTransferListAndFits() {
        to1964();
        world.game.setGameDate(LocalDateTime.of(1965, 4, 20, 12, 0));
        com.rndmodgames.futtoboru.engine.contracts.ContractManager m = world.engine.getContractManager();
        List<PlayerContract> pros = new ArrayList<>();
        for (PlayerContract c : m.endingContracts(mine)) {
            if (!c.isAmateur()) {
                pros.add(c);
            }
        }
        for (float[] size : SIZES) {
            for (PlayerContract c : pros) {
                m.withdraw(c);
            }
            Stage stage = stage();
            try {
                RetainedListScreenTable screen = screen(stage, size);
                String where = "1965 " + (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                assertFalse(named(screen, "transfer-list").isEmpty(), where + ": the transfer-list press");
                ((Button) named(screen, "transfer-list").get(0)).toggle();
                settle(stage);
                PlayerContract listed = null;
                for (PlayerContract c : pros) {
                    if (c.isTransferListed()) {
                        listed = c;
                    }
                }
                assertNotNull(listed, where + ": the press lists him");
                String shown = text(screen);
                assertTrue(shown.contains(LanguageModLoader.getValue("trf05_terms_why_listed")), where + ": why");
                assertTrue(shown.contains(LanguageModLoader.format("trf05_row_listed",
                        com.rndmodgames.futtoboru.engine.recruitment.Signings.money(listed.getListedFeePence()),
                        com.rndmodgames.futtoboru.engine.finances.Money.format(listed.getWeeklyWage()))),
                        where + ": the row says he is listed");
                assertFits(stage, screen, where + " after the press");
            } finally {
                stage.dispose();
            }

            m.offerAsking(mine, pros.get(0));
            stage = stage();
            try {
                RetainedListScreenTable screen = screen(stage, size);
                String where = "1965 drafted " + (int) size[0] + "x" + (int) size[1];
                assertNotNull(screen.findActor("terms-no-worse"), where + ": the no-worse line");
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** TRF-04: the closed register of 1965 names the men engaged beyond the season with the seasons left; it fits */
    @Test
    void theClosedRegisterOf1965NamesTheMenEngagedBeyondTheSeason() {
        to1964();
        PlayerContract longer = mine.getPlayerContracts().get(0);
        longer.setLastSeason(1966);
        longer.setTermSeasons(3);
        world.game.setGameDate(LocalDateTime.of(1965, 3, 1, 12, 0));
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                RetainedListScreenTable screen = screen(stage, size);
                String where = "closed 1965 " + (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                assertFits(stage, screen, where);
                String line = labelText(screen, "books-running-on");
                assertTrue(line.contains(LanguageModLoader.format("trf04_seasons_left", 3)), where + ": " + line);
                assertEquals(23, named(screen, "trainer-word").size(), where + ": only the men whose term ends");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theDisagreementIsMarked() {
        world.game.setGameDate(LocalDateTime.of(1889, 4, 20, 12, 0));
        Stage stage = stage();
        try {
            RetainedListScreenTable screen = screen(stage, SIZES[0]);
            int disagree = 0;
            for (com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Advice a : com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice
                    .forClub(world.game, com.rndmodgames.futtoboru.game.Futtoboru.randomOf(application), mine, 1888,
                            world.game.getGameDate().toLocalDate())) {
                disagree += a.disagree() ? 1 : 0;
            }
            assertTrue(disagree > 0, "the squad has men they disagree on");
            assertEquals(disagree, named(screen, "advice-disagree").size());
        } finally {
            stage.dispose();
        }
    }

    @Test
    void theBulkPressDraftsTheUndecidedMenAndSaysSo() {
        world.game.setGameDate(LocalDateTime.of(1889, 4, 20, 12, 0));
        Stage stage = stage();
        try {
            RetainedListScreenTable screen = screen(stage, SIZES[0]);
            VisTextButton follow = screen.findActor("follow-committee");
            follow.toggle(); // what a click does: fires the change
            for (PlayerContract c : mine.getPlayerContracts()) {
                assertNotNull(c.getRetain(), "every man decided");
                assertNull(c.getOfferSentDate(), "nothing sent");
            }
            assertTrue(screen.statusText().startsWith(LanguageModLoader.getValue("retained_follow_as_committee")),
                    screen.statusText());
            ((VisTextButton) screen.findActor("follow-trainer")).toggle();
            assertEquals(LanguageModLoader.getValue("retained_follow_none"), screen.statusText());
            settle(stage);
            assertFits(stage, screen, "after the bulk presses");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void theClosedRegisterShowsTheTrainersWordOnlyAndFits() {
        world.game.setGameDate(LocalDateTime.of(1889, 3, 1, 12, 0));
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                RetainedListScreenTable screen = screen(stage, size);
                String where = "closed " + (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
                assertEquals(24, named(screen, "trainer-word").size(), where + ": the trainer's word on each man");
                assertTrue(named(screen, "advice").isEmpty(), where + ": no committee advice when closed");
                assertNull(screen.findActor("follow-trainer"), where + ": no bulk press when closed");
                assertFalse(text(screen).contains(LanguageModLoader.getValue("retained_voice_committee")), where);
                assertFalse(collect(screen, Button.class).stream().anyMatch(b -> b.isVisible()),
                        where + ": no button on the register");
            } finally {
                stage.dispose();
            }
        }
    }

    // ------------------------------------------------------------------------------------ RET-02d: every press

    /** The names of every control the open list may draw; a new unnamed or unknown control fails the sweep */
    private static final java.util.Set<String> CONTROLS = java.util.Set.of("offer-asking", "offer-other",
            "change-terms", "withdraw", "meet-terms", "let-go", "keep-after-all", "wage-less", "wage-more", "summer",
            "send", "follow-trainer", "follow-committee", "ret-primary"); // ret-primary: UXP-24

    /** The states the sweep starts from: the list as it opens, and one man in each other state of the table */
    private static final String[] SCENES = { "fresh", "drafted", "declined", "let-go", "sent" };

    private void scene(String name) {
        world.game.setGameDate(LocalDateTime.of(1889, 4, 20, 12, 0));
        com.rndmodgames.futtoboru.engine.contracts.ContractManager m = world.engine.getContractManager();
        List<PlayerContract> ending = m.endingContracts(mine);
        PlayerContract first = ending.get(0);
        switch (name) {
            case "drafted":
                m.offerAsking(mine, first);
                break;
            case "declined":
                m.retain(first);
                m.changeOfferedWage(mine, first, -10);
                m.sendTerms(mine);
                first.setAnswer(PlayerContract.Answer.DECLINED);
                first.setRefusalReason(com.rndmodgames.futtoboru.engine.contracts.ContractTerms.REFUSED_WAGE);
                break;
            case "let-go":
                m.release(first);
                break;
            case "sent":
                m.offerAsking(mine, first);
                m.sendTerms(mine);
                m.offerAsking(mine, ending.get(1));
                break;
            default:
                break;
        }
    }

    /**
     * The headless proof of PT1-10: from each state of the table, every control the open list draws is named, enabled
     * and listening, and pressing it (on a fresh world each time) changes what the screen shows: a label, a value, a
     * count, the status strip or the question it asks. A press with no visible effect fails here.
     */
    @Test
    void everyPressOnTheOpenListVisiblyDoesSomething() {
        java.util.Set<String> pressed = new java.util.TreeSet<>();
        for (String sceneName : SCENES) {
            world();
            scene(sceneName);
            List<String> names = new ArrayList<>();
            Stage stage = stage();
            try {
                RetainedListScreenTable screen = screen(stage, SIZES[0]);
                assertEveryButtonListens(screen, sceneName);
                for (Button b : collect(screen, Button.class)) {
                    String where = sceneName + ": " + describe(b);
                    assertTrue(b.getName() != null && CONTROLS.contains(b.getName()), where + " is not a known control");
                    assertFalse(b.isDisabled(), where + " is drawn disabled on the open list");
                    if (!names.contains(b.getName())) {
                        names.add(b.getName());
                    }
                }
            } finally {
                stage.dispose();
            }
            for (String control : names) {
                world();
                scene(sceneName);
                Stage s = stage();
                try {
                    RetainedListScreenTable screen = screen(s, SIZES[0]);
                    String before = shown(s);
                    Button b = screen.findActor(control);
                    b.toggle(); // what a click does: fires the change
                    settle(s);
                    assertNotEquals(before, shown(s), sceneName + ": pressing '" + control + "' changed nothing shown");
                    pressed.add(control);
                } finally {
                    com.rndmodgames.futtoboru.ui.UiDialogs.closeOpen();
                    s.dispose();
                }
            }
        }
        assertEquals(new java.util.TreeSet<>(CONTROLS), pressed, "every control of the state table was pressed");
    }

    /** HON-a: the terms panel marks the wage band "estimated" (the 1888-89 band is a placeholder) only with the switch on */
    @Test
    void theTermsPanelMarksAnEstimatedBandOnlyWithTheSwitchOn() {
        boolean before = com.rndmodgames.futtoboru.system.GameOptions.recordMarks();
        try {
            for (boolean on : new boolean[] { true, false }) {
                com.rndmodgames.futtoboru.system.GameOptions.setRecordMarks(on);
                for (float[] size : SIZES) {
                    scene("fresh");
                    Stage stage = stage();
                    try {
                        RetainedListScreenTable screen = screen(stage, size);
                        ((Button) screen.findActor("offer-asking")).toggle();
                        settle(stage);
                        String where = "band mark " + on + " " + (int) size[0] + "x" + (int) size[1] + " at " + size[2];
                        assertNotNull(screen.findActor("band-bar"), where);
                        Actor mark = screen.findActor(com.rndmodgames.futtoboru.ui.RecordMarks.ESTIMATED_NAME);
                        if (on) {
                            assertNotNull(mark, where + ": the band is marked");
                        } else {
                            assertNull(mark, where + ": no mark");
                        }
                        assertFits(stage, screen, where);
                    } finally {
                        stage.dispose();
                    }
                }
            }
        } finally {
            com.rndmodgames.futtoboru.system.GameOptions.setRecordMarks(before);
        }
    }

    /** Each kind of press moves the row sentence, the header counts and the status strip, as the card asks */
    @Test
    void anOfferMovesTheRowTheCountsTheBillAndTheStatus() {
        scene("fresh");
        Stage stage = stage();
        try {
            RetainedListScreenTable screen = screen(stage, SIZES[0]);
            String counts = labelText(screen, "header-counts");
            String bill = labelText(screen, "bill-line");
            String row = labelText(screen, "row-state");
            String send = ((VisTextButton) screen.findActor("send")).getText().toString();
            ((Button) screen.findActor("offer-asking")).toggle();
            settle(stage);
            assertNotEquals(counts, labelText(screen, "header-counts"));
            assertNotEquals(bill, labelText(screen, "bill-line"));
            assertNotEquals(row, labelText(screen, "row-state"));
            assertEquals(GameFormat.plural("retained_send_count", 1),
                    ((VisTextButton) screen.findActor("send")).getText().toString(), "Send carries its count");
            assertNotEquals(send, ((VisTextButton) screen.findActor("send")).getText().toString());
            PlayerContract first = world.engine.getContractManager().endingContracts(mine).get(0);
            String man = com.rndmodgames.futtoboru.engine.contracts.ContractManager.playerOf(mine, first).getPerson()
                    .getLastname();
            assertTrue(screen.statusText().startsWith(man + ":"), "the status strip names the change: "
                    + screen.statusText());
            // the terms panel now shows him with the band bar, the year's cost and his likely answer
            assertNotNull(screen.findActor("band-bar"));
            assertNotNull(screen.findActor("terms-cost"));
            assertTrue(labelText(screen, "terms-likely")
                    .contains(LanguageModLoader.getValue("retained_likely_certain")), "what he asks: he will sign");
            String likely = labelText(screen, "terms-likely");
            for (int i = 0; i < 15; i++) {
                ((Button) screen.findActor("wage-less")).toggle();
            }
            settle(stage);
            assertNotEquals(likely, labelText(screen, "terms-likely"), "a cut changes his likely answer");
            assertFits(stage, screen, "after the presses");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void letHimGoAsksFirstThenTheRowSaysHeLeaves() {
        scene("fresh");
        Stage stage = stage();
        try {
            RetainedListScreenTable screen = screen(stage, SIZES[0]);
            String row = labelText(screen, "row-state");
            ((Button) screen.findActor("let-go")).toggle();
            assertEquals(row, labelText(screen, "row-state"), "nothing changes before the answer");
            Button yes = null;
            for (com.badlogic.gdx.scenes.scene2d.ui.TextButton b : collect(stage.getRoot(),
                    com.badlogic.gdx.scenes.scene2d.ui.TextButton.class)) {
                if (LanguageModLoader.getValue("confirm_release_yes").contentEquals(b.getText())) {
                    yes = b;
                }
            }
            assertNotNull(yes, "the question is asked");
            yes.toggle();
            settle(stage);
            assertNotEquals(row, labelText(screen, "row-state"));
            assertNotNull(screen.findActor("keep-after-all"));
        } finally {
            com.rndmodgames.futtoboru.ui.UiDialogs.closeOpen();
            stage.dispose();
        }
    }

    // ------------------------------------------------------------------- RET-02e: the answer and the summary

    private void day(int year, int month, int day) {
        LocalDateTime date = LocalDateTime.of(year, month, day, 4, 0);
        world.game.setGameDate(date);
        world.engine.getContractManager().afterDay(date);
    }

    private String repliesLetter() {
        for (com.rndmodgames.futtoboru.data.Message m : world.game.getAllMessages()) {
            if (com.rndmodgames.futtoboru.engine.contracts.ContractManager.MESSAGE_REPLIES.equals(m.getMessageType())) {
                return m.getPlainTextMessage();
            }
        }
        return null;
    }

    /** After Send the row says he answers tomorrow; the next day the row gives the replies letter's sentence */
    @Test
    void afterSendTheRowSaysHeAnswersTomorrowThenGivesTheLettersSentence() {
        scene("fresh");
        com.rndmodgames.futtoboru.engine.contracts.ContractManager m = world.engine.getContractManager();
        PlayerContract first = m.endingContracts(mine).get(0);
        PlayerContract second = m.endingContracts(mine).get(1);
        Stage stage = stage();
        try {
            RetainedListScreenTable screen = screen(stage, SIZES[0]);
            ((Button) screen.findActor("offer-asking")).toggle();
            settle(stage);
            m.retain(second);
            m.changeOfferedWage(mine, second, -15); // a cut he will refuse, for money
            screen.updateDynamicComponents();
            ((Button) screen.findActor("send")).toggle();
            settle(stage);
            assertEquals(LanguageModLoader.format("contracts_terms_sent", 2), screen.statusText());
            List<Actor> rows = named(screen, "row-state");
            String tomorrow = LanguageModLoader.format("retained_row_sent",
                    com.rndmodgames.futtoboru.engine.contracts.ContractManager.formatDate(
                            world.game.getGameDate().toLocalDate()));
            assertEquals(tomorrow, ((Label) rows.get(0)).getText().toString(), "the row: he answers tomorrow");
            assertEquals(tomorrow, ((Label) rows.get(1)).getText().toString());
            assertNull(screen.findActor("change-terms"), "nothing to press while the terms are with them");
            assertNull(repliesLetter(), "no answer the same day");

            day(1889, 4, 21);
            screen.updateDynamicComponents();
            settle(stage);
            String letter = repliesLetter();
            assertNotNull(letter, "the replies letter the next day");
            rows = named(screen, "row-state");
            for (int i = 0; i < 2; i++) {
                PlayerContract c = i == 0 ? first : second;
                String line = com.rndmodgames.futtoboru.engine.contracts.ContractManager.replyLine(
                        com.rndmodgames.futtoboru.engine.contracts.ContractManager.playerOf(mine, c), c);
                assertFalse(line.isEmpty());
                assertEquals(line, ((Label) rows.get(i)).getText().toString(), "the row says what the letter says");
                assertTrue(letter.contains(line), "the letter: " + letter);
            }
            assertEquals(PlayerContract.Answer.DECLINED, second.getAnswer());
            assertTrue(((Label) rows.get(1)).getText().toString().contains(
                    com.rndmodgames.futtoboru.engine.finances.Money.format(com.rndmodgames.futtoboru.data.ContractBand
                            .ofShillings(second.getRefusalShillings()))), "his refusal names the sum");
            assertFits(stage, screen, "after the answers");
        } finally {
            stage.dispose();
        }
    }

    /** From 1 May the register is headed by who stayed and who left and why, with the wage bill; no button */
    @Test
    void fromMayTheSettledSummaryHeadsTheRegisterAndFits() {
        scene("fresh");
        com.rndmodgames.futtoboru.engine.contracts.ContractManager m = world.engine.getContractManager();
        List<PlayerContract> ending = m.endingContracts(mine);
        m.offerAsking(mine, ending.get(0));
        m.release(ending.get(1));
        m.sendTerms(mine);
        day(1889, 4, 21);
        String answered = com.rndmodgames.futtoboru.engine.contracts.ContractManager.replyLine(
                com.rndmodgames.futtoboru.engine.contracts.ContractManager.playerOf(mine, ending.get(0)), ending.get(0));
        String let = LanguageModLoader.format("retained_left_not_retained",
                com.rndmodgames.futtoboru.engine.contracts.ContractManager.nameOf(
                        com.rndmodgames.futtoboru.engine.contracts.ContractManager.playerOf(mine, ending.get(1))));
        List<com.rndmodgames.futtoboru.data.Player> listed = new ArrayList<>();
        for (PlayerContract c : ending) {
            listed.add(com.rndmodgames.futtoboru.engine.contracts.ContractManager.playerOf(mine, c));
        }
        day(1889, 5, 1);
        world.game.setGameDate(LocalDateTime.of(1889, 5, 2, 12, 0));
        // AGE-01: a man who retires at the rollover never reaches the settlement (the letter lists him under Retired)
        int retired = 0;
        for (com.rndmodgames.futtoboru.data.Player p : listed) {
            retired += p != null && p.getPerson() != null && p.getPerson().isRetired() ? 1 : 0;
        }
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                RetainedListScreenTable screen = screen(stage, size);
                String where = "settled " + (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                assertNotNull(screen.findActor("settled-summary"), where + ": the summary");
                List<Actor> stayed = named(screen, "settled-stayed");
                List<Actor> left = named(screen, "settled-left");
                assertEquals(ending.size() - retired, stayed.size() + left.size(), where + ": every man of the list, once");
                String shown = text(screen);
                assertTrue(shown.contains(answered), where + ": his answer, as the letter gave it");
                assertTrue(shown.contains(let), where + ": why the man let go left");
                assertTrue(labelText(screen, "settled-bill").contains(com.rndmodgames.futtoboru.engine.finances.Money
                        .format(com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(mine, false))),
                        where + ": the wage bill");
                assertFalse(collect(screen, Button.class).stream().anyMatch(b -> b.isVisible()), where + ": read-only");
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** All the text the stage shows (labels, button labels), the ticks of the checkboxes and the band bars' marks */
    private static String shown(Stage stage) {
        StringBuilder sb = new StringBuilder();
        for (Actor a : collect(stage.getRoot(), Actor.class)) {
            if (a instanceof Label) {
                sb.append(((Label) a).getText()).append('\n');
            } else if (a instanceof com.badlogic.gdx.scenes.scene2d.ui.CheckBox) {
                sb.append(((com.badlogic.gdx.scenes.scene2d.ui.CheckBox) a).isChecked()).append('\n');
            } else if (a instanceof BandBar) {
                sb.append(((BandBar) a).marks()).append('\n');
            }
        }
        return sb.toString();
    }

    private static String labelText(Group root, String name) {
        Actor a = root.findActor(name);
        assertNotNull(a, name);
        return ((Label) a).getText().toString();
    }

    // --------------------------------------------------------------------------------------------- checks

    /** the screen and every visible actor in it lie inside the content panel and the stage */
    private static void assertFits(Stage stage, RetainedListScreenTable screen, String where) {
        float[] panel = bounds(screen);
        assertTrue(panel[2] <= stage.getWidth() + EPS && panel[0] >= -EPS, where + ": the screen past the stage");
        assertTrue(panel[1] >= -EPS && panel[3] <= stage.getHeight() + EPS,
                where + ": the screen past the stage top or bottom " + java.util.Arrays.toString(panel));
        List<Actor> all = new ArrayList<>();
        collect(screen, Actor.class).forEach(all::add);
        for (Actor a : all) {
            if (!a.isVisible() || a.getWidth() <= 0) {
                continue;
            }
            float[] b = bounds(a);
            assertTrue(b[0] >= panel[0] - EPS && b[2] <= panel[2] + EPS,
                    where + ": " + describe(a) + " spans " + b[0] + ".." + b[2] + " outside the panel " + panel[0]
                            + ".." + panel[2]);
        }
        // the rows: wider than the panel would mean a sideways overflow
        for (Actor a : named(screen, "advice")) {
            assertTrue(((Layout) a).getPrefWidth() <= screen.getWidth() + EPS,
                    where + ": an advice part wants " + ((Layout) a).getPrefWidth() + " of " + screen.getWidth());
        }
    }

    private static void assertEveryButtonListens(Group root, String where) {
        List<Button> buttons = collect(root, Button.class);
        for (Button b : buttons) {
            boolean listens = false;
            for (EventListener l : b.getListeners()) {
                listens |= l instanceof ChangeListener;
            }
            assertTrue(listens, where + ": a button with no listener: " + describe(b));
        }
    }

    private static String describe(Actor a) {
        if (a instanceof com.badlogic.gdx.scenes.scene2d.ui.TextButton) {
            return "button '" + ((com.badlogic.gdx.scenes.scene2d.ui.TextButton) a).getText() + "'";
        }
        if (a instanceof Label) {
            return "label '" + ((Label) a).getText() + "'";
        }
        return a.getClass().getSimpleName() + (a.getName() != null ? " " + a.getName() : "");
    }

    private static String text(Group root) {
        StringBuilder sb = new StringBuilder();
        for (Label l : collect(root, Label.class)) {
            sb.append(l.getText()).append('\n');
        }
        return sb.toString();
    }

    private static List<Actor> named(Group root, String name) {
        List<Actor> out = new ArrayList<>();
        for (Actor a : collect(root, Actor.class)) {
            if (name.equals(a.getName())) {
                out.add(a);
            }
        }
        return out;
    }

    private static <T> List<T> collect(Actor actor, Class<T> type) {
        List<T> out = new ArrayList<>();
        collect(actor, type, out);
        return out;
    }

    private static <T> void collect(Actor actor, Class<T> type, List<T> out) {
        if (type.isInstance(actor)) {
            out.add(type.cast(actor));
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                collect(child, type, out);
            }
        }
    }

    /** left, bottom, right, top in stage coordinates */
    private static float[] bounds(Actor actor) {
        Vector2 low = actor.localToStageCoordinates(new Vector2(0, 0));
        Vector2 high = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
        return new float[] { low.x, low.y, high.x, high.y };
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
}
