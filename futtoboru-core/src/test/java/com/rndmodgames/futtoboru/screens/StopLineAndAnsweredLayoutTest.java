package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.AutoAdvanceStop;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.topmenu.MainGameMenuTable;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL-26, headless at 1280x720 and 2560x1440: the bar's stop line names why Continue stopped and a click opens that
 * item; a letter the secretary has answered shows "Answered: ..." where its reply buttons were, in place, again when
 * it is opened later and after a save and a load.
 */
@Tag("slow")
class StopLineAndAnsweredLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1280, 720 }, { 2560, 1440 } };

    private MainGameMenuTable bar() {
        return (MainGameMenuTable) screen.windowParts()[1];
    }

    @Test
    void theStopLineNamesTheReasonFitsAndOpensTheLetter() {
        for (int[] size : WINDOWS) {
            String where = size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            MainGameMenuTable bar = bar();
            assertNull(bar.stopLineText(), where + ": no line before a stop");

            Message letter = invitation();
            ReplyMarks.mark(letter, LocalDate.of(1888, 10, 24));
            letter.getRemitent().setName("Derby County");
            bar.setStopLine(new AutoAdvanceStop(AutoAdvanceStop.Kind.REPLY_NEEDED, letter));
            frame();
            assertTrue(bar.stopLineText().startsWith("Stopped: a letter from Derby County needs your answer by"),
                    where + ": " + bar.stopLineText());
            Actor line = bar.stopLineActor();
            assertTrue(line.isVisible(), where + ": the line shows");
            assertTrue(line.getHeight() > 0, where + ": the line has a height");
            assertTrue(bar.getMinWidth() <= bar.getWidth() + 0.5f, where + ": the bar needs " + bar.getMinWidth()
                    + " of " + bar.getWidth());
            assertInside(line, where);
            assertFits(where);

            click(line);
            frame();
            assertEquals(GameScreenId.INBOX, current(), where + ": a click opens the inbox");

            bar.setStopLine(AutoAdvanceStop.matchDay(LocalDate.of(1888, 10, 20)));
            frame();
            assertEquals("Stopped: Saturday's match, your side plays today", bar.stopLineText(), where);
            assertFits(where);

            // POL-26b: the unpicked team sheet says so and a click opens the team sheet
            bar.setStopLine(AutoAdvanceStop.sheetUnpicked(LocalDate.of(1888, 10, 20)));
            frame();
            assertEquals("Stopped: Saturday's team sheet is not picked", bar.stopLineText(), where);
            assertFits(where);
            click(bar.stopLineActor());
            frame();
            assertEquals(GameScreenId.MAIN_SQUAD, current(), where + ": a click opens the team sheet");

            bar.clearStopLine();
            frame();
            assertNull(bar.stopLineText(), where + ": cleared");
            assertFalse(bar.stopLineActor().isVisible(), where + ": hidden");
            noErrors(where);
        }
    }

    @Test
    void anAnsweredLetterShowsItsAnswerInPlaceOfTheButtons() {
        for (int[] size : WINDOWS) {
            String where = size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            Message letter = invitation();
            ReplyMarks.mark(letter, game.getGameDate().toLocalDate().plusDays(5));
            open(GameScreenId.INBOX);
            InboxScreenTable inbox = screen.menuManager.getInboxScreenTable();
            inbox.openLetter(letter);
            frame();

            String decline = LanguageModLoader.getValue("friendly_invitation_decline");
            assertEquals(1, buttons(decline).size(), where + ": the Decline button is there");
            assertNull(letter.getAnsweredChoice(), where);
            pressAndFrame(buttons(decline).get(0));

            assertEquals(decline, letter.getAnsweredChoice(), where + ": the answer is kept on the letter");
            assertTrue(buttons(decline).isEmpty(), where + ": the buttons are gone");
            assertNotNull(find("answered-line"), where + ": the answered line stands in their place");
            assertTrue(text(stage().getRoot()).contains(LanguageModLoader.format("inbox_answered", decline)), where);
            assertFits(where);

            // opened again later: the same line, no buttons
            inbox.openLetter(letter);
            frame();
            assertNotNull(find("answered-line"), where + ": still answered on reopening");
            assertTrue(buttons(decline).isEmpty(), where + ": no buttons on reopening");
            assertFits(where);

            // and after a save and a load
            LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "pol26", LocalDateTime.of(1888, 10, 18, 12, 0)));
            assertTrue(loaded.isLoaded(), loaded.toString());
            Message again = null;
            for (Message m : loaded.getGame().getAllMessages()) {
                if (letter.getId().equals(m.getId())) {
                    again = m;
                }
            }
            assertNotNull(again, where + ": the letter was saved");
            assertEquals(decline, again.getAnsweredChoice(), where + ": the answer survives a save");
            noErrors(where);
            game.getAllMessages().remove(letter);
        }
    }

    @Test
    void aLetterNotAnsweredKeepsItsButtons() {
        openScreen(1280, 720);
        Message letter = invitation();
        ReplyMarks.mark(letter, game.getGameDate().toLocalDate().plusDays(5));
        open(GameScreenId.INBOX);
        screen.menuManager.getInboxScreenTable().openLetter(letter);
        frame();
        assertFalse(buttons(LanguageModLoader.getValue("friendly_invitation_accept")).isEmpty(), "Accept shows");
        assertFalse(buttons(LanguageModLoader.getValue("friendly_invitation_decline")).isEmpty(), "Decline shows");
        assertNull(find("answered-line"));
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private void assertInside(Actor a, String where) {
        float left = a.localToStageCoordinates(new Vector2(0, 0)).x;
        float right = a.localToStageCoordinates(new Vector2(a.getWidth(), 0)).x;
        float bottom = a.localToStageCoordinates(new Vector2(0, 0)).y;
        float top = a.localToStageCoordinates(new Vector2(0, a.getHeight())).y;
        Stage stage = a.getStage();
        assertTrue(left >= -EPS && right <= stage.getWidth() + EPS, where + ": spans " + left + ".." + right);
        assertTrue(bottom >= -EPS && top <= stage.getHeight() + EPS, where + ": rises " + bottom + ".." + top);
    }

    /** a real press and release at the actor's centre, through the stage's input */
    private void click(Actor a) {
        Stage stage = stage();
        Vector2 c = a.localToStageCoordinates(new Vector2(a.getWidth() / 2f, a.getHeight() / 2f));
        Actor hit = stage.hit(c.x, c.y, true);
        assertNotNull(hit, "nothing under the centre");
        assertTrue(hit == a || hit.isDescendantOf(a), "the centre hits " + hit);
        Vector2 at = stage.stageToScreenCoordinates(new Vector2(c));
        assertTrue(stage.touchDown((int) at.x, (int) at.y, 0, 0), "the press lands");
        stage.touchUp((int) at.x, (int) at.y, 0, 0);
    }

    /** a friendly invitation to the player's club, from an AI club's secretary, sitting in the inbox */
    private Message invitation() {
        SaveGame g = game;
        Club mine = g.getCurrentClub();
        Club opponent = null;
        for (Club c : g.getAllClubs()) {
            if (c != null && c.getId() != null && !c.getId().equals(mine.getId()) && c.getPlayers() != null
                    && c.getPlayers().size() >= 11) {
                opponent = c;
                break;
            }
        }
        assertNotNull(opponent, "an opponent club");
        Match match = new Match();
        match.setId(g.getIdAllocator().nextId());
        match.setMatchType(Match.FRIENDLY_MATCH);
        match.setHomeClubId(opponent.getId());
        match.setAwayClubId(mine.getId());
        match.setMatchDateTime(g.getGameDate().plusDays(14));
        match.setIsProposed(true);
        opponent.getProposedMatches().add(match);
        Person from = new Person();
        from.setId(g.getIdAllocator().nextId());
        from.setName("Secretary of " + opponent.getName());
        Message letter = new Message();
        letter.setId(g.getIdAllocator().nextId());
        letter.setRemitent(from);
        letter.setTitle("A friendly");
        letter.setPlainTextMessage("Will your eleven play ours?");
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(FriendlyArranger.MESSAGE_INVITATION);
        letter.setActionData(match.getId());
        letter.setIsRead(false);
        letter.setIsDeleted(false);
        letter.setMessageTime(LocalDateTime.from(g.getGameDate()));
        g.getAllMessages().add(letter);
        return letter;
    }
}
