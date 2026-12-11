package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.main.DeskData;
import com.rndmodgames.futtoboru.tables.main.HomePrimary;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-09, headless: Home of a 1965 English career (Liverpool), a 1965 Argentine one (Boca Juniors) and the 1888 autumn
 * save, at 1920x1080, 2560x1440 and 3840x2160 with 1280x720 as the smoke. The primary action is the top item of
 * the desk (or the next day when nothing awaits), pressing it lands on its screen, the today strip, the needs list and
 * the "lately" card are there, the empty first day says what to do, and nothing clips.
 */
@Tag("slow")
class HomeUxpLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private void bind(Career1965 run) {
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
    }

    private static String label(Button b) {
        return ((com.badlogic.gdx.scenes.scene2d.ui.TextButton) b).getText().toString().trim();
    }

    private HomePrimary.Primary expected() {
        LocalDate today = game.getGameDate().toLocalDate();
        return HomePrimary.of(DeskData.of(game, today, null, null));
    }

    /** the primary button matches the top pending item, names it, and the screen it lands on is that item's */
    private void pass(String who) {
        for (int[] size : WINDOWS) {
            String where = who + " " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.HOME);
            Button primary = find("uxp09.primary");
            assertNotNull(primary, where + ": the primary action");
            assertTrue(primary.isVisible(), where);
            assertNotNull(find("uxp09.why"), where + ": and its why line");
            assertNotNull(find("uxp09.today"), where + ": the today strip");
            assertNotNull(find("uxp09.needs"), where + ": what needs you");
            assertNotNull(find("uxp09.lately"), where + ": recent results and news");
            String page = text(stage().getRoot());
            assertFalse(page.contains("uxp09_"), where + ": a raw key\n" + page);
            assertFalse(text(primary).isBlank(), where);
            assertFits(where);
            noErrors(where);
        }
    }

    /** the top item of the desk the screen drew, found the way the screen finds it */
    private void primaryMatchesTopItem(String who) {
        openScreen(1920, 1080);
        open(GameScreenId.HOME);
        Button primary = find("uxp09.primary");
        List<DeskData.Item> items = DeskData.of(game, game.getGameDate().toLocalDate(), null,
                DeskData.dayOf(com.rndmodgames.futtoboru.tables.main.HomeDashboard.nextFixture(game, game.getCurrentClub(),
                        game.getGameDate())));
        HomePrimary.Primary want = HomePrimary.of(items);
        if (want.action() == HomePrimary.Action.CONTINUE) {
            String day = GameFormat.weekdayDate(game.getGameDate().toLocalDate().plusDays(1));
            assertEquals(LanguageModLoader.format("uxp09_go_continue", day), label(primary), who + ": continue");
            return;
        }
        if (want.action() == HomePrimary.Action.LETTER) {
            assertTrue(text(primary).contains(want.item().subject()), who + ": names the letter: " + text(primary));
        }
        press(primary);
        frame();
        assertEquals(want.screen(), current(), who + ": the primary lands on the top item's screen");
        noErrors(who);
    }

    @Test
    void liverpool1965() {
        bind(Career1965.start());
        pass("1965 England");
        primaryMatchesTopItem("1965 England");
    }

    @Test
    void boca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        pass("1965 Argentina");
        primaryMatchesTopItem("1965 Argentina");
    }

    @Test
    void autumn1888() {
        pass("1888");
        primaryMatchesTopItem("1888");
    }

    /** a letter awaiting an answer is the primary when the sheet is fine (the match is far off: no sheet items) */
    @Test
    void aLetterAwaitingAnAnswerIsThePrimary() {
        for (Message m : game.getAllMessages()) {
            m.setNeedsReply(false);
        }
        game.getCurrentClub().setScheduledMatches(new ArrayList<>());
        Message letter = new Message();
        letter.setId(987654321L);
        letter.setTitle("The secretary of the league writes");
        letter.setMessageTime(game.getGameDate());
        letter.setIsRead(false);
        letter.setNeedsReply(true);
        letter.setReplyBy(game.getGameDate().plusDays(3));
        game.getAllMessages().add(letter);
        for (int[] size : WINDOWS) {
            String where = "letter " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.HOME);
            assertEquals(HomePrimary.Action.LETTER, expected().action(), where);
            Button primary = find("uxp09.primary");
            assertTrue(label(primary).contains(letter.getTitle()), where + ": " + text(primary));
            assertTrue(text(find("uxp09.why")).length() > 0, where);
            assertFits(where);
            press(primary);
            frame();
            assertEquals(GameScreenId.INBOX, current(), where + ": the Inbox");
            noErrors(where);
        }
    }

    /** nothing awaits and no match is fixed: the primary is "Continue to <next day>", with the first-day words */
    @Test
    void nothingPendingContinuesToTheNextDay() {
        for (Message m : game.getAllMessages()) {
            m.setNeedsReply(false);
        }
        game.getCurrentClub().setScheduledMatches(new ArrayList<>());
        game.getCurrentClub().setPlayedMatches(new ArrayList<>());
        for (int[] size : WINDOWS) {
            String where = "continue " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.HOME);
            assertEquals(HomePrimary.Action.CONTINUE, expected().action(), where);
            Button primary = find("uxp09.primary");
            String day = GameFormat.weekdayDate(game.getGameDate().toLocalDate().plusDays(1));
            assertEquals(LanguageModLoader.format("uxp09_go_continue", day), label(primary), where);
            assertNull(find("uxp09.empty-missing"), where);
            assertFits(where);
            noErrors(where);
        }
        // the date moves on when it is pressed (a day passes, as with the Continue button)
        java.time.LocalDateTime before = game.getGameDate();
        openScreen(1920, 1080);
        open(GameScreenId.HOME);
        press(find("uxp09.primary"));
        for (int i = 0; i < 600 && !game.getGameDate().isAfter(before); i++) {
            screen.render(1 / 30f);
        }
        assertTrue(game.getGameDate().isAfter(before), "a day passed");
        // the advance runs on its own thread: let it finish before the next test touches the game
        for (int i = 0; i < 150; i++) {
            screen.render(1 / 30f);
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Test
    void placeWords() {
        assertEquals("uxp09_place_top", HomePrimary.placeKey(1, 12));
        assertEquals("uxp09_place_bottom", HomePrimary.placeKey(12, 12));
        assertEquals("uxp09_place_upper", HomePrimary.placeKey(2, 12));
        assertEquals("uxp09_place_middle", HomePrimary.placeKey(6, 12));
        assertEquals("uxp09_place_lower", HomePrimary.placeKey(10, 12));
        assertEquals("uxp09_place_unknown", HomePrimary.placeKey(0, 12));
    }
}
