package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-16, headless at 1280x720 and 2560x1440: the first friendly invitation of a career carries the one-time help
 * line on its letter, in the inbox, fitting the window; the second of the same kind does not; the line stays while
 * its letter is open; the kind stays seen through a save and a load.
 */
@Tag("slow")
class LetterHelpLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1280, 720 }, { 2560, 1440 } };

    @Test
    void theFirstInvitationCarriesTheLineAndTheSecondDoesNot() {
        for (int[] size : WINDOWS) {
            String where = size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            game.getSeenLetterKinds().clear();
            Message first = invitation("A friendly");
            Message second = invitation("Another friendly");
            open(GameScreenId.INBOX);
            InboxScreenTable inbox = screen.menuManager.getInboxScreenTable();

            inbox.openLetter(first);
            frame();
            assertNotNull(find("letter-help"), where + ": the first letter of the kind carries the line");
            String words = LanguageModLoader.getValue("letter_help_friendly_invitation");
            assertTrue(text(stage().getRoot()).contains(words), where + ": " + text(stage().getRoot()));
            assertTrue(words.contains("If you do nothing:"), where);
            assertFits(where);

            // opened again, or redrawn after an answer: the line stays on the letter that took it
            inbox.openLetter(first);
            frame();
            assertNotNull(find("letter-help"), where + ": still there on reopening");

            inbox.openLetter(second);
            frame();
            assertNull(find("letter-help"), where + ": the second of the kind has none");
            assertFits(where);

            // the kind is saved as seen
            LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "gp16", LocalDateTime.of(1888, 10, 18, 12, 0)));
            assertTrue(loaded.isLoaded(), loaded.toString());
            assertEquals(java.util.List.of(FriendlyArranger.MESSAGE_INVITATION),
                    loaded.getGame().getSeenLetterKinds(), where + ": the seen kinds survive a save");
            noErrors(where);
            game.getAllMessages().remove(first);
            game.getAllMessages().remove(second);
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** a friendly invitation to the player's club, from an AI club's secretary, sitting in the inbox */
    private Message invitation(String title) {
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
        letter.setTitle(title);
        letter.setPlainTextMessage("Will your eleven play ours?");
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(FriendlyArranger.MESSAGE_INVITATION);
        letter.setActionData(match.getId());
        letter.setIsRead(false);
        letter.setIsDeleted(false);
        letter.setMessageTime(LocalDateTime.from(g.getGameDate()));
        ReplyMarks.mark(letter, g.getGameDate().toLocalDate().plusDays(5));
        g.getAllMessages().add(letter);
        return letter;
    }
}
